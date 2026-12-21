package com.riiick.aolyrics.aod

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import com.riiick.aolyrics.R
import android.util.Log
import com.riiick.aolyrics.core.Near
import com.riiick.aolyrics.core.Player
import com.riiick.aolyrics.core.Store

class Stay : Service() {
    override fun onBind(intent: Intent?) = null

    private var door: Door? = null
    override fun onDestroy() { door?.close(); door = null; super.onDestroy() }

    override fun onStartCommand(intent: Intent?, flags: Int, id: Int): Int {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel("stay", getString(R.string.stay_channel), NotificationManager.IMPORTANCE_MIN))
        val note = Notification.Builder(this, "stay").setSmallIcon(R.drawable.ic_mark).setContentTitle(getString(R.string.stay_title)).build()
        runCatching { startForeground(1, note, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE) }.onFailure { stopSelf(); return START_NOT_STICKY }
        if (!Store.look.value.aod || !Near.on && !Player.beat.value.playing) { stopSelf(); return START_NOT_STICKY }
        if (Near.on && door == null) door = Door(this)
        return START_STICKY
    }

    companion object {
        fun match(context: Context) {
            val want = Store.look.value.aod && (context.resources.getBoolean(R.bool.near) || Player.beat.value.playing)
            val intent = Intent(context, Stay::class.java)
            runCatching { if (want) context.startForegroundService(intent) else context.stopService(intent) }.onFailure { Log.w("AOLyrics", "stay $want", it) }
        }
    }
}

class Awake : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = Stay.match(context)
}
