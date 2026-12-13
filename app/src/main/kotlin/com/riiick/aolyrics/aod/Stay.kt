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
import com.riiick.aolyrics.core.Near
import com.riiick.aolyrics.core.Store

class Stay : Service() {
    override fun onBind(intent: Intent?) = null

    private var door: Door? = null
    override fun onDestroy() { door?.close(); door = null; super.onDestroy() }

    override fun onStartCommand(intent: Intent?, flags: Int, id: Int): Int {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel("stay", "Lock screen lyrics", NotificationManager.IMPORTANCE_MIN))
        val note = Notification.Builder(this, "stay").setSmallIcon(R.drawable.ic_mark).setContentTitle("Lock screen lyrics on").build()
        runCatching { startForeground(1, note, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE) }.onFailure { stopSelf(); return START_NOT_STICKY }
        if (!Store.look.value.aod) { stopSelf(); return START_NOT_STICKY }
        if (Near.on && door == null) door = Door(this)
        return START_STICKY
    }

    companion object {
        fun match(context: Context) {
            val intent = Intent(context, Stay::class.java)
            runCatching { if (Store.look.value.aod) context.startForegroundService(intent) else context.stopService(intent) }
        }
    }
}

class Awake : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = Stay.match(context)
}
