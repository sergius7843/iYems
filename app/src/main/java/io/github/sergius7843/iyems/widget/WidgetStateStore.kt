package io.github.sergius7843.iyems.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.toArgb
import androidx.glance.appwidget.updateAll
import io.github.sergius7843.iyems.core.theme.DynamicAuraExtractor
import io.github.sergius7843.iyems.core.theme.ObsidianPalette
import io.github.sergius7843.iyems.data.local.mediastore.AudioArtworkLoader
import io.github.sergius7843.iyems.domain.model.NotificationExtraAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class WidgetPlaybackSnapshot(
    val hasTrack: Boolean = false,
    val songId: Long = -1L,
    val title: String = "",
    val artist: String = "",
    val albumId: Long = 0L,
    val isPlaying: Boolean = false,
    val progressFraction: Float = 0f,
    val auraColorArgb: Int = ObsidianPalette.AccentFallback.toArgb(),
    val isFavorite: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val extraAction: NotificationExtraAction = NotificationExtraAction.SHUFFLE,
    val artworkPath: String? = null
)

/**
 * Lightweight widget snapshot cache + resized (<= 220x220 px) artwork persistence for Jetpack Glance.
 * Strictly avoids TransactionTooLargeException on HyperOS/MIUI and never triggers per-second updates.
 */
object WidgetStateStore {

    private const val PREFS_NAME = "iyems_widget_state"
    private const val MAX_ARTWORK_PX = 220

    private const val KEY_HAS_TRACK = "has_track"
    private const val KEY_SONG_ID = "song_id"
    private const val KEY_TITLE = "title"
    private const val KEY_ARTIST = "artist"
    private const val KEY_ALBUM_ID = "album_id"
    private const val KEY_IS_PLAYING = "is_playing"
    private const val KEY_PROGRESS = "progress"
    private const val KEY_AURA_ARGB = "aura_argb"
    private const val KEY_IS_FAVORITE = "is_favorite"
    private const val KEY_SHUFFLE = "shuffle"
    private const val KEY_EXTRA_ACTION = "extra_action"
    private const val KEY_ARTWORK_PATH = "artwork_path"
    private const val KEY_CACHED_ART_ALBUM_ID = "cached_art_album_id"

    fun readSnapshot(context: Context): WidgetPlaybackSnapshot {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val extraName = prefs.getString(KEY_EXTRA_ACTION, NotificationExtraAction.SHUFFLE.name)
        val extra = NotificationExtraAction.entries.firstOrNull { it.name == extraName }
            ?: NotificationExtraAction.SHUFFLE

        return WidgetPlaybackSnapshot(
            hasTrack = prefs.getBoolean(KEY_HAS_TRACK, false),
            songId = prefs.getLong(KEY_SONG_ID, -1L),
            title = prefs.getString(KEY_TITLE, "").orEmpty(),
            artist = prefs.getString(KEY_ARTIST, "").orEmpty(),
            albumId = prefs.getLong(KEY_ALBUM_ID, 0L),
            isPlaying = prefs.getBoolean(KEY_IS_PLAYING, false),
            progressFraction = prefs.getFloat(KEY_PROGRESS, 0f).coerceIn(0f, 1f),
            auraColorArgb = prefs.getInt(KEY_AURA_ARGB, ObsidianPalette.AccentFallback.toArgb()),
            isFavorite = prefs.getBoolean(KEY_IS_FAVORITE, false),
            shuffleEnabled = prefs.getBoolean(KEY_SHUFFLE, false),
            extraAction = extra,
            artworkPath = prefs.getString(KEY_ARTWORK_PATH, null)
        )
    }

    fun loadCachedArtworkBitmap(artworkPath: String?): Bitmap? {
        if (artworkPath.isNullOrBlank()) return null
        val file = File(artworkPath)
        if (!file.exists()) return null
        return runCatching {
            val decoded = BitmapFactory.decodeFile(file.absolutePath) ?: return@runCatching null
            ensureMaxDimension(decoded, MAX_ARTWORK_PX)
        }.getOrNull()
    }

    suspend fun updateAndPushWidgets(
        context: Context,
        songId: Long?,
        songUri: Uri?,
        title: String,
        artist: String,
        albumId: Long,
        isPlaying: Boolean,
        progressFraction: Float,
        isFavorite: Boolean,
        shuffleEnabled: Boolean,
        extraAction: NotificationExtraAction,
        dynamicAuraEnabled: Boolean
    ) = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val hasTrack = songId != null && songId >= 0L && songUri != null

        var artworkPath = prefs.getString(KEY_ARTWORK_PATH, null)
        var auraArgb = prefs.getInt(KEY_AURA_ARGB, ObsidianPalette.AccentFallback.toArgb())
        val prevCachedAlbumId = prefs.getLong(KEY_CACHED_ART_ALBUM_ID, Long.MIN_VALUE)
        val prevSongId = prefs.getLong(KEY_SONG_ID, -1L)

        val needReloadArt = hasTrack && (
            (albumId > 0L && albumId != prevCachedAlbumId) ||
                (albumId <= 0L && songId != prevSongId) ||
                artworkPath.isNullOrBlank() ||
                !File(artworkPath).exists()
            )

        if (!hasTrack) {
            artworkPath = null
            auraArgb = ObsidianPalette.AccentFallback.toArgb()
        } else if (needReloadArt) {
            val bitmap = AudioArtworkLoader.loadBitmapBlocking(
                context = context,
                songUri = songUri!!,
                albumId = albumId,
                targetSizePx = MAX_ARTWORK_PX
            )?.let { ensureMaxDimension(it, MAX_ARTWORK_PX) }

            if (bitmap != null) {
                auraArgb = if (dynamicAuraEnabled) {
                    DynamicAuraExtractor.extractNormalizedColor(bitmap).toArgb()
                } else {
                    ObsidianPalette.AccentFallback.toArgb()
                }
                artworkPath = saveResizedThumbnail(context, bitmap, albumId, songId ?: 0L)
            } else {
                artworkPath = null
                auraArgb = ObsidianPalette.AccentFallback.toArgb()
            }
        } else if (!dynamicAuraEnabled) {
            auraArgb = ObsidianPalette.AccentFallback.toArgb()
        } else if (auraArgb == ObsidianPalette.AccentFallback.toArgb() && artworkPath != null) {
            loadCachedArtworkBitmap(artworkPath)?.let { bmp ->
                auraArgb = DynamicAuraExtractor.extractNormalizedColor(bmp).toArgb()
            }
        }

        prefs.edit()
            .putBoolean(KEY_HAS_TRACK, hasTrack)
            .putLong(KEY_SONG_ID, songId ?: -1L)
            .putString(KEY_TITLE, title)
            .putString(KEY_ARTIST, artist)
            .putLong(KEY_ALBUM_ID, albumId)
            .putBoolean(KEY_IS_PLAYING, isPlaying)
            .putFloat(KEY_PROGRESS, progressFraction.coerceIn(0f, 1f))
            .putInt(KEY_AURA_ARGB, auraArgb)
            .putBoolean(KEY_IS_FAVORITE, isFavorite)
            .putBoolean(KEY_SHUFFLE, shuffleEnabled)
            .putString(KEY_EXTRA_ACTION, extraAction.name)
            .putString(KEY_ARTWORK_PATH, artworkPath)
            .putLong(KEY_CACHED_ART_ALBUM_ID, if (hasTrack) albumId else Long.MIN_VALUE)
            .apply()

        runCatching { CompactPlayerWidget().updateAll(context) }
        runCatching { ExpandedPlayerWidget().updateAll(context) }
    }

    private fun saveResizedThumbnail(
        context: Context,
        bitmap: Bitmap,
        albumId: Long,
        songId: Long
    ): String? {
        return runCatching {
            val dir = File(context.cacheDir, "widget_art").apply { mkdirs() }
            // Keep cache folder minimal: remove stale previous widget thumbnails
            dir.listFiles()?.forEach { old -> old.delete() }
            val file = File(dir, "cover_${if (albumId > 0L) albumId else songId}.jpg")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            }
            file.absolutePath
        }.getOrNull()
    }

    private fun ensureMaxDimension(source: Bitmap, maxPx: Int): Bitmap {
        val w = source.width
        val h = source.height
        if (w <= maxPx && h <= maxPx) return source
        val scale = maxPx.toFloat() / maxOf(w, h).toFloat()
        val targetW = (w * scale).toInt().coerceAtLeast(1)
        val targetH = (h * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }
}
