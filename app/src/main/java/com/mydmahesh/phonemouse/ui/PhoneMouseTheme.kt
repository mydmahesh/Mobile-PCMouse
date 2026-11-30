package com.mydmahesh.phonemouse.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val darkColors = darkColorScheme(
    primary = Color(0xFFA8C7FA),
    onPrimary = Color(0xFF062E6F),
    primaryContainer = Color(0xFF284777),
    onPrimaryContainer = Color(0xFFD6E2FF),
    secondary = Color(0xFFBEC6DC),
    onSecondary = Color(0xFF283042),
    background = Color(0xFF0F141C),
    onBackground = Color(0xFFE1E6F0),
    surface = Color(0xFF171D27),
    onSurface = Color(0xFFE1E6F0),
    surfaceVariant = Color(0xFF262D38),
    onSurfaceVariant = Color(0xFFB8C1D3),
    outline = Color(0xFF525D6D),
)

private val lightColors = lightColorScheme(
    primary = Color(0xFF315DA8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8E2FF),
    onPrimaryContainer = Color(0xFF0C1C3B),
    secondary = Color(0xFF555F72),
    onSecondary = Color.White,
    background = Color(0xFFF7F8FC),
    onBackground = Color(0xFF191C23),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF191C23),
    surfaceVariant = Color(0xFFE7EAF2),
    onSurfaceVariant = Color(0xFF444A57),
    outline = Color(0xFF747B89),
)

@Composable
fun PhoneMouseTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) darkColors else lightColors,
        content = content,
    )
}
