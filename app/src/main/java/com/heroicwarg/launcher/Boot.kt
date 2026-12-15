package com.heroicwarg.launcher

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val BOOT_LINES = listOf(
    "HEROICWARG HUD v1.0 // BOOT",
    "",
    "[ OK ] init kernel modules",
    "[ OK ] mount /dev/warg0",
    "[ OK ] link battery telemetry",
    "[ OK ] open network interfaces",
    "[ OK ] sync atmospheric feed",
    "[ OK ] index installed processes",
    "[ OK ] load ascii art cache",
    "[ OK ] calibrate display matrix",
    "",
    "> ACCESS GRANTED. WELCOME BACK.",
)

/** A short fake boot log shown when the launcher starts. Tap to skip. */
@Composable
fun BootSequence(onDone: () -> Unit) {
    var lines by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (lines < BOOT_LINES.size) {
            delay(110)
            lines++
        }
        delay(500)
        onDone()
    }
    Column(
        Modifier
            .fillMaxSize()
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onDone() },
        verticalArrangement = Arrangement.Center,
    ) {
        BOOT_LINES.take(lines).forEachIndexed { i, line ->
            Text(
                line + if (i == lines - 1) " █" else "",
                style = Hud.text(if (i == 0) 15.sp else 12.sp, bold = i == 0 || line.startsWith(">")),
            )
        }
    }
}
