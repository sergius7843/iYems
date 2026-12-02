package io.github.sergius7843.iyems.data.local.mediastore

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.sergius7843.iyems.R
import io.github.sergius7843.iyems.core.config.AppConstants
import io.github.sergius7843.iyems.domain.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalAudioScanner @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val albumArtBaseUri: Uri = Uri.parse(AppConstants.ALBUM_ART_BASE_URI)

    suspend fun scan(): List<Song> = withContext(Dispatchers.IO) {
        val songs = mutableListOf<Song>()

        val unknownTitle = context.getString(R.string.unknown_title)
        val unknownArtist = context.getString(R.string.unknown_artist)
        val unknownAlbum = context.getString(R.string.unknown_album)

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.RELATIVE_PATH)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.MIME_TYPE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(MediaStore.Audio.Media.BITRATE)
            }
        }.toTypedArray()

        val selection = buildString {
            append("${MediaStore.Audio.Media.DURATION} > 0 AND (")
            append("${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ")
            append("${MediaStore.Audio.Media.MIME_TYPE} IN (")
            append("'audio/mpeg', 'audio/mp3', 'audio/flac', 'audio/x-flac', ")
            append("'audio/ogg', 'application/ogg', 'audio/wav', 'audio/x-wav', ")
            append("'audio/mp4', 'audio/aac', 'audio/m4a', 'audio/x-m4a', 'audio/opus'")
            append("))")
        }

        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        runCatching {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val relativePathCol = cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val mimeCol = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
                val bitrateCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.BITRATE)
                } else {
                    -1
                }

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val albumId = cursor.getLong(albumIdCol)
                    val durationMs = cursor.getLong(durationCol)
                    if (durationMs <= 0L) continue

                    val rawTitle = cursor.getString(titleCol)?.trim()
                    val rawArtist = cursor.getString(artistCol)?.trim()
                    val rawAlbum = cursor.getString(albumCol)?.trim()

                    val title = if (rawTitle.isNullOrBlank() || rawTitle == MEDIASTORE_UNKNOWN) {
                        unknownTitle
                    } else {
                        rawTitle
                    }
                    val artist = if (rawArtist.isNullOrBlank() || rawArtist == MEDIASTORE_UNKNOWN) {
                        unknownArtist
                    } else {
                        rawArtist
                    }
                    val album = if (rawAlbum.isNullOrBlank() || rawAlbum == MEDIASTORE_UNKNOWN) {
                        unknownAlbum
                    } else {
                        rawAlbum
                    }

                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id
                    )
                    val albumArtUri = ContentUris.withAppendedId(albumArtBaseUri, albumId)
                    val folderPath = if (relativePathCol >= 0) {
                        cursor.getString(relativePathCol)?.trimEnd('/') ?: ""
                    } else {
                        ""
                    }
                    val dateAdded = cursor.getLong(dateAddedCol)
                    val sizeBytes = cursor.getLong(sizeCol)
                    val mimeType = if (mimeCol >= 0) cursor.getString(mimeCol) else null
                    val bitrate = if (bitrateCol >= 0) cursor.getInt(bitrateCol) else 0

                    songs.add(
                        Song(
                            id = id,
                            title = title,
                            artist = artist,
                            album = album,
                            albumId = albumId,
                            durationMs = durationMs,
                            contentUri = contentUri,
                            albumArtUri = albumArtUri,
                            folderPath = folderPath,
                            dateAdded = dateAdded,
                            sizeBytes = sizeBytes,
                            mimeType = mimeType,
                            bitrate = bitrate
                        )
                    )
                }
            }
        }

        songs
    }

    companion object {
        private const val MEDIASTORE_UNKNOWN = "<unknown>"
    }
}
