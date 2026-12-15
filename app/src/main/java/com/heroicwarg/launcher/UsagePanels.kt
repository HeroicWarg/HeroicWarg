package com.heroicwarg.launcher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
private fun GrantUsagePrompt() {
    val context = LocalContext.current
    Column(Modifier.clickable { openUsageAccessSettings(context) }) {
        Text("ACCESS DENIED", style = Hud.text(11.sp, bold = true))
        Text("> tap, then allow HeroicWarg", style = Hud.text(10.sp, Hud.RedDim))
        Text("  under Usage access", style = Hud.text(10.sp, Hud.RedDim))
    }
}

/** Ring chart of today's screen time split by top apps, with bars underneath. */
@Composable
fun ScreenTimeReadout(usage: UsageInfo?) {
    if (usage == null) {
        GrantUsagePrompt()
        return
    }
    val total = usage.totalMs.coerceAtLeast(1)
    val top = usage.topByTime.take(3).filter { it.foregroundMs > 0 }
    val shades = listOf(Hud.Red, Hud.Red.copy(alpha = 0.6f), Hud.Red.copy(alpha = 0.35f))

    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(72.dp)) {
                val stroke = 7.dp.toPx()
                val inset = stroke / 2
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawArc(Hud.RedFaint, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
                var start = -90f
                top.forEachIndexed { i, app ->
                    val sweep = 360f * app.foregroundMs / total
                    drawArc(shades[i], start, sweep - 2f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
                    start += sweep
                }
            }
            Text(formatDuration(usage.totalMs), style = Hud.text(11.sp, bold = true))
        }
        Spacer(Modifier.height(4.dp))
        top.forEachIndexed { i, app ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .width(6.dp)
                        .height(8.dp)
                        .background(shades[i])
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    app.label,
                    style = Hud.text(9.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(formatDuration(app.foregroundMs), style = Hud.text(9.sp, Hud.RedDim))
            }
            // Bar showing this app's share of today's total
            Box(Modifier.fillMaxWidth().height(2.dp).background(Hud.RedFaint)) {
                Box(
                    Modifier
                        .fillMaxWidth(app.foregroundMs.toFloat() / total)
                        .fillMaxHeight()
                        .background(shades[i])
                )
            }
        }
    }
}

/** A "ps"-style list of the apps you used most recently today. */
@Composable
fun ProcessesReadout(usage: UsageInfo?) {
    if (usage == null) {
        GrantUsagePrompt()
        return
    }
    val clock = SimpleDateFormat("HH:mm", Locale.getDefault())
    val now = System.currentTimeMillis()
    Column {
        Row {
            Text("TIME  STAT  PROCESS", style = Hud.text(9.sp, Hud.RedDim), modifier = Modifier.weight(1f))
            Text("TODAY", style = Hud.text(9.sp, Hud.RedDim))
        }
        usage.apps.take(8).forEach { app ->
            val stat = if (now - app.lastUsed < 5 * 60_000) "ACT " else "IDLE"
            Row {
                Text(
                    "${clock.format(Date(app.lastUsed))}  $stat  ${app.label.lowercase().replace(' ', '_')}",
                    style = Hud.text(10.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(formatDuration(app.foregroundMs), style = Hud.text(10.sp, Hud.RedDim))
            }
        }
        if (usage.apps.isEmpty()) Text("> no activity yet today", style = Hud.text(10.sp, Hud.RedDim))
    }
}
