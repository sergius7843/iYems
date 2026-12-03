package io.github.sergius7843.iyems.ui.equalizer

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sergius7843.iyems.data.local.datastore.UserPreferencesRepository
import io.github.sergius7843.iyems.domain.model.EqBandInfo
import io.github.sergius7843.iyems.domain.model.EqHardwareState
import io.github.sergius7843.iyems.domain.model.EqPreset
import io.github.sergius7843.iyems.domain.model.EqPresetCurves
import io.github.sergius7843.iyems.player.MusicController
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.roundToInt

@Immutable
data class EqualizerUiState(
    val eqEnabled: Boolean = false,
    val preset: EqPreset = EqPreset.FLAT,
    val bands: List<EqBandInfo> = emptyList(),
    val minBandLevelMb: Int = EqHardwareState.DEFAULT_MIN_LEVEL_MB,
    val maxBandLevelMb: Int = EqHardwareState.DEFAULT_MAX_LEVEL_MB,
    val bassBoostStrength: Int = 0,
    val loudnessGainMb: Int = 0,
    val playbackSpeed: Float = 1.0f,
    val playbackPitch: Float = 1.0f,
    val isBound: Boolean = false,
    val isEqualizerAvailable: Boolean = true,
    val isBassBoostAvailable: Boolean = true,
    val isLoudnessAvailable: Boolean = true,
    val hasHardwareError: Boolean = false
)

@HiltViewModel
class EqualizerViewModel @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    musicController: MusicController
) : ViewModel() {

    val uiState: StateFlow<EqualizerUiState> = combine(
        preferencesRepository.userPreferences,
        musicController.eqHardwareState
    ) { prefs, hw ->
        val freqs = hw.bandCenterFreqsHz
        val levels = EqPresetCurves.levelsForPreset(
            preset = prefs.eqPreset,
            bandCenterFreqsHz = freqs,
            minLevelMb = hw.minBandLevelMb,
            maxLevelMb = hw.maxBandLevelMb,
            customLevels = prefs.eqBandLevelsMb
        )
        val bandList = freqs.mapIndexed { idx, freqHz ->
            EqBandInfo(
                index = idx,
                centerFreqHz = freqHz,
                levelMb = levels.getOrElse(idx) { 0 }
            )
        }

        EqualizerUiState(
            eqEnabled = prefs.eqEnabled,
            preset = prefs.eqPreset,
            bands = bandList,
            minBandLevelMb = hw.minBandLevelMb,
            maxBandLevelMb = hw.maxBandLevelMb,
            bassBoostStrength = prefs.bassBoostStrength,
            loudnessGainMb = prefs.loudnessGainMb,
            playbackSpeed = prefs.playbackSpeed,
            playbackPitch = prefs.playbackPitch,
            isBound = hw.isBound,
            isEqualizerAvailable = hw.isEqualizerAvailable,
            isBassBoostAvailable = hw.isBassBoostAvailable,
            isLoudnessAvailable = hw.isLoudnessAvailable,
            hasHardwareError = hw.hasHardwareError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = EqualizerUiState()
    )

    fun setEqEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setEqEnabled(enabled)
        }
    }

    fun selectPreset(preset: EqPreset) {
        val current = uiState.value
        val freqs = current.bands.map { it.centerFreqHz }
        val levels = EqPresetCurves.levelsForPreset(
            preset = preset,
            bandCenterFreqsHz = freqs,
            minLevelMb = current.minBandLevelMb,
            maxLevelMb = current.maxBandLevelMb,
            customLevels = current.bands.map { it.levelMb }
        )
        viewModelScope.launch {
            preferencesRepository.setEqPreset(preset, levels)
        }
    }

    fun setBandLevel(bandIndex: Int, levelMb: Int) {
        val current = uiState.value
        val updated = current.bands.map { band ->
            if (band.index == bandIndex) {
                levelMb.coerceIn(current.minBandLevelMb, current.maxBandLevelMb)
            } else {
                band.levelMb
            }
        }
        viewModelScope.launch {
            preferencesRepository.setEqCustomBandLevels(updated)
        }
    }

    fun setBassBoostStrength(strength: Int) {
        viewModelScope.launch {
            preferencesRepository.setBassBoostStrength(strength)
        }
    }

    fun setLoudnessGainMb(gainMb: Int) {
        viewModelScope.launch {
            preferencesRepository.setLoudnessGainMb(gainMb)
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val snapped = (speed * 20f).roundToInt() / 20f
        viewModelScope.launch {
            preferencesRepository.setPlaybackSpeed(snapped)
        }
    }

    fun setPlaybackPitch(pitch: Float) {
        val snapped = (pitch * 20f).roundToInt() / 20f
        viewModelScope.launch {
            preferencesRepository.setPlaybackPitch(snapped)
        }
    }

    fun resetSpeedAndPitch() {
        viewModelScope.launch {
            preferencesRepository.resetSpeedAndPitch()
        }
    }
}
