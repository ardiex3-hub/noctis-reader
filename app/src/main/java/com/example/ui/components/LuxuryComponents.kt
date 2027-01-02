package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.data.BookEngine
import com.example.data.BookRecord
import com.example.data.HighlightColorKey
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CoverBurgundy
import com.example.ui.theme.CoverEmerald
import com.example.ui.theme.CoverGraphite
import com.example.ui.theme.CoverMidnight
import com.example.ui.theme.CoverPlum
import com.example.ui.theme.CoverTerracotta
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.MutedParchment
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.RoseAccent
import com.example.ui.theme.SapphireAccent
import com.example.ui.theme.WarmGoldBright
import com.example.ui.theme.WarmIvory
import java.io.File

fun coverBaseColor(key: String): Color = when (key) {
    "midnight" -> CoverMidnight
    "emerald" -> CoverEmerald
    "terracotta" -> CoverTerracotta
    "burgundy" -> CoverBurgundy
    "plum" -> CoverPlum
    else -> CoverGraphite
}

fun highlightColorForKey(key: HighlightColorKey): Color = when (key) {
    HighlightColorKey.GOLD -> ChampagneGold
    HighlightColorKey.EMERALD -> EmeraldAccent
    HighlightColorKey.AMBER -> AmberAccent
    HighlightColorKey.SAPPHIRE -> SapphireAccent
    HighlightColorKey.ROSE -> RoseAccent
}

@Composable
fun CloudSyncPill(
    isSyncing: Boolean,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    val pulse = if (isSyncing) {
        val infinite = rememberInfiniteTransition(label = "sync_pulse")
        val animated by infinite.animateFloat(
            initialValue = 0.45f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(550),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_alpha"
        )
        animated
    } else {
        1.0f
    }
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(50),
        border = BorderStroke(
            0.75.dp,
            ChampagneGold.copy(alpha = if (isSyncing) 0.7f else 0.28f)
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background((if (isSyncing) WarmGoldBright else EmeraldAccent).copy(alpha = pulse))
            )
            Icon(
                imageVector = Icons.Rounded.CloudDone,
                contentDescription = label,
                tint = ChampagneGold,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = WarmIvory
            )
        }
    }
}

/**
 * Ultra-lightweight flat book cover thumbnail optimized for Mali-G57 / low-RAM Android 14 devices.
 * Strictly zero disk I/O or coroutine spawning while scrolling LazyColumn.
 */
@Composable
fun FlatBookCover(
    book: BookRecord,
    width: Dp = 48.dp,
    height: Dp = 68.dp,
    coverVersion: Int = 0,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val coverFile: File? = remember(book.localUri, book.fileName, coverVersion) {
        BookEngine.coverFileIfExists(context, book)
    }

    val baseColor = remember(book.coverKey) { coverBaseColor(book.coverKey) }
    val initialLetter = remember(book.title) {
        book.title.trim().firstOrNull()?.uppercase() ?: "B"
    }
    val shape = remember { RoundedCornerShape(8.dp) }

    val boxMod = modifier
        .width(width)
        .height(height)
        .clip(shape)
        .background(baseColor)
        .border(0.6.dp, Color.White.copy(alpha = 0.08f), shape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

    Box(
        modifier = boxMod,
        contentAlignment = Alignment.Center
    ) {
        if (coverFile != null) {
            val density = LocalDensity.current
            val reqW = remember(width, density) { with(density) { width.roundToPx().coerceIn(72, 220) } }
            val reqH = remember(height, density) { with(density) { height.roundToPx().coerceIn(96, 320) } }
            val request = remember(coverFile.absolutePath, reqW, reqH) {
                ImageRequest.Builder(context)
                    .data(coverFile)
                    .memoryCacheKey(coverFile.absolutePath)
                    .diskCachePolicy(CachePolicy.DISABLED)
                    .size(reqW, reqH)
                    .bitmapConfig(Bitmap.Config.RGB_565)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = book.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 3.dp)
            ) {
                Text(
                    text = initialLetter,
                    fontFamily = PlayfairDisplayFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = ChampagneGold.copy(alpha = 0.92f)
                )
                Box(
                    modifier = Modifier
                        .padding(vertical = 2.dp)
                        .width(14.dp)
                        .height(0.8.dp)
                        .background(ChampagneGold.copy(alpha = 0.35f))
                )
                Text(
                    text = book.displayFormatBadge,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.sp,
                        letterSpacing = 0.5.sp
                    ),
                    color = WarmIvory.copy(alpha = 0.72f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun NoctisEmptyStateCard(
    icon: ImageVector,
    title: String,
    description: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(ChampagneGold.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = ChampagneGold,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = WarmIvory
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MutedParchment
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun AiSparkleBadge(label: String = "AI Insight", modifier: Modifier = Modifier) {
    Surface(
        color = ChampagneGold.copy(alpha = 0.14f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(0.6.dp, ChampagneGold.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = label,
                tint = ChampagneGold,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = WarmGoldBright
            )
        }
    }
}

@Composable
fun NoctisConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    dismissLabel: String = "Batal",
    isDestructive: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF151822),
        titleContentColor = WarmIvory,
        textContentColor = MutedParchment,
        title = {
            Text(
                text = title,
                fontFamily = PlayfairDisplayFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
                color = WarmIvory
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MutedParchment
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDestructive) CrimsonError else ChampagneGold,
                    contentColor = if (isDestructive) WarmIvory else ObsidianBlack
                )
            ) {
                Text(confirmLabel, style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(dismissLabel, color = MutedParchment)
            }
        }
    )
}
