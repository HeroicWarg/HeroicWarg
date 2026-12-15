package com.heroicwarg.launcher

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Process
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Calendar

/** One app's activity today. */
data class AppUsage(val packageName: String, val label: String, val foregroundMs: Long, val lastUsed: Long)

/** Today's usage, sorted by most recently used. Null until Usage Access is granted. */
data class UsageInfo(val apps: List<AppUsage>) {
    val totalMs: Long get() = apps.sumOf { it.foregroundMs }
    val topByTime: List<AppUsage> get() = apps.sortedByDescending { it.foregroundMs }
}

fun hasUsageAccess(context: Context): Boolean {
    val ops = context.getSystemService(AppOpsManager::class.java) ?: return false
    val mode = ops.unsafeCheckOpNoThrow(
        AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName,
    )
    return mode == AppOpsManager.MODE_ALLOWED
}

fun openUsageAccessSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

/**
 * Polls today's usage: every 3 s while waiting for permission (so the panel
 * lights up right after you grant it), then every 30 s.
 */
@Composable
fun rememberUsage(apps: List<AppEntry>): UsageInfo? {
    val context = LocalContext.current
    val info by produceState(LiveCache.usage, apps) {
        val labels = apps.associate { it.packageName to it.label }
        while (true) {
            if (hasUsageAccess(context)) {
                value = withContext(Dispatchers.IO) { readToday(context, labels) }
                LiveCache.usage = value
                delay(30_000)
            } else {
                value = null
                delay(3_000)
            }
        }
    }
    return info
}

/** Adds up foreground time per app since midnight from the raw resume/pause events. */
private fun readToday(context: Context, labels: Map<String, String>): UsageInfo {
    val usm = context.getSystemService(UsageStatsManager::class.java)
    val now = System.currentTimeMillis()
    val midnight = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val total = HashMap<String, Long>()
    val last = HashMap<String, Long>()
    val openSince = HashMap<String, Long>()

    val events = usm?.queryEvents(midnight, now)
    val e = UsageEvents.Event()
    while (events != null && events.hasNextEvent()) {
        events.getNextEvent(e)
        val pkg = e.packageName ?: continue
        when (e.eventType) {
            UsageEvents.Event.ACTIVITY_RESUMED -> {
                if (pkg !in openSince) openSince[pkg] = e.timeStamp
                last[pkg] = e.timeStamp
            }
            UsageEvents.Event.ACTIVITY_PAUSED, UsageEvents.Event.ACTIVITY_STOPPED -> {
                openSince.remove(pkg)?.let { start ->
                    total[pkg] = (total[pkg] ?: 0L) + (e.timeStamp - start)
                }
                last[pkg] = e.timeStamp
            }
        }
    }
    // Anything still open counts up to now.
    openSince.forEach { (pkg, start) -> total[pkg] = (total[pkg] ?: 0L) + (now - start) }

    val list = last.keys
        .filter { it != context.packageName && it in labels } // only real, launchable apps
        .map { AppUsage(it, labels.getValue(it), total[it] ?: 0L, last.getValue(it)) }
        .sortedByDescending { it.lastUsed }
    return UsageInfo(list)
}

fun formatDuration(ms: Long): String {
    val min = ms / 60_000
    return when {
        min >= 60 -> "${min / 60}h ${min % 60}m"
        min >= 1 -> "${min}m"
        else -> "${ms / 1000}s"
    }
}
