package io.github.sergius7843.iyems.player

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import androidx.media3.common.C
import io.github.sergius7843.iyems.domain.model.EqHardwareState
import io.github.sergius7843.iyems.domain.model.EqPresetCurves
import io.github.sergius7843.iyems.domain.model.UserPreferences

/**
 * Service-scoped native Android AudioFX manager (Equalizer, BassBoost, LoudnessEnhancer).
 * Never attaches to audioSessionId == 0 or C.AUDIO_SESSION_ID_UNSET, and wraps every OEM
 * hardware call in runCatching so restrictive ROMs degrade gracefully without crashes.
 */
class AudioEffectsManager(
    private val onHardwareStateChanged: (EqHardwareState) -> Unit
) {
    private var attachedSessionId: Int = C.AUDIO_SESSION_ID_UNSET
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null

    var hardwareState: EqHardwareState = EqHardwareState()
        private set

    fun attachToSession(audioSessionId: Int, preferences: UserPreferences) {
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId <= 0) {
            return
        }
        if (attachedSessionId == audioSessionId && hardwareState.isBound) {
            applyPreferences(preferences)
            return
        }

        releaseEffectsOnly()
        attachedSessionId = audioSessionId

        var eqAvailable = false
        var bassAvailable = false
        var loudnessAvailable = false
        var anyError = false
        var freqs = EqHardwareState.DEFAULT_BAND_FREQS_HZ
        var minLevel = EqHardwareState.DEFAULT_MIN_LEVEL_MB
        var maxLevel = EqHardwareState.DEFAULT_MAX_LEVEL_MB

        // 1. Equalizer
        runCatching {
            val eq = Equalizer(0, audioSessionId)
            val bandCount = eq.numberOfBands.toInt().coerceAtLeast(0)
            val range = eq.bandLevelRange
            if (bandCount > 0 && range != null && range.size >= 2) {
                minLevel = range[0].toInt()
                maxLevel = range[1].toInt()
                freqs = (0 until bandCount).map { idx ->
                    (eq.getCenterFreq(idx.toShort()) / 1000).coerceAtLeast(20)
                }
            }
            equalizer = eq
            eqAvailable = bandCount > 0
        }.onFailure {
            equalizer = null
            eqAvailable = false
            anyError = true
        }

        // 2. BassBoost
        runCatching {
            val bass = BassBoost(0, audioSessionId)
            bassBoost = bass
            bassAvailable = bass.strengthSupported
        }.onFailure {
            bassBoost = null
            bassAvailable = false
            anyError = true
        }

        // 3. LoudnessEnhancer
        runCatching {
            val loudness = LoudnessEnhancer(audioSessionId)
            loudnessEnhancer = loudness
            loudnessAvailable = true
        }.onFailure {
            loudnessEnhancer = null
            loudnessAvailable = false
            anyError = true
        }

        hardwareState = EqHardwareState(
            isBound = true,
            bandCenterFreqsHz = freqs,
            minBandLevelMb = minLevel,
            maxBandLevelMb = maxLevel,
            isEqualizerAvailable = eqAvailable,
            isBassBoostAvailable = bassAvailable,
            isLoudnessAvailable = loudnessAvailable,
            hasHardwareError = anyError
        )

        applyPreferences(preferences)
        onHardwareStateChanged(hardwareState)
    }

    fun applyPreferences(preferences: UserPreferences) {
        if (!hardwareState.isBound) return

        // Apply Equalizer bands
        equalizer?.let { eq ->
            runCatching {
                eq.enabled = preferences.eqEnabled
                if (preferences.eqEnabled) {
                    val levels = EqPresetCurves.levelsForPreset(
                        preset = preferences.eqPreset,
                        bandCenterFreqsHz = hardwareState.bandCenterFreqsHz,
                        minLevelMb = hardwareState.minBandLevelMb,
                        maxLevelMb = hardwareState.maxBandLevelMb,
                        customLevels = preferences.eqBandLevelsMb
                    )
                    val bandCount = minOf(eq.numberOfBands.toInt(), levels.size)
                    for (i in 0 until bandCount) {
                        val clamped = levels[i].coerceIn(
                            hardwareState.minBandLevelMb,
                            hardwareState.maxBandLevelMb
                        )
                        eq.setBandLevel(i.toShort(), clamped.toShort())
                    }
                }
            }.onFailure {
                markHardwareError(eqFailed = true)
            }
        }

        // Apply BassBoost
        bassBoost?.let { bass ->
            runCatching {
                val shouldEnable = preferences.eqEnabled && preferences.bassBoostStrength > 0
                bass.enabled = shouldEnable
                if (shouldEnable && bass.strengthSupported) {
                    val strength = preferences.bassBoostStrength.coerceIn(0, 1000).toShort()
                    bass.setStrength(strength)
                }
            }.onFailure {
                markHardwareError(bassFailed = true)
            }
        }

        // Apply LoudnessEnhancer
        loudnessEnhancer?.let { loudness ->
            runCatching {
                val shouldEnable = preferences.eqEnabled && preferences.loudnessGainMb > 0
                loudness.enabled = shouldEnable
                if (shouldEnable) {
                    val gain = preferences.loudnessGainMb.coerceIn(0, 1500)
                    loudness.setTargetGain(gain)
                }
            }.onFailure {
                markHardwareError(loudnessFailed = true)
            }
        }
    }

    fun release() {
        releaseEffectsOnly()
        attachedSessionId = C.AUDIO_SESSION_ID_UNSET
        hardwareState = EqHardwareState(isBound = false)
    }

    private fun releaseEffectsOnly() {
        runCatching { equalizer?.release() }
        equalizer = null
        runCatching { bassBoost?.release() }
        bassBoost = null
        runCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = null
    }

    private fun markHardwareError(
        eqFailed: Boolean = false,
        bassFailed: Boolean = false,
        loudnessFailed: Boolean = false
    ) {
        val updated = hardwareState.copy(
            isEqualizerAvailable = if (eqFailed) false else hardwareState.isEqualizerAvailable,
            isBassBoostAvailable = if (bassFailed) false else hardwareState.isBassBoostAvailable,
            isLoudnessAvailable = if (loudnessFailed) false else hardwareState.isLoudnessAvailable,
            hasHardwareError = true
        )
        if (updated != hardwareState) {
            hardwareState = updated
            onHardwareStateChanged(updated)
        }
    }
}
