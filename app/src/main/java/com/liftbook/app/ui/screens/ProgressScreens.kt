package com.liftbook.app.ui.screens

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liftbook.app.data.ExerciseLibrary
import com.liftbook.app.data.Metric
import com.liftbook.app.data.Muscle
import com.liftbook.app.data.Session
import com.liftbook.app.data.SetEntry
import com.liftbook.app.data.dayLabel
import com.liftbook.app.data.fmtPct
import com.liftbook.app.data.fmtW
import com.liftbook.app.data.formatMetric
import com.liftbook.app.data.metricsFor
import com.liftbook.app.data.pctChange
import com.liftbook.app.data.sessionsFor
import com.liftbook.app.data.setsText
import com.liftbook.app.data.value
import com.liftbook.app.data.volumeOf
import com.liftbook.app.ui.AppViewModel
import com.liftbook.app.ui.components.BodyMap
import com.liftbook.app.ui.components.Card
import com.liftbook.app.ui.components.ChangeBadge
import com.liftbook.app.ui.components.Heatmap
import com.liftbook.app.ui.components.LineChart
import com.liftbook.app.ui.components.MiniBody
import com.liftbook.app.ui.components.SectionLabel
import com.liftbook.app.ui.components.Sparkline
import com.liftbook.app.ui.components.StatBlock
import com.liftbook.app.ui.theme.Negative
import com.liftbook.app.ui.theme.Positive
import androidx.compose.runtime.mutableIntStateOf
import com.liftbook.app.data.Region
import com.liftbook.app.data.region
import com.liftbook.app.data.weeklyMuscleSets
import com.liftbook.app.data.TARGETED_MUSCLES
import com.liftbook.app.data.WEEKLY_SET_RANGE
import com.liftbook.app.data.setScore
import com.liftbook.app.data.strength
import com.liftbook.app.data.setTextLong
import com.liftbook.app.ui.theme.Amber
import com.liftbook.app.data.ProgressSummary
import com.liftbook.app.data.TREND_MIN_SESSIONS
import com.liftbook.app.data.buildSummary
import com.liftbook.app.data.dayTiny
import com.liftbook.app.data.fmtVolume
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.roundToInt

private const val HEATMAP_WEEKS = 17

@Composable
fun ProgressScreen(vm: AppViewModel, onOpenExercise: (String) -> Unit, onReport: (Boolean) -> Unit) {
    val loaded by vm.sets.collectAsStateWithLifecycle()
    val sets = loaded.orEmpty()
    val today = LocalDate.now()
    val todayE = today.toEpochDay()
    val weekStart = today.with(DayOfWeek.MONDAY).toEpochDay()

    val perDay = remember(sets) { sets.groupingBy { it.epochDay }.eachCount() }
    val streak = remember(sets) { weekStreak(sets.map { it.epochDay }.toSet(), weekStart) }
    var avgWeeks by rememberSaveable { mutableIntStateOf(1) }
    val weekly = remember(sets, avgWeeks, todayE) { weeklyMuscleSets(sets, avgWeeks, todayE) }
    // Exercises grouped by body area (in a fixed order), most recently trained first inside each group.
    val byRegion = remember(sets) {
        sets.groupBy { it.exerciseId }.mapNotNull { (id, s) -> ExerciseLibrary.get(id)?.let { it to s.maxOf { x -> x.createdAt } } }
            .sortedByDescending { it.second }.map { it.first }
            .groupBy { it.category.region }.toSortedMap(compareBy { it.ordinal })
    }
    var filter by rememberSaveable { mutableStateOf<Region?>(null) }
    val summary = remember(sets, todayE) { buildSummary(sets, todayE) }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { Text("Progress", style = MaterialTheme.typography.headlineLarge) }

        if (loaded != null && sets.isEmpty()) {
            item {
                Card {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Insights, null, tint = MaterialTheme.colorScheme.primary)
                        Text("Nothing to compare yet", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
            return@LazyColumn
        }

        summary?.let { s -> item(key = "summary") { SummaryCard(s, onOpenExercise) } }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ReportTile(
                    today.month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.getDefault()), "Monthly report",
                    Icons.Rounded.CalendarMonth, Modifier.weight(1f),
                ) { onReport(false) }
                ReportTile("${today.year}", "Year in review", Icons.Rounded.AutoAwesome, Modifier.weight(1f)) { onReport(true) }
            }
        }

        item {
            Card {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SectionLabel("Consistency", Modifier.weight(1f))
                        Text(
                            if (streak > 0) "$streak-week streak" else "Start a streak this week",
                            style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Heatmap(perDay, weekStart - (HEATMAP_WEEKS - 1) * 7L, HEATMAP_WEEKS, todayE)
                    Spacer(Modifier.height(8.dp))
                    val last30 = perDay.keys.count { it > todayE - 30 }
                    Text(
                        "$last30 workout${if (last30 == 1) "" else "s"} in the last 30 days",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item { WeeklySetsCard(weekly, avgWeeks) { avgWeeks = it } }

        if (byRegion.isNotEmpty()) {
            item {
                Column(Modifier.padding(start = 4.dp, top = 6.dp)) {
                    SectionLabel("Exercises")
                    Text(
                        "% is the change in strength since your first session, from all working sets",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { Chip("All", filter == null) { filter = null } }
                    items(byRegion.keys.toList()) { r ->
                        Chip("${r.label} ${byRegion.getValue(r).size}", filter == r) { filter = if (filter == r) null else r }
                    }
                }
            }
            byRegion.filterKeys { filter == null || it == filter }.forEach { (region, exs) ->
                if (filter == null) item(key = "h-${region.name}") {
                    Text(
                        region.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 4.dp, top = 6.dp),
                    )
                }
                items(exs, key = { it.id }) { ex ->
                    val sessions = remember(sets, ex.id) { sets.sessionsFor(ex.id) }
                    ExerciseRow(ex, sessions) { onOpenExercise(ex.id) }
                }
            }
        }
    }
}

/** All-time progress in one card: headline strength change, totals, biggest gains, and what needs attention. */
@Composable
private fun SummaryCard(s: ProgressSummary, onOpenExercise: (String) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Card {
        Column {
            SectionLabel("Your progress so far")
            Spacer(Modifier.height(6.dp))
            val pct = s.strengthPct
            if (pct != null) {
                Text(
                    if (pct >= 0.5) "${fmtPct(pct)} stronger" else if (pct <= -0.5) "${fmtPct(pct)} strength" else "Strength holding steady",
                    style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
                    color = if (pct >= 0.5) Positive else if (pct <= -0.5) Negative else cs.onSurface,
                )
                Text(
                    "Typical change in estimated 1RM across ${s.liftsCompared} lift${if (s.liftsCompared == 1) "" else "s"} since ${dayTiny(s.firstDay)}",
                    style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
                )
            } else {
                Text("Building your baseline", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    "Log each lift $TREND_MIN_SESSIONS times to see your strength trend",
                    style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(16.dp))
            Row {
                SummaryStat("Workouts", "${s.workouts}", "${fmtW((s.perWeek * 10).roundToInt() / 10.0)} / week", Modifier.weight(1f))
                SummaryStat("Lifted", fmtVolume(s.volume), "${s.sets} sets", Modifier.weight(1f))
                SummaryStat("PRs", "${s.prCount}", "in ${s.weeks} week${if (s.weeks == 1) "" else "s"}", Modifier.weight(1f))
            }

            if (s.workoutsChange != null || s.volumeChange != null) {
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Last 4 weeks", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                    Text("workouts", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    ChangeBadge(s.workoutsChange ?: 0.0)
                    Text("volume", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp))
                    ChangeBadge(s.volumeChange ?: 0.0)
                }
            }

            if (s.topGains.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                SectionLabel("Biggest gains")
                s.topGains.forEach { g ->
                    val ex = ExerciseLibrary.get(g.exerciseId) ?: return@forEach
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onOpenExercise(g.exerciseId) }.padding(vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(ex.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${fmtW(g.from.roundToInt().toDouble())} → ${fmtW(g.to.roundToInt().toDouble())} kg est. 1RM",
                                style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
                            )
                        }
                        ChangeBadge(g.pct)
                    }
                }
            }

            val notes = buildList {
                s.stalled.mapNotNull { ExerciseLibrary.get(it)?.name }.takeIf { it.isNotEmpty() }?.let {
                    add("No new best in the last 3 sessions: ${it.joinToString(", ")}. Try adding a rep or a small jump in weight.")
                }
                if (s.lowMuscles.isNotEmpty()) {
                    add("Under 10 sets a week: " + s.lowMuscles.joinToString(", ") { (m, v) -> "${m.label} (${fmtW((v * 2).roundToInt() / 2.0)})" } + ".")
                }
                if (s.workoutsChange != null && s.workoutsChange <= -25) add("You've trained less over the last 4 weeks than the 4 before.")
            }
            if (notes.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                SectionLabel("Needs attention")
                notes.forEach { n ->
                    Row(Modifier.padding(top = 8.dp)) {
                        Box(Modifier.padding(top = 6.dp).size(7.dp).clip(RoundedCornerShape(50)).background(Amber))
                        Spacer(Modifier.width(10.dp))
                        Text(n, style = MaterialTheme.typography.bodySmall, color = cs.onSurface)
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStat(label: String, value: String, sub: String, modifier: Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

/** One exercise: its best set last time, a trend line, and the change in strength since the first session. */
@Composable
private fun ExerciseRow(ex: com.liftbook.app.data.Exercise, sessions: List<Session>, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val last = sessions.last()
    val top = last.sets.maxBy { setScore(it, ex.type) }
    val change = if (sessions.size > 1) pctChange(last.strength(ex.type), sessions.first().strength(ex.type)) else null
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(cs.surfaceContainer)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MiniBody(ex.intensity)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(ex.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${setTextLong(top, ex.type)} · ${dayLabel(last.day)}",
                style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            if (sessions.size > 1) Sparkline(sessions.takeLast(12).map { it.strength(ex.type) }, Modifier.width(64.dp).height(26.dp))
            Text(
                if (change == null) "1st session" else fmtPct(change),
                style = MaterialTheme.typography.labelMedium,
                color = when {
                    change == null -> cs.onSurfaceVariant
                    change > 0.5 -> Positive
                    change < -0.5 -> Negative
                    else -> cs.onSurfaceVariant
                },
            )
        }
    }
}

/**
 * Hard sets per muscle per week, against the 10–20 sets most research links to growth.
 * Direct sets count 1, sets where the muscle assists count ½ (see [com.liftbook.app.data.setCredit]).
 */
@Composable
private fun WeeklySetsCard(weekly: Map<Muscle, Double>, avgWeeks: Int, onWeeks: (Int) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Card {
        Column {
            SectionLabel("Sets per muscle each week")
            Spacer(Modifier.height(8.dp))
            Row {
                Chip("Last 7 days", avgWeeks == 1) { onWeeks(1) }
                Spacer(Modifier.width(8.dp))
                Chip("4-week average", avgWeeks == 4) { onWeeks(4) }
            }
            if (weekly.isEmpty()) {
                Text(
                    if (avgWeeks == 1) "No sets in the last 7 days" else "No sets in the last 4 weeks",
                    style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp),
                )
                return@Column
            }
            Spacer(Modifier.height(8.dp))
            BodyMap(
                weekly.mapValues { (it.value / WEEKLY_SET_RANGE.endInclusive).coerceIn(0.0, 1.0).toFloat() },
                Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            )
            Spacer(Modifier.height(6.dp))
            Region.entries.forEach { region ->
                val rows = region.muscles.filter { it in TARGETED_MUSCLES || (weekly[it] ?: 0.0) >= 0.5 }
                if (rows.isEmpty()) return@forEach
                Text(
                    region.label, style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(top = 10.dp, bottom = 2.dp),
                )
                rows.forEach { m -> MuscleSetsRow(m, weekly[m] ?: 0.0, m in TARGETED_MUSCLES) }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(9.dp).clip(RoundedCornerShape(50)).background(Positive))
                Text(
                    "  10–20 sets a week: the range most studies link to growth",
                    style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
                )
            }
            Text(
                "A set counts 1 for the muscle it targets and ½ for muscles that assist (bench: chest 1, triceps ½, front delts ½).",
                style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun MuscleSetsRow(m: Muscle, v: Double, targeted: Boolean) {
    val cs = MaterialTheme.colorScheme
    val scale = 24.0 // the bar spans 0–24 sets
    val lo = WEEKLY_SET_RANGE.start
    val hi = WEEKLY_SET_RANGE.endInclusive
    val color = when {
        !targeted -> cs.onSurface.copy(alpha = 0.45f)
        v in WEEKLY_SET_RANGE -> Positive
        else -> Amber
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            m.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(96.dp),
            color = if (targeted) cs.onSurface else cs.onSurfaceVariant,
        )
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.weight(1f).height(8.dp)) {
            val w = maxWidth
            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(50)).background(cs.onSurface.copy(alpha = 0.07f)))
            if (targeted) Box(
                Modifier.padding(start = w * (lo / scale).toFloat()).width(w * ((hi - lo) / scale).toFloat()).fillMaxHeight()
                    .background(Positive.copy(alpha = 0.18f)),
            )
            Box(
                Modifier.fillMaxHeight().width(w * (v / scale).coerceIn(0.0, 1.0).toFloat())
                    .clip(RoundedCornerShape(50)).background(color),
            )
        }
        Text(
            fmtW((v * 2).roundToInt() / 2.0), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold,
            color = if (targeted) cs.onSurface else cs.onSurfaceVariant,
            modifier = Modifier.width(44.dp).padding(start = 10.dp),
        )
    }
}

/** Consecutive weeks (ending this week, or last week if this week is still empty) with at least one workout. */
private fun weekStreak(days: Set<Long>, weekStart: Long): Int {
    fun active(ws: Long) = (0 until 7).any { (ws + it) in days }
    var ws = if (active(weekStart)) weekStart else weekStart - 7
    var n = 0
    while (active(ws)) { n++; ws -= 7 }
    return n
}

private enum class Range(val label: String, val days: Long?) { M1("1M", 30), M3("3M", 90), Y1("1Y", 365), ALL("All", null) }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseProgressScreen(vm: AppViewModel, exerciseId: String, onBack: () -> Unit, onInfo: () -> Unit) {
    val ex = remember(exerciseId) { ExerciseLibrary.get(exerciseId) } ?: return
    val loaded by vm.sets.collectAsStateWithLifecycle()
    val all = remember(loaded) { loaded.orEmpty().sessionsFor(exerciseId) }
    val metrics = metricsFor(ex.type)
    var metric by rememberSaveable { mutableStateOf(metrics.first()) }
    var range by rememberSaveable { mutableStateOf(Range.ALL) }
    val todayE = LocalDate.now().toEpochDay()
    val sessions = remember(all, range) { range.days?.let { d -> all.filter { it.day > todayE - d } } ?: all }
    val cs = MaterialTheme.colorScheme

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(ex.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") } },
                actions = { IconButton(onClick = onInfo) { Icon(Icons.Rounded.Info, "Form & muscles") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = cs.surface),
            )
        },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (all.isEmpty()) {
                item { Text("No sessions yet", color = cs.onSurfaceVariant, modifier = Modifier.padding(8.dp)) }
                return@LazyColumn
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(metrics) { m -> Chip(m.label, metric == m) { metric = m } }
                }
            }
            item {
                val latest = all.last()
                val prev = all.getOrNull(all.size - 2)
                Card {
                    Column {
                        SectionLabel("Latest ${metric.label.lowercase()} · ${dayLabel(latest.day)}")
                        Spacer(Modifier.height(4.dp))
                        Text(formatMetric(metric, latest.value(metric)), style = MaterialTheme.typography.displaySmall)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (prev != null) {
                                CompareLabel("vs last session", pctChange(latest.value(metric), prev.value(metric)))
                                CompareLabel("since first", pctChange(latest.value(metric), all.first().value(metric)))
                            } else {
                                Text("—", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                        LineChart(
                            sessions.map { it.day to it.value(metric) },
                            format = { formatMetric(metric, it) },
                            modifier = Modifier.fillMaxWidth().height(220.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Range.entries.forEach { r -> Chip(r.label, range == r) { range = r } }
                        }
                    }
                }
            }
            item {
                Records(all, metric)
            }
            if (all.size >= 2) {
                item { SideBySide(all[all.size - 2], all.last(), ex.type) }
            }
            item { SectionLabel("History", Modifier.padding(start = 4.dp, top = 6.dp)) }
            items(all.reversed(), key = { it.day }) { s ->
                val idx = all.indexOf(s)
                val before = all.getOrNull(idx - 1)
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(cs.surfaceContainer).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    com.liftbook.app.ui.components.DateBadge(s.day, size = 42.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(setsText(s.sets, ex.type), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(formatMetric(metric, s.value(metric)), style = MaterialTheme.typography.labelLarge)
                        if (before != null) ChangeBadge(pctChange(s.value(metric), before.value(metric)) ?: 0.0, Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected, onClick = onClick, label = { Text(label) }, shape = RoundedCornerShape(50),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
        ),
    )
}

@Composable
private fun CompareLabel(label: String, change: Double?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        ChangeBadge(change ?: 0.0)
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Records(all: List<Session>, metric: Metric) {
    val best = all.maxBy { it.value(metric) }
    val first = all.first()
    Card {
        Row {
            Column(Modifier.weight(1f)) {
                SectionLabel("Best")
                Text(formatMetric(metric, best.value(metric)), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(dayLabel(best.day), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(Modifier.weight(1f)) {
                SectionLabel("First")
                Text(formatMetric(metric, first.value(metric)), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(dayLabel(first.day), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(Modifier.weight(0.7f)) {
                SectionLabel("Sessions")
                Text("${all.size}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SideBySide(a: Session, b: Session, type: com.liftbook.app.data.TrackType) {
    Card {
        Column {
            SectionLabel("Last two sessions")
            Spacer(Modifier.height(10.dp))
            Row {
                listOf(a, b).forEachIndexed { i, s ->
                    Column(Modifier.weight(1f).padding(end = if (i == 0) 12.dp else 0.dp)) {
                        Text(dayLabel(s.day), style = MaterialTheme.typography.labelLarge, color = if (i == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        s.sets.forEachIndexed { j, set ->
                            Text("${j + 1}.  ${com.liftbook.app.data.setTextLong(set, type)}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportTile(title: String, sub: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Card(modifier, onClick = onClick) {
        Column {
            Icon(icon, null, tint = cs.primary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(18.dp))
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
    }
}
