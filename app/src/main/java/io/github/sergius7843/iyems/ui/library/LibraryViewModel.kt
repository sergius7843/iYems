package io.github.sergius7843.iyems.ui.library

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sergius7843.iyems.domain.model.Album
import io.github.sergius7843.iyems.domain.model.Artist
import io.github.sergius7843.iyems.domain.model.Folder
import io.github.sergius7843.iyems.domain.model.Song
import io.github.sergius7843.iyems.domain.repository.MusicRepository
import io.github.sergius7843.iyems.player.MusicController
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@Immutable
data class LibraryUiState(
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val folders: List<Folder> = emptyList(),
    val filteredSongs: List<Song> = emptyList(),
    val activeSongId: Long? = null,
    val isPlaying: Boolean = false
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    musicRepository: MusicRepository,
    private val musicController: MusicController
) : ViewModel() {

    val uiState: StateFlow<LibraryUiState> = combine(
        musicRepository.albums,
        musicRepository.artists,
        musicRepository.folders,
        musicRepository.songs,
        musicController.playbackState
    ) { albums, artists, folders, songs, playback ->
        LibraryUiState(
            albums = albums,
            artists = artists,
            folders = folders,
            filteredSongs = songs,
            activeSongId = playback.currentSong?.id,
            isPlaying = playback.isPlaying
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = LibraryUiState()
    )

    fun playSongs(songs: List<Song>, startIndex: Int = 0) {
        if (songs.isEmpty()) return
        musicController.playSongs(songs = songs, startIndex = startIndex, enableShuffle = false)
    }

    fun shuffleSongs(songs: List<Song>) {
        if (songs.isEmpty()) return
        musicController.shuffleAll(songs)
    }
}
