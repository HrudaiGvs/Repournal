package com.liftbook.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liftbook.app.data.ExerciseLibrary
import com.liftbook.app.data.Report
import com.liftbook.app.data.buildReport
import com.liftbook.app.data.dayLabel
import com.liftbook.app.data.fmtPct
import com.liftbook.app.data.fmtW
import com.liftbook.app.data.pctChange
import com.liftbook.app.data.setTextLong
import com.liftbook.app.ui.AppViewModel
import com.liftbook.app.ui.components.Aurora
import com.liftbook.app.ui.components.Card
import com.liftbook.app.ui.components.ChangeBadge
import com.liftbook.app.ui.components.Heatmap
import com.liftbook.app.ui.components.Motion
import com.liftbook.app.ui.components.SectionLabel
import com.liftbook.app.ui.components.enter
import com.liftbook.app.ui.theme.Positive
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

/** Monthly report ([yearly] = false) or Year in review. Arrows step through earlier periods. */
@Composable
fun ReportScreen(vm: AppViewModel, yearly: Boolean, onBack: () -> Unit, onOpenExercise: (String) -> Unit) {
    val loaded by vm.sets.collectAsStateWithLifecycle()
    val sets = loaded.orEmpty()
    val now = LocalDate.now()
    val current = if (yearly) now.withDayOfYear(1) else now.withDayOfMonth(1)
    var anchor by rememberSaveable { mutableLongStateOf(current.toEpochDay()) }
    val start = LocalDate.ofEpochDay(anchor)
    val end = if (yearly) start.plusYears(1) else start.plusMonths(1)
    val report = remember(sets, anchor) { buildReport(sets, start, end) }
    val firstDay = sets.minOfOrNull { it.epochDay }
    val canBack = firstDay != null && start.toEpochDay() > firstDay
    val canFwd = start < current

    Box(Modifier.fillMaxSize()) {
        Aurora(Modifier.fillMaxWidth().height(360.dp))
        LazyColumn(
            Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 0.dp)) {
                    IconButton(onClick = onBack, modifier = Modifier.padding(start = 0.dp)) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                    Text(if (yearly) "Year in review" else "Monthly report", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        AnimatedContent(
                            start,
                            transitionSpec = {
                                val dir = if (targetState > initialState) 1 else -1
                                (slideInHorizontally(tween(Motion.PUSH, easing = Motion.Emphasized)) { it / 3 * dir } + fadeIn(tween(Motion.FADE))) togetherWith
                                    (slideOutHorizontally(tween(Motion.PUSH, easing = Motion.Emphasized)) { -it / 3 * dir } + fadeOut(tween(120)))
                            },
                            label = "period",
                        ) { d ->
                            Column {
                                if (!yearly) Text(d.year.toString(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Text(
                                    if (yearly) d.year.toString() else d.month.getDisplayName(TextStyle.FULL_STANDALONE, Locale.getDefault()),
                                    style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                    IconButton(onClick = { anchor = (if (yearly) start.minusYears(1) else start.minusMonths(1)).toEpochDay() }, enabled = canBack) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Previous")
                    }
                    IconButton(onClick = { anchor = (if (yearly) start.plusYears(1) else start.plusMonths(1)).toEpochDay() }, enabled = canFwd) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next")
                    }
                }
            }

            if (loaded != null && report.isEmpty) {
                item {
                    Card { Text("No workouts logged in this ${if (yearly) "year" else "month"}", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                return@LazyColumn
            }

            item(key = "hero-$anchor") { Hero(report, yearly, Modifier.enter()) }
            item(key = "cal-$anchor") {
                Card(Modifier.enter(80)) {
                    Column {
                        SectionLabel(if (yearly) "Every workout" else "Training days")
                        Spacer(Modifier.height(14.dp))
                        if (yearly) YearChart(report) else MonthGrid(report)
                    }
                }
            }
            if (report.prCount > 0) item(key = "pr-$anchor") { PrCard(report, onOpenExercise, Modifier.enter(140)) }
            item(key = "top-$anchor") { TopCard(report, onOpenExercise, Modifier.enter(200)) }
            if (report.muscles.isNotEmpty()) item(key = "mus-$anchor") { MuscleCard(report, Modifier.enter(260)) }
            item(key = "hi-$anchor") { Highlights(report, yearly, Modifier.enter(320)) }
            item { Spacer(Modifier.navigationBarsPadding()) }
        }
    }
}

@Composable
private fun CountUp(target: Int, style: androidx.compose.ui.text.TextStyle, modifier: Modifier = Modifier) {
    val a = remember { Animatable(0f) }
    LaunchedEffect(target) { a.snapTo(0f); a.animateTo(target.toFloat(), tween(900, easing = Motion.Emphasized)) }
    Text(a.value.roundToInt().toString(), style = style, fontWeight = FontWeight.Bold, modifier = modifier)
}

private fun kg(v: Double) = if (v >= 1000) String.format(Locale.US, "%.1fk kg", v / 1000) else "${v.roundToInt()} kg"

@Composable
private fun Hero(r: Report, yearly: Boolean, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    Card(modifier) {
        Column {
            Row(verticalAlignment = Alignment.Bottom) {
                CountUp(r.workouts, MaterialTheme.typography.displayLarge)
                Spacer(Modifier.width(10.dp))
                Text(if (r.workouts == 1) "workout" else "workouts", style = MaterialTheme.typography.titleMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(bottom = 10.dp))
                Spacer(Modifier.weight(1f))
                ChangeBadge(pctChange(r.workouts.toDouble(), r.prevWorkouts.toDouble()), Modifier.padding(bottom = 12.dp))
            }
            Text(
                "vs ${r.prevWorkouts} " + when {
                    !r.partial -> "the ${if (yearly) "year" else "month"} before"
                    else -> "by this point last ${if (yearly) "year" else "month"}"
                },
                style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
            )
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MiniStat("Sets", r.sets.toString(), pctChange(r.sets.toDouble(), r.prevSets.toDouble()), Modifier.weight(1f))
                MiniStat("Volume", kg(r.volume), pctChange(r.volume, r.prevVolume), Modifier.weight(1f))
                MiniStat("Reps", "%,d".format(Locale.getDefault(), r.reps), null, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, change: Double?, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(cs.onSurface.copy(alpha = 0.05f)).padding(12.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text(
            change?.let { fmtPct(it) } ?: " ", style = MaterialTheme.typography.labelSmall,
            color = when { change == null -> cs.onSurfaceVariant; change > 0.5 -> Positive; change < -0.5 -> cs.onSurfaceVariant; else -> cs.onSurfaceVariant },
        )
    }
}

/** Mon–Sun calendar of the month; trained days are filled. */
@Composable
private fun MonthGrid(r: Report) {
    val cs = MaterialTheme.colorScheme
    val first = r.start
    val lead = first.dayOfWeek.value - 1
    val days = first.lengthOfMonth()
    val today = LocalDate.now().toEpochDay()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row {
            DayOfWeek.entries.forEach {
                Text(
                    it.getDisplayName(TextStyle.NARROW, Locale.getDefault()), style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
        val cells = lead + days
        for (row in 0 until (cells + 6) / 7) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (col in 0 until 7) {
                    val i = row * 7 + col - lead
                    Box(Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                        if (i in 0 until days) {
                            val d = first.plusDays(i.toLong()).toEpochDay()
                            val trained = (r.perDay[d] ?: 0) > 0
                            Box(
                                Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))
                                    .background(if (trained) cs.primary else cs.onSurface.copy(alpha = if (d > today) 0.02f else 0.05f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "${i + 1}", style = MaterialTheme.typography.labelMedium,
                                    color = if (trained) cs.onPrimary else if (d > today) cs.onSurfaceVariant.copy(alpha = 0.4f) else cs.onSurfaceVariant,
                                    fontWeight = if (trained) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Workouts per month as bars, then a full-year heatmap. */
@Composable
private fun YearChart(r: Report) {
    val cs = MaterialTheme.colorScheme
    val max = (r.workoutsByMonth.maxOrNull() ?: 0).coerceAtLeast(1)
    val grow = remember { Animatable(0f) }
    LaunchedEffect(r.start) { grow.snapTo(0f); grow.animateTo(1f, tween(900, easing = Motion.Emphasized)) }
    val accent = cs.primary
    val track = cs.onSurface.copy(alpha = 0.06f)
    Canvas(Modifier.fillMaxWidth().height(120.dp)) {
        val n = 12
        val pitch = size.width / n
        val w = pitch * 0.62f
        r.workoutsByMonth.forEachIndexed { i, v ->
            val x = i * pitch + (pitch - w) / 2
            drawRoundRect(track, Offset(x, 0f), Size(w, size.height), CornerRadius(w / 3))
            val h = size.height * v / max * grow.value
            if (v > 0) drawRoundRect(accent, Offset(x, size.height - h), Size(w, h), CornerRadius(w / 3))
        }
    }
    Row(Modifier.padding(top = 6.dp)) {
        (1..12).forEach { m ->
            Text(
                java.time.Month.of(m).getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant,
                modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
    Spacer(Modifier.height(16.dp))
    val firstMonday = r.start.with(DayOfWeek.MONDAY).toEpochDay()
    val weeks = ((r.end.toEpochDay() - firstMonday + 6) / 7).toInt()
    Heatmap(r.perDay, firstMonday, weeks, minOf(LocalDate.now().toEpochDay(), r.end.toEpochDay() - 1))
}

@Composable
private fun PrCard(r: Report, onOpen: (String) -> Unit, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    Card(modifier) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.EmojiEvents, null, tint = cs.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                SectionLabel("Personal records", Modifier.weight(1f))
                Text("${r.prCount}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = cs.primary)
            }
            Spacer(Modifier.height(10.dp))
            r.prs.take(6).forEach { pr ->
                val ex = ExerciseLibrary.get(pr.exerciseId) ?: return@forEach
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .clickable { onOpen(pr.exerciseId) }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(ex.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${setTextLong(pr.set, ex.type)} · ${dayLabel(pr.day)}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                    Text(fmtPct(pr.gainPct), style = MaterialTheme.typography.labelLarge, color = Positive)
                }
            }
        }
    }
}

@Composable
private fun TopCard(r: Report, onOpen: (String) -> Unit, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    val top = r.topExercises.take(5)
    if (top.isEmpty()) return
    val max = top.first().second.toFloat()
    Card(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel("Most trained")
            top.forEach { (id, n) ->
                val ex = ExerciseLibrary.get(id)!!
                Column(Modifier.clickable { onOpen(id) }) {
                    Row {
                        Text(ex.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("$n sets", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(5.dp))
                    Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)).background(cs.onSurface.copy(alpha = 0.06f))) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(n / max).clip(RoundedCornerShape(50)).background(cs.primary))
                    }
                }
            }
        }
    }
}

@Composable
private fun MuscleCard(r: Report, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    val top = r.muscles.take(6)
    val max = top.first().second
    Card(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("Sets per muscle")
            top.forEach { (m, v) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(m.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(100.dp))
                    Box(Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(50)).background(cs.onSurface.copy(alpha = 0.06f))) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth((v / max).toFloat()).clip(RoundedCornerShape(50)).background(cs.onSurface.copy(alpha = 0.7f)))
                    }
                    Text(fmtW((v * 2).roundToInt() / 2.0), style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant, modifier = Modifier.width(44.dp).padding(start = 10.dp))
                }
            }
        }
    }
}

@Composable
private fun Highlights(r: Report, yearly: Boolean, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    val rows = buildList {
        r.biggestDay?.let { (d, v) -> add("Biggest session" to "${kg(v)} · ${dayLabel(d)}") }
        r.favoriteWeekday?.let { add("Favourite day" to it.getDisplayName(TextStyle.FULL, Locale.getDefault()) + "s") }
        if (r.bestWeekStreak > 1) add("Longest streak" to "${r.bestWeekStreak} weeks in a row")
        if (r.workouts > 0) add("Average workout" to "${(r.sets.toFloat() / r.workouts).roundToInt()} sets")
    }
    if (rows.isEmpty()) return
    Card(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel("Highlights")
            rows.forEach { (k, v) ->
                Row {
                    Text(k, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
                    Text(v, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}
