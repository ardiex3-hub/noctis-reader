package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AntiqueBronze
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.MutedParchment
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.WarmGoldBright
import com.example.ui.theme.WarmIvory
import kotlinx.coroutines.flow.first
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val LuxuryDecelEasing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
private val SoftInOutEasing = CubicBezierEasing(0.45f, 0f, 0.25f, 1f)
private val SplashVoidDeep = Color(0xFF07080B)

private class GoldDustMote(
    val xFrac: Float,
    val startYFrac: Float,
    val riseFrac: Float,
    val driftAmpDp: Float,
    val driftPhase: Float,
    val radiusDp: Float,
    val baseAlpha: Float,
    val twinkleCycles: Float,
    val isBright: Boolean
)

/**
 * Minimalist flagship-grade launch sequence matching the vector Noctis mark:
 * - Pure vector drawable (R.drawable.ic_noctis_mark) = 0 KB bitmap decode, infinite sharpness.
 * - Zero recompositions per frame: single Animatable drives Canvas + graphicsLayer directly.
 * - Quiet 18 pre-allocated champagne dust motes + precision watchmaker ring + metallic light sheen.
 * - Completely unmounted after exit so post-launch overhead is strictly zero.
 */
@Composable
fun NoctisLuxurySplash(
    isAppReady: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dustMotes = remember {
        val rng = Random(20270102)
        List(18) { idx ->
            val angle = (idx / 18f) * (2f * PI.toFloat()) + (rng.nextFloat() - 0.5f) * 0.42f
            val dist = if (idx < 10) 0.17f + rng.nextFloat() * 0.21f else 0.29f + rng.nextFloat() * 0.18f
            GoldDustMote(
                xFrac = (0.5f + cos(angle) * dist).coerceIn(0.08f, 0.92f),
                startYFrac = (0.46f + sin(angle) * dist * 0.72f + rng.nextFloat() * 0.08f).coerceIn(0.16f, 0.84f),
                riseFrac = 0.06f + rng.nextFloat() * 0.12f,
                driftAmpDp = 3f + rng.nextFloat() * 8f,
                driftPhase = rng.nextFloat() * (2f * PI.toFloat()),
                radiusDp = if (idx % 4 == 0) 1.6f + rng.nextFloat() * 0.9f else 0.8f + rng.nextFloat() * 0.7f,
                baseAlpha = 0.22f + rng.nextFloat() * 0.44f,
                twinkleCycles = 1.0f + rng.nextFloat() * 1.6f,
                isBright = idx % 3 == 0
            )
        }
    }

    val timeline = remember { Animatable(0f) }
    val latestReady by rememberUpdatedState(isAppReady)
    val latestOnFinished by rememberUpdatedState(onFinished)

    LaunchedEffect(Unit) {
        timeline.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1900, easing = LinearEasing)
        )
        if (!latestReady) {
            snapshotFlow { latestReady }.first { it }
        }
        latestOnFinished()
    }

    val stageBrush = remember {
        Brush.radialGradient(
            colorStops = arrayOf(
                0.0f to Color(0xFF13110D),
                0.46f to SplashVoidDeep,
                1.0f to ObsidianBlack
            )
        )
    }

    val diamondPath = remember { Path() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .background(stageBrush)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (timeline.value >= 0.18f && isAppReady) {
                    onFinished()
                }
            }
            .testTag("noctis_luxury_splash"),
        contentAlignment = Alignment.Center
    ) {
        // Quiet ambient champagne aura + 18 floating dust motes (single Canvas, zero GC allocs)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = timeline.value
            val cx = size.width * 0.5f
            val cy = size.height * 0.45f
            val glowBase = (minOf(size.width, size.height) * 0.28f).coerceIn(112.dp.toPx(), 168.dp.toPx())

            val glowIn = LuxuryDecelEasing.transform(((t - 0.02f) / 0.48f).coerceIn(0f, 1f))
            val glowSettle = 1f - 0.18f * SoftInOutEasing.transform(((t - 0.68f) / 0.32f).coerceIn(0f, 1f))
            val glowAlpha = 0.18f * glowIn * glowSettle
            if (glowAlpha > 0.004f) {
                val glowRadius = glowBase * (1.40f + 0.20f * glowIn)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ChampagneGold.copy(alpha = glowAlpha),
                            AntiqueBronze.copy(alpha = glowAlpha * 0.28f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = Offset(cx, cy)
                )
            }

            val dustFade = LuxuryDecelEasing.transform(((t - 0.10f) / 0.38f).coerceIn(0f, 1f))
            if (dustFade > 0.01f) {
                val d = this.density
                for (i in dustMotes.indices) {
                    val m = dustMotes[i]
                    val px = m.xFrac * size.width +
                        sin(t * 2f * PI.toFloat() + m.driftPhase) * (m.driftAmpDp * d)
                    val py = (m.startYFrac - m.riseFrac * t) * size.height
                    val twinkle = 0.5f + 0.5f * sin(t * m.twinkleCycles * 2f * PI.toFloat() + m.driftPhase)
                    val alpha = (m.baseAlpha * dustFade * (0.4f + 0.6f * twinkle)).coerceIn(0f, 0.85f)
                    val rPx = m.radiusDp * d
                    val color = if (m.isBright) WarmGoldBright else ChampagneGold
                    if (m.isBright && alpha > 0.22f) {
                        drawCircle(
                            color = color.copy(alpha = alpha * 0.20f),
                            radius = rPx * 2.8f,
                            center = Offset(px, py)
                        )
                    }
                    drawCircle(
                        color = color.copy(alpha = alpha),
                        radius = rPx,
                        center = Offset(px, py)
                    )
                }
            }
        }

        // Perfectly centered minimalist vector emblem + concentric rings + editorial typography
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 34.dp)
        ) {
            Box(
                modifier = Modifier.size(204.dp),
                contentAlignment = Alignment.Center
            ) {
                // Ultra-refined concentric watchmaker hairlines locked to emblem center
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val t = timeline.value
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    val innerRingR = 72.dp.toPx()

                    // Hairline arc sweeping smoothly 0° → 360°
                    val sweepP = LuxuryDecelEasing.transform(((t - 0.04f) / 0.56f).coerceIn(0f, 1f))
                    if (sweepP > 0.01f) {
                        val arcSize = Size(innerRingR * 2f, innerRingR * 2f)
                        val arcTopLeft = Offset(cx - innerRingR, cy - innerRingR)
                        val sweepDeg = 360f * sweepP
                        drawArc(
                            color = ChampagneGold.copy(alpha = 0.28f * sweepP),
                            startAngle = -90f,
                            sweepAngle = sweepDeg,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = 0.85.dp.toPx(), cap = StrokeCap.Round)
                        )
                        if (sweepP < 0.98f) {
                            val rad = ((-90f + sweepDeg) * PI / 180.0).toFloat()
                            val tx = cx + cos(rad) * innerRingR
                            val ty = cy + sin(rad) * innerRingR
                            val tipFade = (1f - (sweepP - 0.72f).coerceAtLeast(0f) / 0.26f).coerceIn(0f, 1f)
                            drawCircle(
                                color = WarmGoldBright.copy(alpha = 0.34f * tipFade),
                                radius = 6.dp.toPx(),
                                center = Offset(tx, ty)
                            )
                            drawCircle(
                                color = WarmIvory.copy(alpha = 0.92f * tipFade),
                                radius = 1.8.dp.toPx(),
                                center = Offset(tx, ty)
                            )
                        }
                    }

                    // Faint outer compass ring + 4 cardinal micro-diamonds
                    val outerP = LuxuryDecelEasing.transform(((t - 0.22f) / 0.54f).coerceIn(0f, 1f))
                    if (outerP > 0.01f) {
                        val outerR = (92f - 6f * outerP).dp.toPx()
                        drawCircle(
                            color = ChampagneGold.copy(alpha = 0.11f * outerP),
                            radius = outerR,
                            center = Offset(cx, cy),
                            style = Stroke(width = 0.6.dp.toPx())
                        )
                        val ds = 2.2.dp.toPx() * outerP
                        rotate(degrees = -16f * (1f - outerP), pivot = Offset(cx, cy)) {
                            for (k in 0 until 4) {
                                val a = (k * 90.0 * PI / 180.0).toFloat()
                                val dx = cx + cos(a) * outerR
                                val dy = cy + sin(a) * outerR
                                diamondPath.reset()
                                diamondPath.moveTo(dx, dy - ds)
                                diamondPath.lineTo(dx + ds, dy)
                                diamondPath.lineTo(dx, dy + ds)
                                diamondPath.lineTo(dx - ds, dy)
                                diamondPath.close()
                                drawPath(
                                    path = diamondPath,
                                    color = WarmGoldBright.copy(alpha = 0.55f * outerP)
                                )
                            }
                        }
                    }
                }

                // Pure vector Noctis mark with masked metallic champagne shimmer sweep
                Box(
                    modifier = Modifier
                        .size(134.dp)
                        .graphicsLayer {
                            val t = timeline.value
                            val p = LuxuryDecelEasing.transform(((t - 0.08f) / 0.48f).coerceIn(0f, 1f))
                            alpha = p
                            val sc = 0.86f + 0.14f * p
                            scaleX = sc
                            scaleY = sc
                            translationY = (1f - p) * 10.dp.toPx()
                            compositingStrategy = CompositingStrategy.Offscreen
                        }
                        .drawWithContent {
                            drawContent()
                            val t = timeline.value
                            val sheenRaw = ((t - 0.40f) / 0.46f).coerceIn(0f, 1f)
                            if (sheenRaw in 0.001f..0.999f) {
                                val sp = SoftInOutEasing.transform(sheenRaw)
                                val bandW = size.width * 0.42f
                                val leftX = -bandW + (size.width + bandW * 2f) * sp
                                rotate(degrees = 20f, pivot = center) {
                                    drawRect(
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                WarmGoldBright.copy(alpha = 0.65f),
                                                Color.White.copy(alpha = 0.72f),
                                                WarmGoldBright.copy(alpha = 0.45f),
                                                Color.Transparent
                                            ),
                                            startX = leftX,
                                            endX = leftX + bandW
                                        ),
                                        topLeft = Offset(leftX, -size.height * 0.3f),
                                        size = Size(bandW, size.height * 1.6f),
                                        blendMode = BlendMode.SrcAtop
                                    )
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_noctis_mark),
                        contentDescription = "Logo Noctis",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // Quiet flagship editorial wordmark
            Text(
                text = "NOCTIS",
                fontFamily = PlayfairDisplayFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 31.sp,
                letterSpacing = 10.sp,
                color = WarmIvory,
                modifier = Modifier
                    .padding(start = 5.dp)
                    .graphicsLayer {
                        val t = timeline.value
                        val p = LuxuryDecelEasing.transform(((t - 0.28f) / 0.42f).coerceIn(0f, 1f))
                        alpha = p
                        translationY = (1f - p) * 14.dp.toPx()
                    }
            )

            Spacer(Modifier.height(13.dp))

            // Minimal expanding champagne hairline with center micro-diamond
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .width(104.dp)
                    .graphicsLayer {
                        val t = timeline.value
                        val p = LuxuryDecelEasing.transform(((t - 0.40f) / 0.38f).coerceIn(0f, 1f))
                        alpha = p
                        scaleX = 0.08f + 0.92f * p
                    }
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(0.7.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, ChampagneGold.copy(alpha = 0.65f))
                            )
                        )
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(3.5.dp)
                        .graphicsLayer { rotationZ = 45f }
                        .background(WarmGoldBright)
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(0.7.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(ChampagneGold.copy(alpha = 0.65f), Color.Transparent)
                            )
                        )
                )
            }

            Spacer(Modifier.height(11.dp))

            Text(
                text = "PERPUSTAKAAN PRIBADI",
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 9.5.sp,
                letterSpacing = 3.2.sp,
                color = MutedParchment.copy(alpha = 0.72f),
                modifier = Modifier
                    .padding(start = 1.6.dp)
                    .graphicsLayer {
                        val t = timeline.value
                        val p = LuxuryDecelEasing.transform(((t - 0.46f) / 0.38f).coerceIn(0f, 1f))
                        alpha = p
                        translationY = (1f - p) * 8.dp.toPx()
                    }
            )
        }

        // Ultra-minimal bottom progress hairline
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 44.dp)
                .width(96.dp)
                .height(1.2.dp)
                .background(Color.White.copy(alpha = 0.08f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(0f, 0.5f)
                        scaleX = SoftInOutEasing.transform(timeline.value.coerceIn(0f, 1f))
                    }
                    .background(
                        Brush.horizontalGradient(
                            listOf(AntiqueBronze, ChampagneGold, WarmGoldBright)
                        )
                    )
            )
        }
    }
}
