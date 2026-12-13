package com.riiick.aolyrics.core

import com.riiick.aolyrics.BuildConfig
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager

object Apps {
    const val SEE = "com.android.permission.GET_INSTALLED_APPS"
    private const val BROWSE = "android.media.browse.MediaBrowserService"

    fun hidden(context: Context): Boolean {
        if (BuildConfig.STORE) return false
        val known = runCatching { context.packageManager.getPermissionInfo(SEE, 0) }.getOrNull() ?: return false
        return known.protection == android.content.pm.PermissionInfo.PROTECTION_DANGEROUS && context.checkSelfPermission(SEE) != PackageManager.PERMISSION_GRANTED
    }

    fun browsers(context: Context): List<ComponentName> {
        val pm = context.packageManager
        val all = pm.queryIntentServices(Intent(BROWSE), 0) + named(context).flatMap { pm.queryIntentServices(Intent(BROWSE).setPackage(it), 0) }
        return all.map { ComponentName(it.serviceInfo.packageName, it.serviceInfo.name) }.distinct()
    }

    fun players(context: Context): List<String> {
        val pm = context.packageManager
        val services = listOf(BROWSE, "androidx.media3.session.MediaSessionService", "androidx.media3.session.MediaLibraryService").flatMap { a -> pm.queryIntentServices(Intent(a), 0).map { it.serviceInfo } }
        val music = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0).map { it.activityInfo }.filter { it.applicationInfo.category == ApplicationInfo.CATEGORY_AUDIO }
        val buttons = pm.queryBroadcastReceivers(Intent(Intent.ACTION_MEDIA_BUTTON), 0).map { it.activityInfo }
        return ((services + music + buttons).map { it.packageName } + named(context)).distinct().filter { it != context.packageName && pm.getLaunchIntentForPackage(it) != null }
    }

    private val words = Regex("music|musi[ck]|musica|música|player|audio|tunes?\\b|radio|podcast|songs?\\b")
    private val judged = HashMap<String, Boolean>()

    fun isMusic(context: Context, app: String): Boolean = judged.getOrPut(app) {
        if (app in NAMES) return@getOrPut true
        val pm = context.packageManager
        val info = runCatching { pm.getApplicationInfo(app, 0) }.getOrNull() ?: return false
        when (info.category) {
            ApplicationInfo.CATEGORY_AUDIO -> true
            ApplicationInfo.CATEGORY_VIDEO, ApplicationInfo.CATEGORY_GAME -> false
            else -> words.containsMatchIn("$app ${pm.getApplicationLabel(info)}".lowercase()) && app in players(context)
        }
    }

    private val screens = listOf("youtube", "netflix", "twitch", "video", "tiktok", "musically", "instagram", "facebook", "chrome", "firefox", "browser", "opera", "brave", "emmx", "duckduckgo", "vivaldi")

    fun isVideo(context: Context, app: String): Boolean {
        if (isMusic(context, app)) return false
        val kind = runCatching { context.packageManager.getApplicationInfo(app, 0).category }.getOrNull()
        return kind == ApplicationInfo.CATEGORY_VIDEO || kind == ApplicationInfo.CATEGORY_GAME || screens.any { it in app.lowercase() }
    }

    fun all(context: Context): List<String> =
        context.packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0).map { it.activityInfo.packageName }.distinct().filter { it != context.packageName }

    private fun named(context: Context) = NAMES.filter { runCatching { context.packageManager.getApplicationInfo(it, 0) }.isSuccess }

    private val NAMES = listOf(
        "com.spotify.music",
        "com.spotify.lite",
        "re.muwmix.yumaplayer",
        "moe.rukamori.archivetune",
        "com.google.android.apps.youtube.music",
        "app.morphe.android.apps.youtube.music",
        "app.revanced.android.apps.youtube.music",
        "anddea.youtube.music",
        "com.qobuz.music",
        "com.aspiro.tidal",
        "deezer.android.app",
        "com.apple.android.music",
        "com.amazon.mp3",
        "com.soundcloud.android",
        "com.bandcamp.android",
        "com.pandora.android",
        "com.shazam.android",
        "com.metrolist.music",
        "com.zionhuang.music",
        "com.dd3boh.outertune",
        "com.maxmpz.audioplayer",
        "com.miui.player",
        "com.sec.android.app.music",
        "com.kapp.youtube.final",
        "org.videolan.vlc",
        "com.foobar2000.foobar2000",
        "in.krosbits.musicolet",
    )
}
