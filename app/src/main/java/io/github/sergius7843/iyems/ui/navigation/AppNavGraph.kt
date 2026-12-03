package io.github.sergius7843.iyems.ui.navigation

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.sergius7843.iyems.core.config.AppConstants
import io.github.sergius7843.iyems.core.theme.IYemsTextStyles
import io.github.sergius7843.iyems.core.theme.IYemsTheme
import io.github.sergius7843.iyems.domain.model.NotificationExtraAction
import io.github.sergius7843.iyems.domain.model.PlaybackState
import io.github.sergius7843.iyems.domain.model.Playlist
import io.github.sergius7843.iyems.domain.model.SmartPlaylistType
import io.github.sergius7843.iyems.domain.model.Song
import io.github.sergius7843.iyems.domain.model.UserPreferences
import io.github.sergius7843.iyems.ui.components.AddToPlaylistSheet
import io.github.sergius7843.iyems.ui.components.MINI_PLAYER_BOTTOM_GAP
import io.github.sergius7843.iyems.ui.components.MINI_PLAYER_HEIGHT
import io.github.sergius7843.iyems.ui.components.MorphingPlayerSheet
import io.github.sergius7843.iyems.ui.components.SongActionsSheet
import io.github.sergius7843.iyems.ui.equalizer.EqualizerScreen
import io.github.sergius7843.iyems.ui.library.CollectionDetailScreen
import io.github.sergius7843.iyems.ui.library.CollectionType
import io.github.sergius7843.iyems.ui.library.LibraryScreen
import io.github.sergius7843.iyems.ui.playlists.PlaylistDetailScreen
import io.github.sergius7843.iyems.ui.playlists.PlaylistsScreen
import io.github.sergius7843.iyems.ui.settings.AboutSupportScreen
import io.github.sergius7843.iyems.ui.settings.FolderFilterScreen
import io.github.sergius7843.iyems.ui.settings.SettingsScreen
import io.github.sergius7843.iyems.ui.songs.SongsScreen
import kotlinx.coroutines.flow.SharedFlow

private object DetailRoutes {
    const val ALBUM_DETAIL = "album_detail/{albumId}"
    const val ARTIST_DETAIL = "artist_detail/{artistEncoded}"
    const val FOLDER_DETAIL = "folder_detail/{folderEncoded}"
    const val PLAYLIST_DETAIL = "playlist_detail/{playlistId}"
    const val SMART_PLAYLIST_DETAIL = "smart_playlist_detail/{type}"
    const val FOLDER_FILTER = "folder_filter"
    const val EQUALIZER = "equalizer"
    const val ABOUT_SUPPORT = "about_support"

    fun album(albumId: Long) = "album_detail/$albumId"
    fun artist(name: String) = "artist_detail/${Uri.encode(name)}"
    fun folder(path: String): String {
        val raw = path.ifBlank { AppConstants.ROOT_FOLDER_SENTINEL }
        return "folder_detail/${Uri.encode(raw)}"
    }

    fun playlist(playlistId: Long) = "playlist_detail/$playlistId"
    fun smartPlaylist(type: SmartPlaylistType) = "smart_playlist_detail/${type.name}"
}

private data class SongMenuTarget(
    val song: Song,
    val onRemoveFromPlaylist: (() -> Unit)? = null
)

@Composable
fun AppNavGraph(
    playbackState: PlaybackState,
    userPreferences: UserPreferences,
    playlists: List<Playlist>,
    favoriteSongIds: Set<Long>,
    snackbarMessage: SharedFlow<String>,
    expandPlayerRequestCount: Int,
    onShowMessage: (String) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleStopAfterTrack: () -> Unit,
    onSetSleepTimer: (Int) -> Unit,
    onCancelSleepTimer: () -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onPlayQueueItem: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onAddSongToPlaylist: (playlistId: Long, songId: Long, playlistName: String) -> Unit,
    onCreatePlaylistAndAddSong: (playlistName: String, songId: Long) -> Unit,
    onDynamicAuraChanged: (Boolean) -> Unit,
    onTrueBlackOledChanged: (Boolean) -> Unit,
    onNotificationExtraActionChanged: (NotificationExtraAction) -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val colors = IYemsTheme.colors
    val density = LocalDensity.current

    val systemNavBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomBarTotalHeight = BOTTOM_NAV_HEIGHT + systemNavBarBottom
    val contentBottomPadding = if (playbackState.hasActiveTrack) {
        bottomBarTotalHeight + MINI_PLAYER_HEIGHT + MINI_PLAYER_BOTTOM_GAP * 2
    } else {
        bottomBarTotalHeight + 8.dp
    }

    var sheetExpansion by remember { mutableFloatStateOf(0f) }
    var songMenuTarget by remember { mutableStateOf<SongMenuTarget?>(null) }
    var addToPlaylistSong by remember { mutableStateOf<Song?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage.collect { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = msg,
                duration = SnackbarDuration.Short
            )
        }
    }

    val activeTabRoute = remember(currentRoute) {
        when {
            currentRoute == null -> AppDestination.SONGS.route
            currentRoute.startsWith("album_detail") ||
                currentRoute.startsWith("artist_detail") ||
                currentRoute.startsWith("folder_detail") -> AppDestination.LIBRARY.route
            currentRoute.startsWith("playlist_detail") ||
                currentRoute.startsWith("smart_playlist_detail") -> AppDestination.PLAYLISTS.route
            currentRoute == DetailRoutes.FOLDER_FILTER ||
                currentRoute == DetailRoutes.EQUALIZER ||
                currentRoute == DetailRoutes.ABOUT_SUPPORT -> AppDestination.SETTINGS.route
            else -> currentRoute
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        NavHost(
            navController = navController,
            startDestination = AppDestination.SONGS.route,
            modifier = Modifier.fillMaxSize()
        ) {
            composable(AppDestination.SONGS.route) {
                SongsScreen(
                    bottomContentPadding = contentBottomPadding,
                    onSongMoreClick = { song -> songMenuTarget = SongMenuTarget(song) }
                )
            }

            composable(AppDestination.LIBRARY.route) {
                LibraryScreen(
                    bottomContentPadding = contentBottomPadding,
                    onAlbumClick = { albumId -> navController.navigate(DetailRoutes.album(albumId)) },
                    onArtistClick = { artist -> navController.navigate(DetailRoutes.artist(artist)) },
                    onFolderClick = { path -> navController.navigate(DetailRoutes.folder(path)) }
                )
            }

            composable(
                route = DetailRoutes.ALBUM_DETAIL,
                arguments = listOf(navArgument("albumId") { type = NavType.LongType })
            ) { entry ->
                val albumId = entry.arguments?.getLong("albumId") ?: -1L
                CollectionDetailScreen(
                    type = CollectionType.ALBUM,
                    albumId = albumId,
                    bottomContentPadding = contentBottomPadding,
                    onBack = { navController.popBackStack() },
                    onSongMoreClick = { song -> songMenuTarget = SongMenuTarget(song) }
                )
            }

            composable(
                route = DetailRoutes.ARTIST_DETAIL,
                arguments = listOf(navArgument("artistEncoded") { type = NavType.StringType })
            ) { entry ->
                val artistName = Uri.decode(entry.arguments?.getString("artistEncoded").orEmpty())
                CollectionDetailScreen(
                    type = CollectionType.ARTIST,
                    artistName = artistName,
                    bottomContentPadding = contentBottomPadding,
                    onBack = { navController.popBackStack() },
                    onSongMoreClick = { song -> songMenuTarget = SongMenuTarget(song) }
                )
            }

            composable(
                route = DetailRoutes.FOLDER_DETAIL,
                arguments = listOf(navArgument("folderEncoded") { type = NavType.StringType })
            ) { entry ->
                val decoded = Uri.decode(entry.arguments?.getString("folderEncoded").orEmpty())
                val folderPath = if (decoded == AppConstants.ROOT_FOLDER_SENTINEL) "" else decoded
                CollectionDetailScreen(
                    type = CollectionType.FOLDER,
                    folderPath = folderPath,
                    bottomContentPadding = contentBottomPadding,
                    onBack = { navController.popBackStack() },
                    onSongMoreClick = { song -> songMenuTarget = SongMenuTarget(song) }
                )
            }

            composable(AppDestination.PLAYLISTS.route) {
                PlaylistsScreen(
                    bottomContentPadding = contentBottomPadding,
                    onSmartPlaylistClick = { type ->
                        navController.navigate(DetailRoutes.smartPlaylist(type))
                    },
                    onCustomPlaylistClick = { id ->
                        navController.navigate(DetailRoutes.playlist(id))
                    }
                )
            }

            composable(
                route = DetailRoutes.PLAYLIST_DETAIL,
                arguments = listOf(navArgument("playlistId") { type = NavType.LongType })
            ) { entry ->
                val playlistId = entry.arguments?.getLong("playlistId") ?: -1L
                PlaylistDetailScreen(
                    customPlaylistId = playlistId,
                    bottomContentPadding = contentBottomPadding,
                    onBack = { navController.popBackStack() },
                    onSongMoreClick = { song, removeCallback ->
                        songMenuTarget = SongMenuTarget(song, removeCallback)
                    }
                )
            }

            composable(
                route = DetailRoutes.SMART_PLAYLIST_DETAIL,
                arguments = listOf(navArgument("type") { type = NavType.StringType })
            ) { entry ->
                val typeName = entry.arguments?.getString("type")
                val smartType = SmartPlaylistType.entries.firstOrNull { it.name == typeName }
                    ?: SmartPlaylistType.FAVORITES
                PlaylistDetailScreen(
                    smartType = smartType,
                    bottomContentPadding = contentBottomPadding,
                    onBack = { navController.popBackStack() },
                    onSongMoreClick = { song, _ ->
                        songMenuTarget = SongMenuTarget(song)
                    }
                )
            }

            composable(AppDestination.SETTINGS.route) {
                SettingsScreen(
                    preferences = userPreferences,
                    onDynamicAuraChanged = onDynamicAuraChanged,
                    onTrueBlackOledChanged = onTrueBlackOledChanged,
                    onNotificationExtraActionChanged = onNotificationExtraActionChanged,
                    onOpenEqualizer = { navController.navigate(DetailRoutes.EQUALIZER) },
                    onOpenFolderFilters = { navController.navigate(DetailRoutes.FOLDER_FILTER) },
                    onOpenAboutSupport = { navController.navigate(DetailRoutes.ABOUT_SUPPORT) },
                    bottomContentPadding = contentBottomPadding
                )
            }

            composable(DetailRoutes.FOLDER_FILTER) {
                FolderFilterScreen(
                    bottomContentPadding = contentBottomPadding,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(DetailRoutes.EQUALIZER) {
                EqualizerScreen(
                    bottomContentPadding = contentBottomPadding,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(DetailRoutes.ABOUT_SUPPORT) {
                AboutSupportScreen(
                    bottomContentPadding = contentBottomPadding,
                    onBack = { navController.popBackStack() },
                    onShowMessage = onShowMessage
                )
            }
        }

        // Bottom Navigation Bar sliding smoothly away as the Morphing Player Sheet expands
        val navSlideFraction = (sheetExpansion * 1.45f).coerceIn(0f, 1f)
        val navSlidePx = with(density) { (bottomBarTotalHeight + 16.dp).toPx() }
        BottomNavBar(
            currentRoute = activeTabRoute,
            onNavigate = { destination ->
                if (currentRoute != destination.route) {
                    navController.navigate(destination.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .graphicsLayer {
                    translationY = navSlidePx * navSlideFraction
                    alpha = 1f - navSlideFraction
                }
        )

        // Floating Mini-Player <-> Full Player Morphing Sheet
        MorphingPlayerSheet(
            playbackState = playbackState,
            favoriteSongIds = favoriteSongIds,
            playlists = playlists,
            isEqActive = userPreferences.eqEnabled,
            bottomNavInset = bottomBarTotalHeight,
            expandRequestCount = expandPlayerRequestCount,
            onExpansionChanged = { sheetExpansion = it },
            onTogglePlayPause = onTogglePlayPause,
            onSeekTo = onSeekTo,
            onSkipNext = onSkipNext,
            onSkipPrevious = onSkipPrevious,
            onToggleShuffle = onToggleShuffle,
            onCycleRepeat = onCycleRepeat,
            onToggleStopAfterTrack = onToggleStopAfterTrack,
            onSetSleepTimer = onSetSleepTimer,
            onCancelSleepTimer = onCancelSleepTimer,
            onToggleFavorite = onToggleFavorite,
            onOpenEqualizer = {
                if (currentRoute != DetailRoutes.EQUALIZER) {
                    navController.navigate(DetailRoutes.EQUALIZER) {
                        launchSingleTop = true
                    }
                }
            },
            onPlayQueueItem = onPlayQueueItem,
            onMoveQueueItem = onMoveQueueItem,
            onRemoveQueueItem = onRemoveQueueItem,
            onAddSongToPlaylist = onAddSongToPlaylist,
            onCreatePlaylistAndAddSong = onCreatePlaylistAndAddSong
        )

        // Obsidian SnackbarHost above Mini-Player / BottomNavBar
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = if (sheetExpansion > 0.35f) {
                        systemNavBarBottom + 16.dp
                    } else {
                        contentBottomPadding + 6.dp
                    }
                )
        ) { data ->
            val shape = RoundedCornerShape(12.dp)
            Snackbar(
                containerColor = colors.surfaceHighlight,
                contentColor = colors.textPrimary,
                shape = shape,
                modifier = Modifier.border(1.dp, colors.hairlineBorder, shape)
            ) {
                Text(
                    text = data.visuals.message,
                    style = IYemsTextStyles.SongRowSubtitle,
                    color = colors.textPrimary
                )
            }
        }
    }

    // Shared Song Contextual Actions Sheet
    val menuTarget = songMenuTarget
    if (menuTarget != null) {
        SongActionsSheet(
            song = menuTarget.song,
            isFavorite = menuTarget.song.id in favoriteSongIds,
            onDismiss = { songMenuTarget = null },
            onToggleFavorite = { onToggleFavorite(menuTarget.song.id) },
            onPlayNext = { onPlayNext(menuTarget.song) },
            onAddToQueue = { onAddToQueue(menuTarget.song) },
            onAddToPlaylist = { addToPlaylistSong = menuTarget.song },
            onRemoveFromPlaylist = menuTarget.onRemoveFromPlaylist
        )
    }

    // Shared Add-to-Playlist Sheet
    val playlistSong = addToPlaylistSong
    if (playlistSong != null) {
        AddToPlaylistSheet(
            playlists = playlists,
            onDismiss = { addToPlaylistSong = null },
            onSelectPlaylist = { playlist ->
                onAddSongToPlaylist(playlist.id, playlistSong.id, playlist.name)
            },
            onCreateAndAdd = { name ->
                onCreatePlaylistAndAddSong(name, playlistSong.id)
            }
        )
    }
}
