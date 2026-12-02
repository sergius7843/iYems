package io.github.sergius7843.iyems.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.sergius7843.iyems.core.config.AppConstants
import io.github.sergius7843.iyems.domain.model.FolderFilterMode
import io.github.sergius7843.iyems.domain.model.SortOrder
import io.github.sergius7843.iyems.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = AppConstants.PREFERENCES_NAME
)

@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val DYNAMIC_AURA_ENABLED = booleanPreferencesKey("dynamic_aura_enabled")
        val TRUE_BLACK_OLED = booleanPreferencesKey("true_black_oled")
        val SORT_ORDER = stringPreferencesKey("sort_order")
        val SORT_ASCENDING = booleanPreferencesKey("sort_ascending")
        val MIN_DURATION_SECONDS = intPreferencesKey("min_duration_seconds")
        val FOLDER_FILTER_MODE = stringPreferencesKey("folder_filter_mode")
        val BLACKLISTED_FOLDERS = stringSetPreferencesKey("blacklisted_folders")
        val WHITELISTED_FOLDERS = stringSetPreferencesKey("whitelisted_folders")
        val FOLDER_FILTER_INITIALIZED = booleanPreferencesKey("folder_filter_initialized")
    }

    val userPreferences: Flow<UserPreferences> = context.userPreferencesDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val sortOrderName = prefs[Keys.SORT_ORDER]
            val parsedSortOrder = SortOrder.entries.firstOrNull { it.name == sortOrderName }
                ?: SortOrder.TITLE

            val modeName = prefs[Keys.FOLDER_FILTER_MODE]
            val parsedMode = FolderFilterMode.entries.firstOrNull { it.name == modeName }
                ?: FolderFilterMode.BLACKLIST

            UserPreferences(
                dynamicAuraEnabled = prefs[Keys.DYNAMIC_AURA_ENABLED] ?: true,
                trueBlackOled = prefs[Keys.TRUE_BLACK_OLED] ?: false,
                sortOrder = parsedSortOrder,
                sortAscending = prefs[Keys.SORT_ASCENDING] ?: true,
                minDurationSeconds = prefs[Keys.MIN_DURATION_SECONDS]
                    ?: AppConstants.DEFAULT_MIN_DURATION_SECONDS,
                folderFilterMode = parsedMode,
                blacklistedFolders = prefs[Keys.BLACKLISTED_FOLDERS] ?: emptySet(),
                whitelistedFolders = prefs[Keys.WHITELISTED_FOLDERS] ?: emptySet(),
                folderFilterInitialized = prefs[Keys.FOLDER_FILTER_INITIALIZED] ?: false
            )
        }

    suspend fun setDynamicAuraEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.DYNAMIC_AURA_ENABLED] = enabled
        }
    }

    suspend fun setTrueBlackOled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.TRUE_BLACK_OLED] = enabled
        }
    }

    suspend fun setSortOption(order: SortOrder, ascending: Boolean) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.SORT_ORDER] = order.name
            prefs[Keys.SORT_ASCENDING] = ascending
        }
    }

    suspend fun setMinDurationSeconds(seconds: Int) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.MIN_DURATION_SECONDS] = seconds.coerceAtLeast(0)
        }
    }

    suspend fun setFolderFilterMode(mode: FolderFilterMode) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.FOLDER_FILTER_MODE] = mode.name
        }
    }

    suspend fun initializeDefaultBlacklistIfNeeded(detectedJunkFolders: Set<String>) {
        context.userPreferencesDataStore.edit { prefs ->
            val alreadyInitialized = prefs[Keys.FOLDER_FILTER_INITIALIZED] ?: false
            if (!alreadyInitialized) {
                prefs[Keys.BLACKLISTED_FOLDERS] = detectedJunkFolders
                prefs[Keys.FOLDER_FILTER_INITIALIZED] = true
            }
        }
    }

    suspend fun toggleFolderInCurrentMode(folderPath: String, mode: FolderFilterMode) {
        context.userPreferencesDataStore.edit { prefs ->
            val key = if (mode == FolderFilterMode.BLACKLIST) {
                Keys.BLACKLISTED_FOLDERS
            } else {
                Keys.WHITELISTED_FOLDERS
            }
            val current = prefs[key]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(folderPath)) {
                current.remove(folderPath)
            }
            prefs[key] = current
            prefs[Keys.FOLDER_FILTER_INITIALIZED] = true
        }
    }

    suspend fun setFoldersForMode(folders: Set<String>, mode: FolderFilterMode) {
        context.userPreferencesDataStore.edit { prefs ->
            val key = if (mode == FolderFilterMode.BLACKLIST) {
                Keys.BLACKLISTED_FOLDERS
            } else {
                Keys.WHITELISTED_FOLDERS
            }
            prefs[key] = folders
            prefs[Keys.FOLDER_FILTER_INITIALIZED] = true
        }
    }
}
