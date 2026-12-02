package io.github.sergius7843.iyems.domain.model

import android.net.Uri
import androidx.compose.runtime.Immutable

@Immutable
data class Album(
    val id: Long,
    val name: String,
    val artist: String,
    val songCount: Int,
    val coverSongUri: Uri,
    val totalDurationMs: Long
)

@Immutable
data class Artist(
    val name: String,
    val songCount: Int,
    val albumCount: Int,
    val coverSongUri: Uri,
    val coverAlbumId: Long
)

@Immutable
data class Folder(
    val path: String,
    val displayName: String,
    val songCount: Int,
    val coverSongUri: Uri,
    val coverAlbumId: Long
)

@Immutable
data class Playlist(
    val id: Long,
    val name: String,
    val songCount: Int,
    val createdAt: Long,
    val coverSongUri: Uri? = null,
    val coverAlbumId: Long = 0L
)

enum class SmartPlaylistType {
    FAVORITES,
    RECENTLY_ADDED,
    MOST_PLAYED
}

enum class FolderFilterMode {
    BLACKLIST,
    WHITELIST
}
