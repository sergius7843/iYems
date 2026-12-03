package io.github.sergius7843.iyems

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.sergius7843.iyems.core.config.AppConstants
import io.github.sergius7843.iyems.core.theme.IYemsTheme
import io.github.sergius7843.iyems.ui.MainViewModel
import io.github.sergius7843.iyems.ui.navigation.AppNavGraph
import io.github.sergius7843.iyems.ui.onboarding.PermissionScreen

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels()
    private val expandPlayerRequestCount = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        handleLaunchIntent(intent)

        setContent {
            val playbackState by mainViewModel.playbackState.collectAsStateWithLifecycle()
            val userPreferences by mainViewModel.userPreferences.collectAsStateWithLifecycle()
            val playlists by mainViewModel.playlists.collectAsStateWithLifecycle()
            val favoriteSongIds by mainViewModel.favoriteSongIds.collectAsStateWithLifecycle()
            val auraColor by mainViewModel.auraColor.collectAsStateWithLifecycle()
            val hasAudioPermission by mainViewModel.hasAudioPermission.collectAsStateWithLifecycle()

            IYemsTheme(
                trueBlackOled = userPreferences.trueBlackOled,
                auraColor = auraColor
            ) {
                if (hasAudioPermission) {
                    AppNavGraph(
                        playbackState = playbackState,
                        userPreferences = userPreferences,
                        playlists = playlists,
                        favoriteSongIds = favoriteSongIds,
                        snackbarMessage = mainViewModel.snackbarMessage,
                        expandPlayerRequestCount = expandPlayerRequestCount.intValue,
                        onShowMessage = mainViewModel::showMessage,
                        onTogglePlayPause = mainViewModel::togglePlayPause,
                        onSeekTo = mainViewModel::seekTo,
                        onSkipNext = mainViewModel::skipToNext,
                        onSkipPrevious = mainViewModel::skipToPrevious,
                        onToggleShuffle = mainViewModel::toggleShuffle,
                        onCycleRepeat = mainViewModel::cycleRepeatMode,
                        onToggleStopAfterTrack = mainViewModel::toggleStopAfterCurrentTrack,
                        onSetSleepTimer = mainViewModel::setSleepTimer,
                        onCancelSleepTimer = mainViewModel::cancelSleepTimer,
                        onToggleFavorite = mainViewModel::toggleFavorite,
                        onPlayNext = mainViewModel::playNext,
                        onAddToQueue = mainViewModel::addToQueue,
                        onPlayQueueItem = mainViewModel::playQueueItem,
                        onMoveQueueItem = mainViewModel::moveQueueItem,
                        onRemoveQueueItem = mainViewModel::removeQueueItem,
                        onAddSongToPlaylist = mainViewModel::addSongToPlaylist,
                        onCreatePlaylistAndAddSong = mainViewModel::createPlaylistAndAddSong,
                        onDynamicAuraChanged = mainViewModel::setDynamicAuraEnabled,
                        onTrueBlackOledChanged = mainViewModel::setTrueBlackOled,
                        onNotificationExtraActionChanged = mainViewModel::setNotificationExtraAction
                    )
                } else {
                    PermissionScreen(
                        onPermissionsUpdated = mainViewModel::refreshPermissionState
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        mainViewModel.onAppForeground()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(AppConstants.EXTRA_OPEN_PLAYER, false) == true) {
            expandPlayerRequestCount.intValue += 1
            intent.removeExtra(AppConstants.EXTRA_OPEN_PLAYER)
        }
    }
}
