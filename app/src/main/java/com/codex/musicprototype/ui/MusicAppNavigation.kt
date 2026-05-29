package com.codex.musicprototype

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.navigation.NavType
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument

/**
 * 承载应用主导航图，负责把页面状态和页面级回调分发到各个 route。
 */
@Composable
internal fun MusicAppNavigationHost(
    navController: NavHostController,
    transitionUnderlayVisible: Boolean,
    suppressActivePlayerVideoUi: Boolean,
    navHostBackgroundColor: Color,
    searchState: SearchUiState,
    allPlayableSongs: List<Song>,
    cachedSongBadgeKinds: Map<String, CacheBadgeKind>,
    darkTheme: Boolean,
    pageBottomContentPadding: Dp,
    searchScrollSnapshot: ListScrollSnapshot,
    searchHistory: List<String>,
    onSearchKeywordChange: (String) -> Unit,
    onSearch: () -> Unit,
    onLoadMore: () -> Unit,
    onHistorySelected: (String) -> Unit,
    onRemoveHistoryItem: (String) -> Unit,
    onClearHistory: () -> Unit,
    onToggleSearchFavorite: (Int) -> Unit,
    onSearchPlaySong: (Song) -> Unit,
    onSearchScrollSnapshotChange: (ListScrollSnapshot) -> Unit,
    playlists: List<Playlist>,
    hiddenPlaylistIds: List<Int>,
    loginState: LoginUiState,
    showLoginStatus: Boolean,
    onStartQrLogin: () -> Unit,
    onStartWebLogin: () -> Unit,
    onSyncWebLogin: () -> Unit,
    onCloseWebLogin: () -> Unit,
    onRequestSyncFavorites: () -> Unit,
    onOpenSettings: () -> Unit,
    onRequestLogout: () -> Unit,
    onReorderPlaylists: (List<Int>) -> Unit,
    onHidePlaylist: (Int) -> Unit,
    onOpenPlaylist: (Int) -> Unit,
    allowAudioMixing: Boolean,
    keepPlayerScreenOn: Boolean,
    autoPlayLastSong: Boolean,
    playerArtworkStyle: PlayerArtworkStyle,
    playerBackgroundStyle: PlayerBackgroundStyle,
    appVersionLabel: String,
    appUpdateStatus: String,
    appUpdateActionLabel: String,
    isCheckingAppUpdate: Boolean,
    onToggleAudioMixing: (Boolean) -> Unit,
    onToggleKeepPlayerScreenOn: (Boolean) -> Unit,
    onToggleAutoPlayLastSong: (Boolean) -> Unit,
    onUpdatePlayerArtworkStyle: (PlayerArtworkStyle) -> Unit,
    onUpdatePlayerBackgroundStyle: (PlayerBackgroundStyle) -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenPlayerArtworkStyle: () -> Unit,
    onOpenHiddenPlaylists: () -> Unit,
    onOpenCacheSettings: () -> Unit,
    onCheckAppUpdate: () -> Unit,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    onTogglePlaylistVisibility: (Int) -> Unit,
    onRestoreAllPlaylists: () -> Unit,
    cacheSettingsState: CacheSettingsUiState,
    onSelectArtworkCacheLimit: (ArtworkCacheLimit) -> Unit,
    onToggleAutoCacheFavorites: (Boolean) -> Unit,
    onToggleCacheAudioOnly: (Boolean) -> Unit,
    onRequestClearArtworkCache: () -> Unit,
    onRequestClearMediaCache: () -> Unit,
    onDeleteCachedEntry: (CachedMediaEntry) -> Unit,
    currentPlayingSong: Song?,
    playlistDetailScrollSnapshot: ListScrollSnapshot,
    onPlaylistDetailScrollSnapshotChange: (ListScrollSnapshot) -> Unit,
    onEnsurePlaylistSongsLoaded: (Int, Boolean, ((Playlist) -> Unit)?) -> Unit,
    onPlaylistPlayAll: (Playlist) -> Unit,
    onPlaylistPlaySong: (Playlist, Song) -> Unit,
    onPlaylistRetryLoad: (Playlist) -> Unit,
    onPlaylistPlayNext: (Playlist, Song) -> Unit,
    onPlaylistBatchPlayNext: (Playlist, List<Song>) -> Unit,
    onPlaylistBatchCopy: (Playlist, List<Song>) -> Unit,
    onPlaylistBatchMove: (Playlist, List<Song>) -> Unit,
    onPlaylistBatchRemove: (Playlist, List<Song>) -> Unit,
    onPlaylistBatchDeleteCache: (Playlist, List<Song>) -> Unit,
    currentSongId: Int,
    currentSongSnapshot: Song?,
    artworkRotationController: ArtworkRotationController,
    playbackMode: PlaybackMode,
    playerContentMode: PlayerContentMode,
    progressState: State<Float>,
    isPlayingState: State<Boolean>,
    currentChapters: List<BiliChapter>,
    chaptersLoading: Boolean,
    currentAudioQualityLabel: String?,
    currentPlaybackSpeed: Float,
    playbackSpeedPitchFollowsSpeed: Boolean,
    audioQualityOptions: List<BiliAudioQualityOption>,
    audioQualityOptionsLoading: Boolean,
    displayPlayQueue: List<Song>,
    previousQueuePreviewSong: Song?,
    nextQueuePreviewSong: Song?,
    videoPlayer: androidx.media3.common.Player?,
    isVideoPlayerPrepared: Boolean,
    isVideoFullscreen: Boolean,
    isSongCollected: (Song) -> Boolean,
    onPlayerSongActivated: (Song) -> Unit,
    onPlayerBack: (Song) -> Unit,
    onPlayerToggleContentMode: (Song) -> Unit,
    onPlayerToggleVideoFullscreen: () -> Unit,
    onPlayerSelectChapter: (Song, BiliChapter) -> Unit,
    onPlayerSelectQueueSong: (Song) -> Unit,
    showPlayerCommentsOverlay: Boolean,
    onDismissPlayerComments: () -> Unit,
    onOpenPlayerComments: (Song) -> Unit,
    onOpenAudioQualitySheet: (Song) -> Unit,
    onDismissAudioQualitySheet: () -> Unit,
    onSelectAudioQuality: (Song, BiliAudioQualityOption) -> Unit,
    onUpdatePlaybackSpeed: (Float) -> Unit,
    onTogglePlaybackSpeedPitchMode: (Boolean) -> Unit,
    onPlayerToggleFavorite: (Song) -> Unit,
    onPlayerProgressChange: (Song, Float) -> Unit,
    onPlayerPlayPause: (Song) -> Unit,
    onPlayerPrev: (Song) -> Unit,
    onPlayerNext: (Song) -> Unit,
    onPlayerTogglePlaybackMode: () -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = RootScreen.My.route,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None },
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (transitionUnderlayVisible) Color.Transparent else navHostBackgroundColor
            )
    ) {
        composable(
            RootScreen.Search.route,
            enterTransition = {
                slideInHorizontally(
                    initialOffsetX = { -it },
                    animationSpec = tween(240)
                ) + fadeIn(
                    initialAlpha = 1f,
                    animationSpec = tween(240)
                )
            },
            exitTransition = {
                if (targetState.destination.route.shouldKeepUnderlyingScreenStill()) {
                    slideOutHorizontally(
                        targetOffsetX = { 0 },
                        animationSpec = tween(260)
                    ) + fadeOut(
                        targetAlpha = 1f,
                        animationSpec = tween(260)
                    )
                } else {
                    slideOutHorizontally(
                        targetOffsetX = { -it },
                        animationSpec = tween(240)
                    )
                }
            },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { -it },
                    animationSpec = tween(240)
                )
            }
        ) {
            SearchPage(
                searchState = searchState,
                favorites = searchState.results.filter(isSongCollected).map { it.stableKey }.toSet(),
                cachedSongBadgeKinds = cachedSongBadgeKinds,
                darkTheme = darkTheme,
                bottomContentPadding = pageBottomContentPadding,
                initialScrollSnapshot = searchScrollSnapshot,
                searchHistory = searchHistory,
                onKeywordChange = onSearchKeywordChange,
                onSearch = onSearch,
                onLoadMore = onLoadMore,
                onHistorySelected = onHistorySelected,
                onRemoveHistoryItem = onRemoveHistoryItem,
                onClearHistory = onClearHistory,
                onToggleFavorite = onToggleSearchFavorite,
                onPlaySong = onSearchPlaySong,
                onScrollSnapshotChange = onSearchScrollSnapshotChange
            )
        }
        composable(
            RootScreen.My.route,
            enterTransition = {
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(240)
                ) + fadeIn(
                    initialAlpha = 1f,
                    animationSpec = tween(240)
                )
            },
            exitTransition = {
                if (targetState.destination.route == RootScreen.Search.route) {
                    slideOutHorizontally(
                        targetOffsetX = { it },
                        animationSpec = tween(240)
                    )
                } else {
                    slideOutHorizontally(
                        targetOffsetX = { 0 },
                        animationSpec = tween(260)
                    ) + fadeOut(
                        targetAlpha = 1f,
                        animationSpec = tween(260)
                    )
                }
            },
            popEnterTransition = {
                if (initialState.destination.route == RootScreen.Search.route) {
                    slideInHorizontally(
                        initialOffsetX = { it },
                        animationSpec = tween(240)
                    )
                } else {
                    EnterTransition.None
                }
            },
            popExitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { -it },
                    animationSpec = tween(240)
                )
            }
        ) {
            MyPage(
                darkTheme = darkTheme,
                playlists = playlists,
                hiddenPlaylistIds = hiddenPlaylistIds,
                loginState = loginState,
                showLoginStatus = showLoginStatus,
                bottomContentPadding = pageBottomContentPadding,
                onStartQrLogin = onStartQrLogin,
                onStartWebLogin = onStartWebLogin,
                onSyncWebLogin = onSyncWebLogin,
                onCloseWebLogin = onCloseWebLogin,
                onSyncFavorites = onRequestSyncFavorites,
                onOpenSettings = onOpenSettings,
                onLogout = onRequestLogout,
                onReorderPlaylists = onReorderPlaylists,
                onHidePlaylist = onHidePlaylist,
                onOpenPlaylist = onOpenPlaylist
            )
        }
        composable(
            RootScreen.Settings.route,
            enterTransition = {
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(260)
                ) + fadeIn(
                    initialAlpha = 1f,
                    animationSpec = tween(260)
                )
            },
            exitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { -it / 8 },
                    animationSpec = tween(220)
                )
            },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(260)
                )
            }
        ) {
            SettingsPage(
                darkTheme = darkTheme,
                allowAudioMixing = allowAudioMixing,
                keepPlayerScreenOn = keepPlayerScreenOn,
                autoPlayLastSong = autoPlayLastSong,
                playerArtworkStyle = playerArtworkStyle,
                playerBackgroundStyle = playerBackgroundStyle,
                appVersionLabel = appVersionLabel,
                appUpdateStatus = appUpdateStatus,
                appUpdateActionLabel = appUpdateActionLabel,
                isCheckingAppUpdate = isCheckingAppUpdate,
                onBack = { navController.popBackStack() },
                onToggleAudioMixing = onToggleAudioMixing,
                onToggleKeepPlayerScreenOn = onToggleKeepPlayerScreenOn,
                onToggleAutoPlayLastSong = onToggleAutoPlayLastSong,
                onOpenAppearance = onOpenAppearance,
                onOpenPlayerArtworkStyle = onOpenPlayerArtworkStyle,
                onOpenHiddenPlaylists = onOpenHiddenPlaylists,
                onOpenCacheSettings = onOpenCacheSettings,
                onCheckAppUpdate = onCheckAppUpdate
            )
        }
        composable(
            RootScreen.SettingsPlayback.route,
            enterTransition = {
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(260)
                ) + fadeIn(
                    initialAlpha = 1f,
                    animationSpec = tween(260)
                )
            },
            exitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { -it / 8 },
                    animationSpec = tween(220)
                )
            },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(260)
                )
            }
        ) {
            PlaybackSettingsPage(
                darkTheme = darkTheme,
                playerArtworkStyle = playerArtworkStyle,
                playerBackgroundStyle = playerBackgroundStyle,
                onBack = { navController.popBackStack() },
                onArtworkStyleChange = onUpdatePlayerArtworkStyle,
                onBackgroundStyleChange = onUpdatePlayerBackgroundStyle
            )
        }
        composable(
            RootScreen.SettingsAppearance.route,
            enterTransition = {
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(260)
                ) + fadeIn(
                    initialAlpha = 1f,
                    animationSpec = tween(260)
                )
            },
            exitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { -it / 8 },
                    animationSpec = tween(220)
                )
            },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(260)
                )
            }
        ) {
            AppearanceSettingsPage(
                darkTheme = darkTheme,
                themeMode = themeMode,
                onBack = { navController.popBackStack() },
                onThemeModeChange = onThemeModeChange
            )
        }
        composable(
            RootScreen.SettingsHiddenPlaylists.route,
            enterTransition = {
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(260)
                ) + fadeIn(
                    initialAlpha = 1f,
                    animationSpec = tween(260)
                )
            },
            exitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { -it / 8 },
                    animationSpec = tween(220)
                )
            },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(260)
                )
            }
        ) {
            HiddenPlaylistsSettingsPage(
                darkTheme = darkTheme,
                playlists = playlists,
                hiddenPlaylistIds = hiddenPlaylistIds,
                onBack = { navController.popBackStack() },
                onTogglePlaylistVisibility = onTogglePlaylistVisibility,
                onRestoreAllPlaylists = onRestoreAllPlaylists
            )
        }
        composable(
            RootScreen.SettingsCache.route,
            enterTransition = {
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(260)
                ) + fadeIn(
                    initialAlpha = 1f,
                    animationSpec = tween(260)
                )
            },
            exitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { -it / 8 },
                    animationSpec = tween(220)
                )
            },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(260)
                )
            }
        ) {
            CacheSettingsPage(
                darkTheme = darkTheme,
                state = cacheSettingsState,
                onBack = { navController.popBackStack() },
                onSelectLimit = onSelectArtworkCacheLimit,
                onToggleAutoCacheFavorites = onToggleAutoCacheFavorites,
                onToggleCacheAudioOnly = onToggleCacheAudioOnly,
                onClearArtworkCache = onRequestClearArtworkCache,
                onClearMediaCache = onRequestClearMediaCache,
                onDeleteCachedEntry = onDeleteCachedEntry
            )
        }
        composable(
            route = RootScreen.PlaylistDetail.route,
            arguments = listOf(navArgument("id") { type = NavType.IntType }),
            enterTransition = {
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(260)
                ) + fadeIn(
                    initialAlpha = 1f,
                    animationSpec = tween(260)
                )
            },
            exitTransition = {
                if (targetState.destination.route.isPlayerDestination()) {
                    slideOutVertically(
                        targetOffsetY = { 0 },
                        animationSpec = tween(durationMillis = 260)
                    ) + fadeOut(
                        targetAlpha = 1f,
                        animationSpec = tween(260)
                    )
                } else {
                    slideOutHorizontally(
                        targetOffsetX = { -it / 8 },
                        animationSpec = tween(220)
                    )
                }
            },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(260)
                )
            }
        ) { entry ->
            val playlistId = entry.arguments?.getInt("id") ?: return@composable
            val playlist = playlists.firstOrNull { it.id == playlistId } ?: return@composable
            LaunchedEffect(playlist.id, playlist.isLoaded, playlist.isLoading) {
                if (!playlist.isLoaded && !playlist.isLoading) {
                    onEnsurePlaylistSongsLoaded(playlist.id, false, null)
                }
            }
            PlaylistDetailPage(
                playlist = playlist,
                darkTheme = darkTheme,
                currentPlayingSong = currentPlayingSong,
                cachedSongBadgeKinds = cachedSongBadgeKinds,
                bottomContentPadding = pageBottomContentPadding,
                initialScrollSnapshot = playlistDetailScrollSnapshot,
                onBack = { navController.popBackStack() },
                onPlayAll = { onPlaylistPlayAll(playlist) },
                onPlaySong = { song -> onPlaylistPlaySong(playlist, song) },
                onRetryLoad = { onPlaylistRetryLoad(playlist) },
                onPlayNext = { song -> onPlaylistPlayNext(playlist, song) },
                onBatchPlayNext = { songs -> onPlaylistBatchPlayNext(playlist, songs) },
                onBatchCopy = { songs -> onPlaylistBatchCopy(playlist, songs) },
                onBatchMove = { songs -> onPlaylistBatchMove(playlist, songs) },
                onBatchRemove = { songs -> onPlaylistBatchRemove(playlist, songs) },
                onBatchDeleteCache = { songs -> onPlaylistBatchDeleteCache(playlist, songs) },
                onScrollSnapshotChange = onPlaylistDetailScrollSnapshotChange
            )
        }
        composable(
            route = RootScreen.Player.route,
            arguments = listOf(
                navArgument("id") { type = NavType.IntType },
                navArgument("nonce") {
                    type = NavType.IntType
                    defaultValue = 0
                }
            ),
            enterTransition = {
                slideInVertically(
                    initialOffsetY = { fullHeight -> fullHeight },
                    animationSpec = tween(durationMillis = 260)
                ) + fadeIn(
                    initialAlpha = 1f,
                    animationSpec = tween(260)
                )
            },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = {
                slideOutVertically(
                    targetOffsetY = { fullHeight -> fullHeight },
                    animationSpec = tween(durationMillis = 280)
                )
            }
        ) { entry ->
            val songId = entry.arguments?.getInt("id") ?: currentSongId
            val routeSong = allPlayableSongs.firstOrNull { it.id == songId }
                ?: currentSongSnapshot?.takeIf { it.id == songId }
            val song = currentPlayingSong ?: routeSong ?: return@composable
            LaunchedEffect(song.id) {
                onPlayerSongActivated(song)
            }
            if (suppressActivePlayerVideoUi) {
                Box(modifier = Modifier.fillMaxSize())
            } else {
                PlayerPage(
                    song = song,
                    progressState = progressState,
                    isPlayingState = isPlayingState,
                    isFavorite = isSongCollected(song),
                    cacheBadgeKind = cachedSongBadgeKinds[song.stableKey],
                    artworkRotationController = artworkRotationController,
                    playbackMode = playbackMode,
                    playerContentMode = playerContentMode,
                    artworkStyle = playerArtworkStyle,
                    backgroundStyle = playerBackgroundStyle,
                    darkTheme = darkTheme,
                    videoPlayer = if (playerContentMode == PlayerContentMode.VIDEO) {
                        videoPlayer
                    } else {
                        null
                    },
                    isVideoAvailable = song.streamInfo != null,
                    isVideoFullscreen = isVideoFullscreen,
                    previousQueueSong = previousQueuePreviewSong,
                    nextQueueSong = nextQueuePreviewSong,
                    showVideoArtworkPlaceholder = playerContentMode == PlayerContentMode.VIDEO && !isVideoPlayerPrepared,
                    showCommentsOverlay = showPlayerCommentsOverlay,
                    onBack = { onPlayerBack(song) },
                    chapters = currentChapters,
                    chaptersLoading = chaptersLoading,
                    currentAudioQualityLabel = currentAudioQualityLabel,
                    currentPlaybackSpeed = currentPlaybackSpeed,
                    playbackSpeedPitchFollowsSpeed = playbackSpeedPitchFollowsSpeed,
                    audioQualityOptions = audioQualityOptions,
                    audioQualityOptionsLoading = audioQualityOptionsLoading,
                    playQueue = displayPlayQueue,
                    onTogglePlayerContentMode = { onPlayerToggleContentMode(song) },
                    onToggleVideoFullscreen = onPlayerToggleVideoFullscreen,
                    onSelectChapter = { chapter -> onPlayerSelectChapter(song, chapter) },
                    onSelectQueueSong = onPlayerSelectQueueSong,
                    onOpenComments = { onOpenPlayerComments(song) },
                    onDismissComments = onDismissPlayerComments,
                    onOpenAudioQualitySheet = { onOpenAudioQualitySheet(song) },
                    onDismissAudioQualitySheet = onDismissAudioQualitySheet,
                    onSelectAudioQuality = { option -> onSelectAudioQuality(song, option) },
                    onUpdatePlaybackSpeed = onUpdatePlaybackSpeed,
                    onTogglePlaybackSpeedPitchMode = onTogglePlaybackSpeedPitchMode,
                    onToggleFavorite = { onPlayerToggleFavorite(song) },
                    onProgressChange = { value -> onPlayerProgressChange(song, value) },
                    onPlayPause = { onPlayerPlayPause(song) },
                    onPrev = { onPlayerPrev(song) },
                    onNext = { onPlayerNext(song) },
                    onTogglePlaybackMode = onPlayerTogglePlaybackMode
                )
            }
        }
        composable(
            route = RootScreen.PlayerComments.route,
            arguments = listOf(navArgument("id") { type = NavType.IntType }),
            enterTransition = {
                slideInVertically(
                    initialOffsetY = { fullHeight -> fullHeight },
                    animationSpec = tween(durationMillis = 260)
                )
            },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = {
                slideOutVertically(
                    targetOffsetY = { fullHeight -> fullHeight },
                    animationSpec = tween(durationMillis = 280)
                )
            }
        ) { entry ->
            val songId = entry.arguments?.getInt("id") ?: currentSongId
            val routeSong = allPlayableSongs.firstOrNull { it.id == songId }
                ?: currentSongSnapshot?.takeIf { it.id == songId }
            val song = currentPlayingSong ?: routeSong ?: return@composable
            PlayerCommentsPage(
                song = song,
                darkTheme = darkTheme,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
