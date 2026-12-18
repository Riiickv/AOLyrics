package com.riiick.aolyrics.ui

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
                say("Last updated: 14 December 2026")
                say("I made AOLyrics because I wanted to see the lyrics on my lock screen while music plays. There is no account, no ads and no tracking. I don't have a server and I don't collect anything.")

                Title("What AOLyrics sends")
                say(if (BuildConfig.LRCLIB_ONLY) "To find the lyrics, the app sends the title, artist and length of the song to LRCLIB (lrclib.net)." else "To find the lyrics, the app sends the title, artist and length of the song to LyricsPlus (lyricsplus.binimum.org) and, if needed, to LRCLIB (lrclib.net).")
                if (!BuildConfig.LRCLIB_ONLY) say("If animated covers are on, it sends the title and artist to artwork.boidu.dev and downloads the video from Apple.")
                if (Near.on) say("If you use Spotify, it asks Spotify for the cover of the song that is playing.")
                if (BuildConfig.UPDATES) say("If Check for updates is on, the app asks GitHub (api.github.com) for the latest version each time it opens. GitHub sees your IP address.")
                say("If you tap Buy a coffee, the app opens buymeacoffee.com/riiickv in your browser. Nothing else is sent with it.")
                say(if (BuildConfig.LRCLIB_ONLY) "LRCLIB's servers see your IP address, the same as visiting any website. I don't run LRCLIB." else "Their servers see your IP address, the same as visiting any website. I don't run these services.")

                Title("What stays on your phone")
                say("Your settings, and the lyrics${if (BuildConfig.LRCLIB_ONLY) "" else " and animated covers"} of songs you have played. If your phone's backup is on, your settings can be part of it.")

                Title("Permissions")
                if (!Near.on) say("Notification access: to know what is playing and control the player. The app does not use what is in your notifications.")
                say("Display over other apps: to open the lyrics on the lock screen.")
                say("Microphone: only for Sync to music and Music haptics, if you turn them on. The sound is not recorded or sent.")
                if (!BuildConfig.STORE) say("Installed apps: to list your music apps, on phones that hide them. The list is not sent.")

                Title("Deleting your data")
                say("Uninstall the app, or clear its storage in your phone's settings.")

                Title("Kids")
                say("AOLyrics is not made for children under 13.")

                Title("If this changes")
                say("I will put the new version here with a new date.")

                Title("Contact")
                say("Riiick, mattonepadulo@gmail.com")
                Chip("Back", false, Modifier.fillMaxWidth().padding(top = 8.dp), height = 60.dp, onClick = back)
            }
        }
        PageTitle("Privacy policy", scroll, bar)
    }
}
