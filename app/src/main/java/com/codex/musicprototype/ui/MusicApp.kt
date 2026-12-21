package com.codex.musicprototype

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.media.AudioFocusRequest
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import android.view.WindowManager
import android.webkit.CookieManager
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.core.content.ContextCompat
import androidx.core.content.pm.PackageInfoCompat
import com.codex.musicprototype.ui.theme.MusicPrototypeTheme
import com.codex.musicprototype.ui.theme.Zinc900
import com.codex.musicprototype.ui.theme.Zinc950
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File

/**
 * 组装应用根状态、页面导航和播放控制。
 */
@Composable
fun MusicApp(
    activity: Activity? = null
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val preferences = remember { context.getSharedPreferences("bili_session_cache", Context.MODE_PRIVATE) }
    var playlistCoverCache by remember {
        mutableStateOf(
            parsePlaylistCoverCache(
                preferences.getString(PlaylistCoverCachePreferenceKey, null)
            )
        )
    }
    var themeMode by rememberSaveable {
        mutableStateOf(
            runCatching {
                ThemeMode.valueOf(
                    preferences.getString("theme_mode", ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name
                )
            }.getOrDefault(ThemeMode.SYSTEM)
        )
    }
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    var allowAudioMixing by rememberSaveable {
        mutableStateOf(preferences.getBoolean("allow_audio_mixing", false))
    }
    var keepPlayerScreenOn by rememberSaveable {
        mutableStateOf(preferences.getBoolean("keep_player_screen_on", false))
    }
    var autoPlayLastSong by rememberSaveable {
        mutableStateOf(preferences.getBoolean(AutoPlayLastSongPreferenceKey, false))
    }
    var autoCacheFavorites by rememberSaveable {
        mutableStateOf(preferences.getBoolean(AutoCacheFavoritesPreferenceKey, true))
    }
    var cacheAudioOnly by rememberSaveable {
        mutableStateOf(preferences.getBoolean(CacheAudioOnlyPreferenceKey, true))
    }
    var playbackSpeed by rememberSaveable {
        mutableFloatStateOf(
            preferences.getFloat(PlaybackSpeedPreferenceKey, 1f).coerceIn(0.7f, 2f)
        )
    }
    var playbackSpeedPitchFollowsSpeed by rememberSaveable {
        mutableStateOf(
            preferences.getBoolean(PlaybackSpeedPitchFollowsSpeedPreferenceKey, false)
        )
    }
    var preferredAudioQualityKey by rememberSaveable {
        mutableStateOf(preferences.getString("preferred_audio_quality_key", null))
    }
    var playerArtworkStyle by rememberSaveable {
        mutableStateOf(
            PlayerArtworkStyle.fromStored(
                preferences.getString("player_artwork_style", PlayerArtworkStyle.ROUNDED_SQUARE.name)
            )
        )
    }
    var playerBackgroundStyle by rememberSaveable {
        mutableStateOf(
            PlayerBackgroundStyle.fromStored(
                preferences.getString(
                    "player_background_style",
                    PlayerBackgroundStyle.DYNAMIC_PALETTE.name
                )
            )
        )
    }
    var artworkCacheLimit by rememberSaveable {
        mutableStateOf(
            ArtworkCacheLimit.fromStored(
                preferences.getString("artwork_cache_limit", ArtworkCacheLimit.MEDIUM.name)
            )
        )
    }
    var cacheSettingsState by remember {
        mutableStateOf(
            CacheSettingsUiState(
                selectedLimit = artworkCacheLimit,
                autoCacheFavorites = autoCacheFavorites,
                cacheAudioOnly = cacheAudioOnly
            )
        )
    }
    val playlists = remember { mutableStateListOf<Playlist>() }
    val playlistOrderIds = remember {
        mutableStateListOf<Int>().apply {
            addAll(
                preferences.getString("playlist_order_ids", "")
                    ?.split(",")
                    ?.mapNotNull { it.toIntOrNull() }
                    .orEmpty()
            )
        }
    }
    val hiddenPlaylistIds = remember {
        mutableStateListOf<Int>().apply {
            addAll(
                preferences.getStringSet("hidden_playlist_ids", emptySet())
                    ?.mapNotNull { it.toIntOrNull() }
                    .orEmpty()
            )
        }
    }
    var currentSongId by rememberSaveable { mutableIntStateOf(0) }
    var currentSourcePlaylistId by rememberSaveable { mutableIntStateOf(0) }
    var playbackMode by rememberSaveable {
        mutableStateOf(
            preferences.getString(PlaybackModePreferenceKey, null)
                ?.let { stored -> PlaybackMode.entries.firstOrNull { it.name == stored } }
                ?: PlaybackMode.SEQUENCE
        )
    }
    var preferredPlayerContentMode by rememberSaveable { mutableStateOf(PlayerContentMode.ARTWORK) }
    var playerContentMode by rememberSaveable { mutableStateOf(PlayerContentMode.ARTWORK) }
    val isPlayingState = rememberSaveable { mutableStateOf(false) }
    var isPlaying by isPlayingState
    val progressState = rememberSaveable { mutableFloatStateOf(0f) }
    var progress by progressState
    var loginState by remember { mutableStateOf(LoginUiState()) }
    var showLoginStatus by remember { mutableStateOf(true) }
    var playbackState by remember { mutableStateOf(PlaybackUiState()) }
    var searchState by remember { mutableStateOf(SearchUiState()) }
    var searchHistory by remember {
        mutableStateOf(
            parseStringList(preferences.getString(SearchHistoryPreferenceKey, null)).take(10)
        )
    }
    var currentChapters by remember { mutableStateOf<List<BiliChapter>>(emptyList()) }
    var chaptersLoading by remember { mutableStateOf(false) }
    var audioQualityOptions by remember { mutableStateOf<List<BiliAudioQualityOption>>(emptyList()) }
    var audioQualityOptionsLoading by remember { mutableStateOf(false) }
    var audioQualitySheetForSongKey by remember { mutableStateOf<String?>(null) }
    var favoritePickerState by remember { mutableStateOf<FavoritePickerState?>(null) }
    var batchPlaylistActionState by remember { mutableStateOf<BatchPlaylistActionState?>(null) }
    var currentSongSnapshot by remember { mutableStateOf<Song?>(null) }
    var playbackQueue by remember { mutableStateOf<List<Song>>(emptyList()) }
    var hasAttemptedPlaybackRestore by remember { mutableStateOf(false) }
    var restoredPlaybackQueueLocked by remember { mutableStateOf(false) }
    var restoredFavoriteSongKey by remember { mutableStateOf<String?>(null) }
    var restoredFavoriteState by remember { mutableStateOf<Boolean?>(null) }
    var playbackHistory by remember { mutableStateOf<List<Song>>(emptyList()) }
    var queuedPrioritySongs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var modeHintText by remember { mutableStateOf<String?>(null) }
    var modeHintVersion by remember { mutableIntStateOf(0) }
    var logoutConfirmVisible by remember { mutableStateOf(false) }
    var syncFavoritesConfirmVisible by remember { mutableStateOf(false) }
    var cacheClearConfirmTarget by remember { mutableStateOf<CacheClearTarget?>(null) }
    var appUpdateState by remember { mutableStateOf(AppUpdateUiState()) }
    var isAppInForeground by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    var isResolvedPlayerPrepared by remember { mutableStateOf(false) }
    var shouldResumeAfterFocusLoss by remember { mutableStateOf(false) }
    var resumePositionMs by remember { mutableStateOf<Long?>(null) }
    var currentPlaybackTimeline by remember { mutableStateOf<PlaybackTimeline?>(null) }
    var currentPlaybackPart by remember { mutableStateOf<PlaybackPart?>(null) }
    var pendingAudioSeekMs by remember { mutableStateOf<Long?>(null) }
    var playbackRequestToken by remember { mutableIntStateOf(0) }
    var playbackSessionSyncVersion by remember { mutableIntStateOf(0) }
    var playerOpenNonce by remember { mutableIntStateOf(0) }
    var currentVideoSource by remember { mutableStateOf<BiliPlayableMediaSource?>(null) }
    var isVideoPlayerPrepared by remember { mutableStateOf(false) }
    var isVideoFullscreen by remember { mutableStateOf(false) }
    var pendingVideoInitialSync by remember { mutableStateOf(false) }
    var pendingVideoCatchUp by remember { mutableStateOf(false) }
    var transitionUnderlay by remember { mutableStateOf<TransitionUnderlay?>(null) }
    var showPlayerCommentsOverlay by rememberSaveable { mutableStateOf(false) }
    var handlePlaybackCompletion: (() -> Unit)? = null
    val audioManager = remember {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    var audioFocusRequest by remember { mutableStateOf<AudioFocusRequest?>(null) }
    val mediaPlayer = remember {
        MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
        }
    }
    val videoPlayer = remember {
        ExoPlayer.Builder(context).build()
    }
    val focusChangeListener = remember {
        AudioManager.OnAudioFocusChangeListener { focusChange ->
            when (focusChange) {
                AudioManager.AUDIOFOCUS_LOSS,
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                    if (isPlaying) {
                        shouldResumeAfterFocusLoss = true
                        resumePositionMs = if (playerContentMode == PlayerContentMode.VIDEO) {
                            runCatching { videoPlayer.currentPosition + (currentPlaybackPart?.startMillis ?: 0L) }.getOrNull()
                        } else {
                            runCatching { mediaPlayer.currentPosition.toLong() + (currentPlaybackPart?.startMillis ?: 0L) }.getOrNull()
                        }
                        if (isResolvedPlayerPrepared) {
                            runCatching { mediaPlayer.pause() }
                        }
                        if (playerContentMode == PlayerContentMode.VIDEO && isVideoPlayerPrepared) {
                            runCatching { videoPlayer.pause() }
                        }
                        isPlaying = false
                    }
                }

                AudioManager.AUDIOFOCUS_GAIN -> {
                    if (shouldResumeAfterFocusLoss && !allowAudioMixing) {
                        shouldResumeAfterFocusLoss = false
                        runCatching {
                            if (isResolvedPlayerPrepared) {
                                mediaPlayer.start()
                                if (playerContentMode == PlayerContentMode.VIDEO && isVideoPlayerPrepared) {
                                    val targetPositionMs = runCatching {
                                        mediaPlayer.currentPosition.toLong()
                                    }.getOrNull()
                                    runCatching {
                                        if (targetPositionMs != null) {
                                            val currentVideoPosition = runCatching {
                                                videoPlayer.currentPosition
                                            }.getOrNull() ?: 0L
                                            if (kotlin.math.abs(currentVideoPosition - targetPositionMs) > 420L) {
                                                videoPlayer.seekTo(targetPositionMs.coerceAtLeast(0L))
                                            }
                                        }
                                        videoPlayer.play()
                                    }
                                }
                            } else if (playerContentMode == PlayerContentMode.VIDEO && isVideoPlayerPrepared) {
                                videoPlayer.play()
                            }
                            isPlaying = true
                        }
                    }
                }
            }
        }
    }

    // 合并歌单新旧数据，并同步封面缓存。
    fun replacePlaylist(playlist: Playlist) {
        val existingPlaylist = playlists.firstOrNull { it.id == playlist.id }
        val mergedPlaylist = playlist.copy(
            coverUrl = playlist.coverUrl ?: existingPlaylist?.coverUrl ?: playlist.songs.firstOrNull()?.coverUrl
        )
        val playlistIndex = playlists.indexOfFirst { it.id == playlist.id }
        if (playlistIndex >= 0) {
            playlists[playlistIndex] = mergedPlaylist
        } else {
            playlists.add(mergedPlaylist)
        }
        val coverUrl = mergedPlaylist.coverUrl?.takeIf { it.isNotBlank() }
        if (coverUrl != null && playlistCoverCache[mergedPlaylist.id] != coverUrl) {
            val nextCache = playlistCoverCache.toMutableMap().apply {
                put(mergedPlaylist.id, coverUrl)
            }
            playlistCoverCache = nextCache
            preferences.edit()
                .putString(
                    PlaylistCoverCachePreferenceKey,
                    serializePlaylistCoverCache(nextCache)
                )
                .apply()
        }
    }

    // 为导入歌单补回本地已有封面，避免封面信息丢失。
    fun applyImportedPlaylistArtwork(importedPlaylists: List<Playlist>): List<Playlist> {
        val existingImported = playlists
            .filter { it.remoteMediaId != null }
            .associateBy { it.id }
        return importedPlaylists.map { playlist ->
            val resolvedCover = playlist.coverUrl
                ?: existingImported[playlist.id]?.coverUrl
                ?: playlistCoverCache[playlist.id]
            playlist.copy(coverUrl = resolvedCover)
        }
    }

    // 将歌单封面缓存回写到本地偏好设置。
    fun persistPlaylistCoverCacheFrom(playlists: List<Playlist>) {
        val nextCache = playlistCoverCache.toMutableMap()
        var changed = false
        playlists.forEach { playlist ->
            val coverUrl = playlist.coverUrl?.takeIf { it.isNotBlank() } ?: return@forEach
            if (nextCache[playlist.id] != coverUrl) {
                nextCache[playlist.id] = coverUrl
                changed = true
            }
        }
        if (!changed) return
        playlistCoverCache = nextCache
        preferences.edit()
            .putString(
                PlaylistCoverCachePreferenceKey,
                serializePlaylistCoverCache(nextCache)
            )
            .apply()
    }

    // 持久化远程歌单的当前排序结果。
    fun persistPlaylistOrder() {
        preferences.edit()
            .putString(
                "playlist_order_ids",
                playlistOrderIds.joinToString(",")
            )
            .apply()
    }

    // 按本地已保存顺序重排新导入的远程歌单。
    fun applyImportedPlaylistOrder(importedPlaylists: List<Playlist>): List<Playlist> {
        if (playlistOrderIds.isEmpty()) return importedPlaylists
        val importedById = importedPlaylists.associateBy { it.id }
        val ordered = playlistOrderIds.mapNotNull(importedById::get)
        return ordered + importedPlaylists.filterNot { playlist -> playlistOrderIds.contains(playlist.id) }
    }

    // 用全量导入结果替换远程歌单列表。
    fun replaceImportedPlaylists(importedPlaylists: List<Playlist>) {
        playlists.removeAll { true }
        val orderedImported = applyImportedPlaylistOrder(
            applyImportedPlaylistArtwork(importedPlaylists)
        )
        playlists.addAll(orderedImported)
        persistPlaylistCoverCacheFrom(orderedImported)
        playlistOrderIds.clear()
        playlistOrderIds.addAll(orderedImported.map { it.id })
        persistPlaylistOrder()
    }

    // 刷新远程歌单，同时保留本地自建歌单。
    fun refreshImportedPlaylists(importedPlaylists: List<Playlist>) {
        val localOnlyPlaylists = playlists.filter { it.remoteMediaId == null }
        playlists.removeAll { true }
        val orderedImported = applyImportedPlaylistOrder(
            applyImportedPlaylistArtwork(importedPlaylists)
        )
        playlists.addAll(orderedImported + localOnlyPlaylists)
        persistPlaylistCoverCacheFrom(orderedImported)
        playlistOrderIds.clear()
        playlistOrderIds.addAll(orderedImported.map { it.id })
        persistPlaylistOrder()
    }

    // 调整指定远程歌单的位置。
    fun moveImportedPlaylist(fromPlaylistId: Int, toPlaylistId: Int) {
        val importedPlaylists = playlists.filter { it.remoteMediaId != null }.toMutableList()
        val fromIndex = importedPlaylists.indexOfFirst { it.id == fromPlaylistId }
        val toIndex = importedPlaylists.indexOfFirst { it.id == toPlaylistId }
        if (fromIndex < 0 || toIndex < 0 || fromIndex == toIndex) return
        val moved = importedPlaylists.removeAt(fromIndex)
        importedPlaylists.add(toIndex, moved)
        val localOnlyPlaylists = playlists.filter { it.remoteMediaId == null }
        playlists.removeAll { true }
        playlists.addAll(importedPlaylists + localOnlyPlaylists)
        playlistOrderIds.clear()
        playlistOrderIds.addAll(importedPlaylists.map { it.id })
        persistPlaylistOrder()
    }

    // 根据拖拽结果整体重排远程歌单。
    fun setImportedPlaylistOrder(orderedIds: List<Int>) {
        val importedPlaylists = playlists.filter { it.remoteMediaId != null }
        if (importedPlaylists.isEmpty()) return
        val importedById = importedPlaylists.associateBy { it.id }
        val reordered = orderedIds.mapNotNull(importedById::get) +
            importedPlaylists.filterNot { orderedIds.contains(it.id) }
        val localOnlyPlaylists = playlists.filter { it.remoteMediaId == null }
        playlists.removeAll { true }
        playlists.addAll(reordered + localOnlyPlaylists)
        playlistOrderIds.clear()
        playlistOrderIds.addAll(reordered.map { it.id })
        persistPlaylistOrder()
    }

    // 在需要时加载远程歌单歌曲列表，并同步播放队列。
    fun ensurePlaylistSongsLoaded(
        playlistId: Int,
        forceRefresh: Boolean = false,
        onSuccess: ((Playlist) -> Unit)? = null
    ) {
        val currentPlaylist = playlists.firstOrNull { it.id == playlistId } ?: return
        if (currentPlaylist.remoteMediaId == null || currentPlaylist.isLoading) return
        val alreadyLoaded = currentPlaylist.isLoaded && !forceRefresh
        if (alreadyLoaded) {
            onSuccess?.invoke(currentPlaylist)
            return
        }
        replacePlaylist(
            currentPlaylist.copy(
                isLoading = true,
                loadError = null
            )
        )
        scope.launch {
            runCatching {
                BiliIntegration.loadFavoritePlaylistDetails(currentPlaylist)
            }.onSuccess { loadedPlaylist ->
                replacePlaylist(loadedPlaylist)
                if (currentSourcePlaylistId == loadedPlaylist.id) {
                    playbackQueue = loadedPlaylist.songs.distinctBy { it.stableKey }
                }
                onSuccess?.invoke(loadedPlaylist)
            }.onFailure { error ->
                val latestPlaylist = playlists.firstOrNull { it.id == playlistId } ?: currentPlaylist
                replacePlaylist(
                    latestPlaylist.copy(
                        isLoading = false,
                        isLoaded = false,
                        loadError = error.message ?: "读取收藏夹失败"
                    )
                )
            }
        }
    }

    // 持久化当前隐藏歌单列表。
    fun persistHiddenPlaylists() {
        preferences.edit()
            .putStringSet("hidden_playlist_ids", hiddenPlaylistIds.map { it.toString() }.toSet())
            .apply()
    }

    // 更新主题模式并保存设置。
    fun updateThemeMode(mode: ThemeMode) {
        themeMode = mode
        preferences.edit().putString("theme_mode", mode.name).apply()
    }

    // 更新播放器常亮设置。
    fun updateKeepPlayerScreenOn(enabled: Boolean) {
        keepPlayerScreenOn = enabled
        preferences.edit().putBoolean("keep_player_screen_on", enabled).apply()
    }

    // 更新播放器封面样式设置。
    fun updatePlayerArtworkStyle(style: PlayerArtworkStyle) {
        playerArtworkStyle = style
        preferences.edit().putString("player_artwork_style", style.name).apply()
    }

    // 将背景方案和封面样式拆开保存，避免一个设置承载两种职责。
    fun updatePlayerBackgroundStyle(style: PlayerBackgroundStyle) {
        playerBackgroundStyle = style
        preferences.edit().putString("player_background_style", style.name).apply()
    }

    // 更新封面缓存上限，并给出即时提示。
    fun updateArtworkCacheLimit(limit: ArtworkCacheLimit) {
        artworkCacheLimit = limit
        cacheSettingsState = cacheSettingsState.copy(selectedLimit = limit)
        preferences.edit().putString("artwork_cache_limit", limit.name).apply()
        playbackState = PlaybackUiState(message = "已将封面缓存上限设为 ${limit.label}")
        modeHintText = "已将封面缓存上限设为 ${limit.label}"
        modeHintVersion += 1
    }

    // 为独占播放申请系统音频焦点。
    fun requestPlaybackAudioFocus(): Boolean {
        if (allowAudioMixing) return true
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                .setWillPauseWhenDucked(true)
                .setOnAudioFocusChangeListener(focusChangeListener)
                .build()
            audioFocusRequest = request
            audioManager.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                focusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }

    // 释放当前持有的系统音频焦点。
    fun abandonPlaybackAudioFocus() {
        if (allowAudioMixing) return
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            audioFocusRequest?.let(audioManager::abandonAudioFocusRequest)
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(focusChangeListener)
        }
    }

    // 切换音频混播能力，并修正焦点状态。
    fun updateAllowAudioMixing(enabled: Boolean) {
        allowAudioMixing = enabled
        preferences.edit().putBoolean("allow_audio_mixing", enabled).apply()
        if (enabled) {
            shouldResumeAfterFocusLoss = false
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                audioFocusRequest?.let(audioManager::abandonAudioFocusRequest)
            } else {
                @Suppress("DEPRECATION")
                audioManager.abandonAudioFocus(focusChangeListener)
            }
        } else if (currentSongSnapshot != null && (isPlaying || playbackState.isBuffering || isResolvedPlayerPrepared)) {
            requestPlaybackAudioFocus()
        }
    }

    // 写入搜索历史并限制条数。
    fun persistSearchHistory(history: List<String>) {
        searchHistory = history.take(10)
        preferences.edit()
            .putString(SearchHistoryPreferenceKey, serializeStringList(searchHistory))
            .apply()
    }

    // 记录一次有效搜索词到最近历史。
    fun rememberSearchKeyword(keyword: String) {
        val normalizedKeyword = keyword.trim()
        if (normalizedKeyword.isBlank()) return
        persistSearchHistory(
            listOf(normalizedKeyword) + searchHistory.filterNot {
                it.equals(normalizedKeyword, ignoreCase = true)
            }
        )
    }

    // 解析当前真正生效的播放队列。
    fun currentResolvedQueue(): List<Song> {
        val explicitQueue = playbackQueue.distinctBy { it.stableKey }
        if (explicitQueue.isNotEmpty()) return explicitQueue
        if (currentSourcePlaylistId != 0) {
            val playlistQueue = playlists.firstOrNull { it.id == currentSourcePlaylistId }
                ?.songs
                .orEmpty()
                .distinctBy { it.stableKey }
            if (playlistQueue.isNotEmpty()) return playlistQueue
        }
        val searchQueue = searchState.results.distinctBy { it.stableKey }
        if (searchQueue.isNotEmpty()) return searchQueue
        return listOfNotNull(currentSongSnapshot)
    }

    fun clearVideoPlaybackState(resetFullscreen: Boolean = true) {
        currentVideoSource = null
        isVideoPlayerPrepared = false
        pendingVideoInitialSync = false
        pendingVideoCatchUp = false
        runCatching { videoPlayer.setPlaybackParameters(PlaybackParameters(1f)) }
        videoPlayer.playWhenReady = false
        videoPlayer.stop()
        videoPlayer.clearMediaItems()
        if (resetFullscreen) {
            isVideoFullscreen = false
        }
    }

    fun exitVideoMode(resetFullscreen: Boolean = true) {
        playerContentMode = PlayerContentMode.ARTWORK
        clearVideoPlaybackState(resetFullscreen = resetFullscreen)
    }

    // 自动切歌必须基于“当下最新队列”重新解析，不能依赖较早组合时捕获的 activeQueue。
    fun currentPlaybackQueueSnapshot(): List<Song> = currentResolvedQueue()

    // 递增播放会话版本，触发通知和服务刷新。
    fun requestPlaybackSessionSync() {
        playbackSessionSyncVersion += 1
    }

    // 统一展示顶部提示和播放消息。
    fun showMessage(message: String) {
        playbackState = playbackState.copy(message = message)
        modeHintText = message
        modeHintVersion += 1
    }

    suspend fun refreshCacheState() {
        val artworkUsage = ArtworkImageLoaderProvider.cacheUsageBytes(context)
        val mediaSnapshot = MediaCacheManager.snapshot(context)
        cacheSettingsState = cacheSettingsState.copy(
            selectedLimit = artworkCacheLimit,
            currentUsageBytes = artworkUsage,
            mediaUsageBytes = mediaSnapshot.totalUsageBytes,
            cachedEntries = mediaSnapshot.entries,
            autoCacheFavorites = autoCacheFavorites,
            cacheAudioOnly = cacheAudioOnly,
            isClearing = false
        )
    }

    fun isSongFullyCached(song: Song): Boolean {
        return cacheSettingsState.cachedEntries.any { entry ->
            entry.songKey == song.stableKey && entry.isComplete
        }
    }

    fun cacheSongMediaInBackground(
        song: Song,
        source: BiliPlayableSource,
        streamInfo: BiliStreamInfo,
        cacheKey: String
    ) {
        if (!autoCacheFavorites) return
        val collected = playlists.any { playlist ->
            playlist.remoteMediaId != null && playlist.songs.any { it.isSameMedia(song) }
        }
        if (!collected || song.streamInfo == null) return
        scope.launch {
            runCatching {
                MediaCacheManager.cacheAudio(context, song, source, songKey = cacheKey)
                if (!cacheAudioOnly) {
                    val mediaSource = BiliIntegration.resolvePlayableMediaSource(
                        streamInfo = streamInfo,
                        preferredQualityKey = source.qualityKey ?: preferredAudioQualityKey
                    )
                    MediaCacheManager.cacheVideo(context, song, mediaSource, songKey = cacheKey)
                }
                refreshCacheState()
            }
        }
    }

    fun currentPlaybackPositionMs(song: Song, preferVideoPosition: Boolean = false): Long {
        val durationMs = currentPlaybackTimeline?.takeIf { it.bvid == song.streamInfo?.bvid }
            ?.durationMillis ?: (song.durationSeconds * 1000L).coerceAtLeast(0L)
        val progressPositionMs = if (durationMs > 0L) {
            (durationMs.toFloat() * progress.coerceIn(0f, 1f)).toLong()
        } else {
            0L
        }
        val audioPositionMs = if (isResolvedPlayerPrepared) {
            runCatching { mediaPlayer.currentPosition.toLong() + (currentPlaybackPart?.startMillis ?: 0L) }.getOrNull()
        } else {
            null
        }
        val videoPositionMs = if (isVideoPlayerPrepared && videoPlayer.mediaItemCount > 0) {
            runCatching { videoPlayer.currentPosition + (currentPlaybackPart?.startMillis ?: 0L) }.getOrNull()
        } else {
            null
        }
        val candidates = if (preferVideoPosition) {
            listOfNotNull(videoPositionMs, audioPositionMs, resumePositionMs, progressPositionMs)
        } else {
            listOfNotNull(audioPositionMs, videoPositionMs, resumePositionMs, progressPositionMs)
        }
        return if (pendingAudioSeekMs != null || !isResolvedPlayerPrepared) {
            pendingAudioSeekMs ?: resumePositionMs ?: candidates.firstOrNull() ?: 0L
        } else {
            candidates.firstOrNull()?.coerceAtLeast(0L) ?: 0L
        }
    }

    fun applyPlaybackSpeedToAudioPlayer() {
        if (!isResolvedPlayerPrepared) return
        runCatching {
            mediaPlayer.playbackParams = PlaybackParams()
                .setSpeed(playbackSpeed)
                .setPitch(
                    if (playbackSpeedPitchFollowsSpeed) {
                        playbackSpeed
                    } else {
                        1f
                    }
                )
        }
    }

    fun applyPlaybackSpeedToVideoPlayer(speed: Float = playbackSpeed) {
        if (videoPlayer.mediaItemCount == 0) return
        runCatching {
            videoPlayer.setPlaybackParameters(PlaybackParameters(speed.coerceIn(0.5f, 2f)))
        }
    }

    fun updateAutoPlayLastSong(enabled: Boolean) {
        autoPlayLastSong = enabled
        preferences.edit().putBoolean(AutoPlayLastSongPreferenceKey, enabled).apply()
    }

    fun updateAutoCacheFavorites(enabled: Boolean) {
        autoCacheFavorites = enabled
        cacheSettingsState = cacheSettingsState.copy(autoCacheFavorites = enabled)
        preferences.edit().putBoolean(AutoCacheFavoritesPreferenceKey, enabled).apply()
        showMessage(if (enabled) "已开启自动缓存收藏歌曲" else "已关闭自动缓存收藏歌曲")
    }

    fun updateCacheAudioOnly(enabled: Boolean) {
        cacheAudioOnly = enabled
        cacheSettingsState = cacheSettingsState.copy(cacheAudioOnly = enabled)
        preferences.edit().putBoolean(CacheAudioOnlyPreferenceKey, enabled).apply()
        showMessage(if (enabled) "已改为默认仅缓存音频" else "已改为默认同时缓存音频和 MV")
    }

    fun updatePlaybackSpeed(speed: Float) {
        playbackSpeed = speed.coerceIn(0.7f, 2f)
        preferences.edit().putFloat(PlaybackSpeedPreferenceKey, playbackSpeed).apply()
        applyPlaybackSpeedToAudioPlayer()
        if (!pendingVideoCatchUp) {
            applyPlaybackSpeedToVideoPlayer()
        }
        showMessage("播放速度已切换为 ${formatPlaybackSpeedLabel(playbackSpeed)}")
        requestPlaybackSessionSync()
    }

    fun updatePlaybackSpeedPitchMode(enabled: Boolean) {
        playbackSpeedPitchFollowsSpeed = enabled
        preferences.edit()
            .putBoolean(PlaybackSpeedPitchFollowsSpeedPreferenceKey, enabled)
            .apply()
        applyPlaybackSpeedToAudioPlayer()
        if (!pendingVideoCatchUp) {
            applyPlaybackSpeedToVideoPlayer()
        }
        showMessage(
            if (enabled) {
                "已开启音调随倍速变化"
            } else {
                "已关闭音调随倍速变化"
            }
        )
    }

    val packageInfo = remember(context) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
    }
    val currentAppVersionCode = remember(packageInfo) {
        PackageInfoCompat.getLongVersionCode(packageInfo).toInt()
    }
    val appVersionLabel = remember(packageInfo) {
        packageInfo.versionName.orEmpty()
    }

    DisposableEffect(lifecycleOwner) {
        val lifecycle = lifecycleOwner.lifecycle
        isAppInForeground = lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START,
                Lifecycle.Event.ON_RESUME -> isAppInForeground = true

                Lifecycle.Event.ON_STOP -> isAppInForeground = false
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    fun dismissAppUpdateDialog() {
        if (appUpdateState.availableUpdate?.forceUpdate == true) return
        appUpdateState = appUpdateState.copy(dialogVisible = false)
    }

    fun checkAppUpdate(userInitiated: Boolean = false) {
        if (appUpdateState.isChecking || appUpdateState.isDownloading) return
        appUpdateState = appUpdateState.copy(isChecking = true)
        scope.launch {
            runCatching {
                fetchRemoteAppUpdate()
            }.onSuccess { updateInfo ->
                if (updateInfo.versionCode > currentAppVersionCode) {
                    val downloadedApkPath = appUpdateState
                        .takeIf { it.availableUpdate?.versionCode == updateInfo.versionCode }
                        ?.downloadedApkPath
                        ?.takeIf { path -> File(path).exists() }
                    appUpdateState = AppUpdateUiState(
                        availableUpdate = updateInfo,
                        dialogVisible = userInitiated || updateInfo.forceUpdate,
                        downloadedApkPath = downloadedApkPath
                    )
                    if (userInitiated && !appUpdateState.dialogVisible) {
                        showMessage("发现新版本 ${updateInfo.versionName}")
                    }
                } else {
                    appUpdateState = AppUpdateUiState()
                    if (userInitiated) {
                        showMessage("当前已是最新版本")
                    }
                }
            }.onFailure { error ->
                appUpdateState = appUpdateState.copy(isChecking = false)
                if (userInitiated) {
                    showMessage(error.message ?: "检查更新失败")
                }
            }
        }
    }

    fun confirmAppUpdate() {
        val downloadedApk = appUpdateState.downloadedApkPath
            ?.let(::File)
            ?.takeIf { it.exists() }
        if (downloadedApk != null) {
            if (canInstallUnknownApps(context)) {
                installDownloadedApk(context, downloadedApk)
            } else {
                openUnknownAppSourcesSettings(context)
                showMessage("请允许本应用安装未知来源应用后，再点一次安装更新")
            }
            return
        }
        val updateInfo = appUpdateState.availableUpdate ?: return
        if (appUpdateState.isDownloading) return
        appUpdateState = appUpdateState.copy(isDownloading = true)
        scope.launch {
            runCatching {
                downloadAppUpdateApk(context, updateInfo)
            }.onSuccess { apkFile ->
                appUpdateState = appUpdateState.copy(
                    isDownloading = false,
                    dialogVisible = true,
                    downloadedApkPath = apkFile.absolutePath
                )
                if (canInstallUnknownApps(context)) {
                    installDownloadedApk(context, apkFile)
                } else {
                    openUnknownAppSourcesSettings(context)
                    showMessage("更新包已下载，请允许安装未知来源应用后继续安装")
                }
            }.onFailure { error ->
                appUpdateState = appUpdateState.copy(isDownloading = false)
                showMessage(error.message ?: "下载更新失败")
            }
        }
    }

    val availableAppUpdate = appUpdateState.availableUpdate
    val appUpdateStatus = when {
        appUpdateState.isDownloading -> "更新包下载中"
        availableAppUpdate != null -> "发现新版本 ${availableAppUpdate.versionName}"
        appUpdateState.isChecking -> "正在检查更新"
        else -> ""
    }
    val appUpdateActionLabel = when {
        appUpdateState.isChecking -> "检查中"
        appUpdateState.downloadedApkPath != null -> "安装"
        appUpdateState.availableUpdate != null -> "更新"
        else -> "检查"
    }

    val allPlayableSongs = remember(searchState.results, playlists.toList()) {
        (searchState.results + playlists.flatMap { it.songs }).distinctBy { it.stableKey }
    }
    val activeQueue = currentResolvedQueue()
    val currentSong = allPlayableSongs.firstOrNull { it.id == currentSongId }
        ?: currentSongSnapshot?.takeIf { it.id == currentSongId }
    val activePlayerSong = (currentSong ?: currentSongSnapshot)?.let { song ->
        val timeline = currentPlaybackTimeline?.takeIf { it.bvid == song.streamInfo?.bvid }
        if (timeline != null) {
            song.copy(durationSeconds = ((timeline.durationMillis + 999L) / 1000L).toInt())
        } else {
            song
        }
    }
    val displayPlayQueue = activeQueue.takeIf { it.isNotEmpty() } ?: listOfNotNull(activePlayerSong)
    val artworkRotationController = rememberArtworkRotationController()
    val previousQueuePreviewSong = remember(activePlayerSong?.stableKey, playbackMode, activeQueue) {
        val song = activePlayerSong ?: return@remember null
        if (activeQueue.size <= 1) return@remember null
        val currentIndex = activeQueue.indexOfFirst { it.isSameMedia(song) }.takeIf { it >= 0 } ?: return@remember null
        activeQueue[(currentIndex - 1).floorMod(activeQueue.size)]
            .takeUnless { it.isSameMedia(song) }
    }
    val nextQueuePreviewSong = remember(activePlayerSong?.stableKey, playbackMode, activeQueue) {
        val song = activePlayerSong ?: return@remember null
        if (activeQueue.size <= 1) return@remember null
        val currentIndex = activeQueue.indexOfFirst { it.isSameMedia(song) }.takeIf { it >= 0 } ?: return@remember null
        activeQueue[(currentIndex + 1) % activeQueue.size]
            .takeUnless { it.isSameMedia(song) }
    }
    val latestActivePlayerSong by rememberUpdatedState(activePlayerSong)
    val latestIsPlaying by rememberUpdatedState(isPlaying)
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val currentPlaylistRouteId = backStackEntry?.arguments?.getInt("id")
    var searchScrollSnapshot by remember { mutableStateOf(ListScrollSnapshot()) }
    var playlistDetailScrollSnapshot by remember { mutableStateOf(ListScrollSnapshot()) }
    val isPlayerRoute = currentRoute.isPlayerDestination()

    // 构建转场底板所需的来源页面信息。
    fun currentTransitionUnderlay(): TransitionUnderlay? = when {
        currentRoute == null -> null
        currentRoute.isPlayerDestination() -> TransitionUnderlay(
            route = currentRoute,
            playerSong = activePlayerSong,
            playerContentMode = playerContentMode,
            playerProgress = progress
        )
        currentRoute == RootScreen.Search.route -> TransitionUnderlay(
            route = currentRoute,
            scrollSnapshot = searchScrollSnapshot
        )
        currentRoute.isPlaylistDestination() -> TransitionUnderlay(
            route = currentRoute,
            playlistId = currentPlaylistRouteId,
            scrollSnapshot = playlistDetailScrollSnapshot
        )
        else -> TransitionUnderlay(route = currentRoute)
    }
    val transitionUnderlayVisible = transitionUnderlay != null && when {
        currentRoute.isSettingsDestination() -> true
        currentRoute == RootScreen.PlayerComments.route -> true
        currentRoute == RootScreen.Player.route ->
            transitionUnderlay?.route != RootScreen.Player.route
        else -> false
    }
    val navHostBackgroundColor = if (currentRoute.isPlaylistDestination()) {
        if (darkTheme) Zinc950 else Color.White
    } else {
        MaterialTheme.colorScheme.background
    }
    val windowBackgroundColor = if (darkTheme) Zinc950 else MaterialTheme.colorScheme.background
    val tabs = remember { appTabs() }
    val artworkImageLoader = remember(artworkCacheLimit) {
        ArtworkImageLoaderProvider.obtain(context, artworkCacheLimit)
    }
    val density = LocalDensity.current
    val bottomInset = with(density) {
        WindowInsets.navigationBars.only(WindowInsetsSides.Bottom).getBottom(this).toDp()
    }
    val bottomChromeHiddenOffsetPx = with(density) { 220.dp.toPx() }
    val bottomChromeRevealDelayMs = 290L
    val bottomChromeRevealDurationMs = 180
    val bottomTabsHeight = 44.dp + bottomInset
    val miniPlayerSoloReservedHeight = 72.dp + bottomInset
    val miniPlayerStackReservedHeight = 66.dp
    val tabsVisible = !isPlayerRoute &&
        !currentRoute.isPlaylistDestination() &&
        currentRoute?.startsWith("settings") != true
    val miniPlayerVisible = !isPlayerRoute &&
        currentRoute?.startsWith("settings") != true &&
        currentSong != null
    val bottomChromeVisible = tabsVisible || miniPlayerVisible
    val bottomChromeState = rememberBottomChromeState(
        isPlayerRoute = isPlayerRoute,
        bottomChromeVisible = bottomChromeVisible,
        tabsVisible = tabsVisible,
        miniPlayerVisible = miniPlayerVisible,
        currentSong = currentSong
    )
    val pageBottomContentPadding = when {
        tabsVisible && miniPlayerVisible && bottomChromeState.ready && !isPlayerRoute ->
            bottomTabsHeight + miniPlayerStackReservedHeight
        tabsVisible && bottomChromeState.ready && !isPlayerRoute -> bottomTabsHeight
        miniPlayerVisible && bottomChromeState.ready && !isPlayerRoute -> miniPlayerSoloReservedHeight
        else -> 0.dp
    }
    val underlayBottomContentPadding = when {
        transitionUnderlay?.route.isPlaylistDestination() == true ->
            if (currentSong != null) miniPlayerSoloReservedHeight else 0.dp
        transitionUnderlay?.route == RootScreen.Search.route ||
            transitionUnderlay?.route == RootScreen.My.route ->
            if (currentSong != null) {
                bottomTabsHeight + miniPlayerStackReservedHeight
            } else {
                bottomTabsHeight
            }
        else -> 0.dp
    }
    val shouldDelayBottomChromeHide =
        currentRoute.isSettingsDestination() || currentRoute.isPlaylistDestination()

    // 判断登录提示是否可在短暂展示后自动收起。
    fun isAutoHideLoginStatusCandidate(state: LoginUiState): Boolean {
        if (state.isBusy || state.userName.isNullOrBlank()) return false
        return state.statusText.startsWith("已登录 ") ||
            state.statusText.startsWith("已恢复登录 ") ||
            state.statusText.startsWith("已同步最新收藏夹")
    }

    LaunchedEffect(loginState.statusText, loginState.isBusy, loginState.userName) {
        showLoginStatus = true
        val snapshot = loginState
        if (isAutoHideLoginStatusCandidate(snapshot)) {
            delay(4000)
            if (loginState == snapshot) {
                showLoginStatus = false
            }
        }
    }

    LaunchedEffect(
        activePlayerSong?.stableKey,
        isPlaying,
        playerArtworkStyle,
        isAppInForeground
    ) {
        artworkRotationController.sync(
            rotationKey = activePlayerSong?.stableKey,
            shouldRotate = activePlayerSong != null &&
                isPlaying &&
                isAppInForeground &&
                playerArtworkStyle == PlayerArtworkStyle.ROTATING_DISC
        )
    }

    LaunchedEffect(activePlayerSong?.coverUrl, darkTheme, artworkImageLoader) {
        val coverUrl = activePlayerSong?.coverUrl ?: return@LaunchedEffect
        ArtworkPaletteProvider.warmPlayerPalette(
            context = context,
            imageLoader = artworkImageLoader,
            coverUrl = coverUrl,
            darkTheme = darkTheme
        )
    }

    LaunchedEffect(activePlayerSong?.stableKey) {
        val streamInfo = activePlayerSong?.streamInfo
        if (streamInfo == null) {
            currentChapters = emptyList()
            chaptersLoading = false
            audioQualityOptions = emptyList()
            audioQualityOptionsLoading = false
            return@LaunchedEffect
        }
        chaptersLoading = true
        currentChapters = emptyList()
        runCatching {
            BiliIntegration.getChapters(streamInfo)
        }.onSuccess { chapters ->
            currentChapters = chapters
            chaptersLoading = false
        }.onFailure {
            currentChapters = emptyList()
            chaptersLoading = false
        }
    }

    LaunchedEffect(activePlayerSong?.stableKey) {
        val streamInfo = activePlayerSong?.streamInfo
        if (streamInfo == null) {
            audioQualityOptions = emptyList()
            audioQualityOptionsLoading = false
            return@LaunchedEffect
        }
        audioQualityOptionsLoading = true
        runCatching {
            BiliIntegration.getAudioQualityOptions(streamInfo)
        }.onSuccess { options ->
            audioQualityOptions = options
            audioQualityOptionsLoading = false
        }.onFailure {
            audioQualityOptions = emptyList()
            audioQualityOptionsLoading = false
        }
    }

    LaunchedEffect(
        isPlayerRoute,
        currentRoute,
        bottomChromeVisible,
        tabsVisible,
        miniPlayerVisible
    ) {
        bottomChromeState.syncVisibility(
            isPlayerRoute = isPlayerRoute,
            bottomChromeVisible = bottomChromeVisible,
            tabsVisible = tabsVisible,
            miniPlayerVisible = miniPlayerVisible,
            currentSong = currentSong,
            shouldDelayHide = shouldDelayBottomChromeHide,
            hiddenOffsetPx = bottomChromeHiddenOffsetPx,
            revealDelayMs = bottomChromeRevealDelayMs,
            revealDurationMs = bottomChromeRevealDurationMs
        )
    }

    LaunchedEffect(currentSong?.stableKey, tabsVisible, miniPlayerVisible, isPlayerRoute) {
        bottomChromeState.syncDisplayedContent(
            isPlayerRoute = isPlayerRoute,
            tabsVisible = tabsVisible,
            miniPlayerVisible = miniPlayerVisible,
            currentSong = currentSong
        )
    }

    LaunchedEffect(currentRoute, transitionUnderlay) {
        val underlay = transitionUnderlay ?: return@LaunchedEffect
        val isOnTransitionTarget =
            currentRoute.isSettingsDestination() || currentRoute.isPlayerDestination()
        val isStillOnUnderlaySource = currentRoute == underlay.route
        if (!isOnTransitionTarget && !isStillOnUnderlaySource) {
            transitionUnderlay = null
            return@LaunchedEffect
        }
        if (!isOnTransitionTarget) return@LaunchedEffect
        delay(320)
        if (transitionUnderlay == underlay && isOnTransitionTarget) {
            transitionUnderlay = null
        }
    }

    LaunchedEffect(isPlayerRoute) {
        if (!isPlayerRoute) {
            showPlayerCommentsOverlay = false
        }
    }

    // 从全屏播放器返回上一层，必要时退回我的页面。
    fun collapsePlayer() {
        showPlayerCommentsOverlay = false
        isVideoFullscreen = false
        val popped = navController.popBackStack()
        if (!popped) {
            navController.navigate(RootScreen.My.route) {
                popUpTo(navController.graph.startDestinationId) {
                    inclusive = false
                }
                launchSingleTop = true
            }
        }
    }

    // 返回键优先级固定为先退出视频全屏，再退出播放器页，避免手势返回直接把整页收走。
    BackHandler(enabled = isPlayerRoute && !showPlayerCommentsOverlay && !isVideoFullscreen) {
        if (isVideoFullscreen) {
            isVideoFullscreen = false
        } else {
            collapsePlayer()
        }
    }

    SideEffect {
        activity?.let { host ->
            host.window.decorView.setBackgroundColor(windowBackgroundColor.toArgb())
            host.window.statusBarColor = android.graphics.Color.TRANSPARENT
            host.window.navigationBarColor = android.graphics.Color.TRANSPARENT
            host.requestedOrientation = if (isVideoFullscreen) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
            val useLightSystemBarIcons = if (isPlayerRoute) false else !darkTheme
            WindowCompat.getInsetsController(host.window, host.window.decorView).apply {
                systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                isAppearanceLightStatusBars = useLightSystemBarIcons
                isAppearanceLightNavigationBars = useLightSystemBarIcons
                if (isVideoFullscreen) {
                    hide(android.view.WindowInsets.Type.systemBars())
                } else {
                    show(android.view.WindowInsets.Type.systemBars())
                }
            }
            if (keepPlayerScreenOn && isPlayerRoute) {
                host.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                host.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    // 以全屏形式打开播放器，并准备转场底板。
    fun openPlayerFullscreen(song: Song) {
        currentSongId = song.id
        currentSongSnapshot = song
        showPlayerCommentsOverlay = false
        playerOpenNonce += 1
        val openNonce = playerOpenNonce
        scope.launch {
            transitionUnderlay = currentTransitionUnderlay()
            bottomChromeState.prepareForOverlayOpen(shouldAnimate = bottomChromeVisible)
            navController.navigate(RootScreen.Player.create(song.id, openNonce)) {
                restoreState = false
            }
        }
    }

    // 当已在播放器页时仅切换歌曲，否则直接打开全屏播放器。
    fun navigateToPlayerSong(song: Song) {
        if (currentRoute.isPlayerDestination()) {
            currentSongId = song.id
            currentSongSnapshot = song
            if (currentSongSnapshot?.isSameMedia(song) != true) {
                exitVideoMode()
            }
        } else {
            openPlayerFullscreen(song)
        }
    }

    // 解析当前歌曲对应的来源远程歌单。
    fun resolveCurrentSourcePlaylist(song: Song): Playlist? {
        val sourcePlaylist = playlists.firstOrNull { it.id == currentSourcePlaylistId }
        return sourcePlaylist?.takeIf { playlist ->
            playlist.remoteMediaId != null && playlist.songs.any { it.isSameMedia(song) }
        }
    }

    // 用指定歌单内容刷新显式播放队列。
    fun syncPlaybackQueueWithPlaylist(playlistId: Int) {
        val playlist = playlists.firstOrNull { it.id == playlistId }
        if (playlist != null) {
            playbackQueue = playlist.songs.distinctBy { it.stableKey }
            restoredPlaybackQueueLocked = false
        }
    }

    // 用当前搜索结果刷新显式播放队列。
    fun syncPlaybackQueueWithSearchResults() {
        playbackQueue = searchState.results.distinctBy { it.stableKey }
        restoredPlaybackQueueLocked = false
    }

    // 切换播放来源，并在来源变化时清空优先插队列表。
    fun updatePlaybackSource(sourcePlaylistId: Int) {
        val sourceChanged = currentSourcePlaylistId != sourcePlaylistId
        currentSourcePlaylistId = sourcePlaylistId
        restoredPlaybackQueueLocked = false
        if (sourcePlaylistId != 0) {
            syncPlaybackQueueWithPlaylist(sourcePlaylistId)
        } else {
            syncPlaybackQueueWithSearchResults()
        }
        if (sourceChanged) {
            queuedPrioritySongs = emptyList()
        }
    }

    // 记录播放历史，供上一首和随机模式回退使用。
    fun rememberPlaybackHistory(song: Song) {
        val updated = (playbackHistory + song)
            .takeLast(300)
        playbackHistory = updated
    }

    // 消费最近一首历史记录，避免重复回退到同一首。
    fun consumePreviousHistorySong(): Song? {
        val previous = playbackHistory.lastOrNull() ?: return null
        playbackHistory = playbackHistory.dropLast(1)
        return previous
    }

    // 将一组歌曲插入到当前队列的下一首位置。
    fun enqueueSongsAsNext(songs: List<Song>, preferredPlaylistId: Int? = null) {
        val songsToInsert = songs.distinctBy { it.stableKey }
        if (songsToInsert.isEmpty()) return
        if (preferredPlaylistId != null && currentSourcePlaylistId == 0) {
            currentSourcePlaylistId = preferredPlaylistId
            syncPlaybackQueueWithPlaylist(preferredPlaylistId)
        }
        val baseQueue = if (playbackQueue.isNotEmpty()) {
            playbackQueue
        } else {
            when {
                currentSourcePlaylistId != 0 -> {
                    playlists.firstOrNull { it.id == currentSourcePlaylistId }?.songs.orEmpty()
                }
                searchState.results.isNotEmpty() -> searchState.results
                else -> listOfNotNull(currentSongSnapshot)
            }
        }.distinctBy { it.stableKey }

        if (baseQueue.isEmpty()) {
            playbackQueue = songsToInsert
            queuedPrioritySongs = songsToInsert
            return
        }

        val mutableQueue = baseQueue.toMutableList()
        mutableQueue.removeAll { queued ->
            songsToInsert.any { it.isSameMedia(queued) }
        }
        val currentIndex = mutableQueue.indexOfFirst { queued ->
            currentSongSnapshot?.let { queued.isSameMedia(it) } == true
        }
        val insertIndex = if (currentIndex >= 0) currentIndex + 1 else 1.coerceAtMost(mutableQueue.size)
        mutableQueue.addAll(insertIndex.coerceAtMost(mutableQueue.size), songsToInsert)
        playbackQueue = mutableQueue
        queuedPrioritySongs = songsToInsert + queuedPrioritySongs.filterNot { queued ->
            songsToInsert.any { it.isSameMedia(queued) }
        }
    }

    // 将单首歌曲插入到当前队列的下一首位置。
    fun enqueueAsNext(song: Song, preferredPlaylistId: Int? = null) {
        enqueueSongsAsNext(listOf(song), preferredPlaylistId)
    }

    // 启动无真实音源时的本地模拟播放。
    fun startMockPlayback(song: Song) {
        playbackRequestToken += 1
        exitVideoMode()
        if (!requestPlaybackAudioFocus()) {
            playbackState = PlaybackUiState(message = "当前无法获取音频焦点")
            return
        }
        mediaPlayer.reset()
        currentPlaybackTimeline = null
        currentPlaybackPart = null
        pendingAudioSeekMs = null
        isResolvedPlayerPrepared = false
        currentSongId = song.id
        currentSongSnapshot = song
        resumePositionMs = null
        progress = 0f
        isPlaying = true
        playbackState = PlaybackUiState()
        requestPlaybackSessionSync()
    }

    // 切换模拟播放状态，或在必要时重新开始模拟播放。
    fun toggleMockPlayback(song: Song) {
        if (currentSongId != song.id) {
            startMockPlayback(song)
        } else {
            isPlaying = !isPlaying
            if (!isPlaying) {
                shouldResumeAfterFocusLoss = false
                abandonPlaybackAudioFocus()
            } else {
                requestPlaybackAudioFocus()
            }
            requestPlaybackSessionSync()
        }
    }

    // 更新模拟播放的进度位置。
    fun seekMock(value: Float) {
        progress = value.coerceIn(0f, 1f)
        if (progress >= 1f) {
            isPlaying = false
        }
        requestPlaybackSessionSync()
    }

    fun buildVideoOnlyMediaSource(
        videoUri: Uri,
        referer: String? = null
    ): MediaSource {
        val httpFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setUserAgent("Mozilla/5.0")
        if (!referer.isNullOrBlank()) {
            httpFactory.setDefaultRequestProperties(
                mapOf(
                    "Referer" to referer,
                    "User-Agent" to "Mozilla/5.0"
                )
            )
        }
        val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)
        return ProgressiveMediaSource.Factory(dataSourceFactory)
            .createMediaSource(MediaItem.fromUri(videoUri))
    }

    fun canReusePreparedVideo(song: Song): Boolean {
        return currentVideoSource != null &&
            currentSongSnapshot?.isSameMedia(song) == true &&
            isVideoPlayerPrepared &&
            videoPlayer.mediaItemCount > 0
    }

    fun syncVideoPlaybackWithAudio(
        shouldPlay: Boolean? = null,
        forceSeek: Boolean = false
    ) {
        if (!isVideoPlayerPrepared || videoPlayer.mediaItemCount == 0) return
        pendingVideoCatchUp = false
        val targetPositionMs = when {
            isResolvedPlayerPrepared -> runCatching { mediaPlayer.currentPosition.toLong() }.getOrNull()
            else -> resumePositionMs
        } ?: return
        runCatching {
            val currentVideoPosition = runCatching { videoPlayer.currentPosition }.getOrNull() ?: 0L
            if (forceSeek || kotlin.math.abs(currentVideoPosition - targetPositionMs) > 420L) {
                videoPlayer.seekTo(targetPositionMs.coerceAtLeast(0L))
            }
            applyPlaybackSpeedToVideoPlayer()
            when (shouldPlay) {
                true -> videoPlayer.play()
                false -> videoPlayer.pause()
                null -> Unit
            }
        }
    }

    // 视频模式只切换画面来源，声音持续沿用原有音频播放器，保证听感顺滑。
    fun enterVideoMode(song: Song) {
        val streamInfo = song.streamInfo
        if (streamInfo == null) {
            showMessage("当前歌曲没有可用原视频")
            return
        }
        preferredPlayerContentMode = PlayerContentMode.VIDEO
        val initialPositionMs = currentPlaybackPositionMs(song)
        if (canReusePreparedVideo(song)) {
            playerContentMode = PlayerContentMode.VIDEO
            playbackState = PlaybackUiState(message = currentVideoSource?.qualityLabel)
            // 复用同一首歌的已准备视频时不要强制 seek，避免无意义重新缓冲。
            syncVideoPlaybackWithAudio(shouldPlay = mediaPlayer.isPlaying)
            requestPlaybackSessionSync()
            return
        }
        currentVideoSource = null
        isVideoPlayerPrepared = false
        playbackState = PlaybackUiState(message = "正在解析原视频…", isBuffering = true)
        requestPlaybackSessionSync()
        val requestToken = playbackRequestToken
        scope.launch {
            runCatching {
                val timeline = currentPlaybackTimeline?.takeIf { it.bvid == streamInfo.bvid }
                    ?: BiliIntegration.getPlaybackTimeline(streamInfo)
                val location = timeline.locate(initialPositionMs)
                val cacheKey = timeline.cacheKey(song.stableKey, location.part)
                val cachedVideoUri = MediaCacheManager.cachedVideoUri(context, cacheKey)
                val cachedEntry = MediaCacheManager.cachedEntry(context, cacheKey)
                val source = if (cachedVideoUri != null) {
                    BiliPlayableMediaSource(
                        audioUrl = "",
                        videoUrl = cachedVideoUri.toString(),
                        durationMillis = location.part.durationMillis,
                        referer = "",
                        qualityLabel = cachedEntry?.audioQualityLabel ?: playbackState.currentAudioQualityLabel ?: "本地缓存"
                    )
                } else {
                    BiliIntegration.resolvePlayableMediaSource(
                        streamInfo.copy(cid = location.part.cid),
                        preferredQualityKey = preferredAudioQualityKey
                    )
                }
                Triple(source, cachedVideoUri ?: Uri.parse(source.videoUrl), location)
            }.onSuccess { result ->
                if (requestToken != playbackRequestToken || currentSongSnapshot?.isSameMedia(song) != true) {
                    return@onSuccess
                }
                val (source, targetVideoUri, location) = result
                playerContentMode = PlayerContentMode.VIDEO
                val videoOnlyMediaSource = buildVideoOnlyMediaSource(
                    videoUri = targetVideoUri,
                    referer = source.referer.takeIf { it.isNotBlank() }
                )
                clearVideoPlaybackState(resetFullscreen = false)
                currentVideoSource = source
                videoPlayer.setVolume(0f)
                videoPlayer.setMediaSource(videoOnlyMediaSource)
                pendingVideoInitialSync = true
                videoPlayer.prepare()
                videoPlayer.seekTo(location.positionMillis)
                applyPlaybackSpeedToVideoPlayer()
                if (mediaPlayer.isPlaying) {
                    videoPlayer.play()
                } else {
                    videoPlayer.pause()
                }
                progress = if (song.durationSeconds > 0) {
                    (initialPositionMs.toFloat() / (song.durationSeconds * 1000f)).coerceIn(0f, 1f)
                } else {
                    0f
                }
                resumePositionMs = initialPositionMs
                playbackState = playbackState.copy(message = source.qualityLabel)
            }.onFailure {
                if (requestToken != playbackRequestToken) return@onFailure
                playbackState = playbackState.copy(message = it.message ?: "原视频解析失败")
                resumePositionMs = initialPositionMs
                progress = if (song.durationSeconds > 0) {
                    (initialPositionMs.toFloat() / (song.durationSeconds * 1000f)).coerceIn(0f, 1f)
                } else {
                    0f
                }
                requestPlaybackSessionSync()
            }
        }
    }

    // 回切封面模式时只收起视频画面，不重启音频，保证声音不断。
    fun returnToArtworkMode(song: Song) {
        val targetPositionMs = currentPlaybackPositionMs(song, preferVideoPosition = true)
        preferredPlayerContentMode = PlayerContentMode.ARTWORK
        playerContentMode = PlayerContentMode.ARTWORK
        isVideoFullscreen = false
        pendingVideoCatchUp = false
        applyPlaybackSpeedToVideoPlayer()
        syncVideoPlaybackWithAudio(shouldPlay = mediaPlayer.isPlaying)
        resumePositionMs = targetPositionMs
        progress = if (song.durationSeconds > 0) {
            (targetPositionMs.toFloat() / (song.durationSeconds * 1000f)).coerceIn(0f, 1f)
        } else {
            0f
        }
        playbackState = PlaybackUiState(message = "已切回封面模式")
        requestPlaybackSessionSync()
    }

    fun togglePlayerContentMode(song: Song) {
        if (playerContentMode == PlayerContentMode.VIDEO && currentSongSnapshot?.isSameMedia(song) == true) {
            returnToArtworkMode(song)
        } else {
            enterVideoMode(song)
        }
    }

    // 解析并启动真实音源播放，必要时自动刷新失效音源。
    fun startResolvedPlayback(
        song: Song,
        initialPositionMs: Long? = null,
        forceRefreshSource: Boolean = false,
        preservePreparedVideoState: Boolean = false,
        desiredPlayerContentMode: PlayerContentMode = PlayerContentMode.ARTWORK,
        playWhenReady: Boolean = true
    ) {
        playbackRequestToken += 1
        runCatching {
            mediaPlayer.setOnPreparedListener(null)
            mediaPlayer.setOnCompletionListener(null)
            mediaPlayer.setOnErrorListener(null)
            mediaPlayer.setOnSeekCompleteListener(null)
            mediaPlayer.reset()
        }
        playerContentMode = desiredPlayerContentMode
        if (!preservePreparedVideoState) {
            clearVideoPlaybackState(resetFullscreen = false)
        } else {
            isVideoFullscreen = false
            syncVideoPlaybackWithAudio(shouldPlay = mediaPlayer.isPlaying)
        }
        val requestToken = playbackRequestToken
        currentSongId = song.id
        currentSongSnapshot = song
        currentPlaybackTimeline = currentPlaybackTimeline?.takeIf { it.bvid == song.streamInfo?.bvid }
        currentPlaybackPart = null
        pendingAudioSeekMs = null
        resumePositionMs = initialPositionMs
        progress = if (initialPositionMs != null && song.durationSeconds > 0) {
            (initialPositionMs.toFloat() / (song.durationSeconds * 1000f)).coerceIn(0f, 1f)
        } else {
            0f
        }
        isPlaying = false
        isResolvedPlayerPrepared = false
        playbackState = PlaybackUiState(message = "正在解析 B 站音频…", isBuffering = true)
        requestPlaybackSessionSync()
        if (!requestPlaybackAudioFocus()) {
            playbackState = PlaybackUiState(message = "当前无法获取音频焦点")
            return
        }
        scope.launch {
            runCatching {
                val streamInfo = song.streamInfo ?: error("当前歌曲没有可用音源")
                if (forceRefreshSource) {
                    BiliIntegration.invalidatePlayableCaches(streamInfo)
                }
                val storedTimeline = parsePlaybackTimeline(
                    preferences.getString(PlaybackTimelinePreferencePrefix + streamInfo.bvid, null)
                )?.takeIf { it.bvid == streamInfo.bvid && it.parts.all { part -> part.cid > 0L } }
                val timeline = currentPlaybackTimeline?.takeIf {
                    it.bvid == streamInfo.bvid && it.parts.all { part -> part.cid > 0L }
                }
                    ?: storedTimeline
                    ?: runCatching { BiliIntegration.getPlaybackTimeline(streamInfo) }.getOrElse { error ->
                        val cachedUri = MediaCacheManager.cachedAudioUri(context, song.stableKey, preferredAudioQualityKey)
                        if (cachedUri == null || song.durationSeconds <= 0) throw error
                        PlaybackTimeline(streamInfo.bvid, listOf(
                            PlaybackPart(streamInfo.cid ?: 0L, song.title, 0L, song.durationSeconds * 1000L)
                        ))
                    }
                val location = timeline.locate(initialPositionMs ?: 0L)
                val resolvedStreamInfo = streamInfo.copy(cid = location.part.cid)
                val cacheKey = timeline.cacheKey(song.stableKey, location.part)
                val cachedAudioUri = MediaCacheManager.cachedAudioUri(
                    context = context,
                    songKey = cacheKey,
                    preferredQualityKey = preferredAudioQualityKey
                )
                val cachedEntry = MediaCacheManager.cachedEntry(context, cacheKey)
                val source = if (cachedAudioUri != null) {
                    BiliPlayableSource(
                        audioUrl = cachedAudioUri.toString(),
                        durationMillis = location.part.durationMillis,
                        referer = "",
                        qualityLabel = cachedEntry?.audioQualityLabel ?: "本地缓存",
                        qualityKey = cachedEntry?.audioQualityKey
                    )
                } else {
                    BiliIntegration.resolvePlayableSource(
                        resolvedStreamInfo,
                        preferredQualityKey = preferredAudioQualityKey
                    )
                }
                if (requestToken != playbackRequestToken || currentSongSnapshot?.isSameMedia(song) != true) {
                    return@launch
                }
                currentPlaybackTimeline = timeline
                currentPlaybackPart = location.part
                if (timeline.parts.all { it.cid > 0L }) {
                    preferences.edit().putString(
                        PlaybackTimelinePreferencePrefix + streamInfo.bvid,
                        serializePlaybackTimeline(timeline)
                    ).apply()
                }
                mediaPlayer.reset()
                mediaPlayer.setOnPreparedListener(null)
                mediaPlayer.setOnCompletionListener(null)
                mediaPlayer.setOnErrorListener(null)
                mediaPlayer.setOnSeekCompleteListener(null)
                mediaPlayer.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                if (source.referer.isBlank()) {
                    mediaPlayer.setDataSource(context, Uri.parse(source.audioUrl))
                } else {
                    mediaPlayer.setDataSource(
                        context,
                        android.net.Uri.parse(source.audioUrl),
                        mapOf(
                            "Referer" to source.referer,
                            "User-Agent" to "Mozilla/5.0"
                        )
                    )
                }
                mediaPlayer.setOnPreparedListener { player ->
                    if (requestToken != playbackRequestToken || currentSongSnapshot?.isSameMedia(song) != true) {
                        runCatching { player.reset() }
                        return@setOnPreparedListener
                    }
                    isResolvedPlayerPrepared = true
                    if (location.positionMillis > 0L) {
                        pendingAudioSeekMs = initialPositionMs
                        val durationMs = player.duration.toLong().takeIf { it > 0L }
                            ?: location.part.durationMillis
                        player.seekTo(
                            location.positionMillis.coerceAtMost((durationMs - 1L).coerceAtLeast(0L)),
                            MediaPlayer.SEEK_CLOSEST
                        )
                    }
                    applyPlaybackSpeedToAudioPlayer()
                    if (playWhenReady) player.start() else player.pause()
                    resumePositionMs = null
                    isPlaying = playWhenReady
                    if (playerContentMode == PlayerContentMode.VIDEO && currentVideoSource == null) {
                        enterVideoMode(song)
                    }
                    if (playerContentMode == PlayerContentMode.VIDEO && currentVideoSource != null) {
                        // 视频有时会比音频更早 ready，这里补一枪把新歌视频带起来，避免停在首帧。
                        if (isVideoPlayerPrepared) {
                            syncVideoPlaybackWithAudio(shouldPlay = playWhenReady)
                        } else {
                            pendingVideoInitialSync = true
                            if (playWhenReady) runCatching { videoPlayer.play() }
                        }
                    }
                    playbackState = PlaybackUiState(
                        message = source.qualityLabel?.let { "正在播放 $it 音质" },
                        currentAudioQualityLabel = source.qualityLabel
                    )
                    requestPlaybackSessionSync()
                    cacheSongMediaInBackground(song, source, resolvedStreamInfo, cacheKey)
                    if (activeQueue.size > 1) {
                        val currentIndex = activeQueue.indexOfFirst { it.isSameMedia(song) }.coerceAtLeast(0)
                        val nextCandidate = activeQueue[(currentIndex + 1) % activeQueue.size]
                        nextCandidate.streamInfo?.let { nextStream ->
                            scope.launch {
                                BiliIntegration.warmPlayableSource(
                                    nextStream,
                                    preferredQualityKey = preferredAudioQualityKey
                                )
                            }
                        }
                    }
                }
                mediaPlayer.setOnErrorListener { _, _, _ ->
                    if (requestToken != playbackRequestToken) return@setOnErrorListener true
                    val retryPositionMs = pendingAudioSeekMs ?: runCatching {
                        mediaPlayer.currentPosition.toLong() + location.part.startMillis
                    }
                        .getOrNull()
                        ?: initialPositionMs
                    isResolvedPlayerPrepared = false
                    isPlaying = false
                    requestPlaybackSessionSync()
                    if (!forceRefreshSource) {
                        playbackState = PlaybackUiState(message = "音源已失效，正在重新获取…", isBuffering = true)
                        startResolvedPlayback(
                            song = song,
                            initialPositionMs = retryPositionMs,
                            forceRefreshSource = true,
                            desiredPlayerContentMode = desiredPlayerContentMode,
                            playWhenReady = playWhenReady
                        )
                    } else {
                        abandonPlaybackAudioFocus()
                        playbackState = PlaybackUiState(message = "播放失败，请重试")
                    }
                    true
                }
                mediaPlayer.setOnSeekCompleteListener {
                    if (requestToken != playbackRequestToken) return@setOnSeekCompleteListener
                    pendingAudioSeekMs = null
                    if (currentVideoSource != null && isVideoPlayerPrepared) {
                        syncVideoPlaybackWithAudio(forceSeek = true)
                    }
                    requestPlaybackSessionSync()
                }
                mediaPlayer.setOnCompletionListener {
                    if (requestToken != playbackRequestToken ||
                        currentSongSnapshot?.isSameMedia(song) != true ||
                        pendingAudioSeekMs != null
                    ) return@setOnCompletionListener
                    handlePlaybackCompletion?.invoke()
                }
                mediaPlayer.prepareAsync()
            }.onFailure {
                if (requestToken != playbackRequestToken) return@onFailure
                if (!forceRefreshSource) {
                    playbackState = PlaybackUiState(message = "正在重新获取可播放音源…", isBuffering = true)
                    startResolvedPlayback(
                        song = song,
                        initialPositionMs = initialPositionMs,
                        forceRefreshSource = true,
                        desiredPlayerContentMode = desiredPlayerContentMode,
                        playWhenReady = playWhenReady
                    )
                    return@onFailure
                }
                isResolvedPlayerPrepared = false
                isPlaying = false
                progress = 0f
                abandonPlaybackAudioFocus()
                playbackState = PlaybackUiState(message = it.message ?: "音频解析失败")
                requestPlaybackSessionSync()
            }
        }
    }

    // 切换当前播放歌曲，并预热邻近候选音源。
    fun playSong(
        song: Song,
        sourcePlaylistId: Int? = null,
        addCurrentToHistory: Boolean = true,
        forceRestart: Boolean = false
    ) {
        val shouldKeepVideoMode = preferredPlayerContentMode == PlayerContentMode.VIDEO && song.streamInfo != null
        val shouldKeepVideoFullscreen = isVideoFullscreen && shouldKeepVideoMode
        if (currentSongSnapshot?.isSameMedia(song) != true) {
            clearVideoPlaybackState(resetFullscreen = !shouldKeepVideoFullscreen)
            playerContentMode = if (shouldKeepVideoMode) {
                PlayerContentMode.VIDEO
            } else {
                PlayerContentMode.ARTWORK
            }
        }
        currentSongSnapshot?.takeIf {
            addCurrentToHistory &&
                !it.isSameMedia(song)
        }?.let(::rememberPlaybackHistory)
        if (currentSongSnapshot?.isSameMedia(song) != true || forceRestart) {
            resumePositionMs = null
        }
        currentSongSnapshot = song
        if (resumePositionMs == null) {
            progress = 0f
        }
        queuedPrioritySongs.indexOfFirst { it.isSameMedia(song) }
            .takeIf { it >= 0 }
            ?.let { priorityIndex ->
                queuedPrioritySongs = queuedPrioritySongs.drop(priorityIndex + 1)
            }
        if (forceRestart) {
            queuedPrioritySongs = emptyList()
        }
        if (sourcePlaylistId != null) {
            updatePlaybackSource(sourcePlaylistId)
        }
        val queueSnapshot = currentResolvedQueue().takeIf { it.isNotEmpty() }
        if (!queueSnapshot.isNullOrEmpty()) {
            val currentIndex = queueSnapshot.indexOfFirst { it.isSameMedia(song) }.coerceAtLeast(0)
            val preloadCandidates = buildList<Song> {
                queueSnapshot.getOrNull((currentIndex + 1) % queueSnapshot.size)
                    ?.takeUnless { it.isSameMedia(song) }
                    ?.let(::add)
            }
            if (preloadCandidates.isNotEmpty()) {
                scope.launch {
                    preloadCandidates.forEach { candidate ->
                        BiliIntegration.warmPlayableSource(
                            candidate.streamInfo,
                            preferredQualityKey = preferredAudioQualityKey
                        )
                    }
                }
            }
        }
        if (song.streamInfo != null) {
            startResolvedPlayback(
                song,
                initialPositionMs = resumePositionMs,
                desiredPlayerContentMode = if (shouldKeepVideoMode) {
                    PlayerContentMode.VIDEO
                } else {
                    PlayerContentMode.ARTWORK
                }
            )
            if (shouldKeepVideoMode) {
                enterVideoMode(song)
            }
        } else {
            startMockPlayback(song)
        }
    }

    // 播放指定歌曲，并在需要时直接展开全屏播放器。
    fun playSongAndOpenPlayer(
        song: Song,
        sourcePlaylistId: Int? = null,
        addCurrentToHistory: Boolean = true,
        forceRestart: Boolean = false
    ) {
        sourcePlaylistId?.let(::updatePlaybackSource)
        if (forceRestart || activePlayerSong?.let { song.isSameMedia(it) } != true) {
            playSong(song, addCurrentToHistory = addCurrentToHistory, forceRestart = forceRestart)
        } else {
            currentSongId = song.id
            currentSongSnapshot = song
            requestPlaybackSessionSync()
        }
        openPlayerFullscreen(song)
    }

    // 切换当前歌曲的播放或暂停状态。
    fun togglePlayback(song: Song) {
        if (song.streamInfo != null) {
            if (currentSongId != song.id) {
                startResolvedPlayback(song)
            } else if (playbackState.isBuffering) {
                if (!isResolvedPlayerPrepared) {
                    startResolvedPlayback(song, initialPositionMs = currentPlaybackPositionMs(song))
                } else {
                    playbackState = playbackState.copy(message = "音频正在缓冲，请稍候…")
                }
            } else if (mediaPlayer.isPlaying) {
                resumePositionMs = currentPlaybackPositionMs(song)
                mediaPlayer.pause()
                isPlaying = false
                shouldResumeAfterFocusLoss = false
                abandonPlaybackAudioFocus()
                if (currentVideoSource != null && isVideoPlayerPrepared) {
                    syncVideoPlaybackWithAudio(shouldPlay = false)
                }
                requestPlaybackSessionSync()
            } else if (isResolvedPlayerPrepared) {
                if (!requestPlaybackAudioFocus()) {
                    playbackState = PlaybackUiState(message = "当前无法获取音频焦点")
                    return
                }
                runCatching {
                    applyPlaybackSpeedToAudioPlayer()
                    mediaPlayer.start()
                    isPlaying = true
                    if (currentVideoSource != null && isVideoPlayerPrepared) {
                        syncVideoPlaybackWithAudio(shouldPlay = true)
                    }
                    requestPlaybackSessionSync()
                }.onFailure {
                    isResolvedPlayerPrepared = false
                    startResolvedPlayback(song, initialPositionMs = resumePositionMs)
                }
            } else {
                startResolvedPlayback(song, initialPositionMs = resumePositionMs)
            }
        } else {
            toggleMockPlayback(song)
        }
    }

    fun seekToPosition(song: Song, positionMs: Long, resumePlayback: Boolean = false) {
        val timeline = currentPlaybackTimeline?.takeIf { it.bvid == song.streamInfo?.bvid }
        val durationMs = timeline?.durationMillis ?: (song.durationSeconds * 1000L).coerceAtLeast(0L)
        if (durationMs <= 0L) return
        val clampedPositionMs = positionMs.coerceIn(0L, (durationMs - 1L).coerceAtLeast(0L))
        val progressValue = (clampedPositionMs.toDouble() / durationMs).toFloat().coerceIn(0f, 1f)
        if (song.streamInfo != null) {
            val location = timeline?.locate(clampedPositionMs)
            val shouldPlay = resumePlayback || isPlaying
            if (currentSongSnapshot?.isSameMedia(song) != true ||
                !isResolvedPlayerPrepared ||
                location == null ||
                currentPlaybackPart?.cid != location.part.cid
            ) {
                startResolvedPlayback(
                    song,
                    initialPositionMs = clampedPositionMs,
                    desiredPlayerContentMode = playerContentMode,
                    playWhenReady = shouldPlay
                )
                return
            }
            runCatching {
                if (resumePlayback && !mediaPlayer.isPlaying && !requestPlaybackAudioFocus()) {
                    playbackState = PlaybackUiState(message = "当前无法获取音频焦点")
                    return
                }
                val partDurationMs = mediaPlayer.duration.toLong().takeIf { it > 0L }
                    ?: location.part.durationMillis
                pendingAudioSeekMs = clampedPositionMs
                mediaPlayer.seekTo(
                    location.positionMillis.coerceAtMost((partDurationMs - 1L).coerceAtLeast(0L)),
                    MediaPlayer.SEEK_CLOSEST
                )
                if (resumePlayback) {
                    mediaPlayer.start()
                    isPlaying = true
                }
                if (currentVideoSource != null && isVideoPlayerPrepared) {
                    videoPlayer.seekTo(location.positionMillis)
                }
                progress = progressValue
                resumePositionMs = clampedPositionMs
                requestPlaybackSessionSync()
            }.onFailure {
                startResolvedPlayback(
                    song,
                    initialPositionMs = clampedPositionMs,
                    forceRefreshSource = true,
                    desiredPlayerContentMode = playerContentMode,
                    playWhenReady = shouldPlay
                )
            }
        } else {
            progress = progressValue
            resumePositionMs = clampedPositionMs
            if (progress >= 1f) {
                isPlaying = false
            }
            requestPlaybackSessionSync()
        }
    }

    // 更新当前歌曲的播放进度。
    fun seekSong(song: Song, value: Float) {
        if (song.streamInfo == null) {
            seekMock(value)
            return
        }
        val durationMs = currentPlaybackTimeline?.takeIf { it.bvid == song.streamInfo.bvid }
            ?.durationMillis ?: song.durationSeconds * 1000L
        seekToPosition(song, (durationMs * value.coerceIn(0f, 1f).toDouble()).toLong())
    }

    // 跳转到指定章节起点，并在必要时恢复真实播放。
    fun jumpToChapter(song: Song, chapter: BiliChapter) {
        if (song.streamInfo == null) return
        seekToPosition(song, chapter.startMillis, resumePlayback = true)
    }

    // 根据播放模式计算下一首要播放的歌曲。
    fun nextSong(from: Song): Song {
        queuedPrioritySongs.firstOrNull()
            ?.takeUnless { it.isSameMedia(from) }
            ?.let { return it }
        if (queuedPrioritySongs.firstOrNull()?.isSameMedia(from) == true) {
            queuedPrioritySongs = queuedPrioritySongs.drop(1)
        }
        val queueSnapshot = currentPlaybackQueueSnapshot()
        if (queueSnapshot.isEmpty()) {
            return from
        }
        return when (playbackMode) {
            PlaybackMode.SINGLE_LOOP -> from
            PlaybackMode.SHUFFLE -> {
                if (queueSnapshot.size <= 1) {
                    from
                } else {
                    val candidates = queueSnapshot.filterNot { it.isSameMedia(from) }
                    candidates.randomOrNull() ?: from
                }
            }
            PlaybackMode.SEQUENCE -> {
                queueSnapshot[
                    (queueSnapshot.indexOfFirst { it.isSameMedia(from) }.coerceAtLeast(0) + 1) % queueSnapshot.size
                ]
            }
        }
    }

    // 根据播放模式计算上一首要播放的歌曲。
    fun previousSong(from: Song): Song {
        val queueSnapshot = currentPlaybackQueueSnapshot()
        if (queueSnapshot.isEmpty()) return from
        if (playbackMode == PlaybackMode.SINGLE_LOOP) return from
        if (playbackMode == PlaybackMode.SHUFFLE) {
            return playbackHistory.lastOrNull() ?: from
        }
        val currentIndex = queueSnapshot.indexOfFirst { it.isSameMedia(from) }.coerceAtLeast(0)
        return queueSnapshot[(currentIndex - 1).floorMod(queueSnapshot.size)]
    }

    handlePlaybackCompletion = {
        val current = currentSongSnapshot
        val nextPart = currentPlaybackPart?.let { part -> currentPlaybackTimeline?.nextPart(part.cid) }
        if (current != null && nextPart != null) {
            startResolvedPlayback(
                current,
                initialPositionMs = nextPart.startMillis,
                desiredPlayerContentMode = playerContentMode
            )
        } else if (current == null) {
            isResolvedPlayerPrepared = false
            isPlaying = false
            progress = 1f
        } else {
            isResolvedPlayerPrepared = false
            isPlaying = false
            progress = 1f
            when (playbackMode) {
                PlaybackMode.SINGLE_LOOP -> {
                    playSong(current)
                }
                PlaybackMode.SEQUENCE,
                PlaybackMode.SHUFFLE -> {
                    val next = nextSong(current)
                    playSong(next)
                }
            }
        }
    }

    val latestTogglePlayback by rememberUpdatedState({ song: Song -> togglePlayback(song) })
    val latestPlaySong by rememberUpdatedState({ song: Song -> playSong(song) })
    val latestNextSong by rememberUpdatedState({ song: Song -> nextSong(song) })
    val latestPreviousSong by rememberUpdatedState({ song: Song -> previousSong(song) })

    // 在三种播放模式之间循环切换。
    fun cyclePlaybackMode() {
        playbackMode = when (playbackMode) {
            PlaybackMode.SEQUENCE -> PlaybackMode.SHUFFLE
            PlaybackMode.SHUFFLE -> PlaybackMode.SINGLE_LOOP
            PlaybackMode.SINGLE_LOOP -> PlaybackMode.SEQUENCE
        }
        preferences.edit().putString(PlaybackModePreferenceKey, playbackMode.name).apply()
        modeHintText = when (playbackMode) {
            PlaybackMode.SEQUENCE -> "已切换为顺序播放"
            PlaybackMode.SHUFFLE -> "已切换为随机播放"
            PlaybackMode.SINGLE_LOOP -> "已切换为单曲循环"
        }
        modeHintVersion += 1
        requestPlaybackSessionSync()
    }

    LaunchedEffect(modeHintVersion) {
        if (modeHintVersion == 0 || modeHintText.isNullOrBlank()) return@LaunchedEffect
        val currentVersion = modeHintVersion
        delay(1200)
        if (modeHintVersion == currentVersion) {
            modeHintText = null
        }
    }

    // 打开收藏夹选择器，前提是当前存在可操作的远程歌单。
    fun openFavoritePicker(song: Song) {
        val targetPlaylists = playlists.filter {
            it.remoteMediaId != null && !hiddenPlaylistIds.contains(it.id)
        }
        if (targetPlaylists.isEmpty()) {
            playbackState = PlaybackUiState(message = "当前没有可显示的收藏夹，请先到设置恢复或同步")
        } else {
            favoritePickerState = FavoritePickerState(song)
        }
    }

    // 判断歌曲是否已存在于任一远程收藏夹。
    fun isSongCollected(song: Song): Boolean {
        if (restoredFavoriteSongKey == song.stableKey) {
            restoredFavoriteState?.let { return it }
        }
        return playlists.any { playlist ->
            playlist.remoteMediaId != null && playlist.songs.any { it.isSameMedia(song) }
        }
    }

    // 打开歌曲原始 B 站页面。
    fun openSongSource(song: Song) {
        val sourceUrl = song.sourceUrl ?: song.streamInfo?.bvid?.let { "https://www.bilibili.com/video/$it" }
        if (sourceUrl.isNullOrBlank()) {
            playbackState = PlaybackUiState(message = "未找到原视频地址")
            return
        }
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(sourceUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }.onFailure {
            playbackState = PlaybackUiState(message = "打开原视频失败")
        }
    }

    // 根据当前播放模式选出歌单的首播歌曲。
    fun selectPlaylistStartSong(playlistSongs: List<Song>): Song? {
        val distinctSongs = playlistSongs.distinctBy { it.stableKey }
        return when (playbackMode) {
            PlaybackMode.SHUFFLE -> distinctSongs.randomOrNull()
            PlaybackMode.SEQUENCE,
            PlaybackMode.SINGLE_LOOP -> distinctSongs.firstOrNull()
        }
    }

    // 启动网页登录流程并展示内嵌网页登录页。
    fun startWebLogin() {
        loginState = loginState.copy(
            qrPayload = null,
            webLoginUrl = BiliIntegration.webLoginUrl(),
            statusText = "请在页面中完成 B 站网页登录授权"
        )
    }

    // 从网页登录 Cookie 同步登录态和远程歌单。
    fun syncSessionFromWebCookies() {
        scope.launch {
            loginState = loginState.copy(
                isBusy = true,
                statusText = "网页登录成功，正在读取收藏夹列表…"
            )
            com.codex.musicprototype.syncSessionFromWebCookies()
                .onSuccess { result ->
                    replaceImportedPlaylists(result.importedPlaylists)
                    persistBiliSession(preferences, result.session)
                    loginState = result.loginState.copy(
                        isBusy = false,
                        webLoginUrl = null
                    )
                }
                .onFailure { error ->
                    loginState = loginState.copy(
                        isBusy = false,
                        statusText = error.message ?: "网页登录同步失败"
                    )
                }
        }
    }

    // 关闭内嵌网页登录页。
    fun closeWebLogin() {
        loginState = loginState.copy(webLoginUrl = null)
    }

    // 发起一次新的 B 站搜索，并重置搜索分页状态。
    fun searchSongs(keyword: String) {
        val normalizedKeyword = keyword.trim()
        if (normalizedKeyword.isBlank()) {
            searchState = searchState.copy(
                isLoading = false,
                isLoadingMore = false,
                hasMore = false,
                currentPage = 0,
                lastSearchedKeyword = "",
                lastRawResultCount = 0,
                results = emptyList(),
                message = defaultSearchMessage()
            )
            return
        }
        rememberSearchKeyword(normalizedKeyword)
        scope.launch {
            searchState = searchState.copy(
                isLoading = true,
                isLoadingMore = false,
                hasMore = false,
                currentPage = 0,
                lastSearchedKeyword = normalizedKeyword,
                lastRawResultCount = 0,
                results = emptyList(),
                message = "正在搜索 B 站内容…"
            )
            com.codex.musicprototype.searchSongs(normalizedKeyword).onSuccess { pageResult ->
                searchState = searchState.copy(
                    isLoading = false,
                    results = pageResult.songs,
                    currentPage = 1,
                    hasMore = pageResult.rawCount >= 20,
                    lastRawResultCount = pageResult.rawCount,
                    message = if (pageResult.songs.isEmpty()) "没有找到可播放结果" else "找到 ${pageResult.songs.size} 条 B 站结果"
                )
            }.onFailure { error ->
                searchState = searchState.copy(
                    isLoading = false,
                    results = emptyList(),
                    hasMore = false,
                    currentPage = 0,
                    lastRawResultCount = 0,
                    message = error.message ?: "搜索失败，请稍后再试"
                )
            }
        }
    }

    // 加载当前搜索词的下一页结果。
    fun loadMoreSearchSongs() {
        val keyword = searchState.lastSearchedKeyword.trim()
        if (keyword.isBlank() || searchState.isLoading || searchState.isLoadingMore || !searchState.hasMore) return
        val nextPage = (searchState.currentPage + 1).coerceAtLeast(2)
        scope.launch {
            searchState = searchState.copy(isLoadingMore = true)
            com.codex.musicprototype.loadMoreSearchSongs(keyword, nextPage).onSuccess { pageResult ->
                val previousSize = searchState.results.size
                val mergedResults = (searchState.results + pageResult.songs).distinctBy { it.stableKey }
                val appendedCount = (mergedResults.size - previousSize).coerceAtLeast(0)
                searchState = searchState.copy(
                    isLoadingMore = false,
                    results = mergedResults,
                    currentPage = nextPage,
                    hasMore = pageResult.rawCount >= 20 && appendedCount > 0,
                    lastRawResultCount = pageResult.rawCount,
                    message = if (mergedResults.isEmpty()) "没有找到可播放结果" else "找到 ${mergedResults.size} 条 B 站结果"
                )
            }.onFailure { error ->
                searchState = searchState.copy(
                    isLoadingMore = false,
                    hasMore = false,
                    message = error.message ?: "加载更多失败，请稍后再试"
                )
            }
        }
    }

    // 清空当前登录态、播放会话和远程歌单缓存。
    fun logout() {
        preferences.edit()
            .remove("sess_data")
            .remove("bili_jct")
            .remove("dede_user_id")
            .remove("dede_user_id_ckmd5")
            .remove(PlaylistCoverCachePreferenceKey)
            .apply()
        playlistCoverCache = emptyMap()
        CookieManager.getInstance().removeAllCookies(null)
        CookieManager.getInstance().flush()
        playlists.clear()
        playbackQueue = emptyList()
        restoredPlaybackQueueLocked = false
        restoredFavoriteSongKey = null
        restoredFavoriteState = null
        queuedPrioritySongs = emptyList()
        currentSourcePlaylistId = 0
        currentSongId = 0
        currentSongSnapshot = null
        progress = 0f
        isPlaying = false
        preferences.edit()
            .remove(PlaybackSessionSongPreferenceKey)
            .remove(PlaybackSessionQueuePreferenceKey)
            .remove(PlaybackSessionSourcePreferenceKey)
            .remove(PlaybackSessionProgressPreferenceKey)
            .remove(PlaybackSessionWasPlayingPreferenceKey)
            .remove(PlaybackSessionFavoritePreferenceKey)
            .apply()
        loginState = LoginUiState(statusText = "已退出登录")
        showMessage("已退出登录")
    }

    // 主动同步最新的远程收藏夹列表。
    fun syncFavoritePlaylists() {
        scope.launch {
            loginState = loginState.copy(isBusy = true, statusText = "正在同步最新收藏夹…")
            com.codex.musicprototype.syncFavoritePlaylists(loginState.userName).onSuccess { result ->
                refreshImportedPlaylists(result.importedPlaylists)
                persistHiddenPlaylists()
                loginState = result.loginState.copy(isBusy = false)
                showMessage("收藏夹已同步到最新")
            }.onFailure { error ->
                loginState = loginState.copy(
                    isBusy = false,
                    statusText = error.message ?: "同步收藏夹失败"
                )
                showMessage(error.message ?: "同步收藏夹失败")
            }
        }
    }

    // 发起扫码登录，并轮询二维码状态直到完成或失效。
    fun startQrLogin() {
        scope.launch {
            loginState = loginState.copy(
                isBusy = true,
                qrPayload = null,
                statusText = "正在生成 B 站登录二维码…"
            )
            runCatching {
                val payload = BiliIntegration.generateQrLogin()
                loginState = loginState.copy(
                    qrPayload = payload,
                    isBusy = false,
                    statusText = "请用 B 站 App 扫码，并在手机上确认登录"
                )
                while (true) {
                    delay(1800)
                    val poll = BiliIntegration.pollQrLogin(payload.qrKey)
                    loginState = loginState.copy(statusText = poll.message)
                    when (poll.status) {
                        BiliQrPollStatus.WaitingScan,
                        BiliQrPollStatus.WaitingConfirm -> Unit

                        BiliQrPollStatus.Expired -> {
                            loginState = loginState.copy(
                                isBusy = false,
                                qrPayload = null,
                                statusText = poll.message
                            )
                            return@launch
                        }

                        BiliQrPollStatus.Success -> {
                            loginState = loginState.copy(
                                isBusy = true,
                                statusText = "扫码成功，正在读取账号信息…"
                            )
                            val user = BiliIntegration.finalizeLogin(poll.confirmUrl)
                            loginState = loginState.copy(
                                isBusy = true,
                                statusText = "扫码成功，正在读取收藏夹列表…"
                            )
                            val importedPlaylists = BiliIntegration.importFavoritePlaylists(user.mid)
                            replaceImportedPlaylists(importedPlaylists)
                            BiliIntegration.exportSession()?.let { session ->
                                persistBiliSession(preferences, session)
                            }
                            loginState = loginState.copy(
                                userName = user.name,
                                avatarUrl = user.avatarUrl,
                                qrPayload = null,
                                isBusy = false,
                                statusText = if (importedPlaylists.isEmpty()) {
                                    "已登录 ${user.name}，但暂未同步到可用收藏夹"
                                } else {
                                    "已登录 ${user.name}，已读取 ${importedPlaylists.size} 个 B 站收藏夹，歌曲将在打开时加载"
                                }
                            )
                            return@launch
                        }
                    }
                }
            }.onFailure { error ->
                loginState = loginState.copy(
                    isBusy = false,
                    qrPayload = null,
                    statusText = error.message ?: "登录失败，请稍后再试"
                )
            }
        }
    }

    // 打开设置页并记录转场底板。
    fun openSettingsScreen() {
        transitionUnderlay = currentTransitionUnderlay()
        navController.navigate(RootScreen.Settings.route) {
            launchSingleTop = true
        }
    }

    // 打开指定设置子页。
    fun openSettingsSubPage(route: String) {
        navController.navigate(route) {
            launchSingleTop = true
        }
    }

    // 隐藏一个远程歌单并立即持久化。
    fun hidePlaylist(playlistId: Int) {
        if (hiddenPlaylistIds.contains(playlistId)) return
        hiddenPlaylistIds.add(playlistId)
        persistHiddenPlaylists()
        showMessage("已隐藏收藏夹")
    }

    // 切换单个歌单的隐藏状态。
    fun togglePlaylistVisibility(playlistId: Int) {
        if (hiddenPlaylistIds.contains(playlistId)) {
            hiddenPlaylistIds.remove(playlistId)
        } else {
            hiddenPlaylistIds.add(playlistId)
        }
        persistHiddenPlaylists()
    }

    // 恢复全部被隐藏的歌单。
    fun restoreAllPlaylists() {
        hiddenPlaylistIds.clear()
        persistHiddenPlaylists()
    }

    // 播放指定歌单的整张列表，必要时先加载歌单详情。
    fun playAllFromPlaylist(playlist: Playlist) {
        val latestPlaylist = playlists.firstOrNull { it.id == playlist.id } ?: playlist
        val startPlaylistPlayback: (Playlist) -> Unit = { playablePlaylist ->
            updatePlaybackSource(playablePlaylist.id)
            queuedPrioritySongs = emptyList()
            playbackHistory = emptyList()
            selectPlaylistStartSong(playablePlaylist.songs)?.let { startSong ->
                playSongAndOpenPlayer(
                    song = startSong,
                    sourcePlaylistId = playablePlaylist.id,
                    addCurrentToHistory = false,
                    forceRestart = true
                )
            }
        }
        if (latestPlaylist.songs.isNotEmpty()) {
            startPlaylistPlayback(latestPlaylist)
        } else {
            ensurePlaylistSongsLoaded(playlist.id, onSuccess = startPlaylistPlayback)
        }
    }

    // 为批量复制或移动准备目标歌单选择弹层。
    fun requestBatchPlaylistAction(
        playlist: Playlist,
        songs: List<Song>,
        action: BatchPlaylistAction
    ) {
        val hasTarget = playlists.any {
            it.remoteMediaId != null &&
                !hiddenPlaylistIds.contains(it.id) &&
                it.id != playlist.id
        }
        if (!hasTarget) {
            showMessage("当前没有可用的目标歌单")
            return
        }
        batchPlaylistActionState = BatchPlaylistActionState(
            sourcePlaylistId = playlist.id,
            songs = songs,
            action = action
        )
    }

    // 从歌单中批量移除歌曲，并同步当前队列。
    fun removeSongsFromPlaylist(playlist: Playlist, songs: List<Song>) {
        scope.launch {
            val remotePlaylist = playlists.firstOrNull {
                it.id == playlist.id && it.remoteMediaId != null
            } ?: return@launch
            var updatedPlaylist = remotePlaylist
            songs.forEach { song ->
                runCatching {
                    BiliIntegration.removeSongFromFavoriteFolder(updatedPlaylist, song)
                }.onSuccess { refreshed ->
                    updatedPlaylist = refreshed
                }.onFailure { error ->
                    playbackState = PlaybackUiState(message = error.message ?: "批量取消收藏失败")
                    return@launch
                }
            }
            replacePlaylist(updatedPlaylist)
            if (currentSourcePlaylistId == updatedPlaylist.id) {
                syncPlaybackQueueWithPlaylist(updatedPlaylist.id)
            }
            showMessage("已取消收藏 ${songs.size} 首歌曲")
        }
    }

    // 切换歌曲在指定收藏夹中的收藏状态。
    fun toggleFavoritePlaylist(
        picker: FavoritePickerState,
        playlist: Playlist,
        isCollected: Boolean
    ) {
        favoritePickerState = null
        scope.launch {
            runCatching {
                if (isCollected) {
                    BiliIntegration.removeSongFromFavoriteFolder(playlist, picker.song)
                } else {
                    BiliIntegration.addSongToFavoriteFolder(playlist, picker.song)
                }
            }.onSuccess { updatedPlaylist ->
                replacePlaylist(updatedPlaylist)
                showMessage(
                    if (isCollected) {
                        "已从 ${playlist.name} 移除"
                    } else {
                        "已收藏到 ${playlist.name}"
                    }
                )
            }.onFailure { error ->
                playbackState = PlaybackUiState(message = error.message ?: "操作失败")
            }
        }
    }

    // 执行批量复制或移动到目标歌单的动作。
    fun executeBatchPlaylistAction(actionState: BatchPlaylistActionState, targetPlaylist: Playlist) {
        batchPlaylistActionState = null
        scope.launch {
            val sourcePlaylist = playlists.firstOrNull {
                it.id == actionState.sourcePlaylistId && it.remoteMediaId != null
            } ?: return@launch
            var updatedTargetPlaylist = targetPlaylist
            actionState.songs.forEach { song ->
                runCatching {
                    BiliIntegration.addSongToFavoriteFolder(updatedTargetPlaylist, song)
                }.onSuccess { refreshedTarget ->
                    updatedTargetPlaylist = refreshedTarget
                }.onFailure { error ->
                    playbackState = PlaybackUiState(message = error.message ?: "批量操作失败")
                    return@launch
                }
            }
            replacePlaylist(updatedTargetPlaylist)
            var updatedSourcePlaylist = sourcePlaylist
            if (actionState.action == BatchPlaylistAction.MOVE) {
                actionState.songs.forEach { song ->
                    runCatching {
                        BiliIntegration.removeSongFromFavoriteFolder(updatedSourcePlaylist, song)
                    }.onSuccess { refreshedSource ->
                        updatedSourcePlaylist = refreshedSource
                    }.onFailure { error ->
                        playbackState = PlaybackUiState(message = error.message ?: "批量移动失败")
                        return@launch
                    }
                }
                replacePlaylist(updatedSourcePlaylist)
                if (currentSourcePlaylistId == updatedSourcePlaylist.id) {
                    syncPlaybackQueueWithPlaylist(updatedSourcePlaylist.id)
                }
            }
            if (currentSourcePlaylistId == updatedTargetPlaylist.id) {
                syncPlaybackQueueWithPlaylist(updatedTargetPlaylist.id)
            }
            showMessage(
                if (actionState.action == BatchPlaylistAction.COPY) {
                    "已复制 ${actionState.songs.size} 首到 ${targetPlaylist.name}"
                } else {
                    "已移动 ${actionState.songs.size} 首到 ${targetPlaylist.name}"
                }
            )
        }
    }

    fun clearArtworkCache() {
        cacheClearConfirmTarget = null
        scope.launch {
            cacheSettingsState = cacheSettingsState.copy(isClearing = true)
            ArtworkImageLoaderProvider.clearAll(context)
            refreshCacheState()
            showMessage("封面缓存已清理")
        }
    }

    fun clearMediaCache() {
        cacheClearConfirmTarget = null
        scope.launch {
            cacheSettingsState = cacheSettingsState.copy(isClearing = true)
            MediaCacheManager.clearAllMediaCache(context)
            refreshCacheState()
            showMessage("媒体缓存已清理")
        }
    }

    fun removeSongCaches(songs: List<Song>) {
        scope.launch {
            songs.distinctBy { it.stableKey }.forEach { song ->
                MediaCacheManager.removeSongCache(context, song.stableKey)
            }
            refreshCacheState()
            showMessage("已删除 ${songs.distinctBy { it.stableKey }.size} 首歌曲缓存")
        }
    }

    fun removeCachedEntry(entry: CachedMediaEntry) {
        scope.launch {
            MediaCacheManager.removeSongCache(context, entry.songKey)
            refreshCacheState()
            showMessage("已删除 ${entry.title} 的缓存")
        }
    }

    // 在播放器页切换收藏状态，优先从来源歌单移除。
    fun togglePlayerFavorite(song: Song) {
        val sourcePlaylist = resolveCurrentSourcePlaylist(song)
        if (sourcePlaylist != null && isSongCollected(song)) {
            scope.launch {
                runCatching {
                    BiliIntegration.removeSongFromFavoriteFolder(sourcePlaylist, song)
                }.onSuccess { updatedPlaylist ->
                    replacePlaylist(updatedPlaylist)
                    if (currentSourcePlaylistId == updatedPlaylist.id) {
                        syncPlaybackQueueWithPlaylist(updatedPlaylist.id)
                    }
                    showMessage("已从 ${sourcePlaylist.name} 移除")
                }.onFailure { error ->
                    playbackState = PlaybackUiState(message = error.message ?: "操作失败")
                }
            }
        } else {
            openFavoritePicker(song)
        }
    }

    // 播放上一首，并处理随机模式下的历史回退。
    fun playPreviousSong(song: Song) {
        val previous = if (playbackMode == PlaybackMode.SHUFFLE) {
            consumePreviousHistorySong() ?: previousSong(song)
        } else {
            previousSong(song)
        }
        playSong(previous, addCurrentToHistory = false)
    }

    // 播放下一首歌曲。
    fun playNextSong(song: Song) {
        val next = nextSong(song)
        playSong(next)
    }

    fun openAudioQualitySheet(song: Song) {
        val streamInfo = song.streamInfo
        if (streamInfo == null) {
            showMessage("当前歌曲没有可切换的音质")
            return
        }
        audioQualitySheetForSongKey = song.stableKey
        if (audioQualityOptions.isNotEmpty()) return
        audioQualityOptionsLoading = true
        scope.launch {
            runCatching {
                BiliIntegration.getAudioQualityOptions(streamInfo)
            }.onSuccess { options ->
                audioQualityOptions = options
                audioQualityOptionsLoading = false
            }.onFailure {
                audioQualityOptions = emptyList()
                audioQualityOptionsLoading = false
                showMessage("读取音质选项失败")
            }
        }
    }

    fun dismissAudioQualitySheet() {
        audioQualitySheetForSongKey = null
    }

    fun applyAudioQualityOption(song: Song, option: BiliAudioQualityOption) {
        preferredAudioQualityKey = option.key
        preferences.edit().putString("preferred_audio_quality_key", option.key).apply()
        dismissAudioQualitySheet()
        val resumeFromMs = currentPlaybackPositionMs(song)
        showMessage("已切换到${option.label}")
        if (song.streamInfo != null && currentSongSnapshot?.isSameMedia(song) == true) {
            startResolvedPlayback(
                song = song,
                initialPositionMs = resumeFromMs,
                forceRefreshSource = true,
                desiredPlayerContentMode = playerContentMode
            )
            if (preferredPlayerContentMode == PlayerContentMode.VIDEO) {
                enterVideoMode(song)
            }
        }
    }

    DisposableEffect(videoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackStateValue: Int) {
                if (playerContentMode != PlayerContentMode.VIDEO) return
                when (playbackStateValue) {
                    Player.STATE_BUFFERING -> {
                        if (!isVideoPlayerPrepared) {
                            playbackState = PlaybackUiState(message = "原视频正在准备…", isBuffering = true)
                        }
                    }

                    Player.STATE_READY -> {
                        isVideoPlayerPrepared = true
                        isPlaying = mediaPlayer.isPlaying
                        if (!videoPlayer.isLoading) {
                            playbackState = PlaybackUiState()
                        }
                        if (pendingVideoInitialSync) {
                            pendingVideoInitialSync = false
                            pendingVideoCatchUp = mediaPlayer.isPlaying
                            if (!mediaPlayer.isPlaying) {
                                syncVideoPlaybackWithAudio(shouldPlay = false)
                            } else {
                                // 视频首次 ready 时先启动播放，再让后续追帧逻辑逐步赶上音频。
                                applyPlaybackSpeedToVideoPlayer()
                                runCatching { videoPlayer.play() }
                            }
                        }
                        requestPlaybackSessionSync()
                    }

                }
            }

            override fun onIsPlayingChanged(isPlayingNow: Boolean) {
                if (playerContentMode != PlayerContentMode.VIDEO) return
                if (!isResolvedPlayerPrepared) {
                    isPlaying = isPlayingNow
                    if (isPlayingNow) {
                        playbackState = PlaybackUiState()
                    }
                    requestPlaybackSessionSync()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                if (playerContentMode != PlayerContentMode.VIDEO) return
                val song = currentSongSnapshot
                val fallbackPositionMs = runCatching {
                    videoPlayer.currentPosition + (currentPlaybackPart?.startMillis ?: 0L)
                }
                    .getOrElse { resumePositionMs ?: 0L }
                exitVideoMode()
                playbackState = PlaybackUiState(message = error.message ?: "原视频播放失败")
                if (song?.streamInfo != null) {
                    startResolvedPlayback(song, initialPositionMs = fallbackPositionMs)
                }
            }
        }
        videoPlayer.addListener(listener)
        onDispose { videoPlayer.removeListener(listener) }
    }

    LaunchedEffect(pendingVideoCatchUp, currentSongId, playerContentMode) {
        if (!pendingVideoCatchUp || playerContentMode != PlayerContentMode.VIDEO) return@LaunchedEffect
        // 首次同步阶段让视频根据偏差双向微调速度，贴近音频后再回到正常倍率。
        while (
            pendingVideoCatchUp &&
            playerContentMode == PlayerContentMode.VIDEO &&
            isResolvedPlayerPrepared &&
            isVideoPlayerPrepared &&
            videoPlayer.mediaItemCount > 0 &&
            mediaPlayer.isPlaying
        ) {
            if (!videoPlayer.isPlaying) {
                runCatching { videoPlayer.play() }
            }
            val audioPositionMs = runCatching { mediaPlayer.currentPosition.toLong() }.getOrNull() ?: break
            val videoPositionMs = runCatching { videoPlayer.currentPosition }.getOrNull() ?: break
            val driftMs = audioPositionMs - videoPositionMs
            val absoluteDriftMs = kotlin.math.abs(driftMs)
                when {
                    absoluteDriftMs <= 220L -> {
                        pendingVideoCatchUp = false
                        applyPlaybackSpeedToVideoPlayer()
                    }

                driftMs < 0L && absoluteDriftMs > 12_000L -> {
                    runCatching {
                        videoPlayer.seekTo((audioPositionMs + 3_200L).coerceAtLeast(0L))
                        videoPlayer.setPlaybackParameters(PlaybackParameters(0.5f))
                    }
                }

                driftMs > 12_000L -> {
                    runCatching {
                        videoPlayer.seekTo((audioPositionMs - 3_200L).coerceAtLeast(0L))
                        videoPlayer.setPlaybackParameters(PlaybackParameters(1.85f))
                    }
                }

                driftMs < 0L -> {
                    val slowDownSpeed = when {
                        absoluteDriftMs > 8_000L -> 0.58f
                        absoluteDriftMs > 5_000L -> 0.68f
                        absoluteDriftMs > 2_500L -> 0.78f
                        absoluteDriftMs > 1_200L -> 0.88f
                        absoluteDriftMs > 600L -> 0.94f
                        else -> 0.975f
                    }
                    runCatching { videoPlayer.setPlaybackParameters(PlaybackParameters(slowDownSpeed)) }
                }

                else -> {
                    val catchUpSpeed = when {
                        driftMs > 8_000L -> 1.7f
                        driftMs > 5_000L -> 1.5f
                        driftMs > 2_500L -> 1.32f
                        driftMs > 1_200L -> 1.18f
                        driftMs > 600L -> 1.1f
                        else -> 1.04f
                    }
                    runCatching { videoPlayer.setPlaybackParameters(PlaybackParameters(catchUpSpeed)) }
                }
            }
            delay(180)
        }
        applyPlaybackSpeedToVideoPlayer()
    }

    LaunchedEffect(mediaPlayer, videoPlayer, currentSongId, isPlaying, isPlayerRoute, playerContentMode) {
        while (isActive) {
            delay(
                when {
                    !isAppInForeground -> 2400
                    isPlayerRoute -> 350
                    else -> 900
                }
            )
            if (!isAppInForeground && !isPlaying) continue
            if (pendingAudioSeekMs != null) continue
            if (
                currentSongSnapshot?.streamInfo != null &&
                playbackState.isBuffering &&
                !isResolvedPlayerPrepared
            ) {
                isPlaying = false
                continue
            }
            if (playerContentMode == PlayerContentMode.VIDEO && isResolvedPlayerPrepared) {
                val song = currentSongSnapshot ?: continue
                val durationMs = currentPlaybackTimeline?.durationMillis ?: song.durationSeconds
                    .toLong()
                    .takeIf { it > 0L }
                    ?.times(1000L)
                    ?: mediaPlayer.duration.toLong().takeIf { it > 0L }
                    ?: continue
                progress = ((mediaPlayer.currentPosition.toDouble() + (currentPlaybackPart?.startMillis ?: 0L)) / durationMs.toDouble())
                    .toFloat()
                    .coerceIn(0f, 1f)
                isPlaying = mediaPlayer.isPlaying
                if (playbackState.isBuffering && isVideoPlayerPrepared) playbackState = PlaybackUiState()
            } else if (mediaPlayer.isPlaying) {
                val song = currentSongSnapshot ?: continue
                val durationMs = currentPlaybackTimeline?.durationMillis ?: song.durationSeconds
                    .toLong()
                    .takeIf { it > 0L }
                    ?.times(1000L)
                    ?: mediaPlayer.duration.toLong().takeIf { it > 0L }
                    ?: continue
                progress = ((mediaPlayer.currentPosition.toDouble() + (currentPlaybackPart?.startMillis ?: 0L)) / durationMs.toDouble())
                    .toFloat()
                    .coerceIn(0f, 1f)
                isPlaying = true
                if (playbackState.isBuffering) playbackState = PlaybackUiState()
            } else if (currentSong?.streamInfo == null && isPlaying) {
                val song = currentSong ?: continue
                if (progress >= 1f) {
                    progress = 1f
                    isPlaying = false
                } else {
                    progress = (progress + 0.5f / song.durationSeconds).coerceAtMost(1f)
                }
            } else if (isPlaying && progress < 0.999f) {
                isPlaying = false
            }
        }
    }

    LaunchedEffect(Unit) {
        if (currentSongSnapshot != null) return@LaunchedEffect
        val restoredSong = parseSong(
            runCatching {
                preferences.getString(PlaybackSessionSongPreferenceKey, null)?.let(::JSONObject)
            }.getOrNull()
        )
        val restoredQueue = parseSongs(preferences.getString(PlaybackSessionQueuePreferenceKey, null))
        val restoredSourcePlaylistId = preferences.getInt(PlaybackSessionSourcePreferenceKey, 0)
        val restoredProgress = preferences.getFloat(PlaybackSessionProgressPreferenceKey, 0f).coerceIn(0f, 1f)
        val restoredWasPlaying = preferences.getBoolean(PlaybackSessionWasPlayingPreferenceKey, false)
        val restoredFavorite = preferences.getBoolean(PlaybackSessionFavoritePreferenceKey, false)
        if (restoredSong != null) {
            currentSongSnapshot = restoredSong
            currentSongId = restoredSong.id
            playbackQueue = restoredQueue
            restoredPlaybackQueueLocked = restoredQueue.isNotEmpty()
            currentSourcePlaylistId = restoredSourcePlaylistId
            restoredFavoriteSongKey = restoredSong.stableKey
            restoredFavoriteState = restoredFavorite
            progress = restoredProgress
            resumePositionMs = if (restoredSong.durationSeconds > 0) {
                (restoredSong.durationSeconds * 1000f * restoredProgress).toLong().takeIf { it > 0L }
            } else {
                null
            }
            isPlaying = false
            if (restoredWasPlaying) {
                playbackState = PlaybackUiState(message = "已恢复上次播放进度")
            }
            requestPlaybackSessionSync()
            if (autoPlayLastSong && restoredSong.streamInfo != null) {
                startResolvedPlayback(
                    song = restoredSong,
                    initialPositionMs = resumePositionMs,
                    desiredPlayerContentMode = PlayerContentMode.ARTWORK
                )
            }
        }
        hasAttemptedPlaybackRestore = true
    }

    LaunchedEffect(Unit) {
        restoreSavedSession(preferences)
            ?.onSuccess { result ->
                replaceImportedPlaylists(result.importedPlaylists)
                loginState = result.loginState
                if (currentSourcePlaylistId != 0) {
                    ensurePlaylistSongsLoaded(currentSourcePlaylistId)
                }
            }
            ?.onFailure {
                preferences.edit().clear().apply()
                loginState = loginState.copy(
                    userName = null,
                    avatarUrl = null,
                    statusText = "登录态已失效，请重新扫码登录"
                )
            }
    }

    LaunchedEffect(artworkCacheLimit) {
        refreshCacheState()
    }

    LaunchedEffect(Unit) {
        refreshCacheState()
    }

    LaunchedEffect(activePlayerSong?.stableKey, currentSourcePlaylistId, playbackQueue) {
        val song = activePlayerSong
        if (song == null) {
            if (!hasAttemptedPlaybackRestore) return@LaunchedEffect
            preferences.edit()
                .remove(PlaybackSessionSongPreferenceKey)
                .remove(PlaybackSessionQueuePreferenceKey)
                .remove(PlaybackSessionSourcePreferenceKey)
                .remove(PlaybackSessionFavoritePreferenceKey)
                .apply()
            return@LaunchedEffect
        }
        preferences.edit()
            .putString(PlaybackSessionSongPreferenceKey, song.toJson().toString())
            .putString(
                PlaybackSessionQueuePreferenceKey,
                serializeSongs(playbackQueue.take(200))
            )
            .putInt(PlaybackSessionSourcePreferenceKey, currentSourcePlaylistId)
            .putBoolean(PlaybackSessionFavoritePreferenceKey, isSongCollected(song))
            .apply()
    }

    LaunchedEffect(activePlayerSong?.stableKey) {
        snapshotFlow {
            Triple(
                activePlayerSong?.stableKey,
                isPlaying,
                ((activePlayerSong?.durationSeconds ?: 0) * progress).toInt() / 5
            )
        }.collect {
            preferences.edit()
                .putFloat(PlaybackSessionProgressPreferenceKey, progress.coerceIn(0f, 1f))
                .putBoolean(PlaybackSessionWasPlayingPreferenceKey, isPlaying)
                .apply()
        }
    }

    LaunchedEffect(playlists.toList(), currentSourcePlaylistId) {
        val activeSong = activePlayerSong
        if (activeSong != null && restoredFavoriteSongKey == activeSong.stableKey) {
            val remotePlaylists = playlists.filter { it.remoteMediaId != null }
            val loadedRemotePlaylists = remotePlaylists.filter { it.isLoaded }
            when {
                loadedRemotePlaylists.any { playlist ->
                    playlist.songs.any { it.isSameMedia(activeSong) }
                } -> {
                    restoredFavoriteState = true
                }

                remotePlaylists.isNotEmpty() && remotePlaylists.all { it.isLoaded || it.loadError != null } -> {
                    restoredFavoriteState = false
                }
            }
        }
        if (restoredPlaybackQueueLocked) return@LaunchedEffect
        if (currentSourcePlaylistId != 0) {
            syncPlaybackQueueWithPlaylist(currentSourcePlaylistId)
        }
    }

    LaunchedEffect(searchState.results, currentSourcePlaylistId) {
        if (restoredPlaybackQueueLocked) return@LaunchedEffect
        if (currentSourcePlaylistId == 0 && searchState.results.isNotEmpty()) {
            playbackQueue = searchState.results.distinctBy { it.stableKey }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            context.stopService(Intent(context, PlaybackControlService::class.java))
            abandonPlaybackAudioFocus()
            mediaPlayer.release()
            videoPlayer.release()
        }
    }

    LaunchedEffect(Unit) {
        PlaybackControlBridge.commands.collect { event ->
            val song = latestActivePlayerSong ?: return@collect
            when (event.command) {
                PlaybackControlCommand.PLAY -> {
                    if (!latestIsPlaying) {
                        latestTogglePlayback(song)
                    }
                }
                PlaybackControlCommand.PAUSE -> {
                    if (latestIsPlaying) {
                        latestTogglePlayback(song)
                    }
                }
                PlaybackControlCommand.TOGGLE -> {
                    latestTogglePlayback(song)
                }
                PlaybackControlCommand.NEXT -> {
                    val next = latestNextSong(song)
                    latestPlaySong(next)
                }
                PlaybackControlCommand.PREVIOUS -> {
                    val previous = if (playbackMode == PlaybackMode.SHUFFLE) {
                        consumePreviousHistorySong() ?: latestPreviousSong(song)
                    } else {
                        latestPreviousSong(song)
                    }
                    playSong(previous, addCurrentToHistory = false)
                }
                PlaybackControlCommand.SEEK_TO -> {
                    event.positionMs?.let { positionMs ->
                        seekToPosition(song = song, positionMs = positionMs)
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        checkAppUpdate(userInitiated = false)
    }

    LaunchedEffect(activePlayerSong?.stableKey, isPlaying, playbackSessionSyncVersion) {
        val song = activePlayerSong
        if (song == null) {
            context.stopService(Intent(context, PlaybackControlService::class.java))
        } else {
            val currentPosition = currentPlaybackPositionMs(song)
            ContextCompat.startForegroundService(
                context,
                Intent(context, PlaybackControlService::class.java).apply {
                    action = PlaybackControlService.ACTION_UPDATE
                    putExtra(PlaybackControlService.EXTRA_TITLE, song.title)
                    putExtra(PlaybackControlService.EXTRA_ARTIST, song.artist)
                    putExtra(PlaybackControlService.EXTRA_COVER_URL, song.coverUrl)
                    putExtra(PlaybackControlService.EXTRA_IS_PLAYING, isPlaying)
                    putExtra(PlaybackControlService.EXTRA_DURATION, song.durationSeconds * 1000L)
                    putExtra(
                        PlaybackControlService.EXTRA_POSITION,
                        currentPosition
                    )
                }
            )
        }
    }

    MusicPrototypeTheme(themeMode = themeMode) {
        CompositionLocalProvider(LocalArtworkImageLoader provides artworkImageLoader) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxSize()) {
                MusicAppTransitionUnderlay(
                    transitionUnderlayVisible = transitionUnderlayVisible,
                    transitionUnderlay = transitionUnderlay,
                    isPlayerCommentsTransition = currentRoute == RootScreen.PlayerComments.route,
                    darkTheme = darkTheme,
                    playlists = playlists,
                    hiddenPlaylistIds = hiddenPlaylistIds,
                    loginState = loginState,
                    showLoginStatus = showLoginStatus,
                    searchState = searchState,
                    searchHistory = searchHistory,
                    activePlayerSong = activePlayerSong,
                    artworkRotationController = artworkRotationController,
                    playerArtworkStyle = playerArtworkStyle,
                    playerBackgroundStyle = playerBackgroundStyle,
                    videoPlayer = videoPlayer,
                    isVideoPlayerPrepared = isVideoPlayerPrepared,
                    underlayBottomContentPadding = underlayBottomContentPadding,
                    isSongCollected = ::isSongCollected
                )
                MusicAppNavigationHost(
                    navController = navController,
                    transitionUnderlayVisible = transitionUnderlayVisible,
                    suppressActivePlayerVideoUi = currentRoute == RootScreen.PlayerComments.route,
                    navHostBackgroundColor = navHostBackgroundColor,
                    searchState = searchState,
                    allPlayableSongs = allPlayableSongs,
                    cachedSongBadgeKinds = cacheSettingsState.cachedEntries.associate { entry ->
                        entry.songKey to if (entry.isComplete) {
                            CacheBadgeKind.FULL
                        } else {
                            CacheBadgeKind.AUDIO_ONLY
                        }
                    },
                    darkTheme = darkTheme,
                    pageBottomContentPadding = pageBottomContentPadding,
                    searchScrollSnapshot = searchScrollSnapshot,
                    searchHistory = searchHistory,
                    onSearchKeywordChange = { keyword ->
                        searchState = searchState.copy(keyword = keyword)
                    },
                    onSearch = { searchSongs(searchState.keyword) },
                    onLoadMore = { loadMoreSearchSongs() },
                    onHistorySelected = { keyword ->
                        searchState = searchState.copy(keyword = keyword)
                        searchSongs(keyword)
                    },
                    onRemoveHistoryItem = { keyword ->
                        persistSearchHistory(searchHistory.filterNot { it == keyword })
                    },
                    onClearHistory = { persistSearchHistory(emptyList()) },
                    onToggleSearchFavorite = { id ->
                        allPlayableSongs.firstOrNull { it.id == id }?.let(::openFavoritePicker)
                    },
                    onSearchPlaySong = { song ->
                        playSong(song, sourcePlaylistId = 0)
                        playbackState = PlaybackUiState(message = "正在播放 ${song.title}")
                    },
                    onSearchScrollSnapshotChange = { snapshot ->
                        searchScrollSnapshot = snapshot
                    },
                    playlists = playlists,
                    hiddenPlaylistIds = hiddenPlaylistIds,
                    loginState = loginState,
                    showLoginStatus = showLoginStatus,
                    onStartQrLogin = ::startQrLogin,
                    onStartWebLogin = ::startWebLogin,
                    onSyncWebLogin = ::syncSessionFromWebCookies,
                    onCloseWebLogin = ::closeWebLogin,
                    onRequestSyncFavorites = { syncFavoritesConfirmVisible = true },
                    onOpenSettings = ::openSettingsScreen,
                    onRequestLogout = { logoutConfirmVisible = true },
                    onReorderPlaylists = ::setImportedPlaylistOrder,
                    onHidePlaylist = ::hidePlaylist,
                    onOpenPlaylist = { playlistId ->
                        navController.navigate(RootScreen.PlaylistDetail.create(playlistId))
                    },
                    allowAudioMixing = allowAudioMixing,
                    keepPlayerScreenOn = keepPlayerScreenOn,
                    autoPlayLastSong = autoPlayLastSong,
                    playerArtworkStyle = playerArtworkStyle,
                    playerBackgroundStyle = playerBackgroundStyle,
                    appVersionLabel = appVersionLabel,
                    appUpdateStatus = appUpdateStatus,
                    appUpdateActionLabel = appUpdateActionLabel,
                    isCheckingAppUpdate = appUpdateState.isChecking,
                    onToggleAudioMixing = ::updateAllowAudioMixing,
                    onToggleKeepPlayerScreenOn = ::updateKeepPlayerScreenOn,
                    onToggleAutoPlayLastSong = ::updateAutoPlayLastSong,
                    onUpdatePlayerArtworkStyle = ::updatePlayerArtworkStyle,
                    onUpdatePlayerBackgroundStyle = ::updatePlayerBackgroundStyle,
                    onOpenAppearance = { openSettingsSubPage(RootScreen.SettingsAppearance.route) },
                    onOpenPlayerArtworkStyle = { openSettingsSubPage(RootScreen.SettingsPlayback.route) },
                    onOpenHiddenPlaylists = { openSettingsSubPage(RootScreen.SettingsHiddenPlaylists.route) },
                    onOpenCacheSettings = { openSettingsSubPage(RootScreen.SettingsCache.route) },
                    onCheckAppUpdate = { checkAppUpdate(userInitiated = true) },
                    themeMode = themeMode,
                    onThemeModeChange = ::updateThemeMode,
                    onTogglePlaylistVisibility = ::togglePlaylistVisibility,
                    onRestoreAllPlaylists = ::restoreAllPlaylists,
                    cacheSettingsState = cacheSettingsState,
                    onSelectArtworkCacheLimit = ::updateArtworkCacheLimit,
                    onToggleAutoCacheFavorites = ::updateAutoCacheFavorites,
                    onToggleCacheAudioOnly = ::updateCacheAudioOnly,
                    onRequestClearArtworkCache = { cacheClearConfirmTarget = CacheClearTarget.ARTWORK },
                    onRequestClearMediaCache = { cacheClearConfirmTarget = CacheClearTarget.MEDIA },
                    onDeleteCachedEntry = ::removeCachedEntry,
                    currentPlayingSong = activePlayerSong,
                    playlistDetailScrollSnapshot = playlistDetailScrollSnapshot,
                    onPlaylistDetailScrollSnapshotChange = { snapshot ->
                        playlistDetailScrollSnapshot = snapshot
                    },
                    onEnsurePlaylistSongsLoaded = ::ensurePlaylistSongsLoaded,
                    onPlaylistPlayAll = ::playAllFromPlaylist,
                    onPlaylistPlaySong = { playlist, song ->
                        playSongAndOpenPlayer(song = song, sourcePlaylistId = playlist.id)
                    },
                    onPlaylistRetryLoad = { playlist ->
                        ensurePlaylistSongsLoaded(playlist.id, forceRefresh = true)
                    },
                    onPlaylistPlayNext = { playlist, song ->
                        enqueueAsNext(song, preferredPlaylistId = playlist.id)
                        showMessage("已添加到下一首播放")
                    },
                    onPlaylistBatchPlayNext = { playlist, songs ->
                        enqueueSongsAsNext(songs, preferredPlaylistId = playlist.id)
                        showMessage("已添加 ${songs.size} 首到下一首播放")
                    },
                    onPlaylistBatchCopy = { playlist, songs ->
                        requestBatchPlaylistAction(playlist, songs, BatchPlaylistAction.COPY)
                    },
                    onPlaylistBatchMove = { playlist, songs ->
                        requestBatchPlaylistAction(playlist, songs, BatchPlaylistAction.MOVE)
                    },
                    onPlaylistBatchRemove = ::removeSongsFromPlaylist,
                    onPlaylistBatchDeleteCache = { _, songs -> removeSongCaches(songs) },
                    currentSongId = currentSongId,
                    currentSongSnapshot = currentSongSnapshot,
                    artworkRotationController = artworkRotationController,
                    playbackMode = playbackMode,
                    playerContentMode = playerContentMode,
                    progressState = progressState,
                    isPlayingState = isPlayingState,
                    currentChapters = currentChapters,
                    chaptersLoading = chaptersLoading,
                    currentAudioQualityLabel = playbackState.currentAudioQualityLabel,
                    currentPlaybackSpeed = playbackSpeed,
                    playbackSpeedPitchFollowsSpeed = playbackSpeedPitchFollowsSpeed,
                    audioQualityOptions = audioQualityOptions,
                    audioQualityOptionsLoading = audioQualityOptionsLoading,
                    displayPlayQueue = displayPlayQueue,
                    previousQueuePreviewSong = previousQueuePreviewSong,
                    nextQueuePreviewSong = nextQueuePreviewSong,
                    videoPlayer = videoPlayer,
                    isVideoPlayerPrepared = isVideoPlayerPrepared,
                    isVideoFullscreen = isVideoFullscreen,
                    isSongCollected = ::isSongCollected,
                    onPlayerSongActivated = { song ->
                        currentSongId = song.id
                        currentSongSnapshot = song
                    },
                    onPlayerBack = { song ->
                        showPlayerCommentsOverlay = false
                        currentSongSnapshot = song
                        collapsePlayer()
                    },
                    onPlayerToggleContentMode = ::togglePlayerContentMode,
                    onPlayerToggleVideoFullscreen = {
                        isVideoFullscreen = !isVideoFullscreen
                    },
                    onPlayerSelectChapter = ::jumpToChapter,
                    onPlayerSelectQueueSong = { song ->
                        showPlayerCommentsOverlay = false
                        playSong(song)
                    },
                    showPlayerCommentsOverlay = showPlayerCommentsOverlay,
                    onDismissPlayerComments = { showPlayerCommentsOverlay = false },
                    onOpenPlayerComments = { song ->
                        val streamInfo = song.streamInfo
                        if (streamInfo == null) {
                            showMessage("当前歌曲没有可查看的评论区")
                        } else {
                            showPlayerCommentsOverlay = true
                        }
                    },
                    onOpenAudioQualitySheet = ::openAudioQualitySheet,
                    onDismissAudioQualitySheet = ::dismissAudioQualitySheet,
                    onSelectAudioQuality = ::applyAudioQualityOption,
                    onUpdatePlaybackSpeed = ::updatePlaybackSpeed,
                    onTogglePlaybackSpeedPitchMode = ::updatePlaybackSpeedPitchMode,
                    onPlayerToggleFavorite = ::togglePlayerFavorite,
                    onPlayerProgressChange = ::seekSong,
                    onPlayerPlayPause = ::togglePlayback,
                    onPlayerPrev = { song ->
                        showPlayerCommentsOverlay = false
                        playPreviousSong(song)
                    },
                    onPlayerNext = { song ->
                        showPlayerCommentsOverlay = false
                        playNextSong(song)
                    },
                    onPlayerTogglePlaybackMode = ::cyclePlaybackMode
                )

                MusicAppBottomChrome(
                    bottomChromeState = bottomChromeState,
                    bottomInset = bottomInset,
                    navController = navController,
                    tabs = tabs,
                    darkTheme = darkTheme,
                    artworkRotationController = artworkRotationController,
                    playerArtworkStyle = playerArtworkStyle,
                    isPlayingState = isPlayingState,
                    onOpenPlayer = ::navigateToPlayerSong,
                    onPlayPause = ::togglePlayback,
                    onNext = ::playNextSong
                )

                TopHintOverlay(
                    message = modeHintText,
                    darkTheme = darkTheme,
                    modifier = Modifier
                        .align(androidx.compose.ui.Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = if (isPlayerRoute) 14.dp else 10.dp, start = 20.dp, end = 20.dp)
                )
            }

            MusicAppModalHost(
                favoritePickerState = favoritePickerState,
                batchPlaylistActionState = batchPlaylistActionState,
                playlists = playlists,
                hiddenPlaylistIds = hiddenPlaylistIds,
                darkTheme = darkTheme,
                appUpdateState = appUpdateState,
                cacheClearConfirmTarget = cacheClearConfirmTarget,
                logoutConfirmVisible = logoutConfirmVisible,
                syncFavoritesConfirmVisible = syncFavoritesConfirmVisible,
                onDismissAppUpdateDialog = ::dismissAppUpdateDialog,
                onConfirmAppUpdate = ::confirmAppUpdate,
                onExitForForceUpdate = { activity?.finishAffinity() },
                onDismissFavoritePicker = { favoritePickerState = null },
                onToggleFavoritePlaylist = ::toggleFavoritePlaylist,
                onDismissBatchAction = { batchPlaylistActionState = null },
                onSelectBatchPlaylist = ::executeBatchPlaylistAction,
                onDismissClearCache = { cacheClearConfirmTarget = null },
                onConfirmClearArtworkCache = ::clearArtworkCache,
                onConfirmClearMediaCache = ::clearMediaCache,
                onDismissLogoutConfirm = { logoutConfirmVisible = false },
                onConfirmLogout = {
                    logoutConfirmVisible = false
                    logout()
                },
                onDismissSyncFavoritesConfirm = { syncFavoritesConfirmVisible = false },
                onConfirmSyncFavorites = {
                    syncFavoritesConfirmVisible = false
                    syncFavoritePlaylists()
                }
            )
        }
        }
    }
}
