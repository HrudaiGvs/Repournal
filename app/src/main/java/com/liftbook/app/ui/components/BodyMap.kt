package com.liftbook.app.ui.components

import android.graphics.BlurMaskFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.PathParser
import com.liftbook.app.data.Muscle
import com.liftbook.app.data.Muscle.ABS
import com.liftbook.app.data.Muscle.ADDUCTORS
import com.liftbook.app.data.Muscle.BICEPS
import com.liftbook.app.data.Muscle.CALVES
import com.liftbook.app.data.Muscle.CHEST
import com.liftbook.app.data.Muscle.FOREARMS
import com.liftbook.app.data.Muscle.FRONT_DELTS
import com.liftbook.app.data.Muscle.GLUTES
import com.liftbook.app.data.Muscle.HAMSTRINGS
import com.liftbook.app.data.Muscle.LATS
import com.liftbook.app.data.Muscle.LOWER_BACK
import com.liftbook.app.data.Muscle.OBLIQUES
import com.liftbook.app.data.Muscle.QUADS
import com.liftbook.app.data.Muscle.REAR_DELTS
import com.liftbook.app.data.Muscle.SIDE_DELTS
import com.liftbook.app.data.Muscle.TRAPS
import com.liftbook.app.data.Muscle.TRICEPS
import com.liftbook.app.data.Muscle.UPPER_BACK
import kotlinx.coroutines.launch
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import android.graphics.Path as AndroidPath

// ─────────────────────────────────────────────────────────────────────────────
// Figure art: MIT-licensed paths from react-native-body-highlighter (see BodyArt.kt),
// drawn in a 724 × 1448 box per side. Each art region maps to one or more of our muscles.
// ─────────────────────────────────────────────────────────────────────────────

private const val W = 724f
private const val H = 1448f

/** Which muscles an art region shows; the first one is what a tap on it selects. */
private fun musclesFor(slug: String, side: BodySide): List<Muscle> = when (slug) {
    "chest" -> listOf(CHEST)
    "obliques" -> listOf(OBLIQUES)
    "abs" -> listOf(ABS)
    "biceps" -> listOf(BICEPS)
    "triceps" -> listOf(TRICEPS)
    "trapezius" -> listOf(TRAPS)
    "deltoids" -> if (side == BodySide.FRONT) listOf(FRONT_DELTS, SIDE_DELTS) else listOf(REAR_DELTS, SIDE_DELTS)
    "upper-back" -> listOf(LATS, UPPER_BACK)
    "lower-back" -> listOf(LOWER_BACK)
    "forearm" -> listOf(FOREARMS)
    "gluteal" -> listOf(GLUTES)
    "adductors" -> listOf(ADDUCTORS)
    "quadriceps" -> listOf(QUADS)
    "hamstring" -> listOf(HAMSTRINGS)
    "calves" -> listOf(CALVES)
    else -> emptyList() // head, hair, neck, hands, knees, ankles, feet, tibialis
}

private class Part(val slug: String, val muscles: List<Muscle>, val path: AndroidPath) {
    val compose = path.asComposePath()
    val bounds = RectF().also { path.computeBounds(it, true) }
}

private fun buildParts(side: BodySide): List<Part> =
    (if (side == BodySide.FRONT) ART_FRONT else ART_BACK).map { (slug, d) ->
        val p = PathParser.createPathFromPathData(normalizeSvgPath(d))
        if (side == BodySide.BACK) p.offset(-W, 0f)
        Part(slug, musclesFor(slug, side), p)
    }

private val FRONT: List<Part> by lazy { buildParts(BodySide.FRONT) }
private val BACK: List<Part> by lazy { buildParts(BodySide.BACK) }

private val FRONT_MUSCLES by lazy { FRONT.flatMap { it.muscles }.toSet() }
private val BACK_MUSCLES by lazy { BACK.flatMap { it.muscles }.toSet() }

enum class BodySide { FRONT, BACK }

/** Which side shows more of the worked muscles. */
fun bestSide(intensity: Map<Muscle, Float>): BodySide {
    val f = intensity.filterKeys { it in FRONT_MUSCLES }.values.sum()
    val b = intensity.filterKeys { it in BACK_MUSCLES }.values.sum()
    return if (b > f) BodySide.BACK else BodySide.FRONT
}

// ─────────────────────────────── rendering ───────────────────────────────

private class Palette(surface: Color, on: Color, val accent: Color) {
    val key = "${surface.toArgb()}/${on.toArgb()}/${accent.toArgb()}"
    val dark = surface.luminance() < 0.5f
    val idle = lerp(surface, on, if (dark) 0.20f else 0.13f)
    val skin = lerp(surface, on, if (dark) 0.10f else 0.07f)
    val hair = lerp(surface, on, if (dark) 0.05f else 0.30f)
    val edge = Color.Black.copy(alpha = if (dark) 0.45f else 0.12f)
    val shadow = Color.Black.copy(alpha = if (dark) 0.45f else 0.18f)
}

private fun Part.intensity(intensity: Map<Muscle, Float>) = muscles.maxOfOrNull { intensity[it] ?: 0f } ?: 0f

/**
 * Draws one side of the figure with per-region shading.
 * [lightX] (-1..1) moves the key light horizontally, used while the figure rotates.
 */
private fun DrawScope.drawFigure(side: BodySide, intensity: Map<Muscle, Float>, p: Palette, lightX: Float, glow: Boolean, zoom: Boolean = false) {
    var s = size.height / H
    var dx = (size.width - W * s) / 2f
    var dy = 0f
    if (zoom) {
        // Frame the highlighted muscles: union of their bounds plus breathing room, fitted into the canvas.
        val hit = (if (side == BodySide.FRONT) FRONT else BACK).filter { it.intensity(intensity) > 0f }
        if (hit.isNotEmpty()) {
            val r = RectF(hit.first().bounds); hit.forEach { r.union(it.bounds) }
            val pad = max(r.width(), r.height()) * 0.28f + 30f
            r.inset(-pad, -pad)
            s = minOf(size.width / r.width(), size.height / r.height())
            dx = (size.width - r.width() * s) / 2f - r.left * s
            dy = (size.height - r.height() * s) / 2f - r.top * s
        }
    }
    withTransform({ translate(dx, dy); scale(s, s, Offset.Zero) }) {
        drawOval(
            Brush.radialGradient(listOf(p.shadow, Color.Transparent), center = Offset(W / 2, 1420f), radius = 200f),
            topLeft = Offset(W / 2 - 200f, 1395f), size = Size(400f, 50f),
        )
        val parts = if (side == BodySide.FRONT) FRONT else BACK
        if (glow) drawIntoCanvas { c ->
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { maskFilter = BlurMaskFilter(22f, BlurMaskFilter.Blur.NORMAL) }
            parts.forEach { part ->
                val t = part.intensity(intensity)
                if (t > 0.25f) {
                    paint.color = p.accent.copy(alpha = 0.55f * t).toArgb()
                    c.nativeCanvas.drawPath(part.path, paint)
                }
            }
        }
        parts.forEach { part ->
            val t = part.intensity(intensity)
            val c = when {
                part.slug == "hair" -> p.hair
                part.muscles.isEmpty() -> p.skin
                t > 0f -> lerp(p.idle, p.accent, 0.35f + 0.65f * t.coerceIn(0f, 1f))
                else -> p.idle
            }
            drawPart(part, c, p, lightX)
        }
    }
}

private fun DrawScope.drawPart(part: Part, c: Color, p: Palette, lightX: Float) {
    val b = part.bounds
    val w = b.width(); val h = b.height()
    val light = lerp(c, Color.White, if (p.dark) 0.22f else 0.35f)
    val shade = lerp(c, Color.Black, if (p.dark) 0.35f else 0.18f)
    val brush = Brush.radialGradient(
        0f to light, 0.5f to c, 1f to shade,
        center = Offset(b.left + w * (0.38f + 0.25f * lightX), b.top + h * 0.3f),
        radius = max(max(w, h) * 0.85f, 1f),
    )
    drawPath(part.compose, brush)
    drawPath(part.compose, p.edge, style = Stroke(width = 2.2f))
}

private val regionCache = HashMap<Part, android.graphics.Region>()

/** The muscle under a point given in figure units (724 × 1448), topmost first. */
fun muscleAt(side: BodySide, x: Float, y: Float): Muscle? {
    val parts = if (side == BodySide.FRONT) FRONT else BACK
    val clip = android.graphics.Region(0, 0, W.toInt(), H.toInt())
    // Small tolerance so thin muscles are easy to hit.
    for (dx in listOf(0, -10, 10)) for (dy in listOf(0, -10, 10)) {
        parts.asReversed().forEach { p ->
            val m = p.muscles.firstOrNull() ?: return@forEach
            val r = regionCache.getOrPut(p) { android.graphics.Region().apply { setPath(p.path, clip) } }
            if (r.contains((x + dx).toInt(), (y + dy).toInt())) return m
        }
    }
    return null
}

/** Static figure, one side. With [onTap], tapping a muscle reports it. */
@Composable
fun BodyFigure(
    intensity: Map<Muscle, Float>, side: BodySide, modifier: Modifier = Modifier, glow: Boolean = true, accent: androidx.compose.ui.graphics.Color? = null,
    onTap: ((Muscle) -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    val ac = accent ?: cs.primary
    val palette = remember(cs.surfaceContainer, cs.onSurface, ac) { Palette(cs.surfaceContainer, cs.onSurface, ac) }
    val tap = if (onTap == null) Modifier else Modifier.pointerInput(side) {
        detectTapGestures { o ->
            val s = size.height / H
            val dx = (size.width - W * s) / 2f
            muscleAt(side, (o.x - dx) / s, o.y / s)?.let(onTap)
        }
    }
    CachedFigure(side, intensity, palette, glow, zoom = false, modifier = modifier.aspectRatio(W / H).then(tap))
}

/** Front + back side by side. With [onTap], muscles are selectable. */
@Composable
fun BodyMap(intensity: Map<Muscle, Float>, modifier: Modifier = Modifier, onTap: ((Muscle) -> Unit)? = null) {
    Row(modifier, horizontalArrangement = Arrangement.SpaceEvenly) {
        listOf(BodySide.FRONT to "Front", BodySide.BACK to "Back").forEach { (side, label) ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                BodyFigure(intensity, side, Modifier.fillMaxWidth(0.8f), onTap = onTap)
                Text(
                    label.uppercase(), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}

@Composable
fun MiniBody(intensity: Map<Muscle, Float>, modifier: Modifier = Modifier) {
    BodyFigure(intensity, bestSide(intensity), modifier.width(20.dp), glow = false)
}

private fun nearestFace(deg: Float) = (deg / 180f).roundToInt() * 180f

/**
 * Large interactive figure: drag sideways to spin it in 3D, tap (or use the toggle) to flip
 * between front and back. Starts on whichever side shows the worked muscles best.
 */
@Composable
fun BodyViewer(intensity: Map<Muscle, Float>, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val rot = remember { Animatable(if (bestSide(intensity) == BodySide.BACK) 180f else 0f) }
    val cs = MaterialTheme.colorScheme
    val palette = remember(cs.surfaceContainer, cs.onSurface, cs.primary) { Palette(cs.surfaceContainer, cs.onSurface, cs.primary) }

    fun flipTo(target: Float) = scope.launch { rot.animateTo(target, tween(650)) }

    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.fillMaxWidth().height(400.dp)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch { rot.animateTo(nearestFace(rot.value), spring(dampingRatio = 0.75f, stiffness = 120f)) }
                        },
                        onHorizontalDrag = { change, dx ->
                            change.consume()
                            scope.launch { rot.snapTo(rot.value + dx * 0.45f) }
                        },
                    )
                }
                .pointerInput(Unit) { detectTapGestures { flipTo(nearestFace(rot.value) + 180f) } },
            contentAlignment = Alignment.Center,
        ) {
            // Both faces are rendered once and cached; spinning only transforms those images, so nothing is redrawn per frame.
            BodySide.entries.forEach { s ->
                CachedFigure(
                    s, intensity, palette, glow = true, zoom = false,
                    modifier = Modifier.fillMaxHeight().aspectRatio(W / H).graphicsLayer {
                        // A flat drawing seen edge-on vanishes, so instead of a full 90° turn we
                        // narrow the figure toward a side-on silhouette and add a slight perspective tilt.
                        val rad = Math.toRadians(rot.value.toDouble())
                        val c = cos(rad).toFloat()
                        alpha = if ((c < 0) == (s == BodySide.BACK)) 1f else 0f
                        rotationY = sin(rad).toFloat() * 22f
                        cameraDistance = 12f * density
                        scaleX = 0.28f + 0.72f * kotlin.math.abs(c)
                        scaleY = 0.97f + 0.03f * kotlin.math.abs(c)
                    },
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        val showingBack by remember { androidx.compose.runtime.derivedStateOf { cos(Math.toRadians(rot.value.toDouble())) < 0 } }
        Row(
            Modifier.clip(RoundedCornerShape(50)).background(cs.surfaceContainerHighest).padding(3.dp),
        ) {
            listOf(false to "Front", true to "Back").forEach { (isBack, label) ->
                val sel = showingBack == isBack
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (sel) cs.onPrimary else cs.onSurfaceVariant,
                    modifier = Modifier.clip(RoundedCornerShape(50))
                        .background(if (sel) cs.primary else Color.Transparent)
                        .clickable { if (!sel) flipTo(nearestFace(rot.value) + 180f) }
                        .padding(horizontal = 18.dp, vertical = 7.dp),
                )
            }
        }
    }
}

/** Close-up of the highlighted muscles (the figure is zoomed and cropped to them). */
@Composable
fun ZoomedBody(intensity: Map<Muscle, Float>, modifier: Modifier = Modifier, accent: Color? = null) {
    val cs = MaterialTheme.colorScheme
    val ac = accent ?: cs.primary
    val palette = remember(cs.surfaceContainer, cs.onSurface, ac) { Palette(cs.surfaceContainer, cs.onSurface, ac) }
    val side = remember(intensity) { bestSide(intensity) }
    CachedFigure(side, intensity, palette, glow = true, zoom = true, modifier = modifier.clipToBounds())
}

// ─────────────────────────────── cached rendering ───────────────────────────────

/** Rendered figures, keyed by everything that affects the pixels. Sized by bytes (~48 MB max). */
private val figureCache = object : android.util.LruCache<String, ImageBitmap>(48 * 1024 * 1024) {
    override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
}

/** One background thread renders figures, so scrolling never waits on path drawing or blur. */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
private val renderDispatcher = kotlinx.coroutines.Dispatchers.Default.limitedParallelism(1)

private fun renderFigure(w: Int, h: Int, density: Density, side: BodySide, intensity: Map<Muscle, Float>, p: Palette, glow: Boolean, zoom: Boolean): ImageBitmap {
    val img = ImageBitmap(w, h)
    CanvasDrawScope().draw(density, LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(img), Size(w.toFloat(), h.toFloat())) {
        drawFigure(side, intensity, p, -0.4f, glow, zoom)
    }
    return img
}

/**
 * Draws a body figure from a bitmap rendered off the main thread. Each figure is drawn once per size and
 * kept in [figureCache]; afterwards it costs a single image blit, so lists of figures scroll at full frame rate.
 */
@Composable
private fun CachedFigure(side: BodySide, intensity: Map<Muscle, Float>, palette: Palette, glow: Boolean, zoom: Boolean, modifier: Modifier) {
    var px by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    val key = remember(side, intensity, palette.key, glow, zoom, px) {
        "$side|$glow|$zoom|${palette.key}|${px.width}x${px.height}|" +
            intensity.entries.sortedBy { it.key.ordinal }.joinToString(",") { "${it.key.ordinal}:${it.value}" }
    }
    // The previous figure stays on screen while a new one renders (e.g. after logging a set), so it never blanks out.
    var bmp by remember { mutableStateOf(figureCache.get(key)) }
    val fade = remember { Animatable(if (bmp != null) 1f else 0f) }
    LaunchedEffect(key) {
        figureCache.get(key)?.let { bmp = it; fade.snapTo(1f); return@LaunchedEffect }
        if (px.width > 0 && px.height > 0) {
            val w = px.width; val h = px.height
            val img = withContext(renderDispatcher) {
                figureCache.get(key) ?: renderFigure(w, h, density, side, intensity, palette, glow, zoom).also { figureCache.put(key, it) }
            }
            val first = bmp == null
            bmp = img
            if (first) fade.animateTo(1f, tween(240)) else fade.snapTo(1f)
        }
    }
    Spacer(modifier.onSizeChanged { px = it }.drawBehind { bmp?.let { drawImage(it, alpha = fade.value) } })
}
