package com.riiick.aolyrics.ui

import androidx.compose.ui.res.stringResource
import android.content.Intent
import android.net.Uri
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.riiick.aolyrics.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val COFFEE = "https://buymeacoffee.com/riiickv"

@Composable
fun Logo(modifier: Modifier = Modifier) {
    val c = LocalColours.current
    val sheets = LocalSheets.current
    val named = stringResource(R.string.support)
    val hold = rememberHold()
    Box(
        modifier.press(0.88f, light = hold) { sheets.dialog { Support() } }.ground(c.panel, 26.dp, hold, c.accent).padding(horizontal = 14.dp, vertical = 12.dp)
            .semantics { contentDescription = named },
        contentAlignment = Alignment.Center,
    ) { Image(painterResource(R.drawable.logo), null, Modifier.size(32.dp, 24.dp), colorFilter = ColorFilter.tint(c.accent)) }
}

@Composable
private fun Support() {
    val c = LocalColours.current
    val field = LocalField.current
    val sheets = LocalSheets.current
    val context = LocalContext.current
    val view = LocalView.current
    val unit = LocalDensity.current.density
    val scope = rememberCoroutineScope()
    var box by remember { mutableStateOf(Rect.Zero) }
    var button by remember { mutableStateOf(Rect.Zero) }
    var going by remember { mutableStateOf(false) }
    LaunchedEffect(box != Rect.Zero) {
        if (box == Rect.Zero) return@LaunchedEffect
        delay(180)
        val o = field.origin
        for (k in 0..6) {
            val f = k / 6f
            field.knock(Offset(box.left + box.width * f, box.top + 10f * unit) - o, 34f, 150f * unit, if (k % 2 == 0) 0.9f else -0.9f)
        }
        field.knock(Offset(box.left, box.top + box.height * 0.4f) - o, 30f, 140f * unit, 0.7f)
        field.knock(Offset(box.right, box.top + box.height * 0.4f) - o, 30f, 140f * unit, -0.7f)
    }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 22.dp).onGloballyPositioned { box = it.boundsInRoot() },
        Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally,
    ) {
        Image(painterResource(R.drawable.logo), null, Modifier.padding(top = 4.dp, bottom = 4.dp).size(96.dp, 72.dp), colorFilter = ColorFilter.tint(c.accent))
        Txt(stringResource(R.string.support), Flex.text(28, 750, c.ink), align = TextAlign.Center)
        Txt(stringResource(R.string.support_about), Flex.text(16, 450, c.muted), Modifier.padding(horizontal = 8.dp), align = TextAlign.Center, lines = 5)
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), Arrangement.spacedBy(10.dp)) {
            Chip(stringResource(R.string.maybe_later), false, Modifier.weight(1f), height = 58.dp) { if (!going) sheets.hide() }
            Chip(stringResource(R.string.coffee), true, Modifier.weight(1f).onGloballyPositioned { button = it.boundsInRoot() }, height = 58.dp) {
                if (going) return@Chip
                going = true
                view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                scope.launch {
                    val o = field.origin
                    for (k in 0 until 5) {
                        val a = k * 2.0 * Math.PI / 5
                        val at = button.center + Offset((button.width * 0.5f * kotlin.math.cos(a)).toFloat(), (button.height * 0.5f * kotlin.math.sin(a)).toFloat())
                        field.knock(at - o, 42f, 230f * unit, if (k % 2 == 0) 1.6f else 1.2f)
                    }
                    delay(380)
                    field.knock(button.center - o, 36f, 300f * unit, 1.8f)
                    view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                    delay(1120)
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(COFFEE))) }
                    sheets.hide()
                }
            }
        }
    }
}
