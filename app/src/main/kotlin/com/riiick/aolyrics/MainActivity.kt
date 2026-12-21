package com.riiick.aolyrics

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.draw.drawWithContent
import com.riiick.aolyrics.ui.FieldClock
import com.riiick.aolyrics.ui.PaceMaker
import com.riiick.aolyrics.ui.LocalField
import com.riiick.aolyrics.ui.LocalSheets
import com.riiick.aolyrics.ui.UpdateNotice
import com.riiick.aolyrics.core.Updates
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.service.notification.NotificationListenerService
import androidx.activity.ComponentActivity
import androidx.lifecycle.repeatOnLifecycle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.riiick.aolyrics.aod.Listener
import com.riiick.aolyrics.aod.Stay
import com.riiick.aolyrics.core.Apps
import com.riiick.aolyrics.core.Maker
import com.riiick.aolyrics.core.Near
import com.riiick.aolyrics.core.Player
import com.riiick.aolyrics.core.Shine
import com.riiick.aolyrics.core.Store
import com.riiick.aolyrics.ui.AppTheme
import com.riiick.aolyrics.ui.BackdropLayer
import com.riiick.aolyrics.ui.Dock
import com.riiick.aolyrics.ui.Glow
import com.riiick.aolyrics.ui.Hearing
import com.riiick.aolyrics.ui.Thumping
import com.riiick.aolyrics.ui.NowScreen
import com.riiick.aolyrics.ui.Place
import com.riiick.aolyrics.ui.Pulse
import com.riiick.aolyrics.ui.SettingsScreen
import com.riiick.aolyrics.ui.Setup
import com.riiick.aolyrics.ui.SheetHost
import com.riiick.aolyrics.ui.TypeScreen

class MainActivity : ComponentActivity() {
    private var canListen by mutableStateOf(true)
    private var canOpen by mutableStateOf(true)
    private var hidden by mutableStateOf(false)
    private var tries by mutableStateOf(0)
    private val see = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { done("apps") }

    override fun dispatchTouchEvent(e: android.view.MotionEvent): Boolean {
        com.riiick.aolyrics.core.Thump.touched()
        return super.dispatchTouchEvent(e)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(0), SystemBarStyle.dark(0))
        setContent {
            AppTheme {
                val lost by Near.lost.collectAsStateWithLifecycle()
                var name by rememberSaveable { mutableStateOf(Place.NOW.name) }
                val place = Place.valueOf(name)
                val mood by Player.mood.collectAsStateWithLifecycle()
                val beat by Player.beat.collectAsStateWithLifecycle()
                BackHandler(place != Place.NOW) { name = Place.NOW.name }
                Box(Modifier.fillMaxSize().background(Color.Black)) {
                    val front = place == Place.NOW
                    val look by Store.look.collectAsStateWithLifecycle()
                    BackdropLayer(front, beat.playing)
                    LaunchedEffect(look.aod, look.detect) { Stay.match(applicationContext) }
                    val shines = look.shine == Shine.ALWAYS || look.shine == Shine.MUSIC && beat.playing
                    Pulse(beat.playing || look.shine == Shine.ALWAYS || LocalSheets.current.up && look.shine != Shine.OFF, fast = look.sync && shines)
                    val thumps = look.haptics && front && beat.playing
                    Hearing((look.sync && shines || thumps) && beat.playing)
                    Thumping(thumps)
                    PaceMaker(calm = false)
                    FieldClock(LocalField.current)
                    val asking = LocalSheets.current.let { it.up && it.middle }
                    val calm by androidx.compose.animation.core.animateFloatAsState(if (asking) 1f else 0f, tween(if (asking) 450 else 380), label = "calm")
                    Glow(mood, shines, lit = look.shine != Shine.OFF, level = look.shineLevel * (if (front) 1.35f else 0.8f), hush = calm, react = if (look.sync) look.react else 0f, edge = if (front) 1f else 0.7f, pool = if (front) 1f else 0.5f, dots = if (front) 1.2f else 0.7f)
                    val field = LocalField.current
                    val tabs = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
                    AnimatedContent(
                        place,
                        Modifier.graphicsLayer { alpha = 1f - 0.8f * calm; renderEffect = if (calm > 0.01f) androidx.compose.ui.graphics.BlurEffect(14.dp.toPx() * calm, 14.dp.toPx() * calm) else null; compositingStrategy = if (field.lift > 0f) CompositingStrategy.Offscreen else CompositingStrategy.Auto }.drawWithContent {
                            drawContent()
                            val foot = size.height - field.lift
                            if (field.lift > 0f) drawRect(Brush.verticalGradient(listOf(Color.Black, Color.Transparent), foot - 72.dp.toPx(), foot - 14.dp.toPx()), blendMode = BlendMode.DstIn)
                        },
                        transitionSpec = {
                            val way = if (targetState.ordinal > initialState.ordinal) 1 else -1
                            (fadeIn(tween(260)) + slideInHorizontally(spring(0.78f, 300f)) { way * it / 4 } + scaleIn(spring(0.7f, 300f), 0.94f)) togetherWith
                                (fadeOut(tween(160)) + slideOutHorizontally(spring(0.9f, 300f)) { -way * it / 5 } + scaleOut(tween(200), 0.95f))
                        },
                        label = "place",
                    ) {
                        tabs.SaveableStateProvider(it.name) {
                            when (it) {
                                Place.NOW -> NowScreen(setup(lost, look.asked, look.aod))
                                Place.TYPE -> TypeScreen()
                                Place.SETTINGS -> SettingsScreen()
                            }
                        }
                    }
                    Dock(place, Modifier.align(Alignment.BottomCenter).graphicsLayer { alpha = 1f - 0.8f * calm; renderEffect = if (calm > 0.01f) androidx.compose.ui.graphics.BlurEffect(14.dp.toPx() * calm, 14.dp.toPx() * calm) else null }.navigationBarsPadding().padding(bottom = 12.dp)) { name = it.name }
                    UpdateNotice()
                    LaunchedEffect(Unit) { repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) { Updates.check(applicationContext) } }
                    SheetHost()
                }
            }
        }
    }

    @Composable
    private fun setup(lost: Boolean, asked: Set<String>, aod: Boolean): Setup? = when {
        !Near.on && !canListen -> Setup(
            stringResource(R.string.setup_listen),
            stringResource(R.string.setup_listen_about) + if (tries > 0) "\n\n" + stringResource(R.string.grey) else "",
            stringResource(R.string.setup_listen_go),
        ) { tries++; open(Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, listener.flattenToString())) }
        hidden && "apps" !in asked -> Setup(stringResource(R.string.setup_apps), stringResource(R.string.setup_apps_about), stringResource(R.string.allow), { done("apps") }) { see.launch(Apps.SEE) }
        aod && !canOpen && "open" !in asked -> Setup(
            stringResource(R.string.setup_lock),
            stringResource(R.string.setup_lock_about) + if (tries > 0) "\n\n" + stringResource(R.string.grey) else "",
            stringResource(R.string.setup_lock_go), { done("open") },
        ) { tries++; open(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.fromParts("package", packageName, null))) }
        aod && canOpen && Maker.xiaomi && "maker" !in asked -> Setup(
            stringResource(R.string.setup_lock),
            stringResource(R.string.setup_maker_about),
            stringResource(R.string.setup_maker_go), { done("maker") },
        ) { done("maker"); Maker.open(this) }
        lost && "lost" !in asked -> packageManager.getLaunchIntentForPackage(Near.SPOTIFY)?.let {
            Setup(stringResource(R.string.setup_spotify), stringResource(R.string.setup_spotify_about), stringResource(R.string.setup_spotify_go), { done("lost") }) { open(it) }
        }
        else -> null
    }

    private fun done(step: String) { tries = 0; Store.set { it.copy(asked = it.asked + step) } }

    private val listener by lazy { ComponentName(this, Listener::class.java) }

    private fun open(intent: Intent) {
        runCatching { startActivity(intent) }.onFailure { runCatching { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) } }
    }

    override fun onResume() {
        super.onResume()
        hidden = Near.on && Apps.hidden(this) && Apps.players(this).none { Apps.isMusic(this, it) }
        Near.look(true)
        if (!Near.on) canListen = getSystemService(android.app.NotificationManager::class.java).isNotificationListenerAccessGranted(listener)
        canOpen = Settings.canDrawOverlays(this)
        if (canOpen && canListen) tries = 0
        if (!Near.on && canListen && !Player.connected.value) NotificationListenerService.requestRebind(listener)
        Player.retry()
    }
}
