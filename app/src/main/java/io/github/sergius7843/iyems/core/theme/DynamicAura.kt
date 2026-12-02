package io.github.sergius7843.iyems.core.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.util.LruCache
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.sergius7843.iyems.data.local.mediastore.SongArtwork
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Extracts and caches contrast-balanced Dynamic Aura accent colors from album artwork.
 * Extraction runs strictly off the main thread (`Dispatchers.Default`) and is cached by `albumId`.
 */
@Singleton
class DynamicAuraExtractor @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val auraCache = LruCache<Long, Color>(MAX_CACHE_ENTRIES)

    suspend fun extractAura(
        songUri: Uri,
        albumId: Long
    ): Color {
        if (albumId > 0L) {
            auraCache.get(albumId)?.let { return it }
        }

        val bitmap = loadSoftwareBitmap(songUri, albumId)
            ?: return ObsidianPalette.AccentFallback

        val extracted = withContext(Dispatchers.Default) {
            extractNormalizedColor(bitmap)
        }

        if (albumId > 0L) {
            auraCache.put(albumId, extracted)
        }
        return extracted
    }

    fun clearCache() {
        auraCache.evictAll()
    }

    private suspend fun loadSoftwareBitmap(songUri: Uri, albumId: Long): Bitmap? {
        return runCatching {
            val request = ImageRequest.Builder(context)
                .data(SongArtwork(songUri = songUri, albumId = albumId))
                .size(PALETTE_SAMPLE_SIZE_PX, PALETTE_SAMPLE_SIZE_PX)
                .allowHardware(false)
                .build()

            val result = context.imageLoader.execute(request)
            if (result is SuccessResult) {
                (result.drawable as? BitmapDrawable)?.bitmap
            } else {
                null
            }
        }.getOrNull()
    }

    companion object {
        private const val MAX_CACHE_ENTRIES = 256
        private const val PALETTE_SAMPLE_SIZE_PX = 128
        private const val MIN_CHROMA_SATURATION = 0.08f
        private const val MIN_NORMALIZED_SATURATION = 0.28f
        private const val MAX_NORMALIZED_SATURATION = 0.84f
        private const val MIN_LIGHTNESS = 0.35f
        private const val MAX_LIGHTNESS = 0.62f

        fun extractNormalizedColor(bitmap: Bitmap): Color {
            val palette = Palette.from(bitmap)
                .maximumColorCount(16)
                .generate()

            val swatch = palette.vibrantSwatch
                ?: palette.lightVibrantSwatch
                ?: palette.mutedSwatch
                ?: palette.darkVibrantSwatch
                ?: palette.dominantSwatch
                ?: return ObsidianPalette.AccentFallback

            return normalizeAuraArgb(swatch.rgb)
        }

        /**
         * Enforces HSL lightness between 0.35f and 0.62f for legible contrast over Obsidian dark surfaces.
         * Grayscale / monochrome covers cleanly fall back to platinum AccentFallback.
         */
        fun normalizeAuraArgb(argb: Int): Color {
            val hsl = FloatArray(3)
            ColorUtils.colorToHSL(argb, hsl)

            if (hsl[1] < MIN_CHROMA_SATURATION) {
                return ObsidianPalette.AccentFallback
            }

            hsl[1] = hsl[1].coerceIn(MIN_NORMALIZED_SATURATION, MAX_NORMALIZED_SATURATION)
            hsl[2] = hsl[2].coerceIn(MIN_LIGHTNESS, MAX_LIGHTNESS)

            return Color(ColorUtils.HSLToColor(hsl))
        }
    }
}
