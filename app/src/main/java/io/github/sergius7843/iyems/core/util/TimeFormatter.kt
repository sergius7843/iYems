package io.github.sergius7843.iyems.core.util

import java.util.Locale

object TimeFormatter {

    fun formatDuration(durationMs: Long): String {
        val safeMs = durationMs.coerceAtLeast(0L)
        val totalSeconds = safeMs / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L

        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    /**
     * Formats technical codec/bitrate metadata (e.g., "FLAC · 940 kbps" or "MP3 · 320 kbps").
     */
    fun formatAudioBadge(mimeType: String?, bitrate: Int, sizeBytes: Long, durationMs: Long): String? {
        val codec = when (mimeType?.lowercase(Locale.US)) {
            "audio/flac", "audio/x-flac" -> "FLAC"
            "audio/mpeg", "audio/mp3" -> "MP3"
            "audio/mp4", "audio/aac", "audio/m4a", "audio/x-m4a" -> "M4A"
            "audio/ogg", "application/ogg" -> "OGG"
            "audio/opus" -> "OPUS"
            "audio/wav", "audio/x-wav", "audio/vnd.wave" -> "WAV"
            else -> mimeType?.substringAfter('/')?.uppercase(Locale.US)?.take(6)
        } ?: return null

        val effectiveBitrateKbps = when {
            bitrate > 0 -> bitrate / 1000
            sizeBytes > 0L && durationMs > 1000L -> ((sizeBytes * 8L) / durationMs).toInt()
            else -> 0
        }

        return if (effectiveBitrateKbps > 0) {
            "$codec · $effectiveBitrateKbps kbps"
        } else {
            codec
        }
    }
}
