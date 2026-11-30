package com.acrofree.pdfstudio.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val AcroRed = Color(0xFFE1251B)
val AcroDarkChrome = Color(0xFF242424)
val AcroDarkSurface = Color(0xFF1C1C1C)
val AcroWorkspaceDark = Color(0xFF323639)

private val DarkColors = darkColorScheme(
    primary = AcroRed,
    onPrimary = Color.White,
    surface = AcroDarkChrome,
    background = AcroWorkspaceDark,
    onSurface = Color(0xFFF3F4F6),
    onBackground = Color(0xFFF3F4F6)
)

private val LightColors = lightColorScheme(
    primary = AcroRed,
    onPrimary = Color.White,
    surface = Color.White,
    background = Color(0xFFE5E7EB),
    onSurface = Color(0xFF111827),
    onBackground = Color(0xFF111827)
)

@Composable
fun AcroFreeTheme(darkTheme: Boolean = true, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
