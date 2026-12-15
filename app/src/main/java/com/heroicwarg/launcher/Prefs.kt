package com.heroicwarg.launcher

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Your settings, kept on the phone and loaded when the launcher starts. */
object Prefs {
    private var sp: SharedPreferences? = null

    var scanLines by mutableStateOf(true)
        private set
    var bootSequence by mutableStateOf(true)
        private set
    var hidden by mutableStateOf<Set<String>>(emptySet())
        private set

    fun load(context: Context) {
        val p = context.getSharedPreferences("hud", Context.MODE_PRIVATE)
        sp = p
        Hud.theme = runCatching { HudTheme.valueOf(p.getString("theme", "RED")!!) }.getOrDefault(HudTheme.RED)
        Hud.glow = p.getBoolean("glow", true)
        scanLines = p.getBoolean("scanLines", true)
        bootSequence = p.getBoolean("boot", true)
        hidden = p.getStringSet("hidden", emptySet())!!.toSet()
    }

    fun saveTheme(t: HudTheme) { Hud.theme = t; sp?.edit()?.putString("theme", t.name)?.apply() }
    fun saveGlow(on: Boolean) { Hud.glow = on; sp?.edit()?.putBoolean("glow", on)?.apply() }
    fun saveScanLines(on: Boolean) { scanLines = on; sp?.edit()?.putBoolean("scanLines", on)?.apply() }
    fun saveBootSequence(on: Boolean) { bootSequence = on; sp?.edit()?.putBoolean("boot", on)?.apply() }

    fun toggleHidden(app: AppEntry) {
        val key = app.packageName + "/" + app.activityName
        hidden = if (key in hidden) hidden - key else hidden + key
        sp?.edit()?.putStringSet("hidden", hidden)?.apply()
    }

    fun isHidden(app: AppEntry) = (app.packageName + "/" + app.activityName) in hidden
}
