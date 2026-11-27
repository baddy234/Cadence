package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val ObsidianStudioColorScheme = darkColorScheme(
    primary = StudioIndigo,
    onPrimary = StudioWhite,
    primaryContainer = IndigoContainer,
    onPrimaryContainer = IndigoSoft,
    secondary = IndigoGlow,
    onSecondary = ObsidianVoid,
    secondaryContainer = MutedSurface,
    onSecondaryContainer = ZincPrimary,
    tertiary = StudioEmerald,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = StudioWhite,
    surface = StudioCarbon,
    onSurface = StudioWhite,
    surfaceVariant = ElevatedSurface,
    onSurfaceVariant = ZincMuted,
    surfaceContainerLowest = OledBlack,
    surfaceContainerLow = ObsidianVoid,
    surfaceContainer = StudioCarbon,
    surfaceContainerHigh = ElevatedSurface,
    surfaceContainerHighest = MutedSurface,
    outline = StrongBorder,
    outlineVariant = HairlineBorder,
    error = StudioCrimson,
    onError = Color.White,
    errorContainer = CrimsonContainer,
    onErrorContainer = StudioWhite
)

private val CadenceShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun CadenceTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = false
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = ObsidianStudioColorScheme,
        typography = CadenceTypography,
        shapes = CadenceShapes,
        content = content
    )
}
