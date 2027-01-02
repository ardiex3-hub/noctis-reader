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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BookFormat
import com.example.data.BookRecord
import com.example.data.DataUiState
import com.example.data.ReadingStatus
import com.example.ui.components.CloudSyncPill
import com.example.ui.components.HardcoverBook3D
import com.example.ui.components.NoctisConfirmDialog
import com.example.ui.components.NoctisEmptyStateCard
import com.example.ui.components.WalnutShelfLedge
import com.example.ui.theme.AntiqueBronze
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.MutedParchment
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.SubtleTaupe
import com.example.ui.theme.WalnutDark
import com.example.ui.theme.WarmGoldBright
import com.example.ui.theme.WarmIvory
import kotlin.math.roundToInt

private enum class ShelfFilter(val label: String) {
    ALL("Semua"),
    READING("Dibaca"),
    FAVORITE("Favorit"),
    EPUB("ePub & Teks"),
    PDF("PDF")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShelfScreen(
    userName: String,
    booksState: DataUiState<List<BookRecord>>,
    isSyncing: Boolean,
    onManualSync: () -> Unit,
    onScanFolderClick: () -> Unit,
    onOpenBook: (BookRecord, Boolean) -> Unit,
    onToggleFavorite: (BookRecord) -> Unit,
    onMarkStatus: (BookRecord, ReadingStatus) -> Unit,
    onDeleteBook: (BookRecord) -> Unit,
    onOpenStats: () -> Unit
) {
    var activeFilter by remember { mutableStateOf(ShelfFilter.ALL) }
    var selectedBook by remember { mutableStateOf<BookRecord?>(null) }
    var pendingDeleteBook by remember { mutableStateOf<BookRecord?>(null) }

    val allBooks = (booksState as? DataUiState.Success)?.data.orEmpty()
    val filteredBooks = remember(allBooks, activeFilter) {
        when (activeFilter) {
            ShelfFilter.ALL -> allBooks
            ShelfFilter.READING -> allBooks.filter { it.parsedStatus == ReadingStatus.READING || it.progressPercent > 0.0 }
            ShelfFilter.FAVORITE -> allBooks.filter { it.favorite }
            ShelfFilter.EPUB -> allBooks.filter { it.parsedFormat == BookFormat.EPUB || it.parsedFormat == BookFormat.CLASSIC }
            ShelfFilter.PDF -> allBooks.filter { it.parsedFormat == BookFormat.PDF }
        }
    }

    val byCategory = remember(filteredBooks) {
        filteredBooks.groupBy { it.category.ifBlank { "Koleksi Umum" } }
    }

    val heroBook = remember(allBooks) {
        allBooks.firstOrNull { it.parsedStatus == ReadingStatus.READING } ?: allBooks.firstOrNull()
    }

    val firstName = remember(userName) {
        userName.trim().substringBefore(' ').ifBlank { "Pembaca" }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to Color(0xFF141214),
                    0.28f to ObsidianBlack,
                    1.0f to ObsidianBlack
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(top = 12.dp, bottom = 104.dp)
        ) {
            // Top Editorial Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "RUANG BACA",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold.copy(alpha = 0.85f),
                            letterSpacing = 1.6.sp
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Selamat datang, $firstName",
                            fontFamily = PlayfairDisplayFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 25.sp,
                            color = WarmIvory,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CloudSyncPill(
                            isSyncing = isSyncing,
                            label = if (isSyncing) stringResource(R.string.sync_status_syncing) else stringResource(R.string.sync_status_synced),
                            onClick = onManualSync,
                            modifier = Modifier.testTag("cloud_sync_pill")
                        )
                        Spacer(Modifier.width(4.dp))
                        IconButton(
                            onClick = onScanFolderClick,
                            modifier = Modifier.testTag("shelf_scan_folder_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CreateNewFolder,
                                contentDescription = "Pindai Folder",
                                tint = ChampagneGold
                            )
                        }
                    }
                }
            }

            // Hero Continue Reading Card
            if (heroBook != null) {
                item {
                    ContinueReadingHeroCard(
                        book = heroBook,
                        onOpen = { onOpenBook(heroBook, false) },
                        onListenTts = { onOpenBook(heroBook, true) },
                        modifier = Modifier
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                            .testTag("continue_reading_card")
                    )
                }
            }

            // Filter Chips
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(ShelfFilter.entries) { filter ->
                        val selected = filter == activeFilter
                        FilterChip(
                            selected = selected,
                            onClick = { activeFilter = filter },
                            label = {
                                Text(
                                    text = filter.label,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                labelColor = MutedParchment,
                                selectedContainerColor = GoldContainer,
                                selectedLabelColor = WarmGoldBright
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = MaterialTheme.colorScheme.outline,
                                selectedBorderColor = ChampagneGold.copy(alpha = 0.6f)
                            ),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.testTag("shelf_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            when (booksState) {
                is DataUiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = ChampagneGold, strokeWidth = 2.dp)
                        }
                    }
                }
                is DataUiState.Error -> {
                    item {
                        NoctisEmptyStateCard(
                            icon = Icons.Rounded.MenuBook,
                            title = "Sinkronisasi Terganggu",
                            description = booksState.message,
                            actionLabel = "Coba Lagi",
                            onAction = onManualSync,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                        )
                    }
                }
                is DataUiState.Success -> {
                    if (filteredBooks.isEmpty()) {
                        item {
                            NoctisEmptyStateCard(
                                icon = Icons.Rounded.CreateNewFolder,
                                title = stringResource(R.string.empty_library_title),
                                description = stringResource(R.string.empty_library_desc),
                                actionLabel = "Pindai Folder",
                                onAction = onScanFolderClick,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                            )
                        }
                    } else {
                        // Primary Walnut Bookshelf (All filtered volumes)
                        item {
                            Interactive3DBookshelfRow(
                                shelfTitle = "Rak Utama",
                                subtitle = "${filteredBooks.size} volume tersusun",
                                books = filteredBooks,
                                onBookClick = { selectedBook = it }
                            )
                        }

                        // Categorized shelves
                        if (byCategory.size > 1) {
                            byCategory.entries.forEach { (category, books) ->
                                item(key = "shelf_$category") {
                                    Interactive3DBookshelfRow(
                                        shelfTitle = category,
                                        subtitle = "${books.size} buku",
                                        books = books,
                                        onBookClick = { selectedBook = it }
                                    )
                                }
                            }
                        }

                        // Subtle quick stats strip
                        item {
                            val totalFinished = allBooks.count { it.parsedStatus == ReadingStatus.FINISHED }
                            val totalFav = allBooks.count { it.favorite }
                            Surface(
                                onClick = onOpenStats,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 14.dp)
                                    .testTag("shelf_stats_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    QuickShelfStat("Total Buku", "${allBooks.size}")
                                    QuickShelfStat("Selesai", "$totalFinished")
                                    QuickShelfStat("Favorit", "$totalFav")
                                    Surface(
                                        color = GoldContainer,
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = "Grafik →",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = WarmGoldBright,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Book Detail Luxury Bottom Sheet
        val currentSelection = selectedBook
        if (currentSelection != null) {
            val freshBook = allBooks.firstOrNull { it.id == currentSelection.id } ?: currentSelection
            ModalBottomSheet(
                onDismissRequest = { selectedBook = null },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = Color(0xFF141720),
                contentColor = WarmIvory,
                dragHandle = {
                    Box(
                        modifier = Modifier
                            .padding(vertical = 12.dp)
                            .width(42.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(ChampagneGold.copy(alpha = 0.45f))
                    )
                }
            ) {
                BookDetailSheetContent(
                    book = freshBook,
                    onRead = {
                        selectedBook = null
                        onOpenBook(freshBook, false)
                    },
                    onListenTts = {
                        selectedBook = null
                        onOpenBook(freshBook, true)
                    },
                    onToggleFavorite = { onToggleFavorite(freshBook) },
                    onToggleFinished = {
                        val next = if (freshBook.parsedStatus == ReadingStatus.FINISHED) {
                            ReadingStatus.READING
                        } else {
                            ReadingStatus.FINISHED
                        }
                        onMarkStatus(freshBook, next)
                    },
                    onDelete = {
                        selectedBook = null
                        pendingDeleteBook = freshBook
                    }
                )
            }
        }

        pendingDeleteBook?.let { bookToDelete ->
            NoctisConfirmDialog(
                title = "Hapus Buku?",
                message = "\"${bookToDelete.title}\" akan dihapus dari rak dan daftar cloud Anda. File asli di penyimpanan perangkat tidak akan dihapus.",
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
    onOpen: () -> Unit,
    onListenTts: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progressFloat = (book.progressPercent / 100.0).toFloat().coerceIn(0f, 1f)
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(
            0.85.dp,
            Brush.linearGradient(
                listOf(ChampagneGold.copy(alpha = 0.48f), Color.Transparent, Color.White.copy(alpha = 0.08f))
            )
        ),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.radialGradient(
                        colors = listOf(GoldContainer.copy(alpha = 0.55f), Color.Transparent),
                        radius = 650f
                    )
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                HardcoverBook3D(
                    book = book,
                    width = 92.dp,
                    height = 136.dp,
                    tiltYDegrees = -14f,
                    onClick = onOpen
                )

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.continue_reading).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold,
                            letterSpacing = 1.2.sp
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = book.title,
                        fontFamily = PlayfairDisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 20.sp,
                        lineHeight = 24.sp,
                        color = WarmIvory,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = book.author,
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedParchment,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (book.lastDevice.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhoneAndroid,
                                contentDescription = null,
                                tint = EmeraldAccent,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Progres disinkron · ${book.lastDevice}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SubtleTaupe,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${book.progressPercent.roundToInt()}% selesai",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmGoldBright
                        )
                        Text(
                            text = "Bagian ${book.currentPage.coerceAtLeast(1)}/${book.totalPages}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedParchment
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progressFloat.coerceAtLeast(0.02f))
                                .fillMaxHeight()
                                .background(Brush.horizontalGradient(listOf(AntiqueBronze, WarmGoldBright)))
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onOpen,
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Baca", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onListenTts,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(0.75.dp, ChampagneGold.copy(alpha = 0.45f)),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = "Dengarkan TTS",
                                tint = ChampagneGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "TTS",
                                style = MaterialTheme.typography.labelLarge,
                                color = WarmGoldBright
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Interactive3DBookshelfRow(
    shelfTitle: String,
    subtitle: String,
    books: List<BookRecord>,
    onBookClick: (BookRecord) -> Unit
) {
    val listState = rememberLazyListState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = shelfTitle,
                fontFamily = PlayfairDisplayFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 20.sp,
                color = WarmIvory
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = SubtleTaupe
            )
        }
        Spacer(Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.68f to WalnutDark.copy(alpha = 0.28f),
                        1.0f to WalnutDark.copy(alpha = 0.65f)
                    )
                )
        ) {
            LazyRow(
                state = listState,
                contentPadding = PaddingValues(horizontal = 22.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 0.dp)
            ) {
                itemsIndexed(
                    items = books,
                    key = { idx, item -> item.id.ifBlank { "${item.title}_$idx" } },
                    contentType = { _, _ -> "shelf_book" }
                ) { index, book ->
                    // Zero per-frame 3D matrix projection keeps horizontal shelf scrolling locked smoothly on Mali-G57 GPUs.
                    HardcoverBook3D(
                        book = book,
                        width = 114.dp,
                        height = 166.dp,
                        tiltYDegrees = 0f,
                        onClick = { onBookClick(book) },
                        modifier = Modifier.testTag("shelf_book_${index}")
                    )
                }
            }
        }
        WalnutShelfLedge()
    }
}

@Composable
private fun QuickShelfStat(label: String, value: String) {
    Column {
        Text(
            text = value,
            fontFamily = PlayfairDisplayFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp,
            color = WarmGoldBright
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MutedParchment
        )
    }
}

@Composable
private fun BookDetailSheetContent(
    book: BookRecord,
    onRead: () -> Unit,
    onListenTts: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleFinished: () -> Unit,
    onDelete: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp)
            .padding(bottom = 28.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HardcoverBook3D(
                book = book,
                width = 96.dp,
                height = 140.dp,
                tiltYDegrees = -12f,
                onClick = onRead
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${book.displayFormatBadge.uppercase()} · ${book.category}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGold,
                    letterSpacing = 1.sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = book.title,
                    fontFamily = PlayfairDisplayFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 22.sp,
                    lineHeight = 26.sp,
                    color = WarmIvory
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = book.author,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedParchment
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Progres: ${book.progressPercent.roundToInt()}% · Bagian ${book.currentPage.coerceAtLeast(1)} dari ${book.totalPages}",
                    style = MaterialTheme.typography.labelMedium,
                    color = WarmGoldBright
                )
                if (book.lastDevice.isNotBlank()) {
                    Text(
                        text = "Terakhir dibuka di ${book.lastDevice}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SubtleTaupe
                    )
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onRead,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ChampagneGold,
                    contentColor = ObsidianBlack
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("sheet_read_button")
            ) {
                Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Buka Buku", style = MaterialTheme.typography.titleSmall, color = ObsidianBlack)
            }
            OutlinedButton(
                onClick = onListenTts,
                shape = RoundedCornerShape(50),
                border = BorderStroke(0.9.dp, ChampagneGold.copy(alpha = 0.55f)),
                modifier = Modifier
                    .height(50.dp)
                    .testTag("sheet_tts_button")
            ) {
                Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("TTS", color = WarmGoldBright)
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (book.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favorit",
                    tint = if (book.favorite) ChampagneGold else MutedParchment
                )
            }
            IconButton(onClick = onToggleFinished) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Tandai Selesai",
                    tint = if (book.parsedStatus == ReadingStatus.FINISHED) EmeraldAccent else MutedParchment
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Hapus Buku",
                    tint = CrimsonError
                )
            }
        }
    }
}
