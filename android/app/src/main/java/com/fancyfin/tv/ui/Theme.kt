package com.fancyfin.tv.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.fancyfin.tv.R

/** The Blocks design system: flat solid colours, nothing translucent. */
object Blocks {
    val Ground = Color(0xFF0D0C0B)
    val Cream = Color(0xFFFFF3E6)
    val Tomato = Color(0xFFD9512C)
    val Ember = Color(0xFF1B0D08)
    val Paper = Color(0xFFE8DCC3)
    val Ink = Color(0xFF1B1A16)
    val Ocean = Color(0xFF23586E)
    val Teal = Color(0xFF1F7F86)
    val Charcoal = Color(0xFF2B2A27)
    val Soot = Color(0xFF1D1B19)
    val Ice = Color(0xFFCFE3E8)
    val Mist = Color(0xFFE6FBFB)
    val Sand = Color(0xFFBDB6A6)
    val Stone = Color(0xFF8D877A)
    val Line = Color(0xFF3A3833)
    val Warn = Color(0xFFF2A07A)
    /** Colours for the picture-less tiles, in the order they repeat. */
    val Tiles = listOf(Tomato, Ocean, Teal, Paper, Charcoal)
    fun onTile(c: Color): Color = if (c == Paper) Ink else Cream
}

/** Big Shoulders, the one typeface of the Blocks look. */
val BlocksFont = FontFamily(
    Font(R.font.bigshoulders_medium, FontWeight.Normal),
    Font(R.font.bigshoulders_medium, FontWeight.Medium),
    Font(R.font.bigshoulders_bold, FontWeight.SemiBold),
    Font(R.font.bigshoulders_bold, FontWeight.Bold),
    Font(R.font.bigshoulders_extrabold, FontWeight.ExtraBold),
    Font(R.font.bigshoulders_extrabold, FontWeight.Black),
)

/** Pills and circles are square in the Blocks look. */
fun pillShape(): RoundedCornerShape = RoundedCornerShape(if (UiSettings.blocks) 0 else 50)

/** Blocks labels are capitals. */
fun String.caps(): String = if (UiSettings.blocks) uppercase() else this

/** The colours used everywhere. In the Blocks look they are the fixed Blocks colours; otherwise they follow Settings. */
object Palette {
    val Background: Color get() = if (UiSettings.blocks) Blocks.Ground else UiSettings.background.color
    val Text: Color get() = if (UiSettings.blocks) Blocks.Cream else Color(0xFFF5F6F8)
    val TextMuted: Color get() = if (UiSettings.blocks) Blocks.Sand else Color(0xFFA6ACB8)
    val Accent: Color get() = if (UiSettings.blocks) Blocks.Tomato else UiSettings.accent.color
    val GlassFill: Color get() = if (UiSettings.blocks) Blocks.Charcoal else Color.White.copy(alpha = UiSettings.glass.fill)
    val GlassFillStrong: Color get() = if (UiSettings.blocks) Blocks.Line else Color.White.copy(alpha = UiSettings.glass.strong)
    val GlassEdge: Color get() = if (UiSettings.blocks) Color.Transparent else Color(0x40FFFFFF)
    /** The big floating panels (side menu, dialogs). */
    val Panel: Color get() = if (UiSettings.blocks) Blocks.Soot else Palette.Background.copy(alpha = UiSettings.glass.panel)
    val Scrim = Color(0xE6000000)
}
