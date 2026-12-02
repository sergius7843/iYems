package io.github.sergius7843.iyems.player

import android.content.ContentUris
import android.net.Uri
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import io.github.sergius7843.iyems.core.config.AppConstants
import io.github.sergius7843.iyems.domain.model.Song

object MediaItemMapper {

    fun Song.toMediaItem(): MediaItem {
        val extras = Bundle().apply {
            putLong(AppConstants.EXTRA_SONG_ID, id)
            putLong(AppConstants.EXTRA_ALBUM_ID, albumId)
            putLong(AppConstants.EXTRA_DURATION_MS, durationMs)
            putString(AppConstants.EXTRA_MIME_TYPE, mimeType)
            putInt(AppConstants.EXTRA_BITRATE, bitrate)
            putString(AppConstants.EXTRA_FOLDER_PATH, folderPath)
            putLong(AppConstants.EXTRA_SIZE_BYTES, sizeBytes)
            putLong(AppConstants.EXTRA_DATE_ADDED, dateAdded)
            putString(AppConstants.EXTRA_CONTENT_URI, contentUri.toString())
        }

        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setArtworkUri(albumArtUri)
            .setExtras(extras)
            .build()

        return MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(contentUri)
            .setMediaMetadata(metadata)
            .build()
    }

    fun MediaItem.toSong(): Song? {
        val metadata = mediaMetadata
        val extras = metadata.extras
        val songId = extras?.getLong(AppConstants.EXTRA_SONG_ID, -1L)
            ?.takeIf { it >= 0L }
            ?: mediaId.toLongOrNull()
            ?: return null

        val contentUriString = extras?.getString(AppConstants.EXTRA_CONTENT_URI)
            ?: localConfiguration?.uri?.toString()
            ?: return null

        val albumId = extras?.getLong(AppConstants.EXTRA_ALBUM_ID, 0L) ?: 0L
        val albumArtUri = metadata.artworkUri
            ?: ContentUris.withAppendedId(Uri.parse(AppConstants.ALBUM_ART_BASE_URI), albumId)

        return Song(
            id = songId,
            title = metadata.title?.toString().orEmpty(),
            artist = metadata.artist?.toString().orEmpty(),
            album = metadata.albumTitle?.toString().orEmpty(),
            albumId = albumId,
            durationMs = extras?.getLong(AppConstants.EXTRA_DURATION_MS, 0L) ?: 0L,
            contentUri = Uri.parse(contentUriString),
            albumArtUri = albumArtUri,
            folderPath = extras?.getString(AppConstants.EXTRA_FOLDER_PATH).orEmpty(),
            dateAdded = extras?.getLong(AppConstants.EXTRA_DATE_ADDED, 0L) ?: 0L,
            sizeBytes = extras?.getLong(AppConstants.EXTRA_SIZE_BYTES, 0L) ?: 0L,
            mimeType = extras?.getString(AppConstants.EXTRA_MIME_TYPE),
            bitrate = extras?.getInt(AppConstants.EXTRA_BITRATE, 0) ?: 0
        )
    }
}
