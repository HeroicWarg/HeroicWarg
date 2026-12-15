package com.heroicwarg.launcher

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.os.BatteryManager
import android.os.Build
import android.telephony.TelephonyManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Last readings, kept for as long as the launcher process lives, so panels show
 * real values immediately when the screen is rebuilt instead of "SCANNING...".
 */
object LiveCache {
    var battery: BatteryInfo? = null
    var net: NetInfo? = null
    var env: EnvInfo? = null
    var envAt: Long = 0L
    var usage: UsageInfo? = null
}

// ---------- Battery ----------

data class BatteryInfo(val percent: Int, val charging: Boolean, val tempC: Float)

@Composable
fun rememberBattery(): BatteryInfo? {
    val context = LocalContext.current
    val info by produceState(LiveCache.battery) {
        while (true) {
            // ACTION_BATTERY_CHANGED is "sticky": registering with a null receiver
            // just returns the latest battery state.
            val i = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if (i != null) {
                val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                val status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                value = BatteryInfo(
                    percent = level * 100 / scale,
                    charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL,
                    tempC = i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f,
                )
                LiveCache.battery = value
            }
            delay(10_000)
        }
    }
    return info
}

// ---------- Network ----------

data class NetInfo(val kind: String, val carrier: String?, val downKBs: Long, val upKBs: Long)

@Composable
fun rememberNetwork(): NetInfo? {
    val context = LocalContext.current
    val info by produceState(LiveCache.net) {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val tm = context.getSystemService(TelephonyManager::class.java)
        var lastRx = TrafficStats.getTotalRxBytes()
        var lastTx = TrafficStats.getTotalTxBytes()
        val stepMs = 2000L
        var first = true
        while (true) {
            // First reading right away (speeds read 0 until the next one).
            if (!first) delay(stepMs)
            first = false
            val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
            val kind = when {
                caps == null -> "OFFLINE"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "WI-FI"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "MOBILE DATA"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
                else -> "ONLINE"
            }
            val rx = TrafficStats.getTotalRxBytes()
            val tx = TrafficStats.getTotalTxBytes()
            val down = ((rx - lastRx).coerceAtLeast(0) * 1000 / stepMs) / 1024
            val up = ((tx - lastTx).coerceAtLeast(0) * 1000 / stepMs) / 1024
            lastRx = rx
            lastTx = tx
            val carrier = tm?.networkOperatorName?.takeIf { it.isNotBlank() }
            value = NetInfo(kind, carrier, down, up)
            LiveCache.net = value
        }
    }
    return info
}

// ---------- Location + weather ----------

data class EnvInfo(
    val lat: Double,
    val lon: Double,
    val place: String?,
    val tempC: Double?,
    val weather: String?,
)

/** Location (city name) and current weather, refreshed every 15 minutes. */
@Composable
fun rememberEnvironment(locationGranted: Boolean): EnvInfo? {
    val context = LocalContext.current
    val info by produceState(LiveCache.env, locationGranted) {
        if (!locationGranted) return@produceState
        // Reuse a recent reading instead of fetching again right away.
        val age = System.currentTimeMillis() - LiveCache.envAt
        if (LiveCache.env != null && age < 15 * 60_000L) delay(15 * 60_000L - age)
        while (true) {
            val loc = currentLocation(context)
            if (loc != null) {
                // Keep the last known city name if the lookup fails this time.
                val place = cityName(context, loc.latitude, loc.longitude) ?: LiveCache.env?.place
                val wx = fetchWeather(loc.latitude, loc.longitude)
                value = EnvInfo(loc.latitude, loc.longitude, place, wx?.first, wx?.second)
                LiveCache.env = value
                LiveCache.envAt = System.currentTimeMillis()
            }
            delay(if (loc == null) 60_000 else 15 * 60_000L)
        }
    }
    return info
}

@SuppressLint("MissingPermission")
private suspend fun currentLocation(context: Context): Location? {
    val lm = context.getSystemService(LocationManager::class.java) ?: return null
    val providers = listOf(
        LocationManager.NETWORK_PROVIDER,
        LocationManager.GPS_PROVIDER,
        LocationManager.PASSIVE_PROVIDER,
    )
    // Ask for a fresh fix first (Android 11+), then fall back to the last known one.
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val provider = providers.firstOrNull { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }
        if (provider != null) {
            val fresh = withTimeoutOrNull(15_000) {
                suspendCancellableCoroutine<Location?> { cont ->
                    val signal = android.os.CancellationSignal()
                    cont.invokeOnCancellation { signal.cancel() }
                    runCatching {
                        lm.getCurrentLocation(provider, signal, ContextCompat.getMainExecutor(context)) {
                            if (cont.isActive) cont.resume(it)
                        }
                    }.onFailure { if (cont.isActive) cont.resume(null) }
                }
            }
            if (fresh != null) return fresh
        }
    }
    return providers
        .mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
        .maxByOrNull { it.time }
}

private suspend fun cityName(context: Context, lat: Double, lon: Double): String? =
    withContext(Dispatchers.IO) {
        runCatching {
            @Suppress("DEPRECATION")
            val a = Geocoder(context, Locale.getDefault()).getFromLocation(lat, lon, 1)?.firstOrNull()
            a?.locality ?: a?.subAdminArea ?: a?.adminArea
        }.getOrNull()
    }

/** Current temperature and a short condition word, from the free Open-Meteo API (no key). */
private suspend fun fetchWeather(lat: Double, lon: Double): Pair<Double, String>? =
    withContext(Dispatchers.IO) {
        runCatching {
            val url = URL(
                String.format(
                    Locale.US,
                    "https://api.open-meteo.com/v1/forecast?latitude=%.2f&longitude=%.2f&current=temperature_2m,weather_code",
                    lat, lon,
                )
            )
            val conn = url.openConnection() as HttpURLConnection
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
            try {
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val cur = JSONObject(body).getJSONObject("current")
                cur.getDouble("temperature_2m") to weatherWord(cur.getInt("weather_code"))
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

private fun weatherWord(code: Int) = when (code) {
    0 -> "CLEAR"
    1, 2 -> "PARTLY CLOUDY"
    3 -> "OVERCAST"
    45, 48 -> "FOG"
    in 51..57 -> "DRIZZLE"
    in 61..67 -> "RAIN"
    in 71..77 -> "SNOW"
    in 80..82 -> "SHOWERS"
    85, 86 -> "SNOW SHOWERS"
    in 95..99 -> "STORM"
    else -> "--"
}
