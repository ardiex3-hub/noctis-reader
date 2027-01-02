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
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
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
import androidx.compose.runtime.produceState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AnnotationCategory
import com.example.data.AnnotationRecord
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
import kotlin.math.roundToInt

private data class FlatParagraph(
    val globalIndex: Int,
    val chapterIndex: Int,
    val chapterTitle: String,
    val isChapterStart: Boolean,
    val text: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    book: BookRecord,
    content: ParsedBookContent?,
    isLoading: Boolean,
    bookAnnotations: List<AnnotationRecord>,
    preferences: ReaderPreferences,
    ttsState: TtsUiState,
    aiState: AiUiState,
    onClose: () -> Unit,
    onRetryLoad: () -> Unit,
    onOpenApiKeySettings: () -> Unit,
    onPositionChanged: (Int, Int, Int, String) -> Unit,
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
    var showTypographySheet by remember(book.id) { mutableStateOf(false) }
    var showTtsBar by remember(book.id) { mutableStateOf(ttsState.isPlaying) }
    var showPassageToolSheet by remember(book.id) { mutableStateOf(false) }
    var showTocSheet by remember(book.id) { mutableStateOf(false) }
    var showSearchSheet by remember(book.id) { mutableStateOf(false) }
    var autoScrollEnabled by remember(book.id) { mutableStateOf(false) }

    BackHandler {
        when {
            pdfZoom > 1.05f -> {
                pdfZoom = 1f
                pdfPanX = 0f
            }
            showTtsBar && !ttsState.isPlaying -> {
                showTtsBar = false
            }
            else -> onClose()
        }
    }
    var selectedExcerpt by remember { mutableStateOf("") }
    var selectedChapterTitle by remember { mutableStateOf(book.chapterTitle) }
    var selectedParagraphIndex by remember { mutableIntStateOf(book.currentPage) }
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

    // Map saved annotations by paragraph index only when excerpt actually belongs to a paragraph
    val annotationsByParagraph = remember(bookAnnotations) {
        bookAnnotations
            .filter { it.excerpt.isNotBlank() }
            .groupBy { it.pageNumber }
    }

    LaunchedEffect(ttsState.isPlaying) {
        if (ttsState.isPlaying) showTtsBar = true
    }

    val preparedBook by produceState<Pair<List<FlatParagraph>, List<ChapterNavItem>>>(
        initialValue = emptyList<FlatParagraph>() to emptyList(),
        key1 = content
    ) {
        value = if (content == null || content.isPdf || content.isError) {
            emptyList<FlatParagraph>() to emptyList()
        } else {
            withContext(Dispatchers.Default) {
                val flats = buildList {
                    var idx = 0
                    content.chapters.forEach { chapter ->
                        chapter.paragraphs.forEachIndexed { pIdx, text ->
                            add(
                                FlatParagraph(
                                    globalIndex = idx++,
                                    chapterIndex = chapter.index,
                                    chapterTitle = chapter.title,
                                    isChapterStart = pIdx == 0,
                                    text = text
                                )
                            )
                        }
                    }
                }
                val navItems = buildChapterNavItems(content.chapters)
                flats to navItems
            }
        }
    }
    val flatItems = preparedBook.first
    val chapterNavItems = preparedBook.second

    // Precompute matching highlight colors once per book/annotation change instead of per visible paragraph during scroll
    val paragraphHighlightMap = remember(annotationsByParagraph, flatItems) {
        if (annotationsByParagraph.isEmpty() || flatItems.isEmpty()) emptyMap()
        else buildMap<Int, HighlightColorKey> {
            annotationsByParagraph.forEach { (idx, anns) ->
                val para = flatItems.getOrNull(idx) ?: return@forEach
                val match = anns.firstOrNull { ann ->
                    val probe = ann.excerpt.trim().take(24)
                    probe.isNotEmpty() && para.text.contains(probe, ignoreCase = true)
                }
                if (match != null) put(idx, match.parsedColor)
            }
        }
    }

    // Precompute TextStyles once per typography/theme change
    val paragraphTextStyle = remember(bodyFont, preferences.fontSizeSp, preferences.lineHeightMultiplier, palette.textPrimary) {
        androidx.compose.ui.text.TextStyle(
            fontFamily = bodyFont,
            fontSize = preferences.fontSizeSp.sp,
            lineHeight = (preferences.fontSizeSp * preferences.lineHeightMultiplier).sp,
            color = palette.textPrimary,
            textAlign = TextAlign.Start
        )
    }
    val chapterHeadingStyle = remember(preferences.fontSizeSp, palette.accent) {
        androidx.compose.ui.text.TextStyle(
            fontFamily = PlayfairDisplayFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = (preferences.fontSizeSp + 6).sp,
            lineHeight = ((preferences.fontSizeSp + 6) * 1.25).sp,
            color = palette.accent
        )
    }

    LaunchedEffect(searchQuery, flatItems) {
        val trimmed = searchQuery.trim()
        if (trimmed.length < 2 || flatItems.isEmpty()) {
            searchMatches = emptyList()
            totalSearchMatches = 0
            activeMatchIndex = 0
            isSearching = false
            return@LaunchedEffect
        }
        isSearching = true
        delay(220L)
        val result = withContext(Dispatchers.Default) {
            searchInBookIndexed(
                size = flatItems.size,
                getGlobalIndex = { flatItems[it].globalIndex },
                getChapterTitle = { flatItems[it].chapterTitle },
                getText = { flatItems[it].text },
                query = trimmed,
                onCheckActive = {
                    coroutineContext.ensureActive()
                }
            )
        }
        searchMatches = result.matches
        totalSearchMatches = result.totalCount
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
    var didInitialScroll by remember(book.id, flatItems.size) { mutableStateOf(false) }
    LaunchedEffect(flatItems.size, book.id) {
        if (!didInitialScroll && flatItems.isNotEmpty()) {
            val target = book.currentPage.coerceIn(0, flatItems.lastIndex)
            listState.scrollToItem(target)
            didInitialScroll = true
        }
    }

    // Smooth auto-scroll that automatically stops at the end of the book
    LaunchedEffect(autoScrollEnabled, flatItems.size) {
        while (autoScrollEnabled && flatItems.isNotEmpty()) {
            val currentIdx = listState.firstVisibleItemIndex
            if (currentIdx >= flatItems.lastIndex) {
                autoScrollEnabled = false
                break
            }
            listState.animateScrollToItem((currentIdx + 1).coerceAtMost(flatItems.lastIndex))
            delay(5000L)
        }
    }

    // Track TTS active paragraph scroll
    LaunchedEffect(ttsState.currentIndex, ttsState.isPlaying) {
        if (ttsState.isPlaying && ttsState.currentIndex in flatItems.indices) {
            listState.animateScrollToItem(ttsState.currentIndex)
        }
    }

    // Zero-jank progress tracking using snapshotFlow + debounce (never read directly in root ReaderScreen scope!)
    LaunchedEffect(book.id, flatItems.size, didInitialScroll) {
        if (flatItems.isNotEmpty() && didInitialScroll) {
            snapshotFlow { listState.firstVisibleItemIndex }
                .distinctUntilChanged()
                .debounce(550L)
                .collect { idx ->
                    val safeIdx = idx.coerceIn(0, flatItems.lastIndex)
                    val item = flatItems[safeIdx]
                    onPositionChanged(safeIdx, flatItems.size, item.chapterIndex, item.chapterTitle)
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
        if (content?.isPdf == true && (content.pdfPageCount) > 0 && didInitialPdfScroll) {
            snapshotFlow { pdfListState.firstVisibleItemIndex }
                .distinctUntilChanged()
                .debounce(550L)
                .collect { idx ->
                    val safeIdx = idx.coerceIn(0, (content.pdfPageCount - 1).coerceAtLeast(0))
                    onPositionChanged(safeIdx, content.pdfPageCount, safeIdx, "Halaman ${safeIdx + 1}")
                }
        }
    }

    val readCurrentVisibleIndex: () -> Int = { listState.firstVisibleItemIndex }
    val readCurrentPdfPage: () -> Int = { pdfListState.firstVisibleItemIndex }
    val readActiveChapterPos: () -> Int = {
        val activeChapIdx = flatItems.getOrNull(listState.firstVisibleItemIndex)?.chapterIndex
        if (activeChapIdx == null) -1 else chapterNavItems.indexOfFirst { it.chapterIndex == activeChapIdx }
    }

    val jumpToParagraph: (Int, Boolean) -> Unit = { targetIdx, pulse ->
        if (flatItems.isNotEmpty()) {
            autoScrollEnabled = false
            val safeIdx = targetIdx.coerceIn(0, flatItems.lastIndex)
            scope.launch {
                listState.scrollToItem(safeIdx)
            }
            if (pulse) {
                transientHighlightIndex = safeIdx
            }
        }
    }

    val jumpToPdfPage: (Int) -> Unit = { targetIdx ->
        val pageCount = content?.pdfPageCount ?: 0
        if (pageCount > 0) {
            pdfZoom = 1f
            pdfPanX = 0f
            val safeIdx = targetIdx.coerceIn(0, pageCount - 1)
            scope.launch {
                pdfListState.scrollToItem(safeIdx)
            }
        }
    }

    val openPassageTool: (FlatParagraph) -> Unit = { para ->
        selectedExcerpt = para.text
        lastAiQueryExcerpt = para.text
        selectedChapterTitle = para.chapterTitle
        selectedParagraphIndex = para.globalIndex
        manualNoteInput = ""
        copiedFeedback = false
        val matchingAnn = annotationsByParagraph[para.globalIndex]?.firstOrNull { ann ->
            val probe = ann.excerpt.trim().take(24)
            probe.isNotEmpty() && para.text.contains(probe, ignoreCase = true)
        }
        selectedHighlightColor = matchingAnn?.parsedColor ?: HighlightColorKey.GOLD
        onResetAiState()
        showPassageToolSheet = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        when {
            isLoading || content == null -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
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

                // Pinch-to-zoom without hijacking normal vertical scrolling!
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
                                invertMatrix = invertMatrix,
                                accentColor = palette.accent
                            )
                        }
                    }
                }
            }

            else -> {
                // Smooth 120Hz reflowable reader for ePub, TXT, MD, HTML, FB2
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
                    itemsIndexed(
                        items = flatItems,
                        key = { _, item -> item.globalIndex },
                        contentType = { _, item -> if (item.isChapterStart) "chapter_start" else "para" }
                    ) { _, para ->
                        val isTtsActive = ttsState.isPlaying && ttsState.currentIndex == para.globalIndex
                        val isSearchPulse = transientHighlightIndex == para.globalIndex
                        val highlightColor = paragraphHighlightMap[para.globalIndex]?.let { highlightColorForKey(it) }
                        val hasDecoration = isSearchPulse || isTtsActive || highlightColor != null

                        val containerMod = if (!hasDecoration) {
                            Modifier
                                .fillMaxWidth()
                                .clickable { openPassageTool(para) }
                                .padding(vertical = 2.dp)
                        } else {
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
                                    } else {
                                        Modifier
                                    }
                                )
                                .drawBehind {
                                    drawRect(
                                        color = barColor,
                                        topLeft = Offset(0f, 6f),
                                        size = Size(6f, size.height - 12f)
                                    )
                                }
                                .clickable { openPassageTool(para) }
                                .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
                        }

                        Column(modifier = containerMod) {
                            if (para.isChapterStart) {
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    text = para.chapterTitle,
                                    style = chapterHeadingStyle
                                )
                                Spacer(Modifier.height(10.dp))
                                Box(
                                    modifier = Modifier
                                        .width(48.dp)
                                        .height(1.dp)
                                        .background(palette.accent.copy(alpha = 0.55f))
                                )
                                Spacer(Modifier.height(14.dp))
                            }
                            Text(
                                text = para.text,
                                style = paragraphTextStyle
                            )
                        }
                    }
                }
            }
        }

        // Single combined eye-comfort warmth + night dimmer overlay (halves fullscreen GPU overdraw)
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

        // Subtle floating button to bring back controls if hidden
        if (!showControls && content != null && !content.isError) {
            Surface(
                onClick = { showControls = true },
                color = palette.surface.copy(alpha = 0.85f),
                shape = CircleShape,
                border = BorderStroke(0.6.dp, palette.divider),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(12.dp)
                    .size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.FullscreenExit,
                        contentDescription = "Tampilkan menu baca",
                        tint = palette.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Top Reader Chrome
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                color = palette.surface,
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
                            totalParagraphs = flatItems.size,
                            totalChapters = chapterNavItems.size,
                            authorFallback = book.author,
                            accentColor = palette.accent,
                            readCurrentPdfPage = readCurrentPdfPage,
                            readCurrentVisibleIndex = readCurrentVisibleIndex,
                            readActiveChapterPos = readActiveChapterPos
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
                        IconButton(
                            onClick = { onUpdatePreferences { it.copy(pdfNightInvert = !it.pdfNightInvert) } }
                        ) {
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
            visible = (showControls || showTtsBar) && content != null && !content.isError,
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
                                        text = ttsState.statusMessage.ifBlank { "Siap membacakan paragraf" } +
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
                                        if (ttsState.currentIndex < 0 && flatItems.isNotEmpty()) {
                                            onTtsPlayFrom(readCurrentVisibleIndex().coerceIn(0, flatItems.lastIndex))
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
                                Text("Kecepatan ${String.format("%.1fx", ttsState.rate)}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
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
                            jumpToParagraph(searchMatches[prev].globalIndex, true)
                        },
                        onNext = {
                            val next = if (activeMatchIndex >= searchMatches.lastIndex) 0 else activeMatchIndex + 1
                            activeMatchIndex = next
                            jumpToParagraph(searchMatches[next].globalIndex, true)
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
                        color = palette.surface,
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
                                if (chapterNavItems.size > 1) {
                                    ReaderBottomChapterBar(
                                        chapters = chapterNavItems,
                                        palette = palette,
                                        readActiveChapterPos = readActiveChapterPos,
                                        onJumpToChapter = { targetIdx -> jumpToParagraph(targetIdx, true) },
                                        onOpenToc = { showTocSheet = true }
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    IconButton(onClick = { showTtsBar = !showTtsBar }, modifier = Modifier.testTag("reader_tts_toggle")) {
                                        Icon(Icons.Rounded.GraphicEq, contentDescription = "Text-to-Speech", tint = if (showTtsBar) palette.accent else palette.textPrimary)
                                    }
                                    IconButton(
                                        onClick = {
                                            val cur = flatItems.getOrNull(readCurrentVisibleIndex())
                                            if (cur != null) openPassageTool(cur)
                                        }
                                    ) {
                                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Sorot & alat kata", tint = palette.textPrimary)
                                    }
                                    IconButton(onClick = { autoScrollEnabled = !autoScrollEnabled }) {
                                        Icon(
                                            if (autoScrollEnabled) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = "Gulir otomatis",
                                            tint = if (autoScrollEnabled) palette.accent else palette.textPrimary
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val cur = flatItems.getOrNull(readCurrentVisibleIndex())
                                            if (cur != null) {
                                                selectedExcerpt = cur.text
                                                selectedChapterTitle = cur.chapterTitle
                                                selectedParagraphIndex = cur.globalIndex
                                                val chapterText = flatItems
                                                    .filter { it.chapterIndex == cur.chapterIndex }
                                                    .joinToString("\n\n") { it.text }
                                                onResetAiState()
                                                showPassageToolSheet = true
                                                onGenerateChapterSummary(book.title, cur.chapterTitle, chapterText)
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Summarize, contentDescription = "Ringkas bab AI", tint = palette.accent)
                                    }
                                    IconButton(onClick = { showTypographySheet = true }) {
                                        Icon(Icons.Rounded.Brightness6, contentDescription = "Tampilan & kenyamanan mata", tint = palette.textPrimary)
                                    }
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
                    ReaderSliderRow("Spasi Baris", String.format("%.2fx", preferences.lineHeightMultiplier), preferences.lineHeightMultiplier.toFloat(), 1.3f..2.1f, palette.accent, palette.textSecondary) { v ->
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

        // Complete Passage & Word Tool Sheet (Highlight, Copy, Word lookup, TTS, Manual Note, Gemini AI)
        if (showPassageToolSheet) {
            val wordTokens = remember(selectedExcerpt) {
                selectedExcerpt
                    .split(Regex("[\\s.,;:!?\"'()\\[\\]{}—–-]+"))
                    .map { it.trim() }
                    .filter { it.length >= 4 }
                    .distinctBy { it.lowercase() }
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ChampagneGold)
                            Text(
                                text = "Alat Baca & Anotasi",
                                fontFamily = PlayfairDisplayFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 20.sp,
                                color = WarmIvory
                            )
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

                    // Selectable quote box so user can highlight exact words!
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

                    // Tappable word chips for instant lookup / meaning with AI
                    if (wordTokens.isNotEmpty()) {
                        Text(
                            text = "Ketuk kata untuk cari arti / analisis:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedParchment
                        )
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
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    ) {
                                        Text(word, style = MaterialTheme.typography.labelSmall, color = WarmGoldBright)
                                    }
                                }
                            }
                        }
                    }

                    // 5 Highlight Color Swatches (stacked cleanly so 5x48dp touch targets never crowd on 360dp phones)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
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

                    // Quick actions bar: TTS, Highlight, AI
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                showTtsBar = true
                                onTtsPlayFrom(selectedParagraphIndex.coerceIn(0, (flatItems.size - 1).coerceAtLeast(0)))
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

                    // Manual note field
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

                    // AI Annotation section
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
                                Text(
                                    aiState.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = WarmIvory,
                                    modifier = Modifier.padding(12.dp)
                                )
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
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold, contentColor = ObsidianBlack),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Simpan Ringkasan ke Cloud")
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
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold, contentColor = ObsidianBlack),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Simpan Anotasi AI ke Cloud")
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

        // Table of Contents / PDF Quick Page Jump & Annotations Sheet
        if (showTocSheet && content != null && !content.isError) {
            val activeChapterIdxSnapshot = remember(showTocSheet) {
                chapterNavItems.getOrNull(readActiveChapterPos())?.chapterIndex ?: -1
            }
            val currentPdfPageSnapshot = remember(showTocSheet) { readCurrentPdfPage() }
            ReaderTocSheet(
                bookTitle = content.title.ifBlank { book.title },
                isPdf = content.isPdf,
                chapters = chapterNavItems,
                activeChapterIndex = activeChapterIdxSnapshot,
                pdfPageCount = content.pdfPageCount,
                currentPdfPage = currentPdfPageSnapshot,
                bookAnnotations = bookAnnotations,
                palette = palette,
                onSelectChapter = { item ->
                    showTocSheet = false
                    jumpToParagraph(item.startGlobalIndex, true)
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
                        jumpToParagraph(ann.pageNumber, true)
                    }
                },
                onDismiss = { showTocSheet = false }
            )
        }

        // In-Book Text Search Sheet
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
                    jumpToParagraph(match.globalIndex, true)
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
    invertMatrix: ColorMatrix,
    accentColor: Color
) {
    val context = LocalContext.current
    val uriString = uri.toString()
    var bitmap by remember(uriString, pageIndex) {
        mutableStateOf<Bitmap?>(BookEngine.getCachedPdfPage(uriString, pageIndex))
    }

    LaunchedEffect(uriString, pageIndex) {
        if (bitmap == null) {
            // Brief settle delay skips intermediate pages during rapid flings so landing page renders first
            delay(30L)
            bitmap = BookEngine.renderPdfPageBitmap(context, uri, expectedSize, pageIndex)
        }
        // Pre-fetch next page only after scrolling pauses briefly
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
            // Static lightweight placeholder avoids spinning GPU animations across multiple unrendered pages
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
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
    totalParagraphs: Int,
    totalChapters: Int,
    authorFallback: String,
    accentColor: Color,
    readCurrentPdfPage: () -> Int,
    readCurrentVisibleIndex: () -> Int,
    readActiveChapterPos: () -> Int
) {
    val label by remember(isPdf, pdfPageCount, totalParagraphs, totalChapters, authorFallback) {
        derivedStateOf {
            when {
                isPdf -> "Hal. ${readCurrentPdfPage() + 1} / $pdfPageCount · geser ↓"
                totalParagraphs > 0 -> {
                    val idx = readCurrentVisibleIndex()
                    val pct = (((idx.toFloat() / (totalParagraphs - 1).coerceAtLeast(1).toFloat()) * 100f).roundToInt()).coerceIn(0, 100)
                    val chPos = readActiveChapterPos()
                    val chapLabel = if (totalChapters > 1 && chPos >= 0) " · Bab ${chPos + 1}/$totalChapters" else ""
                    "$pct%$chapLabel"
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
private fun ReaderBottomChapterBar(
    chapters: List<ChapterNavItem>,
    palette: com.example.ui.theme.ReaderPalette,
    readActiveChapterPos: () -> Int,
    onJumpToChapter: (Int) -> Unit,
    onOpenToc: () -> Unit
) {
    val activePos by remember(chapters) { derivedStateOf { readActiveChapterPos() } }
    val canGoPrev = activePos > 0
    val canGoNext = activePos in 0 until chapters.lastIndex
    val currentTitle = chapters.getOrNull(activePos)?.title.orEmpty()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(
            enabled = canGoPrev,
            onClick = {
                val prev = chapters.getOrNull(activePos - 1)
                if (prev != null) onJumpToChapter(prev.startGlobalIndex)
            },
            modifier = Modifier.testTag("reader_prev_chapter_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.NavigateBefore,
                contentDescription = "Bab sebelumnya",
                tint = if (canGoPrev) palette.accent else palette.textSecondary.copy(alpha = 0.35f)
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onOpenToc)
                .padding(horizontal = 8.dp)
        ) {
            Text(
                text = currentTitle,
                style = MaterialTheme.typography.labelMedium,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
        IconButton(
            enabled = canGoNext,
            onClick = {
                val next = chapters.getOrNull(activePos + 1)
                if (next != null) onJumpToChapter(next.startGlobalIndex)
            },
            modifier = Modifier.testTag("reader_next_chapter_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.NavigateNext,
                contentDescription = "Bab berikutnya",
                tint = if (canGoNext) palette.accent else palette.textSecondary.copy(alpha = 0.35f)
            )
        }
    }
}
