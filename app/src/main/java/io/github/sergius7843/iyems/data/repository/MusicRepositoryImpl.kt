package io.github.sergius7843.iyems.data.repository

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.sergius7843.iyems.R
import io.github.sergius7843.iyems.core.config.AppConstants
import io.github.sergius7843.iyems.data.local.datastore.UserPreferencesRepository
import io.github.sergius7843.iyems.data.local.mediastore.LocalAudioScanner
import io.github.sergius7843.iyems.domain.model.Album
import io.github.sergius7843.iyems.domain.model.Artist
import io.github.sergius7843.iyems.domain.model.Folder
import io.github.sergius7843.iyems.domain.model.FolderFilterMode
import io.github.sergius7843.iyems.domain.model.Song
import io.github.sergius7843.iyems.domain.repository.MusicRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MusicRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val scanner: LocalAudioScanner,
    private val preferencesRepository: UserPreferencesRepository
) : MusicRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val scanMutex = Mutex()

    private val _allScannedSongs = MutableStateFlow<List<Song>>(emptyList())
    override val allScannedSongs: StateFlow<List<Song>> = _allScannedSongs.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    override val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    override val songs: StateFlow<List<Song>> = combine(
        _allScannedSongs,
        preferencesRepository.userPreferences
    ) { scanned, prefs ->
        val minDurationMs = prefs.minDurationSeconds * 1_000L
        scanned.filter { song ->
            val passesDuration = song.durationMs >= minDurationMs
            val passesFolder = when (prefs.folderFilterMode) {
                FolderFilterMode.BLACKLIST -> song.folderPath !in prefs.blacklistedFolders
                FolderFilterMode.WHITELIST -> song.folderPath in prefs.whitelistedFolders
            }
            passesDuration && passesFolder
        }
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = emptyList()
    )

    override val albums: StateFlow<List<Album>> = songs
        .map { filtered ->
            filtered
                .groupBy { it.albumId }
                .map { (albumId, albumSongs) ->
                    val lead = albumSongs.first()
                    Album(
                        id = albumId,
                        name = lead.album,
                        artist = lead.artist,
                        songCount = albumSongs.size,
                        coverSongUri = lead.contentUri,
                        totalDurationMs = albumSongs.sumOf { it.durationMs }
                    )
                }
                .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
        }
        .stateIn(
            scope = scope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    override val artists: StateFlow<List<Artist>> = songs
        .map { filtered ->
            filtered
                .groupBy { it.artist }
                .map { (artistName, artistSongs) ->
                    val lead = artistSongs.first()
                    Artist(
                        name = artistName,
                        songCount = artistSongs.size,
                        albumCount = artistSongs.map { it.albumId }.distinct().size,
                        coverSongUri = lead.contentUri,
                        coverAlbumId = lead.albumId
                    )
                }
                .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
        }
        .stateIn(
            scope = scope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    override val folders: StateFlow<List<Folder>> = songs
        .map { buildFolders(it) }
        .stateIn(
            scope = scope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    override val rawFolders: StateFlow<List<Folder>> = _allScannedSongs
        .map { buildFolders(it) }
        .stateIn(
            scope = scope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    override suspend fun scanLocalAudio() {
        scanMutex.withLock {
            _isScanning.value = true
            try {
                val scanned = scanner.scan()
                val detectedJunkFolders = scanned
                    .map { it.folderPath }
                    .distinct()
                    .filter { isDefaultJunkFolder(it) }
                    .toSet()

                preferencesRepository.initializeDefaultBlacklistIfNeeded(detectedJunkFolders)
                _allScannedSongs.value = scanned
            } finally {
                _isScanning.value = false
            }
        }
    }

    private fun buildFolders(trackList: List<Song>): List<Folder> {
        val rootLabel = context.getString(R.string.root_folder_name)
        return trackList
            .groupBy { it.folderPath }
            .map { (path, folderSongs) ->
                val lead = folderSongs.first()
                val displayName = path
                    .trimEnd('/')
                    .substringAfterLast('/')
                    .ifBlank { rootLabel }

                Folder(
                    path = path,
                    displayName = displayName,
                    songCount = folderSongs.size,
                    coverSongUri = lead.contentUri,
                    coverAlbumId = lead.albumId
                )
            }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.displayName })
    }

    private fun isDefaultJunkFolder(folderPath: String): Boolean {
        if (folderPath.isBlank()) return false
        val normalized = folderPath.lowercase(Locale.US)
        val segments = normalized.split('/').filter { it.isNotBlank() }
        return AppConstants.DEFAULT_JUNK_FOLDER_KEYWORDS.any { keyword ->
            segments.any { seg -> seg == keyword || seg.contains(keyword) } ||
                normalized.contains(keyword)
        }
    }
}
