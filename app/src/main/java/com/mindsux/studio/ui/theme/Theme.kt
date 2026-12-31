package com.mindsux.studio.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val ObsidianBg = Color(0xFF09090F)
val SurfaceDark = Color(0xFF12121D)
val SurfaceElevated = Color(0xFF1A1A29)
val SurfaceBorder = Color(0xFF28283D)
val PurplePrimary = Color(0xFF8B5CF6)
val PurpleGlow = Color(0xFFA855F7)
val BlueAccent = Color(0xFF38BDF8)
val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFF94A3B8)
val SuccessGreen = Color(0xFF10B981)
val DangerRed = Color(0xFFEF4444)
val WarningAmber = Color(0xFFF59E0B)

private val MindSuXColorScheme = darkColorScheme(
    primary = PurplePrimary,
    onPrimary = Color.White,
    secondary = BlueAccent,
    onSecondary = Color.Black,
    tertiary = PurpleGlow,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = SurfaceBorder,
    error = DangerRed
)

@Composable
fun MindSuXTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MindSuXColorScheme,
        content = content
    )
}
