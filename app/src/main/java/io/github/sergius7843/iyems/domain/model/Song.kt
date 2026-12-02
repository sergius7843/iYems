package io.github.sergius7843.iyems.domain.model

import android.net.Uri
import androidx.compose.runtime.Immutable

@Immutable
data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val contentUri: Uri,
    val albumArtUri: Uri,
    val folderPath: String,
    val dateAdded: Long,
    val sizeBytes: Long,
    val mimeType: String? = null,
    val bitrate: Int = 0
)
