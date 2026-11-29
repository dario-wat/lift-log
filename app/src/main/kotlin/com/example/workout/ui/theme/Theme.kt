package com.example.workout.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val Colors =
  darkColorScheme(
    primary = Palette.Accent,
    onPrimary = Palette.OnAccent,
    primaryContainer = Palette.Accent.copy(alpha = 0.18f),
    onPrimaryContainer = Palette.AccentSoft,
    secondary = Palette.AccentSoft,
    onSecondary = Palette.OnAccent,
    secondaryContainer = Palette.SurfaceHigher,
    onSecondaryContainer = Palette.TextPrimary,
    tertiary = Palette.AccentSoft,
    background = Palette.Background,
    onBackground = Palette.TextPrimary,
    surface = Palette.Background,
    onSurface = Palette.TextPrimary,
    surfaceVariant = Palette.SurfaceHigh,
    onSurfaceVariant = Palette.TextSecondary,
    surfaceContainerLowest = Palette.Background,
    surfaceContainerLow = Palette.Surface,
    surfaceContainer = Palette.Surface,
    surfaceContainerHigh = Palette.SurfaceHigh,
    surfaceContainerHighest = Palette.SurfaceHigher,
    surfaceBright = Palette.SurfaceHigher,
    outline = Palette.Outline,
    outlineVariant = Palette.Outline,
    error = Palette.Danger,
  )

private val AppShapes =
  Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

/** The app is dark only (by design). */
@Composable
fun WorkoutTheme(content: @Composable () -> Unit) {
  MaterialTheme(colorScheme = Colors, typography = Typography, shapes = AppShapes, content = content)
}
