package com.example.data

import android.content.Context
import android.os.Build
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NoctisRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")

    private fun currentDeviceLabel(): String {
        val model = Build.MODEL?.trim().orEmpty()
        val manufacturer = Build.MANUFACTURER?.trim().orEmpty()
        val raw = if (model.startsWith(manufacturer, ignoreCase = true)) model else "$manufacturer $model"
        return raw.trim().ifBlank { "Perangkat Android" }.take(95)
    }

    private fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun <T> Flow<T>.handleFirestoreErrors(
        uid: String,
        operation: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val toLog = firestoreError ?: (error as? Exception)
        if (toLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(toLog, operation, path)
        }
        throw error
    }

    fun observeBooks(): Flow<List<BookRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/books"
        emitAll(
            db.collection("users").document(uid).collection("books")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BookRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).filter { it.bundledKey.isBlank() && !it.id.startsWith("bundled_") }
                        .sortedWith(
                            compareByDescending<BookRecord> { it.lastReadAt?.toDate()?.time ?: 0L }
                                .thenByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                        )
                }
                .handleFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAnnotations(): Flow<List<AnnotationRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/annotations"
        emitAll(
            db.collection("users").document(uid).collection("annotations")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AnnotationRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .handleFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeReadingSessions(): Flow<List<ReadingSession>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/readingSessions"
        emitAll(
            db.collection("users").document(uid).collection("readingSessions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ReadingSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .handleFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeFolders(): Flow<List<ScannedFolder>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/folders"
        emitAll(
            db.collection("users").document(uid).collection("folders")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ScannedFolder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .handleFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observePreferences(): Flow<ReaderPreferences> = flow {
        val uid = requireUserId()
        val path = "users/$uid/preferences/reader"
        emitAll(
            db.collection("users").document(uid)
                .collection("preferences").document("reader")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        ReaderPreferences::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: ReaderPreferences()
                }
                .handleFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    suspend fun removeBundledBooksIfPresent(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/books"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("books")
            val snapshot = colRef.get().await()
            val bundledDocs = snapshot.documents.filter { doc ->
                doc.id.startsWith("bundled_") || !doc.getString("bundledKey").isNullOrBlank()
            }
            if (bundledDocs.isEmpty()) return Result.success(Unit)
            val batch = db.batch()
            bundledDocs.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertLocalBook(book: BookRecord): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/books"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("books")
            val stableId = sanitizeDocId(
                book.fileName.ifBlank { book.title }.lowercase(Locale.ROOT)
            )
            val docRef = colRef.document(stableId)
            docPath = docRef.path
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                val updateMap = mutableMapOf<String, Any>(
                    "title" to book.title.ifBlank { "Buku Tanpa Judul" }.take(200),
                    "author" to book.author.take(120),
                    "localUri" to book.localUri.take(1000),
                    "fileName" to book.fileName.take(255),
                    "fileSizeBytes" to book.fileSizeBytes.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updateMap).await()
            } else {
                val payload = mapOf(
                    "title" to book.title.ifBlank { "Buku Tanpa Judul" }.take(200),
                    "author" to book.author.take(120),
                    "format" to book.parsedFormat.name,
                    "category" to book.category.ifBlank { "Pustaka Lokal" }.take(60),
                    "coverKey" to book.coverKey.ifBlank { "midnight" }.take(60),
                    "localUri" to book.localUri.take(1000),
                    "fileName" to book.fileName.take(255),
                    "fileSizeBytes" to book.fileSizeBytes.coerceAtLeast(0L),
                    "totalPages" to book.totalPages.coerceIn(1, 50000),
                    "currentPage" to 0,
                    "progressPercent" to 0.0,
                    "currentChapter" to 0,
                    "chapterTitle" to "",
                    "favorite" to false,
                    "lastDevice" to currentDeviceLabel(),
                    "readingStatus" to ReadingStatus.WANT_TO_READ.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { value -> value != null }
                docRef.set(payload).await()
            }
            Result.success(stableId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Batch-upserts imported local books using a single collection snapshot and chunked WriteBatch
     * (turns 50+ sequential Firestore round-trips into < 1 second).
     */
    suspend fun upsertLocalBooksBatch(books: List<BookRecord>): Result<Int> {
        if (books.isEmpty()) return Result.success(0)
        val docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/books"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("books")
            val existingIds = colRef.get().await().documents.mapTo(mutableSetOf()) { it.id }
            val deviceLabel = currentDeviceLabel()
            val deduplicated = books.distinctBy {
                sanitizeDocId(it.fileName.ifBlank { it.title }.lowercase(Locale.ROOT))
            }
            var totalWritten = 0
            for (chunk in deduplicated.chunked(400)) {
                val batch = db.batch()
                for (book in chunk) {
                    val stableId = sanitizeDocId(
                        book.fileName.ifBlank { book.title }.lowercase(Locale.ROOT)
                    )
                    val docRef = colRef.document(stableId)
                    if (existingIds.contains(stableId)) {
                        val updateMap = mapOf<String, Any>(
                            "title" to book.title.ifBlank { "Buku Tanpa Judul" }.take(200),
                            "author" to book.author.take(120),
                            "localUri" to book.localUri.take(1000),
                            "fileName" to book.fileName.take(255),
                            "fileSizeBytes" to book.fileSizeBytes.coerceAtLeast(0L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        batch.update(docRef, updateMap)
                    } else {
                        val payload = mapOf(
                            "title" to book.title.ifBlank { "Buku Tanpa Judul" }.take(200),
                            "author" to book.author.take(120),
                            "format" to book.parsedFormat.name,
                            "category" to book.category.ifBlank { "Pustaka Lokal" }.take(60),
                            "coverKey" to book.coverKey.ifBlank { "midnight" }.take(60),
                            "localUri" to book.localUri.take(1000),
                            "fileName" to book.fileName.take(255),
                            "fileSizeBytes" to book.fileSizeBytes.coerceAtLeast(0L),
                            "totalPages" to book.totalPages.coerceIn(1, 50000),
                            "currentPage" to 0,
                            "progressPercent" to 0.0,
                            "currentChapter" to 0,
                            "chapterTitle" to "",
                            "favorite" to false,
                            "lastDevice" to deviceLabel,
                            "readingStatus" to ReadingStatus.WANT_TO_READ.name,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        batch.set(docRef, payload)
                    }
                    totalWritten++
                }
                batch.commit().await()
            }
            Result.success(totalWritten)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateReadingProgress(
        bookId: String,
        currentPage: Int,
        totalPages: Int,
        currentChapter: Int,
        chapterTitle: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/books/$bookId"
        return try {
            val uid = requireUserId()
            require(bookId.isNotBlank())
            val safeTotal = totalPages.coerceIn(1, 50000)
            val safePage = currentPage.coerceIn(0, (safeTotal - 1).coerceAtLeast(0))
            val percent = if (safeTotal <= 1) {
                100.0
            } else {
                ((safePage.toDouble() / (safeTotal - 1).toDouble()) * 100.0).coerceIn(0.0, 100.0)
            }
            val status = if (percent >= 98.0) ReadingStatus.FINISHED.name else ReadingStatus.READING.name
            val docRef = db.collection("users").document(uid).collection("books").document(bookId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "totalPages" to safeTotal,
                    "currentPage" to safePage,
                    "progressPercent" to percent,
                    "currentChapter" to currentChapter.coerceIn(0, 5000),
                    "chapterTitle" to chapterTitle.take(200),
                    "readingStatus" to status,
                    "lastDevice" to currentDeviceLabel(),
                    "lastReadAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleFavorite(bookId: String, favorite: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/books/$bookId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("books").document(bookId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "favorite" to favorite,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markBookStatus(bookId: String, status: ReadingStatus, totalPages: Int): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/books/$bookId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("books").document(bookId)
            docPath = docRef.path
            val update = mutableMapOf<String, Any>(
                "readingStatus" to status.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (status == ReadingStatus.FINISHED) {
                update["currentPage"] = totalPages.coerceIn(1, 50000)
                update["progressPercent"] = 100.0
            } else if (status == ReadingStatus.WANT_TO_READ) {
                update["currentPage"] = 0
                update["progressPercent"] = 0.0
            }
            docRef.update(update).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteBook(bookId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/books/$bookId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("books").document(bookId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addAnnotation(
        bookId: String,
        bookTitle: String,
        chapterTitle: String,
        pageNumber: Int,
        excerpt: String,
        note: String,
        category: AnnotationCategory,
        highlightColor: HighlightColorKey
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/annotations"
        return try {
            val uid = requireUserId()
            val trimmedExcerpt = excerpt.trim().take(2000)
            require(trimmedExcerpt.isNotEmpty()) { "Kutipan tidak boleh kosong." }
            val docRef = db.collection("users").document(uid).collection("annotations").document()
            docPath = docRef.path
            val payload = mapOf(
                "bookId" to bookId.take(128).ifBlank { "manual" },
                "bookTitle" to bookTitle.take(200),
                "chapterTitle" to chapterTitle.take(200),
                "pageNumber" to pageNumber.coerceIn(0, 50000),
                "excerpt" to trimmedExcerpt,
                "note" to note.trim().take(2000),
                "category" to category.name,
                "highlightColor" to highlightColor.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAnnotation(annotationId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/annotations/$annotationId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("annotations").document(annotationId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun logReadingSession(
        bookId: String,
        bookTitle: String,
        category: String,
        durationSeconds: Int,
        pagesRead: Int,
        wordsRead: Int
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/readingSessions"
        return try {
            if (durationSeconds < 5) return Result.success(Unit)
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("readingSessions").document()
            docPath = docRef.path
            val payload = mapOf(
                "bookId" to bookId.take(128).ifBlank { "session" },
                "bookTitle" to bookTitle.take(200),
                "category" to category.ifBlank { "Umum" }.take(60),
                "dateKey" to todayDateKey(),
                "durationSeconds" to durationSeconds.coerceIn(1, 86400),
                "pagesRead" to pagesRead.coerceIn(0, 5000),
                "wordsRead" to wordsRead.coerceIn(0, 500000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveScannedFolder(
        displayName: String,
        treeUri: String,
        bookCount: Int
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/folders"
        return try {
            val uid = requireUserId()
            val folderId = sanitizeDocId("fld_${treeUri.hashCode().toUInt()}")
            val docRef = db.collection("users").document(uid)
                .collection("folders").document(folderId)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "displayName" to displayName.ifBlank { "Folder Buku" }.take(200),
                        "bookCount" to bookCount.coerceIn(0, 10000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "displayName" to displayName.ifBlank { "Folder Buku" }.take(200),
                        "treeUri" to treeUri.take(1000),
                        "bookCount" to bookCount.coerceIn(0, 10000),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteFolder(folderId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/folders/$folderId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("folders").document(folderId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun savePreferences(prefs: ReaderPreferences): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/preferences/reader"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("preferences").document("reader")
            docPath = docRef.path
            val payload = mapOf(
                "themeMode" to prefs.parsedTheme.name,
                "fontFamily" to prefs.parsedFont.name,
                "fontSizeSp" to prefs.fontSizeSp.coerceIn(12.0, 34.0),
                "lineHeightMultiplier" to prefs.lineHeightMultiplier.coerceIn(1.2, 2.2),
                "marginDp" to prefs.marginDp.coerceIn(12.0, 48.0),
                "warmthLevel" to prefs.warmthLevel.coerceIn(0.0, 0.65),
                "brightness" to prefs.brightness.coerceIn(0.2, 1.0),
                "dailyGoalMinutes" to prefs.dailyGoalMinutes.coerceIn(5, 480),
                "ttsRate" to prefs.ttsRate.coerceIn(0.5, 2.0),
                "ttsPitch" to prefs.ttsPitch.coerceIn(0.6, 1.5),
                "keepScreenOn" to prefs.keepScreenOn,
                "pdfNightInvert" to prefs.pdfNightInvert,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun fetchRemoteSnapshotOnce(): Result<RemoteCloudSnapshot> {
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)
            val booksSnap = userDoc.collection("books").get().await()
            val annsSnap = userDoc.collection("annotations").get().await()
            val sessSnap = userDoc.collection("readingSessions").get().await()
            val fldSnap = userDoc.collection("folders").get().await()
            val prefsSnap = userDoc.collection("preferences").document("reader").get().await()

            val books = booksSnap.toObjects(
                BookRecord::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).filter { it.bundledKey.isBlank() && !it.id.startsWith("bundled_") }
            val anns = annsSnap.toObjects(
                AnnotationRecord::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            val sess = sessSnap.toObjects(
                ReadingSession::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            val folders = fldSnap.toObjects(
                ScannedFolder::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            val prefs = prefsSnap.toObject(
                ReaderPreferences::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            Result.success(RemoteCloudSnapshot(books, anns, sess, folders, prefs))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .replace(Regex("_+"), "_")
            .trim('_')
            .take(80)
        return if (cleaned.isNotEmpty()) "bk_$cleaned" else "bk_${System.currentTimeMillis()}"
    }
}

data class RemoteCloudSnapshot(
    val books: List<BookRecord>,
    val annotations: List<AnnotationRecord>,
    val sessions: List<ReadingSession>,
    val folders: List<ScannedFolder>,
    val preferences: ReaderPreferences?
)

