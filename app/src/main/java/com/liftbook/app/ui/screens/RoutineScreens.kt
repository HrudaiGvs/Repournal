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
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.ViewWeek
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liftbook.app.data.ExerciseLibrary
import com.liftbook.app.data.RoutineWithDays
import com.liftbook.app.data.exerciseList
import com.liftbook.app.data.PlanItem
import com.liftbook.app.data.planItems
import com.liftbook.app.data.restDaySet
import androidx.compose.material.icons.rounded.Remove
import com.liftbook.app.data.position
import com.liftbook.app.data.recentExerciseIds
import com.liftbook.app.data.suggestedPosition
import com.liftbook.app.ui.AppViewModel
import com.liftbook.app.ui.components.Card
import com.liftbook.app.ui.components.ExercisePickerSheet
import com.liftbook.app.ui.components.MiniBody
import com.liftbook.app.ui.components.Pill
import com.liftbook.app.ui.components.SectionLabel
import java.time.LocalDate

// ───────────────────────────── list ─────────────────────────────

@Composable
fun RoutinesScreen(vm: AppViewModel, onOpen: (Long) -> Unit, onCreated: (Long) -> Unit = onOpen) {
    val routines by vm.routines.collectAsStateWithLifecycle()
    val choices by vm.choices.collectAsStateWithLifecycle()
    val today = LocalDate.now().toEpochDay()

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column {
                    Text("Routines", style = MaterialTheme.typography.headlineLarge)
                }
            }
            val list = routines.orEmpty()
            if (routines != null && list.isEmpty()) {
                item {
                    Card {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.ViewWeek, null, tint = MaterialTheme.colorScheme.primary)
                            Text("No routines yet", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
            items(list.sortedByDescending { it.routine.active }, key = { it.routine.id }) { r ->
                val todayPos = choices[today]?.takeIf { it.routineId == r.routine.id }?.position
                val upNext = if (r.routine.active && todayPos == null) suggestedPosition(r, today, choices) else null
                RoutineCard(r, todayPos, upNext, onOpen = { onOpen(r.routine.id) }, onActivate = { vm.setActive(r.routine.id, true) })
            }
        }
        ExtendedFloatingActionButton(
            onClick = { vm.createRoutine(onCreated) },
            icon = { Icon(Icons.Rounded.Add, null) },
            text = { Text("New routine") },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
        )
    }
}

@Composable
private fun RoutineCard(r: RoutineWithDays, todayPos: Int?, upNext: Int?, onOpen: () -> Unit, onActivate: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val active = r.routine.active
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(cs.surfaceContainer)
            .then(if (active) Modifier.border(1.5.dp, cs.primary, RoundedCornerShape(20.dp)) else Modifier)
            .clickable(onClick = onOpen).padding(16.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(r.routine.name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${r.days.size} days", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
                if (active) Pill("ACTIVE", cs.primary, cs.onPrimary)
                else TextButton(onClick = onActivate) { Text("Make active") }
            }
            Spacer(Modifier.height(10.dp))
            r.days.forEach { day ->
                val ids = day.exerciseList()
                val hl = day.position == todayPos
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                        .background(if (hl) cs.primaryContainer else cs.surfaceContainer)
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Day ${day.position}", style = MaterialTheme.typography.labelLarge,
                        color = if (hl) cs.onPrimaryContainer else cs.onSurfaceVariant, modifier = Modifier.width(56.dp),
                    )
                    Text(
                        day.title.ifBlank { "Untitled" },
                        style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium,
                        color = if (hl) cs.onPrimaryContainer else cs.onSurface,
                        modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    when {
                        hl -> Text("Today", style = MaterialTheme.typography.labelMedium, color = cs.onPrimaryContainer)
                        day.position == upNext -> Text("Up next", style = MaterialTheme.typography.labelMedium, color = cs.primary)
                        else -> Text("${ids.size} ex", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

// ───────────────────────────── editor ─────────────────────────────

private class DayDraft(title: String, items: List<PlanItem>) {
    val title: MutableState<String> = mutableStateOf(title)
    val ids: SnapshotStateList<PlanItem> = mutableStateListOf(*items.toTypedArray())
}

/** Small dialog to set an exercise's target sets and rep range. */
@Composable
private fun TargetDialog(item: PlanItem, onDismiss: () -> Unit, onSave: (PlanItem) -> Unit) {
    // Timed exercises (planks, holds) take a range in seconds, stepped by 5.
    val timed = item.isTimed
    val unit = if (timed) 5 else 1
    var sets by remember { mutableStateOf(if (item.hasTarget) item.sets else 3) }
    var lo by remember { mutableStateOf(if (item.hasTarget) item.repMin else if (timed) 30 else 8) }
    var hi by remember { mutableStateOf(if (item.hasTarget) item.repMax else if (timed) 60 else 12) }
    @Composable
    fun Stepper(label: String, value: Int, step: Int, onChange: (Int) -> Unit) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, modifier = Modifier.weight(1f))
            IconButton(onClick = { onChange((value - step).coerceAtLeast(step)) }) { Icon(Icons.Rounded.Remove, "Less") }
            Text("$value", style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(44.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            IconButton(onClick = { onChange((value + step).coerceAtMost(if (timed) 3600 else 100)) }) { Icon(Icons.Rounded.Add, "More") }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(ExerciseLibrary.get(item.id)?.name ?: "Target") },
        text = {
            Column {
                Stepper("Sets", sets, 1) { sets = it.coerceAtMost(20) }
                Stepper(if (timed) "Seconds from" else "Reps from", lo, unit) { lo = it; if (hi < it) hi = it }
                Stepper(if (timed) "Seconds to" else "Reps to", hi, unit) { hi = it.coerceAtLeast(lo) }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(item.copy(sets = sets, repMin = lo, repMax = hi)) }) { Text("Save") } },
        dismissButton = {
            Row {
                if (item.hasTarget) TextButton(onClick = { onSave(PlanItem(item.id)) }) { Text("Clear") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutineEditorScreen(vm: AppViewModel, routineId: Long, onBack: () -> Unit) {
    val routines by vm.routines.collectAsStateWithLifecycle()
    val sets by vm.sets.collectAsStateWithLifecycle()
    val r = routines?.firstOrNull { it.routine.id == routineId }
    val cs = MaterialTheme.colorScheme
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var confirmRemoveDay by rememberSaveable { mutableStateOf<Int?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit routine") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") } },
                actions = { if (r != null) IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Rounded.DeleteOutline, "Delete routine") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = cs.surface),
            )
        },
    ) { pad ->
        if (r == null) {
            Box(Modifier.fillMaxSize().padding(pad))
            return@Scaffold
        }
        var name by rememberSaveable(routineId) { mutableStateOf(r.routine.name) }
        var pickerIndex by rememberSaveable { mutableStateOf<Int?>(null) }
        var targetEdit by remember { mutableStateOf<Pair<Int, Int>?>(null) }
        var expanded by rememberSaveable { mutableStateOf(0) }
        // Local copy of the days so edits never wait on the database round trip; every change is saved immediately.
        val days = remember(routineId) { mutableStateListOf(*r.days.map { DayDraft(it.title, it.planItems()) }.toTypedArray()) }
        fun save(index: Int) = vm.saveDay(routineId, index + 1, days[index].title.value, days[index].ids.toList())
        fun removeDay(index: Int) {
            days.removeAt(index)
            vm.removeDay(routineId, index + 1, days.map { it.title.value to it.ids.toList() })
        }

        LazyColumn(
            // Keyboard-aware: text fields near the bottom (a new day's name) scroll above the keyboard.
            Modifier.fillMaxSize().padding(pad).consumeWindowInsets(pad).imePadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60); vm.renameRoutine(routineId, name.ifBlank { "Routine" }) },
                    label = { Text("Routine name") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(cs.surfaceContainer).padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Active routine", style = MaterialTheme.typography.titleMedium)
                    }
                    Switch(checked = r.routine.active, onCheckedChange = { vm.setActive(routineId, it) })
                }
            }
            item {
                val rest = r.routine.restDaySet
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(cs.surfaceContainer).padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column {
                        Text("Rest days", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { i, l ->
                            val wd = i + 1
                            val on = wd in rest
                            Box(
                                Modifier.size(38.dp).clip(CircleShape).background(if (on) cs.primary else cs.surfaceContainerHigh)
                                    .clickable { vm.toggleRestDay(routineId, wd) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(l, fontWeight = FontWeight.SemiBold, color = if (on) cs.onPrimary else cs.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            item { SectionLabel("Days", Modifier.padding(start = 4.dp, top = 8.dp)) }
            itemsIndexed(days) { index, d ->
                val ids = d.ids
                val open = expanded == index
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(cs.surfaceContainer).animateContentSize()) {
                    Row(
                        Modifier.fillMaxWidth().clickable { expanded = if (open) -1 else index }.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(32.dp).clip(CircleShape).background(cs.primaryContainer), contentAlignment = Alignment.Center) {
                            Text("${index + 1}", style = MaterialTheme.typography.labelLarge, color = cs.onPrimaryContainer)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Day ${index + 1}" + d.title.value.let { if (it.isBlank()) "" else " · $it" }, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${ids.size} exercise${if (ids.size == 1) "" else "s"}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                        Icon(if (open) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown, null, tint = cs.onSurfaceVariant)
                    }
                    if (open) {
                        Column(Modifier.padding(start = 16.dp, end = 8.dp, bottom = 12.dp)) {
                            OutlinedTextField(
                                value = d.title.value,
                                onValueChange = { d.title.value = it.take(40); save(index) },
                                placeholder = { Text("e.g. Chest & Triceps") },
                                label = { Text("Day name") }, singleLine = true,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
                            )
                            Spacer(Modifier.height(8.dp))
                            ids.forEachIndexed { i, item ->
                                val ex = ExerciseLibrary.get(item.id) ?: return@forEachIndexed
                                androidx.compose.runtime.key(item.id) {
                                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(26.dp).clip(CircleShape).background(cs.surfaceContainerHighest), contentAlignment = Alignment.Center) {
                                        Text("${i + 1}", style = MaterialTheme.typography.labelMedium)
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    MiniBody(ex.intensity, Modifier.padding(end = 10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(ex.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            if (item.hasTarget) "Target ${item.targetText()}  ✎" else "Set a target  ✎",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (item.hasTarget) cs.primary else cs.onSurfaceVariant,
                                            modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { targetEdit = index to i },
                                        )
                                    }
                                    IconButton(onClick = { if (i > 0) { ids.add(i - 1, ids.removeAt(i)); save(index) } }, enabled = i > 0, modifier = Modifier.size(36.dp)) {
                                        Icon(Icons.Rounded.KeyboardArrowUp, "Move up")
                                    }
                                    IconButton(onClick = { ids.removeAt(i); save(index) }, modifier = Modifier.size(36.dp)) {
                                        Icon(Icons.Rounded.Close, "Remove", tint = cs.onSurfaceVariant)
                                    }
                                }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { pickerIndex = index }) {
                                    Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(6.dp)); Text("Add exercises")
                                }
                                Spacer(Modifier.weight(1f))
                                if (days.size > 1) TextButton(onClick = { confirmRemoveDay = index }) {
                                    Text("Remove day", color = cs.error)
                                }
                            }
                        }
                    }
                }
            }
            item {
                OutlinedButton(
                    onClick = { days.add(DayDraft("", emptyList())); expanded = days.lastIndex; save(days.lastIndex) },
                    modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp),
                ) { Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(8.dp)); Text("Add Day ${days.size + 1}") }
            }
        }

        // Exercises toggled off in the picker keep their target, so toggling one back on restores it.
        val removedItems = remember { mutableMapOf<String, PlanItem>() } // "dayIndex:exerciseId" → item
        pickerIndex?.let { index ->
            if (index !in days.indices) { pickerIndex = null; return@let }
            val ids = days[index].ids
            ExercisePickerSheet(
                recentIds = remember(sets) { recentExerciseIds(sets.orEmpty()) },
                onDismiss = { pickerIndex = null },
                onPick = { id ->
                    val at = ids.indexOfFirst { it.id == id }
                    if (at >= 0) removedItems["$index:$id"] = ids.removeAt(at) else ids.add(removedItems.remove("$index:$id") ?: PlanItem(id))
                    save(index)
                },
                title = "Day ${index + 1} exercises",
                selected = ids.map { it.id }.toSet(),
            )
        }

        confirmRemoveDay?.let { index ->
            if (index !in days.indices) { confirmRemoveDay = null; return@let }
            AlertDialog(
                onDismissRequest = { confirmRemoveDay = null },
                title = { Text("Remove Day ${index + 1}?") },
                text = { Text("Its exercises and targets are removed. Logged workouts are kept.") },
                confirmButton = { TextButton(onClick = { confirmRemoveDay = null; expanded = -1; removeDay(index) }) { Text("Remove") } },
                dismissButton = { TextButton(onClick = { confirmRemoveDay = null }) { Text("Cancel") } },
            )
        }

        targetEdit?.let { (dayIdx, itemIdx) ->
            val item = days.getOrNull(dayIdx)?.ids?.getOrNull(itemIdx)
            if (item == null) { targetEdit = null; return@let }
            TargetDialog(item, onDismiss = { targetEdit = null }, onSave = { updated ->
                days[dayIdx].ids[itemIdx] = updated; save(dayIdx); targetEdit = null
            })
        }
    }

    if (confirmDelete && r != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete “${r.routine.name}”?") },
            text = { Text("Your logged workouts are kept.") },
            confirmButton = { TextButton(onClick = { confirmDelete = false; vm.deleteRoutine(routineId); onBack() }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}
