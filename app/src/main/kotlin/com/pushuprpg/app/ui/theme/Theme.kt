package com.pushuprpg.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** One dark look for the whole app: black, white, and one accent for what to tap. */
object AppColors {
    val Background = Color(0xFF0B0B0F)
    val Surface = Color(0xFF17171D)
    val SurfaceHigh = Color(0xFF22222A)
    val Accent = Color(0xFF3DDC84)
    val OnAccent = Color(0xFF07130C)
    val Text = Color(0xFFF2F2F5)
    val TextDim = Color(0xFF9A9AA6)
    val Gold = Color(0xFFFFC83D)
    val Silver = Color(0xFFD6DCE4)
    val Bronze = Color(0xFFE09A62)
    val Scrim = Color(0xB3000000)
}

private val scheme = darkColorScheme(
    primary = AppColors.Accent,
    onPrimary = AppColors.OnAccent,
    background = AppColors.Background,
    onBackground = AppColors.Text,
    surface = AppColors.Surface,
    onSurface = AppColors.Text,
    surfaceVariant = AppColors.SurfaceHigh,
    onSurfaceVariant = AppColors.TextDim,
)

@Composable
fun PushupTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, content = content)
}
