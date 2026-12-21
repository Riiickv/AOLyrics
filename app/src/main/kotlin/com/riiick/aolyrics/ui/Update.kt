package com.riiick.aolyrics.ui

import com.riiick.aolyrics.R
import androidx.compose.ui.res.stringResource
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.riiick.aolyrics.core.Release
import com.riiick.aolyrics.core.Updates

@Composable
fun UpdateNotice() {
    val context = LocalContext.current
    val sheets = LocalSheets.current
    val release by Updates.found.collectAsStateWithLifecycle()
    LaunchedEffect(release) {
        val r = release ?: return@LaunchedEffect
        if (!sheets.up && !Updates.seen(context, r)) sheets.dialog { UpdateDialog(r) }
    }
}

fun download(context: android.content.Context, release: Release) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(release.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

@Composable
private fun UpdateDialog(release: Release) {
    val c = LocalColours.current
    val sheets = LocalSheets.current
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 6.dp, bottom = 22.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
        Txt(stringResource(R.string.new_version), Flex.text(28, 750, c.ink), align = TextAlign.Center)
        Txt(stringResource(R.string.new_version_about, release.version), Flex.text(16, 450, c.muted), align = TextAlign.Center)
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), Arrangement.spacedBy(10.dp)) {
            Chip(stringResource(R.string.later), false, Modifier.weight(1f), height = 58.dp) { sheets.hide() }
            Chip(stringResource(R.string.download), true, Modifier.weight(1f), height = 58.dp) { download(context, release); sheets.hide() }
        }
    }
}
