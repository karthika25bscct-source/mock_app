package com.tyretrack.app.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF006C50),
    secondary = Color(0xFFB85C00),
    tertiary = Color(0xFF4F5B92)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF64DBB7),
    secondary = Color(0xFFFFB77A),
    tertiary = Color(0xFFBAC3FF)
)

@Composable
fun TyreTrackTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) DarkColors else LightColors, content = content)
}
