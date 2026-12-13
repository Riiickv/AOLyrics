package com.riiick.aolyrics.aod

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.os.PowerManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.riiick.aolyrics.core.Player
import com.riiick.aolyrics.core.Store
import com.riiick.aolyrics.ui.AodScreen
import com.riiick.aolyrics.ui.AppTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference

object Aod {
    internal var shown = WeakReference<AodActivity>(null)

    var waiting = false

    val faint = androidx.compose.runtime.mutableFloatStateOf(0f)

    fun open(context: Context, preview: Boolean = false) = context.startActivity(
        Intent(context, AodActivity::class.java).putExtra("preview", preview).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION),
    )

    fun close(): Boolean {
        val activity = shown.get() ?: return false
        shown.clear()
        activity.finishAndRemoveTask()
        return !activity.left
    }
}

private val STEPS = floatArrayOf(0f, 4 / 254f, 26 / 254f, 27 / 254f)
private val LUX = floatArrayOf(40f, 1_000f, 5_000f)

private const val PATIENCE = 20_000L

class AodActivity : ComponentActivity() {
    private var pocket: PowerManager.WakeLock? = null

    internal var left = false
        private set

    private val room = MutableStateFlow(0)
    private var first = true
    private var change: Job? = null
    private val light = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            val step = LUX.count { event.values[0] >= it }
            change?.cancel()
            if (first) { first = false; room.value = step; return }
            change = lifecycleScope.launch { delay(1_500); room.value = step }
        }
        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Aod.shown = WeakReference(this)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val preview = intent.getBooleanExtra("preview", false)

        lifecycleScope.launch {
            combine(Store.look.map { if (it.likeAod) null else it.brightness }, room) { b, step ->
                if (b == null) STEPS[step] else (b * b * b).coerceIn(0.001f, 1f)
            }.distinctUntilChanged().collectLatest { b ->
                Aod.faint.floatValue = (1f - kotlin.math.ln(1f + b * 1023f) / kotlin.math.ln(30f)).coerceIn(0f, 1f)
                window.attributes = window.attributes.apply { screenBrightness = b; preferredRefreshRate = 60f }
            }
        }
        if (!preview) lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                Player.beat.map { it.playing }.distinctUntilChanged().collectLatest { playing ->
                    if (playing) return@collectLatest
                    delay(PATIENCE)
                    Aod.waiting = true
                    Aod.close()
                }
            }
        }
        setContent { AppTheme { AodScreen(onUnlock = { if (preview) finishAndRemoveTask() else unlock() }, onWake = ::finishAndRemoveTask) } }
    }

    private fun unlock() {
        getSystemService(KeyguardManager::class.java).requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
            override fun onDismissSucceeded() = finishAndRemoveTask()
        })
        if (!getSystemService(KeyguardManager::class.java).isKeyguardLocked) finishAndRemoveTask()
    }

    override fun onStart() {
        super.onStart()
        left = false
        getSystemService(SensorManager::class.java).run { getDefaultSensor(Sensor.TYPE_LIGHT)?.let { registerListener(light, it, 500_000) } }
        if (!Store.look.value.pocket) return
        val power = getSystemService(PowerManager::class.java)
        if (power.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) {
            pocket = power.newWakeLock(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, "aolyrics:pocket").also { it.setReferenceCounted(false); it.acquire(6 * 60 * 60_000L) }
        }
    }

    override fun onStop() {
        left = getSystemService(PowerManager::class.java).isInteractive
        getSystemService(SensorManager::class.java).unregisterListener(light)
        pocket?.takeIf { it.isHeld }?.release()
        pocket = null
        super.onStop()
    }

    override fun onDestroy() {
        if (Aod.shown.get() === this) Aod.shown.clear()
        super.onDestroy()
    }
}
