package com.heroicwarg.launcher

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.random.Random

/**
 * Shows one ASCII picture at a time, "typed" in quickly, then switches to the
 * next one every 20 seconds. Tap to skip to the next picture.
 */
@Composable
fun CodeArt(modifier: Modifier = Modifier) {
    var index by remember { mutableIntStateOf(Random.nextInt(ASCII_ART.size)) }
    var shown by remember { mutableIntStateOf(0) }
    val art = ASCII_ART[index]

    LaunchedEffect(index) {
        shown = 0
        while (shown < art.length) {
            shown = (shown + 5).coerceAtMost(art.length)
            delay(16)
        }
        delay(20_000)
        index = (index + 1) % ASCII_ART.size
    }

    Box(
        modifier.fillMaxSize().clickable { index = (index + 1) % ASCII_ART.size },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = art.take(shown) + if (shown < art.length) "█" else "",
            style = Hud.text(12.sp).copy(lineHeight = 14.sp),
            softWrap = false,
            overflow = TextOverflow.Clip,
        )
    }
}

private val ASCII_ART: List<String> = listOf(
    """
        /\         /\
       /  \_______/  \
      /   /       \   \
     |   | ()   () |   |
      \   \   v   /   /
       \   '-----'   /
        '-.       .-'
           '-...-'
     >> WARG.SYS ONLINE <<
    """,
    """
          _  _
        _( \/ )_
       (_  ()  _)
         (_/\_)
           ||
       \\  ||  //
        \\ || //
         \\||//
     ~~~~~~||~~~~~~
    """,
    """
         _______
       .'       '.
      /  _     _  \
     |  (o)   (o)  |
     |      ^      |
      \   \___/   /
       '.  |||  .'
         '-----'
     [ ROOT ACCESS ]
    """,
    """
               *     .--.
      *           .'    '.   *
           .     /   .-'
      .         |   (
                \    '-.     .
        /\       '.    .'
       /  \  /\    '--'
      /    \/  \    /\
     /  /\  \   \  /  \
  __/__/__\__\___\/____\__
    """,
    """
    .--------------------.
    | > ssh warg@node-7  |
    | > access granted   |
    | > decrypting...    |
    | > _                |
    '--------------------'
       _|____________|_
      /________________\
    """,
    """
           /\
          /  \
         | () |
         |    |
        /|    |\
       / |    | \
      '--'----'--'
         /\/\/\
       SYS.LAUNCH
    """,
).map { it.trimIndent() }
