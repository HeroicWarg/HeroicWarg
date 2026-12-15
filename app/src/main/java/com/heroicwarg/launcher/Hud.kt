package com.heroicwarg.launcher

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

/** Shared colors and text styles for the red-on-black HUD look. */
object Hud {
    val Red = Color(0xFFFF1A3C)
    val RedDim = Color(0xFF7A0F1E)
    val RedFaint = Color(0xFF2A060C)
    val Background = Color(0xFF050505)

    fun text(size: TextUnit = 13.sp, color: Color = Red, bold: Boolean = false) = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontSize = size,
        color = color,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        shadow = Shadow(color = color.copy(alpha = 0.7f), blurRadius = 12f),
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
