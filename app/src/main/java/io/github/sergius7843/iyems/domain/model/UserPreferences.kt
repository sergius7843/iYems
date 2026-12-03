package io.github.sergius7843.iyems.domain.model

import androidx.compose.runtime.Immutable
import io.github.sergius7843.iyems.core.config.AppConstants

@Immutable
data class UserPreferences(
    val dynamicAuraEnabled: Boolean = true,
    val trueBlackOled: Boolean = false,
    val sortOrder: SortOrder = SortOrder.TITLE,
    val sortAscending: Boolean = true,
    val minDurationSeconds: Int = AppConstants.DEFAULT_MIN_DURATION_SECONDS,
    val folderFilterMode: FolderFilterMode = FolderFilterMode.BLACKLIST,
    val blacklistedFolders: Set<String> = emptySet(),
    val whitelistedFolders: Set<String> = emptySet(),
    val folderFilterInitialized: Boolean = false,
    // Phase 3: Notification/Widget secondary action & Audio FX
    val notificationExtraAction: NotificationExtraAction = NotificationExtraAction.SHUFFLE,
    val eqEnabled: Boolean = false,
    val eqPreset: EqPreset = EqPreset.FLAT,
    val eqBandLevelsMb: List<Int> = emptyList(),
    val bassBoostStrength: Int = 0, // 0..1000
    val loudnessGainMb: Int = 0,    // 0..1500
    val playbackSpeed: Float = 1.0f,
    val playbackPitch: Float = 1.0f
)
