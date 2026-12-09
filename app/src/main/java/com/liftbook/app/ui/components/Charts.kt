package com.liftbook.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.liftbook.app.data.dayTiny
import kotlin.math.abs

/** Line chart of (epochDay, value) points. Tap anywhere to inspect the nearest point. */
@Composable
fun LineChart(points: List<Pair<Long, Double>>, format: (Double) -> String, modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    val grid = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val onSurface = MaterialTheme.colorScheme.onSurface
    val bg = MaterialTheme.colorScheme.surfaceContainer
    val measurer = rememberTextMeasurer()
    var selected by remember(points) { mutableStateOf(points.lastIndex) }
    var xs by remember { mutableStateOf(FloatArray(0)) }

    Canvas(
        modifier.pointerInput(points) {
            detectTapGestures { off ->
                if (xs.isNotEmpty()) selected = xs.indices.minBy { abs(xs[it] - off.x) }
            }
        }
    ) {
        if (points.isEmpty()) {
            // Nothing in the selected range: say so instead of leaving an empty box.
            val msg = measurer.measure("No sessions in this range", TextStyle(fontSize = 13.sp, color = labelColor))
            drawText(msg, topLeft = Offset((size.width - msg.size.width).coerceAtLeast(0f) / 2f, (size.height - msg.size.height).coerceAtLeast(0f) / 2f))
            return@Canvas
        }
        val padT = 34.dp.toPx(); val padB = 22.dp.toPx(); val padX = 10.dp.toPx()
        val w = size.width - padX * 2; val h = size.height - padT - padB
        val minX = points.first().first; val spanX = (points.last().first - minX).coerceAtLeast(1)
        var minY = points.minOf { it.second }; var maxY = points.maxOf { it.second }
        if (maxY - minY < 1e-6) { minY -= maxOf(1.0, minY * 0.1); maxY += maxOf(1.0, maxY * 0.1) }
        val padY = (maxY - minY) * 0.12; minY -= padY; maxY += padY

        fun px(i: Int) = if (points.size == 1) padX + w / 2 else padX + (points[i].first - minX).toFloat() / spanX * w
        fun py(v: Double) = padT + h - ((v - minY) / (maxY - minY)).toFloat() * h
        xs = FloatArray(points.size) { px(it) }

        for (g in 0..3) {
            val y = padT + h * g / 3f
            drawLine(grid, Offset(padX, y), Offset(size.width - padX, y), strokeWidth = 1.dp.toPx())
        }

        val line = Path()
        points.forEachIndexed { i, p -> if (i == 0) line.moveTo(px(i), py(p.second)) else line.lineTo(px(i), py(p.second)) }
        if (points.size > 1) {
            val area = Path().apply {
                addPath(line); lineTo(px(points.lastIndex), padT + h); lineTo(px(0), padT + h); close()
            }
            drawPath(area, Brush.verticalGradient(listOf(accent.copy(alpha = 0.28f), Color.Transparent), padT, padT + h))
            drawPath(line, accent, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        points.forEachIndexed { i, p ->
            drawCircle(bg, 4.5.dp.toPx(), Offset(px(i), py(p.second)))
            drawCircle(accent, 3.dp.toPx(), Offset(px(i), py(p.second)))
        }

        // selected point + label
        val si = selected.coerceIn(0, points.lastIndex)
        val sp = Offset(px(si), py(points[si].second))
        drawLine(accent.copy(alpha = 0.4f), Offset(sp.x, padT), Offset(sp.x, padT + h), strokeWidth = 1.dp.toPx())
        drawCircle(accent.copy(alpha = 0.25f), 9.dp.toPx(), sp)
        drawCircle(accent, 5.dp.toPx(), sp)
        val label = measurer.measure(
            "${format(points[si].second)}  ·  ${dayTiny(points[si].first)}",
            TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = onSurface),
        )
        // With very large text the label can be wider than the chart; never let the upper bound drop below 0 (crash).
        val lx = (sp.x - label.size.width / 2f).coerceIn(0f, (size.width - label.size.width).coerceAtLeast(0f))
        drawRoundRect(
            bg, Offset(lx - 8.dp.toPx(), 2.dp.toPx()),
            Size(label.size.width + 16.dp.toPx(), label.size.height + 8.dp.toPx()), CornerRadius(8.dp.toPx()),
        )
        drawText(label, topLeft = Offset(lx, 6.dp.toPx()))

        val axis = TextStyle(fontSize = 11.sp, color = labelColor)
        val first = measurer.measure(dayTiny(points.first().first), axis)
        drawText(first, topLeft = Offset(padX, size.height - first.size.height))
        if (points.size > 1) {
            val last = measurer.measure(dayTiny(points.last().first), axis)
            drawText(last, topLeft = Offset(size.width - padX - last.size.width, size.height - last.size.height))
        }
    }
}

@Composable
fun Sparkline(values: List<Double>, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary) {
    Canvas(modifier) {
        if (values.size < 2) {
            drawCircle(color, 3.dp.toPx(), center); return@Canvas
        }
        var min = values.min(); var max = values.max()
        if (max - min < 1e-6) { min -= 1; max += 1 }
        val p = 3.dp.toPx()
        val path = Path()
        values.forEachIndexed { i, v ->
            val x = p + (size.width - 2 * p) * i / (values.size - 1)
            val y = p + (size.height - 2 * p) * (1 - ((v - min) / (max - min)).toFloat())
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        val lastY = p + (size.height - 2 * p) * (1 - ((values.last() - min) / (max - min)).toFloat())
        drawCircle(color, 2.5.dp.toPx(), Offset(size.width - p, lastY))
    }
}

/** GitHub-style grid: one column per week (Mon at top), coloured by number of sets that day. */
@Composable
fun Heatmap(setsPerDay: Map<Long, Int>, firstMonday: Long, weeks: Int, today: Long, modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    val empty = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)
    Canvas(modifier.fillMaxWidth().aspectRatio(weeks / 7f)) {
        val pitch = size.width / weeks
        val cell = pitch * 0.8f
        for (w in 0 until weeks) for (d in 0 until 7) {
            val day = firstMonday + w * 7 + d
            if (day > today) continue
            val n = setsPerDay[day] ?: 0
            val c = when {
                n == 0 -> empty
                n < 8 -> accent.copy(alpha = 0.35f)
                n < 16 -> accent.copy(alpha = 0.6f)
                n < 24 -> accent.copy(alpha = 0.82f)
                else -> accent
            }
            drawRoundRect(c, Offset(w * pitch, d * pitch), Size(cell, cell), CornerRadius(cell * 0.25f))
        }
    }
}
