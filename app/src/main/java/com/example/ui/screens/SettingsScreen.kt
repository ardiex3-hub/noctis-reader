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
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ReaderPreferences
import com.example.data.ReaderThemeMode
import com.example.data.ScannedFolder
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
    userName: String,
    userEmail: String,
    refreshRateHz: Int,
    preferences: ReaderPreferences,
    folders: List<ScannedFolder>,
    onUpdatePreferences: ((ReaderPreferences) -> ReaderPreferences) -> Unit,
    onManualSync: () -> Unit,
    onScanFolderClick: () -> Unit,
    onSignOut: () -> Unit
) {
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
                        text = "AKUN & PREFERENSI",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold,
                        letterSpacing = 1.6.sp
                    )
                    Text(
                        text = "Profil & Sinkron",
                        fontFamily = PlayfairDisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 28.sp,
                        color = WarmIvory
                    )
                }
            }

            // Account & Cloud Card
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(0.75.dp, ChampagneGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(GoldContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Person, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(26.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = userName.ifBlank { "Pembaca Noctis" },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WarmIvory
                                )
                                Text(
                                    text = userEmail.ifBlank { "Akun Google terhubung" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedParchment
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = EmeraldAccent, modifier = Modifier.size(13.dp))
                                    Text(
                                        text = "Sinkronisasi Cloud Aktif",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldAccent
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = onManualSync,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldContainer,
                                contentColor = WarmGoldBright
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("settings_sync_now_button")
                        ) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Sinkronkan Progres Sekarang")
                        }
                    }
                }
            }

            // Display 120Hz Status Card
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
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
                                text = "Mesin Animasi Adaptif",
                                style = MaterialTheme.typography.titleSmall,
                                color = WarmIvory
                            )
                            Text(
                                text = "Mode layar aktif di $refreshRateHz Hz · akselerasi GPU 3D aktif",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedParchment
                            )
                        }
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
                            text = "Disinkronkan otomatis ke seluruh perangkat Anda",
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
                                    text = "${folders.size} folder tersimpan untuk pemindaian otomatis",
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
                    }
                }
            }

            // Sign Out
            item {
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(0.9.dp, CrimsonError.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = CrimsonError, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.sign_out_label), color = CrimsonError, style = MaterialTheme.typography.titleSmall)
                }
            }

            item { Spacer(Modifier.height(92.dp)) }
        }
    }
}
