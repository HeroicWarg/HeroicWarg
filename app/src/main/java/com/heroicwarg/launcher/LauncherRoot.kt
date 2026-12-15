package com.heroicwarg.launcher

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import kotlin.math.roundToInt
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private enum class Screen { BOOT, HOME, DRAWER, SETTINGS }

/** The boot log plays once each time the launcher process starts, not on every return home. */
private var bootShown = false

@Composable
fun LauncherRoot() {
    val context = LocalContext.current
    remember { Prefs.load(context) }
    var screen by remember {
        mutableStateOf(if (Prefs.bootSequence && !bootShown) Screen.BOOT else Screen.HOME)
    }
    var locationGranted by remember { mutableStateOf(hasLocation(context)) }
    val askLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        locationGranted = it
    }
    // Ask for location once the boot log has finished.
    LaunchedEffect(screen == Screen.BOOT) {
        if (screen != Screen.BOOT && !locationGranted) {
            askLocation.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    // Each time you return to the launcher: refresh the app list and permission statuses.
    var resumeTick by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        resumeTick++
        locationGranted = hasLocation(context)
        onPauseOrDispose { }
    }

    // Live data lives here so it survives switching screens.
    val apps = remember(resumeTick) { loadApps(context) }
    val data = HudData(
        usage = rememberUsage(apps),
        battery = rememberBattery(),
        net = rememberNetwork(),
        env = rememberEnvironment(locationGranted),
        locationGranted = locationGranted,
        onRequestLocation = { askLocation.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
    )
    // Back returns to the home screen; on the home screen itself it does nothing.
    BackHandler { if (screen != Screen.BOOT) screen = Screen.HOME }

    Box(
        Modifier
            .fillMaxSize()
            .background(Hud.Background)
            .then(if (Prefs.scanLines) Modifier.scanLines() else Modifier)
            .safeDrawingPadding()
            .padding(8.dp)
    ) {
        when (screen) {
            Screen.BOOT -> BootSequence(onDone = {
                bootShown = true
                screen = Screen.HOME
            })
            Screen.HOME -> HomeScreen(
                data,
                apps,
                onOpenDrawer = { screen = Screen.DRAWER },
                onOpenSettings = { screen = Screen.SETTINGS },
            )
            Screen.DRAWER -> AppDrawer(
                apps.filterNot(Prefs::isHidden),
                onClose = { screen = Screen.HOME },
                onOpenSettings = { screen = Screen.SETTINGS },
            )
            Screen.SETTINGS -> SettingsScreen(apps, data, resumeTick, onClose = { screen = Screen.HOME })
        }
    }
}

private fun hasLocation(context: android.content.Context) =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

/** Faint horizontal lines over everything for a CRT feel. */
private fun Modifier.scanLines() = drawWithContent {
    drawContent()
    var y = 0f
    while (y < size.height) {
        drawLine(Hud.RedFaint.copy(alpha = 0.35f), Offset(0f, y), Offset(size.width, y), 1f)
        y += 4.dp.toPx()
    }
}

@Composable
private fun rememberNow(): LocalDateTime {
    val now by produceState(LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            delay(1000)
        }
    }
    return now
}

/** The home screen, following the sketched layout. Hold anywhere to open settings. */
@Composable
private fun HomeScreen(
    data: HudData,
    apps: List<AppEntry>,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val now = rememberNow()
    Column(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (dragAmount < -30) onOpenDrawer()
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(onLongPress = { onOpenSettings() })
            }
    ) {
        // Top bar: Date | Time | Weather
        Row(
            Modifier.fillMaxWidth().border(1.dp, Hud.Red).padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(now.format(DateTimeFormatter.ofPattern("EEE dd MMM")).uppercase(), style = Hud.text(13.sp))
            Text(now.format(DateTimeFormatter.ofPattern("HH:mm:ss")), style = Hud.text(24.sp, bold = true))
            val env = data.env
            Text(
                if (env?.tempC != null) "${env.tempC.roundToInt()}°C ${env.weather}" else "WX --",
                style = Hud.text(12.sp),
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(6.dp))

        Row(Modifier.weight(1f).fillMaxWidth()) {
            // Main column
            Column(Modifier.weight(1f).fillMaxHeight()) {
                HudPanel("Code art", Modifier.weight(1.2f).fillMaxWidth()) {
                    CodeArt()
                }
                Spacer(Modifier.height(6.dp))
                HudPanel("System processes", Modifier.weight(1f).fillMaxWidth()) {
                    ProcessesReadout(data.usage)
                }
                Spacer(Modifier.height(6.dp))
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    HudPanel("Screen time", Modifier.weight(1f).fillMaxHeight()) {
                        ScreenTimeReadout(data.usage)
                    }
                    Spacer(Modifier.width(6.dp))
                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        HudPanel("Wi-Fi / data", Modifier.weight(1f).fillMaxWidth()) {
                            NetworkReadout(data.net)
                        }
                        HudPanel("Battery", Modifier.weight(1f).fillMaxWidth()) {
                            BatteryReadout(data.battery)
                        }
                        HudPanel("Location", Modifier.weight(1f).fillMaxWidth()) {
                            LocationReadout(data)
                        }
                    }
                }
            }
            Spacer(Modifier.width(6.dp))
            // Right-edge strip: favorite apps dock
            FavoritesDock(apps, onOpenDrawer, Modifier.width(48.dp).fillMaxHeight())
        }

        Spacer(Modifier.height(6.dp))
        Text(
            "^ swipe up: all apps  //  hold: config",
            style = Hud.text(10.sp, Hud.RedDim),
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }
}

/** The right-edge dock: one tag per favorite app, then a button for all apps. */
@Composable
private fun FavoritesDock(apps: List<AppEntry>, onOpenDrawer: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val resolved = remember(apps) { FAVORITES.map { it to resolveFavorite(it, apps) } }
    val iconPx = with(LocalDensity.current) { 34.dp.roundToPx() }
    Column(
        modifier.border(1.dp, Hud.RedDim),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        resolved.forEach { (fav, app) ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clickable(enabled = app != null) { app?.let { launchApp(context, it) } },
                contentAlignment = Alignment.Center,
            ) {
                val icon = remember(app) { app?.let { loadIcon(context, it, iconPx) } }
                if (icon != null) {
                    Image(
                        bitmap = icon.asImageBitmap(),
                        contentDescription = app?.label,
                        modifier = Modifier.size(34.dp),
                    )
                } else {
                    // Not installed (or no icon): show the dim two-letter tag instead.
                    Text(fav.tag, style = Hud.text(15.sp, Hud.RedFaint, bold = true))
                }
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .border(1.dp, Hud.Red)
                .clickable(onClick = onOpenDrawer),
            contentAlignment = Alignment.Center,
        ) {
            Text(":::", style = Hud.text(15.sp, bold = true))
        }
    }
}

/** Terminal-style app list: type to filter, Enter launches the top match. */
@Composable
private fun AppDrawer(apps: List<AppEntry>, onClose: () -> Unit, onOpenSettings: () -> Unit) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val matches = apps.filter { it.label.contains(query, ignoreCase = true) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    fun open(app: AppEntry) {
        launchApp(context, app)
        onClose()
    }

    fun submit() {
        // Typing "config" or "settings" opens the launcher settings.
        if (query.trim().lowercase() in setOf("config", "settings")) onOpenSettings()
        else matches.firstOrNull()?.let(::open)
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().border(1.dp, Hud.Red).padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("root@heroicwarg:~$ ", style = Hud.text(13.sp))
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                textStyle = Hud.text(13.sp),
                cursorBrush = SolidColor(Hud.Red),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { submit() }),
                modifier = Modifier.weight(1f).focusRequester(focus),
            )
            Text(
                "[CFG]",
                style = Hud.text(12.sp, bold = true),
                modifier = Modifier.clickable(onClick = onOpenSettings).padding(start = 6.dp),
            )
        }
        Text(
            "${matches.size}/${apps.size} PROCESSES FOUND",
            style = Hud.text(10.sp, Hud.RedDim),
            modifier = Modifier.padding(vertical = 6.dp),
        )
        LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
            items(matches, key = { it.packageName + "/" + it.activityName }) { app ->
                Text(
                    "> ${app.label}",
                    style = Hud.text(16.sp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { open(app) }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                )
            }
        }
    }
}
