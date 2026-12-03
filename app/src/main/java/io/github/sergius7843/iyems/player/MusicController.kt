package io.github.sergius7843.iyems.player

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.sergius7843.iyems.core.config.AppConstants
import io.github.sergius7843.iyems.domain.model.EqHardwareState
import io.github.sergius7843.iyems.domain.model.PlaybackState
import io.github.sergius7843.iyems.domain.model.RepeatMode
import io.github.sergius7843.iyems.domain.model.Song
import io.github.sergius7843.iyems.player.MediaItemMapper.toMediaItem
import io.github.sergius7843.iyems.player.MediaItemMapper.toSong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

enum class QueueActionResult {
    PLAYING_NOW,
    ALREADY_PLAYING,
    ALREADY_UP_NEXT,
    MOVED_TO_NEXT,
    ADDED_TO_NEXT,
    ALREADY_AT_END,
    MOVED_TO_END,
    ADDED_TO_END
}

/**
 * Decoupled UI-facing playback controller backed exclusively by Media3 MediaController.
 * Exposes immutable reactive StateFlows and never touches ExoPlayer directly.
 */
@Singleton
class MusicController @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var progressJob: Job? = null
    private var pendingAction: ((MediaController) -> Unit)? = null

    private val _playbackState = MutableStateFlow(PlaybackState())
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private val _eqHardwareState = MutableStateFlow(EqHardwareState())
    val eqHardwareState: StateFlow<EqHardwareState> = _eqHardwareState.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            syncFromController()
            if (isPlaying) startProgressPolling() else stopProgressPolling()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncFromController()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            syncFromController()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            syncFromController()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            syncFromController()
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int
        ) {
            syncFromController()
        }

        override fun onEvents(player: Player, events: Player.Events) {
            if (events.containsAny(
                    Player.EVENT_TIMELINE_CHANGED,
                    Player.EVENT_MEDIA_METADATA_CHANGED,
                    Player.EVENT_PLAY_WHEN_READY_CHANGED
                )
            ) {
                syncFromController()
            }
        }
    }

    private val controllerListener = object : MediaController.Listener {
        override fun onExtrasChanged(controller: MediaController, extras: Bundle) {
            applyExtras(extras)
        }

        override fun onDisconnected(controller: MediaController) {
            stopProgressPolling()
            mediaController = null
            controllerFuture = null
            _playbackState.update { it.copy(isConnected = false, isPlaying = false) }
        }
    }

    init {
        connect()
    }

    fun connect() {
        if (mediaController != null || controllerFuture != null) return

        val sessionToken = SessionToken(
            context,
            ComponentName(context, MusicPlaybackService::class.java)
        )

        val future = MediaController.Builder(context, sessionToken)
            .setListener(controllerListener)
            .buildAsync()
        controllerFuture = future

        future.addListener(
            {
                runCatching { future.get() }
                    .onSuccess { controller ->
                        mediaController = controller
                        controller.addListener(playerListener)
                        syncFromController()
                        if (controller.isPlaying) {
                            startProgressPolling()
                        }
                        pendingAction?.let { action ->
                            pendingAction = null
                            action(controller)
                        }
                    }
                    .onFailure {
                        controllerFuture = null
                        mediaController = null
                    }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    fun playSongs(songs: List<Song>, startIndex: Int, enableShuffle: Boolean? = null) {
        if (songs.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, songs.lastIndex)
        val mediaItems = songs.map { it.toMediaItem() }

        withController { controller ->
            if (enableShuffle != null) {
                controller.shuffleModeEnabled = enableShuffle
            }
            controller.setMediaItems(mediaItems, safeIndex, 0L)
            controller.prepare()
            controller.play()
            syncFromController()
        }
    }

    fun shuffleAll(songs: List<Song>) {
        if (songs.isEmpty()) return
        val randomStartIndex = Random.nextInt(songs.size)
        playSongs(songs = songs, startIndex = randomStartIndex, enableShuffle = true)
    }

    fun restorePausedSession(
        songs: List<Song>,
        index: Int,
        positionMs: Long,
        shuffleEnabled: Boolean,
        repeatMode: Int
    ) {
        if (songs.isEmpty()) return
        val safeIndex = index.coerceIn(0, songs.lastIndex)
        val safePositionMs = positionMs.coerceAtLeast(0L)
        val mediaItems = songs.map { it.toMediaItem() }

        withController { controller ->
            if (controller.mediaItemCount > 0) return@withController
            controller.shuffleModeEnabled = shuffleEnabled
            controller.repeatMode = repeatMode
            controller.setMediaItems(mediaItems, safeIndex, safePositionMs)
            controller.prepare()
            controller.pause()
            syncFromController()
        }
    }

    fun playQueueItem(index: Int) {
        withController { controller ->
            if (index !in 0 until controller.mediaItemCount) return@withController
            controller.seekTo(index, 0L)
            controller.play()
            syncFromController()
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        if (fromIndex == toIndex) return
        withController { controller ->
            val count = controller.mediaItemCount
            if (fromIndex !in 0 until count || toIndex !in 0 until count) return@withController
            controller.moveMediaItem(fromIndex, toIndex)
            syncFromController()
        }
    }

    fun removeQueueItem(index: Int) {
        withController { controller ->
            if (index !in 0 until controller.mediaItemCount) return@withController
            controller.removeMediaItem(index)
            syncFromController()
        }
    }

    /**
     * Smart deduplicating "Play Next":
     * - Active song -> ALREADY_PLAYING (no duplicate)
     * - Already at currentIndex + 1 -> ALREADY_UP_NEXT (no duplicate)
     * - Exists elsewhere -> moveMediaItem with index-shift adjustment
     * - Not in queue -> addMediaItem at currentIndex + 1
     */
    fun playNext(song: Song, onResult: (QueueActionResult) -> Unit = {}) {
        withController { controller ->
            val count = controller.mediaItemCount
            if (count == 0) {
                controller.setMediaItem(song.toMediaItem())
                controller.prepare()
                controller.play()
                syncFromController()
                onResult(QueueActionResult.PLAYING_NOW)
                return@withController
            }

            val currentIdx = controller.currentMediaItemIndex.coerceIn(0, count - 1)
            if (extractSongId(controller.getMediaItemAt(currentIdx)) == song.id) {
                onResult(QueueActionResult.ALREADY_PLAYING)
                return@withController
            }

            val existingIdx = findSongIndex(controller, song.id)
            val result = when {
                existingIdx == currentIdx + 1 -> QueueActionResult.ALREADY_UP_NEXT
                existingIdx >= 0 -> {
                    // If existingIdx < currentIdx, removing it shifts currentIdx left by 1,
                    // so the slot immediately after active becomes currentIdx.
                    val targetIdx = if (existingIdx < currentIdx) currentIdx else currentIdx + 1
                    controller.moveMediaItem(existingIdx, targetIdx.coerceIn(0, count - 1))
                    QueueActionResult.MOVED_TO_NEXT
                }
                else -> {
                    val insertIndex = (currentIdx + 1).coerceIn(0, count)
                    controller.addMediaItem(insertIndex, song.toMediaItem())
                    QueueActionResult.ADDED_TO_NEXT
                }
            }

            syncFromController()
            onResult(result)
        }
    }

    /**
     * Smart deduplicating "Add to End of Queue":
     * - Active song -> ALREADY_PLAYING (no duplicate)
     * - Already last item -> ALREADY_AT_END (no duplicate)
     * - Exists elsewhere -> moveMediaItem to mediaItemCount - 1
     * - Not in queue -> addMediaItem at end
     */
    fun addToQueue(song: Song, onResult: (QueueActionResult) -> Unit = {}) {
        withController { controller ->
            val count = controller.mediaItemCount
            if (count == 0) {
                controller.setMediaItem(song.toMediaItem())
                controller.prepare()
                controller.play()
                syncFromController()
                onResult(QueueActionResult.PLAYING_NOW)
                return@withController
            }

            val currentIdx = controller.currentMediaItemIndex.coerceIn(0, count - 1)
            if (extractSongId(controller.getMediaItemAt(currentIdx)) == song.id) {
                onResult(QueueActionResult.ALREADY_PLAYING)
                return@withController
            }

            val existingIdx = findSongIndex(controller, song.id)
            val result = when {
                existingIdx == count - 1 -> QueueActionResult.ALREADY_AT_END
                existingIdx >= 0 -> {
                    controller.moveMediaItem(existingIdx, count - 1)
                    QueueActionResult.MOVED_TO_END
                }
                else -> {
                    controller.addMediaItem(song.toMediaItem())
                    QueueActionResult.ADDED_TO_END
                }
            }

            syncFromController()
            onResult(result)
        }
    }

    fun togglePlayPause() {
        withController { controller ->
            if (controller.isPlaying) {
                controller.pause()
            } else {
                if (controller.playbackState == Player.STATE_ENDED) {
                    controller.seekTo(0L)
                }
                controller.play()
            }
            syncFromController()
        }
    }

    fun seekTo(positionMs: Long) {
        withController { controller ->
            val clamped = positionMs.coerceIn(0L, controller.duration.coerceAtLeast(0L))
            controller.seekTo(clamped)
            _playbackState.update { it.copy(currentPositionMs = clamped) }
        }
    }

    fun skipToNext() {
        withController { controller ->
            if (controller.hasNextMediaItem()) {
                controller.seekToNextMediaItem()
            } else if (controller.mediaItemCount > 0) {
                controller.seekTo(0, 0L)
            }
            syncFromController()
        }
    }

    fun skipToPrevious() {
        withController { controller ->
            if (controller.currentPosition > PREVIOUS_RESTART_THRESHOLD_MS) {
                controller.seekTo(0L)
            } else if (controller.hasPreviousMediaItem()) {
                controller.seekToPreviousMediaItem()
            } else {
                controller.seekTo(0L)
            }
            syncFromController()
        }
    }

    fun toggleShuffle() {
        withController { controller ->
            controller.shuffleModeEnabled = !controller.shuffleModeEnabled
            syncFromController()
        }
    }

    fun cycleRepeatMode() {
        withController { controller ->
            controller.repeatMode = when (controller.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
            syncFromController()
        }
    }

    fun toggleStopAfterCurrentTrack() {
        withController { controller ->
            controller.sendCustomCommand(
                SessionCommand(AppConstants.CMD_TOGGLE_STOP_AFTER_TRACK, Bundle.EMPTY),
                Bundle.EMPTY
            )
        }
    }

    fun setSleepTimer(minutes: Int) {
        withController { controller ->
            controller.sendCustomCommand(
                SessionCommand(AppConstants.CMD_SET_SLEEP_TIMER, Bundle.EMPTY),
                bundleOf(AppConstants.EXTRA_SLEEP_TIMER_MINUTES to minutes)
            )
        }
    }

    fun cancelSleepTimer() {
        withController { controller ->
            controller.sendCustomCommand(
                SessionCommand(AppConstants.CMD_CANCEL_SLEEP_TIMER, Bundle.EMPTY),
                Bundle.EMPTY
            )
        }
    }

    private fun findSongIndex(controller: MediaController, songId: Long): Int {
        for (i in 0 until controller.mediaItemCount) {
            if (extractSongId(controller.getMediaItemAt(i)) == songId) {
                return i
            }
        }
        return -1
    }

    private fun extractSongId(mediaItem: MediaItem): Long? {
        val fromExtras = mediaItem.mediaMetadata.extras
            ?.getLong(AppConstants.EXTRA_SONG_ID, -1L)
            ?.takeIf { it >= 0L }
        return fromExtras ?: mediaItem.mediaId.toLongOrNull()
    }

    private fun withController(action: (MediaController) -> Unit) {
        val controller = mediaController
        if (controller != null && controller.isConnected) {
            action(controller)
        } else {
            pendingAction = action
            connect()
        }
    }

    private fun applyExtras(extras: Bundle) {
        val stopAfter = extras.getBoolean(AppConstants.EXTRA_STOP_AFTER_TRACK, false)
        val sleepActive = extras.getBoolean(AppConstants.EXTRA_SLEEP_TIMER_ACTIVE, false)
        val sleepRemaining = extras.getLong(AppConstants.EXTRA_SLEEP_TIMER_REMAINING_MS, 0L)
        _playbackState.update {
            it.copy(
                stopAfterCurrentTrack = stopAfter,
                isSleepTimerActive = sleepActive,
                sleepTimerRemainingMs = sleepRemaining
            )
        }

        if (extras.containsKey(AppConstants.EXTRA_FX_BOUND)) {
            val freqs = extras.getIntArray(AppConstants.EXTRA_EQ_BAND_FREQS_HZ)?.toList()
                ?.takeIf { it.isNotEmpty() }
                ?: EqHardwareState.DEFAULT_BAND_FREQS_HZ
            _eqHardwareState.value = EqHardwareState(
                isBound = extras.getBoolean(AppConstants.EXTRA_FX_BOUND, false),
                bandCenterFreqsHz = freqs,
                minBandLevelMb = extras.getInt(
                    AppConstants.EXTRA_EQ_MIN_LEVEL_MB,
                    EqHardwareState.DEFAULT_MIN_LEVEL_MB
                ),
                maxBandLevelMb = extras.getInt(
                    AppConstants.EXTRA_EQ_MAX_LEVEL_MB,
                    EqHardwareState.DEFAULT_MAX_LEVEL_MB
                ),
                isEqualizerAvailable = extras.getBoolean(AppConstants.EXTRA_EQ_AVAILABLE, true),
                isBassBoostAvailable = extras.getBoolean(AppConstants.EXTRA_BASS_AVAILABLE, true),
                isLoudnessAvailable = extras.getBoolean(AppConstants.EXTRA_LOUDNESS_AVAILABLE, true),
                hasHardwareError = extras.getBoolean(AppConstants.EXTRA_FX_ERROR, false)
            )
        }
    }

    private fun syncFromController() {
        val controller = mediaController ?: return
        val currentSong = controller.currentMediaItem?.toSong()
        val rawDuration = controller.duration.takeIf { it > 0L }
            ?: currentSong?.durationMs
            ?: 0L
        val currentPos = controller.currentPosition.coerceIn(0L, rawDuration.coerceAtLeast(0L))

        val itemCount = controller.mediaItemCount
        val queue = ArrayList<Song>(itemCount)
        for (i in 0 until itemCount) {
            controller.getMediaItemAt(i).toSong()?.let { queue.add(it) }
        }

        val extras = controller.sessionExtras
        val stopAfter = extras.getBoolean(AppConstants.EXTRA_STOP_AFTER_TRACK, false)
        val sleepActive = extras.getBoolean(AppConstants.EXTRA_SLEEP_TIMER_ACTIVE, false)
        val sleepRemaining = extras.getLong(AppConstants.EXTRA_SLEEP_TIMER_REMAINING_MS, 0L)

        _playbackState.value = PlaybackState(
            currentSong = currentSong,
            queue = queue,
            isPlaying = controller.isPlaying,
            currentPositionMs = currentPos,
            durationMs = rawDuration,
            shuffleEnabled = controller.shuffleModeEnabled,
            repeatMode = controller.repeatMode.toDomainRepeatMode(),
            stopAfterCurrentTrack = stopAfter,
            isSleepTimerActive = sleepActive,
            sleepTimerRemainingMs = sleepRemaining,
            currentIndex = controller.currentMediaItemIndex,
            queueSize = itemCount,
            isConnected = controller.isConnected
        )

        applyExtras(extras)
    }

    private fun startProgressPolling() {
        if (progressJob?.isActive == true) return
        progressJob = scope.launch {
            while (isActive) {
                val controller = mediaController
                if (controller != null && controller.isConnected && controller.isPlaying) {
                    val duration = controller.duration.takeIf { it > 0L }
                        ?: _playbackState.value.durationMs
                    val position = controller.currentPosition.coerceIn(0L, duration.coerceAtLeast(0L))
                    _playbackState.update {
                        it.copy(
                            currentPositionMs = position,
                            durationMs = duration
                        )
                    }
                } else {
                    break
                }
                delay(AppConstants.PROGRESS_POLL_INTERVAL_MS)
            }
        }
    }

    private fun stopProgressPolling() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun Int.toDomainRepeatMode(): RepeatMode = when (this) {
        Player.REPEAT_MODE_ALL -> RepeatMode.ALL
        Player.REPEAT_MODE_ONE -> RepeatMode.ONE
        else -> RepeatMode.OFF
    }

    companion object {
        private const val PREVIOUS_RESTART_THRESHOLD_MS = 3_000L
    }
}
