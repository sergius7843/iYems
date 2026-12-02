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
    val folderFilterInitialized: Boolean = false
)
