package com.liftbook.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liftbook.app.data.Exercise
import com.liftbook.app.data.defaultBar
import com.liftbook.app.data.fmtW
import com.liftbook.app.data.plateLoad
import kotlinx.coroutines.delay
import java.util.Locale
import androidx.compose.foundation.layout.widthIn
import com.liftbook.app.RestTimer

// ───────────────────────────── rest timer ─────────────────────────────

/** Ticks while a rest is running; returns (seconds left, fraction left) or null. */
@Composable
private fun restProgress(): Pair<Int, Float>? {
    val s by RestTimer.state.collectAsStateWithLifecycle()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(s) { while (s != null) { now = System.currentTimeMillis(); delay(100) } }
    val st = s ?: return null
    val leftMs = (st.endAt - now).coerceAtLeast(0)
    return ((leftMs + 999) / 1000).toInt() to (leftMs / (st.total * 1000f)).coerceIn(0f, 1f)
}

private fun clock(s: Int) = String.format(Locale.US, "%d:%02d", s / 60, s % 60)

/** Full rest bar shown above the set editor. */
@Composable
fun RestBar(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val p = restProgress() ?: return
    val frac by animateFloatAsState(p.second, tween(120), label = "rest")
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(cs.surfaceContainerHigh)
            .border(1.dp, GlassEdge, RoundedCornerShape(20.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
            val track = cs.onSurface.copy(alpha = 0.1f)
            val accent = cs.primary
            Canvas(Modifier.size(40.dp)) {
                val sw = 4.dp.toPx()
                drawArc(track, 0f, 360f, false, Offset(sw / 2, sw / 2), Size(size.width - sw, size.height - sw), style = Stroke(sw))
                drawArc(accent, -90f, 360f * frac, false, Offset(sw / 2, sw / 2), Size(size.width - sw, size.height - sw), style = Stroke(sw, cap = StrokeCap.Round))
            }
            Icon(Icons.Rounded.Timer, null, tint = cs.primary, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(clock(p.first), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text("Rest", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
        }
        TimerButton("−15") { RestTimer.add(ctx, -15) }
        Spacer(Modifier.width(6.dp))
        TimerButton("+15") { RestTimer.add(ctx, 15) }
        Spacer(Modifier.width(6.dp))
        TimerButton("Skip", strong = true) { RestTimer.skip(ctx) }
    }
}

@Composable
private fun TimerButton(text: String, strong: Boolean = false, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Text(
        text, style = MaterialTheme.typography.labelLarge, color = if (strong) cs.onPrimary else cs.onSurface,
        modifier = Modifier.pressScale(interaction, 0.92f).clip(RoundedCornerShape(50))
            .background(if (strong) cs.primary else cs.onSurface.copy(alpha = 0.08f))
            .clickable(interaction, null, onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

/** Compact floating pill for other screens while a rest is running. */
@Composable
fun RestPill(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val p = restProgress() ?: return
    Row(
        modifier.clip(RoundedCornerShape(50)).background(Color(0xFF1C1C22)).border(1.dp, GlassEdge, RoundedCornerShape(50))
            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Timer, null, tint = cs.primary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(clock(p.first), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.width(10.dp))
        Text("+15", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant,
            modifier = Modifier.clip(CircleShape).clickable { RestTimer.add(ctx, 15) }.padding(8.dp))
        Box(Modifier.size(32.dp).clip(CircleShape).clickable { RestTimer.skip(ctx) }, contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Close, "Skip rest", tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
        }
    }
}

// ───────────────────────────── plates ─────────────────────────────

/** Muted plate colours (competition colours, toned down for the dark UI). */
private fun plateColor(p: Double): Color = when (p) {
    25.0 -> Color(0xFFC0392B)
    20.0 -> Color(0xFF2E6FD8)
    15.0 -> Color(0xFFD9A21B)
    10.0 -> Color(0xFF2E9E5B)
    5.0 -> Color(0xFFE6E6EA)
    // Light enough to stand out against the dark sheet.
    2.5 -> Color(0xFF7C7C8A)
    else -> Color(0xFFB4B4C0)
}

private fun plateHeight(p: Double): Float = when (p) {
    25.0, 20.0, 15.0, 10.0 -> 1f
    5.0 -> 0.62f
    2.5 -> 0.5f
    else -> 0.42f
}

private fun plateWidth(p: Double): Float = when (p) {
    25.0 -> 1f; 20.0 -> 0.9f; 15.0 -> 0.78f; 10.0 -> 0.66f; 5.0 -> 0.5f; 2.5 -> 0.42f; else -> 0.36f
}

/** One side of a loaded bar: sleeve, collar, plates heaviest-first. */
@Composable
fun BarDiagram(perSide: List<Double>, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val sleeve = cs.onSurface.copy(alpha = 0.35f)
    Canvas(modifier) {
        val h = size.height
        val cy = h / 2
        val unit = 22.dp.toPx()
        drawRoundRect(sleeve, Offset(0f, cy - 4.dp.toPx()), Size(size.width, 8.dp.toPx()), CornerRadius(4.dp.toPx()))
        drawRoundRect(sleeve, Offset(10.dp.toPx(), cy - 14.dp.toPx()), Size(8.dp.toPx(), 28.dp.toPx()), CornerRadius(3.dp.toPx()))
        var x = 22.dp.toPx()
        perSide.forEach { p ->
            val w = unit * plateWidth(p)
            val ph = h * plateHeight(p)
            drawRoundRect(plateColor(p), Offset(x, cy - ph / 2), Size(w, ph), CornerRadius(4.dp.toPx()))
            x += w + 2.dp.toPx()
        }
    }
}

@Composable
private fun PlateChips(perSide: List<Double>) {
    val cs = MaterialTheme.colorScheme
    if (perSide.isEmpty()) {
        Text("Empty bar", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
        return
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        perSide.groupingBy { it }.eachCount().forEach { (p, n) ->
            Row(
                Modifier.clip(RoundedCornerShape(50)).background(cs.onSurface.copy(alpha = 0.07f)).padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(plateColor(p)))
                Spacer(Modifier.width(6.dp))
                Text(if (n > 1) "$n × ${fmtW(p)}" else fmtW(p), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
private fun BarChooser(bar: Double, onBar: (Double) -> Unit) {
    val cs = MaterialTheme.colorScheme
    // Wraps onto a second line on narrow screens / large text instead of squashing the last chip.
    FlowRow(verticalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        Text("Bar", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant, modifier = Modifier.widthIn(min = 44.dp).padding(end = 6.dp))
        listOf(20.0, 15.0, 10.0, 0.0).forEach { b ->
            val sel = b == bar
            Text(
                if (b == 0.0) "None" else "${fmtW(b)} kg",
                style = MaterialTheme.typography.labelLarge, color = if (sel) cs.onPrimary else cs.onSurface,
                modifier = Modifier.padding(end = 6.dp).clip(RoundedCornerShape(50))
                    .background(if (sel) cs.primary else cs.onSurface.copy(alpha = 0.07f))
                    .clickable { onBar(b) }.padding(horizontal = 12.dp, vertical = 7.dp),
            )
        }
    }
}

/** Plates to load on each side for the weight in the editor. */
@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun PlatesSheet(ex: Exercise, weight: Double, onDismiss: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val prefs = androidx.compose.ui.platform.LocalContext.current.getSharedPreferences("liftbook", android.content.Context.MODE_PRIVATE)
    var bar by remember { mutableStateOf(prefs.getFloat("bar_${ex.id}", defaultBar(ex).toFloat()).toDouble()) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = cs.surfaceContainer) {
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                val load = plateLoad(weight, bar)
                Text("${fmtW(weight)} kg", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                BarChooser(bar) { bar = it; prefs.edit().putFloat("bar_${ex.id}", it.toFloat()).apply() }
                BarDiagram(load.perSide, Modifier.fillMaxWidth().height(96.dp))
                SectionLabel("Each side")
                PlateChips(load.perSide)
                if (load.remainder > 0) {
                    Text(
                        "Closest: ${fmtW(bar + load.loaded)} kg (${fmtW(load.remainder)} kg short)",
                        style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
                    )
                }
                if (weight < bar) Text("Lighter than the bar", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
    }
}

/** Small chip used for the logger's tools row. */
@Composable
fun ToolChip(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Row(
        Modifier.pressScale(interaction, 0.94f).clip(RoundedCornerShape(50)).background(cs.onSurface.copy(alpha = 0.07f))
            .clickable(interaction, null, onClick = onClick).padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = cs.onSurfaceVariant, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = cs.onSurface)
    }
}

