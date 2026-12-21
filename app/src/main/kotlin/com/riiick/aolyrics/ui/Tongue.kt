package com.riiick.aolyrics.ui

import android.app.LocaleManager
import android.os.LocaleList
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.riiick.aolyrics.R

private val tongues = listOf("en" to "English", "it" to "Italiano", "es" to "Español", "fr" to "Français", "de" to "Deutsch", "pt" to "Português", "ru" to "Русский", "ja" to "日本語", "ko" to "한국어")

@Composable
internal fun Tongue() {
    val manager = LocalContext.current.getSystemService(LocaleManager::class.java)
    val config = LocalConfiguration.current
    var picked by remember(config) { mutableStateOf(manager.applicationLocales.let { if (it.isEmpty) null else it[0].language }) }
    val automatic = stringResource(R.string.automatic)
    fun pick(tag: String?) {
        picked = tag
        manager.applicationLocales = if (tag == null) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
    }
    Fold(stringResource(R.string.language), tongues.firstOrNull { it.first == picked }?.second ?: automatic) {
        Chip(automatic, picked == null, Modifier.fillMaxWidth()) { pick(null) }
        tongues.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                row.forEach { (tag, name) -> Chip(name, picked == tag, Modifier.weight(1f), side = 8.dp) { pick(tag) } }
            }
        }
    }
}
