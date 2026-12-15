package com.heroicwarg.launcher

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Color themes. Each has a bright main color, a dim one for labels, and a faint one for backgrounds. */
enum class HudTheme(val main: Color, val dim: Color, val faint: Color) {
    RED(Color(0xFFFF1A3C), Color(0xFF7A0F1E), Color(0xFF2A060C)),
    GREEN(Color(0xFF33FF66), Color(0xFF15702C), Color(0xFF06240D)),
    CYAN(Color(0xFF22E6FF), Color(0xFF0E6673), Color(0xFF052226)),
    AMBER(Color(0xFFFFB000), Color(0xFF7A5400), Color(0xFF2A1C00)),
    PURPLE(Color(0xFFC04BFF), Color(0xFF5A1F7A), Color(0xFF1E0A2A)),
}

/**
 * Shared colors and text styles for the HUD look. Colors follow the chosen
 * theme; the screen redraws automatically when the theme changes.
 */
object Hud {
    var theme by mutableStateOf(HudTheme.RED)
    var glow by mutableStateOf(true)

    val Red: Color get() = theme.main
    val RedDim: Color get() = theme.dim
    val RedFaint: Color get() = theme.faint
    val Background = Color(0xFF050505)

    fun text(size: TextUnit = 13.sp, color: Color = Red, bold: Boolean = false) = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontSize = size,
        color = color,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        shadow = if (glow) Shadow(color = color.copy(alpha = 0.7f), blurRadius = 12f) else null,
    )
}

/** A bordered HUD box with a small title label, like the panels in the sketch. */
@Composable
fun HudPanel(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(modifier.border(1.dp, Hud.RedDim).padding(6.dp)) {
        Text(title.uppercase(), style = Hud.text(10.sp, Hud.RedDim))
        Box(Modifier.padding(top = 4.dp).fillMaxSize().clipToBounds()) { content() }
    }
}
