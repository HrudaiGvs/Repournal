package com.liftbook.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liftbook.app.data.Category
import com.liftbook.app.data.Muscle
import com.liftbook.app.data.alternativesFor
import com.liftbook.app.data.exercisesFor
import com.liftbook.app.data.mistakesFor
import com.liftbook.app.ui.components.NoteField
import com.liftbook.app.ui.components.BodyMap
import com.liftbook.app.ui.theme.Negative
import androidx.compose.material.icons.rounded.Close
import com.liftbook.app.data.ExerciseLibrary
import com.liftbook.app.data.dayLabel
import com.liftbook.app.data.formatMetric
import com.liftbook.app.data.metricsFor
import com.liftbook.app.data.sessionsFor
import com.liftbook.app.data.setsText
import com.liftbook.app.data.value
import com.liftbook.app.ui.AppViewModel
import com.liftbook.app.ui.components.BodyViewer
import com.liftbook.app.ui.components.Card
import com.liftbook.app.ui.components.ExerciseRow
import com.liftbook.app.ui.components.Pill
import com.liftbook.app.ui.components.SearchField
import com.liftbook.app.ui.components.SectionLabel
import com.liftbook.app.ui.components.exerciseSubtitle
import com.liftbook.app.ui.components.enter
import com.liftbook.app.ui.components.pressScale
import androidx.compose.foundation.border
import kotlinx.coroutines.launch

/** Muscles shown highlighted on each category card. */
private fun categoryMuscles(c: Category): Map<Muscle, Float> = when (c) {
    Category.CHEST -> listOf(Muscle.CHEST)
    Category.BACK -> listOf(Muscle.LATS, Muscle.UPPER_BACK, Muscle.TRAPS, Muscle.LOWER_BACK)
    Category.SHOULDERS -> listOf(Muscle.FRONT_DELTS, Muscle.SIDE_DELTS, Muscle.REAR_DELTS)
    Category.BICEPS -> listOf(Muscle.BICEPS)
    Category.TRICEPS -> listOf(Muscle.TRICEPS)
    Category.FOREARMS -> listOf(Muscle.FOREARMS)
    Category.LEGS -> listOf(Muscle.QUADS, Muscle.ADDUCTORS)
    Category.HAMSTRINGS -> listOf(Muscle.HAMSTRINGS)
    Category.GLUTES -> listOf(Muscle.GLUTES)
    Category.CALVES -> listOf(Muscle.CALVES)
    Category.CORE -> listOf(Muscle.ABS, Muscle.OBLIQUES)
}.associateWith { 1f }


@Composable
fun LibraryScreen(onOpen: (String) -> Unit, onCategory: (Category) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val results = remember(query) { ExerciseLibrary.search(query) }
    val cs = MaterialTheme.colorScheme

    Box(Modifier.fillMaxSize()) {
        com.liftbook.app.ui.components.Aurora(
        )
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 14.dp)) {
                Text("Library", style = MaterialTheme.typography.displaySmall)
                Text("${ExerciseLibrary.all.size} exercises", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
                SearchField(query, { query = it }, "Search")
            }
            if (query.isNotBlank()) {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 24.dp)) {
                    if (results.isEmpty()) item {
                        Text("No matches", color = cs.onSurfaceVariant, modifier = Modifier.padding(16.dp))
                    }
                    items(results, key = { it.id }) { ex -> ExerciseRow(ex, exerciseSubtitle(ex), { onOpen(ex.id) }, trailing = { Chevron() }) }
                }
                return@Column
            }
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "explorer", span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                    MuscleExplorer(onOpen, onCategory)
                }
                items(Category.entries.size, key = { Category.entries[it].name }) { i ->
                    val c = Category.entries[i]
                    val count = remember(c) { ExerciseLibrary.all.count { it.category == c } }
                    CategoryCard(c.label, count, categoryMuscles(c), Modifier) { onCategory(c) }
                }
            }
        }
    }
}

/** Library category that holds exercises for a muscle (inverse of [categoryMuscles]). */
private fun categoryOf(m: Muscle): Category = when (m) {
    Muscle.CHEST -> Category.CHEST
    Muscle.FRONT_DELTS, Muscle.SIDE_DELTS, Muscle.REAR_DELTS -> Category.SHOULDERS
    Muscle.TRAPS, Muscle.UPPER_BACK, Muscle.LATS, Muscle.LOWER_BACK -> Category.BACK
    Muscle.BICEPS -> Category.BICEPS
    Muscle.TRICEPS -> Category.TRICEPS
    Muscle.FOREARMS -> Category.FOREARMS
    Muscle.ABS, Muscle.OBLIQUES -> Category.CORE
    Muscle.GLUTES -> Category.GLUTES
    Muscle.QUADS, Muscle.ADDUCTORS -> Category.LEGS
    Muscle.HAMSTRINGS -> Category.HAMSTRINGS
    Muscle.CALVES -> Category.CALVES
}

/** Hero on the library front page: a 3D body you spin and tap to browse exercises by muscle. */
@Composable
private fun MuscleExplorer(onOpen: (String) -> Unit, onCategory: (Category) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var selectedName by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = selectedName?.let { n -> Muscle.entries.firstOrNull { it.name == n } }
    val yaw = remember { androidx.compose.animation.core.Animatable(-35f) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        yaw.animateTo(0f, androidx.compose.animation.core.tween(1400, easing = androidx.compose.animation.core.FastOutSlowInEasing))
    }
    val showingBack by remember { androidx.compose.runtime.derivedStateOf { kotlin.math.cos(Math.toRadians(yaw.value.toDouble())) < 0 } }
    val shape = RoundedCornerShape(28.dp)

    Column(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier.fillMaxWidth().height(500.dp).clip(shape)
                .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(cs.surfaceContainerHigh, cs.surfaceContainerLowest)))
                .border(1.dp, com.liftbook.app.ui.components.GlassEdge, shape),
        ) {
            // Soft coral/indigo glow behind the figure.
            Box(
                Modifier.fillMaxSize().background(
                    androidx.compose.ui.graphics.Brush.radialGradient(
                        listOf(com.liftbook.app.ui.theme.Indigo.copy(alpha = 0.22f), cs.primary.copy(alpha = 0.06f), androidx.compose.ui.graphics.Color.Transparent),
                    )
                )
            )
            com.liftbook.app.ui.components.MuscleModel3D(
                selected = selected,
                onSelect = { m -> selectedName = if (m == selected) null else m?.name },
                yaw = yaw,
                modifier = Modifier.fillMaxSize().padding(top = 20.dp, bottom = 56.dp),
            )
            androidx.compose.animation.AnimatedVisibility(
                visible = selected != null,
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 14.dp, end = 14.dp),
                enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.scaleIn(initialScale = 0.8f),
                exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.scaleOut(targetScale = 0.8f),
            ) {
                var last by remember { mutableStateOf("") }
                if (selected != null) last = selected.label
                Text(
                    last, style = MaterialTheme.typography.labelLarge, color = cs.onPrimary,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(com.liftbook.app.ui.theme.Gradients.hot())
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                )
            }
            // Front / Back
            Row(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp)
                    .clip(RoundedCornerShape(50)).background(cs.surfaceContainerHighest).padding(3.dp),
            ) {
                listOf(false to "Front", true to "Back").forEach { (isBack, label) ->
                    val sel = showingBack == isBack
                    Text(
                        label, style = MaterialTheme.typography.labelLarge,
                        color = if (sel) cs.onPrimary else cs.onSurfaceVariant,
                        modifier = Modifier.clip(RoundedCornerShape(50))
                            .background(if (sel) cs.primary else androidx.compose.ui.graphics.Color.Transparent)
                            .clickable {
                                if (!sel) scope.launch {
                                    val base = Math.round(yaw.value / 360f) * 360f
                                    yaw.animateTo(if (isBack) base + 180f else base, androidx.compose.animation.core.tween(700))
                                }
                            }
                            .padding(horizontal = 18.dp, vertical = 7.dp),
                    )
                }
            }
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = selected != null,
            enter = androidx.compose.animation.expandVertically() + androidx.compose.animation.fadeIn(),
            exit = androidx.compose.animation.shrinkVertically() + androidx.compose.animation.fadeOut(),
        ) {
            var shown by remember { mutableStateOf(Muscle.CHEST) }
            if (selected != null) shown = selected
            val list = remember(shown) { exercisesFor(shown) }
            val category = categoryOf(shown)
            Card {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(shown.label, style = MaterialTheme.typography.titleLarge)
                            Text("${list.size} exercises", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                        IconButton(onClick = { selectedName = null }) { Icon(Icons.Rounded.Close, "Clear", tint = cs.onSurfaceVariant) }
                    }
                    Spacer(Modifier.height(4.dp))
                    list.take(4).forEach { (ex, pct) ->
                        ExerciseRow(ex, "${ex.equipment.label} · $pct% ${shown.label.lowercase()}", { onOpen(ex.id) }, trailing = { Chevron() })
                    }
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(onClick = { onCategory(category) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                        Text("Browse all ${category.label}")
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryCard(title: String, count: Int, highlight: Map<Muscle, Float>, modifier: Modifier, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier.fillMaxWidth().height(210.dp).pressScale(interaction).clip(shape)
            .background(cs.surfaceContainer)
            .border(1.dp, com.liftbook.app.ui.components.GlassEdge, shape)
            .clickable(interaction, androidx.compose.foundation.LocalIndication.current, onClick = onClick),
    ) {
        // Close-up of the target muscles fills the card.
        com.liftbook.app.ui.components.ZoomedBody(highlight, Modifier.fillMaxSize())
        // Fade at the bottom so the label stays readable.
        Box(
            Modifier.fillMaxWidth().height(90.dp).align(Alignment.BottomCenter)
                .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(androidx.compose.ui.graphics.Color.Transparent, cs.surfaceContainer)))
        )
        Row(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.Bottom) {
            Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text("$count", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
        }
    }
}

/** All exercises in one category. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryScreen(category: Category, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val all = remember(category) { ExerciseLibrary.all.filter { it.category == category } }
    var query by rememberSaveable { mutableStateOf("") }
    val list = remember(all, query) {
        if (query.isBlank()) all
        else { val q = query.trim().lowercase(); all.filter { ex -> q.split(" ").all { w -> ex.name.lowercase().contains(w) || ex.equipment.label.lowercase().contains(w) || ex.primaryMuscle.label.lowercase().contains(w) } } }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(category.label) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
    ) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 24.dp)) {
            item(key = "search") { SearchField(query, { query = it }, "Search ${category.label.lowercase()}", Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp)) }
            if (list.isEmpty()) item(key = "none") {
                Text("No matches", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp))
            }
            items(list, key = { it.id }) { ex -> ExerciseRow(ex, exerciseSubtitle(ex), { onOpen(ex.id) }, trailing = { Chevron() }) }
        }
    }
}


@Composable
private fun Chevron() =Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun CatChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected, onClick = onClick, label = { Text(label) },
        shape = RoundedCornerShape(50),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
        ),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseDetailScreen(
    vm: AppViewModel, exerciseId: String, onBack: () -> Unit, onLog: () -> Unit, onProgress: () -> Unit,
    onOpenExercise: (String) -> Unit = {},
) {
    val ex = remember(exerciseId) { ExerciseLibrary.get(exerciseId) } ?: return
    val context = LocalContext.current
    val loaded by vm.sets.collectAsStateWithLifecycle()
    val sessions = remember(loaded) { loaded.orEmpty().sessionsFor(exerciseId) }
    val notes by vm.notes.collectAsStateWithLifecycle()
    val cs = MaterialTheme.colorScheme

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(ex.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = cs.surface),
            )
        },
        bottomBar = {
            Box(Modifier.fillMaxWidth().background(cs.surface).navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
                Button(onClick = onLog, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(16.dp)) {
                    Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(8.dp))
                    Text("Log", style = MaterialTheme.typography.titleMedium)
                }
            }
        },
    ) { pad ->
        Column(
            // imePadding keeps the note field above the keyboard while typing.
            Modifier.fillMaxSize().padding(pad).consumeWindowInsets(pad).imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(ex.category.label, cs.primaryContainer, cs.onPrimaryContainer)
                Pill(ex.equipment.label, cs.surfaceContainerHighest, cs.onSurface)
            }

            Column {
                SectionLabel("Form", Modifier.padding(start = 4.dp, bottom = 8.dp))
                com.liftbook.app.ui.components.VideoDemo(ex.id)
            }

            Card {
                Column {
                    BodyViewer(ex.intensity, Modifier.fillMaxWidth())
                    Spacer(Modifier.height(18.dp))
                    SectionLabel("Muscles worked")
                    Spacer(Modifier.height(10.dp))
                    ex.muscles.sortedByDescending { it.second }.forEach { (m, pct) ->
                        MuscleBar(m.label, pct, pct.toFloat() / ex.muscles.maxOf { it.second })
                    }
                }
            }

            Card {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionLabel("How to do it")
                    ex.steps.forEachIndexed { i, s ->
                        Row {
                            Box(Modifier.size(24.dp).clip(CircleShape).background(cs.primary), contentAlignment = Alignment.Center) {
                                Text("${i + 1}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = cs.onPrimary)
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(s, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(top = 2.dp))
                        }
                    }
                    if (ex.tips.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        SectionLabel("Form tips")
                        ex.tips.forEach { t ->
                            Row {
                                Box(Modifier.padding(top = 8.dp).size(6.dp).clip(CircleShape).background(cs.primary))
                                Spacer(Modifier.width(12.dp))
                                Text(t, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            val mistakes = remember(exerciseId) { mistakesFor(ex) }
            if (mistakes.isNotEmpty()) {
                Card {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionLabel("Common mistakes")
                        mistakes.forEach { m ->
                            Row {
                                Icon(Icons.Rounded.Close, null, tint = Negative, modifier = Modifier.size(18.dp).padding(top = 2.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(m, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            Card {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel("Your notes")
                    NoteField(notes[exerciseId].orEmpty(), onSave = { vm.saveNote(exerciseId, it) })
                }
            }

            val alternatives = remember(exerciseId) { alternativesFor(ex) }
            if (alternatives.isNotEmpty()) {
                Card {
                    Column {
                        SectionLabel("Alternatives")
                        Spacer(Modifier.height(6.dp))
                        alternatives.forEach { alt ->
                            ExerciseRow(
                                alt.exercise, "${alt.exercise.equipment.label} · ${alt.exercise.primaryMuscle.label}",
                                { onOpenExercise(alt.exercise.id) },
                                trailing = { Pill("${alt.matchPct}% match", cs.surfaceContainerHighest, cs.onSurface) },
                            )
                        }
                    }
                }
            }

            if (sessions.isNotEmpty()) {
                val metric = metricsFor(ex.type).first()
                val best = sessions.maxBy { it.value(metric) }
                val last = sessions.last()
                Card(onClick = onProgress) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SectionLabel("History", Modifier.weight(1f))
                            Icon(Icons.Rounded.ShowChart, null, tint = cs.primary)
                        }
                        Text("Best ${metric.label.lowercase()}: ${formatMetric(metric, best.value(metric))} (${dayLabel(best.day)})", style = MaterialTheme.typography.bodyMedium)
                        Text("Last: ${setsText(last.sets, ex.type)} (${dayLabel(last.day)})", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun MuscleBar(label: String, pct: Int, intensity: Float) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.widthIn(min = 104.dp)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(
                when { pct >= 30 -> "Primary"; pct >= 15 -> "Secondary"; else -> "Stabiliser" },
                style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant,
            )
        }
        Box(Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(50)).background(cs.onSurface.copy(alpha = 0.08f))) {
            Box(
                Modifier.fillMaxHeight().fillMaxWidth(pct / 100f).clip(RoundedCornerShape(50))
                    .background(cs.primary.copy(alpha = 0.45f + 0.55f * intensity))
            )
        }
        Text("$pct%", style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(48.dp).padding(start = 10.dp))
    }
}
