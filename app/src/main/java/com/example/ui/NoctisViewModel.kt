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
import com.example.data.BookChapter
import com.example.data.BookEngine
import com.example.data.BookRecord
import com.example.data.DataUiState
import com.example.data.DiscoveredLocalBook
import com.example.data.HighlightColorKey
import com.example.data.LocalAiKeyStore
import com.example.data.LocalLibraryStore
import com.example.data.NoctisRepository
import com.example.data.ParsedBookContent
import com.example.data.ReaderPreferences
import com.example.data.ReadingSession
import com.example.data.ReadingStatus
import com.example.data.RefreshRateMode
import com.example.data.ScannedFolder
import com.example.data.TtsController
import com.example.data.TtsUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.util.Locale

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

/**
 * Local-first ViewModel:
 * - Launches instantaneously with an empty local library (no login wall, no eager Firestore listeners).
 * - Uses true lazy per-chapter EPUB loading (max 3 chapters in RAM).
 * - Cloud sync with Google Sign-In is strictly optional and manual.
 */
class NoctisViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: NoctisRepository = NoctisRepository(application)
) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val localStore = LocalLibraryStore(appContext)
    private val localAiKeyStore = LocalAiKeyStore(appContext)
    val ttsController = TtsController(appContext, viewModelScope)
    val ttsState: StateFlow<TtsUiState> = ttsController.state

    // Optional cloud authentication state (nullable; app works 100% offline without login)
    private val _cloudUser = MutableStateFlow<FirebaseUser?>(Firebase.auth.currentUser)
    val cloudUser: StateFlow<FirebaseUser?> = _cloudUser.asStateFlow()

    private val authStateListener = FirebaseAuth.AuthStateListener { auth ->
        _cloudUser.value = auth.currentUser
    }

    val customApiKeyState: StateFlow<String> = localAiKeyStore.apiKeyFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = ""
        )

    val refreshRateModeState: StateFlow<RefreshRateMode> = localAiKeyStore.refreshRateModeFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = RefreshRateMode.AUTO
        )

    private val aiRepository = AiAnnotationRepository(
        customApiKeyProvider = { customApiKeyState.value }
    )

    private val _apiKeyTestStatus = MutableStateFlow<String?>(null)
    val apiKeyTestStatus: StateFlow<String?> = _apiKeyTestStatus.asStateFlow()

    private val _isTestingApiKey = MutableStateFlow(false)
    val isTestingApiKey: StateFlow<Boolean> = _isTestingApiKey.asStateFlow()

    val booksState: StateFlow<DataUiState<List<BookRecord>>> = combine(
        localStore.isLoaded,
        localStore.books
    ) { loaded, list ->
        if (!loaded) DataUiState.Loading else DataUiState.Success(list)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = DataUiState.Loading
    )

    val annotationsState: StateFlow<DataUiState<List<AnnotationRecord>>> = combine(
        localStore.isLoaded,
        localStore.annotations
    ) { loaded, list ->
        if (!loaded) DataUiState.Loading else DataUiState.Success(list)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = DataUiState.Loading
    )

    val sessionsState: StateFlow<DataUiState<List<ReadingSession>>> = combine(
        localStore.isLoaded,
        localStore.sessions
    ) { loaded, list ->
        if (!loaded) DataUiState.Loading else DataUiState.Success(list)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = DataUiState.Loading
    )

    val foldersState: StateFlow<DataUiState<List<ScannedFolder>>> = combine(
        localStore.isLoaded,
        localStore.folders
    ) { loaded, list ->
        if (!loaded) DataUiState.Loading else DataUiState.Success(list)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = DataUiState.Loading
    )

    val preferencesState: StateFlow<ReaderPreferences> = localStore.preferences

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

    private val _activeChapterIndex = MutableStateFlow(0)
    val activeChapterIndex: StateFlow<Int> = _activeChapterIndex.asStateFlow()

    private val _activeChapterContent = MutableStateFlow<BookChapter?>(null)
    val activeChapterContent: StateFlow<BookChapter?> = _activeChapterContent.asStateFlow()

    private val _isChapterLoading = MutableStateFlow(false)
    val isChapterLoading: StateFlow<Boolean> = _isChapterLoading.asStateFlow()

    private val _pendingJumpParagraph = MutableStateFlow<Int?>(null)
    val pendingJumpParagraph: StateFlow<Int?> = _pendingJumpParagraph.asStateFlow()

    private val _isContentLoading = MutableStateFlow(false)
    val isContentLoading: StateFlow<Boolean> = _isContentLoading.asStateFlow()

    private val _isSyncingNow = MutableStateFlow(false)
    val isSyncingNow: StateFlow<Boolean> = _isSyncingNow.asStateFlow()

    private val _cacheSizeBytes = MutableStateFlow(0L)
    val cacheSizeBytes: StateFlow<Long> = _cacheSizeBytes.asStateFlow()

    private val _coverVersion = MutableStateFlow(0)
    val coverVersion: StateFlow<Int> = _coverVersion.asStateFlow()

    private var progressDebounceJob: Job? = null
    private var openBookJob: Job? = null
    private var loadChapterJob: Job? = null
    private var coverExtractionJob: Job? = null
    private var aiJob: Job? = null
    private var sessionStartMillis: Long = 0L
    private var sessionStartPage: Int = 0
    private var sessionLatestPage: Int = 0
    private var sessionTotalPages: Int = 1
    private var sessionLatestChapter: Int = 0
    private var sessionTotalChapters: Int = 1
    private var sessionLatestChapterTitle: String = ""
    private var hasPendingProgressFlush: Boolean = false
    private var loadedTtsKey: String? = null

    init {
        Firebase.auth.addAuthStateListener(authStateListener)
        viewModelScope.launch {
            localStore.ensureLoaded()
            BookEngine.warmCoverCache(appContext)
            _coverVersion.value += 1
            _cacheSizeBytes.value = BookEngine.getCacheSizeBytes(appContext)
        }
    }

    private fun scheduleCoverExtraction(items: List<DiscoveredLocalBook>) {
        coverExtractionJob?.cancel()
        if (items.isEmpty()) return
        coverExtractionJob = viewModelScope.launch(Dispatchers.IO) {
            var extractedSinceEmit = 0
            var processed = 0
            for (item in items.take(30)) {
                if (_activeBook.value != null) break
                if (item.sizeBytes > 15L * 1024L * 1024L && item.extension == "epub") continue
                val saved = BookEngine.ensureCoverForDiscovered(appContext, item)
                if (saved != null) {
                    extractedSinceEmit++
                    if (extractedSinceEmit >= 3) {
                        _coverVersion.value += 1
                        extractedSinceEmit = 0
                    }
                }
                processed++
                if (processed < items.size) delay(120L)
            }
            if (extractedSinceEmit > 0) {
                _coverVersion.value += 1
            }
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
                String.format(Locale.US, "%.1f MB", freed / (1024f * 1024f))
            } else {
                "${freed / 1024L} KB"
            }
            _syncMessage.value = if (freed > 0L) {
                "Cache dibersihkan ($mbText dikosongkan). Progres & sampul tetap aman."
            } else {
                "Cache sudah bersih."
            }
        }
    }

    fun clearSyncMessage() {
        _syncMessage.value = null
    }

    fun consumePendingJumpParagraph() {
        _pendingJumpParagraph.value = null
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

    fun setRefreshRateMode(mode: RefreshRateMode) {
        viewModelScope.launch {
            localAiKeyStore.saveRefreshRateMode(mode)
        }
    }

    /**
     * Strictly optional manual cloud sync when user chooses to sign in with Google in Profil.
     */
    fun syncWithCloudOptional() {
        val user = Firebase.auth.currentUser
        if (user == null) {
            _syncMessage.value = "Masuk dengan Google terlebih dahulu di tab Profil jika ingin cadangan cloud."
            return
        }
        viewModelScope.launch {
            _isSyncingNow.value = true
            try {
                // 1) Pull remote snapshot once & merge into local library
                val remoteRes = repository.fetchRemoteSnapshotOnce()
                remoteRes.getOrNull()?.let { snap ->
                    localStore.mergeRemoteSnapshot(
                        remoteBooks = snap.books,
                        remoteAnnotations = snap.annotations,
                        remoteSessions = snap.sessions,
                        remoteFolders = snap.folders,
                        remotePrefs = snap.preferences
                    )
                }
                // 2) Push local library books & prefs up to cloud
                val localBooks = localStore.books.value
                if (localBooks.isNotEmpty()) {
                    repository.upsertLocalBooksBatch(localBooks)
                }
                repository.savePreferences(localStore.preferences.value)
                _syncMessage.value = "Sinkronisasi cloud opsional selesai."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _syncMessage.value = "Sinkronisasi gagal: ${e.localizedMessage ?: "periksa koneksi internet"}"
            } finally {
                _isSyncingNow.value = false
            }
        }
    }

    fun openBook(book: BookRecord, autoStartTts: Boolean = false) {
        openBookJob?.cancel()
        loadChapterJob?.cancel()
        coverExtractionJob?.cancel()
        loadedTtsKey = null
        ttsController.clearQueue()
        if (_activeBook.value?.id != book.id) {
            BookEngine.clearPdfBitmaps()
        }
        _activeBook.value = book
        _activeBookContent.value = null
        _activeChapterContent.value = null
        _activeChapterIndex.value = book.currentChapter.coerceAtLeast(0)
        _pendingJumpParagraph.value = null
        _isContentLoading.value = true
        _isChapterLoading.value = false

        sessionStartMillis = System.currentTimeMillis()
        sessionStartPage = book.currentPage
        sessionLatestPage = book.currentPage
        sessionLatestChapter = book.currentChapter.coerceAtLeast(0)
        sessionLatestChapterTitle = book.chapterTitle

        openBookJob = viewModelScope.launch {
            val content = try {
                withTimeout(25_000L) {
                    BookEngine.loadBookContent(appContext, book)
                }
            } catch (_: TimeoutCancellationException) {
                ParsedBookContent(
                    title = book.title,
                    author = book.author,
                    chapters = emptyList(),
                    isError = true,
                    errorMessage = "Waktu muat habis. Periksa akses berkas atau coba lagi."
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
                when {
                    content.isPdf -> {
                        sessionTotalPages = content.pdfPageCount.coerceAtLeast(1)
                        sessionTotalChapters = 1
                    }
                    content.isLazyEpub -> {
                        val totalCh = content.epubChapters.size.coerceAtLeast(1)
                        val startIdx = content.initialChapterIndex.coerceIn(0, totalCh - 1)
                        val firstCh = content.initialChapter ?: BookChapter(startIdx, "Bab ${startIdx + 1}", emptyList())
                        _activeChapterIndex.value = startIdx
                        _activeChapterContent.value = firstCh
                        sessionLatestChapter = startIdx
                        sessionTotalChapters = totalCh
                        sessionTotalPages = totalCh
                        sessionLatestChapterTitle = firstCh.title
                        // Keep initial paragraph inside new single-chapter bounds
                        if (startIdx != book.currentChapter) {
                            sessionLatestPage = 0
                        }
                        launch {
                            localStore.updateReadingProgress(
                                bookId = book.id,
                                currentPage = sessionLatestPage,
                                totalPages = firstCh.paragraphs.size.coerceAtLeast(1),
                                currentChapter = startIdx,
                                totalChapters = totalCh,
                                chapterTitle = firstCh.title
                            )
                        }
                    }
                    else -> {
                        val totalCh = content.chapters.size.coerceAtLeast(1)
                        val startIdx = book.currentChapter.coerceIn(0, totalCh - 1)
                        val firstCh = content.chapters[startIdx]
                        _activeChapterIndex.value = startIdx
                        _activeChapterContent.value = firstCh
                        sessionLatestChapter = startIdx
                        sessionTotalChapters = totalCh
                        sessionTotalPages = totalCh
                        sessionLatestChapterTitle = firstCh.title
                        launch {
                            localStore.updateReadingProgress(
                                bookId = book.id,
                                currentPage = book.currentPage.coerceIn(0, (firstCh.paragraphs.size - 1).coerceAtLeast(0)),
                                totalPages = firstCh.paragraphs.size.coerceAtLeast(1),
                                currentChapter = startIdx,
                                totalChapters = totalCh,
                                chapterTitle = firstCh.title
                            )
                        }
                    }
                }
            }

            if (autoStartTts && !content.isPdf && !content.isError) {
                playTtsFrom(sessionLatestPage)
            }
        }
    }

    fun loadChapter(chapterIndex: Int, targetParagraph: Int = 0) {
        val book = _activeBook.value ?: return
        val content = _activeBookContent.value ?: return
        if (content.isPdf || content.isError) return

        val totalCh = if (content.isLazyEpub) content.epubChapters.size else content.chapters.size
        if (totalCh <= 0) return
        val safeIdx = chapterIndex.coerceIn(0, totalCh - 1)

        if (safeIdx == _activeChapterIndex.value && _activeChapterContent.value != null) {
            _pendingJumpParagraph.value = targetParagraph.coerceAtLeast(0)
            return
        }

        loadChapterJob?.cancel()
        loadedTtsKey = null
        ttsController.clearQueue()
        _isChapterLoading.value = true

        loadChapterJob = viewModelScope.launch {
            val chapter = if (content.isLazyEpub) {
                BookEngine.loadEpubChapter(safeIdx)
                    ?: BookChapter(safeIdx, content.epubChapters.getOrNull(safeIdx)?.title ?: "Bab ${safeIdx + 1}", emptyList())
            } else {
                content.chapters.getOrNull(safeIdx)
                    ?: BookChapter(safeIdx, "Bab ${safeIdx + 1}", emptyList())
            }

            _activeChapterIndex.value = safeIdx
            _activeChapterContent.value = chapter
            _pendingJumpParagraph.value = targetParagraph.coerceIn(0, (chapter.paragraphs.size - 1).coerceAtLeast(0))
            _isChapterLoading.value = false

            sessionLatestChapter = safeIdx
            sessionLatestPage = targetParagraph.coerceAtLeast(0)
            sessionTotalChapters = totalCh
            sessionTotalPages = chapter.paragraphs.size.coerceAtLeast(1)
            sessionLatestChapterTitle = chapter.title

            localStore.updateReadingProgress(
                bookId = book.id,
                currentPage = sessionLatestPage,
                totalPages = sessionTotalPages,
                currentChapter = safeIdx,
                totalChapters = totalCh,
                chapterTitle = chapter.title
            )
        }
    }

    private fun ensureTtsQueueLoadedThen(preferredIndex: Int? = null, action: () -> Unit) {
        val book = _activeBook.value ?: return
        val content = _activeBookContent.value ?: return
        val chapter = _activeChapterContent.value ?: return
        if (content.isPdf || content.isError || chapter.paragraphs.isEmpty()) return
        val ttsKey = "${book.id}#${chapter.index}"
        if (loadedTtsKey == ttsKey && ttsController.hasQueue()) {
            action()
            return
        }
        val startIdx = (preferredIndex ?: sessionLatestPage)
            .coerceIn(0, chapter.paragraphs.lastIndex)
        ttsController.setQueue(chapter.paragraphs, startIdx)
        loadedTtsKey = ttsKey
        action()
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
        loadChapterJob?.cancel()
        aiJob?.cancel()
        progressDebounceJob?.cancel()
        loadedTtsKey = null
        ttsController.clearQueue()
        BookEngine.clearPdfBitmaps()
        viewModelScope.launch {
            BookEngine.releasePdfSession()
            BookEngine.releaseEpubSession()
        }
        val book = _activeBook.value
        val startMs = sessionStartMillis
        if (book != null && book.id.isNotBlank() && hasPendingProgressFlush) {
            val pageToFlush = sessionLatestPage
            val totalToFlush = sessionTotalPages.coerceAtLeast(1)
            val chToFlush = sessionLatestChapter
            val totalChToFlush = sessionTotalChapters.coerceAtLeast(1)
            val chTitleToFlush = sessionLatestChapterTitle
            hasPendingProgressFlush = false
            viewModelScope.launch {
                localStore.updateReadingProgress(
                    bookId = book.id,
                    currentPage = pageToFlush,
                    totalPages = totalToFlush,
                    currentChapter = chToFlush,
                    totalChapters = totalChToFlush,
                    chapterTitle = chTitleToFlush
                )
            }
        }
        if (book != null && startMs > 0L) {
            val durationSec = ((System.currentTimeMillis() - startMs) / 1000L).toInt()
            val pagesDelta = kotlin.math.abs(sessionLatestPage - sessionStartPage)
                .coerceAtLeast(if (durationSec >= 20) 1 else 0)
            if (durationSec >= 10) {
                viewModelScope.launch {
                    localStore.logSession(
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
        _activeChapterContent.value = null
        _pendingJumpParagraph.value = null
        _isChapterLoading.value = false
        _aiState.value = AiUiState.Idle
    }

    fun onReadingPositionChanged(
        book: BookRecord,
        currentPage: Int,
        totalPages: Int,
        currentChapter: Int,
        totalChapters: Int,
        chapterTitle: String
    ) {
        sessionLatestPage = currentPage
        val safeTotal = totalPages.coerceAtLeast(1)
        val safeTotalCh = totalChapters.coerceAtLeast(1)
        sessionTotalPages = safeTotal
        sessionLatestChapter = currentChapter
        sessionTotalChapters = safeTotalCh
        sessionLatestChapterTitle = chapterTitle
        hasPendingProgressFlush = true
        progressDebounceJob?.cancel()
        progressDebounceJob = viewModelScope.launch {
            delay(800L)
            hasPendingProgressFlush = false
            localStore.updateReadingProgress(
                bookId = book.id,
                currentPage = currentPage,
                totalPages = safeTotal,
                currentChapter = currentChapter,
                totalChapters = safeTotalCh,
                chapterTitle = chapterTitle
            )
        }
    }

    fun toggleFavorite(book: BookRecord) {
        viewModelScope.launch {
            localStore.toggleFavorite(book.id)
        }
    }

    fun markBookStatus(book: BookRecord, status: ReadingStatus) {
        viewModelScope.launch {
            localStore.markStatus(book.id, status)
            _syncMessage.value = when (status) {
                ReadingStatus.FINISHED -> "\"${book.title}\" ditandai selesai."
                ReadingStatus.READING -> "\"${book.title}\" dipindahkan ke sedang dibaca."
                ReadingStatus.WANT_TO_READ -> "\"${book.title}\" dipindahkan ke daftar baca."
            }
        }
    }

    fun deleteBook(book: BookRecord) {
        if (_activeBook.value?.id == book.id && book.id.isNotBlank()) {
            closeBook()
        }
        viewModelScope.launch {
            localStore.deleteBook(book.id)
            _syncMessage.value = "\"${book.title}\" dihapus dari daftar (file asli tetap aman)."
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
                        "pdf" -> "PDF"
                        "epub" -> "ePub"
                        "txt", "md" -> "Teks"
                        "fb2" -> "FB2"
                        "html", "htm" -> "HTML"
                        else -> "Buku"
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
                val imported = localStore.upsertBooks(records)
                localStore.saveFolder(
                    displayName = folderName,
                    treeUri = treeUri.toString(),
                    bookCount = imported
                )
                _scanStatus.value = ScanStatus(
                    isScanning = false,
                    discoveredCount = imported,
                    message = if (imported > 0) {
                        "$imported buku dari \"$folderName\" siap dibaca."
                    } else {
                        "Tidak ada file buku (.epub, .pdf, .txt, .md, .html, .fb2) di \"$folderName\"."
                    }
                )
                _syncMessage.value = _scanStatus.value.message
                scheduleCoverExtraction(discovered)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("NoctisVM", "Folder scan failed", e)
                _scanStatus.value = ScanStatus(
                    isScanning = false,
                    message = "Gagal memindai folder: ${e.localizedMessage ?: "akses ditolak"}"
                )
                _syncMessage.value = _scanStatus.value.message
            }
        }
    }

    fun rescanSavedFolder(folder: ScannedFolder) {
        val uri = try { Uri.parse(folder.treeUri) } catch (_: Exception) { return }
        scanSafFolder(uri)
    }

    fun removeFolder(folder: ScannedFolder) {
        viewModelScope.launch {
            localStore.deleteFolder(folder.id)
        }
    }

    fun importDocuments(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _scanStatus.value = ScanStatus(isScanning = true, message = "Menambahkan ${uris.size} dokumen…")
            val discoveredList = mutableListOf<DiscoveredLocalBook>()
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
                    "pdf" -> "PDF"
                    "epub" -> "ePub"
                    "txt", "md" -> "Teks"
                    "fb2" -> "FB2"
                    "html", "htm" -> "HTML"
                    else -> "Buku"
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
            val imported = localStore.upsertBooks(records)
            _scanStatus.value = ScanStatus(
                isScanning = false,
                discoveredCount = imported,
                message = if (imported > 0) {
                    "$imported buku siap dibaca."
                } else {
                    "Format file belum didukung. Gunakan .epub, .pdf, .txt, .md, .html, atau .fb2."
                }
            )
            _syncMessage.value = _scanStatus.value.message
            scheduleCoverExtraction(discoveredList)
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
            localStore.addAnnotation(
                AnnotationRecord(
                    bookId = bookId,
                    bookTitle = bookTitle,
                    chapterTitle = chapterTitle,
                    pageNumber = pageNumber,
                    excerpt = excerpt.trim().take(2000),
                    note = note.trim().take(2000),
                    category = category.name,
                    highlightColor = color.name
                )
            )
            _syncMessage.value = "Anotasi tersimpan di perangkat."
        }
    }

    fun deleteAnnotation(id: String) {
        viewModelScope.launch {
            localStore.deleteAnnotation(id)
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
            } catch (_: TimeoutCancellationException) {
                _aiState.value = AiUiState.Error("Waktu tunggu AI habis. Periksa koneksi lalu coba lagi.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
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
            } catch (_: TimeoutCancellationException) {
                _aiState.value = AiUiState.Error("Waktu tunggu ringkasan AI habis. Silakan coba kembali.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiState.value = AiUiState.Error(e.localizedMessage ?: "Gagal meringkas bab dengan AI.")
            }
        }
    }

    fun updatePreferences(transform: (ReaderPreferences) -> ReaderPreferences) {
        viewModelScope.launch {
            localStore.updatePreferences(transform)
        }
    }

    override fun onCleared() {
        super.onCleared()
        Firebase.auth.removeAuthStateListener(authStateListener)
        aiJob?.cancel()
        ttsController.release()
        BookEngine.clearPdfBitmaps()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            BookEngine.releasePdfSession()
            BookEngine.releaseEpubSession()
        }
    }
}
