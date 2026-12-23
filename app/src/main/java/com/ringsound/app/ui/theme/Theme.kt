package com.ringsound.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily

val Paper = Color(0xFFF8F7F4)
val PaperRaised = Color(0xFFFBFAF8)
val Ink = Color(0xFF1F1D1B)
val InkSoft = Color(0xFF3A3632)
val Muted = Color(0xFF8C867E)
val Faint = Color(0xFFA39C93)
val Line = Color(0xFFEEEAE3)
val LineStrong = Color(0xFFE6E1D9)
val Gold = Color(0xFF9A7B4F)
val GoldDeep = Color(0xFF8A6A3E)
val LocalDot = Color(0xFF6F9486)
val LxDot = Color(0xFF6C7DA6)
val NasDot = Color(0xFFB08A5A)
val DarkBg = Color(0xFF161413)
val DarkText = Color(0xFFF1ECE6)
val Liked = Color(0xFFC9A36E)

val Serif = FontFamily.Serif
val Sans = FontFamily.SansSerif

private val scheme = lightColorScheme(
    primary = Ink,
    onPrimary = Paper,
    background = Paper,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    secondary = Gold,
)

@Composable
fun RingSoundTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, content = content)
}

fun coverColors(seed: String): List<Color> {
    val palettes = listOf(
        listOf(Color(0xFFD9A48A), Color(0xFFB8685A), Color(0xFF6E3A3C)),
        listOf(Color(0xFF8E9BB8), Color(0xFF56648A), Color(0xFF2E3654)),
        listOf(Color(0xFFB9CBBE), Color(0xFF6F9486), Color(0xFF34564C)),
        listOf(Color(0xFFE6C99A), Color(0xFFC3915A), Color(0xFF7E5432)),
        listOf(Color(0xFFC9B6CC), Color(0xFF8D7396), Color(0xFF4E3D5A)),
        listOf(Color(0xFF6C6A66), Color(0xFF3E3C3A), Color(0xFF1F1E1D)),
        listOf(Color(0xFFE3C2C4), Color(0xFFB98A95), Color(0xFF6B4A5A)),
        listOf(Color(0xFFB7C7D3), Color(0xFF7790A6), Color(0xFF3D5066)),
        listOf(Color(0xFFD8D2C4), Color(0xFFA79E8C), Color(0xFF5F584B)),
    )
    val index = (seed.hashCode().ushr(1)) % palettes.size
    return palettes[index]
}
