package com.liftbook.app.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liftbook.app.data.Equipment
import com.liftbook.app.data.Exercise
import com.liftbook.app.data.ExerciseLibrary
import com.liftbook.app.data.SetEntry
import com.liftbook.app.data.TrackType
import com.liftbook.app.data.dayLabel
import com.liftbook.app.data.exerciseList
import com.liftbook.app.data.planFor
import com.liftbook.app.data.targetFor
import com.liftbook.app.ui.components.NoteField
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import com.liftbook.app.data.fmtW
import com.liftbook.app.data.formatMetric
import com.liftbook.app.data.metricsFor
import com.liftbook.app.data.sessionsFor
import com.liftbook.app.data.setDelta
import com.liftbook.app.data.setScore
import com.liftbook.app.data.setTextLong
import com.liftbook.app.data.setsText
import com.liftbook.app.data.value
import com.liftbook.app.ui.AppViewModel
import com.liftbook.app.ui.components.NumberStepper
import com.liftbook.app.ui.components.Pill
import com.liftbook.app.ui.components.SectionLabel
import com.liftbook.app.ui.theme.Negative
import com.liftbook.app.ui.theme.Positive
import kotlinx.coroutines.launch
import java.time.LocalDate
import com.liftbook.app.data.nextGoal
import com.liftbook.app.data.text
import com.liftbook.app.data.metBy
import com.liftbook.app.data.usesBar
import com.liftbook.app.ui.components.PlatesSheet
import com.liftbook.app.ui.components.ToolChip
import androidx.compose.material.icons.rounded.Calculate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogScreen(
    vm: AppViewModel, exerciseId: String, day: Long,
    onBack: () -> Unit, onInfo: () -> Unit, onNext: (String) -> Unit,
) {
    val ex = remember(exerciseId) { ExerciseLibrary.get(exerciseId) }
    if (ex == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Unknown exercise") }
        return
    }
    val loaded by vm.sets.collectAsStateWithLifecycle()
    val all = loaded.orEmpty()
    val todaySets = remember(all, exerciseId, day) { all.filter { it.exerciseId == exerciseId && it.epochDay == day } }
    val history = remember(all, exerciseId) { all.sessionsFor(exerciseId) }
    val prev = remember(history, day) { history.lastOrNull { it.day < day } }
    val prevBest = remember(history, day) {
        history.filter { it.day < day }.flatMap { it.sets }.maxOfOrNull { setScore(it, ex.type) } ?: 0.0
    }
    val prId = todaySets.maxByOrNull { setScore(it, ex.type) }
        ?.takeIf { prevBest > 0 && setScore(it, ex.type) > prevBest + 1e-9 }?.id

    var weightText by rememberSaveable { mutableStateOf("") }
    var repsText by rememberSaveable { mutableStateOf("") }
    var initialized by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }

    val routines by vm.routines.collectAsStateWithLifecycle()
    val choices by vm.choices.collectAsStateWithLifecycle()
    val notes by vm.notes.collectAsStateWithLifecycle()
    val planDay = planFor(day, routines, choices)
    val planIds = planDay.exerciseList()
    val target = planDay.targetFor(exerciseId)
    val goal = remember(ex.id, target, prev) { nextGoal(ex, target, prev) }

    // Pre-fill with the most relevant numbers: today's last set, else last session's first set.
    // Waits for both sets and routines, so the routine's targets are known before numbers are chosen.
    LaunchedEffect(loaded, routines) {
        if (!initialized && loaded != null && routines != null) {
            val seed = todaySets.lastOrNull() ?: goal?.let { SetEntry(exerciseId = ex.id, epochDay = day, weight = it.weight, reps = it.reps) } ?: prev?.sets?.firstOrNull()
            weightText = fmtW(seed?.weight ?: defaultWeight(ex))
            repsText = (seed?.reps ?: target?.repMax?.takeIf { it > 0 } ?: defaultReps(ex)).toString()
            initialized = true
        }
    }

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val focus = LocalFocusManager.current
    val listState = rememberLazyListState()
    var tool by rememberSaveable { mutableStateOf<String?>(null) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    // Rest timer: on by default (Settings can switch it off); uses the routine's rest time, else the default.
    val restOn = remember { com.liftbook.app.RestTimer.enabled(ctx) }
    val restSeconds = target?.restMin?.takeIf { it > 0 } ?: com.liftbook.app.RestTimer.defaultSeconds(ctx)
    val isToday = day == LocalDate.now().toEpochDay()
    fun startRest() = com.liftbook.app.RestTimer.start(ctx, restSeconds, "Next: " + ex.name)

    // An exercise counts as done once its planned number of sets is logged (at least one set if no target).
    val doneIds = remember(all, day, planDay) {
        all.filter { it.epochDay == day }.groupingBy { it.exerciseId }.eachCount()
            .filter { (id, n) -> n >= (planDay.targetFor(id)?.sets ?: 1).coerceAtLeast(1) }.keys
    }
    val thisDone = exerciseId in doneIds
    val nextId = run {
        val idx = planIds.indexOf(exerciseId)
        (planIds.drop(idx + 1) + planIds.take(maxOf(idx, 0))).firstOrNull { it != exerciseId && it !in doneIds }
    }

    fun load(s: SetEntry) { weightText = fmtW(s.weight); repsText = s.reps.toString() }

    var lastSubmit by remember { mutableLongStateOf(0L) }
    var scrollToNew by remember { mutableStateOf(false) }

    fun submit() {
        focus.clearFocus()
        // A fast double-tap would otherwise save the same set twice before the list updates.
        val now = android.os.SystemClock.uptimeMillis()
        if (now - lastSubmit < 700) return
        val wParsed = weightText.replace(',', '.').toDoubleOrNull()
        // Bodyweight / timed moves: an empty box just means no added weight. Weighted lifts need a number.
        if (wParsed == null && ex.type == TrackType.WEIGHT_REPS) {
            scope.launch { snackbar.showSnackbar("Enter a weight") }
            return
        }
        val w = (wParsed ?: 0.0).coerceIn(0.0, 9999.0)
        val r = repsText.toIntOrNull() ?: 0
        if (r <= 0) {
            scope.launch { snackbar.showSnackbar(if (ex.type == TrackType.TIME) "Enter a time" else "Enter reps") }
            return
        }
        lastSubmit = now
        val editing = editingId?.let { id -> todaySets.firstOrNull { it.id == id } }
        if (editing != null) {
            vm.updateSet(editing.copy(weight = w, reps = r))
            editingId = null
        } else {
            vm.addSet(ex.id, day, w, r)
            scrollToNew = true
            if (restOn && isToday && ex.type != TrackType.TIME) startRest()
        }
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    // The set being edited was deleted (e.g. undo timing): fall back to adding.
    LaunchedEffect(todaySets, editingId) {
        if (loaded != null && editingId != null && todaySets.none { it.id == editingId }) editingId = null
    }

    // After a set is added, make sure it's visible above the editor without jumping the list around.
    val headerCount = (if (target != null) 1 else 0) + (if (goal != null) 1 else 0) + 1 +
        (if (ex.type == TrackType.WEIGHT_REPS && ex.usesBar()) 1 else 0) + 1 + 1
    LaunchedEffect(todaySets.size) {
        if (!scrollToNew || todaySets.isEmpty()) return@LaunchedEffect
        scrollToNew = false
        androidx.compose.runtime.withFrameNanos { }
        val key = todaySets.last().id
        val info = listState.layoutInfo
        val item = info.visibleItemsInfo.firstOrNull { it.key == key }
        val bottom = info.viewportEndOffset - info.afterContentPadding
        when {
            item == null -> listState.animateScrollToItem((headerCount + todaySets.lastIndex - 2).coerceAtLeast(0))
            item.offset + item.size > bottom -> listState.animateScrollBy((item.offset + item.size - bottom).toFloat() + 24f)
        }
    }

    fun delete(s: SetEntry) {
        vm.deleteSet(s)
        if (editingId == s.id) editingId = null
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            if (snackbar.showSnackbar("Set deleted", "Undo", withDismissAction = true) == SnackbarResult.ActionPerformed) {
                vm.restoreSet(s)
            }
        }
    }

    ToolsHost(tool, ex, weightText) { tool = null }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(ex.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (day != LocalDate.now().toEpochDay()) {
                            Text(dayLabel(day), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") } },
                actions = {
                    if (restOn) IconButton(onClick = ::startRest) { Icon(Icons.Rounded.Timer, "Start rest timer") }
                    IconButton(onClick = onInfo) { Icon(Icons.Rounded.Info, "Form & muscles") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = { Column {
            androidx.compose.animation.AnimatedVisibility(
                com.liftbook.app.RestTimer.state.collectAsStateWithLifecycle().value != null,
                enter = androidx.compose.animation.expandVertically(androidx.compose.animation.core.tween(320, easing = com.liftbook.app.ui.components.Motion.Emphasized)) + androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.shrinkVertically(androidx.compose.animation.core.tween(260, easing = com.liftbook.app.ui.components.Motion.Emphasized)) + androidx.compose.animation.fadeOut(),
            ) { com.liftbook.app.ui.components.RestBar(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) }
            Editor(
                ex = ex,
                weight = weightText, onWeight = { weightText = it },
                reps = repsText, onReps = { repsText = it },
                buttonText = todaySets.indexOfFirst { it.id == editingId }.let { i -> if (i >= 0) "Update set ${i + 1}" else "Add set ${todaySets.size + 1}" },
                onSubmit = ::submit,
                onCancelEdit = if (editingId != null) ({ editingId = null; todaySets.lastOrNull()?.let(::load) }) else null,
            )
        } },
    ) { pad ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (target != null) {
                item(key = "target") {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                        Pill(target.targetText(), MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "${todaySets.size} of ${target.sets} sets done" + target.restText().let { if (it.isEmpty()) "" else "  ·  $it" },
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (goal != null) {
                item(key = "goal") {
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)).padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        SectionLabel("Today's goal")
                        Spacer(Modifier.height(6.dp))
                        GoalLine(goal, ex, met = goal.metBy(todaySets))
                    }
                }
            }
            item(key = "note") {
                NoteField(notes[exerciseId].orEmpty(), onSave = { vm.saveNote(exerciseId, it) }, compact = true)
            }
            if (ex.type == TrackType.WEIGHT_REPS && ex.usesBar()) {
                item(key = "tools") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (ex.usesBar()) ToolChip("Plates", Icons.Rounded.Calculate) { focus.clearFocus(); tool = "plates" }
                    }
                }
            }
            item {
                if (prev != null) {
                    val metric = metricsFor(ex.type).first()
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer).padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        com.liftbook.app.ui.components.DateBadge(prev.day, size = 44.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SectionLabel("Last time", Modifier.weight(1f))
                            Text(
                                "${metric.label} ${formatMetric(metric, prev.value(metric))}",
                                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(setsText(prev.sets, ex.type), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        }
                    }
                } else if (loaded != null && todaySets.isEmpty()) {
                    Text(
                        "First session",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
            }
            if (todaySets.isNotEmpty()) {
                item { SectionLabel(if (day == LocalDate.now().toEpochDay()) "Today" else dayLabel(day), Modifier.padding(start = 4.dp, top = 10.dp)) }
            }
            itemsIndexed(todaySets, key = { _, s -> s.id }) { i, s ->
                SetRow(
                    index = i, set = s, type = ex.type, prevSet = prev?.sets?.getOrNull(i),
                    isPr = s.id == prId, selected = s.id == editingId,
                    onClick = { if (editingId == s.id) { editingId = null } else { editingId = s.id; load(s) } },
                    onDelete = { delete(s) },
                    modifier = Modifier.animateItem(),
                )
            }
            // Remaining sets from last time, as gentle targets.
            val remaining = if (goal != null) emptyList() else prev?.sets?.drop(todaySets.size).orEmpty()
            if (goal != null) items((goal.sets - todaySets.size).coerceAtLeast(0), key = { "goal_$it" }) { i ->
                GhostRow(todaySets.size + i, goal.text(ex.type), onClick = { editingId = null; weightText = fmtW(goal.weight); repsText = goal.reps.toString() }, modifier = Modifier.animateItem())
            }
            itemsIndexed(remaining, key = { i, _ -> "ghost_$i" }) { i, s ->
                GhostRow(todaySets.size + i, setTextLong(s, ex.type), onClick = { editingId = null; load(s) }, modifier = Modifier.animateItem())
            }
            // Extra placeholder rows so the routine's target set count is always visible.
            val shownSoFar = todaySets.size + remaining.size + (goal?.let { (it.sets - todaySets.size).coerceAtLeast(0) } ?: 0)
            val extraTargets = ((target?.sets ?: 0) - shownSoFar).coerceAtLeast(0)
            items(extraTargets, key = { "tgt_$it" }) { i ->
                val reps = target!!.let { if (it.isTimed) it.rangeText() else it.rangeText() + " reps" }
                GhostRow(shownSoFar + i, reps, onClick = { editingId = null; repsText = target.repMax.coerceAtLeast(target.repMin).toString() }, modifier = Modifier.animateItem())
            }
            // Routine flow: jump straight to the next planned exercise.
            if (todaySets.isNotEmpty() && exerciseId in planIds) {
                item(key = "next") {
                    if (nextId != null) {
                        val next = ExerciseLibrary.get(nextId)!!
                        FilledTonalButton(
                            onClick = { onNext(nextId) },
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(52.dp),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Text("Next: ${next.name}", maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null)
                        }
                    } else if (thisDone) {
                        Text(
                            "Workout complete",
                            style = MaterialTheme.typography.bodyMedium, color = Positive,
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolsHost(tool: String?, ex: Exercise, weight: String, onDismiss: () -> Unit) {
    if (tool == null) return
    // Plates and warm-ups are worked out for the weight currently in the editor.
    val w = weight.replace(',', '.').toDoubleOrNull() ?: 0.0
    PlatesSheet(ex, w, onDismiss = onDismiss)
}

private fun defaultWeight(ex: Exercise): Double = when {
    ex.type != TrackType.WEIGHT_REPS -> 0.0
    ex.equipment == Equipment.BARBELL -> 20.0
    else -> 10.0
}

private fun defaultReps(ex: Exercise): Int = if (ex.type == TrackType.TIME) 30 else 10

@Composable
private fun SetRow(
    index: Int, set: SetEntry, type: TrackType, prevSet: SetEntry?, isPr: Boolean, selected: Boolean,
    onClick: () -> Unit, onDelete: () -> Unit, modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(if (selected) cs.primaryContainer else cs.surfaceContainer)
            .clickable(onClick = onClick).padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(30.dp).clip(CircleShape).background(cs.surfaceContainerHighest), contentAlignment = Alignment.Center) {
            Text("${index + 1}", style = MaterialTheme.typography.labelLarge)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(setTextLong(set, type), style = MaterialTheme.typography.titleMedium)
            if (prevSet != null) {
                val diff = setScore(set, type) - setScore(prevSet, type)
                Text(
                    "vs last: ${setDelta(set, prevSet, type)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = when {
                        diff > 1e-9 -> Positive
                        diff < -1e-9 -> Negative
                        else -> cs.onSurfaceVariant
                    },
                )
            }
        }
        if (isPr) {
            Row(
                Modifier.clip(RoundedCornerShape(50)).background(cs.primary).padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.EmojiEvents, null, tint = cs.onPrimary, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(3.dp))
                Text("PR", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = cs.onPrimary)
            }
        }
        IconButton(onClick = onDelete) { Icon(Icons.Rounded.Close, "Delete set", tint = cs.onSurfaceVariant) }
    }
}

@Composable
private fun GhostRow(index: Int, text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .border(1.dp, cs.outlineVariant, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(30.dp).clip(CircleShape).border(1.dp, cs.outlineVariant, CircleShape), contentAlignment = Alignment.Center) {
            Text("${index + 1}", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
        }
        Spacer(Modifier.width(14.dp))
        Text("Target  $text", color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
        Pill("use", cs.surfaceContainerHigh, cs.onSurfaceVariant)
    }
}

@Composable
private fun Editor(
    ex: Exercise,
    weight: String, onWeight: (String) -> Unit,
    reps: String, onReps: (String) -> Unit,
    buttonText: String,
    onSubmit: () -> Unit,
    onCancelEdit: (() -> Unit)?,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        shadowElevation = 8.dp,
    ) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 14.dp)
                .animateContentSize(),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NumberStepper(
                    label = when (ex.type) { TrackType.WEIGHT_REPS -> "Weight (kg)"; else -> "Added weight (kg)" },
                    value = weight, onValueChange = onWeight, step = 2.5, decimals = true, modifier = Modifier.weight(1f),
                )
                NumberStepper(
                    label = if (ex.type == TrackType.TIME) "Seconds" else "Reps",
                    value = reps, onValueChange = onReps, step = if (ex.type == TrackType.TIME) 5.0 else 1.0,
                    decimals = false, modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onCancelEdit != null) {
                    TextButton(onClick = onCancelEdit, modifier = Modifier.height(56.dp)) { Text("Cancel") }
                    Spacer(Modifier.width(8.dp))
                }
                Button(
                    onClick = onSubmit,
                    modifier = Modifier.weight(1f).height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                ) { Text(buttonText, style = MaterialTheme.typography.titleMedium) }
            }
        }
    }
}
