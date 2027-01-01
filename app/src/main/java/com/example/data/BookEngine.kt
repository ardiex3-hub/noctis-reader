package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.text.Html
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.StringReader
import java.util.Locale
import java.util.zip.ZipInputStream

data class DiscoveredLocalBook(
    val uri: Uri,
    val displayName: String,
    val title: String,
    val format: BookFormat,
    val sizeBytes: Long
)

object BookEngine {

    private const val TAG = "BookEngine"
    private val COVER_KEYS = listOf("midnight", "emerald", "terracotta", "burgundy", "plum", "graphite")

    fun pickCoverKeyForTitle(title: String): String {
        val idx = kotlin.math.abs(title.hashCode()) % COVER_KEYS.size
        return COVER_KEYS[idx]
    }

    /**
     * Memindai folder SAF secara rekursif tanpa meminta izin penyimpanan luas
     * (patuh penuh terhadap Google Play Policy).
     */
    suspend fun scanFolderTree(context: Context, treeUri: Uri): Pair<String, List<DiscoveredLocalBook>> =
        withContext(Dispatchers.IO) {
            val found = mutableListOf<DiscoveredLocalBook>()
            val rootDocId = try {
                DocumentsContract.getTreeDocumentId(treeUri)
            } catch (e: Exception) {
                Log.e(TAG, "Invalid tree URI: $treeUri", e)
                return@withContext Pair("Folder Lokal", emptyList())
            }
            val folderName = queryFolderDisplayName(context, treeUri, rootDocId)
                ?: rootDocId.substringAfterLast(':').substringAfterLast('/').ifBlank { "Folder Buku" }

            val queue = ArrayDeque<String>()
            queue.add(rootDocId)
            var visitedDirs = 0
            val maxDirs = 40

            while (queue.isNotEmpty() && visitedDirs < maxDirs && found.size < 200) {
                val currentDirId = queue.removeFirst()
                visitedDirs++
                val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, currentDirId)
                val projection = arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE,
                    DocumentsContract.Document.COLUMN_SIZE
                )
                try {
                    context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                        val idIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                        val nameIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                        val mimeIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
                        val sizeIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_SIZE)
                        while (cursor.moveToNext()) {
                            val docId = cursor.getString(idIdx) ?: continue
                            val name = cursor.getString(nameIdx) ?: continue
                            val mime = cursor.getString(mimeIdx) ?: ""
                            val size = if (cursor.isNull(sizeIdx)) 0L else cursor.getLong(sizeIdx)

                            if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                                queue.add(docId)
                            } else {
                                val lower = name.lowercase(Locale.ROOT)
                                val format = when {
                                    lower.endsWith(".epub") || mime == "application/epub+zip" -> BookFormat.EPUB
                                    lower.endsWith(".pdf") || mime == "application/pdf" -> BookFormat.PDF
                                    else -> null
                                }
                                if (format != null) {
                                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                                    val cleanTitle = name.substringBeforeLast('.')
                                        .replace('_', ' ')
                                        .replace('-', ' ')
                                        .trim()
                                        .ifBlank { name }
                                    found.add(
                                        DiscoveredLocalBook(
                                            uri = docUri,
                                            displayName = name,
                                            title = cleanTitle,
                                            format = format,
                                            sizeBytes = size
                                        )
                                    )
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Error scanning dir $currentDirId: ${e.message}")
                }
            }

            Pair(folderName, found)
        }

    private fun queryFolderDisplayName(context: Context, treeUri: Uri, docId: String): String? {
        return try {
            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            context.contentResolver.query(
                docUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun inspectSingleDocument(context: Context, uri: Uri): DiscoveredLocalBook? =
        withContext(Dispatchers.IO) {
            var name = "Buku Baru"
            var size = 0L
            try {
                context.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        if (!cursor.isNull(0)) name = cursor.getString(0)
                        if (!cursor.isNull(1)) size = cursor.getLong(1)
                    }
                }
            } catch (_: Exception) {
            }
            val mime = context.contentResolver.getType(uri).orEmpty()
            val lower = name.lowercase(Locale.ROOT)
            val format = when {
                lower.endsWith(".epub") || mime == "application/epub+zip" -> BookFormat.EPUB
                lower.endsWith(".pdf") || mime == "application/pdf" -> BookFormat.PDF
                else -> return@withContext null
            }
            val cleanTitle = name.substringBeforeLast('.')
                .replace('_', ' ')
                .replace('-', ' ')
                .trim()
                .ifBlank { name }
            DiscoveredLocalBook(
                uri = uri,
                displayName = name,
                title = cleanTitle,
                format = format,
                sizeBytes = size
            )
        }

    suspend fun loadBookContent(context: Context, book: BookRecord): ParsedBookContent =
        withContext(Dispatchers.IO) {
            if (book.bundledKey.isNotBlank()) {
                val seed = BundledLibrary.findByKey(book.bundledKey)
                if (seed != null) {
                    return@withContext ParsedBookContent(
                        title = seed.title,
                        author = seed.author,
                        chapters = seed.chapters
                    )
                }
            }
            val uri = if (book.localUri.isNotBlank()) Uri.parse(book.localUri) else null
            if (uri == null) {
                return@withContext ParsedBookContent(
                    title = book.title,
                    author = book.author,
                    chapters = listOf(
                        BookChapter(
                            index = 0,
                            title = "Informasi Berkas",
                            paragraphs = listOf(
                                "Tautan berkas lokal untuk buku \"${book.title}\" belum tersedia di perangkat ini.",
                                "Gunakan fitur Pindai Folder atau Impor File untuk menautkan kembali berkas ePub/PDF asli Anda. Progres membaca dan seluruh anotasi AI Anda tetap tersimpan aman di cloud."
                            )
                        )
                    )
                )
            }

            when (book.parsedFormat) {
                BookFormat.PDF -> {
                    val pageCount = countPdfPages(context, uri)
                    ParsedBookContent(
                        title = book.title,
                        author = book.author,
                        chapters = emptyList(),
                        isPdf = true,
                        pdfPageCount = pageCount.coerceAtLeast(1)
                    )
                }
                BookFormat.EPUB, BookFormat.CLASSIC -> parseEpub(context, uri, book.title, book.author)
            }
        }

    private fun countPdfPages(context: Context, uri: Uri): Int {
        return try {
            openPdfRenderer(context, uri)?.use { renderer -> renderer.pageCount } ?: 0
        } catch (e: Exception) {
            Log.e(TAG, "Failed counting PDF pages", e)
            0
        }
    }

    fun openPdfRenderer(context: Context, uri: Uri): PdfRenderer? {
        return try {
            val cached = copyUriToCacheFile(context, uri, "noctis_active.pdf") ?: return null
            val pfd = ParcelFileDescriptor.open(cached, ParcelFileDescriptor.MODE_READ_ONLY)
            PdfRenderer(pfd)
        } catch (e: Exception) {
            Log.e(TAG, "Failed opening PdfRenderer for $uri", e)
            null
        }
    }

    suspend fun renderPdfPageBitmap(
        context: Context,
        uri: Uri,
        pageIndex: Int,
        targetWidthPx: Int = 1200
    ): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val cached = copyUriToCacheFile(context, uri, "pdf_${uri.toString().hashCode()}.pdf") ?: return@withContext null
            ParcelFileDescriptor.open(cached, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val safeIndex = pageIndex.coerceIn(0, (renderer.pageCount - 1).coerceAtLeast(0))
                    renderer.openPage(safeIndex).use { page ->
                        val ratio = targetWidthPx.toFloat() / page.width.coerceAtLeast(1).toFloat()
                        val width = targetWidthPx.coerceIn(480, 2000)
                        val height = (page.height * ratio).toInt().coerceIn(600, 3200)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        bitmap.eraseColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed rendering PDF page $pageIndex", e)
            null
        }
    }

    private fun copyUriToCacheFile(context: Context, uri: Uri, cacheName: String): File? {
        return try {
            val outFile = File(context.cacheDir, cacheName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            outFile
        } catch (e: Exception) {
            Log.e(TAG, "Failed caching URI $uri", e)
            null
        }
    }

    private fun parseEpub(
        context: Context,
        uri: Uri,
        fallbackTitle: String,
        fallbackAuthor: String
    ): ParsedBookContent {
        return try {
            val entries = mutableMapOf<String, ByteArray>()
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ZipInputStream(stream).use { zis ->
                    var entry = zis.nextEntry
                    var totalBytes = 0L
                    val maxTotalBytes = 40L * 1024L * 1024L
                    while (entry != null && totalBytes < maxTotalBytes) {
                        if (!entry.isDirectory) {
                            val name = entry.name.replace('\\', '/').trimStart('/')
                            val lower = name.lowercase(Locale.ROOT)
                            if (lower.endsWith(".xml") || lower.endsWith(".opf") ||
                                lower.endsWith(".xhtml") || lower.endsWith(".html") || lower.endsWith(".htm")
                            ) {
                                val out = ByteArrayOutputStream()
                                val buf = ByteArray(8192)
                                var read: Int
                                while (zis.read(buf).also { read = it } != -1) {
                                    out.write(buf, 0, read)
                                    totalBytes += read
                                    if (totalBytes >= maxTotalBytes) break
                                }
                                entries[name] = out.toByteArray()
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            } ?: throw IllegalStateException("Tidak dapat membuka berkas ePub.")

            // 1. Locate OPF path from META-INF/container.xml
            val containerBytes = entries.entries.firstOrNull {
                it.key.equals("META-INF/container.xml", ignoreCase = true)
            }?.value
            val opfPath = if (containerBytes != null) {
                extractOpfPath(containerBytes)
            } else {
                entries.keys.firstOrNull { it.endsWith(".opf", ignoreCase = true) }
            }

            var parsedTitle = fallbackTitle
            var parsedAuthor = fallbackAuthor
            val chapters = mutableListOf<BookChapter>()

            if (opfPath != null) {
                val opfBytes = entries.entries.firstOrNull {
                    it.key.equals(opfPath, ignoreCase = true)
                }?.value
                val opfDir = opfPath.substringBeforeLast('/', "")
                if (opfBytes != null) {
                    val opfData = parseOpf(opfBytes)
                    if (opfData.title.isNotBlank()) parsedTitle = opfData.title
                    if (opfData.author.isNotBlank()) parsedAuthor = opfData.author

                    opfData.spineHrefs.forEachIndexed { idx, rawHref ->
                        val cleanHref = Uri.decode(rawHref.substringBefore('#'))
                        val resolved = if (opfDir.isEmpty()) cleanHref else "$opfDir/$cleanHref"
                        val normalized = normalizePath(resolved)
                        val htmlBytes = entries.entries.firstOrNull {
                            normalizePath(it.key).equals(normalized, ignoreCase = true)
                        }?.value ?: return@forEachIndexed
                        val chapter = extractChapterFromHtml(idx, htmlBytes)
                        if (chapter.paragraphs.isNotEmpty()) {
                            chapters.add(chapter.copy(index = chapters.size))
                        }
                    }
                }
            }

            // Fallback: read all XHTML/HTML files sorted alphabetically if spine wasn't found
            if (chapters.isEmpty()) {
                entries.entries
                    .filter {
                        val l = it.key.lowercase(Locale.ROOT)
                        l.endsWith(".xhtml") || l.endsWith(".html") || l.endsWith(".htm")
                    }
                    .sortedBy { it.key }
                    .forEachIndexed { idx, entry ->
                        val ch = extractChapterFromHtml(idx, entry.value)
                        if (ch.paragraphs.isNotEmpty()) {
                            chapters.add(ch.copy(index = chapters.size))
                        }
                    }
            }

            if (chapters.isEmpty()) {
                chapters.add(
                    BookChapter(
                        index = 0,
                        title = fallbackTitle,
                        paragraphs = listOf("Berkas ePub berhasil dibuka, namun tidak ditemukan paragraf teks yang dapat ditampilkan.")
                    )
                )
            }

            ParsedBookContent(
                title = parsedTitle,
                author = parsedAuthor.ifBlank { "Penulis Tidak Diketahui" },
                chapters = chapters
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed parsing ePub", e)
            ParsedBookContent(
                title = fallbackTitle,
                author = fallbackAuthor,
                chapters = listOf(
                    BookChapter(
                        index = 0,
                        title = "Gagal Membaca ePub",
                        paragraphs = listOf(
                            "Tidak dapat memuat isi berkas ePub: ${e.localizedMessage ?: "format tidak didukung atau izin berkas dicabut"}."
                        )
                    )
                )
            )
        }
    }

    private data class OpfInfo(
        val title: String,
        val author: String,
        val spineHrefs: List<String>
    )

    private fun extractOpfPath(containerBytes: ByteArray): String? {
        return try {
            val parser = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }.newPullParser()
            parser.setInput(ByteArrayInputStream(containerBytes), "UTF-8")
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && parser.name.equals("rootfile", ignoreCase = true)) {
                    val path = parser.getAttributeValue(null, "full-path")
                    if (!path.isNullOrBlank()) return path
                }
                event = parser.next()
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun parseOpf(opfBytes: ByteArray): OpfInfo {
        var title = ""
        var author = ""
        val manifest = mutableMapOf<String, String>()
        val spineIds = mutableListOf<String>()
        try {
            val parser = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }.newPullParser()
            parser.setInput(ByteArrayInputStream(opfBytes), "UTF-8")
            var event = parser.eventType
            var currentTag = ""
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        currentTag = parser.name.lowercase(Locale.ROOT)
                        when (currentTag) {
                            "item" -> {
                                val id = parser.getAttributeValue(null, "id")
                                val href = parser.getAttributeValue(null, "href")
                                if (!id.isNullOrBlank() && !href.isNullOrBlank()) {
                                    manifest[id] = href
                                }
                            }
                            "itemref" -> {
                                val idref = parser.getAttributeValue(null, "idref")
                                if (!idref.isNullOrBlank()) spineIds.add(idref)
                            }
                        }
                    }
                    XmlPullParser.TEXT -> {
                        val txt = parser.text?.trim().orEmpty()
                        if (txt.isNotEmpty()) {
                            if (currentTag == "title" && title.isEmpty()) title = txt
                            if (currentTag == "creator" && author.isEmpty()) author = txt
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        currentTag = ""
                    }
                }
                event = parser.next()
            }
        } catch (e: Exception) {
            Log.w(TAG, "OPF partial parse warning: ${e.message}")
        }
        val spineHrefs = spineIds.mapNotNull { manifest[it] }
        return OpfInfo(title, author, spineHrefs)
    }

    private fun extractChapterFromHtml(index: Int, htmlBytes: ByteArray): BookChapter {
        val raw = String(htmlBytes, Charsets.UTF_8)
        val headingRegex = Regex("<h[1-3][^>]*>(.*?)</h[1-3]>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        val titleMatch = headingRegex.find(raw)?.groupValues?.getOrNull(1)
        val chapterTitle = titleMatch
            ?.let { stripHtml(it).trim() }
            ?.takeIf { it.isNotBlank() && it.length < 140 }
            ?: "Bagian ${index + 1}"

        // Remove script & style tags first
        val cleaned = raw
            .replace(Regex("<script[^>]*>.*?</script>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "")
            .replace(Regex("<style[^>]*>.*?</style>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "")
            .replace(Regex("<head[^>]*>.*?</head>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), "")

        val plain = stripHtml(cleaned)
        val paragraphs = plain
            .split(Regex("\\n\\s*\\n+"))
            .map { it.replace(Regex("\\s+"), " ").trim() }
            .filter { it.length >= 2 }

        return BookChapter(index = index, title = chapterTitle, paragraphs = paragraphs)
    }

    private fun stripHtml(input: String): String {
        return Html.fromHtml(input, Html.FROM_HTML_MODE_LEGACY).toString()
    }

    private fun normalizePath(path: String): String {
        val parts = path.split('/').filter { it.isNotEmpty() && it != "." }
        val stack = ArrayDeque<String>()
        for (p in parts) {
            if (p == "..") {
                if (stack.isNotEmpty()) stack.removeLast()
            } else {
                stack.addLast(p)
            }
        }
        return stack.joinToString("/")
    }
}
