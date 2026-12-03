package io.github.sergius7843.iyems.domain.model

import androidx.compose.runtime.Immutable

enum class EqPreset {
    FLAT,
    BASS_BOOST,
    ROCK,
    ELECTRONIC,
    VOCAL,
    CUSTOM
}

enum class NotificationExtraAction {
    SHUFFLE,
    FAVORITE
}

@Immutable
data class EqBandInfo(
    val index: Int,
    val centerFreqHz: Int,
    val levelMb: Int
)

@Immutable
data class EqHardwareState(
    val isBound: Boolean = false,
    val bandCenterFreqsHz: List<Int> = DEFAULT_BAND_FREQS_HZ,
    val minBandLevelMb: Int = DEFAULT_MIN_LEVEL_MB,
    val maxBandLevelMb: Int = DEFAULT_MAX_LEVEL_MB,
    val isEqualizerAvailable: Boolean = true,
    val isBassBoostAvailable: Boolean = true,
    val isLoudnessAvailable: Boolean = true,
    val hasHardwareError: Boolean = false
) {
    companion object {
        val DEFAULT_BAND_FREQS_HZ = listOf(60, 230, 910, 3600, 14000)
        const val DEFAULT_MIN_LEVEL_MB = -1500
        const val DEFAULT_MAX_LEVEL_MB = 1500
    }
}

object EqPresetCurves {

    /**
     * Generates frequency-aware millibel levels for any hardware band layout (5, 7, 10+ bands).
     */
    fun levelsForPreset(
        preset: EqPreset,
        bandCenterFreqsHz: List<Int>,
        minLevelMb: Int,
        maxLevelMb: Int,
        customLevels: List<Int> = emptyList()
    ): List<Int> {
        if (bandCenterFreqsHz.isEmpty()) return emptyList()

        if (preset == EqPreset.CUSTOM) {
            return bandCenterFreqsHz.indices.map { idx ->
                (customLevels.getOrNull(idx) ?: 0).coerceIn(minLevelMb, maxLevelMb)
            }
        }

        return bandCenterFreqsHz.map { freq ->
            val rawMb = when (preset) {
                EqPreset.FLAT -> 0
                EqPreset.BASS_BOOST -> when {
                    freq <= 120 -> 600
                    freq <= 350 -> 350
                    freq <= 1200 -> 0
                    freq <= 4500 -> 50
                    else -> 150
                }
                EqPreset.ROCK -> when {
                    freq <= 120 -> 450
                    freq <= 350 -> 200
                    freq <= 1200 -> -150
                    freq <= 4500 -> 250
                    else -> 450
                }
                EqPreset.ELECTRONIC -> when {
                    freq <= 120 -> 550
                    freq <= 350 -> 150
                    freq <= 1200 -> -100
                    freq <= 4500 -> 300
                    else -> 500
                }
                EqPreset.VOCAL -> when {
                    freq <= 120 -> -250
                    freq <= 350 -> 100
                    freq <= 1200 -> 400
                    freq <= 4500 -> 450
                    else -> 150
                }
                EqPreset.CUSTOM -> 0
            }
            rawMb.coerceIn(minLevelMb, maxLevelMb)
        }
    }

    fun formatFrequency(hz: Int): String {
        return if (hz >= 1000) {
            val khz = hz / 1000.0
            if (hz % 1000 == 0) "${hz / 1000} kHz" else String.format(java.util.Locale.US, "%.1f kHz", khz)
        } else {
            "$hz Hz"
        }
    }

    fun formatDecibels(millibels: Int): String {
        val db = millibels / 100.0
        val sign = if (millibels > 0) "+" else ""
        return String.format(java.util.Locale.US, "%s%.1f dB", sign, db)
    }
}
