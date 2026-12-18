package com.riiick.aolyrics.aod

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.PowerManager
import android.provider.Settings
import com.riiick.aolyrics.core.Player
import com.riiick.aolyrics.core.Store
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class Door(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var opening: Job? = null

    private val screen = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    if (Aod.close()) { Aod.waiting = false; return }
                    if (Player.beat.value.playing) { Aod.waiting = false; open() }
                }
                Intent.ACTION_USER_PRESENT -> {
                    opening?.cancel()
                    Aod.waiting = false
                    if (context.getSystemService(KeyguardManager::class.java).isDeviceSecure) Aod.close()
                }
            }
        }
    }

    init {
        context.registerReceiver(screen, IntentFilter().apply { addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_USER_PRESENT) })
        scope.launch {
            Player.beat.map { it.playing }.distinctUntilChanged().collectLatest { if (!it) { delay(5 * 60_000L); Stay.match(context) } else if (Store.look.value.detect) Stay.match(context) }
        }
        scope.launch {
            Player.beat.map { it.playing }.distinctUntilChanged().collect { if (it && Aod.waiting && !context.getSystemService(PowerManager::class.java).isInteractive) { Aod.waiting = false; open() } }
        }
    }

    fun close() {
        runCatching { context.unregisterReceiver(screen) }
        scope.cancel()
    }

    private fun open() {
        if (!Store.look.value.aod || Player.track.value == null || !Settings.canDrawOverlays(context)) return
        if (context.getSystemService(AudioManager::class.java).mode != AudioManager.MODE_NORMAL) return
        opening?.cancel()
        opening = scope.launch {
            val guard = context.getSystemService(KeyguardManager::class.java)
            var waited = 0
            while (guard.isDeviceSecure && !guard.isKeyguardLocked) {
                if (waited > 8_000) return@launch
                delay(250)
                waited += 250
            }
            if (Player.beat.value.playing) Aod.open(context)
        }
    }
}
