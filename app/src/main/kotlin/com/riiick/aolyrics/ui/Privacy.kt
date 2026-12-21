package com.riiick.aolyrics.ui

import com.riiick.aolyrics.R
import androidx.compose.ui.res.stringResource
import com.riiick.aolyrics.BuildConfig
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.riiick.aolyrics.core.Near

@Composable
internal fun PrivacyScreen(back: () -> Unit) {
    val c = LocalColours.current
    val bar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val scroll = rememberScrollState()
    BackHandler(onBack = back)
    @Composable fun say(text: String) = Txt(text, Flex.text(16, 450, c.muted), Modifier.padding(horizontal = 8.dp), lines = 30)
    Box(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalMelt provides (bar + 58.dp to 62.dp)) {
            Column(
                Modifier.fillMaxSize().meltEdges(bar + 76.dp, DOCK, gone = bar + 40.dp).verticalScroll(scroll).padding(horizontal = 20.dp).padding(top = bar + 96.dp, bottom = DOCK + 12.dp),
                Arrangement.spacedBy(10.dp),
            ) {
                say(stringResource(R.string.p_date))
                say(stringResource(R.string.p_intro))

                Title(stringResource(R.string.p_sends))
                say(if (BuildConfig.LRCLIB_ONLY) stringResource(R.string.p_lyrics_store) else stringResource(R.string.p_lyrics))
                if (!BuildConfig.LRCLIB_ONLY) say(stringResource(R.string.p_film))
                if (Near.on) say(stringResource(R.string.p_spotify))
                if (BuildConfig.SONGBPM.isNotEmpty()) say(stringResource(R.string.p_tempo))
                if (BuildConfig.UPDATES) say(stringResource(R.string.p_updates))
                say(stringResource(R.string.p_coffee))
                say(if (BuildConfig.LRCLIB_ONLY && BuildConfig.SONGBPM.isEmpty()) stringResource(R.string.p_servers_store) else stringResource(R.string.p_servers))

                Title(stringResource(R.string.p_stays))
                say(stringResource(if (BuildConfig.LRCLIB_ONLY) R.string.p_keep_store else R.string.p_keep))

                Title(stringResource(R.string.p_permissions))
                if (!Near.on) say(stringResource(R.string.p_listen))
                say(stringResource(R.string.p_over))
                say(stringResource(R.string.p_mic))
                if (!BuildConfig.STORE) say(stringResource(R.string.p_apps))

                Title(stringResource(R.string.p_deleting))
                say(stringResource(R.string.p_delete))

                Title(stringResource(R.string.p_kids_title))
                say(stringResource(R.string.p_kids))

                Title(stringResource(R.string.p_changes))
                say(stringResource(R.string.p_change))

                Title(stringResource(R.string.p_contact))
                say("Riiick, mattonepadulo@gmail.com")
                Chip(stringResource(R.string.back), false, Modifier.fillMaxWidth().padding(top = 8.dp), height = 60.dp, onClick = back)
            }
        }
        PageTitle(stringResource(R.string.privacy), scroll, bar)
    }
}
