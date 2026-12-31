package com.nan.driveautobackup.ui.components

import android.app.Activity
import android.os.Build
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.nan.driveautobackup.ui.theme.*

/**
 * Draws a fixed colored overlay behind the status bar that animates
 * from [startColor] (green) → [endColor] (background) based on scroll progress.
 * Also switches status bar icon color at the threshold.
 *
 * Usage: Place this as an overlay ON TOP of the LazyColumn inside a Box.
 *
 * @param lazyListState The scroll state of the LazyColumn
 * @param greenHeightDp The height of the green header area in dp
 * @param startColor The initial color (green/primary)
 * @param endColor The final color when scrolled (surface/background)
 * @param isDarkTheme Whether the app is in dark mode
 */
@Composable
fun StatusBarScrollEffect(
    lazyListState: LazyListState,
    greenHeightDp: Float,
    startColor: Color,
    endColor: Color,
    isDarkTheme: Boolean
) {
    val density = LocalDensity.current
    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    // Read offsets during drawing. Only compose again when the icon contrast changes.
    val threshold = with(density) { (greenHeightDp.dp.toPx() - statusBarHeight.toPx()).coerceAtLeast(1f) }
    val progress = remember(lazyListState, threshold) {
        derivedStateOf {
            if (lazyListState.firstVisibleItemIndex > 0) 1f
            else (lazyListState.firstVisibleItemScrollOffset / threshold).coerceIn(0f, 1f)
        }
    }
    val darkIcons by remember(progress, isDarkTheme) {
        derivedStateOf { !isDarkTheme && progress.value > 0.5f }
    }
    val view = LocalView.current
    LaunchedEffect(view, darkIcons) {
        if (!view.isInEditMode && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = darkIcons
        }
    }

    // Fixed overlay behind status bar area
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(statusBarHeight)
            .drawBehind { drawRect(lerp(startColor, endColor, progress.value)) }
    )
}
