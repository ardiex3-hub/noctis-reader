package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BookRecord
import com.example.data.DataUiState
import com.example.data.ReaderPreferences
import com.example.data.ReadingSession
import com.example.data.ReadingStatus
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AntiqueBronze
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.MutedParchment
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.RoseAccent
import com.example.ui.theme.SapphireAccent
import com.example.ui.theme.SubtleTaupe
import com.example.ui.theme.WarmGoldBright
import com.example.ui.theme.WarmIvory
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

private data class DayBarData(
    val dateKey: String,
    val label: String,
    val minutes: Float
)

@Composable
fun StatsScreen(
    books: List<BookRecord>,
    sessionsState: DataUiState<List<ReadingSession>>,
    preferences: ReaderPreferences,
    onUpdateDailyGoal: (Int) -> Unit
) {
    val sessions = (sessionsState as? DataUiState.Success)?.data.orEmpty()
    var chartReveal by remember { mutableStateOf(false) }
    var selectedBarIndex by remember { mutableIntStateOf(-1) }
    LaunchedEffect(Unit) { chartReveal = true }

    val animProgress by animateFloatAsState(
        targetValue = if (chartReveal) 1f else 0f,
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "stats_reveal"
    )

    val totalMinutes = remember(sessions) {
        (sessions.sumOf { it.durationSeconds } / 60f).roundToInt()
    }
    val finishedBooks = remember(books) {
        books.count { it.parsedStatus == ReadingStatus.FINISHED }
    }
    val totalWords = remember(sessions) { sessions.sumOf { it.wordsRead } }
    val avgWpm = remember(sessions) {
        val mins = sessions.sumOf { it.durationSeconds } / 60f
        if (mins > 0.2f && totalWords > 0) (totalWords / mins).roundToInt() else 0
    }

    val dayFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val labelFormat = remember { SimpleDateFormat("EE", Locale.forLanguageTag("id-ID")) }

    val weeklyBars = remember(sessions) {
        val byDate = sessions.groupBy { it.dateKey }
            .mapValues { entry -> entry.value.sumOf { it.durationSeconds } / 60f }
        (6 downTo 0).map { offset ->
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -offset)
            val key = dayFormat.format(cal.time)
            val shortLabel = labelFormat.format(cal.time).take(3)
            DayBarData(dateKey = key, label = shortLabel, minutes = byDate[key] ?: 0f)
        }
    }

    val heatmapDays = remember(sessions) {
        val byDate = sessions.groupBy { it.dateKey }
            .mapValues { entry -> entry.value.sumOf { it.durationSeconds } / 60f }
        (27 downTo 0).map { offset ->
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -offset)
            byDate[dayFormat.format(cal.time)] ?: 0f
        }
    }

    val streakDays = remember(sessions) {
        val activeDates = sessions.map { it.dateKey }.toSet()
        var streak = 0
        val cal = Calendar.getInstance()
        for (i in 0..365) {
            val key = dayFormat.format(cal.time)
            if (key in activeDates) {
                streak++
            } else if (i > 0) {
                break
            }
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        streak
    }

    val categorySlices = remember(books, sessions) {
        val grouped = if (sessions.isNotEmpty()) {
            sessions.groupBy { it.category.ifBlank { "Umum" } }
                .mapValues { it.value.sumOf { s -> s.durationSeconds }.toFloat() }
        } else {
            books.groupBy { it.category.ifBlank { "Umum" } }
                .mapValues { it.value.size.toFloat() }
        }
        grouped.entries.sortedByDescending { it.value }.take(5)
    }

    val sliceColors = remember {
        listOf(ChampagneGold, EmeraldAccent, SapphireAccent, AmberAccent, RoseAccent)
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
                        text = "ANALITIK LITERASI",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold,
                        letterSpacing = 1.6.sp
                    )
                    Text(
                        text = "Statistik Membaca",
                        fontFamily = PlayfairDisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 28.sp,
                        color = WarmIvory
                    )
                    if (sessions.isEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.empty_stats_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedParchment
                        )
                    }
                }
            }

            // KPI Bento Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatKpiCard(
                            icon = Icons.Rounded.Schedule,
                            label = "Total Waktu",
                            value = "$totalMinutes mnt",
                            accent = ChampagneGold,
                            modifier = Modifier.weight(1f)
                        )
                        StatKpiCard(
                            icon = Icons.Rounded.LocalFireDepartment,
                            label = "Streak Harian",
                            value = "$streakDays hari",
                            accent = AmberAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatKpiCard(
                            icon = Icons.Rounded.CheckCircle,
                            label = "Buku Selesai",
                            value = "$finishedBooks buku",
                            accent = EmeraldAccent,
                            modifier = Modifier.weight(1f)
                        )
                        StatKpiCard(
                            icon = Icons.Rounded.Speed,
                            label = "Kecepatan",
                            value = if (avgWpm > 0) "$avgWpm ktm" else "— ktm",
                            accent = SapphireAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Animated 7-Day Reading Bar Chart
            item {
                val maxMinutes = maxOf(
                    preferences.dailyGoalMinutes.toFloat() * 1.2f,
                    weeklyBars.maxOfOrNull { it.minutes } ?: 30f,
                    15f
                )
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
                            Column {
                                Text(
                                    text = "Durasi 7 Hari Terakhir",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WarmIvory
                                )
                                val detailText = if (selectedBarIndex in weeklyBars.indices) {
                                    val bar = weeklyBars[selectedBarIndex]
                                    "${bar.dateKey}: ${bar.minutes.roundToInt()} menit"
                                } else {
                                    "Target harian: ${preferences.dailyGoalMinutes} menit"
                                }
                                Text(
                                    text = detailText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (selectedBarIndex >= 0) WarmGoldBright else MutedParchment
                                )
                            }
                            Icon(Icons.Rounded.AutoGraph, contentDescription = null, tint = ChampagneGold)
                        }

                        Spacer(Modifier.height(18.dp))
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                        ) {
                            val barCount = weeklyBars.size
                            val slotW = size.width / barCount
                            val barW = slotW * 0.44f
                            val topPad = 14.dp.toPx()
                            val bottomPad = 6.dp.toPx()
                            val chartH = size.height - topPad - bottomPad

                            // Dashed daily goal reference line
                            val goalFraction = (preferences.dailyGoalMinutes.toFloat() / maxMinutes).coerceIn(0f, 1f)
                            val goalY = topPad + chartH * (1f - goalFraction)
                            drawLine(
                                color = ChampagneGold.copy(alpha = 0.45f),
                                start = Offset(0f, goalY),
                                end = Offset(size.width, goalY),
                                strokeWidth = 1.4.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                            )

                            weeklyBars.forEachIndexed { idx, bar ->
                                val x = slotW * idx + (slotW - barW) / 2f
                                // Subtle track bar
                                drawRoundRect(
                                    color = Color.White.copy(alpha = 0.05f),
                                    topLeft = Offset(x, topPad),
                                    size = Size(barW, chartH),
                                    cornerRadius = CornerRadius(10f, 10f)
                                )
                                val frac = (bar.minutes / maxMinutes).coerceIn(0f, 1f) * animProgress
                                val filledH = (chartH * frac).coerceAtLeast(if (bar.minutes > 0f) 6.dp.toPx() else 0f)
                                if (filledH > 0f) {
                                    val y = topPad + chartH - filledH
                                    drawRoundRect(
                                        brush = Brush.verticalGradient(
                                            colors = if (idx == selectedBarIndex) {
                                                listOf(WarmGoldBright, ChampagneGold)
                                            } else {
                                                listOf(ChampagneGold, AntiqueBronze)
                                            },
                                            startY = y,
                                            endY = topPad + chartH
                                        ),
                                        topLeft = Offset(x, y),
                                        size = Size(barW, filledH),
                                        cornerRadius = CornerRadius(10f, 10f)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            weeklyBars.forEachIndexed { idx, bar ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { selectedBarIndex = if (selectedBarIndex == idx) -1 else idx }
                                        .padding(vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = bar.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (idx == selectedBarIndex) WarmGoldBright else SubtleTaupe
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 28-Day Consistency Heatmap
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Konsistensi 28 Hari",
                            style = MaterialTheme.typography.titleMedium,
                            color = WarmIvory
                        )
                        Text(
                            text = "Intensitas warna emas menandakan durasi membaca harian",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedParchment
                        )
                        Spacer(Modifier.height(14.dp))
                        val weeks = heatmapDays.chunked(7)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            weeks.forEach { week ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    week.forEach { mins ->
                                        val intensity = (mins / preferences.dailyGoalMinutes.coerceAtLeast(10)).coerceIn(0f, 1f)
                                        val tileColor = when {
                                            mins <= 0f -> Color.White.copy(alpha = 0.06f)
                                            intensity < 0.35f -> AntiqueBronze.copy(alpha = 0.45f)
                                            intensity < 0.75f -> ChampagneGold.copy(alpha = 0.72f)
                                            else -> WarmGoldBright
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1.45f)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(tileColor)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Category Distribution Donut Chart
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Distribusi Kategori",
                            style = MaterialTheme.typography.titleMedium,
                            color = WarmIvory
                        )
                        Spacer(Modifier.height(14.dp))
                        if (categorySlices.isEmpty()) {
                            Text(
                                text = "Tambahkan buku untuk melihat distribusi kategori koleksi Anda.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedParchment
                            )
                        } else {
                            val totalValue = categorySlices.sumOf { it.value.toDouble() }.toFloat().coerceAtLeast(1f)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(20.dp)
                            ) {
                                Canvas(modifier = Modifier.size(128.dp)) {
                                    val strokeWidth = 18.dp.toPx()
                                    var startAngle = -90f
                                    categorySlices.forEachIndexed { idx, entry ->
                                        val sweep = (entry.value / totalValue) * 360f * animProgress
                                        drawArc(
                                            color = sliceColors[idx % sliceColors.size],
                                            startAngle = startAngle,
                                            sweepAngle = sweep.coerceAtLeast(2f),
                                            useCenter = false,
                                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                                            topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f),
                                            size = Size(size.width - strokeWidth, size.height - strokeWidth)
                                        )
                                        startAngle += sweep
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    categorySlices.forEachIndexed { idx, entry ->
                                        val pct = ((entry.value / totalValue) * 100f).roundToInt()
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(9.dp)
                                                        .clip(CircleShape)
                                                        .background(sliceColors[idx % sliceColors.size])
                                                )
                                                Text(
                                                    text = entry.key,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = WarmIvory
                                                )
                                            }
                                            Text(
                                                text = "$pct%",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MutedParchment
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Daily Goal Slider
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(0.75.dp, ChampagneGold.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Target Baca Harian",
                                style = MaterialTheme.typography.titleMedium,
                                color = WarmIvory
                            )
                            Text(
                                text = "${preferences.dailyGoalMinutes} menit / hari",
                                style = MaterialTheme.typography.titleSmall,
                                color = ChampagneGold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Slider(
                            value = preferences.dailyGoalMinutes.toFloat(),
                            onValueChange = { onUpdateDailyGoal(it.roundToInt()) },
                            valueRange = 10f..120f,
                            steps = 10,
                            colors = SliderDefaults.colors(
                                thumbColor = WarmGoldBright,
                                activeTrackColor = ChampagneGold,
                                inactiveTrackColor = Color.White.copy(alpha = 0.12f)
                            )
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(92.dp)) }
        }
    }
}

@Composable
private fun StatKpiCard(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = value,
                fontFamily = PlayfairDisplayFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp,
                color = WarmIvory
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MutedParchment
            )
        }
    }
}
