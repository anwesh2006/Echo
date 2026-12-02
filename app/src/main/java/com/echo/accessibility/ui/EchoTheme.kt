package com.echo.accessibility.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

internal val Ink = Color(0xFF0E131A)
internal val Panel = Color(0xFF161F2A)
internal val Line = Color(0xFF374655)
internal val Paper = Color(0xFFF2F7FC)
internal val Muted = Color(0xFFACBAC9)
internal val Mint = Color(0xFFA1F3D6)
internal val MintDark = Color(0xFF173D34)
internal val Gold = Color(0xFFFFD18B)
internal val Rose = Color(0xFFFFA6B4)

private val echoColors = darkColorScheme(
    primary = Mint,
    onPrimary = Color(0xFF102920),
    primaryContainer = MintDark,
    onPrimaryContainer = Mint,
    background = Ink,
    onBackground = Paper,
    surface = Panel,
    onSurface = Paper,
    onSurfaceVariant = Muted,
    outline = Line,
    error = Rose,
)

@Composable
fun EchoTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = echoColors, content = content)
}
