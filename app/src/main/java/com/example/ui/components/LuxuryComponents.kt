package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BookFormat
import com.example.data.BookRecord
import com.example.data.HighlightColorKey
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AntiqueBronze
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CoverBurgundy
import com.example.ui.theme.CoverEmerald
import com.example.ui.theme.CoverGraphite
import com.example.ui.theme.CoverMidnight
import com.example.ui.theme.CoverPlum
import com.example.ui.theme.CoverTerracotta
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.MutedParchment
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.RoseAccent
import com.example.ui.theme.SapphireAccent
import com.example.ui.theme.WalnutDark
import com.example.ui.theme.WalnutEdge
import com.example.ui.theme.WalnutHighlight
import com.example.ui.theme.WalnutMid
import com.example.ui.theme.WarmGoldBright
import com.example.ui.theme.WarmIvory

fun coverDrawableForKey(key: String): Int? = when (key) {
    "midnight" -> R.drawable.img_cover_midnight
    "emerald" -> R.drawable.img_cover_emerald
    "terracotta" -> R.drawable.img_cover_terracotta
    else -> null
}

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
    val infinite = rememberInfiniteTransition(label = "sync_pulse")
    val pulse by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isSyncing) 550 else 1800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(50),
        border = androidx.compose.foundation.BorderStroke(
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
 * Representasi buku hardcover 3D dengan efek perspektif GPU (120Hz),
 * punggung buku bervolume, tepi halaman kertas, kilau foil emas, dan animasi spring saat ditekan.
 */
@Composable
fun HardcoverBook3D(
    book: BookRecord,
    width: Dp = 118.dp,
    height: Dp = 172.dp,
    tiltYDegrees: Float = -11f,
    elevationScale: Float = 1f,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val animatedTiltY by animateFloatAsState(
        targetValue = if (isPressed) 0f else tiltYDegrees,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "book_tilt_y"
    )
    val animatedLift by animateFloatAsState(
        targetValue = if (isPressed) -14f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "book_lift"
    )
    val animatedScale by animateFloatAsState(
        targetValue = if (isPressed) 1.045f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "book_scale"
    )

    val drawableRes = coverDrawableForKey(book.coverKey)
    val baseColor = coverBaseColor(book.coverKey)
    val previewPainter = if (LocalInspectionMode.current && drawableRes != null) {
        painterResource(drawableRes)
    } else null

    Box(
        modifier = modifier
            .width(width + 10.dp)
            .height(height + 10.dp)
            .graphicsLayer {
                cameraDistance = 14f * density
                rotationY = animatedTiltY
                translationY = animatedLift
                scaleX = animatedScale
                scaleY = animatedScale
                transformOrigin = TransformOrigin(0.5f, 0.9f)
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Ground shadow on shelf
        Box(
            modifier = Modifier
                .width(width * 0.92f)
                .height(10.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.72f * elevationScale), Color.Transparent)
                    )
                )
        )

        // Stacked page block peeking from right edge for 3D depth
        Box(
            modifier = Modifier
                .width(width)
                .height(height - 3.dp)
                .align(Alignment.BottomEnd)
                .padding(bottom = 4.dp)
                .clip(RoundedCornerShape(topEnd = 5.dp, bottomEnd = 5.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFFCBC1B2),
                            Color(0xFFE7DFD2),
                            Color(0xFFB5A996)
                        )
                    )
                )
        )

        // Front hardcover face
        Box(
            modifier = Modifier
                .width(width)
                .height(height)
                .align(Alignment.BottomStart)
                .padding(bottom = 3.dp, end = 5.dp)
                .clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 8.dp, bottomEnd = 8.dp))
                .background(baseColor)
                .border(
                    width = 0.8.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            ChampagneGold.copy(alpha = 0.48f),
                            Color.Transparent,
                            Color.White.copy(alpha = 0.08f)
                        )
                    ),
                    shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 8.dp, bottomEnd = 8.dp)
                )
        ) {
            if (drawableRes != null) {
                AsyncImage(
                    model = drawableRes,
                    contentDescription = book.title,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                // Atmospheric bottom vignette for gold title legibility
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.16f),
                                0.50f to Color.Black.copy(alpha = 0.30f),
                                1.0f to Color.Black.copy(alpha = 0.86f)
                            )
                        )
                )
            } else {
                // Embossed leatherette cover for local ePub/PDF volumes
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    baseColor.copy(alpha = 1f),
                                    ObsidianBlack.copy(alpha = 0.92f)
                                )
                            )
                        )
                        .drawBehind {
                            drawRect(
                                color = ChampagneGold.copy(alpha = 0.25f),
                                topLeft = Offset(18f, 18f),
                                size = androidx.compose.ui.geometry.Size(size.width - 36f, size.height - 36f),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.4f)
                            )
                        }
                )
            }

            // Left spine groove shadow & glossy sheen
            Box(
                modifier = Modifier
                    .width(12.dp)
                    .fillMaxHeight()
                    .align(Alignment.CenterStart)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.62f),
                                Color.White.copy(alpha = 0.10f),
                                Color.Transparent
                            )
                        )
                    )
            )

            // Format badge
            Surface(
                color = ObsidianBlack.copy(alpha = 0.72f),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp, end = 8.dp)
            ) {
                Text(
                    text = when (book.parsedFormat) {
                        BookFormat.PDF -> "PDF"
                        BookFormat.EPUB -> "ePub"
                        BookFormat.CLASSIC -> "EDISI"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = ChampagneGold,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }

            if (book.favorite) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = "Favorit",
                    tint = ChampagneGold,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 8.dp, start = 14.dp)
                        .size(13.dp)
                )
            }

            // Foil embossed title & author
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = 13.dp, end = 10.dp, bottom = 10.dp)
            ) {
                Text(
                    text = book.title,
                    fontFamily = PlayfairDisplayFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp,
                    lineHeight = 15.sp,
                    color = WarmIvory,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = book.author,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = WarmGoldBright.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (book.progressPercent > 0.0) {
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.18f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((book.progressPercent / 100.0).toFloat().coerceIn(0.03f, 1f))
                                .fillMaxHeight()
                                .background(
                                    Brush.horizontalGradient(listOf(AntiqueBronze, WarmGoldBright))
                                )
                        )
                    }
                }
            }
        }
    }
}

/**
 * Ambalan rak kayu kenari gelap 3D dengan tepian bevel kuningan tipis.
 */
@Composable
fun WalnutShelfLedge(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        // Upper surface plank receiving book shadows
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(WalnutHighlight.copy(alpha = 0.72f), WalnutMid)
                    )
                )
        )
        // Thin brass inlay trim
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            ChampagneGold.copy(alpha = 0.45f),
                            ChampagneGold.copy(alpha = 0.18f),
                            Color.Transparent
                        )
                    )
                )
        )
        // Front beveled walnut fascia
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(WalnutEdge, WalnutDark, ObsidianBlack)
                    )
                )
        )
        // Deep cast shadow underneath plank
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
        ) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Black.copy(alpha = 0.58f), Color.Transparent)
                )
            )
        }
    }
}

@Composable
fun NoctisEmptyStateCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(22.dp),
        border = androidx.compose.foundation.BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(ChampagneGold.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = ChampagneGold,
                    modifier = Modifier.size(26.dp)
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
                androidx.compose.material3.Button(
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
        border = androidx.compose.foundation.BorderStroke(0.6.dp, ChampagneGold.copy(alpha = 0.4f)),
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
