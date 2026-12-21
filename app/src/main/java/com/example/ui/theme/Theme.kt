package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

val LocalSudokuBoardColors = staticCompositionLocalOf {
    boardColorsFor(AppThemeStyle.PAPER_INK)
}

val PureSudokuShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PureSudokuTheme(
    themeStyle: AppThemeStyle = AppThemeStyle.PAPER_INK,
    content: @Composable () -> Unit
) {
    val colorScheme = colorSchemeFor(themeStyle)
    val boardColors = boardColorsFor(themeStyle)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !themeStyle.isDark
                controller.isAppearanceLightNavigationBars = !themeStyle.isDark
            }
        }
    }

    CompositionLocalProvider(LocalSudokuBoardColors provides boardColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PureSudokuTypography,
            shapes = PureSudokuShapes,
            content = content
        )
    }
}
