package com.frigate.tv.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF4FC3F7),           // Frigate Blue
    onPrimary = Color(0xFF001F26),
    primaryContainer = Color(0xFF004B6B),
    onPrimaryContainer = Color(0xFFC4E9F9),
    secondary = Color(0xFF81D4FA),
    onSecondary = Color(0xFF003344),
    secondaryContainer = Color(0xFF004C5E),
    onSecondaryContainer = Color(0xFFB2EBF2),
    tertiary = Color(0xFFFFAB40),          // Amber for alerts
    onTertiary = Color(0xFF332200),
    tertiaryContainer = Color(0xFF4E3B00),
    onTertiaryContainer = Color(0xFFFFE082),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0D1117),        // Dark background
    onBackground = Color(0xFFE6EDF3),
    surface = Color(0xFF161B22),
    onSurface = Color(0xFFE6EDF3),
    surfaceVariant = Color(0xFF21262D),
    onSurfaceVariant = Color(0xFF8B949E),
    outline = Color(0xFF30363D),
    outlineVariant = Color(0xFF21262D),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFFE6EDF3),
    inverseOnSurface = Color(0xFF0D1117),
    inversePrimary = Color(0xFF006D94)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF006D94),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC4E9F9),
    onPrimaryContainer = Color(0xFF002030),
    secondary = Color(0xFF006874),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFB2EBF2),
    onSecondaryContainer = Color(0xFF001F26),
    tertiary = Color(0xFF7A4F00),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFE082),
    onTertiaryContainer = Color(0xFF241800),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFAFAFA),
    onBackground = Color(0xFF1C1B1F),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1C1B1F),
    surfaceVariant = Color(0xFFE0E3E8),
    onSurfaceVariant = Color(0xFF44474B),
    outline = Color(0xFF74777B),
    outlineVariant = Color(0xFFC4C7CC),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFF303030),
    inverseOnSurface = Color(0xFFFFFFFF),
    inversePrimary = Color(0xFF4FC3F7)
)

@Composable
fun FrigateTVTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}

// Custom shapes for TV
val AppShapes = androidx.compose.material3.Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

// Custom typography for TV (larger text for 10ft UI)
private fun tvTextStyle(
    fontSize: Int,
    lineHeight: Int,
    fontWeight: FontWeight = FontWeight.Normal,
    letterSpacing: Double = 0.0
) = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = fontWeight,
    fontSize = fontSize.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing.sp
)

val AppTypography = androidx.compose.material3.Typography(
    displayLarge = tvTextStyle(57, 64, letterSpacing = -0.25),
    displayMedium = tvTextStyle(45, 52),
    displaySmall = tvTextStyle(36, 44),
    headlineLarge = tvTextStyle(32, 40),
    headlineMedium = tvTextStyle(28, 36),
    headlineSmall = tvTextStyle(24, 32),
    titleLarge = tvTextStyle(22, 28, fontWeight = FontWeight.Medium),
    titleMedium = tvTextStyle(16, 24, fontWeight = FontWeight.Medium, letterSpacing = 0.15),
    titleSmall = tvTextStyle(14, 20, fontWeight = FontWeight.Medium, letterSpacing = 0.1),
    labelLarge = tvTextStyle(14, 20, fontWeight = FontWeight.Medium, letterSpacing = 0.1),
    labelMedium = tvTextStyle(12, 16, fontWeight = FontWeight.Medium, letterSpacing = 0.5),
    labelSmall = tvTextStyle(11, 16, fontWeight = FontWeight.Medium, letterSpacing = 0.5),
    bodyLarge = tvTextStyle(16, 24, letterSpacing = 0.5),
    bodyMedium = tvTextStyle(14, 20, letterSpacing = 0.25),
    bodySmall = tvTextStyle(12, 16, letterSpacing = 0.4)
)