package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.util.Log
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.ZipInputStream

data class DiscoveredLocalBook(
    val uri: Uri,
    val displayName: String,
    val title: String,
    val format: BookFormat,
    val extension: String,
    val sizeBytes: Long
)

object BookEngine {

    private const val TAG = "BookEngine"
    private const val COVER_DIR = "covers"
    private const val PDF_CACHE_DIR = "pdf_cache"
    private const val MAX_EPUB_TEXT_BYTES = 24L * 1024L * 1024L
    private const val MAX_COVER_BYTES = 4 * 1024 * 1024
    private const val MAX_FALLBACK_COVER_BYTES = 1536 * 1024
    private const val MAX_COVER_DIM_PX = 380
    private val COVER_KEYS = listOf("midnight", "emerald", "terracotta", "burgundy", "plum", "graphite")
    private val SUPPORTED_TEXT_EXTS = setOf("txt", "md", "html", "htm", "fb2")
    private val IMAGE_EXTS = setOf(".jpg", ".jpeg", ".png", ".webp")
    private val WHITESPACE_REGEX = Regex("\\s+")
    private val INLINE_SPACE_REGEX = Regex("[ \t\u00A0]+")

    private val xmlFactoryNsAware: XmlPullParserFactory by lazy {
        XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }
    }
    private val xmlFactoryPlain: XmlPullParserFactory by lazy {
        XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
    }

    // In-memory LRU caches for instant reopening & buttery smooth scrolling
    private val parsedContentCache = LruCache<String, ParsedBookContent>(6)
    private val pdfBitmapCache = run {
        val maxKb = (Runtime.getRuntime().maxMemory() / 1024L / 4L).toInt().coerceIn(28 * 1024, 96 * 1024)
        object : LruCache<String, Bitmap>(maxKb) {
            override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
        }
    }
    private val missingCoverSet = ConcurrentHashMap.newKeySet<String>()
    private val coverPathCache = ConcurrentHashMap<String, File>()
    private val coverSemaphore = Semaphore(2)
    @Volatile
    private var isOpeningBook: Boolean = false

    // Single mutex-guarded PdfRenderer session to eliminate reopening/recopying PDFs on every page
    private val pdfCacheLock = Any()
    private val pdfMutex = Mutex()
    private var activePdfKey: String? = null
    private var activePdfPfd: ParcelFileDescriptor? = null
    private var activePdfRenderer: PdfRenderer? = null

    fun pickCoverKeyForTitle(title: String): String {
        val idx = kotlin.math.abs(title.hashCode()) % COVER_KEYS.size
        return COVER_KEYS[idx]
    }

    fun coverFileForBook(context: Context, book: BookRecord): File? {
        if (book.localUri.isBlank() && book.fileName.isBlank()) return null
        val key = stableCacheKey(book.fileName.ifBlank { book.localUri })
        return File(File(context.filesDir, COVER_DIR), "$key.jpg")
    }

    fun coverFileIfExists(context: Context, book: BookRecord): File? {
        if (book.localUri.isBlank() && book.fileName.isBlank()) return null
        val key = stableCacheKey(book.fileName.ifBlank { book.localUri })
        coverPathCache[key]?.let { return it }
        if (missingCoverSet.contains("$key.jpg")) return null
        return null
    }

    private fun stableCacheKey(raw: String): String {
        val md = MessageDigest.getInstance("MD5").digest(raw.toByteArray(Charsets.UTF_8))
        return md.joinToString("") { "%02x".format(it) }.take(20)
    }

    private fun pdfCacheFile(context: Context, uri: Uri): File {
        val dir = File(context.cacheDir, PDF_CACHE_DIR).apply { if (!exists()) mkdirs() }
        return File(dir, "${stableCacheKey(uri.toString())}.pdf")
    }

    /**
     * Memindai folder SAF secara rekursif tanpa izin penyimpanan luas (Google Play Policy compliant).
     * Mendukung .epub, .pdf, .txt, .md, .html, .htm, dan .fb2.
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
            val maxDirs = 60

            while (queue.isNotEmpty() && visitedDirs < maxDirs && found.size < 300) {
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
                        val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                        val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                        val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                        val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                        if (idIdx < 0 || nameIdx < 0) return@use

                        while (cursor.moveToNext()) {
                            val docId = cursor.getString(idIdx) ?: continue
                            val name = cursor.getString(nameIdx) ?: continue
                            val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) ?: "" else ""
                            val size = if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) cursor.getLong(sizeIdx) else 0L

                            if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                                queue.add(docId)
                            } else {
                                val classified = classifyFile(name, mime) ?: continue
                                val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                                val cleanTitle = cleanTitleFromFileName(name)
                                found.add(
                                    DiscoveredLocalBook(
                                        uri = docUri,
                                        displayName = name,
                                        title = cleanTitle,
                                        format = classified.first,
                                        extension = classified.second,
                                        sizeBytes = size
                                    )
                                )
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Error scanning dir $currentDirId: ${e.message}")
                }
            }

            Pair(folderName, found)
        }

    private fun classifyFile(name: String, mime: String): Pair<BookFormat, String>? {
        val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return when {
            ext == "epub" || mime == "application/epub+zip" -> BookFormat.EPUB to "epub"
            ext == "pdf" || mime == "application/pdf" -> BookFormat.PDF to "pdf"
            ext in SUPPORTED_TEXT_EXTS -> BookFormat.EPUB to ext
            mime == "text/plain" -> BookFormat.EPUB to "txt"
            mime == "text/html" -> BookFormat.EPUB to "html"
            mime == "text/markdown" -> BookFormat.EPUB to "md"
            else -> null
        }
    }

    private fun cleanTitleFromFileName(name: String): String =
        name.substringBeforeLast('.')
            .replace('_', ' ')
            .replace('-', ' ')
            .replace(WHITESPACE_REGEX, " ")
            .trim()
            .ifBlank { name }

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
            val mime = try { context.contentResolver.getType(uri).orEmpty() } catch (_: Exception) { "" }
            val classified = classifyFile(name, mime) ?: return@withContext null
            DiscoveredLocalBook(
                uri = uri,
                displayName = name,
                title = cleanTitleFromFileName(name),
                format = classified.first,
                extension = classified.second,
                sizeBytes = size
            )
        }

    /**
     * Ekstrak & simpan sampul asli buku (EPUB cover image atau halaman 1 PDF) ke cache permanen.
     */
    suspend fun ensureCoverImage(context: Context, book: BookRecord): File? = withContext(Dispatchers.IO) {
        if (book.localUri.isBlank()) return@withContext null
        val rawKey = stableCacheKey(book.fileName.ifBlank { book.localUri })
        coverPathCache[rawKey]?.let { return@withContext it }
        val target = File(File(context.filesDir, COVER_DIR), "$rawKey.jpg")
        if (target.exists() && target.length() > 100L) {
            coverPathCache[rawKey] = target
            return@withContext target
        }
        val cacheKey = target.name
        if (missingCoverSet.contains(cacheKey)) return@withContext null
        // Never fight book-opening SAF I/O for bandwidth
        if (isOpeningBook) return@withContext null

        coverSemaphore.withPermit {
            coverPathCache[rawKey]?.let { return@withPermit it }
            if (isOpeningBook) return@withPermit null
            val uri = try { Uri.parse(book.localUri) } catch (_: Exception) { return@withPermit null }
            val ext = book.fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
            val saved = when {
                book.isPdfFile -> extractPdfCover(context, uri, book.fileSizeBytes, target)
                ext == "epub" || (ext.isBlank() && book.parsedFormat == BookFormat.EPUB) -> extractEpubCover(context, uri, target)
                else -> null
            }
            if (saved != null) {
                coverPathCache[rawKey] = saved
            } else {
                missingCoverSet.add(cacheKey)
            }
            saved
        }
    }

    suspend fun ensureCoverForDiscovered(context: Context, item: DiscoveredLocalBook): File? = withContext(Dispatchers.IO) {
        val dummy = BookRecord(
            title = item.title,
            format = item.format.name,
            localUri = item.uri.toString(),
            fileName = item.displayName,
            fileSizeBytes = item.sizeBytes
        )
        // Re-attempt extraction when user explicitly re-scans or re-imports a file
        val key = stableCacheKey(dummy.fileName.ifBlank { dummy.localUri })
        missingCoverSet.remove("$key.jpg")
        ensureCoverImage(context, dummy)
    }

    private fun extractPdfCover(context: Context, uri: Uri, expectedSize: Long, target: File): File? {
        // Try zero-copy openFileDescriptor first so cover scanning never copies huge PDFs
        try {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (renderer.pageCount <= 0) return null
                    renderer.openPage(0).use { page ->
                        val ratio = MAX_COVER_DIM_PX.toFloat() / page.width.coerceAtLeast(1).toFloat()
                        val w = MAX_COVER_DIM_PX
                        val h = (page.height * ratio).toInt().coerceIn(220, 680)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        saveBitmapToJpeg(bmp, target)
                        bmp.recycle()
                        return target
                    }
                }
            }
        } catch (_: Exception) {
            // Fall through to cached-file attempt for non-seekable providers
        }
        return try {
            val cachedPdf = ensurePdfCached(context, uri, expectedSize) ?: return null
            ParcelFileDescriptor.open(cachedPdf, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (renderer.pageCount <= 0) return null
                    renderer.openPage(0).use { page ->
                        val ratio = MAX_COVER_DIM_PX.toFloat() / page.width.coerceAtLeast(1).toFloat()
                        val w = MAX_COVER_DIM_PX
                        val h = (page.height * ratio).toInt().coerceIn(220, 680)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        saveBitmapToJpeg(bmp, target)
                        bmp.recycle()
                        target
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "PDF cover extraction failed for $uri: ${e.message}")
            null
        }
    }

    private fun extractEpubCover(context: Context, uri: Uri, target: File): File? {
        return try {
            var opfPath: String? = null
            var opfBytes: ByteArray? = null
            var coverCandidateBytes: ByteArray? = null
            val imageFallbackEntries = mutableMapOf<String, ByteArray>()

            // Pass 1: find container.xml, OPF, and obvious cover images
            openZipStream(context, uri)?.use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val name = entry.name.replace('\\', '/').trimStart('/')
                        val lower = name.lowercase(Locale.ROOT)
                        when {
                            lower == "meta-inf/container.xml" -> {
                                val bytes = readEntryBounded(zis, 128 * 1024)
                                opfPath = extractOpfPath(bytes)
                            }
                            lower.endsWith(".opf") -> {
                                if (opfBytes == null || (opfPath != null && lower.equals(opfPath?.lowercase(Locale.ROOT)))) {
                                    opfBytes = readEntryBounded(zis, 1024 * 1024)
                                    if (opfPath == null) opfPath = name
                                }
                            }
                            IMAGE_EXTS.any { lower.endsWith(it) } -> {
                                val isLikelyCover = lower.contains("cover") || lower.contains("title") || lower.contains("front")
                                if (isLikelyCover && coverCandidateBytes == null) {
                                    val bytes = readEntryBounded(zis, MAX_COVER_BYTES)
                                    if (bytes.size > 1024) coverCandidateBytes = bytes
                                } else if (coverCandidateBytes == null && imageFallbackEntries.size < 3) {
                                    val bytes = readEntryBounded(zis, MAX_FALLBACK_COVER_BYTES)
                                    if (bytes.size > 1024) imageFallbackEntries[normalizePath(name).lowercase(Locale.ROOT)] = bytes
                                }
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            } ?: return null

            // Check OPF cover href specifically
            var exactCoverHref: String? = null
            val localOpf = opfBytes
            val localOpfPath = opfPath
            if (localOpf != null && localOpfPath != null) {
                val opfInfo = parseOpf(localOpf)
                if (!opfInfo.coverHref.isNullOrBlank()) {
                    val dir = localOpfPath.substringBeforeLast('/', "")
                    val decoded = Uri.decode(opfInfo.coverHref.substringBefore('#'))
                    exactCoverHref = normalizePath(if (dir.isEmpty()) decoded else "$dir/$decoded").lowercase(Locale.ROOT)
                }
            }

            // If exact cover wasn't in our small fallback map, do a targeted fast stream pass
            var chosenBytes = when {
                exactCoverHref != null && imageFallbackEntries.containsKey(exactCoverHref) ->
                    imageFallbackEntries[exactCoverHref]
                coverCandidateBytes != null -> coverCandidateBytes
                else -> null
            }

            if (chosenBytes == null && exactCoverHref != null) {
                openZipStream(context, uri)?.use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory) {
                            val norm = normalizePath(entry.name.replace('\\', '/').trimStart('/')).lowercase(Locale.ROOT)
                            if (norm == exactCoverHref || norm.endsWith("/${exactCoverHref.substringAfterLast('/')}")) {
                                val bytes = readEntryBounded(zis, MAX_COVER_BYTES)
                                if (bytes.size > 1024) {
                                    chosenBytes = bytes
                                    break
                                }
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            }

            if (chosenBytes == null) {
                chosenBytes = imageFallbackEntries.values.maxByOrNull { it.size }
            }

            val bytes = chosenBytes ?: return null
            val bmp = decodeSampledBitmap(bytes, MAX_COVER_DIM_PX, (MAX_COVER_DIM_PX * 1.6f).toInt()) ?: return null
            saveBitmapToJpeg(bmp, target)
            bmp.recycle()
            target
        } catch (e: Exception) {
            Log.w(TAG, "EPUB cover extraction failed for $uri: ${e.message}")
            null
        }
    }

    private fun decodeSampledBitmap(bytes: ByteArray, reqWidth: Int, reqHeight: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > reqWidth * 2 || bounds.outHeight / sample > reqHeight * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun saveBitmapToJpeg(bmp: Bitmap, target: File) {
        val parent = target.parentFile
        if (parent != null && !parent.exists()) parent.mkdirs()
        val tempFile = File(parent, "${target.name}.tmp")
        try {
            BufferedOutputStream(FileOutputStream(tempFile)).use { out ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 84, out)
            }
            if (tempFile.length() > 100L) {
                if (target.exists()) target.delete()
                if (!tempFile.renameTo(target)) {
                    tempFile.copyTo(target, overwrite = true)
                    tempFile.delete()
                }
            } else {
                tempFile.delete()
            }
        } catch (e: Exception) {
            tempFile.delete()
            throw e
        }
    }

    suspend fun loadBookContent(context: Context, book: BookRecord): ParsedBookContent =
        withContext(Dispatchers.IO) {
            val cacheKey = "${book.localUri}_${book.fileSizeBytes}_${book.fileName}"
            if (book.localUri.isNotBlank()) {
                parsedContentCache.get(cacheKey)?.let { return@withContext it }
            }

            val uri = try {
                if (book.localUri.isNotBlank()) Uri.parse(book.localUri) else null
            } catch (_: Exception) {
                null
            }
            if (uri == null) {
                return@withContext ParsedBookContent(
                    title = book.title,
                    author = book.author,
                    chapters = emptyList(),
                    isError = true,
                    errorMessage = "Tautan berkas lokal tidak tersedia. Gunakan Pindai Folder atau Impor File untuk menautkan ulang buku \"${book.title}\"."
                )
            }

            val ext = book.fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
            isOpeningBook = true
            val result = try {
                when {
                    book.isPdfFile -> loadPdfMetadata(context, uri, book)
                    ext == "txt" || ext == "md" -> parsePlainText(context, uri, book.title, book.author, ext)
                    ext == "html" || ext == "htm" -> parseSingleHtml(context, uri, book.title, book.author)
                    ext == "fb2" -> parseFb2(context, uri, book.title, book.author)
                    ext == "epub" || book.parsedFormat == BookFormat.EPUB -> parseEpub(context, uri, book)
                    else -> parseEpub(context, uri, book)
                }
            } finally {
                isOpeningBook = false
            }

            if (!result.isError) {
                parsedContentCache.put(cacheKey, result)
            }
            result
        }

    private suspend fun loadPdfMetadata(context: Context, uri: Uri, book: BookRecord): ParsedBookContent {
        return try {
            val ratios = pdfMutex.withLock {
                ensureRendererOpenLocked(context, uri, uri.toString(), book.fileSizeBytes)
                val renderer = activePdfRenderer ?: throw IllegalStateException("PdfRenderer tidak dapat dibuka.")
                val count = renderer.pageCount
                if (count <= 0) throw IllegalStateException("Berkas PDF tidak memiliki halaman.")
                val sampleList = MutableList(count) { 1.414f }
                // Measure first 6 pages accurately for instant zero-jump layout; remainder uses page 0 ratio
                val measureLimit = minOf(count, 6)
                var defaultRatio = 1.414f
                for (i in 0 until measureLimit) {
                    renderer.openPage(i).use { page ->
                        val r = (page.height.toFloat() / page.width.coerceAtLeast(1).toFloat()).coerceIn(0.5f, 2.4f)
                        sampleList[i] = r
                        if (i == 0) defaultRatio = r
                    }
                }
                for (i in measureLimit until count) {
                    sampleList[i] = defaultRatio
                }
                sampleList
            }

            ParsedBookContent(
                title = book.title,
                author = book.author.ifBlank { "Dokumen PDF" },
                chapters = emptyList(),
                isPdf = true,
                pdfPageCount = ratios.size,
                pdfAspectRatios = ratios
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed opening PDF metadata for $uri", e)
            ParsedBookContent(
                title = book.title,
                author = book.author,
                chapters = emptyList(),
                isPdf = true,
                isError = true,
                errorMessage = "Tidak dapat membuka PDF: ${e.localizedMessage ?: "berkas rusak, terproteksi sandi, atau izin folder dicabut"}."
            )
        }
    }

    private fun ensurePdfCached(context: Context, uri: Uri, expectedSize: Long): File? = synchronized(pdfCacheLock) {
        val outFile = pdfCacheFile(context, uri)
        if (outFile.exists() && outFile.length() > 0L && (expectedSize <= 0L || outFile.length() == expectedSize)) {
            return@synchronized outFile
        }
        return@synchronized try {
            val tempFile = File(outFile.parentFile, "${outFile.name}.tmp")
            context.contentResolver.openInputStream(uri)?.use { input ->
                BufferedInputStream(input, 32 * 1024).use { bis ->
                    BufferedOutputStream(FileOutputStream(tempFile), 32 * 1024).use { bos ->
                        bis.copyTo(bos, bufferSize = 32 * 1024)
                    }
                }
            } ?: return@synchronized null
            if (tempFile.length() <= 0L) {
                tempFile.delete()
                return@synchronized null
            }
            if (outFile.exists()) outFile.delete()
            if (!tempFile.renameTo(outFile)) {
                tempFile.copyTo(outFile, overwrite = true)
                tempFile.delete()
            }
            outFile
        } catch (e: Exception) {
            Log.e(TAG, "Failed caching PDF URI $uri", e)
            null
        }
    }

    private fun ensureRendererOpenLocked(context: Context, uri: Uri, uriKey: String, expectedSize: Long) {
        if (activePdfKey == uriKey && activePdfRenderer != null) return
        closeRendererLocked()

        // Zero-copy path: open ParcelFileDescriptor directly from ContentResolver (instant even for 200 MB PDFs!)
        var directPfd: ParcelFileDescriptor? = null
        try {
            directPfd = context.contentResolver.openFileDescriptor(uri, "r")
            if (directPfd != null) {
                val renderer = PdfRenderer(directPfd)
                activePdfKey = uriKey
                activePdfPfd = directPfd
                activePdfRenderer = renderer
                return
            }
        } catch (e: Exception) {
            Log.w(TAG, "Direct PDF fd not seekable, falling back to cache copy: ${e.message}")
            try { directPfd?.close() } catch (_: Exception) {}
        }

        // Fallback path for non-seekable providers: copy once into cacheDir
        val cached = ensurePdfCached(context, uri, expectedSize)
            ?: throw IllegalStateException("Gagal membaca berkas PDF. Pastikan file masih ada di perangkat dan izin folder belum dicabut.")
        val pfd = ParcelFileDescriptor.open(cached, ParcelFileDescriptor.MODE_READ_ONLY)
        val renderer = PdfRenderer(pfd)
        activePdfKey = uriKey
        activePdfPfd = pfd
        activePdfRenderer = renderer
    }

    private fun closeRendererLocked() {
        try { activePdfRenderer?.close() } catch (_: Exception) {}
        try { activePdfPfd?.close() } catch (_: Exception) {}
        activePdfRenderer = null
        activePdfPfd = null
        activePdfKey = null
    }

    suspend fun releasePdfSession() = withContext(Dispatchers.IO) {
        pdfMutex.withLock {
            closeRendererLocked()
        }
    }

    fun getCachedPdfPage(uriString: String, pageIndex: Int): Bitmap? {
        val bmp = pdfBitmapCache.get("${uriString}#$pageIndex")
        return if (bmp != null && !bmp.isRecycled) bmp else null
    }

    suspend fun renderPdfPageBitmap(
        context: Context,
        uri: Uri,
        expectedSize: Long,
        pageIndex: Int,
        targetWidthPx: Int = 1040
    ): Bitmap? = withContext(Dispatchers.IO) {
        val uriKey = uri.toString()
        val bmpKey = "$uriKey#$pageIndex"
        pdfBitmapCache.get(bmpKey)?.takeIf { !it.isRecycled }?.let { return@withContext it }

        try {
            pdfMutex.withLock {
                pdfBitmapCache.get(bmpKey)?.takeIf { !it.isRecycled }?.let { return@withLock it }
                ensureRendererOpenLocked(context, uri, uriKey, expectedSize)
                val renderer = activePdfRenderer ?: return@withLock null
                val safeIndex = pageIndex.coerceIn(0, (renderer.pageCount - 1).coerceAtLeast(0))
                renderer.openPage(safeIndex).use { page ->
                    val width = targetWidthPx.coerceIn(600, 1280)
                    val ratio = width.toFloat() / page.width.coerceAtLeast(1).toFloat()
                    val height = (page.height * ratio).toInt().coerceIn(480, 2200)
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmap.prepareToDraw()
                    pdfBitmapCache.put(bmpKey, bitmap)
                    bitmap
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed rendering PDF page $pageIndex", e)
            null
        }
    }

    private fun openZipStream(context: Context, uri: Uri): ZipInputStream? {
        val raw = context.contentResolver.openInputStream(uri) ?: return null
        return ZipInputStream(BufferedInputStream(raw, 64 * 1024))
    }

    private fun readEntryBounded(zis: ZipInputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream(minOf(maxBytes, 16 * 1024))
        val buf = ByteArray(8192)
        var total = 0
        var read = 0
        while (total < maxBytes && zis.read(buf).also { read = it } != -1) {
            val toWrite = minOf(read, maxBytes - total)
            out.write(buf, 0, toWrite)
            total += toWrite
        }
        return out.toByteArray()
    }

    private fun parseEpub(
        context: Context,
        uri: Uri,
        book: BookRecord
    ): ParsedBookContent {
        return try {
            // Single normalized map avoids duplicating every chapter ByteArray in RAM
            val normalizedMap = HashMap<String, ByteArray>(64)
            var fallbackOpfKey: String? = null
            var totalBytes = 0L

            openZipStream(context, uri)?.use { zis ->
                var entry = zis.nextEntry
                while (entry != null && totalBytes < MAX_EPUB_TEXT_BYTES) {
                    if (!entry.isDirectory) {
                        val name = entry.name.replace('\\', '/').trimStart('/')
                        val lower = name.lowercase(Locale.ROOT)
                        if (lower.endsWith(".xml") || lower.endsWith(".opf") ||
                            lower.endsWith(".xhtml") || lower.endsWith(".html") || lower.endsWith(".htm")
                        ) {
                            val data = readEntryBounded(zis, 4 * 1024 * 1024)
                            totalBytes += data.size
                            val normKey = normalizePath(name).lowercase(Locale.ROOT)
                            normalizedMap[normKey] = data
                            if (fallbackOpfKey == null && normKey.endsWith(".opf")) {
                                fallbackOpfKey = normKey
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            } ?: return ParsedBookContent(
                title = book.title,
                author = book.author,
                chapters = emptyList(),
                isError = true,
                errorMessage = "Tidak dapat membuka berkas ePub. Pastikan file masih ada dan izin akses belum dicabut."
            )

            if (normalizedMap.isEmpty()) {
                return ParsedBookContent(
                    title = book.title,
                    author = book.author,
                    chapters = emptyList(),
                    isError = true,
                    errorMessage = "Berkas ePub tidak berisi bab HTML/XML yang valid (mungkin file ZIP kosong atau berformat berbeda)."
                )
            }

            val containerBytes = normalizedMap["meta-inf/container.xml"]
            val opfPath = if (containerBytes != null) {
                extractOpfPath(containerBytes)
            } else {
                fallbackOpfKey
            }

            var parsedTitle = book.title
            var parsedAuthor = book.author
            val chapters = mutableListOf<BookChapter>()

            if (opfPath != null) {
                val opfNorm = normalizePath(opfPath).lowercase(Locale.ROOT)
                val opfBytes = normalizedMap[opfNorm]
                val opfDir = opfPath.substringBeforeLast('/', "")
                if (opfBytes != null) {
                    val opfData = parseOpf(opfBytes)
                    if (opfData.title.isNotBlank()) parsedTitle = opfData.title
                    if (opfData.author.isNotBlank()) parsedAuthor = opfData.author

                    opfData.spineHrefs.forEachIndexed { idx, rawHref ->
                        val cleanHref = Uri.decode(rawHref.substringBefore('#'))
                        val resolved = if (opfDir.isEmpty()) cleanHref else "$opfDir/$cleanHref"
                        val key = normalizePath(resolved).lowercase(Locale.ROOT)
                        val htmlBytes = normalizedMap[key] ?: return@forEachIndexed
                        val chapter = extractChapterFromHtml(idx, htmlBytes)
                        if (chapter.paragraphs.isNotEmpty()) {
                            chapters.add(chapter.copy(index = chapters.size))
                        }
                    }
                }
            }

            if (chapters.isEmpty()) {
                normalizedMap.entries
                    .filter {
                        val l = it.key
                        (l.endsWith(".xhtml") || l.endsWith(".html") || l.endsWith(".htm")) &&
                            !l.contains("nav.xhtml") && !l.contains("toc.xhtml")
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
                return ParsedBookContent(
                    title = parsedTitle,
                    author = parsedAuthor,
                    chapters = emptyList(),
                    isError = true,
                    errorMessage = "ePub berhasil dibuka, namun tidak ditemukan teks yang dapat dibaca (kemungkinan buku bergambar penuh atau terproteksi DRM)."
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
                title = book.title,
                author = book.author,
                chapters = emptyList(),
                isError = true,
                errorMessage = "Gagal membaca ePub: ${e.localizedMessage ?: "format tidak didukung atau izin berkas dicabut"}."
            )
        }
    }

    private fun parsePlainText(
        context: Context,
        uri: Uri,
        fallbackTitle: String,
        fallbackAuthor: String,
        ext: String
    ): ParsedBookContent {
        return try {
            val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                val bos = ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0
                val limit = 10 * 1024 * 1024
                var read = 0
                while (total < limit && stream.read(buf).also { read = it } != -1) {
                    bos.write(buf, 0, minOf(read, limit - total))
                    total += read
                }
                bos.toString(Charsets.UTF_8.name())
            } ?: throw IllegalStateException("Tidak dapat membuka berkas teks.")

            val lines = raw.replace("\r\n", "\n").replace("\r", "\n").split("\n")
            val paragraphs = mutableListOf<String>()
            val current = StringBuilder()
            for (line in lines) {
                val trimmed = if (ext == "md") {
                    line.trim().removePrefix("#").removePrefix("#").removePrefix("#").trim()
                } else {
                    line.trim()
                }
                if (trimmed.isEmpty()) {
                    if (current.isNotEmpty()) {
                        paragraphs.add(current.toString().trim())
                        current.clear()
                    }
                } else {
                    if (current.isNotEmpty()) current.append(' ')
                    current.append(trimmed)
                }
            }
            if (current.isNotEmpty()) paragraphs.add(current.toString().trim())

            if (paragraphs.isEmpty()) {
                return ParsedBookContent(
                    title = fallbackTitle,
                    author = fallbackAuthor,
                    chapters = emptyList(),
                    isError = true,
                    errorMessage = "Berkas teks kosong."
                )
            }

            // Chunk into virtual chapters of ~40 paragraphs for easy navigation & AI summaries
            val chapters = paragraphs.chunked(40).mapIndexed { idx, chunk ->
                BookChapter(
                    index = idx,
                    title = if (idx == 0) fallbackTitle else "Bagian ${idx + 1}",
                    paragraphs = chunk
                )
            }
            ParsedBookContent(
                title = fallbackTitle,
                author = fallbackAuthor.ifBlank { ext.uppercase(Locale.ROOT) },
                chapters = chapters
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed parsing plain text", e)
            ParsedBookContent(
                title = fallbackTitle,
                author = fallbackAuthor,
                chapters = emptyList(),
                isError = true,
                errorMessage = "Gagal membaca berkas $ext: ${e.localizedMessage ?: "akses ditolak"}."
            )
        }
    }

    private fun parseSingleHtml(
        context: Context,
        uri: Uri,
        fallbackTitle: String,
        fallbackAuthor: String
    ): ParsedBookContent {
        return try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                val bos = ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0
                val limit = 8 * 1024 * 1024
                var read = 0
                while (total < limit && stream.read(buf).also { read = it } != -1) {
                    bos.write(buf, 0, minOf(read, limit - total))
                    total += read
                }
                bos.toByteArray()
            } ?: throw IllegalStateException("Tidak dapat membuka berkas HTML.")

            val chapter = extractChapterFromHtml(0, bytes)
            if (chapter.paragraphs.isEmpty()) {
                ParsedBookContent(
                    title = fallbackTitle,
                    author = fallbackAuthor,
                    chapters = emptyList(),
                    isError = true,
                    errorMessage = "Tidak ada teks terbaca dalam berkas HTML ini."
                )
            } else {
                ParsedBookContent(
                    title = fallbackTitle,
                    author = fallbackAuthor.ifBlank { "HTML" },
                    chapters = listOf(chapter)
                )
            }
        } catch (e: Exception) {
            ParsedBookContent(
                title = fallbackTitle,
                author = fallbackAuthor,
                chapters = emptyList(),
                isError = true,
                errorMessage = "Gagal membaca HTML: ${e.localizedMessage ?: "akses ditolak"}."
            )
        }
    }

    private fun parseFb2(
        context: Context,
        uri: Uri,
        fallbackTitle: String,
        fallbackAuthor: String
    ): ParsedBookContent {
        return try {
            var title = fallbackTitle
            var author = fallbackAuthor
            val chapters = mutableListOf<BookChapter>()
            val currentParas = mutableListOf<String>()
            var currentTitle = fallbackTitle
            var inTitle = false
            var inBody = false
            var inSectionTitle = false
            var inParagraph = false
            val textBuf = StringBuilder()

            context.contentResolver.openInputStream(uri)?.use { stream ->
                val parser = xmlFactoryPlain.newPullParser()
                parser.setInput(BufferedInputStream(stream, 32 * 1024), null)
                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    when (event) {
                        XmlPullParser.START_TAG -> when (parser.name.lowercase(Locale.ROOT)) {
                            "book-title" -> { inTitle = true; textBuf.clear() }
                            "body" -> inBody = true
                            "title" -> if (inBody) { inSectionTitle = true; textBuf.clear() }
                            "p" -> if (inBody && !inSectionTitle) { inParagraph = true; textBuf.clear() }
                            "section" -> if (inBody && currentParas.isNotEmpty()) {
                                chapters.add(BookChapter(chapters.size, currentTitle, currentParas.toList()))
                                currentParas.clear()
                                currentTitle = "Bagian ${chapters.size + 1}"
                            }
                        }
                        XmlPullParser.TEXT -> if (inTitle || inSectionTitle || inParagraph) {
                            textBuf.append(parser.text.orEmpty())
                        }
                        XmlPullParser.END_TAG -> when (parser.name.lowercase(Locale.ROOT)) {
                            "book-title" -> {
                                inTitle = false
                                val t = textBuf.toString().trim()
                                if (t.isNotEmpty()) title = t
                            }
                            "title" -> if (inSectionTitle) {
                                inSectionTitle = false
                                val t = textBuf.toString().replace(WHITESPACE_REGEX, " ").trim()
                                if (t.isNotEmpty()) currentTitle = t
                            }
                            "p" -> if (inParagraph) {
                                inParagraph = false
                                val p = textBuf.toString().replace(WHITESPACE_REGEX, " ").trim()
                                if (p.isNotEmpty()) currentParas.add(p)
                            }
                            "body" -> {
                                if (currentParas.isNotEmpty()) {
                                    chapters.add(BookChapter(chapters.size, currentTitle, currentParas.toList()))
                                    currentParas.clear()
                                }
                                inBody = false
                            }
                        }
                    }
                    event = parser.next()
                }
            } ?: throw IllegalStateException("Tidak dapat membuka berkas FB2.")

            if (chapters.isEmpty()) {
                return ParsedBookContent(
                    title = title,
                    author = author,
                    chapters = emptyList(),
                    isError = true,
                    errorMessage = "Tidak ada teks terbaca dalam berkas FB2."
                )
            }
            ParsedBookContent(title = title, author = author.ifBlank { "FB2" }, chapters = chapters)
        } catch (e: Exception) {
            ParsedBookContent(
                title = fallbackTitle,
                author = fallbackAuthor,
                chapters = emptyList(),
                isError = true,
                errorMessage = "Gagal membaca FB2: ${e.localizedMessage ?: "format tidak didukung"}."
            )
        }
    }

    private data class OpfInfo(
        val title: String,
        val author: String,
        val spineHrefs: List<String>,
        val coverHref: String?
    )

    private fun extractOpfPath(containerBytes: ByteArray): String? {
        return try {
            val parser = xmlFactoryNsAware.newPullParser()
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
        var coverId: String? = null
        var coverHrefByProperty: String? = null
        val manifest = mutableMapOf<String, String>()
        val manifestMedia = mutableMapOf<String, String>()
        val spineIds = mutableListOf<String>()
        try {
            val parser = xmlFactoryNsAware.newPullParser()
            parser.setInput(ByteArrayInputStream(opfBytes), "UTF-8")
            var event = parser.eventType
            var currentTag = ""
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        currentTag = parser.name.lowercase(Locale.ROOT)
                        when (currentTag) {
                            "meta" -> {
                                val nameAttr = parser.getAttributeValue(null, "name")
                                val contentAttr = parser.getAttributeValue(null, "content")
                                if (nameAttr.equals("cover", ignoreCase = true) && !contentAttr.isNullOrBlank()) {
                                    coverId = contentAttr
                                }
                            }
                            "item" -> {
                                val id = parser.getAttributeValue(null, "id")
                                val href = parser.getAttributeValue(null, "href")
                                val mediaType = parser.getAttributeValue(null, "media-type").orEmpty()
                                val props = parser.getAttributeValue(null, "properties").orEmpty()
                                if (!id.isNullOrBlank() && !href.isNullOrBlank()) {
                                    manifest[id] = href
                                    manifestMedia[id] = mediaType
                                    if (props.contains("cover-image", ignoreCase = true)) {
                                        coverHrefByProperty = href
                                    }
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
        val resolvedCover = coverHrefByProperty
            ?: coverId?.let { manifest[it] }
            ?: manifest.entries.firstOrNull { (id, href) ->
                manifestMedia[id].orEmpty().startsWith("image/") &&
                    (id.contains("cover", ignoreCase = true) || href.contains("cover", ignoreCase = true))
            }?.value
        return OpfInfo(title, author, spineHrefs, resolvedCover)
    }

    /**
     * Fast, non-backtracking HTML stripper & paragraph extractor so large novels parse in milliseconds.
     */
    private fun extractChapterFromHtml(index: Int, htmlBytes: ByteArray): BookChapter {
        val raw = String(htmlBytes, Charsets.UTF_8)
        val withoutBlocks = stripTagBlock(stripTagBlock(stripTagBlock(raw, "script"), "style"), "head")

        val h1Start = withoutBlocks.indexOf("<h1", ignoreCase = true)
            .takeIf { it >= 0 }
            ?: withoutBlocks.indexOf("<h2", ignoreCase = true)
        val chapterTitle = if (h1Start >= 0) {
            val openEnd = withoutBlocks.indexOf('>', h1Start)
            val closeStart = if (openEnd > 0) withoutBlocks.indexOf("</h", openEnd, ignoreCase = true) else -1
            if (openEnd > 0 && closeStart > openEnd && closeStart - openEnd < 260) {
                decodeHtmlEntitiesFast(stripAllTagsFast(withoutBlocks.substring(openEnd + 1, closeStart)))
                    .replace('\n', ' ')
                    .replace(WHITESPACE_REGEX, " ")
                    .trim()
                    .takeIf { it.isNotBlank() && it.length < 140 }
                    ?: "Bagian ${index + 1}"
            } else "Bagian ${index + 1}"
        } else "Bagian ${index + 1}"

        // Insert blank lines at block boundaries before decoding entities
        val normalized = withoutBlocks
            .replace("</p>", "\n\n", ignoreCase = true)
            .replace("</div>", "\n\n", ignoreCase = true)
            .replace("</h1>", "\n\n", ignoreCase = true)
            .replace("</h2>", "\n\n", ignoreCase = true)
            .replace("</h3>", "\n\n", ignoreCase = true)
            .replace("</blockquote>", "\n\n", ignoreCase = true)
            .replace("<br/>", "\n", ignoreCase = true)
            .replace("<br />", "\n", ignoreCase = true)
            .replace("<br>", "\n", ignoreCase = true)

        val stripped = stripAllTagsFast(normalized)
        val decoded = decodeHtmlEntitiesFast(stripped)
        val paragraphs = decoded
            .split("\n")
            .mapNotNull { rawLine ->
                val cleaned = rawLine.replace(INLINE_SPACE_REGEX, " ").trim()
                if (cleaned.length >= 2) cleaned else null
            }

        return BookChapter(index = index, title = chapterTitle, paragraphs = paragraphs)
    }

    private fun stripTagBlock(input: String, tagName: String): String {
        val lower = input.lowercase(Locale.ROOT)
        val openToken = "<$tagName"
        val closeToken = "</$tagName>"
        val sb = StringBuilder(input.length)
        var cursor = 0
        while (cursor < input.length) {
            val start = lower.indexOf(openToken, cursor)
            if (start < 0) {
                sb.append(input, cursor, input.length)
                break
            }
            sb.append(input, cursor, start)
            val end = lower.indexOf(closeToken, start)
            cursor = if (end >= 0) end + closeToken.length else input.length
        }
        return sb.toString()
    }

    private fun stripAllTagsFast(input: String): String {
        val sb = StringBuilder(input.length)
        var i = 0
        val len = input.length
        while (i < len) {
            val ch = input[i]
            if (ch == '<') {
                // Only treat as HTML/XML tag if followed by letter, '/', '!', or '?'
                val next = if (i + 1 < len) input[i + 1] else ' '
                val looksLikeTag = next.isLetter() || next == '/' || next == '!' || next == '?'
                if (looksLikeTag) {
                    val closeIdx = input.indexOf('>', i + 1)
                    if (closeIdx > i && closeIdx - i <= 200) {
                        i = closeIdx + 1
                        continue
                    }
                }
            }
            sb.append(ch)
            i++
        }
        return sb.toString()
    }

    private fun decodeHtmlEntitiesFast(input: String): String {
        if ('&' !in input) return input
        val sb = StringBuilder(input.length)
        var i = 0
        val len = input.length
        while (i < len) {
            val ch = input[i]
            if (ch == '&') {
                val semi = input.indexOf(';', i + 1)
                if (semi in (i + 2)..(i + 12)) {
                    val entity = input.substring(i + 1, semi)
                    val decoded: String? = when {
                        entity.startsWith("#x", ignoreCase = true) ->
                            entity.substring(2).toIntOrNull(16)?.let { code ->
                                if (code in 1..0x10FFFF) String(Character.toChars(code)) else null
                            }
                        entity.startsWith("#") ->
                            entity.substring(1).toIntOrNull(10)?.let { code ->
                                if (code in 1..0x10FFFF) String(Character.toChars(code)) else null
                            }
                        else -> when (entity) {
                            "amp" -> "&"
                            "lt" -> "<"
                            "gt" -> ">"
                            "quot" -> "\""
                            "apos" -> "'"
                            "nbsp" -> " "
                            "mdash" -> "—"
                            "ndash" -> "–"
                            "hellip" -> "…"
                            "lsquo" -> "‘"
                            "rsquo" -> "’"
                            "ldquo" -> "“"
                            "rdquo" -> "”"
                            "copy" -> "©"
                            else -> null
                        }
                    }
                    if (decoded != null) {
                        sb.append(decoded)
                        i = semi + 1
                        continue
                    }
                }
            }
            sb.append(ch)
            i++
        }
        return sb.toString()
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
