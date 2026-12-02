package io.github.sergius7843.iyems.ui.settings

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sergius7843.iyems.data.local.datastore.UserPreferencesRepository
import io.github.sergius7843.iyems.domain.model.Folder
import io.github.sergius7843.iyems.domain.model.FolderFilterMode
import io.github.sergius7843.iyems.domain.repository.MusicRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class FolderFilterUiState(
    val folders: List<Folder> = emptyList(),
    val mode: FolderFilterMode = FolderFilterMode.BLACKLIST,
    val checkedFolders: Set<String> = emptySet(),
    val minDurationSeconds: Int = 30
)

@HiltViewModel
class FolderFilterViewModel @Inject constructor(
    musicRepository: MusicRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    val uiState: StateFlow<FolderFilterUiState> = combine(
        musicRepository.rawFolders,
        preferencesRepository.userPreferences
    ) { folders, prefs ->
        val checked = when (prefs.folderFilterMode) {
            FolderFilterMode.BLACKLIST -> prefs.blacklistedFolders
            FolderFilterMode.WHITELIST -> prefs.whitelistedFolders
        }
        FolderFilterUiState(
            folders = folders,
            mode = prefs.folderFilterMode,
            checkedFolders = checked,
            minDurationSeconds = prefs.minDurationSeconds
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = FolderFilterUiState()
    )

    fun setMode(mode: FolderFilterMode) {
        viewModelScope.launch {
            preferencesRepository.setFolderFilterMode(mode)
        }
    }

    fun setMinDurationSeconds(seconds: Int) {
        viewModelScope.launch {
            preferencesRepository.setMinDurationSeconds(seconds)
        }
    }

    fun toggleFolder(path: String) {
        val currentMode = uiState.value.mode
        viewModelScope.launch {
            preferencesRepository.toggleFolderInCurrentMode(path, currentMode)
        }
    }

    fun selectAllFolders() {
        val state = uiState.value
        val allPaths = state.folders.map { it.path }.toSet()
        viewModelScope.launch {
            preferencesRepository.setFoldersForMode(allPaths, state.mode)
        }
    }

    fun clearSelectedFolders() {
        val state = uiState.value
        viewModelScope.launch {
            preferencesRepository.setFoldersForMode(emptySet(), state.mode)
        }
    }
}
