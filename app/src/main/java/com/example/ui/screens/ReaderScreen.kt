package com.example.ui.screens

import android.app.Activity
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AnnotationCategory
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
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.DuskReaderPalette
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianReaderPalette
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.SepiaReaderPalette
import com.example.ui.theme.SoftPaperReaderPalette
import com.example.ui.theme.WarmGoldBright
import com.example.ui.theme.WarmIvory
import kotlinx.coroutines.delay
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
    preferences: ReaderPreferences,
    ttsState: TtsUiState,
    aiState: AiUiState,
    onClose: () -> Unit,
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
    BackHandler(onBack = onClose)

    val context = LocalContext.current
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

    var showControls by remember { mutableStateOf(true) }
    var showTypographySheet by remember { mutableStateOf(false) }
    var showTtsBar by remember { mutableStateOf(ttsState.isPlaying) }
    var showAiSheet by remember { mutableStateOf(false) }
    var autoScrollEnabled by remember { mutableStateOf(false) }
    var selectedExcerpt by remember { mutableStateOf("") }
    var selectedChapterTitle by remember { mutableStateOf(book.chapterTitle) }
    var selectedParagraphIndex by remember { mutableIntStateOf(book.currentPage) }

    LaunchedEffect(ttsState.isPlaying) {
        if (ttsState.isPlaying) showTtsBar = true
    }

    val flatItems = remember(content) {
        if (content == null || content.isPdf) emptyList()
        else buildList {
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

    // Smooth 120Hz Auto-Scroll
    LaunchedEffect(autoScrollEnabled) {
        while (autoScrollEnabled) {
            listState.animateScrollToItem(
                index = (listState.firstVisibleItemIndex + 1).coerceAtMost((flatItems.size - 1).coerceAtLeast(0))
            )
            delay(5500L)
        }
    }

    // Track TTS active paragraph scroll
    LaunchedEffect(ttsState.currentIndex, ttsState.isPlaying) {
        if (ttsState.isPlaying && ttsState.currentIndex in flatItems.indices) {
            listState.animateScrollToItem(ttsState.currentIndex)
        }
    }

    // Sync reading position to cloud
    val currentVisibleIndex by remember {
        derivedStateOf { listState.firstVisibleItemIndex }
    }
    LaunchedEffect(currentVisibleIndex, flatItems.size) {
        if (flatItems.isNotEmpty() && didInitialScroll) {
            val safeIdx = currentVisibleIndex.coerceIn(0, flatItems.lastIndex)
            val item = flatItems[safeIdx]
            onPositionChanged(safeIdx, flatItems.size, item.chapterIndex, item.chapterTitle)
        }
    }

    // PDF state
    var pdfPageIndex by remember(book.id) { mutableIntStateOf(book.currentPage.coerceAtLeast(0)) }
    var pdfBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pdfZoom by remember { mutableFloatStateOf(1f) }
    var pdfOffsetX by remember { mutableFloatStateOf(0f) }
    var pdfOffsetY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(content?.isPdf, pdfPageIndex, book.localUri) {
        if (content?.isPdf == true && book.localUri.isNotBlank()) {
            val safePage = pdfPageIndex.coerceIn(0, (content.pdfPageCount - 1).coerceAtLeast(0))
            pdfBitmap = BookEngine.renderPdfPageBitmap(context, Uri.parse(book.localUri), safePage)
            onPositionChanged(safePage, content.pdfPageCount.coerceAtLeast(1), safePage, "Halaman ${safePage + 1}")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        if (isLoading || content == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Menyiapkan ruang baca…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
            }
        } else if (content.isPdf) {
            // Real PDF Viewer with night-mode inversion & pinch-to-zoom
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
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (pdfZoom * zoom).coerceIn(1f, 3.5f)
                            pdfZoom = newScale
                            if (newScale > 1f) {
                                pdfOffsetX += pan.x
                                pdfOffsetY += pan.y
                            } else {
                                pdfOffsetX = 0f
                                pdfOffsetY = 0f
                            }
                        }
                    }
                    .clickable { showControls = !showControls },
                contentAlignment = Alignment.Center
            ) {
                val bmp = pdfBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Halaman PDF ${pdfPageIndex + 1}",
                        contentScale = ContentScale.Fit,
                        colorFilter = if (preferences.pdfNightInvert) ColorFilter.colorMatrix(invertMatrix) else null,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp, vertical = 64.dp)
                            .graphicsLayer {
                                scaleX = pdfZoom
                                scaleY = pdfZoom
                                translationX = pdfOffsetX
                                translationY = pdfOffsetY
                            }
                    )
                } else {
                    CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp)
                }
            }
        } else {
            // Comfortable long-session ePub & Classic reader
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(
                    start = preferences.marginDp.dp,
                    end = preferences.marginDp.dp,
                    top = 92.dp,
                    bottom = 148.dp
                ),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .align(Alignment.TopCenter)
            ) {
                itemsIndexed(flatItems, key = { _, item -> item.globalIndex }) { _, para ->
                    val isTtsActive = ttsState.isPlaying && ttsState.currentIndex == para.globalIndex
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isTtsActive) palette.highlightFill else Color.Transparent)
                            .clickable {
                                if (showControls) {
                                    showControls = false
                                } else {
                                    selectedExcerpt = para.text
                                    selectedChapterTitle = para.chapterTitle
                                    selectedParagraphIndex = para.globalIndex
                                    onResetAiState()
                                    showAiSheet = true
                                }
                            }
                            .padding(horizontal = if (isTtsActive) 10.dp else 0.dp, vertical = if (isTtsActive) 6.dp else 0.dp)
                    ) {
                        if (para.isChapterStart) {
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = para.chapterTitle,
                                fontFamily = PlayfairDisplayFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = (preferences.fontSizeSp + 6).sp,
                                lineHeight = ((preferences.fontSizeSp + 6) * 1.25).sp,
                                color = palette.accent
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
                            fontFamily = bodyFont,
                            fontSize = preferences.fontSizeSp.sp,
                            lineHeight = (preferences.fontSizeSp * preferences.lineHeightMultiplier).sp,
                            color = palette.textPrimary,
                            textAlign = TextAlign.Start
                        )
                    }
                }
            }
        }

        // Warm Blue-Light Eye-Comfort Amber Overlay
        if (preferences.warmthLevel > 0.01) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFFF9E3D).copy(alpha = (preferences.warmthLevel * 0.28).toFloat()))
            )
        }

        // Software Night Dimmer Overlay
        val dimAlpha = (1.0 - preferences.brightness).coerceIn(0.0, 0.72).toFloat()
        if (dimAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = dimAlpha))
            )
        }

        // Top Reader Chrome
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                color = palette.surface.copy(alpha = 0.94f),
                border = BorderStroke(0.6.dp, palette.divider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onClose, modifier = Modifier.testTag("reader_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = palette.textPrimary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = book.title,
                            fontFamily = PlayfairDisplayFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val progressLabel = if (content?.isPdf == true) {
                            "Halaman ${pdfPageIndex + 1} / ${content.pdfPageCount}"
                        } else {
                            "${book.progressPercent.roundToInt()}% · ${book.chapterTitle.ifBlank { book.author }}"
                        }
                        Text(
                            text = progressLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (content?.isPdf == true) {
                        IconButton(
                            onClick = { onUpdatePreferences { it.copy(pdfNightInvert = !it.pdfNightInvert) } }
                        ) {
                            Icon(Icons.Rounded.Contrast, contentDescription = "Mode malam PDF", tint = if (preferences.pdfNightInvert) palette.accent else palette.textSecondary)
                        }
                    } else {
                        IconButton(
                            onClick = {
                                val firstVisible = flatItems.getOrNull(currentVisibleIndex)
                                if (firstVisible != null) {
                                    selectedExcerpt = firstVisible.text
                                    selectedChapterTitle = firstVisible.chapterTitle
                                    selectedParagraphIndex = firstVisible.globalIndex
                                    onResetAiState()
                                    showAiSheet = true
                                }
                            },
                            modifier = Modifier.testTag("reader_ai_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = "Anotasi AI", tint = palette.accent)
                        }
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
            visible = showControls || showTtsBar,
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
                                            onTtsPlayFrom(currentVisibleIndex.coerceIn(0, flatItems.lastIndex))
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

                if (showControls) {
                    Surface(
                        color = palette.surface.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(0.7.dp, palette.divider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                            if (content?.isPdf == true) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    IconButton(onClick = { if (pdfPageIndex > 0) pdfPageIndex-- }) {
                                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Halaman sebelumnya", tint = palette.textPrimary)
                                    }
                                    Slider(
                                        value = pdfPageIndex.toFloat(),
                                        onValueChange = { pdfPageIndex = it.roundToInt() },
                                        valueRange = 0f..(content.pdfPageCount - 1).coerceAtLeast(1).toFloat(),
                                        colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent),
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { if (pdfPageIndex < content.pdfPageCount - 1) pdfPageIndex++ }) {
                                        Icon(Icons.Rounded.SkipNext, contentDescription = "Halaman berikutnya", tint = palette.textPrimary)
                                    }
                                }
                            } else {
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
                                            val cur = flatItems.getOrNull(currentVisibleIndex)
                                            if (cur != null) {
                                                onSaveAnnotation(
                                                    book.id,
                                                    book.title,
                                                    cur.chapterTitle,
                                                    cur.globalIndex,
                                                    cur.text,
                                                    "Ditandai dari ruang baca.",
                                                    AnnotationCategory.HIGHLIGHT,
                                                    HighlightColorKey.GOLD
                                                )
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Sorot cepat", tint = palette.textPrimary)
                                    }
                                    IconButton(
                                        onClick = { autoScrollEnabled = !autoScrollEnabled }
                                    ) {
                                        Icon(
                                            if (autoScrollEnabled) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = "Gulir otomatis",
                                            tint = if (autoScrollEnabled) palette.accent else palette.textPrimary
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val cur = flatItems.getOrNull(currentVisibleIndex)
                                            if (cur != null) {
                                                selectedExcerpt = cur.text
                                                selectedChapterTitle = cur.chapterTitle
                                                selectedParagraphIndex = cur.globalIndex
                                                val chapterText = flatItems
                                                    .filter { it.chapterIndex == cur.chapterIndex }
                                                    .joinToString("\n\n") { it.text }
                                                onResetAiState()
                                                showAiSheet = true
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
                                modifier = Modifier.weight(1f).height(46.dp)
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
                                modifier = Modifier.weight(1f).height(42.dp)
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

        // AI Auto-Annotation Sheet
        if (showAiSheet) {
            ModalBottomSheet(
                onDismissRequest = { showAiSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = Color(0xFF141720),
                contentColor = WarmIvory
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ChampagneGold)
                        Text(
                            text = "Anotasi Otomatis AI",
                            fontFamily = PlayfairDisplayFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 20.sp,
                            color = WarmIvory
                        )
                    }

                    if (selectedExcerpt.isNotBlank()) {
                        Surface(
                            color = ObsidianBlack.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(0.6.dp, ChampagneGold.copy(alpha = 0.25f))
                        ) {
                            Text(
                                text = "“${selectedExcerpt.take(260)}${if (selectedExcerpt.length > 260) "…" else ""}”",
                                fontFamily = LoraFontFamily,
                                fontStyle = FontStyle.Italic,
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmIvory.copy(alpha = 0.9f),
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    when (aiState) {
                        is AiUiState.Idle -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { onGenerateAiAnnotation(book.title, selectedChapterTitle, selectedExcerpt) },
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold, contentColor = ObsidianBlack),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Analisis Kutipan")
                                }
                                OutlinedButton(
                                    onClick = {
                                        onSaveAnnotation(
                                            book.id,
                                            book.title,
                                            selectedChapterTitle,
                                            selectedParagraphIndex,
                                            selectedExcerpt,
                                            "Sorotan manual dari halaman baca.",
                                            AnnotationCategory.HIGHLIGHT,
                                            HighlightColorKey.GOLD
                                        )
                                        showAiSheet = false
                                    },
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(0.8.dp, ChampagneGold.copy(alpha = 0.5f))
                                ) {
                                    Text("Sorot Saja", color = WarmGoldBright)
                                }
                            }
                        }
                        is AiUiState.Loading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(vertical = 12.dp)
                            ) {
                                CircularProgressIndicator(color = ChampagneGold, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                                Text("Meramu anotasi & wawasan cerdas…", color = WarmGoldBright, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        is AiUiState.Streaming -> {
                            Text(aiState.text, style = MaterialTheme.typography.bodyMedium, color = WarmIvory)
                        }
                        is AiUiState.SummarySuccess -> {
                            Text(aiState.text, style = MaterialTheme.typography.bodyMedium, color = WarmIvory)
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
                                    showAiSheet = false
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
                                        selectedExcerpt,
                                        note,
                                        AnnotationCategory.AI_INSIGHT,
                                        aiState.result.suggestedColor
                                    )
                                    onResetAiState()
                                    showAiSheet = false
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold, contentColor = ObsidianBlack),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Simpan ke Cloud")
                            }
                        }
                        is AiUiState.Error -> {
                            Text(aiState.message, color = CrimsonError, style = MaterialTheme.typography.bodySmall)
                            Button(
                                onClick = { onGenerateAiAnnotation(book.title, selectedChapterTitle, selectedExcerpt) },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold, contentColor = ObsidianBlack)
                            ) {
                                Text("Coba Lagi")
                            }
                        }
                    }
                }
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
