package io.github.sergius7843.iyems.ui

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.sergius7843.iyems.R
import io.github.sergius7843.iyems.core.theme.DynamicAuraExtractor
import io.github.sergius7843.iyems.core.theme.ObsidianPalette
import io.github.sergius7843.iyems.core.util.PermissionHelper
import io.github.sergius7843.iyems.data.local.datastore.UserPreferencesRepository
import io.github.sergius7843.iyems.data.local.db.dao.PlaybackSessionDao
import io.github.sergius7843.iyems.domain.model.PlaybackState
import io.github.sergius7843.iyems.domain.model.Playlist
import io.github.sergius7843.iyems.domain.model.Song
import io.github.sergius7843.iyems.domain.model.UserPreferences
import io.github.sergius7843.iyems.domain.repository.MusicRepository
import io.github.sergius7843.iyems.domain.repository.PlaylistRepository
import io.github.sergius7843.iyems.player.MusicController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MainViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val musicController: MusicController,
    private val musicRepository: MusicRepository,
    private val playlistRepository: PlaylistRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val playbackSessionDao: PlaybackSessionDao,
    private val dynamicAuraExtractor: DynamicAuraExtractor
) : ViewModel() {

    val playbackState: StateFlow<PlaybackState> = musicController.playbackState

    val userPreferences: StateFlow<UserPreferences> = preferencesRepository.userPreferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = UserPreferences()
        )

    val playlists: StateFlow<List<Playlist>> = playlistRepository.playlists
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    val favoriteSongIds: StateFlow<Set<Long>> = playlistRepository.favoriteSongIds
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptySet()
        )

    private val _hasAudioPermission = MutableStateFlow(PermissionHelper.hasAudioPermission(context))
    val hasAudioPermission: StateFlow<Boolean> = _hasAudioPermission.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    val auraColor: StateFlow<Color> = combine(
        playbackState.mapLatest { it.currentSong }.distinctUntilChanged { old, new ->
            old?.albumId == new?.albumId && old?.contentUri == new?.contentUri
        },
        userPreferences.mapLatest { it.dynamicAuraEnabled }.distinctUntilChanged()
    ) { song, auraEnabled ->
        song to auraEnabled
    }.mapLatest { (song, auraEnabled) ->
        if (!auraEnabled || song == null) {
            ObsidianPalette.AccentFallback
        } else {
            dynamicAuraExtractor.extractAura(
                songUri = song.contentUri,
                albumId = song.albumId
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ObsidianPalette.AccentFallback
    )

    private var hasAttemptedSessionRestore = false

    init {
        if (_hasAudioPermission.value) {
            triggerInitialScanIfNeeded()
        }
        observeColdStartSessionRestore()
    }

    fun onAppForeground() {
        musicController.connect()
        refreshPermissionState()
    }

    fun refreshPermissionState() {
        val granted = PermissionHelper.hasAudioPermission(context)
        val wasGranted = _hasAudioPermission.value
        _hasAudioPermission.value = granted
        if (granted && (!wasGranted || musicRepository.allScannedSongs.value.isEmpty())) {
            triggerInitialScanIfNeeded()
        }
    }

    // Playback controls
    fun togglePlayPause() = musicController.togglePlayPause()
    fun seekTo(positionMs: Long) = musicController.seekTo(positionMs)
    fun skipToNext() = musicController.skipToNext()
    fun skipToPrevious() = musicController.skipToPrevious()
    fun toggleShuffle() = musicController.toggleShuffle()
    fun cycleRepeatMode() = musicController.cycleRepeatMode()
    fun toggleStopAfterCurrentTrack() = musicController.toggleStopAfterCurrentTrack()
    fun setSleepTimer(minutes: Int) = musicController.setSleepTimer(minutes)
    fun cancelSleepTimer() = musicController.cancelSleepTimer()

    // Queue controls
    fun playQueueItem(index: Int) = musicController.playQueueItem(index)
    fun moveQueueItem(fromIndex: Int, toIndex: Int) = musicController.moveQueueItem(fromIndex, toIndex)
    fun removeQueueItem(index: Int) = musicController.removeQueueItem(index)

    fun playNext(song: Song) {
        musicController.playNext(song)
        _snackbarMessage.tryEmit(context.getString(R.string.snackbar_play_next))
    }

    fun addToQueue(song: Song) {
        musicController.addToQueue(song)
        _snackbarMessage.tryEmit(context.getString(R.string.snackbar_added_to_queue))
    }

    // Favorites & Playlists
    fun toggleFavorite(songId: Long) {
        viewModelScope.launch {
            playlistRepository.toggleFavorite(songId)
        }
    }

    fun addSongToPlaylist(playlistId: Long, songId: Long, playlistName: String) {
        viewModelScope.launch {
            playlistRepository.addSongToPlaylist(playlistId, songId)
            _snackbarMessage.tryEmit(
                context.getString(R.string.snackbar_added_to_playlist, playlistName)
            )
        }
    }

    fun createPlaylistAndAddSong(playlistName: String, songId: Long) {
        val trimmed = playlistName.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val id = playlistRepository.createPlaylist(trimmed)
            playlistRepository.addSongToPlaylist(id, songId)
            _snackbarMessage.tryEmit(
                context.getString(R.string.snackbar_added_to_playlist, trimmed)
            )
        }
    }

    // Appearance settings
    fun setDynamicAuraEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setDynamicAuraEnabled(enabled)
        }
    }

    fun setTrueBlackOled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setTrueBlackOled(enabled)
        }
    }

    private fun triggerInitialScanIfNeeded() {
        viewModelScope.launch {
            if (musicRepository.allScannedSongs.value.isEmpty()) {
                musicRepository.scanLocalAudio()
            }
        }
    }

    /**
     * Restores the exact last queue, track index, and millisecond position in PAUSED state
     * when the app launches cold (MediaSession connected with an empty queue).
     */
    private fun observeColdStartSessionRestore() {
        viewModelScope.launch {
            combine(
                playbackState.map { it.isConnected }.distinctUntilChanged(),
                musicRepository.allScannedSongs
            ) { connected, scannedSongs ->
                connected to scannedSongs
            }.first { (connected, scannedSongs) ->
                connected && scannedSongs.isNotEmpty()
            }.let { (_, scannedSongs) ->
                if (hasAttemptedSessionRestore) return@launch
                hasAttemptedSessionRestore = true

                // Never interrupt an already-active background service queue
                if (musicController.playbackState.value.queueSize > 0) return@launch

                val (session, queueEntities) = withContext(Dispatchers.IO) {
                    playbackSessionDao.getSession() to playbackSessionDao.getQueue()
                }
                if (session == null || queueEntities.isEmpty()) return@launch

                val songsById = scannedSongs.associateBy { it.id }
                val restoredSongs = ArrayList<Song>(queueEntities.size)
                var adjustedIndex = 0
                queueEntities.forEachIndexed { rawIdx, entity ->
                    val match = songsById[entity.songId]
                    if (match != null) {
                        if (rawIdx == session.currentIndex) {
                            adjustedIndex = restoredSongs.size
                        }
                        restoredSongs.add(match)
                    }
                }
                if (restoredSongs.isEmpty()) return@launch

                val safeIndex = adjustedIndex.coerceIn(0, restoredSongs.lastIndex)
                val targetTrackDuration = restoredSongs[safeIndex].durationMs
                val safePosition = session.positionMs.coerceIn(0L, targetTrackDuration.coerceAtLeast(0L))

                musicController.restorePausedSession(
                    songs = restoredSongs,
                    index = safeIndex,
                    positionMs = safePosition,
                    shuffleEnabled = session.shuffleEnabled,
                    repeatMode = session.repeatMode
                )
            }
        }
    }
}
