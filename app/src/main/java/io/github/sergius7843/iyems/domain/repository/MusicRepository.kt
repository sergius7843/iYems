package io.github.sergius7843.iyems.domain.repository

import io.github.sergius7843.iyems.domain.model.Album
import io.github.sergius7843.iyems.domain.model.Artist
import io.github.sergius7843.iyems.domain.model.Folder
import io.github.sergius7843.iyems.domain.model.Song
import kotlinx.coroutines.flow.StateFlow

interface MusicRepository {
    /** Raw unfiltered tracks from MediaStore (used for session restore & FolderFilterScreen). */
    val allScannedSongs: StateFlow<List<Song>>

    /** Filtered tracks honoring minimum duration and Blacklist/Whitelist folder rules in real time. */
    val songs: StateFlow<List<Song>>

    /** Derived library collections honoring active filters in real time. */
    val albums: StateFlow<List<Album>>
    val artists: StateFlow<List<Artist>>
    val folders: StateFlow<List<Folder>>

    /** All real audio folders present on the device (unfiltered) for FolderFilterScreen. */
    val rawFolders: StateFlow<List<Folder>>

    val isScanning: StateFlow<Boolean>

    suspend fun scanLocalAudio()
}
