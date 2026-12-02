package io.github.sergius7843.iyems.ui.playlists

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sergius7843.iyems.domain.model.Playlist
import io.github.sergius7843.iyems.domain.model.SmartPlaylistType
import io.github.sergius7843.iyems.domain.model.Song
import io.github.sergius7843.iyems.domain.repository.PlaylistRepository
import io.github.sergius7843.iyems.player.MusicController
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class PlaylistsUiState(
    val customPlaylists: List<Playlist> = emptyList(),
    val favoritesCount: Int = 0,
    val recentlyAddedCount: Int = 0,
    val mostPlayedCount: Int = 0
)

@HiltViewModel
class PlaylistsViewModel @Inject constructor(
    private val playlistRepository: PlaylistRepository,
    private val musicController: MusicController
) : ViewModel() {

    val uiState: StateFlow<PlaylistsUiState> = combine(
        playlistRepository.playlists,
        playlistRepository.observeSmartPlaylistSongs(SmartPlaylistType.FAVORITES),
        playlistRepository.observeSmartPlaylistSongs(SmartPlaylistType.RECENTLY_ADDED),
        playlistRepository.observeSmartPlaylistSongs(SmartPlaylistType.MOST_PLAYED)
    ) { custom, favs, recent, mostPlayed ->
        PlaylistsUiState(
            customPlaylists = custom,
            favoritesCount = favs.size,
            recentlyAddedCount = recent.size,
            mostPlayedCount = mostPlayed.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = PlaylistsUiState()
    )

    val playbackState = musicController.playbackState

    fun observePlaylist(playlistId: Long): Flow<Playlist?> =
        playlistRepository.observePlaylist(playlistId)

    fun observePlaylistSongs(playlistId: Long): Flow<List<Song>> =
        playlistRepository.observePlaylistSongs(playlistId)

    fun observeSmartPlaylistSongs(type: SmartPlaylistType): Flow<List<Song>> =
        playlistRepository.observeSmartPlaylistSongs(type)

    fun createPlaylist(name: String) {
        viewModelScope.launch {
            if (name.isNotBlank()) {
                playlistRepository.createPlaylist(name)
            }
        }
    }

    fun renamePlaylist(playlistId: Long, newName: String) {
        viewModelScope.launch {
            if (newName.isNotBlank()) {
                playlistRepository.renamePlaylist(playlistId, newName)
            }
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            playlistRepository.deletePlaylist(playlistId)
        }
    }

    fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch {
            playlistRepository.removeSongFromPlaylist(playlistId, songId)
        }
    }

    fun playSongs(songs: List<Song>, startIndex: Int = 0) {
        if (songs.isEmpty()) return
        musicController.playSongs(songs = songs, startIndex = startIndex, enableShuffle = false)
    }

    fun shuffleSongs(songs: List<Song>) {
        if (songs.isEmpty()) return
        musicController.shuffleAll(songs)
    }
}
