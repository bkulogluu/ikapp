package com.example.ikapp.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val IkappLightColorScheme = lightColorScheme(
    primary = PrimaryCoral,
    onPrimary = Color.White,
    primaryContainer = PrimaryCoralSoft,
    onPrimaryContainer = InkPrimary,
    secondary = AccentLavender,
    onSecondary = InkPrimary,
    secondaryContainer = SurfacePill,
    onSecondaryContainer = InkPrimary,
    tertiary = AccentBlush,
    onTertiary = InkPrimary,
    background = BackgroundBottom,
    onBackground = InkPrimary,
    surface = SurfaceCard,
    onSurface = InkPrimary,
    surfaceVariant = SurfacePill,
    onSurfaceVariant = InkSecondary,
    outline = DividerSoft,
    error = ErrorRose,
    onError = Color.White
)

private val IkappDarkColorScheme = darkColorScheme(
    primary = PrimaryCoral,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF4A2631),
    onPrimaryContainer = DarkInkPrimary,
    secondary = Color(0xFF433054),
    onSecondary = DarkInkPrimary,
    background = DarkBackgroundBottom,
    onBackground = DarkInkPrimary,
    surface = DarkSurfaceCard,
    onSurface = DarkInkPrimary,
    surfaceVariant = Color(0xFF392B41),
    onSurfaceVariant = DarkInkSecondary,
    outline = Color(0xFF4D3B56),
    error = Color(0xFFFF8694),
    onError = Color(0xFF2D0D13)
)

@Composable
fun IkappTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) IkappDarkColorScheme else IkappLightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
