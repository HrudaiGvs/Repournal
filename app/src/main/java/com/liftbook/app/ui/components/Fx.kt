package com.liftbook.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liftbook.app.ui.theme.Coral
import com.liftbook.app.ui.theme.Cyan
import com.liftbook.app.ui.theme.Indigo
import com.liftbook.app.ui.theme.Violet
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

/** One motion language for the whole app: smooth, quick, never bouncy. */
object Motion {
    /** Fast start, long gentle settle (iOS-like). */
    val Emphasized = androidx.compose.animation.core.CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val Standard = androidx.compose.animation.core.CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
    const val PUSH = 420
    const val FADE = 220
}

/** Subtle, critically-damped shrink while pressed. Pass the same [interaction] to the clickable. */
fun Modifier.pressScale(interaction: MutableInteractionSource, pressed: Float = 0.97f): Modifier = composed {
    val isPressed by interaction.collectIsPressedAsState()
    val s by animateFloatAsState(
        if (isPressed) pressed else 1f,
        if (isPressed) spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 2200f)
        else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "press",
    )
    graphicsLayer { scaleX = s; scaleY = s }
}

/** Gentle one-time reveal: fades in while settling from slightly smaller and lower. */
fun Modifier.enter(delayMs: Int = 0): Modifier = composed {
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (delayMs > 0) kotlinx.coroutines.delay(delayMs.toLong())
        p.animateTo(1f, tween(560, easing = Motion.Emphasized))
    }
    graphicsLayer {
        alpha = p.value
        val s = 0.97f + 0.03f * p.value
        scaleX = s; scaleY = s
        translationY = (1f - p.value) * 14.dp.toPx()
    }
}

/** Slow-drifting coloured light behind a header. */
@Composable
fun Aurora(modifier: Modifier = Modifier, colors: List<Color> = listOf(Indigo, Coral)) {
    val t = rememberInfiniteTransition(label = "aurora")
    val phase by t.animateFloat(0f, (2 * Math.PI).toFloat(), infiniteRepeatable(tween(18000, easing = LinearEasing)), label = "phase")
    val breathe by t.animateFloat(0.85f, 1.1f, infiniteRepeatable(tween(5000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "breathe")
    Canvas(modifier.clipToBounds()) {
        val w = size.width; val h = size.height
        colors.forEachIndexed { i, c ->
            val ph = phase + i * 1.7f
            val center = Offset(w * (0.5f + 0.38f * cos(ph)), h * (0.42f + 0.28f * sin(ph * 1.3f)))
            val r = w * (0.55f + 0.08f * i) * breathe
            drawCircle(Brush.radialGradient(listOf(c.copy(alpha = 0.13f), c.copy(alpha = 0f)), center, r), r, center)
        }
        // Fade to the page colour at the bottom.
        drawRect(Brush.verticalGradient(0.55f to Color.Transparent, 1f to Color(0xFF050507)), size = Size(w, h))
    }
}

data class Ring(val progress: Float, val colors: List<Color>)

/** Concentric animated activity rings (outermost first). */
@Composable
fun ActivityRings(rings: List<Ring>, modifier: Modifier = Modifier, stroke: Dp = 16.dp, gap: Dp = 5.dp) {
    val anims = rings.mapIndexed { i, r ->
        val a = remember { Animatable(0f) }
        LaunchedEffect(r.progress) { a.animateTo(r.progress.coerceIn(0f, 2f), tween(1100, delayMillis = if (a.value == 0f) 150 + i * 110 else 0, easing = Motion.Emphasized)) }
        a
    }
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = stroke.toPx()
            rings.forEachIndexed { i, ring ->
                val inset = sw / 2 + i * (sw + gap.toPx())
                val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                val tl = Offset(inset, inset)
                // Track
                drawArc(ring.colors.first().copy(alpha = 0.16f), 0f, 360f, false, tl, arcSize, style = Stroke(sw))
                val p = anims[i].value
                if (p <= 0.001f) return@forEachIndexed
                val sweep = 360f * p
                rotate(-90f) {
                    val brush = Brush.sweepGradient(
                        listOf(ring.colors.first(), ring.colors.last(), ring.colors.first()),
                        center,
                    )
                    drawArc(brush, 0f, sweep.coerceAtMost(359.9f), false, tl, arcSize, style = Stroke(sw, cap = StrokeCap.Round))
                    // Overlap past 100%: redraw the head in the end colour.
                    if (sweep > 360f) drawArc(ring.colors.last(), sweep - 360f - 1f, 1f, false, tl, arcSize, style = Stroke(sw, cap = StrokeCap.Round))
                }
                // Glowing head dot.
                val ang = Math.toRadians((sweep - 90f).toDouble())
                val rad = arcSize.width / 2
                val head = Offset(center.x + (rad * cos(ang)).toFloat(), center.y + (rad * sin(ang)).toFloat())
                drawCircle(ring.colors.last(), sw / 2, head)
            }
        }
    }
}

