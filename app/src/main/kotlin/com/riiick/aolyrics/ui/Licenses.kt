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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
internal fun LicensesScreen(back: () -> Unit) {
    val c = LocalColours.current
    val context = LocalContext.current
    val bar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val scroll = rememberScrollState()
    fun text(file: String) = context.assets.open(file).bufferedReader().readText().split(Regex("\\R\\s*\\R")).map { it.trim().replace(Regex("\\s*\\R\\s*"), " ") }.filter { it.isNotEmpty() }
    val font = remember { text("flex-OFL.txt") }
    val apache = remember { text("apache-2.0.txt") }
    val ipadic = remember { text("ipadic-NOTICE.txt") }
    BackHandler(onBack = back)
    @Composable fun say(text: String) = Txt(text, Flex.text(14, 450, c.muted), Modifier.padding(horizontal = 8.dp), lines = 200)
    Box(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalMelt provides (bar + 58.dp to 62.dp)) {
            Column(
                Modifier.fillMaxSize().meltEdges(bar + 76.dp, DOCK, gone = bar + 40.dp).verticalScroll(scroll).padding(horizontal = 20.dp).padding(top = bar + 96.dp, bottom = DOCK + 12.dp),
                Arrangement.spacedBy(8.dp),
            ) {
                say(stringResource(R.string.lyrics) + if (BuildConfig.LRCLIB_ONLY) ": LRCLIB" else ": LyricsPlus, LRCLIB")
                Fold("Google Sans Flex", "SIL Open Font License 1.1") { font.forEach { say(it) } }
                Fold("Material shapes, AndroidX, Kotlin", "Apache License 2.0") {
                    say("Copyright The Android Open Source Project. Copyright JetBrains s.r.o. and Kotlin contributors. The Material shapes come from AndroidX and were only changed to be used outside of it.")
                    apache.forEach { say(it) }
                }
                Fold("Kuromoji", "Apache License 2.0") {
                    say("Copyright 2010-2018 Atilika Inc. and contributors. Used without changes to read Japanese lyrics.")
                    apache.forEach { say(it) }
                }
                Fold("IPADIC dictionary", "NAIST and ICOT notice") { ipadic.forEach { say(it.removePrefix("#").trim()) } }
                Chip(stringResource(R.string.back), false, Modifier.fillMaxWidth().padding(top = 8.dp), height = 60.dp, onClick = back)
            }
        }
        PageTitle(stringResource(R.string.licenses), scroll, bar)
    }
}
