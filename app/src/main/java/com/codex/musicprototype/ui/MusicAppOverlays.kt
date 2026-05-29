package com.codex.musicprototype

import androidx.media3.common.Player
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController

/**
 * 在设置页和播放器转场期间渲染底层页面快照。
 */
@Composable
internal fun MusicAppTransitionUnderlay(
    transitionUnderlayVisible: Boolean,
    transitionUnderlay: TransitionUnderlay?,
    isPlayerCommentsTransition: Boolean,
    darkTheme: Boolean,
    playlists: List<Playlist>,
    hiddenPlaylistIds: List<Int>,
    loginState: LoginUiState,
    showLoginStatus: Boolean,
    searchState: SearchUiState,
    searchHistory: List<String>,
    activePlayerSong: Song?,
    artworkRotationController: ArtworkRotationController,
    playerArtworkStyle: PlayerArtworkStyle,
    playerBackgroundStyle: PlayerBackgroundStyle,
    videoPlayer: Player?,
    isVideoPlayerPrepared: Boolean,
    underlayBottomContentPadding: Dp,
    isSongCollected: (Song) -> Boolean
) {
    if (!transitionUnderlayVisible) return

    transitionUnderlay?.let { underlay ->
        when (underlay.route) {
            RootScreen.My.route -> MyPage(
                darkTheme = darkTheme,
                playlists = playlists,
                hiddenPlaylistIds = hiddenPlaylistIds,
                loginState = loginState,
                showLoginStatus = showLoginStatus,
                bottomContentPadding = underlayBottomContentPadding,
                onStartQrLogin = {},
                onStartWebLogin = {},
                onSyncWebLogin = {},
                onCloseWebLogin = {},
                onSyncFavorites = {},
                onOpenSettings = {},
                onLogout = {},
                onReorderPlaylists = {},
                onHidePlaylist = {},
                onOpenPlaylist = {}
            )

            RootScreen.Search.route -> SearchPage(
                searchState = searchState,
                favorites = searchState.results
                    .filter(isSongCollected)
                    .map { it.stableKey }
                    .toSet(),
                cachedSongBadgeKinds = emptyMap(),
                darkTheme = darkTheme,
                bottomContentPadding = underlayBottomContentPadding,
                initialScrollSnapshot = underlay.scrollSnapshot,
                searchHistory = searchHistory,
                onKeywordChange = {},
                onSearch = {},
                onLoadMore = {},
                onHistorySelected = {},
                onRemoveHistoryItem = {},
                onClearHistory = {},
                onToggleFavorite = {},
                onPlaySong = {},
                onScrollSnapshotChange = {}
            )

            RootScreen.PlaylistDetail.route -> {
                val underlayPlaylist = underlay.playlistId?.let { playlistId ->
                    playlists.firstOrNull { it.id == playlistId }
                }
                if (underlayPlaylist != null) {
                    PlaylistDetailPage(
                        playlist = underlayPlaylist,
                        darkTheme = darkTheme,
                        currentPlayingSong = activePlayerSong,
                        cachedSongBadgeKinds = emptyMap(),
                        bottomContentPadding = underlayBottomContentPadding,
                        initialScrollSnapshot = underlay.scrollSnapshot,
                        onBack = {},
                        onPlayAll = {},
                        onPlaySong = {},
                        onRetryLoad = {},
                        onPlayNext = {},
                        onBatchPlayNext = {},
                        onBatchCopy = {},
                        onBatchMove = {},
                        onBatchRemove = {},
                        onScrollSnapshotChange = {}
                    )
                }
            }

            RootScreen.Player.route,
            RootScreen.PlayerComments.route -> {
                val playerSong = underlay.playerSong ?: activePlayerSong
                if (playerSong != null) {
                    PlayerPage(
                        song = playerSong,
                        progressState = rememberUpdatedState(underlay.playerProgress),
                        isPlayingState = rememberUpdatedState(false),
                        isFavorite = isSongCollected(playerSong),
                        artworkRotationController = artworkRotationController,
                        playbackMode = PlaybackMode.SEQUENCE,
                        playerContentMode = underlay.playerContentMode,
                        artworkStyle = playerArtworkStyle,
                        backgroundStyle = playerBackgroundStyle,
                        darkTheme = darkTheme,
                        videoPlayer = if (
                            underlay.playerContentMode == PlayerContentMode.VIDEO &&
                            isVideoPlayerPrepared
                        ) {
                            videoPlayer
                        } else {
                            null
                        },
                        isVideoAvailable = underlay.playerContentMode == PlayerContentMode.VIDEO &&
                            isVideoPlayerPrepared,
                        isVideoFullscreen = false,
                        showVideoArtworkPlaceholder = !isPlayerCommentsTransition,
                        showCommentsOverlay = false,
                        onBack = {},
                        chapters = emptyList(),
                        chaptersLoading = false,
                        currentAudioQualityLabel = null,
                        currentPlaybackSpeed = 1f,
                        playbackSpeedPitchFollowsSpeed = false,
                        audioQualityOptions = emptyList(),
                        audioQualityOptionsLoading = false,
                        playQueue = listOf(playerSong),
                        onTogglePlayerContentMode = {},
                        onToggleVideoFullscreen = {},
                        onSelectChapter = {},
                        onSelectQueueSong = {},
                        onOpenComments = {},
                        onDismissComments = {},
                        onOpenAudioQualitySheet = {},
                        onDismissAudioQualitySheet = {},
                        onSelectAudioQuality = {},
                        onUpdatePlaybackSpeed = {},
                        onTogglePlaybackSpeedPitchMode = {},
                        onToggleFavorite = {},
                        onProgressChange = {},
                        onPlayPause = {},
                        onPrev = {},
                        onNext = {},
                        onTogglePlaybackMode = {}
                    )
                }
            }

            else -> Unit
        }
    }
}

/**
 * 渲染底部标签栏与迷你播放器的组合区域。
 */
@Composable
internal fun BoxScope.MusicAppBottomChrome(
    bottomChromeState: BottomChromeState,
    bottomInset: Dp,
    navController: NavHostController,
    tabs: List<NavTab>,
    darkTheme: Boolean,
    artworkRotationController: ArtworkRotationController,
    playerArtworkStyle: PlayerArtworkStyle,
    isPlayingState: State<Boolean>,
    onOpenPlayer: (Song) -> Unit,
    onPlayPause: (Song) -> Unit,
    onNext: (Song) -> Unit
) {
    if (!bottomChromeState.displayed) return

    Column(
        modifier = Modifier
            .align(androidx.compose.ui.Alignment.BottomCenter)
            .onSizeChanged { bottomChromeState.heightPx = it.height }
            .graphicsLayer {
                translationY = bottomChromeState.offsetPx.value
                alpha = bottomChromeState.alpha.value
            }
    ) {
        if (bottomChromeState.displayedMiniPlayerVisible) {
            bottomChromeState.displayedMiniPlayerSong?.let { song ->
                MiniPlayer(
                    song = song,
                    isPlaying = isPlayingState.value,
                    artworkRotationController = artworkRotationController,
                    artworkStyle = playerArtworkStyle,
                    darkTheme = darkTheme,
                    modifier = Modifier.padding(
                        bottom = if (bottomChromeState.displayedTabsVisible) 0.dp else 4.dp + bottomInset
                    ),
                    onOpenPlayer = { onOpenPlayer(song) },
                    onPlayPause = { onPlayPause(song) },
                    onNext = { onNext(song) }
                )
            }
        }
        if (bottomChromeState.displayedTabsVisible) {
            BottomTabs(
                navController = navController,
                tabs = tabs,
                darkTheme = darkTheme
            )
        }
    }
}

/**
 * 统一承载收藏、批量操作与确认弹层。
 */
@Composable
internal fun MusicAppModalHost(
    favoritePickerState: FavoritePickerState?,
    batchPlaylistActionState: BatchPlaylistActionState?,
    playlists: List<Playlist>,
    hiddenPlaylistIds: List<Int>,
    darkTheme: Boolean,
    appUpdateState: AppUpdateUiState,
    cacheClearConfirmTarget: CacheClearTarget?,
    logoutConfirmVisible: Boolean,
    syncFavoritesConfirmVisible: Boolean,
    onDismissAppUpdateDialog: () -> Unit,
    onConfirmAppUpdate: () -> Unit,
    onExitForForceUpdate: () -> Unit,
    onDismissFavoritePicker: () -> Unit,
    onToggleFavoritePlaylist: (FavoritePickerState, Playlist, Boolean) -> Unit,
    onDismissBatchAction: () -> Unit,
    onSelectBatchPlaylist: (BatchPlaylistActionState, Playlist) -> Unit,
    onDismissClearCache: () -> Unit,
    onConfirmClearArtworkCache: () -> Unit,
    onConfirmClearMediaCache: () -> Unit,
    onDismissLogoutConfirm: () -> Unit,
    onConfirmLogout: () -> Unit,
    onDismissSyncFavoritesConfirm: () -> Unit,
    onConfirmSyncFavorites: () -> Unit
) {
    favoritePickerState?.let { picker ->
        FavoritePlaylistDialog(
            song = picker.song,
            playlists = playlists.filter {
                it.remoteMediaId != null && !hiddenPlaylistIds.contains(it.id)
            },
            darkTheme = darkTheme,
            onDismiss = onDismissFavoritePicker,
            onTogglePlaylist = { playlist, isCollected ->
                onToggleFavoritePlaylist(picker, playlist, isCollected)
            }
        )
    }

    batchPlaylistActionState?.let { batchState ->
        BatchPlaylistSelectionSheet(
            darkTheme = darkTheme,
            title = if (batchState.action == BatchPlaylistAction.COPY) "复制到歌单" else "移动到歌单",
            playlists = playlists.filter {
                it.remoteMediaId != null &&
                    !hiddenPlaylistIds.contains(it.id) &&
                    it.id != batchState.sourcePlaylistId
            },
            onDismiss = onDismissBatchAction,
            onSelectPlaylist = { targetPlaylist ->
                onSelectBatchPlaylist(batchState, targetPlaylist)
            }
        )
    }

    ConfirmationDialog(
        visible = cacheClearConfirmTarget == CacheClearTarget.ARTWORK,
        title = "清理封面缓存",
        message = "确定清理封面缓存吗？这里只有图片缓存，清理后不会删除媒体缓存，也不会影响歌曲缓存。",
        confirmText = "清理",
        onDismiss = onDismissClearCache,
        onConfirm = onConfirmClearArtworkCache
    )

    ConfirmationDialog(
        visible = cacheClearConfirmTarget == CacheClearTarget.MEDIA,
        title = "清理媒体缓存",
        message = "确定清理歌曲音频和 MV 缓存吗？清理后已缓存歌曲需要重新下载，本地登录态和封面缓存不会受影响。",
        confirmText = "清理",
        onDismiss = onDismissClearCache,
        onConfirm = onConfirmClearMediaCache
    )

    ConfirmationDialog(
        visible = logoutConfirmVisible,
        title = "退出登录",
        message = "确定退出当前账号吗？",
        confirmText = "退出",
        onDismiss = onDismissLogoutConfirm,
        onConfirm = onConfirmLogout
    )

    ConfirmationDialog(
        visible = syncFavoritesConfirmVisible,
        title = "同步收藏夹",
        message = "确定同步最新的哔哩哔哩收藏夹和收藏夹明细吗？已隐藏的收藏夹会继续保持隐藏。",
        confirmText = "同步",
        onDismiss = onDismissSyncFavoritesConfirm,
        onConfirm = onConfirmSyncFavorites
    )

    AppUpdateDialog(
        state = appUpdateState,
        onDismiss = onDismissAppUpdateDialog,
        onConfirm = onConfirmAppUpdate,
        onExit = onExitForForceUpdate
    )
}

@Composable
private fun AppUpdateDialog(
    state: AppUpdateUiState,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    onExit: () -> Unit
) {
    val updateInfo = state.availableUpdate ?: return
    if (!state.dialogVisible) return
    val isForceUpdate = updateInfo.forceUpdate
    val confirmText = when {
        state.isDownloading -> "下载中…"
        state.downloadedApkPath != null -> "安装更新"
        else -> "立即更新"
    }
    AlertDialog(
        onDismissRequest = {
            if (!isForceUpdate && !state.isDownloading) {
                onDismiss()
            }
        },
        title = { Text(updateInfo.title) },
        text = {
            Text(
                buildString {
                    append("版本 ")
                    append(updateInfo.versionName)
                    append("\n\n")
                    append(updateInfo.message)
                    if (isForceUpdate) {
                        append("\n\n这是一次强制更新，更新前无法继续使用当前版本。")
                    }
                }
            )
        },
        confirmButton = {
            TextButton(
                enabled = !state.isDownloading,
                onClick = onConfirm
            ) {
                Text(confirmText)
            }
        },
        dismissButton = {
            if (isForceUpdate) {
                TextButton(
                    enabled = !state.isDownloading,
                    onClick = onExit
                ) {
                    Text("退出应用")
                }
            } else {
                TextButton(
                    enabled = !state.isDownloading,
                    onClick = onDismiss
                ) {
                    Text("稍后再说")
                }
            }
        }
    )
}
