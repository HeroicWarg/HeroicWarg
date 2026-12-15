package com.heroicwarg.launcher

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Settings: theme, effects, permissions and hidden apps.
 * [resumeTick] changes each time you come back to the launcher, so permission
 * statuses refresh after you grant something in Android's Settings.
 */
@Composable
fun SettingsScreen(
    apps: List<AppEntry>,
    data: HudData,
    resumeTick: Int,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val usageOk = remember(resumeTick) { hasUsageAccess(context) }
    val isHome = remember(resumeTick) { isDefaultHome(context) }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Row(
                Modifier.fillMaxWidth().border(1.dp, Hud.Red).padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("root@heroicwarg:~$ config", style = Hud.text(13.sp), modifier = Modifier.weight(1f))
                Text("[X]", style = Hud.text(13.sp, bold = true), modifier = Modifier.clickable(onClick = onClose))
            }
        }

        item { Section("Color theme") }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                HudTheme.entries.forEach { t ->
                    Column(
                        Modifier
                            .clickable { Prefs.saveTheme(t) }
                            .padding(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier
                                .size(36.dp)
                                .border(if (Hud.theme == t) 2.dp else 1.dp, if (Hud.theme == t) t.main else t.dim)
                                .padding(5.dp)
                                .background(t.main)
                        )
                        Text(t.name, style = Hud.text(9.sp, t.main))
                    }
                }
            }
        }

        item { Section("Effects") }
        item { Toggle("Scan lines", Prefs.scanLines) { Prefs.saveScanLines(!Prefs.scanLines) } }
        item { Toggle("Text glow", Hud.glow) { Prefs.saveGlow(!Hud.glow) } }
        item { Toggle("Boot sequence on start", Prefs.bootSequence) { Prefs.saveBootSequence(!Prefs.bootSequence) } }

        item { Section("Permissions") }
        item {
            PermissionRow("Default home app", isHome) {
                context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
        item { PermissionRow("Location (weather)", data.locationGranted, data.onRequestLocation) }
        item { PermissionRow("Usage access (screen time)", usageOk) { openUsageAccessSettings(context) } }
        item {
            Text(
                "> open all app permissions",
                style = Hud.text(12.sp, Hud.RedDim),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { openAppDetails(context) }
                    .padding(vertical = 10.dp),
            )
        }

        item { Section("Hidden apps (tap to hide or show)") }
        items(apps, key = { "hide:" + it.packageName + "/" + it.activityName }) { app ->
            val hidden = Prefs.isHidden(app)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { Prefs.toggleHidden(app) }
                    .padding(vertical = 8.dp),
            ) {
                Text(if (hidden) "[H] " else "[ ] ", style = Hud.text(13.sp, bold = hidden))
                Text(
                    app.label,
                    style = Hud.text(13.sp, if (hidden) Hud.RedDim else Hud.Red),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun Section(title: String) {
    Text(
        "// " + title.uppercase(),
        style = Hud.text(11.sp, Hud.RedDim),
        modifier = Modifier.padding(top = 18.dp, bottom = 6.dp),
    )
}

@Composable
private fun Toggle(label: String, on: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(vertical = 10.dp),
    ) {
        Text(if (on) "[X] " else "[ ] ", style = Hud.text(14.sp, bold = true))
        Text(label.uppercase(), style = Hud.text(14.sp))
    }
}

@Composable
private fun PermissionRow(label: String, granted: Boolean, onGrant: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = !granted, onClick = onGrant)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label.uppercase(), style = Hud.text(13.sp), modifier = Modifier.weight(1f))
        Text(
            if (granted) "[ GRANTED ]" else "[ GRANT > ]",
            style = Hud.text(12.sp, if (granted) Hud.RedDim else Hud.Red, bold = !granted),
        )
    }
}

fun isDefaultHome(context: Context): Boolean =
    context.getSystemService(RoleManager::class.java)?.isRoleHeld(RoleManager.ROLE_HOME) == true

private fun openAppDetails(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
