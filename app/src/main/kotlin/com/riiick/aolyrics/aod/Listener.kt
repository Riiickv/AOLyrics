package com.riiick.aolyrics.aod

import android.content.ComponentName
import android.media.session.MediaSessionManager
import android.service.notification.NotificationListenerService
import com.riiick.aolyrics.core.Player

class Listener : NotificationListenerService() {
    private val me by lazy { ComponentName(this, Listener::class.java) }
    private val media by lazy { getSystemService(MediaSessionManager::class.java) }
    private val changed = MediaSessionManager.OnActiveSessionsChangedListener { Player.sessions(it.orEmpty()) }
    private var door: Door? = null

    override fun onListenerConnected() {
        if (door != null) return
        door = Door(this)
        runCatching {
            media.addOnActiveSessionsChangedListener(changed, me)
            Player.connect(true)
            Player.sessions(media.getActiveSessions(me))
        }
    }

    override fun onListenerDisconnected() = stop()
    override fun onDestroy() { stop(); super.onDestroy() }

    private fun stop() {
        door?.close() ?: return
        door = null
        runCatching { media.removeOnActiveSessionsChangedListener(changed) }
        Player.connect(false)
    }
}
