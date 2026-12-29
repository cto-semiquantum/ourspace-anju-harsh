package com.ourspace.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val OledBackground = Color(0xFF040814)
val OledCard = Color(0xFF0B1220)
val PurpleAccent = Color(0xFF9D7BFF)
val PinkAccent = Color(0xFFF48FB1)
val BlueAccent = PurpleAccent
val TextPrimary = Color(0xFFF5F7FF)
val TextSecondary = Color(0xFF9AA8C7)

private val OurSpaceColorScheme = darkColorScheme(
    primary = PurpleAccent,
    secondary = PinkAccent,
    background = OledBackground,
    surface = OledCard,
    surfaceVariant = OledCard,
    onPrimary = OledBackground,
    onSecondary = OledBackground,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    onSurfaceVariant = TextSecondary,
)

@Composable
fun OurSpaceTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = OurSpaceColorScheme,
        content = content
    )
}
