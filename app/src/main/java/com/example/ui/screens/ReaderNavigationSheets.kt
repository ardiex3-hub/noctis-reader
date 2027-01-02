package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AnnotationRecord
import com.example.data.BookChapter
import com.example.ui.components.highlightColorForKey
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.ReaderPalette
import kotlin.math.roundToInt

data class ChapterNavItem(
    val chapterIndex: Int,
    val title: String,
    val startGlobalIndex: Int,
    val paragraphCount: Int,
    val progressPercent: Int
)

data class SearchableParagraph(
    val globalIndex: Int,
    val chapterTitle: String,
    val text: String
)

data class InBookSearchMatch(
    val globalIndex: Int,
    val chapterTitle: String,
    val snippet: String,
    val matchStartInSnippet: Int,
    val matchEndInSnippet: Int,
    val chapterIndex: Int = 0
)

data class InBookSearchResult(
    val totalCount: Int,
    val matches: List<InBookSearchMatch>
)

fun buildChapterNavItems(chapters: List<BookChapter>): List<ChapterNavItem> {
    if (chapters.isEmpty()) return emptyList()
    val totalParagraphs = chapters.sumOf { it.paragraphs.size }
    if (totalParagraphs == 0) return emptyList()
    val lastIdx = (totalParagraphs - 1).coerceAtLeast(1).toFloat()

    return buildList {
        var cursor = 0
        chapters.forEach { chapter ->
            val count = chapter.paragraphs.size
            if (count > 0) {
                val percent = ((cursor.toFloat() / lastIdx) * 100f).roundToInt().coerceIn(0, 100)
                add(
                    ChapterNavItem(
                        chapterIndex = chapter.index,
                        title = chapter.title.ifBlank { "Bab ${size + 1}" },
                        startGlobalIndex = cursor,
                        paragraphCount = count,
                        progressPercent = percent
                    )
                )
                cursor += count
            }
        }
    }
}

fun searchInBook(
    paragraphs: List<SearchableParagraph>,
    query: String,
    maxResults: Int = 150
): InBookSearchResult = searchInBookIndexed(
    size = paragraphs.size,
    getGlobalIndex = { paragraphs[it].globalIndex },
    getChapterTitle = { paragraphs[it].chapterTitle },
    getText = { paragraphs[it].text },
    query = query,
    maxResults = maxResults
)

/**
 * Zero-allocation in-book search: scans paragraphs directly using ignoreCase=true
 * without allocating lowercase copies or wrapper lists for an entire novel.
 */
fun searchInBookIndexed(
    size: Int,
    getGlobalIndex: (Int) -> Int,
    getChapterTitle: (Int) -> String,
    getText: (Int) -> String,
    query: String,
    maxResults: Int = 150,
    onCheckActive: () -> Unit = {}
): InBookSearchResult {
    val trimmed = query.trim()
    if (trimmed.length < 2 || size <= 0) {
        return InBookSearchResult(totalCount = 0, matches = emptyList())
    }

    val queryLen = trimmed.length
    var totalMatches = 0
    val matches = ArrayList<InBookSearchMatch>(minOf(maxResults, 32))

    for (i in 0 until size) {
        if ((i and 0xFF) == 0) onCheckActive()
        val text = getText(i)
        if (text.length < queryLen) continue
        var fromIndex = 0
        while (true) {
            val found = text.indexOf(trimmed, fromIndex, ignoreCase = true)
            if (found < 0) break
            totalMatches++

            if (matches.size < maxResults) {
                val radius = 64
                val rawStart = (found - radius).coerceAtLeast(0)
                val rawEnd = (found + queryLen + radius).coerceAtMost(text.length)

                val prefix = if (rawStart > 0) "…" else ""
                val suffix = if (rawEnd < text.length) "…" else ""
                val body = text.substring(rawStart, rawEnd).replace('\n', ' ')
                val matchStart = prefix.length + (found - rawStart)
                val matchEnd = (matchStart + queryLen).coerceAtMost(prefix.length + body.length)

                matches.add(
                    InBookSearchMatch(
                        globalIndex = getGlobalIndex(i),
                        chapterTitle = getChapterTitle(i),
                        snippet = prefix + body + suffix,
                        matchStartInSnippet = matchStart,
                        matchEndInSnippet = matchEnd
                    )
                )
            }
            fromIndex = found + queryLen
        }
    }

    return InBookSearchResult(totalCount = totalMatches, matches = matches)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderTocSheet(
    bookTitle: String,
    isPdf: Boolean,
    chapters: List<ChapterNavItem>,
    activeChapterIndex: Int,
    pdfPageCount: Int,
    currentPdfPage: Int,
    bookAnnotations: List<AnnotationRecord>,
    palette: ReaderPalette,
    onSelectChapter: (ChapterNavItem) -> Unit,
    onSelectPdfPage: (Int) -> Unit,
    onSelectAnnotation: (AnnotationRecord) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Daftar Isi / Halaman, 1 = Sorotan

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surface,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isPdf) "Navigasi Halaman Cepat" else "Daftar Isi",
                        fontFamily = PlayfairDisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 21.sp,
                        color = palette.textPrimary
                    )
                    Text(
                        text = bookTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("toc_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Tutup daftar isi",
                        tint = palette.textSecondary
                    )
                }
            }

            // Segmented Tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SheetSegmentTab(
                    label = if (isPdf) "Halaman (${pdfPageCount.coerceAtLeast(1)})" else "Bab (${chapters.size})",
                    selected = selectedTab == 0,
                    icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                    palette = palette,
                    testTag = "toc_tab_chapters",
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.weight(1f)
                )
                SheetSegmentTab(
                    label = "Sorotan (${bookAnnotations.size})",
                    selected = selectedTab == 1,
                    icon = Icons.Rounded.Bookmark,
                    palette = palette,
                    testTag = "toc_tab_annotations",
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = palette.divider, thickness = 0.7.dp)

            if (selectedTab == 1) {
                AnnotationJumpList(
                    annotations = bookAnnotations,
                    isPdf = isPdf,
                    palette = palette,
                    onSelectAnnotation = onSelectAnnotation
                )
            } else if (isPdf) {
                PdfQuickJumpSection(
                    pdfPageCount = pdfPageCount,
                    currentPdfPage = currentPdfPage,
                    palette = palette,
                    onSelectPdfPage = onSelectPdfPage
                )
            } else {
                ChapterJumpList(
                    chapters = chapters,
                    activeChapterIndex = activeChapterIndex,
                    palette = palette,
                    onSelectChapter = onSelectChapter
                )
            }
        }
    }
}

@Composable
private fun SheetSegmentTab(
    label: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    palette: ReaderPalette,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = if (selected) palette.accent.copy(alpha = 0.16f) else palette.background,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(0.8.dp, if (selected) palette.accent else palette.divider),
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) palette.accent else palette.textSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) palette.accent else palette.textSecondary,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ChapterJumpList(
    chapters: List<ChapterNavItem>,
    activeChapterIndex: Int,
    palette: ReaderPalette,
    onSelectChapter: (ChapterNavItem) -> Unit
) {
    if (chapters.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Tidak ada bab terstruktur pada buku ini.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
        }
        return
    }

    val listState = rememberLazyListState()
    LaunchedEffect(chapters, activeChapterIndex) {
        val activePos = chapters.indexOfFirst { it.chapterIndex == activeChapterIndex }
        if (activePos > 1) {
            listState.scrollToItem((activePos - 1).coerceAtLeast(0))
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 420.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(vertical = 4.dp)
    ) {
        items(items = chapters, key = { it.chapterIndex }) { item ->
            val isActive = item.chapterIndex == activeChapterIndex
            Surface(
                onClick = { onSelectChapter(item) },
                color = if (isActive) palette.highlightFill else palette.background.copy(alpha = 0.65f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    width = if (isActive) 0.9.dp else 0.5.dp,
                    color = if (isActive) palette.accent.copy(alpha = 0.6f) else palette.divider
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag("toc_chapter_item_${item.chapterIndex}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            if (isActive) {
                                drawRect(
                                    color = palette.accent,
                                    topLeft = Offset(0f, 10f),
                                    size = Size(8f, size.height - 20f)
                                )
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            fontFamily = LoraFontFamily,
                            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                            fontSize = 15.sp,
                            color = if (isActive) palette.accent else palette.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (item.paragraphCount > 0) {
                                "${item.paragraphCount} paragraf · ${item.progressPercent}%"
                            } else {
                                "Bab ${item.chapterIndex + 1} · ${item.progressPercent}%"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                    if (isActive) {
                        Surface(
                            color = palette.accent,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "Dibaca",
                                style = MaterialTheme.typography.labelSmall,
                                color = ObsidianBlack,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfQuickJumpSection(
    pdfPageCount: Int,
    currentPdfPage: Int,
    palette: ReaderPalette,
    onSelectPdfPage: (Int) -> Unit
) {
    val safeTotal = pdfPageCount.coerceAtLeast(1)
    var pageInput by remember { mutableStateOf((currentPdfPage + 1).toString()) }
    var inputError by remember { mutableStateOf<String?>(null) }

    val submitPage: () -> Unit = {
        val parsed = pageInput.trim().toIntOrNull()
        if (parsed == null || parsed < 1 || parsed > safeTotal) {
            inputError = "Masukkan nomor halaman antara 1 dan $safeTotal."
        } else {
            inputError = null
            onSelectPdfPage(parsed - 1)
        }
    }

    val quickMilestones = remember(safeTotal) {
        listOf(
            "Awal" to 0,
            "25%" to ((safeTotal - 1) * 0.25f).roundToInt(),
            "50%" to ((safeTotal - 1) * 0.50f).roundToInt(),
            "75%" to ((safeTotal - 1) * 0.75f).roundToInt(),
            "Akhir" to (safeTotal - 1)
        ).distinctBy { it.second }
    }

    val pageGridItems = remember(safeTotal) {
        if (safeTotal <= 24) {
            (0 until safeTotal).toList()
        } else {
            buildList {
                add(0)
                var p = 9
                while (p < safeTotal - 1) {
                    add(p)
                    p += 10
                }
                add(safeTotal - 1)
            }.distinct()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "PDF berbasis gambar tidak memuat daftar bab internal. Gunakan lompat halaman cepat di bawah ini.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = pageInput,
                onValueChange = { raw ->
                    pageInput = raw.filter { it.isDigit() }
                    inputError = null
                },
                label = { Text("Halaman (1–$safeTotal)") },
                isError = inputError != null,
                supportingText = if (inputError != null) {
                    { Text(inputError ?: "", color = CrimsonError) }
                } else null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Go
                ),
                keyboardActions = KeyboardActions(onGo = { submitPage() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.divider,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary,
                    focusedLabelColor = palette.accent,
                    unfocusedLabelColor = palette.textSecondary,
                    cursorColor = palette.accent
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("pdf_jump_input")
            )
            Button(
                onClick = submitPage,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = ObsidianBlack
                ),
                modifier = Modifier
                    .padding(top = 8.dp)
                    .heightIn(min = 52.dp)
                    .testTag("pdf_jump_go_button")
            ) {
                Text("Lompat", fontWeight = FontWeight.SemiBold)
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(quickMilestones) { (label, targetIdx) ->
                val isCurrent = targetIdx == currentPdfPage
                Surface(
                    onClick = { onSelectPdfPage(targetIdx) },
                    color = if (isCurrent) palette.accent.copy(alpha = 0.22f) else palette.background,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(0.7.dp, if (isCurrent) palette.accent else palette.divider),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = "$label (${targetIdx + 1})",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isCurrent) palette.accent else palette.textPrimary
                        )
                    }
                }
            }
        }

        Text(
            text = if (safeTotal <= 24) "Pilih Halaman" else "Lompat per 10 Halaman",
            style = MaterialTheme.typography.labelMedium,
            color = palette.textSecondary
        )

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 68.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 220.dp)
        ) {
            items(pageGridItems) { pageIdx ->
                val isCurrent = pageIdx == currentPdfPage
                Surface(
                    onClick = { onSelectPdfPage(pageIdx) },
                    color = if (isCurrent) palette.accent else palette.background,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.7.dp, if (isCurrent) palette.accent else palette.divider),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${pageIdx + 1}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isCurrent) ObsidianBlack else palette.textPrimary,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnnotationJumpList(
    annotations: List<AnnotationRecord>,
    isPdf: Boolean,
    palette: ReaderPalette,
    onSelectAnnotation: (AnnotationRecord) -> Unit
) {
    if (annotations.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MenuBook,
                    contentDescription = null,
                    tint = palette.textSecondary.copy(alpha = 0.6f),
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    text = "Belum ada sorotan di buku ini.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
                if (!isPdf) {
                    Text(
                        text = "Ketuk paragraf saat membaca untuk menyorot.",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary.copy(alpha = 0.8f)
                    )
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 420.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 4.dp)
    ) {
        items(items = annotations, key = { it.id.ifBlank { "${it.pageNumber}_${it.excerpt.hashCode()}" } }) { ann ->
            val accent = highlightColorForKey(ann.parsedColor)
            Surface(
                onClick = { onSelectAnnotation(ann) },
                color = palette.background.copy(alpha = 0.72f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(0.6.dp, accent.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            drawRect(
                                color = accent,
                                topLeft = Offset(0f, 10f),
                                size = Size(8f, size.height - 20f)
                            )
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = ann.chapterTitle.ifBlank { if (isPdf) "Halaman ${ann.pageNumber + 1}" else "Paragraf ${ann.pageNumber + 1}" },
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (ann.excerpt.isNotBlank()) {
                            Text(
                                text = ann.excerpt,
                                fontFamily = LoraFontFamily,
                                fontStyle = FontStyle.Italic,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (ann.note.isNotBlank()) {
                            Text(
                                text = ann.note,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderSearchSheet(
    isPdf: Boolean,
    query: String,
    isSearching: Boolean,
    totalMatches: Int,
    matches: List<InBookSearchMatch>,
    palette: ReaderPalette,
    onQueryChange: (String) -> Unit,
    onSelectMatch: (Int, InBookSearchMatch) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surface,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Cari dalam Buku",
                    fontFamily = PlayfairDisplayFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 21.sp,
                    color = palette.textPrimary
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("search_sheet_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Tutup pencarian",
                        tint = palette.textSecondary
                    )
                }
            }

            if (isPdf) {
                Surface(
                    color = palette.background.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(0.7.dp, palette.divider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Pencarian teks tersedia untuk buku ePub, TXT, MD, HTML, dan FB2.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Berkas PDF dirender sebagai halaman gambar tanpa ekstraksi teks bawaan. Gunakan Daftar Isi untuk lompat cepat ke nomor halaman.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
                return@ModalBottomSheet
            }

            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Ketik kata atau frasa…", color = palette.textSecondary) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = palette.accent
                    )
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { onQueryChange("") },
                            modifier = Modifier.testTag("search_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Hapus pencarian",
                                tint = palette.textSecondary
                            )
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { /* debounced live search already runs */ }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.divider,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary,
                    cursorColor = palette.accent
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reader_search_input")
            )

            val trimmed = query.trim()
            when {
                trimmed.length < 2 -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 26.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Ketik minimal 2 huruf untuk mencari di seluruh bab.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }

                isSearching -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(
                            color = palette.accent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Mencari \"$trimmed\"…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                }

                matches.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Tidak ditemukan hasil untuk \"$trimmed\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                }

                else -> {
                    val summaryText = if (totalMatches > matches.size) {
                        "Menampilkan ${matches.size} dari $totalMatches kecocokan"
                    } else {
                        "Ditemukan $totalMatches kecocokan"
                    }
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accent
                    )

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 390.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        itemsIndexed(
                            items = matches,
                            key = { idx, m -> "${idx}_${m.globalIndex}_${m.matchStartInSnippet}" }
                        ) { matchIdx, match ->
                            SearchResultSnippetCard(
                                match = match,
                                palette = palette,
                                onClick = { onSelectMatch(matchIdx, match) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultSnippetCard(
    match: InBookSearchMatch,
    palette: ReaderPalette,
    onClick: () -> Unit
) {
    val annotated = remember(match.snippet, match.matchStartInSnippet, match.matchEndInSnippet, palette.accent) {
        buildAnnotatedString {
            val start = match.matchStartInSnippet.coerceIn(0, match.snippet.length)
            val end = match.matchEndInSnippet.coerceIn(start, match.snippet.length)
            append(match.snippet.substring(0, start))
            withStyle(
                SpanStyle(
                    fontWeight = FontWeight.Bold,
                    color = palette.accent,
                    background = palette.accent.copy(alpha = 0.2f)
                )
            ) {
                append(match.snippet.substring(start, end))
            }
            append(match.snippet.substring(end))
        }
    }

    Surface(
        onClick = onClick,
        color = palette.background.copy(alpha = 0.72f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(0.6.dp, palette.divider),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = match.chapterTitle,
                style = MaterialTheme.typography.labelSmall,
                color = palette.accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = annotated,
                fontFamily = LoraFontFamily,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textPrimary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun FloatingSearchNavigatorBar(
    query: String,
    activeIndex: Int,
    resultCount: Int,
    totalCount: Int,
    palette: ReaderPalette,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onOpenSearch: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = palette.surface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(0.8.dp, palette.accent.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onOpenSearch)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "\"${query.trim()}\"",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                val countLabel = if (totalCount > resultCount) {
                    "${activeIndex + 1}/$resultCount+"
                } else {
                    "${activeIndex + 1}/$resultCount"
                }
                Text(
                    text = countLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accent,
                    fontWeight = FontWeight.SemiBold
                )
            }
            IconButton(
                onClick = onPrev,
                modifier = Modifier.testTag("search_nav_prev")
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = "Hasil sebelumnya",
                    tint = palette.textPrimary
                )
            }
            IconButton(
                onClick = onNext,
                modifier = Modifier.testTag("search_nav_next")
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Hasil berikutnya",
                    tint = palette.textPrimary
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("search_nav_close")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Tutup navigasi pencarian",
                    tint = palette.textSecondary
                )
            }
        }
    }
}
