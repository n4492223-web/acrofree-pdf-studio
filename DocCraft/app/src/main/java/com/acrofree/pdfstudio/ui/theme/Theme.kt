package com.acrofree.pdfstudio.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val AcroRed = Color(0xFFE1251B)
val ObsidianChrome = Color(0xFF09090B)
val ExecutiveSlate = Color(0xFF1E1E1E)
val ObsidianCanvas = Color(0xFF000000)

private val DarkColors = darkColorScheme(
    primary = AcroRed,
    onPrimary = Color.White,
    surface = ObsidianChrome,
    surfaceVariant = ExecutiveSlate,
    background = ObsidianCanvas,
    onSurface = Color(0xFFFAFAFA),
    onBackground = Color(0xFFFAFAFA)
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
