package io.github.sergius7843.iyems.player

import android.os.SystemClock
import androidx.media3.common.Player
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Service-scoped sleep timer with smooth 10-second volume fade-out.
 * Must always be owned by MusicPlaybackService so it survives app swipe-away and screen-off.
 */
class SleepTimerManager(
    private val scope: CoroutineScope
) {
    private var timerJob: Job? = null

    @Volatile
    var isActive: Boolean = false
        private set

    @Volatile
    var remainingMs: Long = 0L
        private set

    fun start(
        durationMinutes: Int,
        player: Player,
        onStateChanged: (active: Boolean, remainingMs: Long) -> Unit,
        onExpired: () -> Unit = {}
    ) {
        cancel(player, notify = false)

        if (durationMinutes <= 0) {
            onStateChanged(false, 0L)
            return
        }

        val totalMs = durationMinutes * 60_000L
        val endElapsedMs = SystemClock.elapsedRealtime() + totalMs
        isActive = true
        remainingMs = totalMs
        player.volume = FULL_VOLUME
        onStateChanged(true, totalMs)

        timerJob = scope.launch {
            var lastBroadcastSecond = -1L

            while (coroutineContext.isActive) {
                val now = SystemClock.elapsedRealtime()
                val left = (endElapsedMs - now).coerceAtLeast(0L)
                remainingMs = left

                if (left <= 0L) {
                    player.pause()
                    // Restore volume immediately after pausing so next playback is never muted
                    player.volume = FULL_VOLUME
                    this@SleepTimerManager.isActive = false
                    remainingMs = 0L
                    onStateChanged(false, 0L)
                    onExpired()
                    break
                }

                if (left <= FADE_OUT_DURATION_MS) {
                    val volumeFactor = (left.toFloat() / FADE_OUT_DURATION_MS.toFloat())
                        .coerceIn(0f, FULL_VOLUME)
                    player.volume = volumeFactor
                } else if (player.volume != FULL_VOLUME) {
                    player.volume = FULL_VOLUME
                }

                val currentSecond = (left + 999L) / 1000L
                if (currentSecond != lastBroadcastSecond) {
                    lastBroadcastSecond = currentSecond
                    onStateChanged(true, left)
                }

                delay(if (left <= FADE_OUT_DURATION_MS) FADE_STEP_MS else NORMAL_TICK_MS)
            }
        }
    }

    fun cancel(
        player: Player?,
        notify: Boolean = true,
        onStateChanged: ((active: Boolean, remainingMs: Long) -> Unit)? = null
    ) {
        timerJob?.cancel()
        timerJob = null
        player?.volume = FULL_VOLUME
        val wasActive = isActive
        isActive = false
        remainingMs = 0L
        if (notify && wasActive) {
            onStateChanged?.invoke(false, 0L)
        }
    }

    companion object {
        private const val FADE_OUT_DURATION_MS = 10_000L
        private const val FADE_STEP_MS = 100L
        private const val NORMAL_TICK_MS = 500L
        private const val FULL_VOLUME = 1.0f
    }
}
