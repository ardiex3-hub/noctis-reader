package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BookRecord
import com.example.data.DataUiState
import com.example.data.ReadingStatus
import com.example.ui.ScanStatus
import com.example.ui.components.FlatBookCover
import com.example.ui.components.NoctisConfirmDialog
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.MutedParchment
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SubtleTaupe
import com.example.ui.theme.WarmGoldBright
import com.example.ui.theme.WarmIvory
import kotlin.math.roundToInt

private enum class HomeFilter(val label: String) {
    ALL("Semua"),
    READING("Dibaca"),
    FAVORITE("Favorit"),
    EPUB("ePub"),
    PDF("PDF")
}

private val HairlineBorder = Color(0x14FFFFFF)
private val CardSurfaceElevated = Color(0xFF151923)
private val FlatCardShape = RoundedCornerShape(14.dp)
private val FilterPillShape = RoundedCornerShape(50)

/**
 * Ultra-fast, zero-lag flat Home screen (Beranda):
 * - Zero 3D bookshelf, zero nested LazyRows, zero per-row disk I/O or cover coroutines.
 * - First launch is clean & empty with only Pindai Folder and Impor File.
 */
@Composable
fun ShelfScreen(
    booksState: DataUiState<List<BookRecord>>,
    scanStatus: ScanStatus,
    coverVersion: Int = 0,
    onScanFolderClick: () -> Unit,
    onImportFilesClick: () -> Unit,
    onOpenBook: (BookRecord, Boolean) -> Unit,
    onToggleFavorite: (BookRecord) -> Unit,
    onMarkStatus: (BookRecord, ReadingStatus) -> Unit,
    onDeleteBook: (BookRecord) -> Unit
) {
    val allBooks = (booksState as? DataUiState.Success)?.data.orEmpty()
    var query by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(HomeFilter.ALL) }
    var pendingDeleteBook by remember { mutableStateOf<BookRecord?>(null) }

    val filteredBooks by remember(allBooks) {
        derivedStateOf {
            val q = query.trim()
            val filter = activeFilter
            allBooks.filter { book ->
                val matchFilter = when (filter) {
                    HomeFilter.ALL -> true
                    HomeFilter.READING -> book.progressPercent > 0.0 || book.parsedStatus == ReadingStatus.READING
                    HomeFilter.FAVORITE -> book.favorite
                    HomeFilter.EPUB -> !book.isPdfFile
                    HomeFilter.PDF -> book.isPdfFile
                }
                if (!matchFilter) return@filter false
                if (q.isEmpty()) true
                else book.title.contains(q, ignoreCase = true) ||
                    book.fileName.contains(q, ignoreCase = true) ||
                    book.author.contains(q, ignoreCase = true)
            }
        }
    }

    val continueBook = remember(allBooks) {
        allBooks.firstOrNull { it.lastReadAt != null || it.progressPercent > 0.0 }
    }

    val libraryCountLabel = remember(allBooks.size) {
        when (allBooks.size) {
            0 -> "Belum ada koleksi"
            1 -> "1 buku di perangkat"
            else -> "${allBooks.size} buku di perangkat"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        if (booksState is DataUiState.Success && allBooks.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 440.dp)
                    .align(Alignment.Center)
                    .padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    color = CardSurfaceElevated,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(0.75.dp, ChampagneGold.copy(alpha = 0.25f)),
                    modifier = Modifier.size(72.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CreateNewFolder,
                            contentDescription = "Folder buku kosong",
                            tint = ChampagneGold,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
                Spacer(Modifier.height(22.dp))
                Text(
                    text = "Noctis",
                    fontFamily = PlayfairDisplayFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 32.sp,
                    letterSpacing = 0.5.sp,
                    color = WarmIvory
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Ruang baca offline yang ringan dan tenang. Pilih folder buku di perangkat atau impor berkas satuan.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedParchment,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "EPUB  ·  PDF  ·  TXT  ·  MD  ·  HTML  ·  FB2",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        letterSpacing = 0.9.sp
                    ),
                    color = SubtleTaupe,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(30.dp))
                Button(
                    onClick = onScanFolderClick,
                    enabled = !scanStatus.isScanning,
                    shape = FilterPillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ChampagneGold,
                        contentColor = ObsidianBlack
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("home_scan_folder_button")
                ) {
                    if (scanStatus.isScanning) {
                        CircularProgressIndicator(
                            color = ObsidianBlack,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Memindai…", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    } else {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Pindai Folder", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onImportFilesClick,
                    enabled = !scanStatus.isScanning,
                    shape = FilterPillShape,
                    border = BorderStroke(0.9.dp, ChampagneGold.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("home_import_file_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Impor File", color = WarmGoldBright, style = MaterialTheme.typography.titleSmall)
                }
                if (scanStatus.message.isNotBlank()) {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = scanStatus.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedParchment,
                        textAlign = TextAlign.Center
                    )
                }
            }
            return@Box
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "header", contentType = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Noctis",
                            fontFamily = PlayfairDisplayFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 27.sp,
                            letterSpacing = 0.3.sp,
                            color = WarmIvory
                        )
                        Text(
                            text = libraryCountLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = SubtleTaupe
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = onImportFilesClick,
                            enabled = !scanStatus.isScanning,
                            modifier = Modifier.testTag("home_import_icon")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Impor file",
                                tint = ChampagneGold
                            )
                        }
                        IconButton(
                            onClick = onScanFolderClick,
                            enabled = !scanStatus.isScanning,
                            modifier = Modifier.testTag("home_scan_icon")
                        ) {
                            if (scanStatus.isScanning) {
                                CircularProgressIndicator(
                                    color = ChampagneGold,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.FolderOpen,
                                    contentDescription = "Pindai folder",
                                    tint = ChampagneGold
                                )
                            }
                        }
                    }
                }
            }

            // Subtle scanning banner only when active
            item(key = "scan_banner", contentType = "scan_banner") {
                AnimatedVisibility(
                    visible = scanStatus.isScanning,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        color = GoldContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.6.dp, ChampagneGold.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                color = ChampagneGold,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = scanStatus.message.ifBlank { "Memindai folder buku…" },
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmGoldBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Polished editorial Continue Reading hero card
            if (continueBook != null && query.isBlank() && activeFilter == HomeFilter.ALL) {
                item(key = "continue_${continueBook.id}", contentType = "continue") {
                    ContinueReadingHeroCard(
                        book = continueBook,
                        coverVersion = coverVersion,
                        onOpen = { onOpenBook(continueBook, false) }
                    )
                }
            }

            // Crisp flat search bar
            item(key = "search", contentType = "search") {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(
                            text = "Cari judul atau nama berkas…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SubtleTaupe
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = ChampagneGold.copy(alpha = 0.85f),
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Hapus pencarian",
                                    tint = MutedParchment
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = FlatCardShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ChampagneGold.copy(alpha = 0.6f),
                        unfocusedBorderColor = HairlineBorder,
                        focusedContainerColor = SlateSurface,
                        unfocusedContainerColor = SlateSurface,
                        focusedTextColor = WarmIvory,
                        unfocusedTextColor = WarmIvory,
                        cursorColor = ChampagneGold
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_search_input")
                )
            }

            // Non-scrolling single-pass filter pill row (zero nested LazyRow overhead)
            item(key = "filters", contentType = "filters") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HomeFilter.entries.forEach { filter ->
                        val selected = activeFilter == filter
                        Surface(
                            onClick = { activeFilter = filter },
                            color = if (selected) GoldContainer else SlateSurface,
                            shape = FilterPillShape,
                            border = BorderStroke(
                                width = 0.6.dp,
                                color = if (selected) ChampagneGold.copy(alpha = 0.55f) else HairlineBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("home_filter_${filter.name.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            ) {
                                Text(
                                    text = filter.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = if (selected) WarmGoldBright else MutedParchment,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            if (filteredBooks.isEmpty()) {
                item(key = "empty_filter", contentType = "empty") {
                    Surface(
                        color = SlateSurface.copy(alpha = 0.65f),
                        shape = FlatCardShape,
                        border = BorderStroke(0.6.dp, HairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 32.dp, horizontal = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Tidak ada buku yang cocok",
                                style = MaterialTheme.typography.titleSmall,
                                color = WarmIvory
                            )
                            Text(
                                text = "Coba ubah filter atau kata kunci pencarian.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SubtleTaupe
                            )
                        }
                    }
                }
            } else {
                items(
                    items = filteredBooks,
                    key = { it.id.ifBlank { it.fileName.ifBlank { it.title } } },
                    contentType = { "flat_book_row" }
                ) { book ->
                    FlatBookRow(
                        book = book,
                        coverVersion = coverVersion,
                        onOpen = { onOpenBook(book, false) },
                        onToggleFavorite = { onToggleFavorite(book) },
                        onDelete = { pendingDeleteBook = book }
                    )
                }
            }

            item(key = "bottom_spacer") { Spacer(Modifier.height(84.dp)) }
        }

        pendingDeleteBook?.let { bookToDelete ->
            NoctisConfirmDialog(
                title = "Hapus dari Daftar?",
                message = "\"${bookToDelete.title}\" akan dihapus dari daftar baca. File asli di perangkat Anda tetap aman.",
                confirmLabel = "Hapus",
                onConfirm = {
                    pendingDeleteBook = null
                    onDeleteBook(bookToDelete)
                },
                onDismiss = { pendingDeleteBook = null }
            )
        }
    }
}

@Composable
private fun ContinueReadingHeroCard(
    book: BookRecord,
    coverVersion: Int,
    onOpen: () -> Unit
) {
    val pct = remember(book.progressPercent) { book.progressPercent.roundToInt().coerceIn(0, 100) }
    val subtitle = remember(book.chapterTitle, pct) {
        buildString {
            if (book.chapterTitle.isNotBlank()) {
                append(book.chapterTitle)
                append(" · ")
            }
            append("$pct%")
        }
    }
    Surface(
        onClick = onOpen,
        color = CardSurfaceElevated,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.75.dp, ChampagneGold.copy(alpha = 0.34f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("continue_reading_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            FlatBookCover(
                book = book,
                width = 48.dp,
                height = 68.dp,
                coverVersion = coverVersion
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "LANJUTKAN MEMBACA",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        letterSpacing = 1.1.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = ChampagneGold
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = book.title,
                    fontFamily = PlayfairDisplayFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.5.sp,
                    color = WarmIvory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedParchment,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.09f))
                ) {
                    if (pct > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((pct / 100f).coerceIn(0.03f, 1f))
                                .fillMaxHeight()
                                .background(ChampagneGold)
                        )
                    }
                }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(ChampagneGold)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Lanjutkan membaca",
                    tint = ObsidianBlack,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun FlatBookRow(
    book: BookRecord,
    coverVersion: Int,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit
) {
    val sizeLabel = remember(book.fileSizeBytes) {
        when {
            book.fileSizeBytes >= 1024L * 1024L ->
                String.format(java.util.Locale.US, "%.1f MB", book.fileSizeBytes / (1024f * 1024f))
            book.fileSizeBytes >= 1024L -> "${book.fileSizeBytes / 1024L} KB"
            else -> ""
        }
    }
    val metaText = remember(book.displayFormatBadge, sizeLabel, book.chapterTitle) {
        buildString {
            append(book.displayFormatBadge)
            if (sizeLabel.isNotEmpty()) append(" · $sizeLabel")
            if (book.chapterTitle.isNotBlank()) append(" · ${book.chapterTitle}")
        }
    }
    val pct = remember(book.progressPercent) { book.progressPercent.roundToInt().coerceIn(0, 100) }

    Surface(
        onClick = onOpen,
        color = SlateSurface,
        shape = FlatCardShape,
        border = BorderStroke(0.6.dp, HairlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FlatBookCover(
                book = book,
                width = 48.dp,
                height = 68.dp,
                coverVersion = coverVersion
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = WarmIvory,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = metaText,
                    style = MaterialTheme.typography.labelSmall,
                    color = SubtleTaupe,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                    ) {
                        if (pct > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((pct / 100f).coerceIn(0.03f, 1f))
                                    .fillMaxHeight()
                                    .background(ChampagneGold.copy(alpha = 0.9f))
                            )
                        }
                    }
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (pct > 0) ChampagneGold else SubtleTaupe
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (book.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (book.favorite) "Hapus favorit" else "Favoritkan",
                        tint = if (book.favorite) ChampagneGold else SubtleTaupe,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Hapus buku",
                        tint = SubtleTaupe.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

