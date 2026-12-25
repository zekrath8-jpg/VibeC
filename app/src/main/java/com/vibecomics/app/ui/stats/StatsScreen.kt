package com.vibecomics.app.ui.stats

import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vibecomics.app.LocalApp
import com.vibecomics.app.core.ComicEntry
import com.vibecomics.app.core.ComicKind
import com.vibecomics.app.core.Lang
import com.vibecomics.app.core.LocalLang
import com.vibecomics.app.core.Str
import com.vibecomics.app.core.pagesLabel
import com.vibecomics.app.core.t
import com.vibecomics.app.data.BadgeProgress
import com.vibecomics.app.data.StatsStore
import com.vibecomics.app.data.computeBadges
import com.vibecomics.app.ui.components.CoverThumb
import com.vibecomics.app.ui.components.GhostButton
import com.vibecomics.app.ui.components.GradientText
import com.vibecomics.app.ui.components.SelectChip
import com.vibecomics.app.ui.components.ambientBreath
import com.vibecomics.app.ui.components.pressable
import com.vibecomics.app.ui.components.sheenSweep
import com.vibecomics.app.ui.components.staggeredReveal
import com.vibecomics.app.ui.theme.Accent
import com.vibecomics.app.ui.theme.AccentDeep
import com.vibecomics.app.ui.theme.AccentSoft
import com.vibecomics.app.ui.theme.Amber
import com.vibecomics.app.ui.theme.Ice
import com.vibecomics.app.ui.theme.Ink
import com.vibecomics.app.ui.theme.Line
import com.vibecomics.app.ui.theme.Muted
import com.vibecomics.app.ui.theme.Surface1
import com.vibecomics.app.ui.theme.Surface2
import java.util.Calendar
import kotlin.math.roundToInt

private val FA_WEEKDAYS = listOf("ش", "ی", "د", "س", "چ", "پ", "ج") // Saturday .. Friday
private val EN_WEEKDAYS = listOf("S", "M", "T", "W", "T", "F", "S") // Sunday .. Saturday

private fun weekdayLetter(dayKey: String, lang: Lang): String {
    val cal = Calendar.getInstance()
    return runCatching {
        val parts = dayKey.split("-")
        cal.set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt())
        if (lang == Lang.FA) {
            FA_WEEKDAYS[(cal.get(Calendar.DAY_OF_WEEK) + 1) % 7]
        } else {
            EN_WEEKDAYS[cal.get(Calendar.DAY_OF_WEEK) - 1]
        }
    }.getOrDefault("")
}

private fun formatDuration(millis: Long, lang: Lang): String {
    val totalMinutes = (millis / 60000L).toInt()
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    val h = if (lang == Lang.FA) "ساعت" else "h"
    val m = if (lang == Lang.FA) "دقیقه" else "m"
    return when {
        hours > 0 && minutes > 0 -> "$hours $h $minutes $m"
        hours > 0 -> "$hours $h"
        else -> "$minutes $m"
    }
}

/** Consistent frosted-glass panel used across the stats screen. */
private fun Modifier.glass(shape: RoundedCornerShape): Modifier = this
    .clip(shape)
    .background(Brush.verticalGradient(listOf(Color(0xFF161626), Color(0xFF0A0A13))))
    .border(
        1.dp,
        Brush.linearGradient(
            listOf(
                AccentSoft.copy(alpha = 0.24f),
                com.vibecomics.app.ui.theme.LineStrong,
                Line,
                Color.Transparent,
            )
        ),
        shape,
    )

private fun badgeIcon(id: String): ImageVector = when (id) {
    "first_page" -> Icons.Rounded.Flag
    "pages_100" -> Icons.Rounded.Style
    "pages_500" -> Icons.Rounded.MenuBook
    "pages_1000" -> Icons.Rounded.EmojiEvents
    "time_1h" -> Icons.Rounded.Schedule
    "time_10h" -> Icons.Rounded.Timer
    "streak_3", "streak_7", "streak_30" -> if (id == "streak_3") Icons.Rounded.LocalFireDepartment else Icons.Rounded.Whatshot
    "finish_1" -> Icons.Rounded.CheckCircle
    "finish_5" -> Icons.Rounded.Star
    "big_day" -> Icons.Rounded.Bolt
    else -> Icons.Rounded.Bookmarks
}

@Composable
fun StatsScreen(onOpenReader: (String, ComicKind, Int?, String?) -> Unit) {
    val app = LocalApp.current
    val stats = app.stats
    val prefs = app.prefs
    val library = app.library
    val lang = LocalLang.current
    val context = LocalContext.current
    val resetMsg = t(Str.statsReset)

    val todayPages = stats.pagesToday()
    val goal = prefs.dailyGoal
    val goalProgress = (todayPages.toFloat() / goal.coerceAtLeast(1)).coerceIn(0f, 1f)
    val finished = library.items.count { it.completed }
    val topComics = library.items
        .filter { it.updatedAt > 0L && it.totalPages > 0 }
        .sortedByDescending { it.progress * 100f + (it.updatedAt % 1000L) / 1000f }
        .take(5)
    val week = StatsStore.lastDays(stats.daily, 7)
    val weekTime = StatsStore.lastDaysMillis(stats.dailyMillis, 7)
    var chartTime by remember { mutableStateOf(false) }
    val maxDay = maxOf(1, week.maxOfOrNull { it.second } ?: 0, goal)
    val maxTimeMin = maxOf(1f, weekTime.maxOfOrNull { it.second / 60_000f } ?: 0f)
    val activeDays = stats.activeDays()
    val todayMinutes = (stats.millisToday() / 60_000L).toInt()
    val avgSessionMin = (stats.averageSessionMillis() / 60_000L).toInt()
    val pagesPerMinute = if (stats.totalMillis >= 30_000L) {
        (stats.totalPages * 60_000f / stats.totalMillis)
    } else 0f
    val bestDay = stats.bestDay()
    val avgPerDay = if (activeDays > 0) (stats.totalPages.toFloat() / activeDays).roundToInt() else 0
    val pagesPerHour = if (stats.totalMillis >= 60_000L) {
        (stats.totalPages * 3_600_000f / stats.totalMillis).roundToInt()
    } else 0
    val badges = computeBadges(
        totalPages = stats.totalPages,
        totalMillis = stats.totalMillis,
        streak = stats.streak(),
        bestStreak = stats.bestStreak(),
        finished = finished,
        sessions = stats.sessions,
        bestDay = bestDay,
    )
    val unlocked = badges.count { it.unlocked }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 30.dp),
    ) {
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.staggeredReveal(0),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(Modifier.weight(1f)) {
                GradientText(
                    text = t(Str.readingStats),
                    size = 30,
                    style = MaterialTheme.typography.headlineMedium,
                )
                Spacer(Modifier.height(2.dp))
                Text(t(Str.statsSub), style = MaterialTheme.typography.bodyMedium, color = Muted)
            }
            StreakPill(days = stats.streak())
        }
        Spacer(Modifier.height(16.dp))

        // ---------- Daily goal ----------
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .staggeredReveal(1)
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(listOf(AccentDeep.copy(alpha = 0.56f), Color(0xFF111122), Color(0xFF06060D))))
                .sheenSweep(durationMs = 4600)
                .border(1.dp, Brush.linearGradient(listOf(AccentSoft.copy(alpha = 0.62f), Accent.copy(alpha = 0.28f), Line)), RoundedCornerShape(28.dp)),
        ) {
            Box(
                modifier = Modifier
                    .size(160.dp)
                    .align(Alignment.TopEnd)
                    .ambientBreath(minAlpha = 0.28f, maxAlpha = 0.68f, durationMs = 3400)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(Brush.radialGradient(listOf(Accent.copy(alpha = 0.36f), Color.Transparent))),
            )
            Column(Modifier.fillMaxWidth().padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GoalRing(progress = goalProgress, pages = todayPages, goal = goal)
                    Spacer(Modifier.width(18.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t(Str.dailyGoal), style = MaterialTheme.typography.labelMedium, color = AccentSoft)
                        Spacer(Modifier.height(4.dp))
                        val reached = todayPages >= goal
                        Text(
                            text = if (reached) t(Str.goalReached) else "${goal - todayPages} ${t(Str.goalRemaining)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = Ink,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${t(Str.today)}: $todayPages ${t(Str.pageUnit)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Muted,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(10, 20, 30, 50).forEach { option ->
                        GoalChip(
                            text = "$option",
                            selected = goal == option,
                            onClick = { prefs.setDailyGoal(option) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))

        // ---------- Totals ----------
        Row(
            modifier = Modifier.staggeredReveal(2),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StatTile(
                icon = Icons.Rounded.Schedule,
                tint = Ice,
                value = formatDuration(stats.totalMillis, lang),
                label = t(Str.timeRead),
                modifier = Modifier.weight(1f),
            )
            StatTile(
                icon = Icons.Rounded.Style,
                tint = AccentSoft,
                value = "${stats.totalPages}",
                label = t(Str.pagesTurned),
                modifier = Modifier.weight(1f),
            )
            StatTile(
                icon = Icons.Rounded.CheckCircle,
                tint = Amber,
                value = "$finished",
                label = t(Str.comicsDone),
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(14.dp))

        // ---------- Insights ----------
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .staggeredReveal(3)
                .glass(RoundedCornerShape(26.dp))
                .padding(16.dp),
        ) {
            Text(t(Str.timeAnalysis), style = MaterialTheme.typography.titleMedium, color = Ink)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                InsightTile(
                    icon = Icons.Rounded.Schedule,
                    value = "$todayMinutes ${t(Str.timeUnitShort)}",
                    label = t(Str.todayTime),
                    modifier = Modifier.weight(1f),
                )
                InsightTile(
                    icon = Icons.Rounded.Timer,
                    value = "$avgSessionMin ${t(Str.timeUnitShort)}",
                    label = t(Str.avgSession),
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                InsightTile(
                    icon = Icons.Rounded.Bolt,
                    value = String.format(java.util.Locale.US, "%.1f", pagesPerMinute),
                    label = t(Str.pagesPerMinute),
                    modifier = Modifier.weight(1f),
                )
                InsightTile(
                    icon = Icons.Rounded.EmojiEvents,
                    value = "${(stats.bestDayMillis() / 60_000L)} ${t(Str.timeUnitShort)}",
                    label = t(Str.bestDayTime),
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(t(Str.insights), style = MaterialTheme.typography.titleMedium, color = Ink)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                InsightTile(
                    icon = Icons.Rounded.Whatshot,
                    value = "$bestDay ${t(Str.pageUnit)}",
                    label = t(Str.bestDayLabel),
                    modifier = Modifier.weight(1f),
                )
                InsightTile(
                    icon = Icons.Rounded.Schedule,
                    value = "$activeDays ${t(Str.dayUnit)}",
                    label = t(Str.activeDaysLabel),
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                InsightTile(
                    icon = Icons.Rounded.Style,
                    value = "$avgPerDay ${t(Str.pageUnit)}",
                    label = t(Str.avgPerDay),
                    modifier = Modifier.weight(1f),
                )
                InsightTile(
                    icon = Icons.Rounded.Bolt,
                    value = "$pagesPerHour",
                    label = t(Str.pagesPerHour),
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                InsightTile(
                    icon = Icons.Rounded.Bookmarks,
                    value = "${stats.sessions}",
                    label = t(Str.sessionsLabel),
                    modifier = Modifier.weight(1f),
                )
                InsightTile(
                    icon = Icons.Rounded.EmojiEvents,
                    value = "${stats.bestStreak()} ${t(Str.streakUnit)}",
                    label = t(Str.bestStreakLabel),
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(14.dp))

        // ---------- Weekly chart ----------
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .staggeredReveal(4)
                .glass(RoundedCornerShape(26.dp))
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(t(Str.last7Days), style = MaterialTheme.typography.titleMedium, color = Ink, modifier = Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SelectChip(t(Str.weeklyPages), !chartTime, { chartTime = false })
                    SelectChip(t(Str.weeklyTime), chartTime, { chartTime = true })
                }
            }
            Spacer(Modifier.height(14.dp))
            val chartValues: List<Pair<String, Float>> = if (chartTime) {
                weekTime.map { it.first to (it.second / 60_000f) }
            } else {
                week.map { it.first to it.second.toFloat() }
            }
            val chartMax = if (chartTime) maxTimeMin else maxDay.toFloat()
            Row(
                modifier = Modifier.fillMaxWidth().height(130.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                chartValues.forEachIndexed { index, (key, value) ->
                    val isToday = index == chartValues.lastIndex
                    val fraction by animateFloatAsState(
                        targetValue = (value / chartMax).coerceIn(0f, 1f),
                        animationSpec = tween(650, easing = FastOutSlowInEasing),
                        label = "bar$index",
                    )
                    val shown = if (chartTime) {
                        if (value <= 0f) "" else (value * 10).roundToInt().let { if (it % 10 == 0) "${it / 10}" else String.format(java.util.Locale.US, "%.1f", value) }
                    } else {
                        if (value > 0f) value.roundToInt().toString() else ""
                    }
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        if (value > 0f) {
                            Text(
                                text = shown,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isToday) AccentSoft else Muted,
                                maxLines = 1,
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(fraction.coerceAtLeast(if (value > 0f) 0.06f else 0.02f))
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isToday) Brush.verticalGradient(listOf(AccentSoft, Accent))
                                    else Brush.verticalGradient(listOf(Accent.copy(alpha = 0.55f), Accent.copy(alpha = 0.14f)))
                                ),
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = weekdayLetter(key, lang),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isToday) Ink else Muted,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))

        // ---------- Achievements ----------
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .staggeredReveal(5)
                .glass(RoundedCornerShape(26.dp))
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(t(Str.achievements), style = MaterialTheme.typography.titleMedium, color = Ink)
                    Spacer(Modifier.height(2.dp))
                    Text(t(Str.achievementsSub), style = MaterialTheme.typography.bodySmall, color = Muted)
                }
                Text(
                    text = "$unlocked / ${badges.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = AccentSoft,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Accent.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            badges.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { badge ->
                        BadgeCard(badge = badge, modifier = Modifier.weight(1f))
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
            }
        }
        Spacer(Modifier.height(14.dp))

        // ---------- Most read ----------
        if (topComics.isNotEmpty()) {
            Text(
                text = t(Str.mostRead),
                style = MaterialTheme.typography.titleMedium,
                color = Ink,
                modifier = Modifier.padding(start = 4.dp, bottom = 10.dp, top = 2.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                topComics.forEach { entry ->
                    TopComicRow(entry = entry, onClick = {
                        onOpenReader(entry.path, entry.kind, entry.page, null)
                    })
                }
            }
            Spacer(Modifier.height(14.dp))
        } else if (stats.totalPages == 0 && stats.totalMillis == 0L) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glass(RoundedCornerShape(26.dp))
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(Icons.Rounded.AutoStories, null, tint = AccentSoft, modifier = Modifier.size(38.dp))
                Spacer(Modifier.height(10.dp))
                Text(t(Str.noStats), style = MaterialTheme.typography.titleMedium, color = Ink)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = t(Str.noStatsBody),
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(14.dp))
        }

        GhostButton(
            text = t(Str.resetStats),
            onClick = {
                stats.reset()
                Toast.makeText(context, resetMsg, Toast.LENGTH_SHORT).show()
            },
            icon = Icons.Rounded.DeleteSweep,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }
}

@Composable
private fun StreakPill(days: Int) {
    Row(
        modifier = Modifier
            .then(if (days > 0) Modifier.ambientBreath(minAlpha = 0.78f, maxAlpha = 1f, durationMs = 2200) else Modifier)
            .clip(RoundedCornerShape(50))
            .background(
                Brush.horizontalGradient(
                    listOf(Amber.copy(alpha = 0.18f), Amber.copy(alpha = 0.08f))
                )
            )
            .border(1.dp, Amber.copy(alpha = 0.42f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.LocalFireDepartment, null, tint = Amber, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(5.dp))
        Text(
            text = "$days ${t(Str.streakUnit)}",
            style = MaterialTheme.typography.labelMedium,
            color = Amber,
        )
    }
}

@Composable
private fun GoalRing(progress: Float, pages: Int, goal: Int) {
    val animated by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(800, easing = FastOutSlowInEasing),
        label = "goalRing",
    )
    Box(modifier = Modifier.size(106.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(98.dp)
                .ambientBreath(minAlpha = 0.22f, maxAlpha = 0.58f, durationMs = 3000)
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(Brush.radialGradient(listOf(Accent.copy(alpha = 0.34f), Color.Transparent))),
        )
        Canvas(Modifier.size(106.dp)) {
            val stroke = 9.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = Color.White.copy(alpha = 0.08f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            if (animated > 0.001f) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(AccentDeep, Accent, AccentSoft, Ice, AccentDeep)),
                    startAngle = -90f,
                    sweepAngle = 360f * animated,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$pages", style = MaterialTheme.typography.headlineMedium, color = Ink)
            Text("/ $goal", style = MaterialTheme.typography.labelSmall, color = Muted)
        }
    }
}

@Composable
private fun GoalChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .height(36.dp)
            .pressable(onClick = onClick, scaleDown = 0.94f)
            .clip(shape)
            .background(
                if (selected) Brush.linearGradient(listOf(AccentDeep, Accent))
                else Brush.linearGradient(listOf(Color.White.copy(alpha = 0.06f), Color.White.copy(alpha = 0.03f)))
            )
            .border(1.dp, if (selected) AccentSoft.copy(alpha = 0.55f) else Line, shape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) Color.White else Muted,
        )
    }
}

@Composable
private fun StatTile(
    icon: ImageVector,
    tint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .glass(RoundedCornerShape(22.dp))
            .padding(horizontal = 10.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tint.copy(alpha = 0.13f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.height(9.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = Ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Muted,
            maxLines = 2,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun InsightTile(
    icon: ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.075f), Color.White.copy(alpha = 0.025f))))
            .border(1.dp, com.vibecomics.app.ui.theme.LineStrong.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = AccentSoft, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Muted,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun BadgeCard(badge: BadgeProgress, modifier: Modifier = Modifier) {
    val unlocked = badge.unlocked
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (unlocked) Accent.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.03f))
            .border(1.dp, if (unlocked) Accent.copy(alpha = 0.35f) else Line, RoundedCornerShape(18.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (unlocked) Accent.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.04f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = badgeIcon(badge.id),
                contentDescription = null,
                tint = if (unlocked) AccentSoft else Muted.copy(alpha = 0.7f),
                modifier = Modifier.size(19.dp),
            )
        }
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = t(badge.title),
                style = MaterialTheme.typography.labelMedium,
                color = if (unlocked) Ink else Ink.copy(alpha = 0.65f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            if (unlocked) {
                Text(t(Str.badgeUnlocked), style = MaterialTheme.typography.labelSmall, color = AccentSoft, maxLines = 1)
            } else {
                Text(
                    text = t(badge.desc),
                    style = MaterialTheme.typography.labelSmall,
                    color = Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { badge.fraction },
                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(50)),
                    color = Accent.copy(alpha = 0.75f),
                    trackColor = Color.White.copy(alpha = 0.08f),
                )
            }
        }
    }
}

@Composable
private fun TopComicRow(entry: ComicEntry, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressable(onClick = onClick, scaleDown = 0.98f)
            .glass(RoundedCornerShape(22.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CoverThumb(
            path = entry.path,
            kind = entry.kind,
            modifier = Modifier.width(46.dp).height(62.dp),
            corner = 12.dp,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleSmall,
                color = Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = pagesLabel(entry.page, entry.totalPages),
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
            )
            Spacer(Modifier.height(7.dp))
            LinearProgressIndicator(
                progress = { entry.progress },
                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(50)),
                color = Accent,
                trackColor = Color.White.copy(alpha = 0.10f),
            )
        }
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(50))
                .background(Surface2),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "${(entry.progress * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = AccentSoft,
            )
        }
    }
}
