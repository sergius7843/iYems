package io.github.sergius7843.iyems.domain.model

import androidx.compose.runtime.Immutable

enum class RepeatMode {
    OFF,
    ALL,
    ONE
}

@Immutable
data class PlaybackState(
    val currentSong: Song? = null,
    val queue: List<Song> = emptyList(),
    val isPlaying: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val stopAfterCurrentTrack: Boolean = false,
    val isSleepTimerActive: Boolean = false,
    val sleepTimerRemainingMs: Long = 0L,
    val currentIndex: Int = -1,
    val queueSize: Int = 0,
    val isConnected: Boolean = false
) {
    val hasActiveTrack: Boolean
        get() = currentSong != null

    val hasAnySleepTimer: Boolean
        get() = isSleepTimerActive || stopAfterCurrentTrack

    val progressFraction: Float
        get() = if (durationMs > 0L) {
            (currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}
