package com.heroicwarg.launcher

import android.content.Context
import android.content.Intent
import androidx.core.graphics.drawable.toBitmap

/** One launchable app on the phone. */
data class AppEntry(val label: String, val packageName: String, val activityName: String)

/** Reads every app that has a launcher icon, sorted by name. */
fun loadApps(context: Context): List<AppEntry> {
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val pm = context.packageManager
    @Suppress("DEPRECATION")
    val found = pm.queryIntentActivities(intent, 0)
    return found
        .map {
            AppEntry(
                label = it.loadLabel(pm).toString(),
                packageName = it.activityInfo.packageName,
                activityName = it.activityInfo.name,
            )
        }
        .filter { it.packageName != context.packageName }
        .sortedBy { it.label.lowercase() }
}

fun launchApp(context: Context, app: AppEntry) {
    val intent = Intent(Intent.ACTION_MAIN)
        .addCategory(Intent.CATEGORY_LAUNCHER)
        .setClassName(app.packageName, app.activityName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
    runCatching { context.startActivity(intent) }
}

/** Loads an app's launcher icon as a bitmap, or null if it can't be read. */
fun loadIcon(context: Context, app: AppEntry, sizePx: Int): android.graphics.Bitmap? = runCatching {
    context.packageManager
        .getActivityIcon(android.content.ComponentName(app.packageName, app.activityName))
        .toBitmap(sizePx, sizePx)
}.getOrNull()
