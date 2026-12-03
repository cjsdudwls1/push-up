package com.pushuprpg.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.pushuprpg.app.R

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
    val Hot = Color(0xFFFF3D3D)
    val Hype = Color(0xFFFFE14D)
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

/** The pixel face for the big numbers and the shouts: the game's voice. Galmuri11 Bold (OFL). */
val GameFont = FontFamily(Font(R.font.galmuri11_bold))
