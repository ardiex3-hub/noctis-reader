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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ReaderPreferences
import com.example.data.ReaderThemeMode
import com.example.data.RefreshRateMode
import com.example.data.ScannedFolder
import com.example.ui.components.NoctisConfirmDialog
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.DuskReaderPalette
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.MutedParchment
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianReaderPalette
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.SepiaReaderPalette
import com.example.ui.theme.SoftPaperReaderPalette
import com.example.ui.theme.SubtleTaupe
import com.example.ui.theme.WarmGoldBright
import com.example.ui.theme.WarmIvory

@Composable
fun SettingsScreen(
    isCloudSignedIn: Boolean,
    userName: String,
    userEmail: String,
    isSyncing: Boolean,
    activeRefreshRateHz: Int,
    supportedRefreshRatesHz: List<Int>,
    selectedRefreshRateMode: RefreshRateMode,
    onSelectRefreshRateMode: (RefreshRateMode) -> Unit,
    preferences: ReaderPreferences,
    folders: List<ScannedFolder>,
    savedGeminiApiKey: String,
    apiKeyTestStatus: String?,
    isTestingApiKey: Boolean,
    onSaveGeminiApiKey: (String) -> Unit,
    onTestGeminiApiKey: (String) -> Unit,
    onUpdatePreferences: ((ReaderPreferences) -> ReaderPreferences) -> Unit,
    onSignInCloud: () -> Unit,
    onManualSync: () -> Unit,
    onScanFolderClick: () -> Unit,
    onRescanFolder: (ScannedFolder) -> Unit,
    onRemoveFolder: (ScannedFolder) -> Unit,
    cacheSizeBytes: Long = 0L,
    onClearCache: () -> Unit = {},
    onSignOut: () -> Unit
) {
    var apiKeyDraft by remember(savedGeminiApiKey) { mutableStateOf(savedGeminiApiKey) }
    var showApiKey by remember { mutableStateOf(false) }
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var pendingRemoveFolder by remember { mutableStateOf<ScannedFolder?>(null) }
    val formattedCacheSize = remember(cacheSizeBytes) {
        when {
            cacheSizeBytes >= 1024L * 1024L -> String.format(java.util.Locale.US, "%.1f MB", cacheSizeBytes / (1024f * 1024f))
            cacheSizeBytes >= 1024L -> "${cacheSizeBytes / 1024L} KB"
            else -> "0 KB"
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "PENGATURAN",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold,
                        letterSpacing = 1.6.sp
                    )
                    Text(
                        text = "Profil & Preferensi",
                        fontFamily = PlayfairDisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 28.sp,
                        color = WarmIvory
                    )
                }
            }

            // Optional Cloud Sync Card (100% local & offline by default)
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(0.75.dp, if (isCloudSignedIn) ChampagneGold.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(GoldContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Person, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(24.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isCloudSignedIn) userName.ifBlank { "Akun Google" } else "Mode Lokal (Offline)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WarmIvory
                                )
                                Text(
                                    text = if (isCloudSignedIn) {
                                        userEmail.ifBlank { "Terhubung untuk cadangan cloud" }
                                    } else {
                                        "Semua buku, progres, dan sorotan tersimpan lokal di perangkat."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedParchment
                                )
                                if (isCloudSignedIn) {
                                    Spacer(Modifier.height(4.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = EmeraldAccent, modifier = Modifier.size(13.dp))
                                        Text(
                                            text = "Cadangan Cloud Opsional Siap",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldAccent
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        if (isCloudSignedIn) {
                            Button(
                                onClick = onManualSync,
                                enabled = !isSyncing,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GoldContainer,
                                    contentColor = WarmGoldBright
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("settings_sync_now_button")
                            ) {
                                if (isSyncing) {
                                    CircularProgressIndicator(
                                        color = WarmGoldBright,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Menyinkronkan…")
                                } else {
                                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Sinkronkan Sekarang (Opsional)")
                                }
                            }
                        } else {
                            OutlinedButton(
                                onClick = onSignInCloud,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(0.85.dp, ChampagneGold.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_optional_signin_button")
                            ) {
                                Icon(Icons.Rounded.Sync, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Masuk Google untuk Cloud (Opsional)", color = WarmGoldBright)
                            }
                        }
                    }
                }
            }

            // Personal Gemini API Key Card (Device-local only, user-requested)
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(0.75.dp, ChampagneGold.copy(alpha = 0.42f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(GoldContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Key, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Kunci API Gemini Pribadi",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WarmIvory
                                )
                                Text(
                                    text = if (savedGeminiApiKey.isNotBlank()) {
                                        "Aktif · tersimpan lokal hanya di HP ini"
                                    } else {
                                        "Opsional · solusi jika anotasi AI cloud diblokir"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (savedGeminiApiKey.isNotBlank()) EmeraldAccent else SubtleTaupe
                                )
                            }
                        }

                        OutlinedTextField(
                            value = apiKeyDraft,
                            onValueChange = { apiKeyDraft = it },
                            placeholder = { Text("Tempel kunci API Gemini Anda (AIza…)", color = SubtleTaupe) },
                            singleLine = true,
                            visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showApiKey = !showApiKey }) {
                                    Icon(
                                        imageVector = if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (showApiKey) "Sembunyikan kunci" else "Tampilkan kunci",
                                        tint = MutedParchment
                                    )
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ChampagneGold,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                focusedTextColor = WarmIvory,
                                unfocusedTextColor = WarmIvory
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("gemini_api_key_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onSaveGeminiApiKey(apiKeyDraft) },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ChampagneGold,
                                    contentColor = ObsidianBlack
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("save_gemini_api_key_button")
                            ) {
                                Text("Simpan")
                            }
                            OutlinedButton(
                                onClick = { onTestGeminiApiKey(apiKeyDraft) },
                                enabled = apiKeyDraft.trim().isNotEmpty() && !isTestingApiKey,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(0.75.dp, ChampagneGold.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("test_gemini_api_key_button")
                            ) {
                                if (isTestingApiKey) {
                                    CircularProgressIndicator(
                                        color = ChampagneGold,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Text("Tes Koneksi", color = WarmGoldBright)
                                }
                            }
                            if (savedGeminiApiKey.isNotBlank()) {
                                IconButton(
                                    onClick = {
                                        apiKeyDraft = ""
                                        onSaveGeminiApiKey("")
                                    },
                                    modifier = Modifier.testTag("clear_gemini_api_key_button")
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus kunci API", tint = CrimsonError)
                                }
                            }
                        }

                        if (!apiKeyTestStatus.isNullOrBlank()) {
                            val isSuccess = apiKeyTestStatus.startsWith("Berhasil") || apiKeyTestStatus.contains("disimpan")
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isSuccess) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldAccent, modifier = Modifier.size(15.dp))
                                }
                                Text(
                                    text = apiKeyTestStatus,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isSuccess) EmeraldAccent else CrimsonError
                                )
                            }
                        }

                        Text(
                            text = "Kunci Anda disimpan privat hanya di penyimpanan lokal perangkat (tidak dikirim ke cloud Firestore). Buat gratis di Google AI Studio → Get API key.",
                            style = MaterialTheme.typography.labelSmall,
                            color = SubtleTaupe
                        )
                    }
                }
            }

            // Adaptive Refresh Rate Option Card (120Hz auto, adaptive 90Hz/60Hz)
            item {
                val has120 = supportedRefreshRatesHz.any { it >= 110 }
                val has90 = supportedRefreshRatesHz.any { it in 85..105 }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(EmeraldAccent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Speed, contentDescription = null, tint = EmeraldAccent, modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Kecepatan Layar Adaptif",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = WarmIvory
                                )
                                Text(
                                    text = "Aktif: $activeRefreshRateHz Hz · didukung: ${supportedRefreshRatesHz.joinToString(" / ")} Hz",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedParchment
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RefreshRateMode.entries.forEach { mode ->
                                val selected = selectedRefreshRateMode == mode
                                val isSupported = when (mode) {
                                    RefreshRateMode.AUTO, RefreshRateMode.HZ_60 -> true
                                    RefreshRateMode.HZ_120 -> has120
                                    RefreshRateMode.HZ_90 -> has90
                                }
                                Surface(
                                    onClick = { onSelectRefreshRateMode(mode) },
                                    enabled = isSupported || selected,
                                    color = if (selected) GoldContainer else ObsidianBlack.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 0.7.dp,
                                        color = if (selected) ChampagneGold else Color.White.copy(alpha = if (isSupported) 0.16f else 0.08f)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("refresh_rate_${mode.name.lowercase()}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = when {
                                                selected -> WarmGoldBright
                                                isSupported -> WarmIvory
                                                else -> SubtleTaupe
                                            },
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = "Mode Otomatis memprioritaskan 120 Hz jika tersedia dan menyesuaikan secara adaptif ke 90 Hz atau 60 Hz sesuai kemampuan layar.",
                            style = MaterialTheme.typography.labelSmall,
                            color = SubtleTaupe
                        )
                    }
                }
            }

            // Default Eye-Comfort Theme Swatches
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Tema Pembaca Default",
                            style = MaterialTheme.typography.titleMedium,
                            color = WarmIvory
                        )
                        Text(
                            text = "Tersimpan lokal di perangkat (ikut dicadangkan jika Cloud aktif)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedParchment
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ReaderThemeMode.entries.forEach { mode ->
                                val palette = when (mode) {
                                    ReaderThemeMode.OBSIDIAN -> ObsidianReaderPalette
                                    ReaderThemeMode.SEPIA -> SepiaReaderPalette
                                    ReaderThemeMode.DUSK -> DuskReaderPalette
                                    ReaderThemeMode.PAPER -> SoftPaperReaderPalette
                                }
                                val selected = preferences.parsedTheme == mode
                                Surface(
                                    color = palette.background,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(
                                        if (selected) 2.dp else 0.75.dp,
                                        if (selected) ChampagneGold else Color.White.copy(alpha = 0.14f)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(62.dp)
                                        .clickable {
                                            onUpdatePreferences { it.copy(themeMode = mode.name) }
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = "Aa",
                                            fontFamily = PlayfairDisplayFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.textPrimary,
                                            fontSize = 16.sp
                                        )
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                            color = palette.textSecondary
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Contrast, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                                Column {
                                    Text("Mode Malam PDF (Inversi)", style = MaterialTheme.typography.bodyMedium, color = WarmIvory)
                                    Text("Ubah halaman putih menjadi gelap ramah mata", style = MaterialTheme.typography.bodySmall, color = SubtleTaupe)
                                }
                            }
                            Switch(
                                checked = preferences.pdfNightInvert,
                                onCheckedChange = { checked ->
                                    onUpdatePreferences { it.copy(pdfNightInvert = checked) }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ObsidianBlack,
                                    checkedTrackColor = ChampagneGold
                                )
                            )
                        }
                    }
                }
            }

            // Watched Folders Summary
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Folder Terpantau", style = MaterialTheme.typography.titleMedium, color = WarmIvory)
                                Text(
                                    text = "${folders.size} folder tersimpan lokal",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedParchment
                                )
                            }
                            OutlinedButton(
                                onClick = onScanFolderClick,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(0.75.dp, ChampagneGold.copy(alpha = 0.5f))
                            ) {
                                Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Tambah", color = WarmGoldBright, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        if (folders.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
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
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = folder.displayName,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = WarmIvory,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "${folder.bookCount} buku",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SubtleTaupe
                                        )
                                    }
                                    IconButton(onClick = { onRescanFolder(folder) }) {
                                        Icon(Icons.Rounded.Sync, contentDescription = "Pindai ulang folder", tint = ChampagneGold, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { pendingRemoveFolder = folder }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Lepas folder", tint = CrimsonError, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Storage & Cache Management
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Penyimpanan & Cache", style = MaterialTheme.typography.titleMedium, color = WarmIvory)
                            Text(
                                text = "Cache sementara buku: $formattedCacheSize. Progres & sampul tetap aman.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedParchment
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        OutlinedButton(
                            onClick = onClearCache,
                            enabled = cacheSizeBytes > 0L,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(0.75.dp, ChampagneGold.copy(alpha = if (cacheSizeBytes > 0L) 0.5f else 0.2f)),
                            modifier = Modifier.testTag("clear_cache_button")
                        ) {
                            Text(
                                text = if (cacheSizeBytes > 0L) "Bersihkan" else "Bersih",
                                color = if (cacheSizeBytes > 0L) WarmGoldBright else SubtleTaupe,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            // Sign Out (only shown when optionally signed in to cloud)
            if (isCloudSignedIn) {
                item {
                    OutlinedButton(
                        onClick = { showSignOutConfirm = true },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(0.9.dp, CrimsonError.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = CrimsonError, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Putuskan Akun Cloud", color = CrimsonError, style = MaterialTheme.typography.titleSmall)
                    }
                }
            }

            item { Spacer(Modifier.height(92.dp)) }
        }

        if (showSignOutConfirm) {
            NoctisConfirmDialog(
                title = "Putuskan Akun Cloud?",
                message = "Buku, progres, dan sorotan lokal di perangkat Anda tetap aman dan bisa dibaca offline.",
                confirmLabel = "Putuskan",
                onConfirm = {
                    showSignOutConfirm = false
                    onSignOut()
                },
                onDismiss = { showSignOutConfirm = false }
            )
        }

        pendingRemoveFolder?.let { folder ->
            NoctisConfirmDialog(
                title = "Lepas Folder?",
                message = "Folder \"${folder.displayName}\" dilepas dari daftar pindai. Buku yang sudah terdaftar tetap aman.",
                confirmLabel = "Lepas",
                onConfirm = {
                    pendingRemoveFolder = null
                    onRemoveFolder(folder)
                },
                onDismiss = { pendingRemoveFolder = null }
            )
        }
    }
}
