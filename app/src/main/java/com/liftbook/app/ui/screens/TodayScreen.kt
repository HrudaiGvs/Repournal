package com.liftbook.app.ui.screens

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.liftbook.app.data.Exercise
import com.liftbook.app.data.ExerciseLibrary
import com.liftbook.app.data.Session
import com.liftbook.app.data.SetEntry
import com.liftbook.app.data.exerciseList
import com.liftbook.app.data.RoutineDay
import com.liftbook.app.data.RoutineWithDays
import com.liftbook.app.data.label
import com.liftbook.app.data.planFor
import com.liftbook.app.data.PlanItem
import com.liftbook.app.data.Goal
import com.liftbook.app.data.Step
import com.liftbook.app.data.nextGoal
import com.liftbook.app.data.text
import com.liftbook.app.data.metBy
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowUp
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import com.liftbook.app.data.targetFor
import com.liftbook.app.data.position
import com.liftbook.app.data.suggestedPosition
import com.liftbook.app.data.isRestDay
import com.liftbook.app.data.planItems
import com.liftbook.app.data.restDaySet
import com.liftbook.app.ui.components.enter
import com.liftbook.app.ui.components.pressScale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import com.liftbook.app.ui.components.MiniBody
import com.liftbook.app.ui.theme.Positive
import androidx.compose.foundation.border
import com.liftbook.app.data.dayLabel
import com.liftbook.app.data.dayLong
import com.liftbook.app.data.fmtW
import com.liftbook.app.data.pctChange
import com.liftbook.app.data.metricsFor
import com.liftbook.app.data.recentExerciseIds
import com.liftbook.app.data.sessionsFor
import com.liftbook.app.data.setsText
import com.liftbook.app.data.suggestNext
import com.liftbook.app.data.value
import com.liftbook.app.data.volumeOf
import com.liftbook.app.ui.AppViewModel
import com.liftbook.app.ui.components.Card
import com.liftbook.app.ui.components.DateBadge
import com.liftbook.app.ui.components.MonthCalendarSheet
import com.liftbook.app.ui.components.SettingsSheet
import com.liftbook.app.ui.components.MonthCalendar
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Settings
import com.liftbook.app.ui.components.ChangeBadge
import com.liftbook.app.ui.components.ExercisePickerSheet
import com.liftbook.app.ui.components.ExerciseRow
import com.liftbook.app.ui.components.SectionLabel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun TodayScreen(vm: AppViewModel, onOpenLog: (String) -> Unit) {
    val loaded by vm.sets.collectAsStateWithLifecycle()
    val day by vm.selectedDay.collectAsStateWithLifecycle()
    val sets = loaded.orEmpty()
    val today by vm.today.collectAsStateWithLifecycle()
    var showPicker by rememberSaveable { mutableStateOf(false) }
    var showCalendar by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }

    val active by vm.activeRoutine.collectAsStateWithLifecycle()
    val daySets = remember(sets, day) { sets.filter { it.epochDay == day } }
    val byExercise = remember(daySets) { daySets.groupBy { it.exerciseId }.toList() }
    val workoutDays = remember(sets) { sets.map { it.epochDay }.toSet() }
    val recent = remember(sets) { recentExerciseIds(sets) }

    // The routine day the user picked for this date (nothing is preloaded until they choose).
    val routines by vm.routines.collectAsStateWithLifecycle()
    val choices by vm.choices.collectAsStateWithLifecycle()
    val planDay = planFor(day, routines, choices)
    val planRoutine = choices[day]?.let { c -> routines?.firstOrNull { it.routine.id == c.routineId } }
    val upNext = active?.let { suggestedPosition(it, day, choices) }
    // A routine only guides the day once it has exercises; an empty new routine behaves like no routine.
    val guide = active?.takeIf { it.hasExercises }
    // Until routines have loaded we can't tell "no routine" from "not loaded yet"; hold the empty-state UI until then.
    val ready = loaded != null && routines != null
    val planIds = planDay.exerciseList()
    val loggedMap = byExercise.toMap()
    val extras = byExercise.filter { it.first !in planIds }
    val doneCount = planIds.count { it in loggedMap }
    // History-based suggestions only when no routine is guiding the day.
    val suggestion = remember(sets, day, guide, ready) { if (ready && guide == null) suggestNext(sets, day) else null }

    Box(Modifier.fillMaxSize()) {
        com.liftbook.app.ui.components.Aurora(Modifier.fillMaxWidth().height(300.dp))
        LazyColumn(
            Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") {
                HomeHeader(day, today, onCalendar = { showCalendar = true }, onToday = { vm.selectDay(today) }, onSettings = { showSettings = true })
            }
            item(key = "week") {
                WeekStrip(day, today, workoutDays, active?.routine?.restDaySet.orEmpty(), onSelect = vm::selectDay)
            }

            if (planDay != null && planRoutine != null) {
                item(key = "workout") {
                    WorkoutTile(
                        routine = planRoutine, current = planDay, doneIds = loggedMap.keys,
                        onChoose = { pos -> vm.chooseWorkout(day, planRoutine.routine.id, pos) },
                        onClear = { vm.clearChoice(day) },
                        onStart = planIds.firstOrNull { it !in loggedMap }?.let { first -> { onOpenLog(first) } },
                    )
                }
                items(planIds, key = { "p_$it" }) { id ->
                    val ex = ExerciseLibrary.get(id) ?: return@items
                    val prev = remember(sets, id, day) { sets.sessionsFor(id).lastOrNull { it.day < day } }
                    HomeExerciseCard(ex, day, loggedMap[id], prev, planDay.targetFor(id), onClick = { onOpenLog(id) })
                }
            } else if (guide != null && loaded != null) {
                // Once sets are logged the day was clearly a training day, so the rest tile gives way to the day picker.
                val rest = daySets.isEmpty() && isRestDay(day, guide.routine, choices)
                item(key = "choose") {
                    if (rest) RestTile(
                        routine = guide, upNext = upNext,
                        onChoose = { pos -> vm.chooseWorkout(day, guide.routine.id, pos) },
                        onClear = if (choices[day] != null) ({ vm.clearChoice(day) }) else null,
                    ) else ChooseTile(
                        routine = guide, upNext = upNext,
                        onChoose = { pos -> vm.chooseWorkout(day, guide.routine.id, pos) },
                        onRest = { vm.markRest(day, guide.routine.id) },
                    )
                }
            }

            val shown = if (planDay != null) extras else byExercise
            if (shown.isNotEmpty()) {
                item(key = "extras_label") {
                    val vol = volumeOf(daySets)
                    SectionLabel(
                        if (planDay != null) "Also logged"
                        else buildString {
                            append("${byExercise.size} exercise${if (byExercise.size == 1) "" else "s"} · ${daySets.size} sets")
                            if (vol > 0) append(" · ${fmtW(vol)} kg")
                        },
                        Modifier.padding(start = 6.dp, top = 10.dp),
                    )
                }
                items(shown, key = { it.first }) { (id, list) ->
                    val ex = ExerciseLibrary.get(id) ?: return@items
                    val prev = remember(sets, id, day) { sets.sessionsFor(id).lastOrNull { it.day < day } }
                    HomeExerciseCard(ex, day, list, prev, null, onClick = { onOpenLog(id) })
                }
            }

            if (suggestion != null) {
                val (fromDay, ids) = suggestion
                item(key = "sugg_label") {
                    SectionLabel("From ${dayLabel(fromDay)}", Modifier.padding(start = 6.dp, top = 10.dp))
                }
                items(ids, key = { "s_$it" }) { id ->
                    val ex = ExerciseLibrary.get(id)!!
                    val last = remember(sets, id) { sets.sessionsFor(id).lastOrNull { it.day < day } }
                    HomeExerciseCard(ex, day, null, last, null, onClick = { onOpenLog(id) })
                }
            }

            if (ready && sets.isEmpty() && guide == null) {
                item { Welcome() }
            } else if (ready && byExercise.isEmpty() && suggestion == null && guide == null) {
                item {
                    Text(
                        "Nothing logged",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(4.dp, 24.dp),
                    )
                }
            }
        }

        GradientFab("Log", Modifier.align(Alignment.BottomEnd).padding(20.dp)) { showPicker = true }
    }

    if (showPicker) {
        ExercisePickerSheet(recent, onDismiss = { showPicker = false }, onPick = { showPicker = false; onOpenLog(it) })
    }
    if (showCalendar) {
        MonthCalendarSheet(day, today, workoutDays, onSelect = vm::selectDay, onDismiss = { showCalendar = false })
    }
    if (showSettings) {
        SettingsSheet(onDismiss = { showSettings = false })
    }
}

/** Dropdown listing the routine's days. */
@Composable
internal fun DayMenu(
    routine: RoutineWithDays, expanded: Boolean, onDismiss: () -> Unit,
    current: Int?, upNext: Int?, onChoose: (Int) -> Unit, onClear: (() -> Unit)? = null, onRest: (() -> Unit)? = null,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        routine.days.forEach { d ->
            val n = d.exerciseList().size
            // Days without exercises can't be trained; hide them unless already picked.
            if (n == 0 && d.position != current) return@forEach
            DropdownMenuItem(
                text = {
                    Column {
                        Text(d.label(), fontWeight = if (d.position == current) FontWeight.Bold else FontWeight.Normal)
                        Text(
                            "$n exercise${if (n == 1) "" else "s"}" + if (d.position == upNext) " · up next" else "",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                trailingIcon = if (d.position == current) ({ Icon(Icons.Rounded.Check, null) }) else null,
                onClick = { onDismiss(); onChoose(d.position) },
            )
        }
        if (onRest != null || onClear != null) HorizontalDivider()
        if (onRest != null) {
            DropdownMenuItem(
                text = { Text("Rest day") }, leadingIcon = { Icon(Icons.Rounded.Bedtime, null) },
                onClick = { onDismiss(); onRest() },
            )
        }
        if (onClear != null) {
            DropdownMenuItem(text = { Text("No routine workout today") }, onClick = { onDismiss(); onClear() })
        }
    }
}

/** "↗ 65 kg × 8 · 3 sets   +1 rep" — today's goal from last session (double progression). */
@Composable
internal fun GoalLine(goal: Goal, ex: Exercise, met: Boolean = false) {
    val cs = MaterialTheme.colorScheme
    val accent = if (met) Positive else cs.primary
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            if (met) Icons.Rounded.Check else if (goal.step == Step.ADD_WEIGHT) Icons.Rounded.KeyboardDoubleArrowUp else Icons.AutoMirrored.Rounded.TrendingUp,
            null, tint = accent, modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            "${goal.text(ex.type)}  ·  ${goal.sets} sets",
            style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = cs.onSurface,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            if (met) "Goal hit" else goal.change, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = accent,
            modifier = Modifier.clip(RoundedCornerShape(50)).background(accent.copy(alpha = 0.14f)).padding(horizontal = 7.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun Welcome() {
    Card(Modifier.padding(top = 12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.FitnessCenter, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
            Text("Start your journal", style = MaterialTheme.typography.titleLarge)
        }
    }
}

/** Gradient capsule button with a soft coloured glow and press spring. */
@Composable
internal fun GradientFab(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    Row(
        modifier.pressScale(interaction, 0.95f)
            .shadow(12.dp, RoundedCornerShape(50))
            .clip(RoundedCornerShape(50)).background(com.liftbook.app.ui.theme.Coral)
            .clickable(interaction, androidx.compose.foundation.LocalIndication.current) {
                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); onClick()
            }
            .height(56.dp).padding(start = 18.dp, end = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Add, null, tint = Color.White)
        Spacer(Modifier.width(8.dp))
        Text(label, color = Color.White, style = MaterialTheme.typography.titleMedium)
    }
}
