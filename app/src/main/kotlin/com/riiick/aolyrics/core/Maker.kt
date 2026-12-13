package com.riiick.aolyrics.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings

object Maker {
    val xiaomi = Build.MANUFACTURER.lowercase() in setOf("xiaomi", "redmi", "poco") || Build.BRAND.lowercase() in setOf("xiaomi", "redmi", "poco")

    fun open(context: Context) {
        runCatching { context.startActivity(Intent("miui.intent.action.APP_PERM_EDITOR").putExtra("extra_pkgname", context.packageName)) }
            .onFailure { runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))) } }
    }
}
