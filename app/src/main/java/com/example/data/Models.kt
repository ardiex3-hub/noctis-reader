package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class BookFormat(val label: String) {
    EPUB("ePub"),
    PDF("PDF"),
    CLASSIC("Klasik");

    companion object {
        fun fromRaw(raw: String?): BookFormat =
            entries.firstOrNull { it.name == raw } ?: EPUB
    }
}

enum class ReadingStatus(val label: String) {
    READING("Sedang Dibaca"),
    FINISHED("Selesai"),
    WANT_TO_READ("Daftar Baca");

    companion object {
        fun fromRaw(raw: String?): ReadingStatus =
            entries.firstOrNull { it.name == raw } ?: WANT_TO_READ
    }
}

enum class AnnotationCategory(val label: String) {
    AI_INSIGHT("AI Insight"),
    AI_SUMMARY("Ringkasan AI"),
    HIGHLIGHT("Sorotan"),
    VOCABULARY("Kosakata"),
    QUESTION("Refleksi");

    companion object {
        fun fromRaw(raw: String?): AnnotationCategory =
            entries.firstOrNull { it.name == raw } ?: HIGHLIGHT
    }
}

enum class HighlightColorKey(val label: String) {
    GOLD("Emas"),
    EMERALD("Zamrud"),
    AMBER("Amber"),
    SAPPHIRE("Safir"),
    ROSE("Mawar");

    companion object {
        fun fromRaw(raw: String?): HighlightColorKey =
            entries.firstOrNull { it.name == raw } ?: GOLD
    }
}

enum class ReaderThemeMode(val label: String) {
    OBSIDIAN("Obsidian"),
    SEPIA("Sepia"),
    DUSK("Senja"),
    PAPER("Kertas");

    companion object {
        fun fromRaw(raw: String?): ReaderThemeMode =
            entries.firstOrNull { it.name == raw } ?: OBSIDIAN
    }
}

enum class ReaderFontKey(val label: String) {
    LORA("Lora"),
    PLAYFAIR("Playfair"),
    JAKARTA("Jakarta");

    companion object {
        fun fromRaw(raw: String?): ReaderFontKey =
            entries.firstOrNull { it.name == raw } ?: LORA
    }
}

@Keep
@IgnoreExtraProperties
data class BookRecord(
    @DocumentId val id: String = "",
    val title: String = "",
    val author: String = "",
    val format: String = BookFormat.EPUB.name,
    val category: String = "Umum",
    val coverKey: String = "midnight",
    val localUri: String = "",
    val fileName: String = "",
    val fileSizeBytes: Long = 0L,
    val totalPages: Int = 1,
    val currentPage: Int = 0,
    val progressPercent: Double = 0.0,
    val currentChapter: Int = 0,
    val chapterTitle: String = "",
    val favorite: Boolean = false,
    val bundledKey: String = "",
    val lastDevice: String = "",
    val readingStatus: String = ReadingStatus.WANT_TO_READ.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val lastReadAt: Timestamp? = null
) {
    val parsedFormat: BookFormat get() = BookFormat.fromRaw(format)
    val parsedStatus: ReadingStatus get() = ReadingStatus.fromRaw(readingStatus)
    val displayFormatBadge: String
        get() {
            val ext = fileName.substringAfterLast('.', "").lowercase()
            return when (ext) {
                "pdf" -> "PDF"
                "epub" -> "ePub"
                "txt" -> "TXT"
                "md" -> "MD"
                "html", "htm" -> "HTML"
                "fb2" -> "FB2"
                else -> when (parsedFormat) {
                    BookFormat.PDF -> "PDF"
                    BookFormat.EPUB -> "ePub"
                    BookFormat.CLASSIC -> "DOC"
                }
            }
        }
    val isPdfFile: Boolean
        get() = parsedFormat == BookFormat.PDF || fileName.lowercase().endsWith(".pdf")
}

@Keep
@IgnoreExtraProperties
data class AnnotationRecord(
    @DocumentId val id: String = "",
    val bookId: String = "",
    val bookTitle: String = "",
    val chapterTitle: String = "",
    val pageNumber: Int = 0,
    val excerpt: String = "",
    val note: String = "",
    val category: String = AnnotationCategory.HIGHLIGHT.name,
    val highlightColor: String = HighlightColorKey.GOLD.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedCategory: AnnotationCategory get() = AnnotationCategory.fromRaw(category)
    val parsedColor: HighlightColorKey get() = HighlightColorKey.fromRaw(highlightColor)
}

@Keep
@IgnoreExtraProperties
data class ReadingSession(
    @DocumentId val id: String = "",
    val bookId: String = "",
    val bookTitle: String = "",
    val category: String = "Umum",
    val dateKey: String = "",
    val durationSeconds: Int = 0,
    val pagesRead: Int = 0,
    val wordsRead: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ScannedFolder(
    @DocumentId val id: String = "",
    val displayName: String = "",
    val treeUri: String = "",
    val bookCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReaderPreferences(
    val themeMode: String = ReaderThemeMode.OBSIDIAN.name,
    val fontFamily: String = ReaderFontKey.LORA.name,
    val fontSizeSp: Double = 18.0,
    val lineHeightMultiplier: Double = 1.65,
    val marginDp: Double = 24.0,
    val warmthLevel: Double = 0.14,
    val brightness: Double = 0.92,
    val dailyGoalMinutes: Int = 30,
    val ttsRate: Double = 1.0,
    val ttsPitch: Double = 1.0,
    val keepScreenOn: Boolean = true,
    val pdfNightInvert: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedTheme: ReaderThemeMode get() = ReaderThemeMode.fromRaw(themeMode)
    val parsedFont: ReaderFontKey get() = ReaderFontKey.fromRaw(fontFamily)
}

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

data class BookChapter(
    val index: Int,
    val title: String,
    val paragraphs: List<String>
)

data class EpubChapterRef(
    val index: Int,
    val title: String,
    val entryName: String
)

data class ParsedBookContent(
    val title: String,
    val author: String,
    val chapters: List<BookChapter>,
    val isPdf: Boolean = false,
    val pdfPageCount: Int = 0,
    val pdfAspectRatios: List<Float> = emptyList(),
    val isLazyEpub: Boolean = false,
    val epubChapters: List<EpubChapterRef> = emptyList(),
    val initialChapterIndex: Int = 0,
    val initialChapter: BookChapter? = null,
    val isError: Boolean = false,
    val errorMessage: String = ""
)

data class AiAnnotationResult(
    val summary: String,
    val insight: String,
    val vocabulary: List<String>,
    val reflectionQuestion: String,
    val suggestedColor: HighlightColorKey
)
