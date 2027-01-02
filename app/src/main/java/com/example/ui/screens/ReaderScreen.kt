package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.NavigateBefore
import androidx.compose.material.icons.rounded.NavigateNext
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AnnotationCategory
import com.example.data.AnnotationRecord
import com.example.data.BookChapter
import com.example.data.BookEngine
import com.example.data.BookRecord
import com.example.data.HighlightColorKey
import com.example.data.ParsedBookContent
import com.example.data.ReaderFontKey
import com.example.data.ReaderPreferences
import com.example.data.ReaderThemeMode
import com.example.data.TtsUiState
import com.example.data.findActivity
import com.example.ui.AiUiState
import com.example.ui.components.highlightColorForKey
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.DuskReaderPalette
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.MutedParchment
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianReaderPalette
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.ReaderPalette
import com.example.ui.theme.SepiaReaderPalette
import com.example.ui.theme.SoftPaperReaderPalette
import com.example.ui.theme.SubtleTaupe
import com.example.ui.theme.WarmGoldBright
import com.example.ui.theme.WarmIvory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Single-chapter ultra-lightweight reader:
 * - Renders ONLY the active chapter's paragraphs (zero giant concatenated flat lists!).
 * - Switching chapters loads strictly 1 entry from ZipFile into a 3-chapter LRU cache.
 * - PDF mode uses zero-copy PdfRenderer with pinch-zoom and night invert.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    book: BookRecord,
    content: ParsedBookContent?,
    activeChapterIndex: Int,
    activeChapter: BookChapter?,
    isChapterLoading: Boolean,
    pendingJumpParagraph: Int?,
    isLoading: Boolean,
    bookAnnotations: List<AnnotationRecord>,
    preferences: ReaderPreferences,
    ttsState: TtsUiState,
    aiState: AiUiState,
    onClose: () -> Unit,
    onRetryLoad: () -> Unit,
    onSelectChapter: (Int, Int) -> Unit,
    onConsumePendingJump: () -> Unit,
    onOpenApiKeySettings: () -> Unit,
    onPositionChanged: (Int, Int, Int, Int, String) -> Unit,
    onUpdatePreferences: ((ReaderPreferences) -> ReaderPreferences) -> Unit,
    onTtsToggle: () -> Unit,
    onTtsPlayFrom: (Int) -> Unit,
    onTtsPrev: () -> Unit,
    onTtsNext: () -> Unit,
    onTtsRateChange: (Float) -> Unit,
    onTtsPitchChange: (Float) -> Unit,
    onTtsSleepTimer: (Int) -> Unit,
    onGenerateAiAnnotation: (String, String, String) -> Unit,
    onGenerateChapterSummary: (String, String, String) -> Unit,
    onSaveAnnotation: (String, String, String, Int, String, String, AnnotationCategory, HighlightColorKey) -> Unit,
    onResetAiState: () -> Unit
) {
    var pdfZoom by remember(book.id) { mutableFloatStateOf(1f) }
    var pdfPanX by remember(book.id) { mutableFloatStateOf(0f) }

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val activity = remember(context) { context.findActivity() }
    DisposableEffect(preferences.keepScreenOn, activity) {
        if (preferences.keepScreenOn) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val palette = when (preferences.parsedTheme) {
        ReaderThemeMode.OBSIDIAN -> ObsidianReaderPalette
        ReaderThemeMode.SEPIA -> SepiaReaderPalette
        ReaderThemeMode.DUSK -> DuskReaderPalette
        ReaderThemeMode.PAPER -> SoftPaperReaderPalette
    }
    val bodyFont = when (preferences.parsedFont) {
        ReaderFontKey.LORA -> LoraFontFamily
        ReaderFontKey.PLAYFAIR -> PlayfairDisplayFontFamily
        ReaderFontKey.JAKARTA -> PlusJakartaSansFontFamily
    }

    var showControls by remember(book.id) { mutableStateOf(true) }
    var isAnnotateMode by remember(book.id) { mutableStateOf(false) }
    var showTypographySheet by remember(book.id) { mutableStateOf(false) }
    var showTtsBar by remember(book.id) { mutableStateOf(ttsState.isPlaying) }
    var showPassageToolSheet by remember(book.id) { mutableStateOf(false) }
    var showTocSheet by remember(book.id) { mutableStateOf(false) }
    var showSearchSheet by remember(book.id) { mutableStateOf(false) }
    var autoScrollEnabled by remember(book.id) { mutableStateOf(false) }

    val view = LocalView.current
    val isImmersiveFullscreen = !showControls && !isAnnotateMode && content != null && !content.isError
    DisposableEffect(isImmersiveFullscreen, activity, view) {
        val window = activity?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (isImmersiveFullscreen) {
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            val w = activity?.window
            if (w != null) {
                WindowCompat.getInsetsController(w, view).show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    BackHandler {
        when {
            isAnnotateMode -> {
                isAnnotateMode = false
                showControls = true
            }
            pdfZoom > 1.05f -> {
                pdfZoom = 1f
                pdfPanX = 0f
            }
            showTtsBar && !ttsState.isPlaying -> showTtsBar = false
            else -> onClose()
        }
    }

    var selectedExcerpt by remember { mutableStateOf("") }
    var selectedChapterTitle by remember { mutableStateOf(book.chapterTitle) }
    var selectedParagraphIndex by remember { mutableIntStateOf(0) }
    var selectedHighlightColor by remember { mutableStateOf(HighlightColorKey.GOLD) }
    var manualNoteInput by remember { mutableStateOf("") }
    var copiedFeedback by remember { mutableStateOf(false) }
    var lastAiQueryExcerpt by remember { mutableStateOf("") }

    var searchQuery by remember(book.id) { mutableStateOf("") }
    var searchMatches by remember(book.id) { mutableStateOf<List<InBookSearchMatch>>(emptyList()) }
    var totalSearchMatches by remember(book.id) { mutableIntStateOf(0) }
    var isSearching by remember(book.id) { mutableStateOf(false) }
    var activeMatchIndex by remember(book.id) { mutableIntStateOf(0) }
    var transientHighlightIndex by remember(book.id) { mutableStateOf<Int?>(null) }

    // Build lightweight ChapterNavItem list without touching chapter HTMLs
    val chapterNavItems = remember(content) {
        when {
            content == null || content.isPdf || content.isError -> emptyList()
            content.isLazyEpub -> {
                val total = content.epubChapters.size.coerceAtLeast(1)
                val denom = (total - 1).coerceAtLeast(1).toFloat()
                content.epubChapters.map { ref ->
                    ChapterNavItem(
                        chapterIndex = ref.index,
                        title = ref.title.ifBlank { "Bab ${ref.index + 1}" },
                        startGlobalIndex = ref.index,
                        paragraphCount = 0,
                        progressPercent = ((ref.index.toFloat() / denom) * 100f).roundToInt().coerceIn(0, 100)
                    )
                }
            }
            else -> {
                val total = content.chapters.size.coerceAtLeast(1)
                val denom = (total - 1).coerceAtLeast(1).toFloat()
                content.chapters.map { ch ->
                    ChapterNavItem(
                        chapterIndex = ch.index,
                        title = ch.title.ifBlank { "Bagian ${ch.index + 1}" },
                        startGlobalIndex = ch.index,
                        paragraphCount = ch.paragraphs.size,
                        progressPercent = ((ch.index.toFloat() / denom) * 100f).roundToInt().coerceIn(0, 100)
                    )
                }
            }
        }
    }
    val totalChapters = chapterNavItems.size.coerceAtLeast(1)
    val currentParagraphs = activeChapter?.paragraphs.orEmpty()
    val currentChapterTitle = activeChapter?.title?.ifBlank { "Bab ${activeChapterIndex + 1}" }
        ?: chapterNavItems.getOrNull(activeChapterIndex)?.title
        ?: book.title

    val annotationsByParagraph = remember(bookAnnotations) {
        bookAnnotations
            .filter { it.excerpt.isNotBlank() }
            .groupBy { it.pageNumber }
    }
    val paragraphHighlightMap = remember(annotationsByParagraph, currentParagraphs) {
        if (annotationsByParagraph.isEmpty() || currentParagraphs.isEmpty()) emptyMap()
        else buildMap<Int, HighlightColorKey> {
            annotationsByParagraph.forEach { (idx, anns) ->
                val text = currentParagraphs.getOrNull(idx) ?: return@forEach
                val match = anns.firstOrNull { ann ->
                    val probe = ann.excerpt.trim().take(24)
                    probe.isNotEmpty() && text.contains(probe, ignoreCase = true)
                }
                if (match != null) put(idx, match.parsedColor)
            }
        }
    }

    val paragraphTextStyle = remember(bodyFont, preferences.fontSizeSp, preferences.lineHeightMultiplier, palette.textPrimary) {
        TextStyle(
            fontFamily = bodyFont,
            fontSize = preferences.fontSizeSp.sp,
            lineHeight = (preferences.fontSizeSp * preferences.lineHeightMultiplier).sp,
            color = palette.textPrimary,
            textAlign = TextAlign.Start
        )
    }
    val chapterHeadingStyle = remember(preferences.fontSizeSp, palette.accent) {
        TextStyle(
            fontFamily = PlayfairDisplayFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (preferences.fontSizeSp + 6).sp,
            lineHeight = ((preferences.fontSizeSp + 6) * 1.25).sp,
            color = palette.accent
        )
    }

    LaunchedEffect(ttsState.isPlaying) {
        if (ttsState.isPlaying) showTtsBar = true
    }

    // Streaming chapter-by-chapter search (zero RAM spike on giant EPUBs!)
    LaunchedEffect(searchQuery, content) {
        val trimmed = searchQuery.trim()
        if (trimmed.length < 2 || content == null || content.isPdf || content.isError) {
            searchMatches = emptyList()
            totalSearchMatches = 0
            activeMatchIndex = 0
            isSearching = false
            return@LaunchedEffect
        }
        isSearching = true
        delay(240L)
        val (total, list) = if (content.isLazyEpub) {
            val res = BookEngine.searchActiveEpub(
                query = trimmed,
                maxResults = 80,
                onCheckActive = { coroutineContext.ensureActive() }
            )
            res.totalCount to res.hits.map { hit ->
                InBookSearchMatch(
                    globalIndex = hit.paragraphIndex,
                    chapterTitle = hit.chapterTitle,
                    snippet = hit.snippet,
                    matchStartInSnippet = hit.matchStart,
                    matchEndInSnippet = hit.matchEnd,
                    chapterIndex = hit.chapterIndex
                )
            }
        } else {
            withContext(Dispatchers.Default) {
                val hits = ArrayList<InBookSearchMatch>(32)
                var count = 0
                val qLen = trimmed.length
                for (ch in content.chapters) {
                    coroutineContext.ensureActive()
                    for ((pIdx, text) in ch.paragraphs.withIndex()) {
                        if (text.length < qLen) continue
                        var from = 0
                        while (true) {
                            val found = text.indexOf(trimmed, from, ignoreCase = true)
                            if (found < 0) break
                            count++
                            if (hits.size < 80) {
                                val rawStart = (found - 56).coerceAtLeast(0)
                                val rawEnd = (found + qLen + 56).coerceAtMost(text.length)
                                val prefix = if (rawStart > 0) "…" else ""
                                val suffix = if (rawEnd < text.length) "…" else ""
                                val body = text.substring(rawStart, rawEnd).replace('\n', ' ')
                                val mStart = prefix.length + (found - rawStart)
                                val mEnd = (mStart + qLen).coerceAtMost(prefix.length + body.length)
                                hits.add(
                                    InBookSearchMatch(
                                        globalIndex = pIdx,
                                        chapterTitle = ch.title,
                                        snippet = prefix + body + suffix,
                                        matchStartInSnippet = mStart,
                                        matchEndInSnippet = mEnd,
                                        chapterIndex = ch.index
                                    )
                                )
                            }
                            from = found + qLen
                        }
                    }
                }
                count to hits
            }
        }
        searchMatches = list
        totalSearchMatches = total
        activeMatchIndex = 0
        isSearching = false
    }

    LaunchedEffect(transientHighlightIndex) {
        if (transientHighlightIndex != null) {
            delay(2200L)
            transientHighlightIndex = null
        }
    }

    val listState = rememberLazyListState()
    var initialRestoredChapter by remember(book.id) { mutableStateOf<Int?>(null) }

    // Scroll to saved paragraph on initial open or requested jump when chapter loads
    LaunchedEffect(activeChapterIndex, currentParagraphs.size, pendingJumpParagraph) {
        if (currentParagraphs.isEmpty()) return@LaunchedEffect
        val jump = pendingJumpParagraph
        if (jump != null) {
            // Item 0 is chapter heading
            val targetItem = (jump + 1).coerceIn(0, currentParagraphs.size)
            listState.scrollToItem(targetItem)
            transientHighlightIndex = jump
            onConsumePendingJump()
        } else if (initialRestoredChapter == null) {
            initialRestoredChapter = activeChapterIndex
            val savedPara = if (activeChapterIndex == book.currentChapter) {
                book.currentPage.coerceIn(0, currentParagraphs.lastIndex)
            } else 0
            listState.scrollToItem(if (savedPara > 0) savedPara + 1 else 0)
        }
    }

    // Smooth auto-scroll inside active chapter
    LaunchedEffect(autoScrollEnabled, currentParagraphs.size) {
        while (autoScrollEnabled && currentParagraphs.isNotEmpty()) {
            val currentIdx = listState.firstVisibleItemIndex
            val maxItem = currentParagraphs.size + 1
            if (currentIdx >= maxItem) {
                autoScrollEnabled = false
                break
            }
            listState.animateScrollToItem((currentIdx + 1).coerceAtMost(maxItem))
            delay(5000L)
        }
    }

    // Follow active TTS paragraph inside chapter
    LaunchedEffect(ttsState.currentIndex, ttsState.isPlaying) {
        if (ttsState.isPlaying && ttsState.currentIndex in currentParagraphs.indices) {
            listState.animateScrollToItem(ttsState.currentIndex + 1)
        }
    }

    // Debounced local progress persistence (item 0 is heading, paragraphs start at index 1)
    LaunchedEffect(book.id, activeChapterIndex, currentParagraphs.size) {
        if (currentParagraphs.isNotEmpty()) {
            snapshotFlow { (listState.firstVisibleItemIndex - 1).coerceAtLeast(0) }
                .distinctUntilChanged()
                .debounce(500L)
                .collect { pIdx ->
                    val safePara = pIdx.coerceIn(0, currentParagraphs.lastIndex)
                    onPositionChanged(safePara, currentParagraphs.size, activeChapterIndex, totalChapters, currentChapterTitle)
                }
        }
    }

    // PDF Smooth Vertical Scroll State
    val pdfListState = rememberLazyListState()
    var pdfSliderDraft by remember(book.id) { mutableStateOf<Float?>(null) }
    var didInitialPdfScroll by remember(book.id, content?.pdfPageCount) { mutableStateOf(false) }

    LaunchedEffect(content?.isPdf, content?.pdfPageCount, book.id) {
        if (content?.isPdf == true && content.pdfPageCount > 0 && !didInitialPdfScroll) {
            val target = book.currentPage.coerceIn(0, content.pdfPageCount - 1)
            pdfListState.scrollToItem(target)
            didInitialPdfScroll = true
        }
    }

    LaunchedEffect(book.id, content?.isPdf, content?.pdfPageCount, didInitialPdfScroll) {
        if (content?.isPdf == true && content.pdfPageCount > 0 && didInitialPdfScroll) {
            snapshotFlow { pdfListState.firstVisibleItemIndex }
                .distinctUntilChanged()
                .debounce(500L)
                .collect { idx ->
                    val safeIdx = idx.coerceIn(0, (content.pdfPageCount - 1).coerceAtLeast(0))
                    onPositionChanged(safeIdx, content.pdfPageCount, 0, 1, "Halaman ${safeIdx + 1}")
                }
        }
    }

    val readCurrentParagraph: () -> Int = {
        (listState.firstVisibleItemIndex - 1).coerceAtLeast(0)
    }
    val readCurrentPdfPage: () -> Int = { pdfListState.firstVisibleItemIndex }

    val jumpToPdfPage: (Int) -> Unit = { targetIdx ->
        val pageCount = content?.pdfPageCount ?: 0
        if (pageCount > 0) {
            pdfZoom = 1f
            pdfPanX = 0f
            val safeIdx = targetIdx.coerceIn(0, pageCount - 1)
            scope.launch { pdfListState.scrollToItem(safeIdx) }
        }
    }

    val openPassageTool: (Int, String) -> Unit = { pIdx, text ->
        selectedExcerpt = text
        lastAiQueryExcerpt = text
        selectedChapterTitle = currentChapterTitle
        selectedParagraphIndex = pIdx
        manualNoteInput = ""
        copiedFeedback = false
        val matchingAnn = annotationsByParagraph[pIdx]?.firstOrNull { ann ->
            val probe = ann.excerpt.trim().take(24)
            probe.isNotEmpty() && text.contains(probe, ignoreCase = true)
        }
        selectedHighlightColor = matchingAnn?.parsedColor ?: HighlightColorKey.GOLD
        onResetAiState()
        showPassageToolSheet = true
    }

    val jumpToMatch: (InBookSearchMatch) -> Unit = { match ->
        autoScrollEnabled = false
        if (match.chapterIndex == activeChapterIndex) {
            scope.launch {
                listState.scrollToItem((match.globalIndex + 1).coerceIn(0, currentParagraphs.size))
            }
            transientHighlightIndex = match.globalIndex
        } else {
            onSelectChapter(match.chapterIndex, match.globalIndex)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        when {
            isLoading || content == null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp)
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Membuka \"${book.title}\"…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 32.dp)
                        )
                    }
                }
            }

            content.isError -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = palette.surface,
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(0.8.dp, CrimsonError.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Gagal Membuka Buku",
                                fontFamily = PlayfairDisplayFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 20.sp,
                                color = WarmIvory
                            )
                            Text(
                                text = content.errorMessage.ifBlank { "Format belum didukung atau berkas tidak dapat diakses." },
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedParchment,
                                textAlign = TextAlign.Center
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = onClose,
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(0.8.dp, palette.divider)
                                ) {
                                    Text("Kembali", color = palette.textPrimary)
                                }
                                Button(
                                    onClick = onRetryLoad,
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold, contentColor = ObsidianBlack)
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Coba Lagi")
                                }
                            }
                        }
                    }
                }
            }

            content.isPdf -> {
                val invertMatrix = remember {
                    ColorMatrix(
                        floatArrayOf(
                            -0.92f, 0f, 0f, 0f, 232f,
                            0f, -0.90f, 0f, 0f, 224f,
                            0f, 0f, -0.84f, 0f, 208f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                }
                val pdfUri = remember(book.localUri) { Uri.parse(book.localUri) }
                val aspectRatios = content.pdfAspectRatios

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (pdfZoom > 1.05f) {
                                        pdfZoom = 1f
                                        pdfPanX = 0f
                                    } else {
                                        pdfZoom = 2f
                                    }
                                },
                                onTap = { showControls = !showControls }
                            )
                        }
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    var currentEvent = awaitPointerEvent()
                                    if (currentEvent.changes.count { it.pressed } >= 2) {
                                        var prevDist = -1f
                                        var prevMidX = 0f
                                        do {
                                            val pressed = currentEvent.changes.filter { it.pressed }
                                            if (pressed.size >= 2) {
                                                val p0 = pressed[0].position
                                                val p1 = pressed[1].position
                                                val dist = (p0 - p1).getDistance()
                                                val midX = (p0.x + p1.x) / 2f
                                                if (prevDist > 0f && dist > 0f) {
                                                    val factor = dist / prevDist
                                                    val newZoom = (pdfZoom * factor).coerceIn(1f, 3.2f)
                                                    pdfZoom = newZoom
                                                    if (newZoom <= 1.02f) {
                                                        pdfPanX = 0f
                                                    } else {
                                                        val maxPan = (size.width * (newZoom - 1f)) / 2f
                                                        pdfPanX = (pdfPanX + (midX - prevMidX)).coerceIn(-maxPan, maxPan)
                                                    }
                                                }
                                                prevDist = dist
                                                prevMidX = midX
                                                pressed.forEach { it.consume() }
                                            }
                                            currentEvent = awaitPointerEvent()
                                        } while (currentEvent.changes.count { it.pressed } >= 2)
                                    }
                                }
                            }
                        }
                ) {
                    LazyColumn(
                        state = pdfListState,
                        contentPadding = PaddingValues(top = 84.dp, bottom = 128.dp, start = 8.dp, end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = pdfZoom
                                scaleY = pdfZoom
                                translationX = pdfPanX
                            }
                    ) {
                        items(
                            count = content.pdfPageCount,
                            key = { idx -> idx },
                            contentType = { "pdf_page" }
                        ) { pageIdx ->
                            val aspect = aspectRatios.getOrElse(pageIdx) { 1.414f }
                            PdfScrollablePageItem(
                                uri = pdfUri,
                                expectedSize = book.fileSizeBytes,
                                pageIndex = pageIdx,
                                totalPages = content.pdfPageCount,
                                heightPerWidthRatio = aspect,
                                invertColors = preferences.pdfNightInvert,
                                invertMatrix = invertMatrix
                            )
                        }
                    }
                }
            }

            isChapterLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp)
                }
            }

            else -> {
                // Single-chapter ultra-fast LazyColumn:
                // Default tap anywhere toggles immersive fullscreen; annotate sheet opens ONLY in Annotate Mode!
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (!isAnnotateMode) {
                                showControls = !showControls
                            }
                        }
                ) {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(
                            start = preferences.marginDp.dp,
                            end = preferences.marginDp.dp,
                            top = 92.dp,
                            bottom = 148.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 740.dp)
                            .align(Alignment.TopCenter)
                    ) {
                        item(key = "ch_header_$activeChapterIndex", contentType = "chapter_header") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        if (!isAnnotateMode) showControls = !showControls
                                    }
                                    .padding(top = 10.dp, bottom = 8.dp)
                            ) {
                                Text(
                                    text = "BAB ${activeChapterIndex + 1} / $totalChapters",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                    letterSpacing = 1.4.sp
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = currentChapterTitle,
                                    style = chapterHeadingStyle
                                )
                                Spacer(Modifier.height(12.dp))
                                Box(
                                    modifier = Modifier
                                        .width(52.dp)
                                        .height(1.2.dp)
                                        .background(palette.accent.copy(alpha = 0.55f))
                                )
                            }
                        }

                        if (currentParagraphs.isEmpty()) {
                            item(key = "ch_empty") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 48.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Halaman ini tidak memiliki teks (mungkin halaman sampul atau gambar).",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(
                                items = currentParagraphs,
                                key = { idx, _ -> "p_${activeChapterIndex}_$idx" },
                                contentType = { _, _ -> "para" }
                            ) { pIdx, text ->
                                val isTtsActive = ttsState.isPlaying && ttsState.currentIndex == pIdx
                                val isSearchPulse = transientHighlightIndex == pIdx
                                val highlightColor = paragraphHighlightMap[pIdx]?.let { highlightColorForKey(it) }
                                val hasDecoration = isSearchPulse || isTtsActive || highlightColor != null

                                val tapInteraction = remember { MutableInteractionSource() }
                                val rowMod = when {
                                    hasDecoration -> {
                                        val safeHighlight = highlightColor ?: palette.accent
                                        val bgTint = when {
                                            isSearchPulse -> palette.accent.copy(alpha = 0.22f)
                                            isTtsActive -> palette.highlightFill
                                            else -> safeHighlight.copy(alpha = 0.14f)
                                        }
                                        val barColor = if (isSearchPulse || isTtsActive) palette.accent else safeHighlight
                                        Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(bgTint)
                                            .then(
                                                if (isSearchPulse) {
                                                    Modifier.border(
                                                        width = 0.9.dp,
                                                        color = palette.accent.copy(alpha = 0.65f),
                                                        shape = RoundedCornerShape(10.dp)
                                                    )
                                                } else if (isAnnotateMode) {
                                                    Modifier.border(
                                                        width = 0.75.dp,
                                                        color = palette.accent.copy(alpha = 0.4f),
                                                        shape = RoundedCornerShape(10.dp)
                                                    )
                                                } else Modifier
                                            )
                                            .drawBehind {
                                                drawRect(
                                                    color = barColor,
                                                    topLeft = Offset(0f, 6f),
                                                    size = Size(6f, size.height - 12f)
                                                )
                                            }
                                            .then(
                                                if (isAnnotateMode) {
                                                    Modifier.clickable { openPassageTool(pIdx, text) }
                                                } else {
                                                    Modifier.clickable(
                                                        interactionSource = tapInteraction,
                                                        indication = null
                                                    ) { showControls = !showControls }
                                                }
                                            )
                                            .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
                                    }
                                    isAnnotateMode -> {
                                        Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(palette.accent.copy(alpha = 0.05f))
                                            .drawBehind {
                                                drawRect(
                                                    color = palette.accent.copy(alpha = 0.32f),
                                                    topLeft = Offset(0f, 6f),
                                                    size = Size(4f, size.height - 12f)
                                                )
                                            }
                                            .clickable { openPassageTool(pIdx, text) }
                                            .padding(start = 12.dp, end = 8.dp, top = 5.dp, bottom = 5.dp)
                                    }
                                    else -> {
                                        Modifier
                                            .fillMaxWidth()
                                            .clickable(
                                                interactionSource = tapInteraction,
                                                indication = null
                                            ) { showControls = !showControls }
                                            .padding(vertical = 2.dp)
                                    }
                                }

                                Text(
                                    text = text,
                                    style = paragraphTextStyle,
                                    modifier = rowMod
                                )
                            }
                        }

                    // Chapter end Prev / Next navigation footer
                    if (totalChapters > 1) {
                        item(key = "ch_footer_$activeChapterIndex", contentType = "chapter_footer") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 24.dp, bottom = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onSelectChapter(activeChapterIndex - 1, 0) },
                                    enabled = activeChapterIndex > 0,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(0.8.dp, palette.divider),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 52.dp)
                                        .testTag("chapter_footer_prev")
                                ) {
                                    Icon(Icons.Rounded.NavigateBefore, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Sebelumnya", maxLines = 1)
                                }
                                Button(
                                    onClick = { onSelectChapter(activeChapterIndex + 1, 0) },
                                    enabled = activeChapterIndex < totalChapters - 1,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.accent,
                                        contentColor = ObsidianBlack
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 52.dp)
                                        .testTag("chapter_footer_next")
                                ) {
                                    Text("Bab Berikut", maxLines = 1, fontWeight = FontWeight.SemiBold)
                                    Spacer(Modifier.width(4.dp))
                                    Icon(Icons.Rounded.NavigateNext, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    }
                }
            }
        }

        // Single combined eye-comfort warmth + night dimmer overlay
        val warmthAlpha = if (preferences.warmthLevel > 0.01) (preferences.warmthLevel * 0.28).toFloat() else 0f
        val dimAlpha = (1.0 - preferences.brightness).coerceIn(0.0, 0.72).toFloat()
        if (warmthAlpha > 0.01f || dimAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        if (warmthAlpha > 0.01f) {
                            drawRect(Color(0xFFFF9E3D).copy(alpha = warmthAlpha))
                        }
                        if (dimAlpha > 0.01f) {
                            drawRect(Color.Black.copy(alpha = dimAlpha))
                        }
                    }
            )
        }

        // Ultra-subtle hairline reading progress bar pinned at bottom edge (visible cleanly even in fullscreen)
        if (content != null && !content.isError) {
            ReaderHairlineProgress(
                isPdf = content.isPdf,
                pdfPageCount = content.pdfPageCount,
                activeChapterIndex = activeChapterIndex,
                totalChapters = totalChapters,
                chapterParaCount = currentParagraphs.size,
                accentColor = palette.accent,
                readCurrentPdfPage = readCurrentPdfPage,
                readCurrentParagraph = readCurrentParagraph,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        // Sleek floating Mode Alat & Anotasi banner (active ONLY after user taps "Alat" in toolbar)
        AnimatedVisibility(
            visible = isAnnotateMode && content != null && !content.isError && !content.isPdf,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                color = palette.surface.copy(alpha = 0.96f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(0.9.dp, palette.accent.copy(alpha = 0.55f)),
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .testTag("annotate_mode_banner")
            ) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Ketuk paragraf untuk sorot, salin, atau AI",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            isAnnotateMode = false
                            showControls = false
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("annotate_mode_done_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Selesai", color = palette.accent, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Top Reader Chrome
        AnimatedVisibility(
            visible = showControls && !isAnnotateMode,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                color = palette.surface.copy(alpha = 0.96f),
                border = BorderStroke(0.6.dp, palette.divider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onClose, modifier = Modifier.testTag("reader_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = palette.textPrimary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = content?.title?.ifBlank { book.title } ?: book.title,
                            fontFamily = PlayfairDisplayFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.5.sp,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        ReaderProgressSubtitle(
                            isPdf = content?.isPdf == true,
                            pdfPageCount = content?.pdfPageCount ?: 0,
                            activeChapterIndex = activeChapterIndex,
                            totalChapters = totalChapters,
                            chapterParaCount = currentParagraphs.size,
                            authorFallback = book.author,
                            accentColor = palette.accent,
                            readCurrentPdfPage = readCurrentPdfPage,
                            readCurrentParagraph = readCurrentParagraph
                        )
                    }
                    if (content != null && !content.isError) {
                        IconButton(
                            onClick = { showTocSheet = true },
                            modifier = Modifier.testTag("reader_toc_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                                contentDescription = if (content.isPdf) "Navigasi halaman" else "Daftar isi",
                                tint = palette.textPrimary
                            )
                        }
                    }
                    if (content?.isPdf == true) {
                        IconButton(onClick = { onUpdatePreferences { it.copy(pdfNightInvert = !it.pdfNightInvert) } }) {
                            Icon(Icons.Rounded.Contrast, contentDescription = "Mode malam PDF", tint = if (preferences.pdfNightInvert) palette.accent else palette.textSecondary)
                        }
                    } else if (content != null && !content.isError) {
                        IconButton(
                            onClick = { showSearchSheet = true },
                            modifier = Modifier.testTag("reader_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Cari dalam buku",
                                tint = if (searchMatches.isNotEmpty()) palette.accent else palette.textPrimary
                            )
                        }
                    }
                    IconButton(onClick = { showControls = false }) {
                        Icon(Icons.Rounded.Fullscreen, contentDescription = "Mode layar penuh", tint = palette.textSecondary)
                    }
                    IconButton(
                        onClick = { showTypographySheet = true },
                        modifier = Modifier.testTag("reader_settings_button")
                    ) {
                        Icon(Icons.Rounded.TextFields, contentDescription = "Pengaturan bacaan", tint = palette.textPrimary)
                    }
                }
            }
        }

        // Bottom Reader Toolbar & TTS Player
        AnimatedVisibility(
            visible = !isAnnotateMode && (showControls || showTtsBar) && content != null && !content.isError,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (showTtsBar && content?.isPdf == false) {
                    Surface(
                        color = palette.surface.copy(alpha = 0.96f),
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(0.8.dp, palette.accent.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Text-to-Speech Natural",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.accent
                                    )
                                    Text(
                                        text = ttsState.statusMessage.ifBlank { "Siap membacakan bab ini" } +
                                            if (ttsState.sleepMinutesLeft > 0) " · Timer ${ttsState.sleepMinutesLeft} mnt" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { showTtsBar = false }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Tutup TTS", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                IconButton(onClick = onTtsPrev) {
                                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Sebelumnya", tint = palette.textPrimary)
                                }
                                Surface(
                                    onClick = {
                                        if (ttsState.currentIndex < 0 && currentParagraphs.isNotEmpty()) {
                                            onTtsPlayFrom(readCurrentParagraph().coerceIn(0, currentParagraphs.lastIndex))
                                        } else {
                                            onTtsToggle()
                                        }
                                    },
                                    color = palette.accent,
                                    shape = CircleShape,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (ttsState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = if (ttsState.isPlaying) "Jeda" else "Putar",
                                            tint = ObsidianBlack
                                        )
                                    }
                                }
                                IconButton(onClick = onTtsNext) {
                                    Icon(Icons.Rounded.SkipNext, contentDescription = "Berikutnya", tint = palette.textPrimary)
                                }
                                IconButton(
                                    onClick = {
                                        val nextTimer = when (ttsState.sleepMinutesLeft) {
                                            0 -> 15
                                            15 -> 30
                                            else -> 0
                                        }
                                        onTtsSleepTimer(nextTimer)
                                    }
                                ) {
                                    Icon(
                                        Icons.Rounded.Timer,
                                        contentDescription = "Timer tidur",
                                        tint = if (ttsState.sleepMinutesLeft > 0) palette.accent else palette.textSecondary
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Kecepatan ${String.format(Locale.US, "%.1fx", ttsState.rate)}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                Slider(
                                    value = ttsState.rate,
                                    onValueChange = onTtsRateChange,
                                    valueRange = 0.6f..1.8f,
                                    colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                if (searchMatches.isNotEmpty() && content?.isPdf == false) {
                    FloatingSearchNavigatorBar(
                        query = searchQuery,
                        activeIndex = activeMatchIndex.coerceIn(0, searchMatches.lastIndex),
                        resultCount = searchMatches.size,
                        totalCount = totalSearchMatches,
                        palette = palette,
                        onPrev = {
                            val prev = if (activeMatchIndex <= 0) searchMatches.lastIndex else activeMatchIndex - 1
                            activeMatchIndex = prev
                            jumpToMatch(searchMatches[prev])
                        },
                        onNext = {
                            val next = if (activeMatchIndex >= searchMatches.lastIndex) 0 else activeMatchIndex + 1
                            activeMatchIndex = next
                            jumpToMatch(searchMatches[next])
                        },
                        onOpenSearch = { showSearchSheet = true },
                        onClose = {
                            searchQuery = ""
                            searchMatches = emptyList()
                            totalSearchMatches = 0
                            activeMatchIndex = 0
                            transientHighlightIndex = null
                        }
                    )
                }

                if (showControls) {
                    Surface(
                        color = palette.surface.copy(alpha = 0.96f),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(0.7.dp, palette.divider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            if (content?.isPdf == true) {
                                ReaderPdfSliderBar(
                                    pageCount = content.pdfPageCount,
                                    pdfSliderDraft = pdfSliderDraft,
                                    accentColor = palette.accent,
                                    iconColor = palette.textPrimary,
                                    readCurrentPdfPage = readCurrentPdfPage,
                                    onDraftChange = { pdfSliderDraft = it },
                                    onJumpToPage = { target ->
                                        pdfSliderDraft = null
                                        scope.launch { pdfListState.scrollToItem(target) }
                                    }
                                )
                            } else {
                                if (totalChapters > 1) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        IconButton(
                                            enabled = activeChapterIndex > 0,
                                            onClick = { onSelectChapter(activeChapterIndex - 1, 0) },
                                            modifier = Modifier.testTag("reader_prev_chapter_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.NavigateBefore,
                                                contentDescription = "Bab sebelumnya",
                                                tint = if (activeChapterIndex > 0) palette.accent else palette.textSecondary.copy(alpha = 0.35f)
                                            )
                                        }
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(50))
                                                .clickable { showTocSheet = true }
                                                .padding(horizontal = 8.dp)
                                        ) {
                                            Text(
                                                text = currentChapterTitle,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = palette.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                        IconButton(
                                            enabled = activeChapterIndex < totalChapters - 1,
                                            onClick = { onSelectChapter(activeChapterIndex + 1, 0) },
                                            modifier = Modifier.testTag("reader_next_chapter_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.NavigateNext,
                                                contentDescription = "Bab berikutnya",
                                                tint = if (activeChapterIndex < totalChapters - 1) palette.accent else palette.textSecondary.copy(alpha = 0.35f)
                                            )
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    ReaderToolButton(
                                        icon = Icons.Rounded.GraphicEq,
                                        label = "Suara",
                                        active = showTtsBar,
                                        palette = palette,
                                        testTag = "reader_tts_toggle",
                                        onClick = { showTtsBar = !showTtsBar },
                                        modifier = Modifier.weight(1f)
                                    )
                                    ReaderToolButton(
                                        icon = Icons.Rounded.EditNote,
                                        label = "Alat",
                                        active = isAnnotateMode,
                                        palette = palette,
                                        testTag = "reader_annotate_tool_button",
                                        onClick = {
                                            autoScrollEnabled = false
                                            showControls = false
                                            isAnnotateMode = true
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    ReaderToolButton(
                                        icon = if (autoScrollEnabled) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        label = if (autoScrollEnabled) "Berhenti" else "Gulir",
                                        active = autoScrollEnabled,
                                        palette = palette,
                                        onClick = { autoScrollEnabled = !autoScrollEnabled },
                                        modifier = Modifier.weight(1f)
                                    )
                                    ReaderToolButton(
                                        icon = Icons.Rounded.Summarize,
                                        label = "Ringkas",
                                        active = false,
                                        accentTint = palette.accent,
                                        palette = palette,
                                        onClick = {
                                            if (currentParagraphs.isNotEmpty()) {
                                                val pIdx = readCurrentParagraph().coerceIn(0, currentParagraphs.lastIndex)
                                                selectedExcerpt = currentParagraphs[pIdx]
                                                selectedChapterTitle = currentChapterTitle
                                                selectedParagraphIndex = pIdx
                                                val chapterText = currentParagraphs.joinToString("\n\n")
                                                onResetAiState()
                                                showPassageToolSheet = true
                                                onGenerateChapterSummary(book.title, currentChapterTitle, chapterText)
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    ReaderToolButton(
                                        icon = Icons.Rounded.Brightness6,
                                        label = "Tema",
                                        active = false,
                                        palette = palette,
                                        onClick = { showTypographySheet = true },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Typography & Eye-Comfort Sheet
        if (showTypographySheet) {
            ModalBottomSheet(
                onDismissRequest = { showTypographySheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = palette.surface,
                contentColor = palette.textPrimary
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Kenyamanan Mata & Tipografi",
                        fontFamily = PlayfairDisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 20.sp,
                        color = palette.textPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReaderThemeMode.entries.forEach { mode ->
                            val p = when (mode) {
                                ReaderThemeMode.OBSIDIAN -> ObsidianReaderPalette
                                ReaderThemeMode.SEPIA -> SepiaReaderPalette
                                ReaderThemeMode.DUSK -> DuskReaderPalette
                                ReaderThemeMode.PAPER -> SoftPaperReaderPalette
                            }
                            val selected = preferences.parsedTheme == mode
                            Surface(
                                onClick = { onUpdatePreferences { it.copy(themeMode = mode.name) } },
                                color = p.background,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(if (selected) 2.dp else 0.7.dp, if (selected) ChampagneGold else palette.divider),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(mode.label, style = MaterialTheme.typography.labelSmall, color = p.textPrimary)
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReaderFontKey.entries.forEach { f ->
                            val selected = preferences.parsedFont == f
                            Surface(
                                onClick = { onUpdatePreferences { it.copy(fontFamily = f.name) } },
                                color = if (selected) palette.accent.copy(alpha = 0.2f) else palette.background,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(0.8.dp, if (selected) palette.accent else palette.divider),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(f.label, style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                                }
                            }
                        }
                    }
                    ReaderSliderRow("Ukuran Huruf", "${preferences.fontSizeSp.roundToInt()} sp", preferences.fontSizeSp.toFloat(), 14f..30f, palette.accent, palette.textSecondary) { v ->
                        onUpdatePreferences { it.copy(fontSizeSp = v.toDouble()) }
                    }
                    ReaderSliderRow("Spasi Baris", String.format(Locale.US, "%.2fx", preferences.lineHeightMultiplier), preferences.lineHeightMultiplier.toFloat(), 1.3f..2.1f, palette.accent, palette.textSecondary) { v ->
                        onUpdatePreferences { it.copy(lineHeightMultiplier = v.toDouble()) }
                    }
                    ReaderSliderRow("Filter Cahaya Biru (Hangat)", "${(preferences.warmthLevel * 100).roundToInt()}%", preferences.warmthLevel.toFloat(), 0f..0.6f, palette.accent, palette.textSecondary) { v ->
                        onUpdatePreferences { it.copy(warmthLevel = v.toDouble()) }
                    }
                    ReaderSliderRow("Peredup Malam", "${(preferences.brightness * 100).roundToInt()}%", preferences.brightness.toFloat(), 0.25f..1.0f, palette.accent, palette.textSecondary) { v ->
                        onUpdatePreferences { it.copy(brightness = v.toDouble()) }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Layar Tetap Menyala Saat Membaca", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        Switch(
                            checked = preferences.keepScreenOn,
                            onCheckedChange = { checked -> onUpdatePreferences { it.copy(keepScreenOn = checked) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBlack, checkedTrackColor = palette.accent)
                        )
                    }
                }
            }
        }

        // Passage & Word Tool Sheet
        if (showPassageToolSheet) {
            val wordTokens = remember(selectedExcerpt) {
                selectedExcerpt
                    .split(Regex("[\\s.,;:!?\"'()\\[\\]{}—–-]+"))
                    .map { it.trim() }
                    .filter { it.length >= 4 }
                    .distinctBy { it.lowercase(Locale.ROOT) }
                    .take(18)
            }
            ModalBottomSheet(
                onDismissRequest = { showPassageToolSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = Color(0xFF141720),
                contentColor = WarmIvory
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ChampagneGold)
                            Text("Alat Baca & Anotasi", fontFamily = PlayfairDisplayFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, color = WarmIvory)
                        }
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(selectedExcerpt))
                                copiedFeedback = true
                            },
                            modifier = Modifier.testTag("reader_copy_excerpt_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Salin kutipan", tint = ChampagneGold)
                        }
                    }

                    if (copiedFeedback) {
                        Text("Kutipan disalin ke papan klip.", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                    }

                    if (selectedExcerpt.isNotBlank()) {
                        Surface(
                            color = ObsidianBlack.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(0.6.dp, highlightColorForKey(selectedHighlightColor).copy(alpha = 0.45f))
                        ) {
                            SelectionContainer {
                                Text(
                                    text = selectedExcerpt,
                                    fontFamily = LoraFontFamily,
                                    fontStyle = FontStyle.Italic,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmIvory.copy(alpha = 0.94f),
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }

                    if (wordTokens.isNotEmpty()) {
                        Text("Ketuk kata untuk cari arti / analisis:", style = MaterialTheme.typography.labelSmall, color = MutedParchment)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(wordTokens) { word ->
                                Surface(
                                    onClick = {
                                        lastAiQueryExcerpt = word
                                        onGenerateAiAnnotation(book.title, selectedChapterTitle, word)
                                    },
                                    color = ObsidianBlack.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(0.6.dp, ChampagneGold.copy(alpha = 0.35f)),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                        Text(word, style = MaterialTheme.typography.labelSmall, color = WarmGoldBright)
                                    }
                                }
                            }
                        }
                    }

                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Warna Sorotan", style = MaterialTheme.typography.labelMedium, color = MutedParchment)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HighlightColorKey.entries.forEach { key ->
                                val c = highlightColorForKey(key)
                                val isSel = key == selectedHighlightColor
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .semantics { contentDescription = "Warna sorotan ${key.name.lowercase()}" }
                                        .clickable { selectedHighlightColor = key }
                                        .testTag("highlight_color_${key.name.lowercase()}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(c.copy(alpha = if (isSel) 1f else 0.58f))
                                            .border(
                                                width = if (isSel) 2.2.dp else 0.dp,
                                                color = if (isSel) WarmIvory else Color.Transparent,
                                                shape = CircleShape
                                            )
                                    )
                                }
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                showTtsBar = true
                                onTtsPlayFrom(selectedParagraphIndex.coerceIn(0, (currentParagraphs.size - 1).coerceAtLeast(0)))
                                showPassageToolSheet = false
                            },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(0.8.dp, ChampagneGold.copy(alpha = 0.5f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Bacakan", color = WarmGoldBright, style = MaterialTheme.typography.labelMedium)
                        }
                        Button(
                            onClick = {
                                onSaveAnnotation(
                                    book.id,
                                    book.title,
                                    selectedChapterTitle,
                                    selectedParagraphIndex,
                                    selectedExcerpt,
                                    manualNoteInput.ifBlank { "Sorotan dari halaman baca." },
                                    AnnotationCategory.HIGHLIGHT,
                                    selectedHighlightColor
                                )
                                onResetAiState()
                                showPassageToolSheet = false
                                isAnnotateMode = false
                            },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold, contentColor = ObsidianBlack),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Sorot", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    OutlinedTextField(
                        value = manualNoteInput,
                        onValueChange = { manualNoteInput = it },
                        placeholder = { Text("Tulis catatan pribadi opsional…", color = SubtleTaupe) },
                        maxLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ChampagneGold,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedTextColor = WarmIvory,
                            unfocusedTextColor = WarmIvory
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    when (aiState) {
                        is AiUiState.Idle -> {
                            Button(
                                onClick = {
                                    lastAiQueryExcerpt = selectedExcerpt
                                    onGenerateAiAnnotation(book.title, selectedChapterTitle, selectedExcerpt)
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF232838), contentColor = WarmGoldBright),
                                border = BorderStroke(0.8.dp, ChampagneGold.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Analisis Kutipan dengan Gemini AI")
                            }
                        }
                        is AiUiState.Loading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                CircularProgressIndicator(color = ChampagneGold, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                                Text("Meramu anotasi & wawasan cerdas…", color = WarmGoldBright, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        is AiUiState.Streaming -> {
                            Text(aiState.text, style = MaterialTheme.typography.bodyMedium, color = WarmIvory)
                        }
                        is AiUiState.SummarySuccess -> {
                            Surface(
                                color = ObsidianBlack.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(0.75.dp, ChampagneGold.copy(alpha = 0.3f))
                            ) {
                                Text(aiState.text, style = MaterialTheme.typography.bodyMedium, color = WarmIvory, modifier = Modifier.padding(12.dp))
                            }
                            Button(
                                onClick = {
                                    onSaveAnnotation(
                                        book.id,
                                        book.title,
                                        selectedChapterTitle,
                                        selectedParagraphIndex,
                                        selectedExcerpt.ifBlank { selectedChapterTitle },
                                        aiState.text,
                                        AnnotationCategory.AI_SUMMARY,
                                        HighlightColorKey.EMERALD
                                    )
                                    onResetAiState()
                                    showPassageToolSheet = false
                                    isAnnotateMode = false
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold, contentColor = ObsidianBlack),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Simpan Ringkasan")
                            }
                        }
                        is AiUiState.AnnotationSuccess -> {
                            Surface(
                                color = ObsidianBlack.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(0.75.dp, ChampagneGold.copy(alpha = 0.3f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("RINGKASAN INTI", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                                    Text(aiState.result.summary, style = MaterialTheme.typography.bodyMedium, color = WarmIvory)
                                    Text("WAWASAN SASTRA", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                                    Text(aiState.result.insight, style = MaterialTheme.typography.bodySmall, color = WarmIvory.copy(alpha = 0.85f))
                                    if (aiState.result.vocabulary.isNotEmpty()) {
                                        Text("KOSAKATA KUNCI", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                                        Text(aiState.result.vocabulary.joinToString("\n• ", prefix = "• "), style = MaterialTheme.typography.bodySmall, color = WarmIvory.copy(alpha = 0.85f))
                                    }
                                    Text("PERTANYAAN REFLEKSI", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                                    Text(aiState.result.reflectionQuestion, style = MaterialTheme.typography.bodySmall, color = WarmGoldBright, fontStyle = FontStyle.Italic)
                                }
                            }
                            Button(
                                onClick = {
                                    val note = buildString {
                                        append("Ringkasan: ${aiState.result.summary}\n\n")
                                        append("Wawasan: ${aiState.result.insight}\n\n")
                                        append("Refleksi: ${aiState.result.reflectionQuestion}")
                                    }
                                    onSaveAnnotation(
                                        book.id,
                                        book.title,
                                        selectedChapterTitle,
                                        selectedParagraphIndex,
                                        aiState.excerpt.ifBlank { selectedExcerpt },
                                        note,
                                        AnnotationCategory.AI_INSIGHT,
                                        aiState.result.suggestedColor
                                    )
                                    onResetAiState()
                                    showPassageToolSheet = false
                                    isAnnotateMode = false
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold, contentColor = ObsidianBlack),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Simpan Anotasi AI")
                            }
                        }
                        is AiUiState.Error -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(aiState.message, color = CrimsonError, style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            val retryTarget = lastAiQueryExcerpt.ifBlank { selectedExcerpt }
                                            onGenerateAiAnnotation(book.title, selectedChapterTitle, retryTarget)
                                        },
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold, contentColor = ObsidianBlack)
                                    ) {
                                        Text("Coba Lagi")
                                    }
                                    TextButton(onClick = {
                                        showPassageToolSheet = false
                                        onClose()
                                        onOpenApiKeySettings()
                                    }) {
                                        Icon(Icons.Rounded.Key, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Atur API Key", color = ChampagneGold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Table of Contents / PDF Quick Page Jump
        if (showTocSheet && content != null && !content.isError) {
            val currentPdfPageSnapshot = remember(showTocSheet) { readCurrentPdfPage() }
            ReaderTocSheet(
                bookTitle = content.title.ifBlank { book.title },
                isPdf = content.isPdf,
                chapters = chapterNavItems,
                activeChapterIndex = activeChapterIndex,
                pdfPageCount = content.pdfPageCount,
                currentPdfPage = currentPdfPageSnapshot,
                bookAnnotations = bookAnnotations,
                palette = palette,
                onSelectChapter = { item ->
                    showTocSheet = false
                    onSelectChapter(item.chapterIndex, 0)
                },
                onSelectPdfPage = { targetPage ->
                    showTocSheet = false
                    jumpToPdfPage(targetPage)
                },
                onSelectAnnotation = { ann ->
                    showTocSheet = false
                    if (content.isPdf) {
                        jumpToPdfPage(ann.pageNumber)
                    } else {
                        scope.launch {
                            listState.scrollToItem((ann.pageNumber + 1).coerceIn(0, currentParagraphs.size))
                        }
                        transientHighlightIndex = ann.pageNumber
                    }
                },
                onDismiss = { showTocSheet = false }
            )
        }

        // In-Book Text Search Sheet (streams 1 chapter at a time for EPUBs!)
        if (showSearchSheet && content != null && !content.isError) {
            ReaderSearchSheet(
                isPdf = content.isPdf,
                query = searchQuery,
                isSearching = isSearching,
                totalMatches = totalSearchMatches,
                matches = searchMatches,
                palette = palette,
                onQueryChange = { searchQuery = it },
                onSelectMatch = { matchIdx, match ->
                    activeMatchIndex = matchIdx
                    showSearchSheet = false
                    jumpToMatch(match)
                },
                onDismiss = { showSearchSheet = false }
            )
        }
    }
}

@Composable
private fun PdfScrollablePageItem(
    uri: Uri,
    expectedSize: Long,
    pageIndex: Int,
    totalPages: Int,
    heightPerWidthRatio: Float,
    invertColors: Boolean,
    invertMatrix: ColorMatrix
) {
    val context = LocalContext.current
    val uriString = uri.toString()
    var bitmap by remember(uriString, pageIndex) {
        mutableStateOf<Bitmap?>(BookEngine.getCachedPdfPage(uriString, pageIndex))
    }

    LaunchedEffect(uriString, pageIndex) {
        if (bitmap == null) {
            delay(30L)
            bitmap = BookEngine.renderPdfPageBitmap(context, uri, expectedSize, pageIndex)
        }
        if (pageIndex + 1 < totalPages && BookEngine.getCachedPdfPage(uriString, pageIndex + 1) == null) {
            delay(120L)
            BookEngine.renderPdfPageBitmap(context, uri, expectedSize, pageIndex + 1)
        }
    }

    val safeAspect = (1f / heightPerWidthRatio.coerceIn(0.45f, 2.4f)).coerceIn(0.42f, 2.2f)
    Surface(
        color = if (invertColors) Color(0xFF17181E) else Color.White,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.08f)),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(safeAspect)
    ) {
        val bmp = bitmap
        if (bmp != null && !bmp.isRecycled) {
            val imageBitmap = remember(bmp) { bmp.asImageBitmap() }
            Image(
                bitmap = imageBitmap,
                contentDescription = "Halaman PDF ${pageIndex + 1}",
                contentScale = ContentScale.Fit,
                colorFilter = if (invertColors) ColorFilter.colorMatrix(invertMatrix) else null,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Memuat hal. ${pageIndex + 1}…",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (invertColors) MutedParchment else Color(0xFF5A5D66)
                )
            }
        }
    }
}

@Composable
private fun ReaderSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    secondaryText: Color,
    onChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = secondaryText)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = accent)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = accent.copy(alpha = 0.2f)
            )
        )
    }
}

@Composable
private fun ReaderProgressSubtitle(
    isPdf: Boolean,
    pdfPageCount: Int,
    activeChapterIndex: Int,
    totalChapters: Int,
    chapterParaCount: Int,
    authorFallback: String,
    accentColor: Color,
    readCurrentPdfPage: () -> Int,
    readCurrentParagraph: () -> Int
) {
    val label by remember(isPdf, pdfPageCount, activeChapterIndex, totalChapters, chapterParaCount, authorFallback) {
        derivedStateOf {
            when {
                isPdf -> "Hal. ${readCurrentPdfPage() + 1} / $pdfPageCount"
                totalChapters > 1 -> {
                    val pPct = if (chapterParaCount > 1) {
                        ((readCurrentParagraph().toFloat() / (chapterParaCount - 1).toFloat()) * 100f).roundToInt().coerceIn(0, 100)
                    } else 100
                    "Bab ${activeChapterIndex + 1}/$totalChapters · $pPct%"
                }
                chapterParaCount > 0 -> {
                    val pPct = ((readCurrentParagraph().toFloat() / (chapterParaCount - 1).coerceAtLeast(1).toFloat()) * 100f).roundToInt().coerceIn(0, 100)
                    "$pPct%"
                }
                else -> authorFallback
            }
        }
    }
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = accentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun ReaderPdfSliderBar(
    pageCount: Int,
    pdfSliderDraft: Float?,
    accentColor: Color,
    iconColor: Color,
    readCurrentPdfPage: () -> Int,
    onDraftChange: (Float) -> Unit,
    onJumpToPage: (Int) -> Unit
) {
    val currentPage by remember { derivedStateOf { readCurrentPdfPage() } }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IconButton(onClick = { onJumpToPage((currentPage - 1).coerceAtLeast(0)) }) {
            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Halaman sebelumnya", tint = iconColor)
        }
        val maxPageIdx = (pageCount - 1).coerceAtLeast(1)
        val sliderValue = pdfSliderDraft ?: currentPage.toFloat()
        Slider(
            value = sliderValue.coerceIn(0f, maxPageIdx.toFloat()),
            onValueChange = onDraftChange,
            onValueChangeFinished = {
                val target = (pdfSliderDraft ?: currentPage.toFloat())
                    .roundToInt()
                    .coerceIn(0, (pageCount - 1).coerceAtLeast(0))
                onJumpToPage(target)
            },
            valueRange = 0f..maxPageIdx.toFloat(),
            colors = SliderDefaults.colors(thumbColor = accentColor, activeTrackColor = accentColor),
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = { onJumpToPage((currentPage + 1).coerceAtMost((pageCount - 1).coerceAtLeast(0))) }) {
            Icon(Icons.Rounded.SkipNext, contentDescription = "Halaman berikutnya", tint = iconColor)
        }
    }
}

@Composable
private fun ReaderToolButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    palette: ReaderPalette,
    modifier: Modifier = Modifier,
    accentTint: Color? = null,
    testTag: String? = null,
    onClick: () -> Unit
) {
    val tint = when {
        active -> palette.accent
        accentTint != null -> accentTint
        else -> palette.textPrimary
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .padding(vertical = 6.dp, horizontal = 2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(21.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (active) palette.accent else palette.textSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun ReaderHairlineProgress(
    isPdf: Boolean,
    pdfPageCount: Int,
    activeChapterIndex: Int,
    totalChapters: Int,
    chapterParaCount: Int,
    accentColor: Color,
    readCurrentPdfPage: () -> Int,
    readCurrentParagraph: () -> Int,
    modifier: Modifier = Modifier
) {
    val fraction by remember(isPdf, pdfPageCount, activeChapterIndex, totalChapters, chapterParaCount) {
        derivedStateOf {
            when {
                isPdf -> {
                    val denom = (pdfPageCount - 1).coerceAtLeast(1).toFloat()
                    (readCurrentPdfPage().toFloat() / denom).coerceIn(0f, 1f)
                }
                totalChapters > 1 -> {
                    val chBase = activeChapterIndex.toFloat() / totalChapters.toFloat()
                    val inCh = if (chapterParaCount > 1) {
                        readCurrentParagraph().toFloat() / (chapterParaCount - 1).toFloat()
                    } else 1f
                    (chBase + (inCh / totalChapters.toFloat())).coerceIn(0f, 1f)
                }
                chapterParaCount > 1 -> {
                    (readCurrentParagraph().toFloat() / (chapterParaCount - 1).toFloat()).coerceIn(0f, 1f)
                }
                else -> 1f
            }
        }
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(2.dp)
            .background(Color.White.copy(alpha = 0.06f))
    ) {
        if (fraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0.01f, 1f))
                    .fillMaxHeight()
                    .background(accentColor.copy(alpha = 0.72f))
            )
        }
    }
}

