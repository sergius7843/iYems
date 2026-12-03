package io.github.sergius7843.iyems.player

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.core.os.bundleOf
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.CacheBitmapLoader
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.ListeningExecutorService
import com.google.common.util.concurrent.MoreExecutors
import dagger.hilt.android.AndroidEntryPoint
import io.github.sergius7843.iyems.MainActivity
import io.github.sergius7843.iyems.R
import io.github.sergius7843.iyems.core.config.AppConstants
import io.github.sergius7843.iyems.data.local.datastore.UserPreferencesRepository
import io.github.sergius7843.iyems.data.local.db.dao.PlaybackSessionDao
import io.github.sergius7843.iyems.data.local.db.dao.SongStatsDao
import io.github.sergius7843.iyems.data.local.db.entity.PlaybackQueueEntity
import io.github.sergius7843.iyems.data.local.db.entity.PlaybackSessionEntity
import io.github.sergius7843.iyems.data.local.mediastore.AudioArtworkLoader
import io.github.sergius7843.iyems.data.local.mediastore.LocalAudioScanner
import io.github.sergius7843.iyems.domain.model.NotificationExtraAction
import io.github.sergius7843.iyems.domain.model.UserPreferences
import io.github.sergius7843.iyems.player.MediaItemMapper.toMediaItem
import io.github.sergius7843.iyems.widget.WidgetStateStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.concurrent.Executors
import javax.inject.Inject

/**
 * Foreground Media3 playback service owning ExoPlayer, MediaSession, SleepTimerManager,
 * AudioEffectsManager, real play-count tracking, atomic Room session persistence,
 * and discrete Glance widget updates.
 */
@AndroidEntryPoint
@OptIn(UnstableApi::class)
class MusicPlaybackService : MediaSessionService() {

    @Inject
    lateinit var playbackSessionDao: PlaybackSessionDao

    @Inject
    lateinit var songStatsDao: SongStatsDao

    @Inject
    lateinit var preferencesRepository: UserPreferencesRepository

    @Inject
    lateinit var localAudioScanner: LocalAudioScanner

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val persistenceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var mediaSession: MediaSession? = null
    private var exoPlayer: ExoPlayer? = null
    private var artworkExecutor: ListeningExecutorService? = null
    private lateinit var sleepTimerManager: SleepTimerManager
    private lateinit var audioEffectsManager: AudioEffectsManager

    private var latestPreferences: UserPreferences = UserPreferences()
    private var favoriteSongIds: Set<Long> = emptySet()

    private var stopAfterCurrentTrack: Boolean = false
    private var trackingJob: Job? = null
    private var widgetPushJob: Job? = null

    // Play-count tracking state
    private var trackedSongId: Long? = null
    private var accumulatedPlayMs: Long = 0L
    private var playRecordedForCurrentTrack: Boolean = false
    private var ticksSinceLastPositionSave: Int = 0

    private val shuffleCommand = SessionCommand(AppConstants.CMD_TOGGLE_SHUFFLE, Bundle.EMPTY)
    private val repeatCommand = SessionCommand(AppConstants.CMD_TOGGLE_REPEAT, Bundle.EMPTY)
    private val favoriteCommand = SessionCommand(AppConstants.CMD_TOGGLE_FAVORITE, Bundle.EMPTY)
    private val stopAfterTrackCommand =
        SessionCommand(AppConstants.CMD_TOGGLE_STOP_AFTER_TRACK, Bundle.EMPTY)
    private val setSleepTimerCommand =
        SessionCommand(AppConstants.CMD_SET_SLEEP_TIMER, Bundle.EMPTY)
    private val cancelSleepTimerCommand =
        SessionCommand(AppConstants.CMD_CANCEL_SLEEP_TIMER, Bundle.EMPTY)

    private val playerListener = object : Player.Listener {
        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            audioEffectsManager.attachToSession(audioSessionId, latestPreferences)
            publishSessionExtras()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) {
                exoPlayer?.audioSessionId?.let { id ->
                    audioEffectsManager.attachToSession(id, latestPreferences)
                }
                startPlaybackMonitor()
            } else {
                stopPlaybackMonitor()
                persistPositionOnly()
            }
            pushWidgetSnapshot()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            resetPlayTracker(mediaItem)
            updateCustomLayout()
            persistFullSession()
            pushWidgetSnapshot()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            updateCustomLayout()
            persistPositionOnly()
            pushWidgetSnapshot()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            updateCustomLayout()
            persistPositionOnly()
            pushWidgetSnapshot()
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int
        ) {
            val player = mediaSession?.player ?: return
            if (reason == Player.DISCONTINUITY_REASON_AUTO_TRANSITION && stopAfterCurrentTrack) {
                stopAfterCurrentTrack = false
                player.pause()
                player.seekTo(0L)
                publishSessionExtras()
                persistPositionOnly()
                pushWidgetSnapshot()
            } else if (reason == Player.DISCONTINUITY_REASON_SEEK) {
                persistPositionOnly()
                pushWidgetSnapshot()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_READY) {
                exoPlayer?.audioSessionId?.let { id ->
                    audioEffectsManager.attachToSession(id, latestPreferences)
                }
            }
            if (playbackState == Player.STATE_ENDED && stopAfterCurrentTrack) {
                stopAfterCurrentTrack = false
                publishSessionExtras()
            }
        }

        override fun onEvents(player: Player, events: Player.Events) {
            if (events.contains(Player.EVENT_TIMELINE_CHANGED)) {
                persistFullSession()
                updateCustomLayout()
                pushWidgetSnapshot()
            }
        }
    }

    private val sessionCallback = object : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult {
            val availableSessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                .buildUpon()
                .add(shuffleCommand)
                .add(repeatCommand)
                .add(favoriteCommand)
                .add(stopAfterTrackCommand)
                .add(setSleepTimerCommand)
                .add(cancelSleepTimerCommand)
                .build()

            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(availableSessionCommands)
                .setCustomLayout(buildCustomLayout(session.player))
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle
        ): ListenableFuture<SessionResult> {
            val player = session.player
            when (customCommand.customAction) {
                AppConstants.CMD_TOGGLE_SHUFFLE -> {
                    player.shuffleModeEnabled = !player.shuffleModeEnabled
                    updateCustomLayout()
                }

                AppConstants.CMD_TOGGLE_REPEAT -> {
                    player.repeatMode = when (player.repeatMode) {
                        Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                        Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                        else -> Player.REPEAT_MODE_OFF
                    }
                    updateCustomLayout()
                }

                AppConstants.CMD_TOGGLE_FAVORITE -> {
                    toggleFavoriteForCurrentTrack()
                }

                AppConstants.CMD_TOGGLE_STOP_AFTER_TRACK -> {
                    val enable = !stopAfterCurrentTrack
                    stopAfterCurrentTrack = enable
                    if (enable) {
                        sleepTimerManager.cancel(player, notify = false)
                    }
                    publishSessionExtras()
                }

                AppConstants.CMD_SET_SLEEP_TIMER -> {
                    val minutes = args.getInt(AppConstants.EXTRA_SLEEP_TIMER_MINUTES, 0)
                    stopAfterCurrentTrack = false
                    if (minutes > 0) {
                        sleepTimerManager.start(
                            durationMinutes = minutes,
                            player = player,
                            onStateChanged = { _, _ -> publishSessionExtras() },
                            onExpired = {
                                persistPositionOnly()
                                pushWidgetSnapshot()
                            }
                        )
                    } else {
                        sleepTimerManager.cancel(player, notify = false)
                        publishSessionExtras()
                    }
                }

                AppConstants.CMD_CANCEL_SLEEP_TIMER -> {
                    stopAfterCurrentTrack = false
                    sleepTimerManager.cancel(player, notify = false)
                    publishSessionExtras()
                }

                else -> {
                    return Futures.immediateFuture(
                        SessionResult(SessionResult.RESULT_ERROR_NOT_SUPPORTED)
                    )
                }
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }
    }

    override fun onCreate() {
        super.onCreate()
        sleepTimerManager = SleepTimerManager(serviceScope)
        audioEffectsManager = AudioEffectsManager(
            onHardwareStateChanged = { publishSessionExtras() }
        )

        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .build()
            .apply {
                setSmallIcon(R.drawable.ic_notif_music_note)
            }
        setMediaNotificationProvider(notificationProvider)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        exoPlayer = player
        player.addListener(playerListener)

        val executor = MoreExecutors.listeningDecorator(Executors.newSingleThreadExecutor())
        artworkExecutor = executor

        val sessionActivityIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AppConstants.EXTRA_OPEN_PLAYER, true)
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            sessionActivityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val session = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityPendingIntent)
            .setCallback(sessionCallback)
            .setBitmapLoader(CacheBitmapLoader(LocalMediaBitmapLoader(this, executor)))
            .build()

        mediaSession = session

        // Attach audio effects safely if session ID is already valid (never 0 or UNSET)
        audioEffectsManager.attachToSession(player.audioSessionId, latestPreferences)

        session.setCustomLayout(buildCustomLayout(player))
        publishSessionExtras()

        observeUserPreferences()
        observeFavoriteSongs()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val result = super.onStartCommand(intent, flags, startId)
        val action = intent?.action
        if (action != null && action.startsWith("io.github.sergius7843.iyems.ACTION_WIDGET_")) {
            handleWidgetAction(action)
        }
        return result
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        persistFullSession()
        val player = mediaSession?.player
        val isActivelyPlaying = player != null &&
            player.playWhenReady &&
            player.mediaItemCount > 0 &&
            player.playbackState != Player.STATE_ENDED

        if (!isActivelyPlaying) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        persistFullSession()
        stopPlaybackMonitor()
        widgetPushJob?.cancel()
        sleepTimerManager.cancel(mediaSession?.player, notify = false)
        audioEffectsManager.release()
        serviceScope.cancel()

        mediaSession?.run {
            player.removeListener(playerListener)
            player.release()
            release()
        }
        mediaSession = null
        exoPlayer = null
        artworkExecutor?.shutdownNow()
        artworkExecutor = null
        super.onDestroy()
    }

    private fun observeUserPreferences() {
        serviceScope.launch {
            preferencesRepository.userPreferences.collect { prefs ->
                val extraChanged = prefs.notificationExtraAction != latestPreferences.notificationExtraAction
                val auraChanged = prefs.dynamicAuraEnabled != latestPreferences.dynamicAuraEnabled
                latestPreferences = prefs

                // Apply playback speed & pitch directly on ExoPlayer
                exoPlayer?.let { player ->
                    val targetParams = PlaybackParameters(prefs.playbackSpeed, prefs.playbackPitch)
                    if (player.playbackParameters != targetParams) {
                        player.playbackParameters = targetParams
                    }
                    audioEffectsManager.attachToSession(player.audioSessionId, prefs)
                }
                audioEffectsManager.applyPreferences(prefs)

                if (extraChanged) {
                    updateCustomLayout()
                }
                if (extraChanged || auraChanged) {
                    pushWidgetSnapshot()
                }
            }
        }
    }

    private fun observeFavoriteSongs() {
        serviceScope.launch {
            songStatsDao.observeFavoriteSongIds().collect { ids ->
                val newSet = ids.toSet()
                if (newSet != favoriteSongIds) {
                    favoriteSongIds = newSet
                    updateCustomLayout()
                    pushWidgetSnapshot()
                }
            }
        }
    }

    /**
     * Handles Glance widget buttons even after the app was swiped from Recents.
     * If ExoPlayer has an empty queue (cold service wake-up), restores the persisted Room session first.
     */
    private fun handleWidgetAction(action: String) {
        serviceScope.launch {
            val player = exoPlayer ?: return@launch
            if (player.mediaItemCount == 0) {
                val restored = restorePersistedQueueIntoPlayer(player)
                if (!restored) {
                    // Nothing saved yet: open MainActivity so user can pick music
                    val launchIntent = Intent(this@MusicPlaybackService, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    }
                    runCatching { startActivity(launchIntent) }
                    return@launch
                }
            }

            when (action) {
                AppConstants.ACTION_WIDGET_PLAY_PAUSE -> {
                    if (player.isPlaying) {
                        player.pause()
                    } else {
                        if (player.playbackState == Player.STATE_ENDED) {
                            player.seekTo(0L)
                        }
                        player.play()
                    }
                }

                AppConstants.ACTION_WIDGET_NEXT -> {
                    if (player.hasNextMediaItem()) {
                        player.seekToNextMediaItem()
                    } else if (player.mediaItemCount > 0) {
                        player.seekTo(0, 0L)
                    }
                    player.play()
                }

                AppConstants.ACTION_WIDGET_PREVIOUS -> {
                    if (player.currentPosition > 3_000L) {
                        player.seekTo(0L)
                    } else if (player.hasPreviousMediaItem()) {
                        player.seekToPreviousMediaItem()
                    } else {
                        player.seekTo(0L)
                    }
                    player.play()
                }

                AppConstants.ACTION_WIDGET_TOGGLE_EXTRA -> {
                    when (latestPreferences.notificationExtraAction) {
                        NotificationExtraAction.SHUFFLE -> {
                            player.shuffleModeEnabled = !player.shuffleModeEnabled
                            updateCustomLayout()
                        }

                        NotificationExtraAction.FAVORITE -> {
                            toggleFavoriteForCurrentTrack()
                        }
                    }
                }
            }
            pushWidgetSnapshot()
        }
    }

    private suspend fun restorePersistedQueueIntoPlayer(player: ExoPlayer): Boolean {
        val (session, queueEntities) = withContext(Dispatchers.IO) {
            playbackSessionDao.getSession() to playbackSessionDao.getQueue()
        }
        if (session == null || queueEntities.isEmpty()) return false

        val scanned = localAudioScanner.scan()
        if (scanned.isEmpty()) return false

        val songsById = scanned.associateBy { it.id }
        val items = ArrayList<MediaItem>(queueEntities.size)
        var adjustedIndex = 0
        queueEntities.forEachIndexed { rawIdx, entity ->
            val match = songsById[entity.songId]
            if (match != null) {
                if (rawIdx == session.currentIndex) adjustedIndex = items.size
                items.add(match.toMediaItem())
            }
        }
        if (items.isEmpty()) return false

        val safeIndex = adjustedIndex.coerceIn(0, items.lastIndex)
        player.shuffleModeEnabled = session.shuffleEnabled
        player.repeatMode = session.repeatMode
        player.setMediaItems(items, safeIndex, session.positionMs.coerceAtLeast(0L))
        player.prepare()
        return true
    }

    private fun toggleFavoriteForCurrentTrack() {
        val songId = extractSongId(mediaSession?.player?.currentMediaItem) ?: return
        persistenceScope.launch {
            runCatching { songStatsDao.toggleFavorite(songId) }
        }
    }

    private fun pushWidgetSnapshot() {
        val player = mediaSession?.player ?: return
        val currentItem = player.currentMediaItem
        val songId = extractSongId(currentItem)
        val extras = currentItem?.mediaMetadata?.extras
        val contentUri = extras?.getString(AppConstants.EXTRA_CONTENT_URI)?.let { Uri.parse(it) }
            ?: currentItem?.localConfiguration?.uri
        val albumId = extras?.getLong(AppConstants.EXTRA_ALBUM_ID, 0L) ?: 0L
        val title = currentItem?.mediaMetadata?.title?.toString().orEmpty()
        val artist = currentItem?.mediaMetadata?.artist?.toString().orEmpty()
        val durationMs = player.duration.takeIf { it > 0L }
            ?: extras?.getLong(AppConstants.EXTRA_DURATION_MS, 0L)
            ?: 0L
        val progress = if (durationMs > 0L) {
            (player.currentPosition.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
        val isPlaying = player.isPlaying
        val isFav = songId != null && songId in favoriteSongIds
        val shuffleEnabled = player.shuffleModeEnabled
        val extraAction = latestPreferences.notificationExtraAction
        val dynamicAuraEnabled = latestPreferences.dynamicAuraEnabled

        widgetPushJob?.cancel()
        widgetPushJob = persistenceScope.launch {
            WidgetStateStore.updateAndPushWidgets(
                context = applicationContext,
                songId = songId,
                songUri = contentUri,
                title = title,
                artist = artist,
                albumId = albumId,
                isPlaying = isPlaying,
                progressFraction = progress,
                isFavorite = isFav,
                shuffleEnabled = shuffleEnabled,
                extraAction = extraAction,
                dynamicAuraEnabled = dynamicAuraEnabled
            )
        }
    }

    private fun resetPlayTracker(mediaItem: MediaItem?) {
        val songId = extractSongId(mediaItem)
        if (songId != trackedSongId) {
            trackedSongId = songId
            accumulatedPlayMs = 0L
            playRecordedForCurrentTrack = false
        }
    }

    private fun startPlaybackMonitor() {
        if (trackingJob?.isActive == true) return
        val player = mediaSession?.player ?: return
        resetPlayTracker(player.currentMediaItem)

        trackingJob = serviceScope.launch {
            var lastTickElapsed = SystemClock.elapsedRealtime()
            ticksSinceLastPositionSave = 0

            while (isActive) {
                delay(MONITOR_TICK_MS)
                val activePlayer = mediaSession?.player ?: break
                if (!activePlayer.isPlaying) break

                val now = SystemClock.elapsedRealtime()
                val deltaMs = (now - lastTickElapsed).coerceIn(0L, 2_500L)
                lastTickElapsed = now

                val currentItem = activePlayer.currentMediaItem
                val songId = extractSongId(currentItem)
                if (songId != trackedSongId) {
                    trackedSongId = songId
                    accumulatedPlayMs = 0L
                    playRecordedForCurrentTrack = false
                }

                if (songId != null && !playRecordedForCurrentTrack) {
                    accumulatedPlayMs += deltaMs
                    val itemDurationMs = activePlayer.duration.takeIf { it > 0L }
                        ?: currentItem?.mediaMetadata?.extras?.getLong(AppConstants.EXTRA_DURATION_MS, 0L)
                        ?: 0L

                    val thirtyPercentMs = (itemDurationMs * PLAY_COUNT_RATIO).toLong()
                    val thresholdMs = if (itemDurationMs > 0L) {
                        minOf(PLAY_COUNT_MIN_MS, thirtyPercentMs).coerceAtLeast(PLAY_COUNT_FLOOR_MS)
                    } else {
                        PLAY_COUNT_MIN_MS
                    }

                    if (accumulatedPlayMs >= thresholdMs) {
                        playRecordedForCurrentTrack = true
                        persistenceScope.launch {
                            runCatching {
                                songStatsDao.recordPlay(songId, System.currentTimeMillis())
                            }
                        }
                    }
                }

                ticksSinceLastPositionSave += 1
                if (ticksSinceLastPositionSave >= POSITION_SAVE_INTERVAL_TICKS) {
                    ticksSinceLastPositionSave = 0
                    persistPositionOnly()
                }
            }
        }
    }

    private fun stopPlaybackMonitor() {
        trackingJob?.cancel()
        trackingJob = null
    }

    private fun persistFullSession() {
        val player = mediaSession?.player ?: return
        val count = player.mediaItemCount
        if (count == 0) return

        val queueEntities = ArrayList<PlaybackQueueEntity>(count)
        for (i in 0 until count) {
            val songId = extractSongId(player.getMediaItemAt(i)) ?: continue
            queueEntities.add(PlaybackQueueEntity(position = queueEntities.size, songId = songId))
        }
        if (queueEntities.isEmpty()) return

        val sessionEntity = PlaybackSessionEntity(
            id = 0,
            currentIndex = player.currentMediaItemIndex.coerceIn(0, queueEntities.lastIndex),
            positionMs = player.currentPosition.coerceAtLeast(0L),
            shuffleEnabled = player.shuffleModeEnabled,
            repeatMode = player.repeatMode,
            updatedAt = System.currentTimeMillis()
        )

        persistenceScope.launch {
            runCatching {
                playbackSessionDao.saveFullSession(queueEntities, sessionEntity)
            }
        }
    }

    private fun persistPositionOnly() {
        val player = mediaSession?.player ?: return
        if (player.mediaItemCount == 0) return

        val currentIndex = player.currentMediaItemIndex.coerceAtLeast(0)
        val positionMs = player.currentPosition.coerceAtLeast(0L)
        val shuffleEnabled = player.shuffleModeEnabled
        val repeatMode = player.repeatMode
        val now = System.currentTimeMillis()

        persistenceScope.launch {
            runCatching {
                playbackSessionDao.updatePosition(
                    currentIndex = currentIndex,
                    positionMs = positionMs,
                    shuffleEnabled = shuffleEnabled,
                    repeatMode = repeatMode,
                    updatedAt = now
                )
            }
        }
    }

    private fun extractSongId(mediaItem: MediaItem?): Long? {
        mediaItem ?: return null
        val fromExtras = mediaItem.mediaMetadata.extras
            ?.getLong(AppConstants.EXTRA_SONG_ID, -1L)
            ?.takeIf { it >= 0L }
        return fromExtras ?: mediaItem.mediaId.toLongOrNull()
    }

    private fun updateCustomLayout() {
        val session = mediaSession ?: return
        session.setCustomLayout(buildCustomLayout(session.player))
    }

    private fun publishSessionExtras() {
        val session = mediaSession ?: return
        val fx = audioEffectsManager.hardwareState
        session.setSessionExtras(
            bundleOf(
                AppConstants.EXTRA_STOP_AFTER_TRACK to stopAfterCurrentTrack,
                AppConstants.EXTRA_SLEEP_TIMER_ACTIVE to sleepTimerManager.isActive,
                AppConstants.EXTRA_SLEEP_TIMER_REMAINING_MS to sleepTimerManager.remainingMs,
                AppConstants.EXTRA_FX_BOUND to fx.isBound,
                AppConstants.EXTRA_EQ_BAND_FREQS_HZ to fx.bandCenterFreqsHz.toIntArray(),
                AppConstants.EXTRA_EQ_MIN_LEVEL_MB to fx.minBandLevelMb,
                AppConstants.EXTRA_EQ_MAX_LEVEL_MB to fx.maxBandLevelMb,
                AppConstants.EXTRA_EQ_AVAILABLE to fx.isEqualizerAvailable,
                AppConstants.EXTRA_BASS_AVAILABLE to fx.isBassBoostAvailable,
                AppConstants.EXTRA_LOUDNESS_AVAILABLE to fx.isLoudnessAvailable,
                AppConstants.EXTRA_FX_ERROR to fx.hasHardwareError
            )
        )
    }

    private fun buildCustomLayout(player: Player): List<CommandButton> {
        val primaryExtraButton = when (latestPreferences.notificationExtraAction) {
            NotificationExtraAction.SHUFFLE -> {
                val shuffleEnabled = player.shuffleModeEnabled
                CommandButton.Builder()
                    .setDisplayName(
                        getString(
                            if (shuffleEnabled) R.string.notif_action_shuffle_on
                            else R.string.notif_action_shuffle_off
                        )
                    )
                    .setIconResId(
                        if (shuffleEnabled) R.drawable.ic_notif_shuffle_on
                        else R.drawable.ic_notif_shuffle_off
                    )
                    .setSessionCommand(shuffleCommand)
                    .setEnabled(true)
                    .build()
            }

            NotificationExtraAction.FAVORITE -> {
                val songId = extractSongId(player.currentMediaItem)
                val isFav = songId != null && songId in favoriteSongIds
                CommandButton.Builder()
                    .setDisplayName(
                        getString(
                            if (isFav) R.string.notif_action_favorite_on
                            else R.string.notif_action_favorite_off
                        )
                    )
                    .setIconResId(
                        if (isFav) R.drawable.ic_notif_favorite_on
                        else R.drawable.ic_notif_favorite_off
                    )
                    .setSessionCommand(favoriteCommand)
                    .setEnabled(songId != null)
                    .build()
            }
        }

        val (repeatLabelRes, repeatIconRes) = when (player.repeatMode) {
            Player.REPEAT_MODE_ALL -> R.string.notif_action_repeat_all to R.drawable.ic_notif_repeat_all
            Player.REPEAT_MODE_ONE -> R.string.notif_action_repeat_one to R.drawable.ic_notif_repeat_one
            else -> R.string.notif_action_repeat_off to R.drawable.ic_notif_repeat_off
        }

        val repeatButton = CommandButton.Builder()
            .setDisplayName(getString(repeatLabelRes))
            .setIconResId(repeatIconRes)
            .setSessionCommand(repeatCommand)
            .setEnabled(true)
            .build()

        return listOf(primaryExtraButton, repeatButton)
    }

    private class LocalMediaBitmapLoader(
        private val context: Context,
        private val executor: ListeningExecutorService
    ) : BitmapLoader {

        override fun supportsMimeType(mimeType: String): Boolean {
            return mimeType.startsWith("image/")
        }

        override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> {
            return executor.submit<Bitmap> {
                BitmapFactory.decodeByteArray(data, 0, data.size)
                    ?: throw IOException("Unable to decode embedded artwork bytes")
            }
        }

        override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> {
            return executor.submit<Bitmap> {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                } ?: throw IOException("Unable to load artwork from URI: $uri")
            }
        }

        override fun loadBitmapFromMetadata(metadata: MediaMetadata): ListenableFuture<Bitmap>? {
            val data = metadata.artworkData
            if (data != null) {
                return decodeBitmap(data)
            }

            val extras = metadata.extras
            val songUriString = extras?.getString(AppConstants.EXTRA_CONTENT_URI)
            val albumId = extras?.getLong(AppConstants.EXTRA_ALBUM_ID, 0L) ?: 0L
            if (!songUriString.isNullOrBlank()) {
                val songUri = Uri.parse(songUriString)
                return executor.submit<Bitmap> {
                    AudioArtworkLoader.loadBitmapBlocking(
                        context = context,
                        songUri = songUri,
                        albumId = albumId,
                        targetSizePx = 512
                    ) ?: throw IOException("No artwork found for $songUri")
                }
            }

            return metadata.artworkUri?.let { loadBitmap(it) }
        }
    }

    companion object {
        private const val MONITOR_TICK_MS = 1_000L
        private const val POSITION_SAVE_INTERVAL_TICKS = 5
        private const val PLAY_COUNT_MIN_MS = 18_000L
        private const val PLAY_COUNT_FLOOR_MS = 3_000L
        private const val PLAY_COUNT_RATIO = 0.30
    }
}
