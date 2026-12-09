package com.liftbook.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liftbook.app.data.Category
import com.liftbook.app.data.Exercise
import com.liftbook.app.data.ExerciseLibrary
import com.liftbook.app.data.fmtPct
import com.liftbook.app.data.fmtW
import com.liftbook.app.ui.theme.Negative
import com.liftbook.app.ui.theme.Positive
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(), style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier,
    )
}

@Composable
fun Pill(text: String, bg: Color, fg: Color, modifier: Modifier = Modifier) {
    Text(
        text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = fg,
        modifier = modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

/** ▲ 3.2% / ▼ 1% / = / New — compares a value with the previous one. */
@Composable
fun ChangeBadge(change: Double?, modifier: Modifier = Modifier) {
    val neutral = MaterialTheme.colorScheme.onSurfaceVariant
    when {
        change == null -> Unit
        abs(change) < 0.5 -> Pill("= same", neutral.copy(alpha = 0.12f), neutral, modifier)
        change > 0 -> Pill("▲ ${fmtPct(change).removePrefix("+")}", Positive.copy(alpha = 0.15f), Positive, modifier)
        else -> Pill("▼ ${fmtPct(change).removePrefix("−")}", Negative.copy(alpha = 0.15f), Negative, modifier)
    }
}

/** Big, thumb-friendly −/+ number input. The number itself is also typeable. */
@Composable
fun NumberStepper(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    step: Double,
    decimals: Boolean,
    modifier: Modifier = Modifier,
) {
    val focus = LocalFocusManager.current
    Column(modifier) {
        Text(
            label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
        )
        Row(
            Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { onValueChange(bump(value, -step, decimals)) }) {
                Icon(Icons.Rounded.Remove, "Decrease $label")
            }
            BasicTextField(
                value = value,
                onValueChange = { new ->
                    // ASCII digits only: other scripts' digits display fine but don't parse, and would be saved as 0.
                    val ok = if (decimals) new.length <= 6 && new.all { it in '0'..'9' || it == '.' || it == ',' } &&
                        new.count { it == '.' || it == ',' } <= 1
                    else new.length <= 4 && new.all { it in '0'..'9' }
                    if (ok) onValueChange(new)
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.titleLarge.copy(
                    textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold,
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (decimals) KeyboardType.Decimal else KeyboardType.Number, imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { onValueChange(bump(value, step, decimals)) }) {
                Icon(Icons.Rounded.Add, "Increase $label")
            }
        }
    }
}

private fun bump(v: String, delta: Double, decimals: Boolean): String {
    val cur = v.replace(',', '.').toDoubleOrNull() ?: 0.0
    val n = max(0.0, cur + delta)
    return if (decimals) fmtW(n) else n.roundToInt().toString()
}

@Composable
fun ExerciseRow(
    ex: Exercise,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) { MiniBody(ex.intensity) }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(ex.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        trailing?.invoke()
    }
}

fun exerciseSubtitle(ex: Exercise) = "${ex.primaryMuscle.label} · ${ex.equipment.label}"

@Composable
fun SearchField(value: String, onValueChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    val focus = LocalFocusManager.current
    Row(
        modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(placeholder, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
            BasicTextField(
                value, onValueChange, singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            IconButton(onClick = { onValueChange("") }, Modifier.size(32.dp)) { Icon(Icons.Rounded.Close, "Clear") }
        }
    }
}

/** Bottom sheet for choosing what to log: search, recent exercises first, then the whole library. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExercisePickerSheet(
    recentIds: List<String>,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
    title: String = "Log exercise",
    /** When non-null the sheet works as a multi-select: rows show a check and the caller keeps the sheet open. */
    selected: Set<String>? = null,
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    @Composable
    fun PickRow(ex: Exercise) = ExerciseRow(
        ex, exerciseSubtitle(ex), { onPick(ex.id) },
        trailing = if (selected == null) null else {
            {
                if (ex.id in selected) Icon(Icons.Rounded.CheckCircle, "Added", tint = MaterialTheme.colorScheme.primary)
                else Icon(Icons.Rounded.AddCircleOutline, "Add", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
    )

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state, containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.92f).padding(horizontal = 16.dp)) {
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                if (selected != null) TextButton(onClick = onDismiss) { Text("Done") }
            }
            SearchField(query, { query = it }, "Search")
            Spacer(Modifier.height(8.dp))
            LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                if (query.isBlank()) {
                    val recent = recentIds.mapNotNull { ExerciseLibrary.get(it) }
                    if (recent.isNotEmpty()) {
                        item { SectionLabel("Recent", Modifier.padding(start = 8.dp, top = 12.dp, bottom = 4.dp)) }
                        items(recent, key = { "r_" + it.id }) { ex -> PickRow(ex) }
                    }
                    Category.entries.forEach { cat ->
                        item(key = "h_" + cat.name) { SectionLabel(cat.label, Modifier.padding(start = 8.dp, top = 16.dp, bottom = 4.dp)) }
                        items(ExerciseLibrary.all.filter { it.category == cat }, key = { it.id }) { ex -> PickRow(ex) }
                    }
                } else {
                    val results = ExerciseLibrary.search(query)
                    if (results.isEmpty()) item {
                        Text("No matches", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp))
                    }
                    items(results, key = { it.id }) { ex -> PickRow(ex) }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
fun Card(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.pressScale(interaction) else Modifier)
            .clip(shape).background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, GlassEdge, shape)
            .then(if (onClick != null) Modifier.clickable(interaction, androidx.compose.foundation.LocalIndication.current, onClick = onClick) else Modifier)
            .padding(18.dp),
    ) { content() }
}

/** Hairline highlight along the top edge of cards, like light catching glass. */
val GlassEdge = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.02f)))

@Composable
fun StatBlock(label: String, value: String, change: Double?, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1)
        if (change != null) {
            val c = if (change > 0.5) Positive else if (change < -0.5) Negative else MaterialTheme.colorScheme.onSurfaceVariant
            Text(fmtPct(change), style = MaterialTheme.typography.labelMedium, color = c)
        } else {
            Text("—", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * The user's own note for an exercise. Tap to edit; every keystroke is saved.
 * [compact] renders a single subtle line (used in the logger).
 */
@Composable
fun NoteField(note: String, onSave: (String) -> Unit, modifier: Modifier = Modifier, compact: Boolean = false) {
    var editing by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf(note) }
    androidx.compose.runtime.LaunchedEffect(note) { if (!editing) text = note }
    val cs = MaterialTheme.colorScheme
    if (editing) {
        androidx.compose.material3.OutlinedTextField(
            value = text,
            onValueChange = { text = it; onSave(it) },
            placeholder = { Text("Seat height, grip, cues…") },
            trailingIcon = { IconButton(onClick = { editing = false }) { Icon(Icons.Rounded.CheckCircle, "Done", tint = cs.primary) } },
            shape = RoundedCornerShape(14.dp),
            modifier = modifier.fillMaxWidth(),
        )
    } else {
        Row(
            modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { editing = true }
                .then(if (compact) Modifier else Modifier.background(cs.surfaceContainerHigh))
                .padding(horizontal = if (compact) 4.dp else 14.dp, vertical = if (compact) 4.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.EditNote, null, tint = if (note.isBlank()) cs.onSurfaceVariant else cs.primary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                note.ifBlank { "Add a note" },
                style = MaterialTheme.typography.bodyMedium,
                color = if (note.isBlank()) cs.onSurfaceVariant else cs.onSurface,
                maxLines = if (compact) 2 else 6, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
