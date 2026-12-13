package com.riiick.aolyrics.ui

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.flow.first
import kotlin.coroutines.resume

class Pace {
    private val waiting = ArrayList<CancellableContinuation<Long>>()
    private val wake = Channel<Unit>(Channel.CONFLATED)

    suspend fun next(): Long = suspendCancellableCoroutine { c ->
        waiting += c
        c.invokeOnCancellation { waiting -= c }
        wake.trySend(Unit)
    }

    suspend fun run(gap: Long) {
        var last = 0L
        while (true) {
            wake.receive()
            if (waiting.isEmpty()) continue
            val rest = last + gap - SystemClock.uptimeMillis()
            if (rest > 0) delay(rest)
            val now = withFrameNanos { it }
            last = now / 1_000_000
            val all = waiting.toList()
            waiting.clear()
            all.forEach { if (it.isActive) it.resume(now) }
        }
    }
}

suspend fun LifecycleOwner.seen() { if (!lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) lifecycle.currentStateFlow.first { it.isAtLeast(Lifecycle.State.STARTED) } }

val LocalPace = compositionLocalOf { Pace() }

@Composable
fun PaceMaker(calm: Boolean) {
    val pace = LocalPace.current
    LaunchedEffect(pace, calm) { pace.run(if (calm) 28 else 11) }
}
