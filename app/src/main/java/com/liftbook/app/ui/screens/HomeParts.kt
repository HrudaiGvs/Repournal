package com.liftbook.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liftbook.app.data.Exercise
import com.liftbook.app.data.PlanItem
import com.liftbook.app.data.Routine
import com.liftbook.app.data.RoutineDay
import com.liftbook.app.data.RoutineWithDays
import com.liftbook.app.data.Session
import com.liftbook.app.data.SetEntry
import com.liftbook.app.data.exerciseList
import com.liftbook.app.data.fmtPct
import com.liftbook.app.data.label
import com.liftbook.app.data.metBy
import com.liftbook.app.data.metricsFor
import com.liftbook.app.data.nextGoal
import com.liftbook.app.data.pctChange
import com.liftbook.app.data.planItems
import com.liftbook.app.data.position
import com.liftbook.app.data.restDaySet
import com.liftbook.app.data.setsText
import com.liftbook.app.data.value
import com.liftbook.app.data.strength
import com.liftbook.app.data.volumeOf
import com.liftbook.app.ui.components.ChangeBadge
import com.liftbook.app.ui.components.GlassEdge
import com.liftbook.app.ui.components.MiniBody
import com.liftbook.app.ui.components.Motion
import com.liftbook.app.ui.components.SectionLabel
import com.liftbook.app.ui.components.pressScale
import com.liftbook.app.ui.theme.Coral
import com.liftbook.app.ui.theme.Lime
import com.liftbook.app.ui.theme.Positive
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

// ───────────────────────────── shared tile ─────────────────────────────

private val TileShape = RoundedCornerShape(26.dp)

/** Bento tile: rounded glass surface, optional press. */
@Composable
internal fun Tile(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, padding: Dp = 16.dp, content: @Composable BoxScope.() -> Unit) {
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Box(
        modifier
            .then(if (onClick != null) Modifier.pressScale(interaction) else Modifier)
            .clip(TileShape).background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, GlassEdge, TileShape)
            .then(if (onClick != null) Modifier.clickable(interaction, androidx.compose.foundation.LocalIndication.current, onClick = onClick) else Modifier)
            .padding(padding),
        content = content,
    )
}

@Composable
private fun RoundIcon(icon: ImageVector, desc: String, onClick: () -> Unit) {
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Box(
        Modifier.pressScale(interaction, 0.9f).size(42.dp).clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainer).border(1.dp, GlassEdge, CircleShape)
            .clickable(interaction, androidx.compose.foundation.LocalIndication.current, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, desc, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp)) }
}

// ───────────────────────────── header + week strip ─────────────────────────────

private fun headerDate() = DateTimeFormatter.ofPattern("EEEE · d MMMM", Locale.getDefault())

@Composable
internal fun HomeHeader(day: Long, today: Long, onCalendar: () -> Unit, onToday: () -> Unit, onSettings: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val date = LocalDate.ofEpochDay(day)
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(date.format(headerDate()).uppercase(), style = MaterialTheme.typography.labelMedium, color = cs.primary, letterSpacing = MaterialTheme.typography.labelMedium.letterSpacing)
            Text(
                when (day) { today -> "Today"; today - 1 -> "Yesterday"; else -> date.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())) },
                style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold,
            )
        }
        if (day != today) {
            Text(
                "Today", style = MaterialTheme.typography.labelLarge, color = cs.onPrimary,
                modifier = Modifier.padding(end = 8.dp).clip(RoundedCornerShape(50)).background(cs.primary)
                    .clickable(onClick = onToday).padding(horizontal = 14.dp, vertical = 9.dp),
            )
        }
        RoundIcon(Icons.Rounded.CalendarMonth, "Calendar", onCalendar)
        Spacer(Modifier.width(8.dp))
        RoundIcon(Icons.Rounded.Settings, "Settings", onSettings)
    }
}

/** Mon–Sun strip; swipe sideways for the previous/next week. Trained days get a dot, rest weekdays are dimmed. */
@Composable
internal fun WeekStrip(day: Long, today: Long, workoutDays: Set<Long>, restWeekdays: Set<Int>, onSelect: (Long) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val monday = LocalDate.ofEpochDay(day).with(DayOfWeek.MONDAY).toEpochDay()
    var drag by remember { mutableStateOf(0f) }
    // In right-to-left layouts the strip is mirrored, so the swipe direction flips too.
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    Row(
        Modifier.fillMaxWidth().pointerInput(day) {
            detectHorizontalDragGestures(
                onDragStart = { drag = 0f },
                onDragEnd = {
                    when {
                        drag > 90f -> onSelect(day - 7)
                        drag < -90f -> onSelect(minOf(day + 7, today))
                    }
                },
                onHorizontalDrag = { c, dx -> c.consume(); drag += if (rtl) -dx else dx },
            )
        },
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        for (i in 0 until 7) {
            val d = monday + i
            val date = LocalDate.ofEpochDay(d)
            val selected = d == day
            val future = d > today
            val trained = d in workoutDays
            val rest = date.dayOfWeek.value in restWeekdays
            val bg by animateColorAsState(if (selected) cs.primary else Color.Transparent, tween(260, easing = Motion.Emphasized), label = "day")
            Column(
                Modifier.width(44.dp).clip(RoundedCornerShape(16.dp)).background(bg)
                    .clickable(enabled = !future) { onSelect(d) }.padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                    style = MaterialTheme.typography.labelSmall, fontSize = com.liftbook.app.ui.components.cappedSp(11f), maxLines = 1,
                    color = when { selected -> cs.onPrimary.copy(alpha = 0.8f); else -> cs.onSurfaceVariant.copy(alpha = if (future) 0.4f else 1f) },
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "${date.dayOfMonth}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                    fontSize = com.liftbook.app.ui.components.cappedSp(16f), maxLines = 1, softWrap = false,
                    color = when {
                        selected -> cs.onPrimary
                        future -> cs.onSurface.copy(alpha = 0.28f)
                        rest && !trained -> cs.onSurface.copy(alpha = 0.5f)
                        else -> cs.onSurface
                    },
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier.size(5.dp).clip(CircleShape).background(
                        when {
                            trained -> if (selected) cs.onPrimary else cs.primary
                            d == today && !selected -> cs.onSurfaceVariant
                            else -> Color.Transparent
                        }
                    )
                )
            }
        }
    }
}

// ───────────────────────────── bento ─────────────────────────────

private class WeekStats(val workouts: Int, val volume: Double, val prevVolume: Double, val dailyVolume: List<Double>, val streak: Int)

private fun weekStats(sets: List<SetEntry>, day: Long): WeekStats {
    val weekStart = day - (LocalDate.ofEpochDay(day).dayOfWeek.value - 1)
    val cur = sets.filter { it.epochDay in weekStart..day }
    val prev = sets.filter { it.epochDay in (weekStart - 7)..(day - 7) }
    val daily = (0 until 7).map { i -> volumeOf(sets.filter { it.epochDay == weekStart + i }) }
    val days = sets.mapTo(HashSet()) { it.epochDay }
    fun active(ws: Long) = (0 until 7).any { (ws + it) in days }
    var ws = if (active(weekStart)) weekStart else weekStart - 7
    var streak = 0
    while (active(ws)) { streak++; ws -= 7 }
    return WeekStats(cur.map { it.epochDay }.distinct().size, volumeOf(cur), volumeOf(prev), daily, streak)
}

private fun kShort(v: Double) = if (v >= 1000) "${((v / 100).roundToInt() / 10.0).let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() }}k" else "${v.roundToInt()}"

/** Streak and weekly volume tiles, side by side. */
@Composable
internal fun Bento(sets: List<SetEntry>, day: Long, setsToday: Int, targetSets: Int, active: Routine?, rest: Boolean, modifier: Modifier = Modifier) {
    val s = remember(sets, day) { weekStats(sets, day) }
    val planned = active?.let { r -> (7 - r.restDaySet.size).takeIf { r.restDays.isNotBlank() } } ?: 4
    val setGoal = if (targetSets > 0) targetSets else 18
    val volGoal = if (s.prevVolume > 0) s.prevVolume else maxOf(s.volume, 1.0)
    Row(modifier.fillMaxWidth().height(118.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // Streak
            Tile(Modifier.weight(1f).fillMaxHeight()) {
                Column(Modifier.fillMaxSize()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SectionLabel("Streak", Modifier.weight(1f))
                        Icon(Icons.Rounded.LocalFireDepartment, null, tint = if (s.streak > 0) Coral else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.weight(1f))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("${s.streak}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text(
                            if (s.streak == 1) " week" else " weeks", style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 5.dp),
                        )
                    }
                }
            }
            // Weekly volume with daily bars
            Tile(Modifier.weight(1f).fillMaxHeight()) {
                Column(Modifier.fillMaxSize()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SectionLabel("Volume", Modifier.weight(1f))
                        val ch = pctChange(s.volume, s.prevVolume)
                        if (ch != null) Text(
                            fmtPct(ch), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold,
                            color = if (ch > 0.5) Positive else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(kShort(s.volume), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(" kg", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 3.dp))
                        Spacer(Modifier.weight(1f))
                        DayBars(s.dailyVolume, LocalDate.ofEpochDay(day).dayOfWeek.value - 1, Modifier.width(58.dp).height(26.dp))
                    }
                }
            }
    }
}

/** Seven tiny bars (Mon–Sun); today's bar is the accent colour. Grows in once. */
@Composable
private fun DayBars(values: List<Double>, todayIdx: Int, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    val grow = remember { Animatable(0f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, tween(900, delayMillis = 200, easing = Motion.Emphasized)) }
    val max = (values.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
    val track = cs.onSurface.copy(alpha = 0.08f)
    val dim = cs.onSurface.copy(alpha = 0.45f)
    val accent = cs.primary
    Canvas(modifier) {
        val pitch = size.width / 7f
        val w = pitch * 0.56f
        values.forEachIndexed { i, v ->
            val x = i * pitch + (pitch - w) / 2
            drawRoundRect(track, Offset(x, 0f), Size(w, size.height), CornerRadius(w / 2))
            if (v > 0) {
                val h = (size.height * (v / max).toFloat() * grow.value).coerceAtLeast(w)
                drawRoundRect(if (i == todayIdx) accent else dim, Offset(x, size.height - h), Size(w, h), CornerRadius(w / 2))
            }
        }
    }
}

// ───────────────────────────── workout tile ─────────────────────────────

/** Full-width tile for the routine day being trained: title, menu to switch, segmented progress. */
@Composable
internal fun WorkoutTile(
    routine: RoutineWithDays, current: RoutineDay, doneIds: Set<String>,
    onChoose: (Int) -> Unit, onClear: () -> Unit, onStart: (() -> Unit)?,
) {
    val cs = MaterialTheme.colorScheme
    var menu by remember { mutableStateOf(false) }
    val ids = current.exerciseList()
    val done = ids.count { it in doneIds }
    val total = ids.size
    val allDone = total > 0 && done == total
    val totalSets = current.planItems().sumOf { it.sets }
    Tile(padding = 18.dp) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    Column(Modifier.clickable(interactionSource = null, indication = null) { menu = true }) {
                        SectionLabel("${routine.routine.name} · Day ${current.position}")
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                current.title.ifBlank { current.label() }, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
                            )
                            Icon(Icons.Rounded.KeyboardArrowDown, "Change workout", tint = cs.onSurfaceVariant)
                        }
                        Text(
                            "$total exercises" + if (totalSets > 0) " · $totalSets sets" else "",
                            style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
                        )
                    }
                    DayMenu(routine, menu, { menu = false }, current = current.position, upNext = null, onChoose = onChoose, onClear = onClear)
                }
                Spacer(Modifier.width(12.dp))
                ProgressDial(done, total)
            }
            Spacer(Modifier.height(16.dp))
            // One segment per exercise, filled as each is logged.
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                ids.forEach { id ->
                    val on = id in doneIds
                    val c by animateColorAsState(
                        if (on) (if (allDone) Positive else cs.primary) else cs.onSurface.copy(alpha = 0.08f),
                        tween(400, easing = Motion.Emphasized), label = "seg",
                    )
                    Box(Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(50)).background(c))
                }
            }
            if (onStart != null && done == 0) {
                Spacer(Modifier.height(16.dp))
                val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                Row(
                    Modifier.fillMaxWidth().pressScale(interaction, 0.97f).clip(RoundedCornerShape(16.dp)).background(cs.primary)
                        .clickable(interaction, androidx.compose.foundation.LocalIndication.current, onClick = onStart)
                        .padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, tint = cs.onPrimary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Start workout", style = MaterialTheme.typography.titleMedium, color = cs.onPrimary)
                }
            }
        }
    }
}

/** Small ring with "done/total" in the middle. */
@Composable
private fun ProgressDial(done: Int, total: Int) {
    val cs = MaterialTheme.colorScheme
    val frac by animateFloatAsState(if (total == 0) 0f else done / total.toFloat(), tween(700, easing = Motion.Emphasized), label = "dial")
    val allDone = total > 0 && done == total
    val accent = if (allDone) Positive else cs.primary
    val track = cs.onSurface.copy(alpha = 0.08f)
    Box(Modifier.size(58.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = 6.dp.toPx()
            val tl = Offset(sw / 2, sw / 2)
            val sz = Size(size.width - sw, size.height - sw)
            drawArc(track, 0f, 360f, false, tl, sz, style = androidx.compose.ui.graphics.drawscope.Stroke(sw))
            if (frac > 0f) drawArc(accent, -90f, 360f * frac, false, tl, sz, style = androidx.compose.ui.graphics.drawscope.Stroke(sw, cap = androidx.compose.ui.graphics.StrokeCap.Round))
        }
        if (allDone) Icon(Icons.Rounded.Check, "All done", tint = accent, modifier = Modifier.size(24.dp))
        else Text("$done/$total", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }
}

/** Shown before a routine day is picked: up-next as the main action, any other day from the menu. */
@Composable
internal fun ChooseTile(routine: RoutineWithDays, upNext: Int?, onChoose: (Int) -> Unit, onRest: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    var menu by remember { mutableStateOf(false) }
    val next = upNext?.let { routine.day(it) }
    Tile(padding = 18.dp) {
        Column {
            SectionLabel(if (next != null) "${routine.routine.name} · Up next" else routine.routine.name)
            Spacer(Modifier.height(2.dp))
            Text(
                next?.let { it.title.ifBlank { it.label() } } ?: "Which workout today?",
                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            if (next != null) {
                val n = next.exerciseList().size
                val sets = next.planItems().sumOf { it.sets }
                Text("Day ${next.position} · $n exercises" + if (sets > 0) " · $sets sets" else "", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (next != null) {
                    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                    Row(
                        Modifier.weight(1f).pressScale(interaction, 0.97f).clip(RoundedCornerShape(16.dp)).background(cs.primary)
                            .clickable(interaction, androidx.compose.foundation.LocalIndication.current) { onChoose(next.position) }
                            .padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, tint = cs.onPrimary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Start", style = MaterialTheme.typography.titleMedium, color = cs.onPrimary)
                    }
                }
                Box(if (next != null) Modifier else Modifier.weight(1f)) {
                    Row(
                        Modifier.clip(RoundedCornerShape(16.dp)).background(cs.onSurface.copy(alpha = 0.07f))
                            .clickable { menu = true }.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(if (next != null) "Other" else "Choose a day", style = MaterialTheme.typography.titleMedium)
                        Icon(Icons.Rounded.KeyboardArrowDown, null, modifier = Modifier.size(20.dp))
                    }
                    DayMenu(routine, menu, { menu = false }, current = null, upNext = upNext, onChoose = onChoose, onRest = onRest)
                }
            }
        }
    }
}

/** Scheduled or marked rest day. */
@Composable
internal fun RestTile(routine: RoutineWithDays, upNext: Int?, onChoose: (Int) -> Unit, onClear: (() -> Unit)? = null) {
    val cs = MaterialTheme.colorScheme
    var menu by remember { mutableStateOf(false) }
    Tile(padding = 18.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(CircleShape).background(cs.primary.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Bedtime, null, tint = cs.primary)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Rest day", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Recover and come back stronger", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
            Box {
                Text(
                    "Train", style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(cs.onSurface.copy(alpha = 0.07f))
                        .clickable { menu = true }.padding(horizontal = 14.dp, vertical = 9.dp),
                )
                DayMenu(routine, menu, { menu = false }, current = null, upNext = upNext, onChoose = onChoose, onClear = onClear)
            }
        }
    }
}

// ───────────────────────────── exercise card ─────────────────────────────

/**
 * One exercise on the home list. Before logging: last session + today's goal and a "+" button.
 * After: today's sets, change vs last time, and the goal turning green when hit.
 */
@Composable
internal fun HomeExerciseCard(
    ex: Exercise, day: Long, logged: List<SetEntry>?, prev: Session?, target: PlanItem?, onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val goal = remember(ex.id, target, prev) { nextGoal(ex, target, prev) }
    val done = !logged.isNullOrEmpty()
    Tile(onClick = onClick, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box {
                Box(
                    Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(cs.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) { MiniBody(ex.intensity, Modifier.width(22.dp)) }
                if (done) {
                    Box(
                        Modifier.align(Alignment.TopEnd).offset(x = 5.dp, y = (-5).dp).size(20.dp).clip(CircleShape)
                            .background(Positive).border(2.dp, cs.surfaceContainer, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Rounded.Check, null, tint = Color.Black, modifier = Modifier.size(12.dp)) }
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(ex.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    when {
                        done -> setsText(logged!!, ex.type)
                        prev != null -> "Last  ${setsText(prev.sets, ex.type)}"
                        else -> listOfNotNull(target?.targetText()?.takeIf { it.isNotEmpty() }, "First time").joinToString("  ·  ")
                    },
                    style = MaterialTheme.typography.bodySmall, color = if (done) cs.onSurface else cs.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                if (goal != null) {
                    Spacer(Modifier.height(6.dp))
                    GoalLine(goal, ex, met = done && goal.metBy(logged!!))
                }
            }
            Spacer(Modifier.width(10.dp))
            if (done) {
                // Same measure as Progress: average over the working sets, so one extra rep anywhere counts.
                ChangeBadge(prev?.let { pctChange(Session(day, logged!!).strength(ex.type), it.strength(ex.type)) ?: 0.0 })
            } else {
                Box(Modifier.size(38.dp).clip(CircleShape).background(cs.primary.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Add, "Log ${ex.name}", tint = cs.primary, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

