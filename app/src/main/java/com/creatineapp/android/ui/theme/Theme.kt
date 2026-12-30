package com.creatineapp.android.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val EmeraldPrimaryDark = Color(0xFF00D09C)
val EmeraldPrimaryLight = Color(0xFF007F63)
val CyanSecondaryDark = Color(0xFF38BDF8)
val CyanSecondaryLight = Color(0xFF0284C7)
val AmberWarning = Color(0xFFF59E0B)
val CoralMissedDark = Color(0xFFF87171)
val CoralMissedLight = Color(0xFFDC2626)

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldPrimaryDark,
    onPrimary = Color(0xFF002117),
    primaryContainer = Color(0xFF004D3B),
    onPrimaryContainer = Color(0xFF9EF7DC),
    secondary = CyanSecondaryDark,
    onSecondary = Color(0xFF002B40),
    secondaryContainer = Color(0xFF0C3B54),
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = AmberWarning,
    onTertiary = Color(0xFF2B1900),
    tertiaryContainer = Color(0xFF472C00),
    onTertiaryContainer = Color(0xFFFDE68A),
    error = CoralMissedDark,
    onError = Color(0xFF3A0A0A),
    errorContainer = Color(0xFF521818),
    onErrorContainer = Color(0xFFFECACA),
    background = Color(0xFF0B1215),
    onBackground = Color(0xFFE6F1F5),
    surface = Color(0xFF0B1215),
    onSurface = Color(0xFFE6F1F5),
    surfaceVariant = Color(0xFF1A2830),
    onSurfaceVariant = Color(0xFF9FB4BF),
    surfaceContainerLow = Color(0xFF10191D),
    surfaceContainer = Color(0xFF121D22),
    surfaceContainerHigh = Color(0xFF1A2830),
    surfaceContainerHighest = Color(0xFF23343E),
    outline = Color(0xFF344A56),
    outlineVariant = Color(0xFF22333D)
)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCEF7EA),
    onPrimaryContainer = Color(0xFF002117),
    secondary = CyanSecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD8F0FE),
    onSecondaryContainer = Color(0xFF002A40),
    tertiary = Color(0xFFB45309),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF451A03),
    error = CoralMissedLight,
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
    background = Color(0xFFF4F8F7),
    onBackground = Color(0xFF102026),
    surface = Color(0xFFF4F8F7),
    onSurface = Color(0xFF102026),
    surfaceVariant = Color(0xFFE0ECE9),
    onSurfaceVariant = Color(0xFF465E66),
    surfaceContainerLow = Color(0xFFF9FCFB),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFEEF4F2),
    surfaceContainerHighest = Color(0xFFE4EDEA),
    outline = Color(0xFFACC0BD),
    outlineVariant = Color(0xFFD1DFDC)
)

private val CreatineTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 30.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.25).sp
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 21.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium
    )
)

@Composable
fun CreatineTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = CreatineTypography,
        content = content
    )
}
