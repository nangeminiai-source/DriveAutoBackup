package com.nan.driveautobackup.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = LightAppColors.primary,
    secondary = LightAppColors.primaryDark,
    tertiary = LightAppColors.success,
    background = LightAppColors.background,
    surface = LightAppColors.card,
    surfaceTint = Color.White,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = LightAppColors.foreground,
    onSurface = LightAppColors.foreground,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkAppColors.primary,
    secondary = DarkAppColors.primaryDark,
    tertiary = DarkAppColors.success,
    background = DarkAppColors.background,
    surface = DarkAppColors.card,
    surfaceTint = DarkAppColors.card,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = DarkAppColors.foreground,
    onSurface = DarkAppColors.foreground,
)

@Composable
fun DriveAutoBackupTheme(
    themeMode: String = "system", // "system", "light", "dark"
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme() // "system" follows device
    }
    
    val appColors = if (darkTheme) DarkAppColors else LightAppColors
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            
            // Enable edge-to-edge: content draws behind status bar
            WindowCompat.setDecorFitsSystemWindows(window, false)
            
            // Transparent status bar — background color comes from screen content
            window.statusBarColor = Color.Transparent.toArgb()
            
            // Default: white status bar icons (for green-header main screens)
            // Legal/overlay screens override this per-screen
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
            }
        }
    }

    CompositionLocalProvider(LocalAppColors provides appColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content
        )
    }
}
