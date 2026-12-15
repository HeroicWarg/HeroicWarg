package com.heroicwarg.launcher

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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

@Composable
fun LauncherRoot() {
    var drawerOpen by remember { mutableStateOf(false) }
    BackHandler(enabled = drawerOpen) { drawerOpen = false }
    // On the home screen itself, Back does nothing (like any launcher).
    BackHandler(enabled = !drawerOpen) { }

    Box(
        Modifier
            .fillMaxSize()
            .background(Hud.Background)
            .scanLines()
            .safeDrawingPadding()
            .padding(8.dp)
    ) {
        if (drawerOpen) {
            AppDrawer(onClose = { drawerOpen = false })
        } else {
            HomeScreen(onOpenDrawer = { drawerOpen = true })
        }
    }
}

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

/**
 * The home screen, following the sketched layout. Panels marked "step 2/3"
 * are placeholders that later steps fill in.
 */
@Composable
private fun HomeScreen(onOpenDrawer: () -> Unit) {
    val now = rememberNow()
    Column(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (dragAmount < -30) onOpenDrawer()
                }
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
            Text("WX --°", style = Hud.text(13.sp))
        }
        Spacer(Modifier.height(6.dp))

        Row(Modifier.weight(1f).fillMaxWidth()) {
            // Main column
            Column(Modifier.weight(1f).fillMaxHeight()) {
                HudPanel("Code art", Modifier.weight(1.2f).fillMaxWidth()) {
                    Text(PLACEHOLDER_ART, style = Hud.text(9.sp))
                }
                Spacer(Modifier.height(6.dp))
                HudPanel("System processes", Modifier.weight(1f).fillMaxWidth()) {
                    Text("> awaiting usage access... [step 3]", style = Hud.text(11.sp, Hud.RedDim))
                }
                Spacer(Modifier.height(6.dp))
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    HudPanel("Screen time", Modifier.weight(1f).fillMaxHeight()) {
                        Text("[step 3]", style = Hud.text(11.sp, Hud.RedDim))
                    }
                    Spacer(Modifier.width(6.dp))
                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        HudPanel("Wi-Fi / data", Modifier.weight(1f).fillMaxWidth()) {
                            Text("[step 2]", style = Hud.text(11.sp, Hud.RedDim))
                        }
                        HudPanel("Battery", Modifier.weight(1f).fillMaxWidth()) {
                            Text("[step 2]", style = Hud.text(11.sp, Hud.RedDim))
                        }
                        HudPanel("Location", Modifier.weight(1f).fillMaxWidth()) {
                            Text("[step 2]", style = Hud.text(11.sp, Hud.RedDim))
                        }
                    }
                }
            }
            Spacer(Modifier.width(6.dp))
            // Right-edge strip: favorite apps dock
            FavoritesDock(onOpenDrawer, Modifier.width(48.dp).fillMaxHeight())
        }

        Spacer(Modifier.height(6.dp))
        Text(
            "^ swipe up or tap ::: for all apps",
            style = Hud.text(10.sp, Hud.RedDim),
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }
}

/** The right-edge dock: one tag per favorite app, then a button for all apps. */
@Composable
private fun FavoritesDock(onOpenDrawer: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val apps = remember { loadApps(context) }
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
private fun AppDrawer(onClose: () -> Unit) {
    val context = LocalContext.current
    val apps = remember { loadApps(context) }
    var query by remember { mutableStateOf("") }
    val matches = apps.filter { it.label.contains(query, ignoreCase = true) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    fun open(app: AppEntry) {
        launchApp(context, app)
        onClose()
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
                keyboardActions = KeyboardActions(onGo = { matches.firstOrNull()?.let(::open) }),
                modifier = Modifier.weight(1f).focusRequester(focus),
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

private val PLACEHOLDER_ART = """
      .-""-.
     / .--. \
    / /    \ \
    | |    | |
    | |.-""-.|
   ///`.::::.`\
  ||| ::/  \:: ;
  ||; ::\__/:: ;
   \\\ '::::' /
    `=':-..-'`
   [ CODE ART :: STEP 2 ]
""".trimIndent()
