package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.ScannedFolder
import com.example.ui.ScanStatus
import com.example.ui.components.HardcoverBook3D
import com.example.ui.components.NoctisConfirmDialog
import com.example.ui.components.NoctisEmptyStateCard
import com.example.ui.theme.AntiqueBronze
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.MutedParchment
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.SubtleTaupe
import com.example.ui.theme.WarmGoldBright
import com.example.ui.theme.WarmIvory
import kotlin.math.roundToInt

private enum class LibrarySort(val label: String) {
    RECENT("Terbaru"),
    TITLE("Judul A–Z"),
    PROGRESS("Progres"),
    AUTHOR("Penulis")
}

@Composable
fun LibraryScreen(
    booksState: DataUiState<List<BookRecord>>,
    foldersState: DataUiState<List<ScannedFolder>>,
    scanStatus: ScanStatus,
    onScanFolderClick: () -> Unit,
    onImportFilesClick: () -> Unit,
    onRescanFolder: (ScannedFolder) -> Unit,
    onRemoveFolder: (ScannedFolder) -> Unit,
    onOpenBook: (BookRecord) -> Unit,
    onDeleteBook: (BookRecord) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var pendingRemoveFolder by remember { mutableStateOf<ScannedFolder?>(null) }
    var pendingDeleteBook by remember { mutableStateOf<BookRecord?>(null) }
    var selectedSort by remember { mutableStateOf(LibrarySort.RECENT) }
    var formatFilter by remember { mutableStateOf<BookFormat?>(null) }
    var gridMode by remember { mutableStateOf(false) }

    val allBooks = (booksState as? DataUiState.Success)?.data.orEmpty()
    val folders = (foldersState as? DataUiState.Success)?.data.orEmpty()

    val displayedBooks = remember(allBooks, query, selectedSort, formatFilter) {
        val filtered = allBooks.filter { book ->
            val matchQuery = query.isBlank() ||
                book.title.contains(query, ignoreCase = true) ||
                book.author.contains(query, ignoreCase = true) ||
                book.category.contains(query, ignoreCase = true)
            val matchFormat = formatFilter == null || book.parsedFormat == formatFilter
            matchQuery && matchFormat
        }
        when (selectedSort) {
            LibrarySort.RECENT -> filtered
            LibrarySort.TITLE -> filtered.sortedBy { it.title.lowercase() }
            LibrarySort.PROGRESS -> filtered.sortedByDescending { it.progressPercent }
            LibrarySort.AUTHOR -> filtered.sortedBy { it.author.lowercase() }
        }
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
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "KOLEKSI DIGITAL",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold,
                            letterSpacing = 1.6.sp
                        )
                        Text(
                            text = "Perpustakaan",
                            fontFamily = PlayfairDisplayFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 28.sp,
                            color = WarmIvory
                        )
                    }
                    IconButton(
                        onClick = { gridMode = !gridMode },
                        modifier = Modifier.testTag("toggle_library_layout")
                    ) {
                        Icon(
                            imageVector = if (gridMode) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                            contentDescription = "Ubah tata letak",
                            tint = ChampagneGold
                        )
                    }
                }
            }

            // Folder Scanner Hero Card (SAF Play-Policy Compliant)
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(0.8.dp, ChampagneGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(GoldContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CreateNewFolder,
                                    contentDescription = null,
                                    tint = ChampagneGold,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.scan_folder_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WarmIvory
                                )
                                Text(
                                    text = stringResource(R.string.scan_folder_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedParchment
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onScanFolderClick,
                                enabled = !scanStatus.isScanning,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ChampagneGold,
                                    contentColor = ObsidianBlack
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("scan_folder_button")
                            ) {
                                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Pindai Folder", style = MaterialTheme.typography.labelLarge)
                            }
                            OutlinedButton(
                                onClick = onImportFilesClick,
                                enabled = !scanStatus.isScanning,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(0.8.dp, ChampagneGold.copy(alpha = 0.5f)),
                                modifier = Modifier.testTag("import_files_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.import_books_button),
                                    color = WarmGoldBright,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        AnimatedVisibility(visible = scanStatus.isScanning || scanStatus.message.isNotBlank()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ObsidianBlack.copy(alpha = 0.55f))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (scanStatus.isScanning) {
                                    CircularProgressIndicator(
                                        color = ChampagneGold,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = scanStatus.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (scanStatus.isScanning) WarmGoldBright else EmeraldAccent
                                )
                            }
                        }

                        if (folders.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            folders.forEach { folder ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White.copy(alpha = 0.04f))
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FolderOpen,
                                        contentDescription = null,
                                        tint = MutedParchment,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = folder.displayName,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = WarmIvory,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${folder.bookCount} buku ditemukan",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SubtleTaupe
                                        )
                                    }
                                    IconButton(onClick = { onRescanFolder(folder) }) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = "Pindai ulang", tint = ChampagneGold, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { pendingRemoveFolder = folder }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus folder", tint = CrimsonError, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Search Field
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Cari judul, penulis, atau kategori…", color = SubtleTaupe) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ChampagneGold) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Hapus pencarian", tint = MutedParchment)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ChampagneGold.copy(alpha = 0.7f),
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        focusedTextColor = WarmIvory,
                        unfocusedTextColor = WarmIvory
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("library_search_input")
                )
            }

            // Sort & Format Row
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(LibrarySort.entries) { sort ->
                        val selected = selectedSort == sort
                        FilterChip(
                            selected = selected,
                            onClick = { selectedSort = sort },
                            label = { Text(sort.label, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                labelColor = MutedParchment,
                                selectedContainerColor = GoldContainer,
                                selectedLabelColor = WarmGoldBright
                            ),
                            shape = RoundedCornerShape(50)
                        )
                    }
                    items(listOf(BookFormat.EPUB, BookFormat.PDF)) { fmt ->
                        val selected = formatFilter == fmt
                        FilterChip(
                            selected = selected,
                            onClick = { formatFilter = if (selected) null else fmt },
                            label = {
                                Text(
                                    text = if (fmt == BookFormat.EPUB) "ePub & Teks" else fmt.label,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                labelColor = MutedParchment,
                                selectedContainerColor = EmeraldAccent.copy(alpha = 0.2f),
                                selectedLabelColor = EmeraldAccent
                            ),
                            shape = RoundedCornerShape(50)
                        )
                    }
                }
            }

            // Books List / Grid
            if (displayedBooks.isEmpty()) {
                item(key = "library_empty", contentType = "empty") {
                    if (allBooks.isEmpty()) {
                        NoctisEmptyStateCard(
                            icon = Icons.Rounded.CreateNewFolder,
                            title = stringResource(R.string.empty_library_title),
                            description = stringResource(R.string.empty_library_desc),
                            actionLabel = "Pindai Folder",
                            onAction = onScanFolderClick
                        )
                    } else {
                        NoctisEmptyStateCard(
                            icon = Icons.Rounded.Search,
                            title = "Tidak Ada Hasil",
                            description = "Tidak ada buku yang cocok dengan pencarian atau filter saat ini."
                        )
                    }
                }
            } else if (gridMode) {
                val rows = displayedBooks.chunked(2)
                items(
                    items = rows,
                    key = { row -> row.joinToString("_") { it.id.ifBlank { it.title } } },
                    contentType = { "book_grid_row" }
                ) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        rowItems.forEach { book ->
                            Surface(
                                onClick = { onOpenBook(book) },
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(0.65.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    HardcoverBook3D(
                                        book = book,
                                        width = 96.dp,
                                        height = 140.dp,
                                        tiltYDegrees = -8f,
                                        onClick = { onOpenBook(book) }
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = book.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = WarmIvory,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${book.displayFormatBadge} · ${book.progressPercent.roundToInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChampagneGold
                                    )
                                }
                            }
                        }
                        if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            } else {
                items(
                    items = displayedBooks,
                    key = { it.id.ifBlank { it.fileName.ifBlank { it.title } } },
                    contentType = { "book_list_row" }
                ) { book ->
                    LibraryBookListRow(
                        book = book,
                        onOpen = { onOpenBook(book) },
                        onDelete = { pendingDeleteBook = book }
                    )
                }
            }

            item { Spacer(Modifier.height(92.dp)) }
        }

        pendingRemoveFolder?.let { folder ->
            NoctisConfirmDialog(
                title = "Hapus Folder Terpantau?",
                message = "Folder \"${folder.displayName}\" akan dilepas dari daftar pemindaian otomatis. Buku yang sudah ada di pustaka tetap aman.",
                confirmLabel = "Lepas",
                onConfirm = {
                    pendingRemoveFolder = null
                    onRemoveFolder(folder)
                },
                onDismiss = { pendingRemoveFolder = null }
            )
        }

        pendingDeleteBook?.let { bookToDelete ->
            NoctisConfirmDialog(
                title = "Hapus Buku?",
                message = "\"${bookToDelete.title}\" akan dihapus dari pustaka cloud. File asli di perangkat Anda tetap aman.",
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
private fun LibraryBookListRow(
    book: BookRecord,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        onClick = onOpen,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(0.65.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            HardcoverBook3D(
                book = book,
                width = 56.dp,
                height = 82.dp,
                tiltYDegrees = -9f,
                onClick = onOpen
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = GoldContainer,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = book.displayFormatBadge.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = ChampagneGold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = book.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = SubtleTaupe,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = book.title,
                    fontFamily = PlayfairDisplayFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    color = WarmIvory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = book.author,
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedParchment,
                    maxLines = 1
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.White.copy(alpha = 0.1f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((book.progressPercent / 100.0).toFloat().coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .background(Brush.horizontalGradient(listOf(AntiqueBronze, WarmGoldBright)))
                        )
                    }
                    Text(
                        text = "${book.progressPercent.roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmGoldBright
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Hapus buku",
                    tint = SubtleTaupe,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
