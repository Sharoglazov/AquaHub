package com.aquacontrol.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Aqua = Color(0xFF00838F)
private val AquaLight = Color(0xFF4FB3BF)
private val AquaDark = Color(0xFF005662)
private val Coral = Color(0xFFFF7043)

private val LightColors = lightColorScheme(
    primary = Aqua,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB2EBF2),
    onPrimaryContainer = AquaDark,
    secondary = Color(0xFF4DB6AC),
    tertiary = Coral,
    background = Color(0xFFF5FBFC),
    surface = Color.White,
    error = Color(0xFFD32F2F),
)

private val DarkColors = darkColorScheme(
    primary = AquaLight,
    onPrimary = Color(0xFF00363D),
    primaryContainer = AquaDark,
    onPrimaryContainer = Color(0xFFB2EBF2),
    secondary = Color(0xFF80CBC4),
    tertiary = Coral,
    background = Color(0xFF0E1516),
    surface = Color(0xFF15201F),
    error = Color(0xFFEF9A9A),
)

@Composable
fun AquaControlTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
