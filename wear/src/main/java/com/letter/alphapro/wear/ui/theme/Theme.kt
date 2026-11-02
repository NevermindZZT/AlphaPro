package com.letter.alphapro.wear.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Sony Alpha Brand Colors & High Contrast Watch Palette
val SonyOrange = Color(0xFFE85A19)
val SonyOrangeDark = Color(0xFFB8420E)
val WatchBackground = Color(0xFF000000)
val WatchSurface = Color(0xFF16181D)
val WatchSurfaceVariant = Color(0xFF222630)
val FocusGreen = Color(0xFF34C759)
val RecordingRed = Color(0xFFFF3B30)

private val DarkColorScheme = darkColorScheme(
    primary = SonyOrange,
    onPrimary = Color.White,
    primaryContainer = SonyOrangeDark,
    onPrimaryContainer = Color.White,
    background = WatchBackground,
    onBackground = Color.White,
    surface = WatchSurface,
    onSurface = Color.White,
    surfaceVariant = WatchSurfaceVariant,
    onSurfaceVariant = Color(0xFFA0A6B2)
)

@Composable
fun AlphaWearTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        content = content
    )
}
