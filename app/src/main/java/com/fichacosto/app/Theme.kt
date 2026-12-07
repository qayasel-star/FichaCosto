package com.fichacosto.app

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Identidad de marca: tinta, esmeralda y oro. */
object Brand {
    val Void = Color(0xFF05090A)
    val Mint = Color(0xFF34E3B5)
    val Cost = Color(0xFF1FB59A)
    val Tax = Color(0xFF8FA3B8)
    val Ink = Color(0xFF071A17)
    val EmeraldDeep = Color(0xFF064E45)
    val Emerald = Color(0xFF0F766E)
    val Gold = Color(0xFFE3B64F)
    val GoldLight = Color(0xFFF6D77C)
    val hero = Brush.linearGradient(listOf(Ink, EmeraldDeep, Emerald))
    val badge = Brush.linearGradient(listOf(Emerald, EmeraldDeep))
}

/** Inter para el texto y Inter Display para títulos y cifras grandes (licencia SIL OFL 1.1). */
val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold)
)

val Display = FontFamily(
    Font(R.font.interdisplay_light, FontWeight.Light),
    Font(R.font.interdisplay_semibold, FontWeight.SemiBold),
    Font(R.font.interdisplay_bold, FontWeight.Bold),
    Font(R.font.interdisplay_extrabold, FontWeight.ExtraBold)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF0F766E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF134E4A),
    secondary = Color(0xFF475569),
    secondaryContainer = Color(0xFFE2E8F0),
    onSecondaryContainer = Color(0xFF0F172A),
    tertiary = Color(0xFFB45309),
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF78350F),
    background = Color(0xFFF4F7F6),
    onBackground = Color(0xFF0F172A),
    surface = Color.White,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFEAF0EE),
    onSurfaceVariant = Color(0xFF52606D),
    outline = Color(0xFF94A3B8),
    outlineVariant = Color(0xFFDDE5E2),
    error = Color(0xFFDC2626)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF34E3B5),
    onPrimary = Color(0xFF042F2E),
    primaryContainer = Color(0xFF115E59),
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = Color(0xFF94A3B8),
    secondaryContainer = Color(0xFF1E293B),
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = Color(0xFFFCD34D),
    tertiaryContainer = Color(0xFF78350F),
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = Color(0xFF05090A),
    onBackground = Color(0xFFE2E8F0),
    surface = Color(0xFF0D1513),
    onSurface = Color(0xFFE2E8F0),
    surfaceVariant = Color(0xFF16201D),
    onSurfaceVariant = Color(0xFF9AA8A4),
    outline = Color(0xFF475569),
    outlineVariant = Color(0xFF1F2B27),
    error = Color(0xFFF87171)
)

private val b = Typography()
private fun TextStyle.inter() = copy(fontFamily = Inter)
private fun TextStyle.disp() = copy(fontFamily = Display)

private val AppTypography = Typography(
    displayLarge = b.displayLarge.disp(),
    displayMedium = b.displayMedium.disp(),
    displaySmall = b.displaySmall.disp(),
    headlineLarge = b.headlineLarge.disp().copy(fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum", letterSpacing = (-0.5).sp),
    headlineMedium = b.headlineMedium.disp().copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineSmall = b.headlineSmall.disp().copy(fontWeight = FontWeight.SemiBold),
    titleLarge = b.titleLarge.disp().copy(fontWeight = FontWeight.SemiBold),
    titleMedium = b.titleMedium.inter().copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
    titleSmall = b.titleSmall.inter().copy(fontWeight = FontWeight.SemiBold),
    bodyLarge = b.bodyLarge.inter(),
    bodyMedium = b.bodyMedium.inter(),
    bodySmall = b.bodySmall.inter(),
    labelLarge = b.labelLarge.inter().copy(fontWeight = FontWeight.Medium),
    labelMedium = b.labelMedium.inter().copy(fontWeight = FontWeight.Medium),
    labelSmall = b.labelSmall.inter().copy(fontWeight = FontWeight.Medium)
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FichaTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
