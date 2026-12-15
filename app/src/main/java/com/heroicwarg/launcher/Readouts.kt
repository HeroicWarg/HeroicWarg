package com.heroicwarg.launcher

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.abs

/** Everything the home screen panels show, gathered in one place. */
data class HudData(
    val usage: UsageInfo?,
    val battery: BatteryInfo?,
    val net: NetInfo?,
    val env: EnvInfo?,
    val locationGranted: Boolean,
    val onRequestLocation: () -> Unit,
)

private val small get() = Hud.text(10.sp)
private val dim get() = Hud.text(10.sp, Hud.RedDim)

@Composable
fun NetworkReadout(net: NetInfo?) {
    Column {
        if (net == null) {
            Text("SCANNING...", style = dim)
            return@Column
        }
        Text(net.kind, style = Hud.text(11.sp, bold = true), maxLines = 1)
        if (net.kind == "MOBILE DATA" && net.carrier != null) {
            Text(net.carrier.uppercase(), style = dim, maxLines = 1)
        }
        Text("↓ ${rate(net.downKBs)}  ↑ ${rate(net.upKBs)}", style = small, maxLines = 1)
    }
}

private fun rate(kbs: Long) =
    if (kbs >= 1024) String.format(Locale.US, "%.1fM", kbs / 1024f) else "${kbs}K"

@Composable
fun BatteryReadout(b: BatteryInfo?) {
    Column {
        if (b == null) {
            Text("READING...", style = dim)
            return@Column
        }
        val bars = (b.percent / 10).coerceIn(0, 10)
        Text("[" + "|".repeat(bars) + "-".repeat(10 - bars) + "]", style = small, maxLines = 1)
        Text(
            "${b.percent}%" + if (b.charging) " CHG" else "",
            style = Hud.text(11.sp, bold = true),
            maxLines = 1,
        )
        Text(String.format(Locale.US, "TEMP %.1f°C", b.tempC), style = dim, maxLines = 1)
    }
}

@Composable
fun LocationReadout(data: HudData) {
    Column {
        if (!data.locationGranted) {
            Text(
                "TAP TO GRANT",
                style = Hud.text(11.sp, bold = true),
                modifier = Modifier.clickable(onClick = data.onRequestLocation),
            )
            return@Column
        }
        val env = data.env
        if (env == null) {
            Text("ACQUIRING FIX...", style = dim)
            return@Column
        }
        Text((env.place ?: "UNKNOWN").uppercase(), style = Hud.text(11.sp, bold = true), maxLines = 1)
        Text(coord(env.lat, 'N', 'S') + " " + coord(env.lon, 'E', 'W'), style = dim, maxLines = 1)
    }
}

private fun coord(v: Double, pos: Char, neg: Char) =
    String.format(Locale.US, "%.2f%c", abs(v), if (v >= 0) pos else neg)
