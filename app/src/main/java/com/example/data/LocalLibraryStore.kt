package com.example.data

import android.content.Context
import android.util.Log
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Ultra-fast, zero-network local-first persistence backed by a single atomic JSON file
 * in app-private filesDir. Zero Firestore latency, zero login wall on startup.
 */
class LocalLibraryStore(context: Context) {

    private val appContext = context.applicationContext
    private val storeFile = File(appContext.filesDir, "noctis_local_library.json")
    private val ioMutex = Mutex()
    private var loaded = false

    private val _books = MutableStateFlow<List<BookRecord>>(emptyList())
    val books: StateFlow<List<BookRecord>> = _books.asStateFlow()

    private val _annotations = MutableStateFlow<List<AnnotationRecord>>(emptyList())
    val annotations: StateFlow<List<AnnotationRecord>> = _annotations.asStateFlow()

    private val _sessions = MutableStateFlow<List<ReadingSession>>(emptyList())
    val sessions: StateFlow<List<ReadingSession>> = _sessions.asStateFlow()

    private val _folders = MutableStateFlow<List<ScannedFolder>>(emptyList())
    val folders: StateFlow<List<ScannedFolder>> = _folders.asStateFlow()

    private val _preferences = MutableStateFlow(ReaderPreferences())
    val preferences: StateFlow<ReaderPreferences> = _preferences.asStateFlow()

    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    suspend fun ensureLoaded() = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            if (loaded) return@withLock
            loaded = true
            try {
                if (storeFile.exists() && storeFile.length() > 2L) {
                    val root = JSONObject(storeFile.readText(Charsets.UTF_8))
                    _books.value = parseBooks(root.optJSONArray("books"))
                    _annotations.value = parseAnnotations(root.optJSONArray("annotations"))
                    _sessions.value = parseSessions(root.optJSONArray("sessions"))
                    _folders.value = parseFolders(root.optJSONArray("folders"))
                    root.optJSONObject("preferences")?.let { _preferences.value = parsePrefs(it) }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed reading local store, starting fresh: ${e.message}")
            } finally {
                _isLoaded.value = true
            }
        }
    }

    private suspend fun persistLocked() {
        try {
            val root = JSONObject().apply {
                put("books", serializeBooks(_books.value))
                put("annotations", serializeAnnotations(_annotations.value))
                put("sessions", serializeSessions(_sessions.value))
                put("folders", serializeFolders(_folders.value))
                put("preferences", serializePrefs(_preferences.value))
            }
            val tmp = File(storeFile.parentFile, "${storeFile.name}.tmp")
            tmp.writeText(root.toString(), Charsets.UTF_8)
            if (storeFile.exists()) storeFile.delete()
            if (!tmp.renameTo(storeFile)) {
                tmp.copyTo(storeFile, overwrite = true)
                tmp.delete()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed persisting local store", e)
        }
    }

    private fun stableBookId(fileName: String, title: String): String {
        val raw = fileName.ifBlank { title }.lowercase(Locale.ROOT)
        val md = MessageDigest.getInstance("MD5").digest(raw.toByteArray(Charsets.UTF_8))
        return "local_" + md.joinToString("") { "%02x".format(it) }.take(20)
    }

    suspend fun upsertBooks(incoming: List<BookRecord>): Int = withContext(Dispatchers.IO) {
        if (incoming.isEmpty()) return@withContext 0
        ioMutex.withLock {
            val map = LinkedHashMap<String, BookRecord>()
            _books.value.forEach { map[it.id] = it }
            val now = Timestamp.now()
            var count = 0
            for (b in incoming) {
                val id = if (b.id.isNotBlank()) b.id else stableBookId(b.fileName, b.title)
                val existing = map[id]
                map[id] = if (existing != null) {
                    existing.copy(
                        title = b.title.ifBlank { existing.title },
                        localUri = b.localUri.ifBlank { existing.localUri },
                        fileName = b.fileName.ifBlank { existing.fileName },
                        fileSizeBytes = if (b.fileSizeBytes > 0L) b.fileSizeBytes else existing.fileSizeBytes,
                        updatedAt = now
                    )
                } else {
                    b.copy(
                        id = id,
                        createdAt = b.createdAt ?: now,
                        updatedAt = now
                    )
                }
                count++
            }
            _books.value = map.values.sortedByDescending { it.lastReadAt?.seconds ?: it.updatedAt?.seconds ?: 0L }
            persistLocked()
            count
        }
    }

    suspend fun updateReadingProgress(
        bookId: String,
        currentPage: Int,
        totalPages: Int,
        currentChapter: Int,
        totalChapters: Int,
        chapterTitle: String
    ) = withContext(Dispatchers.IO) {
        if (bookId.isBlank()) return@withContext
        ioMutex.withLock {
            val now = Timestamp.now()
            val safeTotalUnits = if (totalChapters > 1) totalChapters else totalPages.coerceAtLeast(1)
            val currentUnit = if (totalChapters > 1) currentChapter else currentPage
            val pct = (((currentUnit + 1).toDouble() / safeTotalUnits.toDouble()) * 100.0).coerceIn(0.0, 100.0)
            val status = when {
                pct >= 99.0 && safeTotalUnits > 1 -> ReadingStatus.FINISHED.name
                currentUnit > 0 || currentPage > 0 -> ReadingStatus.READING.name
                else -> ReadingStatus.READING.name
            }
            _books.value = _books.value.map { b ->
                if (b.id != bookId) b else b.copy(
                    currentPage = currentPage.coerceAtLeast(0),
                    totalPages = totalPages.coerceAtLeast(1),
                    currentChapter = currentChapter.coerceAtLeast(0),
                    chapterTitle = chapterTitle,
                    progressPercent = pct,
                    readingStatus = status,
                    lastReadAt = now,
                    updatedAt = now
                )
            }.sortedByDescending { it.lastReadAt?.seconds ?: it.updatedAt?.seconds ?: 0L }
            persistLocked()
        }
    }

    suspend fun toggleFavorite(bookId: String) = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            val now = Timestamp.now()
            _books.value = _books.value.map { b ->
                if (b.id == bookId) b.copy(favorite = !b.favorite, updatedAt = now) else b
            }
            persistLocked()
        }
    }

    suspend fun markStatus(bookId: String, status: ReadingStatus) = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            val now = Timestamp.now()
            _books.value = _books.value.map { b ->
                if (b.id != bookId) b else b.copy(
                    readingStatus = status.name,
                    progressPercent = when (status) {
                        ReadingStatus.FINISHED -> 100.0
                        ReadingStatus.WANT_TO_READ -> 0.0
                        ReadingStatus.READING -> b.progressPercent
                    },
                    currentPage = if (status == ReadingStatus.WANT_TO_READ) 0 else b.currentPage,
                    currentChapter = if (status == ReadingStatus.WANT_TO_READ) 0 else b.currentChapter,
                    updatedAt = now
                )
            }
            persistLocked()
        }
    }

    suspend fun deleteBook(bookId: String) = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            _books.value = _books.value.filterNot { it.id == bookId }
            persistLocked()
        }
    }

    suspend fun saveFolder(displayName: String, treeUri: String, bookCount: Int) = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            val now = Timestamp.now()
            val id = stableBookId(treeUri, displayName)
            val updated = _folders.value.filterNot { it.id == id || it.treeUri == treeUri }.toMutableList()
            updated.add(
                0,
                ScannedFolder(
                    id = id,
                    displayName = displayName,
                    treeUri = treeUri,
                    bookCount = bookCount,
                    createdAt = now,
                    updatedAt = now
                )
            )
            _folders.value = updated
            persistLocked()
        }
    }

    suspend fun deleteFolder(folderId: String) = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            _folders.value = _folders.value.filterNot { it.id == folderId }
            persistLocked()
        }
    }

    suspend fun addAnnotation(record: AnnotationRecord) = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            val now = Timestamp.now()
            val saved = record.copy(
                id = record.id.ifBlank { "ann_${UUID.randomUUID().toString().take(12)}" },
                createdAt = record.createdAt ?: now,
                updatedAt = now
            )
            _annotations.value = listOf(saved) + _annotations.value
            persistLocked()
        }
    }

    suspend fun deleteAnnotation(id: String) = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            _annotations.value = _annotations.value.filterNot { it.id == id }
            persistLocked()
        }
    }

    suspend fun logSession(
        bookId: String,
        bookTitle: String,
        category: String,
        durationSeconds: Int,
        pagesRead: Int,
        wordsRead: Int
    ) = withContext(Dispatchers.IO) {
        if (durationSeconds < 10) return@withContext
        ioMutex.withLock {
            val now = Timestamp.now()
            val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val session = ReadingSession(
                id = "sess_${UUID.randomUUID().toString().take(10)}",
                bookId = bookId,
                bookTitle = bookTitle,
                category = category.ifBlank { "Umum" },
                dateKey = dateKey,
                durationSeconds = durationSeconds,
                pagesRead = pagesRead.coerceAtLeast(0),
                wordsRead = wordsRead.coerceAtLeast(0),
                createdAt = now,
                updatedAt = now
            )
            _sessions.value = (listOf(session) + _sessions.value).take(200)
            persistLocked()
        }
    }

    suspend fun updatePreferences(transform: (ReaderPreferences) -> ReaderPreferences) = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            _preferences.value = transform(_preferences.value).copy(updatedAt = Timestamp.now())
            persistLocked()
        }
    }

    suspend fun mergeRemoteSnapshot(
        remoteBooks: List<BookRecord>,
        remoteAnnotations: List<AnnotationRecord>,
        remoteSessions: List<ReadingSession>,
        remoteFolders: List<ScannedFolder>,
        remotePrefs: ReaderPreferences?
    ) = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            if (remoteBooks.isNotEmpty()) {
                val mergedBooks = LinkedHashMap<String, BookRecord>()
                _books.value.forEach { mergedBooks[it.fileName.ifBlank { it.id }] = it }
                for (rb in remoteBooks) {
                    val key = rb.fileName.ifBlank { rb.id }
                    val local = mergedBooks[key]
                    if (local == null || rb.progressPercent > local.progressPercent) {
                        mergedBooks[key] = local?.copy(
                            currentPage = rb.currentPage,
                            currentChapter = rb.currentChapter,
                            chapterTitle = rb.chapterTitle,
                            progressPercent = rb.progressPercent,
                            readingStatus = rb.readingStatus,
                            favorite = rb.favorite || local.favorite
                        ) ?: rb
                    }
                }
                _books.value = mergedBooks.values.sortedByDescending { it.lastReadAt?.seconds ?: it.updatedAt?.seconds ?: 0L }
            }
            if (remoteAnnotations.isNotEmpty()) {
                val ids = _annotations.value.mapTo(mutableSetOf()) { it.id }
                val extra = remoteAnnotations.filter { it.id.isNotBlank() && it.id !in ids }
                _annotations.value = _annotations.value + extra
            }
            if (remoteSessions.isNotEmpty()) {
                val ids = _sessions.value.mapTo(mutableSetOf()) { it.id }
                val extra = remoteSessions.filter { it.id.isNotBlank() && it.id !in ids }
                _sessions.value = (_sessions.value + extra).take(200)
            }
            if (remoteFolders.isNotEmpty()) {
                val uris = _folders.value.mapTo(mutableSetOf()) { it.treeUri }
                val extra = remoteFolders.filter { it.treeUri !in uris }
                _folders.value = _folders.value + extra
            }
            if (remotePrefs != null) {
                _preferences.value = remotePrefs
            }
            persistLocked()
        }
    }

    private fun serializeBooks(list: List<BookRecord>): JSONArray = JSONArray().apply {
        for (b in list) {
            put(
                JSONObject().apply {
                    put("id", b.id)
                    put("title", b.title)
                    put("author", b.author)
                    put("format", b.format)
                    put("category", b.category)
                    put("coverKey", b.coverKey)
                    put("localUri", b.localUri)
                    put("fileName", b.fileName)
                    put("fileSizeBytes", b.fileSizeBytes)
                    put("totalPages", b.totalPages)
                    put("currentPage", b.currentPage)
                    put("progressPercent", b.progressPercent)
                    put("currentChapter", b.currentChapter)
                    put("chapterTitle", b.chapterTitle)
                    put("favorite", b.favorite)
                    put("readingStatus", b.readingStatus)
                    put("createdAtSec", b.createdAt?.seconds ?: 0L)
                    put("updatedAtSec", b.updatedAt?.seconds ?: 0L)
                    put("lastReadAtSec", b.lastReadAt?.seconds ?: 0L)
                }
            )
        }
    }

    private fun parseBooks(arr: JSONArray?): List<BookRecord> {
        if (arr == null) return emptyList()
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val lastReadSec = o.optLong("lastReadAtSec", 0L)
                val updatedSec = o.optLong("updatedAtSec", 0L)
                val createdSec = o.optLong("createdAtSec", 0L)
                add(
                    BookRecord(
                        id = o.optString("id"),
                        title = o.optString("title"),
                        author = o.optString("author"),
                        format = o.optString("format", BookFormat.EPUB.name),
                        category = o.optString("category", "Umum"),
                        coverKey = o.optString("coverKey", "midnight"),
                        localUri = o.optString("localUri"),
                        fileName = o.optString("fileName"),
                        fileSizeBytes = o.optLong("fileSizeBytes", 0L),
                        totalPages = o.optInt("totalPages", 1),
                        currentPage = o.optInt("currentPage", 0),
                        progressPercent = o.optDouble("progressPercent", 0.0),
                        currentChapter = o.optInt("currentChapter", 0),
                        chapterTitle = o.optString("chapterTitle"),
                        favorite = o.optBoolean("favorite", false),
                        readingStatus = o.optString("readingStatus", ReadingStatus.WANT_TO_READ.name),
                        createdAt = if (createdSec > 0L) Timestamp(createdSec, 0) else null,
                        updatedAt = if (updatedSec > 0L) Timestamp(updatedSec, 0) else null,
                        lastReadAt = if (lastReadSec > 0L) Timestamp(lastReadSec, 0) else null
                    )
                )
            }
        }
    }

    private fun serializeAnnotations(list: List<AnnotationRecord>): JSONArray = JSONArray().apply {
        for (a in list) {
            put(
                JSONObject().apply {
                    put("id", a.id)
                    put("bookId", a.bookId)
                    put("bookTitle", a.bookTitle)
                    put("chapterTitle", a.chapterTitle)
                    put("pageNumber", a.pageNumber)
                    put("excerpt", a.excerpt)
                    put("note", a.note)
                    put("category", a.category)
                    put("highlightColor", a.highlightColor)
                    put("createdAtSec", a.createdAt?.seconds ?: 0L)
                }
            )
        }
    }

    private fun parseAnnotations(arr: JSONArray?): List<AnnotationRecord> {
        if (arr == null) return emptyList()
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val cSec = o.optLong("createdAtSec", 0L)
                add(
                    AnnotationRecord(
                        id = o.optString("id"),
                        bookId = o.optString("bookId"),
                        bookTitle = o.optString("bookTitle"),
                        chapterTitle = o.optString("chapterTitle"),
                        pageNumber = o.optInt("pageNumber", 0),
                        excerpt = o.optString("excerpt"),
                        note = o.optString("note"),
                        category = o.optString("category", AnnotationCategory.HIGHLIGHT.name),
                        highlightColor = o.optString("highlightColor", HighlightColorKey.GOLD.name),
                        createdAt = if (cSec > 0L) Timestamp(cSec, 0) else null
                    )
                )
            }
        }
    }

    private fun serializeSessions(list: List<ReadingSession>): JSONArray = JSONArray().apply {
        for (s in list) {
            put(
                JSONObject().apply {
                    put("id", s.id)
                    put("bookId", s.bookId)
                    put("bookTitle", s.bookTitle)
                    put("category", s.category)
                    put("dateKey", s.dateKey)
                    put("durationSeconds", s.durationSeconds)
                    put("pagesRead", s.pagesRead)
                    put("wordsRead", s.wordsRead)
                }
            )
        }
    }

    private fun parseSessions(arr: JSONArray?): List<ReadingSession> {
        if (arr == null) return emptyList()
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    ReadingSession(
                        id = o.optString("id"),
                        bookId = o.optString("bookId"),
                        bookTitle = o.optString("bookTitle"),
                        category = o.optString("category", "Umum"),
                        dateKey = o.optString("dateKey"),
                        durationSeconds = o.optInt("durationSeconds", 0),
                        pagesRead = o.optInt("pagesRead", 0),
                        wordsRead = o.optInt("wordsRead", 0)
                    )
                )
            }
        }
    }

    private fun serializeFolders(list: List<ScannedFolder>): JSONArray = JSONArray().apply {
        for (f in list) {
            put(
                JSONObject().apply {
                    put("id", f.id)
                    put("displayName", f.displayName)
                    put("treeUri", f.treeUri)
                    put("bookCount", f.bookCount)
                }
            )
        }
    }

    private fun parseFolders(arr: JSONArray?): List<ScannedFolder> {
        if (arr == null) return emptyList()
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    ScannedFolder(
                        id = o.optString("id"),
                        displayName = o.optString("displayName"),
                        treeUri = o.optString("treeUri"),
                        bookCount = o.optInt("bookCount", 0)
                    )
                )
            }
        }
    }

    private fun serializePrefs(p: ReaderPreferences): JSONObject = JSONObject().apply {
        put("themeMode", p.themeMode)
        put("fontFamily", p.fontFamily)
        put("fontSizeSp", p.fontSizeSp)
        put("lineHeightMultiplier", p.lineHeightMultiplier)
        put("marginDp", p.marginDp)
        put("warmthLevel", p.warmthLevel)
        put("brightness", p.brightness)
        put("dailyGoalMinutes", p.dailyGoalMinutes)
        put("ttsRate", p.ttsRate)
        put("ttsPitch", p.ttsPitch)
        put("keepScreenOn", p.keepScreenOn)
        put("pdfNightInvert", p.pdfNightInvert)
    }

    private fun parsePrefs(o: JSONObject): ReaderPreferences = ReaderPreferences(
        themeMode = o.optString("themeMode", ReaderThemeMode.OBSIDIAN.name),
        fontFamily = o.optString("fontFamily", ReaderFontKey.LORA.name),
        fontSizeSp = o.optDouble("fontSizeSp", 18.0),
        lineHeightMultiplier = o.optDouble("lineHeightMultiplier", 1.65),
        marginDp = o.optDouble("marginDp", 24.0),
        warmthLevel = o.optDouble("warmthLevel", 0.14),
        brightness = o.optDouble("brightness", 0.92),
        dailyGoalMinutes = o.optInt("dailyGoalMinutes", 30),
        ttsRate = o.optDouble("ttsRate", 1.0),
        ttsPitch = o.optDouble("ttsPitch", 1.0),
        keepScreenOn = o.optBoolean("keepScreenOn", true),
        pdfNightInvert = o.optBoolean("pdfNightInvert", true)
    )

    companion object {
        private const val TAG = "LocalLibraryStore"
    }
}
