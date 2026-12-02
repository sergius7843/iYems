package io.github.sergius7843.iyems.ui.songs

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sergius7843.iyems.data.local.datastore.UserPreferencesRepository
import io.github.sergius7843.iyems.domain.model.Song
import io.github.sergius7843.iyems.domain.model.SortOrder
import io.github.sergius7843.iyems.domain.repository.MusicRepository
import io.github.sergius7843.iyems.player.MusicController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class SongsUiState(
    val songs: List<Song> = emptyList(),
    val totalLibraryCount: Int = 0,
    val searchQuery: String = "",
    val sortOrder: SortOrder = SortOrder.TITLE,
    val sortAscending: Boolean = true,
    val isScanning: Boolean = false,
    val activeSongId: Long? = null,
    val isPlaying: Boolean = false
)

@HiltViewModel
class SongsViewModel @Inject constructor(
    private val musicRepository: MusicRepository,
    private val musicController: MusicController,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")

    val uiState: StateFlow<SongsUiState> = combine(
        musicRepository.songs,
        musicRepository.isScanning,
        searchQuery,
        preferencesRepository.userPreferences,
        musicController.playbackState
    ) { allSongs, isScanning, query, prefs, playback ->
        val trimmed = query.trim()
        val filtered = if (trimmed.isEmpty()) {
            allSongs
        } else {
            allSongs.filter { song ->
                song.title.contains(trimmed, ignoreCase = true) ||
                    song.artist.contains(trimmed, ignoreCase = true) ||
                    song.album.contains(trimmed, ignoreCase = true)
            }
        }

        val sorted = sortSongs(filtered, prefs.sortOrder, prefs.sortAscending)

        SongsUiState(
            songs = sorted,
            totalLibraryCount = allSongs.size,
            searchQuery = query,
            sortOrder = prefs.sortOrder,
            sortAscending = prefs.sortAscending,
            isScanning = isScanning,
            activeSongId = playback.currentSong?.id,
            isPlaying = playback.isPlaying
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SongsUiState(isScanning = true)
    )

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun onSortSelected(order: SortOrder, ascending: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setSortOption(order, ascending)
        }
    }

    fun rescanLibrary() {
        viewModelScope.launch {
            musicRepository.scanLocalAudio()
        }
    }

    fun playSongAt(index: Int) {
        val currentList = uiState.value.songs
        if (currentList.isEmpty()) return
        musicController.playSongs(
            songs = currentList,
            startIndex = index,
            enableShuffle = false
        )
    }

    fun shuffleAll() {
        val currentList = uiState.value.songs
        if (currentList.isEmpty()) return
        musicController.shuffleAll(currentList)
    }

    private fun sortSongs(
        songs: List<Song>,
        order: SortOrder,
        ascending: Boolean
    ): List<Song> {
        val comparator: Comparator<Song> = when (order) {
            SortOrder.TITLE -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.title }
            SortOrder.ARTIST -> compareBy<Song, String>(String.CASE_INSENSITIVE_ORDER) { it.artist }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
            SortOrder.ALBUM -> compareBy<Song, String>(String.CASE_INSENSITIVE_ORDER) { it.album }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
            SortOrder.DATE_ADDED -> compareBy<Song> { it.dateAdded }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
            SortOrder.DURATION -> compareBy<Song> { it.durationMs }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
        }

        return if (ascending) {
            songs.sortedWith(comparator)
        } else {
            songs.sortedWith(comparator.reversed())
        }
    }
}
