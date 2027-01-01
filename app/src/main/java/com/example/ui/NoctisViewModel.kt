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
import kotlinx.coroutines.Job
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
    private val repository: NoctisRepository = NoctisRepository(application),
    private val aiRepository: AiAnnotationRepository = AiAnnotationRepository()
) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    val ttsController = TtsController(appContext, viewModelScope)
    val ttsState: StateFlow<TtsUiState> = ttsController.state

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

    private var progressDebounceJob: Job? = null
    private var sessionStartMillis: Long = 0L
    private var sessionStartPage: Int = 0
    private var sessionLatestPage: Int = 0

    init {
        viewModelScope.launch {
            repository.seedBundledBooksIfEmpty()
        }
    }

    fun clearSyncMessage() {
        _syncMessage.value = null
    }

    fun resetAiState() {
        _aiState.value = AiUiState.Idle
    }

    fun triggerManualSync() {
        viewModelScope.launch {
            _isSyncingNow.value = true
            delay(500)
            repository.seedBundledBooksIfEmpty()
            _isSyncingNow.value = false
            _syncMessage.value = "Seluruh progres & anotasi tersinkron dengan cloud."
        }
    }

    fun openBook(book: BookRecord, autoStartTts: Boolean = false) {
        _activeBook.value = book
        _activeBookContent.value = null
        _isContentLoading.value = true
        sessionStartMillis = System.currentTimeMillis()
        sessionStartPage = book.currentPage
        sessionLatestPage = book.currentPage
        viewModelScope.launch {
            val content = BookEngine.loadBookContent(appContext, book)
            _activeBookContent.value = content
            _isContentLoading.value = false

            if (!content.isPdf) {
                val flatParagraphs = content.chapters.flatMap { it.paragraphs }
                ttsController.setQueue(flatParagraphs, book.currentPage.coerceIn(0, (flatParagraphs.size - 1).coerceAtLeast(0)))
                if (autoStartTts && flatParagraphs.isNotEmpty()) {
                    ttsController.playFrom(book.currentPage.coerceIn(0, flatParagraphs.lastIndex))
                }
            }
        }
    }

    fun closeBook() {
        ttsController.pause()
        val book = _activeBook.value
        val startMs = sessionStartMillis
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
        val pct = ((currentPage.toDouble() / safeTotal.toDouble()) * 100.0).coerceIn(0.0, 100.0)
        _activeBook.value = book.copy(
            currentPage = currentPage,
            totalPages = safeTotal,
            progressPercent = pct,
            currentChapter = currentChapter,
            chapterTitle = chapterTitle
        )
        progressDebounceJob?.cancel()
        progressDebounceJob = viewModelScope.launch {
            delay(1200L)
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
                message = "Memindai file ePub dan PDF secara otomatis…"
            )
            try {
                val (folderName, discovered) = BookEngine.scanFolderTree(appContext, treeUri)
                var imported = 0
                for (item in discovered) {
                    val record = BookRecord(
                        title = item.title,
                        author = if (item.format == BookFormat.PDF) "Dokumen PDF" else "Buku ePub",
                        format = item.format.name,
                        category = if (item.format == BookFormat.PDF) "Dokumen PDF" else "Koleksi ePub",
                        coverKey = BookEngine.pickCoverKeyForTitle(item.title),
                        localUri = item.uri.toString(),
                        fileName = item.displayName,
                        fileSizeBytes = item.sizeBytes,
                        totalPages = 1
                    )
                    if (repository.upsertLocalBook(record).isSuccess) {
                        imported++
                    }
                }
                repository.saveScannedFolder(
                    displayName = folderName,
                    treeUri = treeUri.toString(),
                    bookCount = imported
                )
                _scanStatus.value = ScanStatus(
                    isScanning = false,
                    discoveredCount = imported,
                    message = if (imported > 0) {
                        "Ditemukan & disinkronkan $imported buku dari folder \"$folderName\"."
                    } else {
                        "Tidak ada file .epub atau .pdf di dalam folder \"$folderName\"."
                    }
                )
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
            var imported = 0
            for (uri in uris) {
                try {
                    appContext.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) {
                }
                val info = BookEngine.inspectSingleDocument(appContext, uri) ?: continue
                val record = BookRecord(
                    title = info.title,
                    author = if (info.format == BookFormat.PDF) "Dokumen PDF" else "Buku ePub",
                    format = info.format.name,
                    category = if (info.format == BookFormat.PDF) "Dokumen PDF" else "Koleksi ePub",
                    coverKey = BookEngine.pickCoverKeyForTitle(info.title),
                    localUri = info.uri.toString(),
                    fileName = info.displayName,
                    fileSizeBytes = info.sizeBytes,
                    totalPages = 1
                )
                if (repository.upsertLocalBook(record).isSuccess) {
                    imported++
                }
            }
            _scanStatus.value = ScanStatus(
                isScanning = false,
                discoveredCount = imported,
                message = if (imported > 0) {
                    "$imported buku berhasil ditambahkan ke perpustakaan."
                } else {
                    "Format file tidak didukung. Pilih berkas .epub atau .pdf."
                }
            )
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
        if (excerpt.isBlank()) {
            _aiState.value = AiUiState.Error("Pilih atau masukkan kutipan terlebih dahulu.")
            return
        }
        viewModelScope.launch {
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
        if (textBody.isBlank()) {
            _aiState.value = AiUiState.Error("Tidak ada teks bab untuk diringkas.")
            return
        }
        viewModelScope.launch {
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
        ttsController.release()
    }
}
