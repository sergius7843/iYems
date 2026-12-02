package io.github.sergius7843.iyems.data.local.mediastore

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Size
import androidx.compose.runtime.Immutable
import coil.ImageLoader
import coil.decode.DataSource
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.key.Keyer
import coil.request.Options
import coil.size.pxOrElse
import io.github.sergius7843.iyems.core.config.AppConstants
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Immutable
data class SongArtwork(
    val songUri: Uri,
    val albumId: Long
)

/**
 * Reliable multi-strategy local artwork loader for Android 10+ (API 29+).
 * 1. Native MediaStore ContentResolver.loadThumbnail (fast OS cache)
 * 2. Classic MediaStore albumart URI
 * 3. Embedded cover art via MediaMetadataRetriever (handles FLAC, OPUS, M4A)
 */
object AudioArtworkLoader {

    fun loadBitmapBlocking(
        context: Context,
        songUri: Uri,
        albumId: Long,
        targetSizePx: Int = 512
    ): Bitmap? {
        val clampedSize = targetSizePx.coerceIn(96, 1024)

        // Strategy 1: MediaStore thumbnail (API 29+)
        runCatching {
            context.contentResolver.loadThumbnail(
                songUri,
                Size(clampedSize, clampedSize),
                null
            )
        }.getOrNull()?.let { return it }

        // Strategy 2: MediaStore album art content URI
        if (albumId > 0L) {
            runCatching {
                val albumArtUri = ContentUris.withAppendedId(
                    Uri.parse(AppConstants.ALBUM_ART_BASE_URI),
                    albumId
                )
                context.contentResolver.openInputStream(albumArtUri)?.use { stream ->
                    decodeSampledStream(stream.readBytes(), clampedSize)
                }
            }.getOrNull()?.let { return it }
        }

        // Strategy 3: Embedded artwork from audio container
        return runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, songUri)
                val embedded = retriever.embeddedPicture
                if (embedded != null && embedded.isNotEmpty()) {
                    decodeSampledStream(embedded, clampedSize)
                } else {
                    null
                }
            } finally {
                runCatching { retriever.release() }
            }
        }.getOrNull()
    }

    private fun decodeSampledStream(bytes: ByteArray, reqSize: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var inSampleSize = 1
        while (bounds.outWidth / inSampleSize > reqSize * 2 ||
            bounds.outHeight / inSampleSize > reqSize * 2
        ) {
            inSampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOptions)
    }
}

class SongArtworkKeyer : Keyer<SongArtwork> {
    override fun key(data: SongArtwork, options: Options): String {
        val sizeKey = "${options.size.width.pxOrElse { 512 }}x${options.size.height.pxOrElse { 512 }}"
        return if (data.albumId > 0L) {
            "iyems_album_${data.albumId}_$sizeKey"
        } else {
            "iyems_song_${data.songUri}_$sizeKey"
        }
    }
}

class SongArtworkFetcher(
    private val context: Context,
    private val data: SongArtwork,
    private val options: Options
) : Fetcher {

    override suspend fun fetch(): FetchResult? = withContext(Dispatchers.IO) {
        val targetWidth = options.size.width.pxOrElse { 512 }
        val targetHeight = options.size.height.pxOrElse { 512 }
        val targetSize = maxOf(targetWidth, targetHeight).coerceIn(96, 1024)

        val bitmap = AudioArtworkLoader.loadBitmapBlocking(
            context = context,
            songUri = data.songUri,
            albumId = data.albumId,
            targetSizePx = targetSize
        ) ?: return@withContext null

        DrawableResult(
            drawable = BitmapDrawable(context.resources, bitmap),
            isSampled = true,
            dataSource = DataSource.DISK
        )
    }

    class Factory(private val context: Context) : Fetcher.Factory<SongArtwork> {
        override fun create(
            data: SongArtwork,
            options: Options,
            imageLoader: ImageLoader
        ): Fetcher = SongArtworkFetcher(context, data, options)
    }
}
