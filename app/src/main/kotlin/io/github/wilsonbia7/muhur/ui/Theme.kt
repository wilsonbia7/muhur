package io.github.wilsonbia7.muhur.ui

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class Palette(
    val background: Color,
    val card: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val line: Color,
    val track: Color,
    val pressed: Color,
    val success: Color = Color(0xFF1B8553),
    val hero: Color = Color(0xFF2563E0),
    val onAccent: Color = Color.White,
)

private val Light = Palette(
    background = Color(0xFFF3F3F6),
    card = Color.White,
    text = Color(0xFF111214),
    muted = Color(0xFF63656C),
    accent = Color(0xFF2F74F5),
    line = Color(0xFFEBEBEF),
    track = Color(0xFFBDBEC6),
    pressed = Color(0x14000000),
)

private val Dark = Palette(
    background = Color.Black,
    card = Color(0xFF18181B),
    text = Color(0xFFF5F5F7),
    muted = Color(0xFFA0A1A8),
    accent = Color(0xFF3F80F7),
    line = Color(0xFF2A2A2E),
    track = Color(0xFF5C5D65),
    pressed = Color(0x1FFFFFFF),
)

val LocalPalette = staticCompositionLocalOf { Light }

@Composable
fun MuhurTheme(content: @Composable () -> Unit) {
    val palette = if (isSystemInDarkTheme()) Dark else Light
    CompositionLocalProvider(
        LocalPalette provides palette,
        LocalIndication provides PressIndication(palette.pressed),
        content = content,
    )
}
