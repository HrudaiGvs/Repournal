package com.liftbook.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.liftbook.app.R

// ── Palette: near-black canvas with a few vivid, mixed accents ──
val Ink = Color(0xFF050507)
val Coral = Color(0xFFFF375F)    // primary
val Amber = Color(0xFFFF9F0A)
val Violet = Color(0xFFBF5AF2)
val Indigo = Color(0xFF5E5CE6)
val Cyan = Color(0xFF64D2FF)
val Lime = Color(0xFFB6F03C)
val Mint = Color(0xFF30D158)

val Positive = Mint
val Negative = Color(0xFFFF453A)

/** Brand gradients. */
object Gradients {
    val Hot = listOf(Coral, Color(0xFFFF6A3D), Amber)
    val Cool = listOf(Indigo, Violet)
    val Ice = listOf(Cyan, Indigo)
    val Fresh = listOf(Lime, Mint)
    fun hot() = Brush.linearGradient(Hot)
    fun cool() = Brush.linearGradient(Cool)
}

private val Dark = darkColorScheme(
    primary = Coral,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF3A0F1C),
    onPrimaryContainer = Color(0xFFFFB3C2),
    secondary = Cyan,
    onSecondary = Color(0xFF00141C),
    secondaryContainer = Color(0xFF1C1C22),
    onSecondaryContainer = Color(0xFFF2F2F7),
    tertiary = Violet,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF2A1638),
    onTertiaryContainer = Color(0xFFE7C6FA),
    background = Ink,
    onBackground = Color(0xFFF5F5F7),
    surface = Ink,
    onSurface = Color(0xFFF5F5F7),
    surfaceVariant = Color(0xFF1C1C21),
    onSurfaceVariant = Color(0xFF8E8E96),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0C0C0F),
    surfaceContainer = Color(0xFF121216),
    surfaceContainerHigh = Color(0xFF1A1A1F),
    surfaceContainerHighest = Color(0xFF242429),
    outline = Color(0xFF38383F),
    outlineVariant = Color(0xFF1F1F25),
    inverseSurface = Color(0xFFF5F5F7),
    inverseOnSurface = Color(0xFF121216),
    inversePrimary = Coral,
    error = Negative,
)

// Geist (SIL Open Font License), variable weight, bundled in res/font.
@OptIn(ExperimentalTextApi::class)
private fun geist(w: Int) = Font(R.font.geist, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))

@OptIn(ExperimentalTextApi::class)
val Geist = FontFamily(geist(300), geist(400), geist(500), geist(600), geist(700), geist(800))

/** Kept for call sites that want the "display" face (headings, big numbers). */
val Display = Geist

private fun t(size: Double, weight: FontWeight, line: Int, spacing: Double = 0.0) =
    TextStyle(fontFamily = Geist, fontSize = size.sp, fontWeight = weight, lineHeight = line.sp, letterSpacing = spacing.sp)

private val AppTypography = Typography(
    displayLarge = t(54.0, FontWeight.Bold, 58, -2.0),
    displayMedium = t(44.0, FontWeight.Bold, 48, -1.6),
    displaySmall = t(36.0, FontWeight.Bold, 40, -1.2),
    headlineLarge = t(34.0, FontWeight.Bold, 40, -1.1),
    headlineMedium = t(28.0, FontWeight.Bold, 34, -0.8),
    headlineSmall = t(23.0, FontWeight.SemiBold, 28, -0.5),
    titleLarge = t(20.0, FontWeight.SemiBold, 25, -0.4),
    titleMedium = t(16.0, FontWeight.SemiBold, 22, -0.2),
    titleSmall = t(14.0, FontWeight.SemiBold, 20, -0.1),
    bodyLarge = t(16.0, FontWeight.Normal, 23, -0.1),
    bodyMedium = t(14.0, FontWeight.Normal, 20),
    bodySmall = t(12.5, FontWeight.Normal, 17),
    labelLarge = t(14.0, FontWeight.SemiBold, 18),
    labelMedium = t(12.0, FontWeight.Medium, 16),
    labelSmall = t(11.0, FontWeight.SemiBold, 14, 0.9),
)

@Composable
fun LiftbookTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Dark, typography = AppTypography, content = content)
}
