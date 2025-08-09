package com.mkfunproj.mobilemkch.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme()
private val OledColors = darkColorScheme(
    background = Color.Black,
    surface = Color.Black
)

@Composable
fun MobileMkchTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    oled: Boolean = false,
    content: @Composable () -> Unit
) {
    val colors = if (oled) OledColors else DarkColors
    MaterialTheme(
        colorScheme = colors,
        typography = Typography,
        shapes = Shapes,
        content = content
    )
}


