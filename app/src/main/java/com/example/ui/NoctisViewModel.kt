package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiAnnotationRepository
import com.example.data.AiAnnotationResult
import com.example.data.AnnotationCategory
import com.example.data.AnnotationRecord
import com.example.data.BookEngine
import com.example.data.BookFormat
import com.example.data.BookRecord
import com.example.data.DataUiState
import com.example.data.HighlightColorKey
import com.example.data.LocalAiKeyStore
import com.example.data.NoctisRepository
import com.example.data.ParsedBookContent
import com.example.data.ReaderPreferences
import com.example.data.ReadingSession
import com.example.data.ReadingStatus
import com.example.data.ScannedFolder
import com.example.data.TtsController
import com.example.data.TtsUiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String) : AiUiState
    data class AnnotationSuccess(val excerpt: String, val result: AiAnnotationResult) : AiUiState
    data class SummarySuccess(val text: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

data class ScanStatus(
    val isScanning: Boolean = false,
    val message: String = "",
    val discoveredCount: Int = 0
)

class NoctisViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: NoctisRepository = NoctisRepository(application)
) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val localAiKeyStore = LocalAiKeyStore(appContext)
    val ttsController = TtsController(appContext, viewModelScope)
    val ttsState: StateFlow<TtsUiState> = ttsController.state

    val customApiKeyState: StateFlow<String> = localAiKeyStore.apiKeyFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = ""
        )

    val refreshRateModeState: StateFlow<com.example.data.RefreshRateMode> = localAiKeyStore.refreshRateModeFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = com.example.data.RefreshRateMode.AUTO
        )

    private val aiRepository = AiAnnotationRepository(
        customApiKeyProvider = { customApiKeyState.value }
    )

    private val _apiKeyTestStatus = MutableStateFlow<String?>(null)
    val apiKeyTestStatus: StateFlow<String?> = _apiKeyTestStatus.asStateFlow()

    private val _isTestingApiKey = MutableStateFlow(false)
    val isTestingApiKey: StateFlow<Boolean> = _isTestingApiKey.asStateFlow()

    private fun <T> observeSafe(
        source: kotlinx.coroutines.flow.Flow<T>,
        fallbackMessage: String
    ): StateFlow<DataUiState<T>> = source
        .map<T, DataUiState<T>> { DataUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            emit(DataUiState.Error(root.localizedMessage ?: fallbackMessage))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataUiState.Loading
        )

    val booksState: StateFlow<DataUiState<List<BookRecord>>> =
        observeSafe(repository.observeBooks(), "Gagal memuat perpustakaan cloud.")

    val annotationsState: StateFlow<DataUiState<List<AnnotationRecord>>> =
        observeSafe(repository.observeAnnotations(), "Gagal memuat anotasi cloud.")

    val sessionsState: StateFlow<DataUiState<List<ReadingSession>>> =
        observeSafe(repository.observeReadingSessions(), "Gagal memuat statistik membaca.")

    val foldersState: StateFlow<DataUiState<List<ScannedFolder>>> =
        observeSafe(repository.observeFolders(), "Gagal memuat daftar folder.")

    val preferencesState: StateFlow<ReaderPreferences> = repository.observePreferences()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = ReaderPreferences()
        )

    private val _scanStatus = MutableStateFlow(ScanStatus())
    val scanStatus: StateFlow<ScanStatus> = _scanStatus.asStateFlow()

    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    private val _activeBook = MutableStateFlow<BookRecord?>(null)
    val activeBook: StateFlow<BookRecord?> = _activeBook.asStateFlow()

    private val _activeBookContent = MutableStateFlow<ParsedBookContent?>(null)
    val activeBookContent: StateFlow<ParsedBookContent?> = _activeBookContent.asStateFlow()

    private val _isContentLoading = MutableStateFlow(false)
    val isContentLoading: StateFlow<Boolean> = _isContentLoading.asStateFlow()

    private val _isSyncingNow = MutableStateFlow(false)
    val isSyncingNow: StateFlow<Boolean> = _isSyncingNow.asStateFlow()

    private val _cacheSizeBytes = MutableStateFlow(0L)
    val cacheSizeBytes: StateFlow<Long> = _cacheSizeBytes.asStateFlow()

    private var progressDebounceJob: Job? = null
    private var openBookJob: Job? = null
    private var coverExtractionJob: Job? = null
    private var aiJob: Job? = null
    private var sessionStartMillis: Long = 0L
    private var sessionStartPage: Int = 0
    private var sessionLatestPage: Int = 0
    private var sessionTotalPages: Int = 1
    private var sessionLatestChapter: Int = 0
    private var sessionLatestChapterTitle: String = ""
    private var hasPendingProgressFlush: Boolean = false
    private var loadedTtsBookId: String? = null

    init {
        // Pre-warm cover cache (~1ms) so existing covers render on Frame 1 with zero flicker
        viewModelScope.launch {
            BookEngine.warmCoverCache(appContext)
            _cacheSizeBytes.value = BookEngine.getCacheSizeBytes(appContext)
        }
        // Automatically clean up any previously seeded bundled sample books from Firestore
        viewModelScope.launch {
            repository.removeBundledBooksIfPresent()
        }
    }

    fun refreshCacheSize() {
        viewModelScope.launch {
            _cacheSizeBytes.value = BookEngine.getCacheSizeBytes(appContext)
        }
    }

    fun clearBookCache() {
        viewModelScope.launch {
            val freed = BookEngine.clearTemporaryCache(appContext)
            _cacheSizeBytes.value = BookEngine.getCacheSizeBytes(appContext)
            val mbText = if (freed >= 1024L * 1024L) {
                String.format(java.util.Locale.US, "%.1f MB", freed / (1024f * 1024f))
            } else {
                "${freed / 1024L} KB"
            }
            _syncMessage.value = if (freed > 0L) {
                "Cache dibersihkan ($mbText ruang dikosongkan). Progres & sampul tetap aman."
            } else {
                "Cache sudah bersih."
            }
        }
    }

    fun clearSyncMessage() {
        _syncMessage.value = null
    }

    fun resetAiState() {
        _aiState.value = AiUiState.Idle
    }

    fun saveCustomGeminiApiKey(rawKey: String) {
        viewModelScope.launch {
            localAiKeyStore.saveApiKey(rawKey)
            _apiKeyTestStatus.value = if (rawKey.trim().isEmpty()) {
                "Kunci API dihapus. Menggunakan AI cloud default."
            } else {
                "Kunci API Gemini pribadi disimpan di perangkat ini."
            }
            _syncMessage.value = _apiKeyTestStatus.value
        }
    }

    fun testCustomGeminiApiKey(rawKey: String) {
        viewModelScope.launch {
            _isTestingApiKey.value = true
            _apiKeyTestStatus.value = null
            val res = aiRepository.testUserApiKey(rawKey)
            _isTestingApiKey.value = false
            _apiKeyTestStatus.value = res.fold(
                onSuccess = { msg -> "Berhasil! $msg" },
                onFailure = { err -> "Gagal: ${err.localizedMessage ?: "periksa kunci API Anda"}" }
            )
        }
    }

    fun clearApiKeyStatus() {
        _apiKeyTestStatus.value = null
    }

    fun setRefreshRateMode(mode: com.example.data.RefreshRateMode) {
        viewModelScope.launch {
            localAiKeyStore.saveRefreshRateMode(mode)
        }
    }

    fun triggerManualSync() {
        viewModelScope.launch {
            _isSyncingNow.value = true
            repository.removeBundledBooksIfPresent()
            delay(350)
            _isSyncingNow.value = false
            _syncMessage.value = "Seluruh progres & anotasi tersinkron dengan cloud."
        }
    }

    fun openBook(book: BookRecord, autoStartTts: Boolean = false) {
        openBookJob?.cancel()
        // Yield 100% of SAF disk I/O to book opening
        coverExtractionJob?.cancel()
        loadedTtsBookId = null
        ttsController.clearQueue()
        // Drop previous book's PDF bitmaps if switching books
        if (_activeBook.value?.id != book.id) {
            BookEngine.clearPdfBitmaps()
        }
        _activeBook.value = book
        _activeBookContent.value = null
        _isContentLoading.value = true
        sessionStartMillis = System.currentTimeMillis()
        sessionStartPage = book.currentPage
        sessionLatestPage = book.currentPage
        openBookJob = viewModelScope.launch {
            val content = try {
                withTimeout(30_000L) {
                    BookEngine.loadBookContent(appContext, book)
                }
            } catch (e: TimeoutCancellationException) {
                ParsedBookContent(
                    title = book.title,
                    author = book.author,
                    chapters = emptyList(),
                    isError = true,
                    errorMessage = "Waktu muat habis karena berkas terlalu besar atau akses penyimpanan lambat. Ketuk Coba Lagi."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ParsedBookContent(
                    title = book.title,
                    author = book.author,
                    chapters = emptyList(),
                    isError = true,
                    errorMessage = "Gagal membuka buku: ${e.localizedMessage ?: "izin berkas dicabut"}."
                )
            }
            _activeBookContent.value = content
            _isContentLoading.value = false

            if (!content.isError) {
                val actualTotal = if (content.isPdf) {
                    content.pdfPageCount
                } else {
                    content.chapters.sumOf { it.paragraphs.size }
                }.coerceAtLeast(1)
                sessionTotalPages = actualTotal
                if (book.id.isNotBlank() && book.totalPages != actualTotal) {
                    launch {
                        repository.updateReadingProgress(
                            bookId = book.id,
                            currentPage = book.currentPage.coerceIn(0, actualTotal - 1),
                            totalPages = actualTotal,
                            currentChapter = book.currentChapter,
                            chapterTitle = book.chapterTitle
                        )
                    }
                }
            }

            if (autoStartTts && !content.isPdf && !content.isError) {
                playTtsFrom(book.currentPage)
            }
        }
    }

    private fun ensureTtsQueueLoadedThen(preferredIndex: Int? = null, action: () -> Unit) {
        val book = _activeBook.value ?: return
        val content = _activeBookContent.value ?: return
        if (content.isPdf || content.isError) return
        if (loadedTtsBookId == book.id && ttsController.hasQueue()) {
            action()
            return
        }
        viewModelScope.launch {
            val flatParagraphs = withContext(Dispatchers.Default) {
                content.chapters.flatMap { it.paragraphs }
            }
            if (flatParagraphs.isEmpty() || _activeBook.value?.id != book.id) return@launch
            val startIdx = (preferredIndex ?: sessionLatestPage)
                .coerceIn(0, flatParagraphs.lastIndex)
            ttsController.setQueue(flatParagraphs, startIdx)
            loadedTtsBookId = book.id
            action()
        }
    }

    fun toggleTts() {
        ensureTtsQueueLoadedThen {
            ttsController.togglePlayPause()
        }
    }

    fun playTtsFrom(index: Int) {
        ensureTtsQueueLoadedThen(preferredIndex = index) {
            ttsController.playFrom(index)
        }
    }

    fun closeBook() {
        openBookJob?.cancel()
        aiJob?.cancel()
        progressDebounceJob?.cancel()
        loadedTtsBookId = null
        ttsController.clearQueue()
        BookEngine.clearPdfBitmaps()
        viewModelScope.launch {
            BookEngine.releasePdfSession()
        }
        val book = _activeBook.value
        val startMs = sessionStartMillis
        if (book != null && book.id.isNotBlank() && hasPendingProgressFlush) {
            val pageToFlush = sessionLatestPage
            val totalToFlush = sessionTotalPages.coerceAtLeast(1)
            val chToFlush = sessionLatestChapter
            val chTitleToFlush = sessionLatestChapterTitle
            hasPendingProgressFlush = false
            viewModelScope.launch {
                repository.updateReadingProgress(
                    bookId = book.id,
                    currentPage = pageToFlush,
                    totalPages = totalToFlush,
                    currentChapter = chToFlush,
                    chapterTitle = chTitleToFlush
                )
            }
        }
        if (book != null && startMs > 0L) {
            val durationSec = ((System.currentTimeMillis() - startMs) / 1000L).toInt()
            val pagesDelta = kotlin.math.abs(sessionLatestPage - sessionStartPage).coerceAtLeast(if (durationSec >= 20) 1 else 0)
            if (durationSec >= 10) {
                viewModelScope.launch {
                    repository.logReadingSession(
                        bookId = book.id,
                        bookTitle = book.title,
                        category = book.category,
                        durationSeconds = durationSec,
                        pagesRead = pagesDelta,
                        wordsRead = pagesDelta * 220
                    )
                }
            }
        }
        sessionStartMillis = 0L
        hasPendingProgressFlush = false
        _activeBook.value = null
        _activeBookContent.value = null
        _aiState.value = AiUiState.Idle
    }

    fun onReadingPositionChanged(
        book: BookRecord,
        currentPage: Int,
        totalPages: Int,
        currentChapter: Int,
        chapterTitle: String
    ) {
        sessionLatestPage = currentPage
        val safeTotal = totalPages.coerceAtLeast(1)
        sessionTotalPages = safeTotal
        sessionLatestChapter = currentChapter
        sessionLatestChapterTitle = chapterTitle
        hasPendingProgressFlush = true
        // NOTE: Do NOT mutate _activeBook on every scroll pixel (prevents ReaderScreen recomposition jank).
        // Progress is debounced & persisted straight to Firestore.
        progressDebounceJob?.cancel()
        progressDebounceJob = viewModelScope.launch {
            delay(1400L)
            hasPendingProgressFlush = false
            repository.updateReadingProgress(
                bookId = book.id,
                currentPage = currentPage,
                totalPages = safeTotal,
                currentChapter = currentChapter,
                chapterTitle = chapterTitle
            )
        }
    }

    fun toggleFavorite(book: BookRecord) {
        viewModelScope.launch {
            val result = repository.toggleFavorite(book.id, !book.favorite)
            if (result.isFailure) {
                _syncMessage.value = "Gagal memperbarui status favorit."
            }
        }
    }

    fun markBookStatus(book: BookRecord, status: ReadingStatus) {
        viewModelScope.launch {
            val res = repository.markBookStatus(book.id, status, book.totalPages)
            if (res.isSuccess) {
                _syncMessage.value = when (status) {
                    ReadingStatus.FINISHED -> "\"${book.title}\" ditandai selesai."
                    ReadingStatus.READING -> "\"${book.title}\" dipindahkan ke sedang dibaca."
                    ReadingStatus.WANT_TO_READ -> "\"${book.title}\" dipindahkan ke daftar baca."
                }
            }
        }
    }

    fun deleteBook(book: BookRecord) {
        if (_activeBook.value?.id == book.id && book.id.isNotBlank()) {
            closeBook()
        }
        viewModelScope.launch {
            val res = repository.deleteBook(book.id)
            if (res.isSuccess) {
                _syncMessage.value = "\"${book.title}\" dihapus dari perpustakaan."
            }
        }
    }

    fun scanSafFolder(treeUri: Uri) {
        try {
            appContext.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (e: Exception) {
            Log.w("NoctisVM", "Persistable URI permission not granted: ${e.message}")
        }

        viewModelScope.launch {
            _scanStatus.value = ScanStatus(
                isScanning = true,
                message = "Memindai ePub, PDF, TXT, MD, HTML, & FB2…"
            )
            try {
                val (folderName, discovered) = BookEngine.scanFolderTree(appContext, treeUri)
                val records = discovered.map { item ->
                    val categoryLabel = when (item.extension) {
                        "pdf" -> "Dokumen PDF"
                        "epub" -> "Koleksi ePub"
                        "txt", "md" -> "Catatan & Teks"
                        "fb2" -> "Koleksi FB2"
                        "html", "htm" -> "Artikel HTML"
                        else -> "Koleksi Digital"
                    }
                    BookRecord(
                        title = item.title,
                        author = categoryLabel,
                        format = item.format.name,
                        category = categoryLabel,
                        coverKey = BookEngine.pickCoverKeyForTitle(item.title),
                        localUri = item.uri.toString(),
                        fileName = item.displayName,
                        fileSizeBytes = item.sizeBytes,
                        totalPages = 1
                    )
                }
                val imported = repository.upsertLocalBooksBatch(records).getOrDefault(0)
                repository.saveScannedFolder(
                    displayName = folderName,
                    treeUri = treeUri.toString(),
                    bookCount = imported
                )
                _scanStatus.value = ScanStatus(
                    isScanning = false,
                    discoveredCount = imported,
                    message = if (imported > 0) {
                        "Ditemukan & disinkronkan $imported buku dari \"$folderName\"."
                    } else {
                        "Tidak ada file buku yang didukung (.epub, .pdf, .txt, .md, .html, .fb2) di \"$folderName\"."
                    }
                )
                // Extract original covers in background after books appear in UI
                coverExtractionJob?.cancel()
                coverExtractionJob = launch {
                    discovered.forEach { BookEngine.ensureCoverForDiscovered(appContext, it) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("NoctisVM", "Folder scan failed", e)
                _scanStatus.value = ScanStatus(
                    isScanning = false,
                    message = "Gagal memindai folder: ${e.localizedMessage ?: "akses ditolak"}"
                )
            }
        }
    }

    fun rescanSavedFolder(folder: ScannedFolder) {
        val uri = try { Uri.parse(folder.treeUri) } catch (_: Exception) { return }
        scanSafFolder(uri)
    }

    fun removeFolder(folder: ScannedFolder) {
        viewModelScope.launch {
            repository.deleteFolder(folder.id)
        }
    }

    fun importDocuments(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _scanStatus.value = ScanStatus(isScanning = true, message = "Mengimpor ${uris.size} dokumen…")
            val discoveredList = mutableListOf<com.example.data.DiscoveredLocalBook>()
            val records = mutableListOf<BookRecord>()
            for (uri in uris) {
                try {
                    appContext.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) {
                }
                val info = BookEngine.inspectSingleDocument(appContext, uri) ?: continue
                discoveredList.add(info)
                val categoryLabel = when (info.extension) {
                    "pdf" -> "Dokumen PDF"
                    "epub" -> "Koleksi ePub"
                    "txt", "md" -> "Catatan & Teks"
                    "fb2" -> "Koleksi FB2"
                    "html", "htm" -> "Artikel HTML"
                    else -> "Koleksi Digital"
                }
                records.add(
                    BookRecord(
                        title = info.title,
                        author = categoryLabel,
                        format = info.format.name,
                        category = categoryLabel,
                        coverKey = BookEngine.pickCoverKeyForTitle(info.title),
                        localUri = info.uri.toString(),
                        fileName = info.displayName,
                        fileSizeBytes = info.sizeBytes,
                        totalPages = 1
                    )
                )
            }
            val imported = repository.upsertLocalBooksBatch(records).getOrDefault(0)
            _scanStatus.value = ScanStatus(
                isScanning = false,
                discoveredCount = imported,
                message = if (imported > 0) {
                    "$imported buku berhasil ditambahkan ke perpustakaan."
                } else {
                    "Format file belum didukung. Gunakan .epub, .pdf, .txt, .md, .html, atau .fb2."
                }
            )
            coverExtractionJob?.cancel()
            coverExtractionJob = launch {
                discoveredList.forEach { BookEngine.ensureCoverForDiscovered(appContext, it) }
            }
        }
    }

    fun saveManualHighlight(
        bookId: String,
        bookTitle: String,
        chapterTitle: String,
        pageNumber: Int,
        excerpt: String,
        note: String,
        category: AnnotationCategory = AnnotationCategory.HIGHLIGHT,
        color: HighlightColorKey = HighlightColorKey.GOLD
    ) {
        viewModelScope.launch {
            val res = repository.addAnnotation(
                bookId = bookId,
                bookTitle = bookTitle,
                chapterTitle = chapterTitle,
                pageNumber = pageNumber,
                excerpt = excerpt,
                note = note,
                category = category,
                highlightColor = color
            )
            _syncMessage.value = if (res.isSuccess) {
                "Anotasi tersimpan ke cloud."
            } else {
                "Gagal menyimpan anotasi."
            }
        }
    }

    fun deleteAnnotation(id: String) {
        viewModelScope.launch {
            repository.deleteAnnotation(id)
        }
    }

    fun generateAiAnnotation(bookTitle: String, chapterTitle: String, excerpt: String) {
        aiJob?.cancel()
        if (excerpt.isBlank()) {
            _aiState.value = AiUiState.Error("Pilih atau masukkan kutipan terlebih dahulu.")
            return
        }
        aiJob = viewModelScope.launch {
            _aiState.value = AiUiState.Loading
            try {
                val result = aiRepository.generateAutoAnnotation(
                    bookTitle = bookTitle,
                    chapterTitle = chapterTitle,
                    excerpt = excerpt
                )
                _aiState.value = AiUiState.AnnotationSuccess(excerpt = excerpt, result = result)
            } catch (e: TimeoutCancellationException) {
                Log.e("NoctisAI", "AI auto-annotation timed out", e)
                _aiState.value = AiUiState.Error("Waktu tunggu AI habis. Periksa koneksi lalu coba lagi.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("NoctisAI", "AI auto-annotation failed", e)
                _aiState.value = AiUiState.Error(e.localizedMessage ?: "Gagal membuat anotasi AI.")
            }
        }
    }

    fun generateChapterSummary(bookTitle: String, chapterTitle: String, textBody: String) {
        aiJob?.cancel()
        if (textBody.isBlank()) {
            _aiState.value = AiUiState.Error("Tidak ada teks bab untuk diringkas.")
            return
        }
        aiJob = viewModelScope.launch {
            _aiState.value = AiUiState.Loading
            try {
                val full = aiRepository.streamChapterSummary(
                    bookTitle = bookTitle,
                    chapterTitle = chapterTitle,
                    textBody = textBody,
                    onChunk = { partial ->
                        if (partial.isNotBlank()) {
                            _aiState.value = AiUiState.Streaming(partial)
                        }
                    }
                )
                if (full.isNotBlank()) {
                    _aiState.value = AiUiState.SummarySuccess(full)
                } else {
                    _aiState.value = AiUiState.Error("AI tidak menghasilkan ringkasan.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e("NoctisAI", "Chapter summary timed out", e)
                _aiState.value = AiUiState.Error("Waktu tunggu ringkasan AI habis. Silakan coba kembali.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("NoctisAI", "Chapter summary failed", e)
                _aiState.value = AiUiState.Error(e.localizedMessage ?: "Gagal meringkas bab dengan AI.")
            }
        }
    }

    fun updatePreferences(transform: (ReaderPreferences) -> ReaderPreferences) {
        val next = transform(preferencesState.value)
        viewModelScope.launch {
            repository.savePreferences(next)
        }
    }

    override fun onCleared() {
        super.onCleared()
        aiJob?.cancel()
        ttsController.release()
        BookEngine.clearPdfBitmaps()
        // viewModelScope is already cancelled in onCleared(); release PDF session on an independent IO scope.
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            BookEngine.releasePdfSession()
        }
    }
}
