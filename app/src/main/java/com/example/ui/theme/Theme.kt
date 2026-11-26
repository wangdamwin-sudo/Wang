package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkStudioScheme = darkColorScheme(
    primary = ElectricViolet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF28204D),
    onPrimaryContainer = Color(0xFFE7DEFF),
    secondary = NeonCyan,
    onSecondary = Color(0xFF06131A),
    secondaryContainer = Color(0xFF0E2C36),
    onSecondaryContainer = Color(0xFFB3F7FF),
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    error = CoralError,
    onError = Color.White,
    outline = BorderSubtle
)

val WangShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun WangAITheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkStudioScheme,
        typography = WangTypography,
        shapes = WangShapes,
        content = content
    )
}
