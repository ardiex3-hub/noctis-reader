package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AnnotationCategory
import com.example.data.AnnotationRecord
import com.example.data.BookRecord
import com.example.data.DataUiState
import com.example.data.HighlightColorKey
import com.example.ui.AiUiState
import com.example.ui.components.AiSparkleBadge
import com.example.ui.components.NoctisConfirmDialog
import com.example.ui.components.NoctisEmptyStateCard
import com.example.ui.components.highlightColorForKey
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.MutedParchment
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.SubtleTaupe
import com.example.ui.theme.WarmGoldBright
import com.example.ui.theme.WarmIvory

@Composable
fun AnnotationsScreen(
    annotationsState: DataUiState<List<AnnotationRecord>>,
    books: List<BookRecord>,
    aiState: AiUiState,
    hasCustomApiKey: Boolean,
    onGenerateAiAnnotation: (String, String, String) -> Unit,
    onSaveAiAnnotation: (String, String, String, String, AnnotationCategory, HighlightColorKey) -> Unit,
    onResetAiState: () -> Unit,
    onDeleteAnnotation: (String) -> Unit,
    onJumpToBook: (String) -> Unit,
    onOpenApiKeySettings: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var selectedCategory by remember { mutableStateOf<AnnotationCategory?>(null) }
    var showQuickAiDialog by remember { mutableStateOf(false) }
    var pendingDeleteAnnotationId by remember { mutableStateOf<String?>(null) }
    var copiedAnnotationId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(copiedAnnotationId) {
        if (copiedAnnotationId != null) {
            delay(1500L)
            copiedAnnotationId = null
        }
    }

    val allItems = (annotationsState as? DataUiState.Success)?.data.orEmpty()
    val filtered = remember(allItems, selectedCategory) {
        if (selectedCategory == null) allItems else allItems.filter { it.parsedCategory == selectedCategory }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (hasCustomApiKey) "GEMINI API PRIBADI AKTIF" else "WAWASAN & SOROTAN",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold,
                            letterSpacing = 1.6.sp
                        )
                        Text(
                            text = "Anotasi AI",
                            fontFamily = PlayfairDisplayFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 28.sp,
                            color = WarmIvory
                        )
                    }
                    Button(
                        onClick = {
                            onResetAiState()
                            showQuickAiDialog = true
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChampagneGold,
                            contentColor = ObsidianBlack
                        ),
                        modifier = Modifier.testTag("quick_ai_annotate_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Analisis AI", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            item {
                Surface(
                    onClick = onOpenApiKeySettings,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.7.dp, ChampagneGold.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = "Kunci API Gemini",
                            tint = ChampagneGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (hasCustomApiKey) {
                                "Menggunakan Kunci API Gemini pribadi. Ketuk untuk ubah."
                            } else {
                                "Anotasi bermasalah? Ketuk untuk tambah Kunci API Gemini sendiri."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedParchment,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("Semua (${allItems.size})", style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                labelColor = MutedParchment,
                                selectedContainerColor = GoldContainer,
                                selectedLabelColor = WarmGoldBright
                            ),
                            shape = RoundedCornerShape(50)
                        )
                    }
                    items(AnnotationCategory.entries) { cat ->
                        val selected = selectedCategory == cat
                        FilterChip(
                            selected = selected,
                            onClick = { selectedCategory = if (selected) null else cat },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                labelColor = MutedParchment,
                                selectedContainerColor = GoldContainer,
                                selectedLabelColor = WarmGoldBright
                            ),
                            shape = RoundedCornerShape(50)
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    NoctisEmptyStateCard(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Belum Ada Anotasi",
                        description = stringResource(R.string.empty_annotations_desc),
                        actionLabel = "Buat Anotasi AI",
                        onAction = {
                            onResetAiState()
                            showQuickAiDialog = true
                        }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { ann ->
                    val accent = highlightColorForKey(ann.parsedColor)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(0.7.dp, accent.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .fillMaxHeight()
                                    .background(accent)
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AiSparkleBadge(label = ann.parsedCategory.label)
                                    Row {
                                        if (books.any { it.id == ann.bookId }) {
                                            IconButton(onClick = { onJumpToBook(ann.bookId) }) {
                                                Icon(
                                                    Icons.Rounded.MenuBook,
                                                    contentDescription = "Buka buku",
                                                    tint = ChampagneGold,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        val isCopied = copiedAnnotationId == ann.id
                                        IconButton(
                                            onClick = {
                                                clipboard.setText(AnnotatedString("\"${ann.excerpt}\"\n\n${ann.note}"))
                                                copiedAnnotationId = ann.id
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (isCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                                contentDescription = if (isCopied) "Disalin" else "Salin",
                                                tint = if (isCopied) com.example.ui.theme.EmeraldAccent else MutedParchment,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                        IconButton(onClick = { pendingDeleteAnnotationId = ann.id }) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "Hapus",
                                                tint = CrimsonError,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "“${ann.excerpt}”",
                                    fontFamily = LoraFontFamily,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = 14.5.sp,
                                    lineHeight = 22.sp,
                                    color = WarmIvory
                                )
                                if (ann.note.isNotBlank()) {
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = ann.note,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MutedParchment
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "${ann.bookTitle}${if (ann.chapterTitle.isNotBlank()) " · ${ann.chapterTitle}" else ""} · Bag. ${ann.pageNumber + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SubtleTaupe
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(92.dp)) }
        }

        pendingDeleteAnnotationId?.let { idToDelete ->
            NoctisConfirmDialog(
                title = "Hapus Anotasi?",
                message = "Sorotan dan catatan AI ini akan dihapus permanen dari akun cloud Anda.",
                confirmLabel = "Hapus",
                onConfirm = {
                    pendingDeleteAnnotationId = null
                    onDeleteAnnotation(idToDelete)
                },
                onDismiss = { pendingDeleteAnnotationId = null }
            )
        }
    }

    if (showQuickAiDialog) {
        var excerptInput by remember { mutableStateOf("") }
        var selectedBookId by remember { mutableStateOf(books.firstOrNull()?.id ?: "manual") }
        val activeSelectedBook = books.firstOrNull { it.id == selectedBookId } ?: books.firstOrNull()
        val defaultTitle = activeSelectedBook?.title ?: "Catatan Bebas"

        AlertDialog(
            onDismissRequest = {
                onResetAiState()
                showQuickAiDialog = false
            },
            containerColor = Color(0xFF151822),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ChampagneGold)
                    Text("Anotasi Otomatis AI", color = WarmIvory)
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (books.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(books, key = { it.id }) { b ->
                                val selected = b.id == selectedBookId
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedBookId = b.id },
                                    label = {
                                        Text(
                                            b.title,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = ObsidianBlack.copy(alpha = 0.6f),
                                        labelColor = MutedParchment,
                                        selectedContainerColor = GoldContainer,
                                        selectedLabelColor = WarmGoldBright
                                    ),
                                    shape = RoundedCornerShape(50)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = excerptInput,
                        onValueChange = { excerptInput = it },
                        placeholder = { Text("Tempel paragraf atau kutipan buku di sini…", color = SubtleTaupe) },
                        minLines = 3,
                        maxLines = 6,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ChampagneGold,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedTextColor = WarmIvory,
                            unfocusedTextColor = WarmIvory
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    when (aiState) {
                        is AiUiState.Loading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(color = ChampagneGold, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                Text("Menganalisis kutipan dengan AI…", color = WarmGoldBright, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        is AiUiState.Error -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(aiState.message, color = CrimsonError, style = MaterialTheme.typography.bodySmall)
                                TextButton(onClick = {
                                    onResetAiState()
                                    showQuickAiDialog = false
                                    onOpenApiKeySettings()
                                }) {
                                    Icon(Icons.Rounded.Key, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Tambah / Ubah API Key Gemini", color = ChampagneGold)
                                }
                            }
                        }
                        is AiUiState.AnnotationSuccess -> {
                            Surface(
                                color = ObsidianBlack.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(0.75.dp, ChampagneGold.copy(alpha = 0.35f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("Ringkasan", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                                    Text(aiState.result.summary, style = MaterialTheme.typography.bodySmall, color = WarmIvory)
                                    Text("Wawasan", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                                    Text(aiState.result.insight, style = MaterialTheme.typography.bodySmall, color = MutedParchment)
                                    if (aiState.result.vocabulary.isNotEmpty()) {
                                        Text("Kosakata", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                                        Text(aiState.result.vocabulary.joinToString("\n• ", prefix = "• "), style = MaterialTheme.typography.bodySmall, color = MutedParchment)
                                    }
                                    Text("Refleksi", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                                    Text(aiState.result.reflectionQuestion, style = MaterialTheme.typography.bodySmall, color = WarmGoldBright, fontStyle = FontStyle.Italic)
                                }
                            }
                        }
                        else -> Unit
                    }
                }
            },
            confirmButton = {
                if (aiState is AiUiState.AnnotationSuccess) {
                    Button(
                        onClick = {
                            val combinedNote = buildString {
                                append("Ringkasan: ${aiState.result.summary}\n")
                                append("Wawasan: ${aiState.result.insight}\n")
                                append("Refleksi: ${aiState.result.reflectionQuestion}")
                            }
                            onSaveAiAnnotation(
                                activeSelectedBook?.id ?: "manual",
                                defaultTitle,
                                aiState.excerpt.ifBlank { excerptInput },
                                combinedNote,
                                AnnotationCategory.AI_INSIGHT,
                                aiState.result.suggestedColor
                            )
                            onResetAiState()
                            showQuickAiDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold, contentColor = ObsidianBlack)
                    ) {
                        Text("Simpan ke Cloud")
                    }
                } else {
                    Button(
                        onClick = { onGenerateAiAnnotation(defaultTitle, "Catatan", excerptInput) },
                        enabled = excerptInput.isNotBlank() && aiState !is AiUiState.Loading,
                        colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold, contentColor = ObsidianBlack)
                    ) {
                        Text("Analisis")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    onResetAiState()
                    showQuickAiDialog = false
                }) {
                    Text("Tutup", color = MutedParchment)
                }
            }
        )
    }
}
