package com.irontrack.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Palette inspired by Fitness Park: bright yellow on black.
val FpYellow = Color(0xFFFFDD00)
val FpYellowDim = Color(0xFF8C7A00)
val FpBlack = Color(0xFF000000)
val FpSurface = Color(0xFF141414)
val FpSurfaceHigh = Color(0xFF222222)
val FpSurfaceHighest = Color(0xFF2E2E2E)
val FpTextDim = Color(0xFFA6A6A6)
val ProgressGreen = Color(0xFF3DDC84)
val ProgressRed = Color(0xFFFF5A5F)

private val colors = darkColorScheme(
    primary = FpYellow,
    onPrimary = FpBlack,
    primaryContainer = FpYellow,
    onPrimaryContainer = FpBlack,
    secondary = FpYellow,
    onSecondary = FpBlack,
    secondaryContainer = FpSurfaceHighest,
    onSecondaryContainer = FpYellow,
    tertiary = FpYellow,
    background = FpBlack,
    onBackground = Color.White,
    surface = FpSurface,
    onSurface = Color.White,
    surfaceVariant = FpSurfaceHigh,
    onSurfaceVariant = FpTextDim,
    surfaceContainerLowest = FpBlack,
    surfaceContainerLow = FpSurface,
    surfaceContainer = FpSurface,
    surfaceContainerHigh = FpSurfaceHigh,
    surfaceContainerHighest = FpSurfaceHighest,
    outline = Color(0xFF3D3D3D),
    outlineVariant = Color(0xFF2A2A2A),
    error = ProgressRed,
)

private val base = Typography()
private val typography = base.copy(
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Black),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Black),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Black, letterSpacing = 0.5.sp),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.Bold),
    labelLarge = base.labelLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
)

val LabelCaps = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp, color = FpTextDim)

@Composable
fun IronTrackTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = typography, content = content)
}
