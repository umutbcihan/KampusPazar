package com.kampuspazar.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kampuspazar.app.R

// ---------------------------------------------------------------- Renk paleti
object Palette {
    val Emerald = Color(0xFF059669)
    val EmeraldDark = Color(0xFF047857)
    val Teal = Color(0xFF0D9488)
    val Mint = Color(0xFFD1FAE5)
    val Ink = Color(0xFF0F172A)
    val Slate = Color(0xFF64748B)
    val Line = Color(0xFFE2E8F0)
    val Canvas = Color(0xFFF5F7FA)
    val Amber = Color(0xFFF59E0B)
    val AmberSoft = Color(0xFFFEF3C7)
    val Live = Color(0xFF22C55E)
    val Danger = Color(0xFFE11D48)
    val Heart = Color(0xFFEF4444)

    /** Marka gradyanı: giriş ekranı, profil başlığı, tanıtım kartı. */
    val BrandGradient = Brush.linearGradient(listOf(Color(0xFF047857), Color(0xFF059669), Color(0xFF14B8A6)))
}

private val LightColors = lightColorScheme(
    primary = Palette.Emerald,
    onPrimary = Color.White,
    primaryContainer = Palette.Mint,
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = Palette.Ink,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF1F5F9),
    onSecondaryContainer = Palette.Ink,
    tertiary = Palette.Amber,
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = Palette.AmberSoft,
    onTertiaryContainer = Color(0xFF78350F),
    // Alışveriş uygulamalarındaki gibi temiz beyaz zemin; fotoğraflar öne çıksın.
    background = Color.White,
    onBackground = Palette.Ink,
    surface = Color.White,
    onSurface = Palette.Ink,
    surfaceVariant = Color(0xFFEEF2F6),
    onSurfaceVariant = Palette.Slate,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFEDF1F5),
    surfaceContainerHighest = Color(0xFFE7ECF1),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Palette.Line,
    error = Palette.Danger,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF881337),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF34D399),
    onPrimary = Color(0xFF022C22),
    primaryContainer = Color(0xFF065F46),
    onPrimaryContainer = Palette.Mint,
    secondary = Color(0xFFF1F5F9),
    onSecondary = Palette.Ink,
    secondaryContainer = Color(0xFF1E293B),
    onSecondaryContainer = Color(0xFFF1F5F9),
    tertiary = Color(0xFFFBBF24),
    tertiaryContainer = Color(0xFF78350F),
    onTertiaryContainer = Palette.AmberSoft,
    background = Color(0xFF0B1120),
    surface = Color(0xFF0B1120),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainerLowest = Color(0xFF111827),
    surfaceContainerLow = Color(0xFF131C2E),
    surfaceContainer = Color(0xFF172033),
    surfaceContainerHigh = Color(0xFF1E293B),
    surfaceContainerHighest = Color(0xFF273449),
    outline = Color(0xFF475569),
    outlineVariant = Color(0xFF1E293B),
    error = Color(0xFFFB7185),
)

// ---------------------------------------------------------------- Tipografi
@OptIn(ExperimentalTextApi::class)
private fun jakarta(weight: Int) = Font(
    R.font.plus_jakarta_sans,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

val Jakarta = FontFamily(jakarta(400), jakarta(500), jakarta(600), jakarta(700), jakarta(800))

private fun TextStyle.j(weight: FontWeight, spacing: TextUnit = letterSpacing) =
    copy(fontFamily = Jakarta, fontWeight = weight, letterSpacing = spacing)

private val base = Typography()
private val AppTypography = Typography(
    displayLarge = base.displayLarge.j(FontWeight.ExtraBold, (-1.5).sp),
    displayMedium = base.displayMedium.j(FontWeight.ExtraBold, (-1).sp),
    displaySmall = base.displaySmall.j(FontWeight.ExtraBold, (-0.8).sp),
    headlineLarge = base.headlineLarge.j(FontWeight.ExtraBold, (-0.8).sp),
    headlineMedium = base.headlineMedium.j(FontWeight.ExtraBold, (-0.6).sp),
    headlineSmall = base.headlineSmall.j(FontWeight.Bold, (-0.4).sp),
    titleLarge = base.titleLarge.j(FontWeight.Bold, (-0.3).sp),
    titleMedium = base.titleMedium.j(FontWeight.Bold, (-0.1).sp),
    titleSmall = base.titleSmall.j(FontWeight.SemiBold),
    bodyLarge = base.bodyLarge.j(FontWeight.Normal, 0.sp),
    bodyMedium = base.bodyMedium.j(FontWeight.Normal, 0.sp),
    bodySmall = base.bodySmall.j(FontWeight.Normal, 0.sp),
    labelLarge = base.labelLarge.j(FontWeight.SemiBold, 0.sp),
    labelMedium = base.labelMedium.j(FontWeight.SemiBold, 0.sp),
    labelSmall = base.labelSmall.j(FontWeight.Medium, 0.sp),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun KampusPazarTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
