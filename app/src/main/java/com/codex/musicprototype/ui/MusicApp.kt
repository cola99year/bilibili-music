package com.codex.musicprototype

import android.content.Context
import android.content.Intent
import android.media.AudioFocusRequest
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.webkit.CookieManager
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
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
import androidx.core.content.ContextCompat
import com.codex.musicprototype.ui.theme.MusicPrototypeTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MusicApp() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("bili_session_cache", Context.MODE_PRIVATE) }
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
    val playlists = remember { mutableStateListOf<Playlist>() }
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
    var playbackMode by rememberSaveable { mutableStateOf(PlaybackMode.SEQUENCE) }
    var isPlaying by rememberSaveable { mutableStateOf(false) }
    var progress by rememberSaveable { mutableFloatStateOf(0f) }
    var loginState by remember { mutableStateOf(LoginUiState()) }
    var playbackState by remember { mutableStateOf(PlaybackUiState()) }
    var searchState by remember { mutableStateOf(SearchUiState()) }
    var favoritePickerState by remember { mutableStateOf<FavoritePickerState?>(null) }
    var currentSongSnapshot by remember { mutableStateOf<Song?>(null) }
    var playbackQueue by remember { mutableStateOf<List<Song>>(emptyList()) }
    var queuedNextSong by remember { mutableStateOf<Song?>(null) }
    var modeHintText by remember { mutableStateOf<String?>(null) }
    var modeHintVersion by remember { mutableIntStateOf(0) }
    var logoutConfirmVisible by remember { mutableStateOf(false) }
    var syncFavoritesConfirmVisible by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var isResolvedPlayerPrepared by remember { mutableStateOf(false) }
    var shouldResumeAfterFocusLoss by remember { mutableStateOf(false) }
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
    val focusChangeListener = remember {
        AudioManager.OnAudioFocusChangeListener { focusChange ->
            when (focusChange) {
                AudioManager.AUDIOFOCUS_LOSS,
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                    if (isPlaying) {
                        shouldResumeAfterFocusLoss = true
                        runCatching { mediaPlayer.pause() }
                        isPlaying = false
                    }
                }

                AudioManager.AUDIOFOCUS_GAIN -> {
                    if (shouldResumeAfterFocusLoss && !allowAudioMixing) {
                        shouldResumeAfterFocusLoss = false
                        runCatching {
                            if (isResolvedPlayerPrepared) {
                                mediaPlayer.start()
                            }
                            isPlaying = true
                        }
                    }
                }
            }
        }
    }

    fun replacePlaylist(playlist: Playlist) {
        val playlistIndex = playlists.indexOfFirst { it.id == playlist.id }
        if (playlistIndex >= 0) {
            playlists[playlistIndex] = playlist
        } else {
            playlists.add(playlist)
        }
    }

    fun replaceImportedPlaylists(importedPlaylists: List<Playlist>) {
        playlists.removeAll { true }
        playlists.addAll(importedPlaylists)
    }

    fun refreshImportedPlaylists(importedPlaylists: List<Playlist>) {
        val localOnlyPlaylists = playlists.filter { it.remoteMediaId == null }
        playlists.removeAll { true }
        playlists.addAll(importedPlaylists + localOnlyPlaylists)
    }

    fun persistHiddenPlaylists() {
        preferences.edit()
            .putStringSet("hidden_playlist_ids", hiddenPlaylistIds.map { it.toString() }.toSet())
            .apply()
    }

    fun updateThemeMode(mode: ThemeMode) {
        themeMode = mode
        preferences.edit().putString("theme_mode", mode.name).apply()
    }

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

    fun abandonPlaybackAudioFocus() {
        if (allowAudioMixing) return
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            audioFocusRequest?.let(audioManager::abandonAudioFocusRequest)
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(focusChangeListener)
        }
    }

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

    fun showMessage(message: String) {
        playbackState = PlaybackUiState(message = message)
        modeHintText = message
        modeHintVersion += 1
    }

    val allPlayableSongs = remember(searchState.results, playlists.toList()) {
        (searchState.results + playlists.flatMap { it.songs }).distinctBy { it.stableKey }
    }
    val activeQueue = playbackQueue.takeIf { it.isNotEmpty() } ?: allPlayableSongs
    val currentSong = allPlayableSongs.firstOrNull { it.id == currentSongId }
        ?: currentSongSnapshot?.takeIf { it.id == currentSongId }
    val activePlayerSong = currentSong ?: currentSongSnapshot
    val latestActivePlayerSong by rememberUpdatedState(activePlayerSong)
    val latestIsPlaying by rememberUpdatedState(isPlaying)
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isPlayerRoute = currentRoute == RootScreen.Player.route
    val tabs = remember { appTabs() }

    fun navigateToPlayerSong(song: Song) {
        val hasPlayerEntry = navController.currentBackStack.value.any { entry ->
            entry.destination.route == RootScreen.Player.route
        }
        if (hasPlayerEntry) {
            currentSongId = song.id
            currentSongSnapshot = song
        } else {
            navController.navigate(RootScreen.Player.create(song.id)) {
                launchSingleTop = true
                restoreState = false
            }
        }
    }

    fun resolveCurrentSourcePlaylist(song: Song): Playlist? {
        val sourcePlaylist = playlists.firstOrNull { it.id == currentSourcePlaylistId }
        return sourcePlaylist?.takeIf { playlist ->
            playlist.remoteMediaId != null && playlist.songs.any { it.isSameMedia(song) }
        }
    }

    fun syncPlaybackQueueWithPlaylist(playlistId: Int) {
        val playlist = playlists.firstOrNull { it.id == playlistId }
        if (playlist != null) {
            playbackQueue = playlist.songs.distinctBy { it.stableKey }
        }
    }

    fun syncPlaybackQueueWithSearchResults() {
        playbackQueue = searchState.results.distinctBy { it.stableKey }
    }

    fun enqueueAsNext(song: Song, preferredPlaylistId: Int? = null) {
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
            playbackQueue = listOf(song)
            queuedNextSong = song
            return
        }

        val mutableQueue = baseQueue.toMutableList()
        mutableQueue.removeAll { it.isSameMedia(song) }
        val currentIndex = mutableQueue.indexOfFirst { queued ->
            currentSongSnapshot?.let { queued.isSameMedia(it) } == true
        }
        val insertIndex = if (currentIndex >= 0) currentIndex + 1 else 1.coerceAtMost(mutableQueue.size)
        mutableQueue.add(insertIndex.coerceAtMost(mutableQueue.size), song)
        playbackQueue = mutableQueue
        queuedNextSong = song
    }

    fun startMockPlayback(song: Song) {
        if (!requestPlaybackAudioFocus()) {
            playbackState = PlaybackUiState(message = "当前无法获取音频焦点")
            return
        }
        mediaPlayer.reset()
        isResolvedPlayerPrepared = false
        currentSongId = song.id
        currentSongSnapshot = song
        progress = 0f
        isPlaying = true
        playbackState = PlaybackUiState()
    }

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
        }
    }

    fun seekMock(song: Song, value: Float) {
        progress = value.coerceIn(0f, 1f)
        if (progress >= 1f) {
            isPlaying = false
        }
    }

    fun startResolvedPlayback(song: Song) {
        currentSongId = song.id
        currentSongSnapshot = song
        progress = 0f
        isPlaying = false
        isResolvedPlayerPrepared = false
        playbackState = PlaybackUiState(message = "正在解析 B 站高音质音频…", isBuffering = true)
        if (!requestPlaybackAudioFocus()) {
            playbackState = PlaybackUiState(message = "当前无法获取音频焦点")
            return
        }
        scope.launch {
            runCatching {
                val streamInfo = song.streamInfo ?: error("当前歌曲没有可用音源")
                val source = BiliIntegration.resolvePlayableSource(streamInfo)
                mediaPlayer.reset()
                mediaPlayer.setOnPreparedListener(null)
                mediaPlayer.setOnCompletionListener(null)
                mediaPlayer.setOnErrorListener(null)
                mediaPlayer.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                mediaPlayer.setDataSource(
                    context,
                    android.net.Uri.parse(source.audioUrl),
                    mapOf(
                        "Referer" to source.referer,
                        "User-Agent" to "Mozilla/5.0"
                    )
                )
                mediaPlayer.setOnPreparedListener { player ->
                    isResolvedPlayerPrepared = true
                    player.start()
                    isPlaying = true
                    playbackState = PlaybackUiState(
                        message = source.qualityLabel?.let { "正在播放 $it 音质" }
                    )
                    if (activeQueue.size > 1) {
                        val currentIndex = activeQueue.indexOfFirst { it.isSameMedia(song) }.coerceAtLeast(0)
                        val nextCandidate = activeQueue[(currentIndex + 1) % activeQueue.size]
                        nextCandidate.streamInfo?.let { nextStream ->
                            scope.launch { BiliIntegration.warmPlayableSource(nextStream) }
                        }
                    }
                }
                mediaPlayer.setOnErrorListener { _, _, _ ->
                    isResolvedPlayerPrepared = false
                    isPlaying = false
                    abandonPlaybackAudioFocus()
                    playbackState = PlaybackUiState(message = "播放失败，请重试")
                    true
                }
                mediaPlayer.setOnCompletionListener {
                    handlePlaybackCompletion?.invoke()
                }
                mediaPlayer.prepareAsync()
            }.onFailure {
                isResolvedPlayerPrepared = false
                isPlaying = false
                progress = 0f
                abandonPlaybackAudioFocus()
                playbackState = PlaybackUiState(message = it.message ?: "音频解析失败")
            }
        }
    }

    fun playSong(song: Song, sourcePlaylistId: Int? = null) {
        currentSongSnapshot = song
        if (queuedNextSong?.isSameMedia(song) == true) {
            queuedNextSong = null
        }
        if (sourcePlaylistId != null) {
            currentSourcePlaylistId = sourcePlaylistId
            if (sourcePlaylistId != 0) {
                syncPlaybackQueueWithPlaylist(sourcePlaylistId)
            } else {
                syncPlaybackQueueWithSearchResults()
            }
        }
        if (song.streamInfo != null) startResolvedPlayback(song) else startMockPlayback(song)
    }

    fun togglePlayback(song: Song) {
        if (song.streamInfo != null) {
            if (currentSongId != song.id) {
                startResolvedPlayback(song)
            } else if (playbackState.isBuffering) {
                playbackState = playbackState.copy(message = "音频正在缓冲，请稍候…")
            } else if (mediaPlayer.isPlaying) {
                mediaPlayer.pause()
                isPlaying = false
                shouldResumeAfterFocusLoss = false
                abandonPlaybackAudioFocus()
            } else if (isResolvedPlayerPrepared) {
                if (!requestPlaybackAudioFocus()) {
                    playbackState = PlaybackUiState(message = "当前无法获取音频焦点")
                    return
                }
                runCatching {
                    mediaPlayer.start()
                    isPlaying = true
                }.onFailure {
                    isResolvedPlayerPrepared = false
                    startResolvedPlayback(song)
                }
            } else {
                startResolvedPlayback(song)
            }
        } else {
            toggleMockPlayback(song)
        }
    }

    fun seekSong(song: Song, value: Float) {
        if (song.streamInfo != null) {
            runCatching {
                val duration = mediaPlayer.duration
                if (duration > 0) {
                    val target = (duration * value.coerceIn(0f, 1f)).toInt()
                    mediaPlayer.seekTo(target)
                    progress = value.coerceIn(0f, 1f)
                }
            }
        } else {
            seekMock(song, value)
        }
    }

    fun nextSong(from: Song): Song {
        queuedNextSong?.let { queued ->
            if (!queued.isSameMedia(from)) {
                return queued
            }
            queuedNextSong = null
        }
        if (activeQueue.isEmpty()) {
            return from
        }
        return when (playbackMode) {
            PlaybackMode.SINGLE_LOOP -> from
            PlaybackMode.SHUFFLE -> {
                if (activeQueue.size <= 1) {
                    from
                } else {
                    val candidates = activeQueue.filterNot { it.isSameMedia(from) }
                    candidates.randomOrNull() ?: from
                }
            }
            PlaybackMode.SEQUENCE -> {
                activeQueue[(activeQueue.indexOfFirst { it.isSameMedia(from) }.coerceAtLeast(0) + 1) % activeQueue.size]
            }
        }
    }

    fun previousSong(from: Song): Song {
        if (activeQueue.isEmpty()) return from
        if (playbackMode == PlaybackMode.SINGLE_LOOP) return from
        if (playbackMode == PlaybackMode.SHUFFLE) {
            if (activeQueue.size <= 1) return from
            val candidates = activeQueue.filterNot { it.isSameMedia(from) }
            return candidates.randomOrNull() ?: from
        }
        val currentIndex = activeQueue.indexOfFirst { it.isSameMedia(from) }.coerceAtLeast(0)
        return activeQueue[(currentIndex - 1).floorMod(activeQueue.size)]
    }

    handlePlaybackCompletion = {
        val current = currentSongSnapshot
        if (current == null) {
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
                    if (isPlayerRoute) navigateToPlayerSong(current)
                }
                PlaybackMode.SEQUENCE,
                PlaybackMode.SHUFFLE -> {
                    val next = nextSong(current)
                    playSong(next)
                    if (isPlayerRoute) navigateToPlayerSong(next)
                }
            }
        }
    }

    val latestTogglePlayback by rememberUpdatedState({ song: Song -> togglePlayback(song) })
    val latestPlaySong by rememberUpdatedState({ song: Song -> playSong(song) })
    val latestNextSong by rememberUpdatedState({ song: Song -> nextSong(song) })
    val latestPreviousSong by rememberUpdatedState({ song: Song -> previousSong(song) })

    fun cyclePlaybackMode() {
        playbackMode = when (playbackMode) {
            PlaybackMode.SEQUENCE -> PlaybackMode.SHUFFLE
            PlaybackMode.SHUFFLE -> PlaybackMode.SINGLE_LOOP
            PlaybackMode.SINGLE_LOOP -> PlaybackMode.SEQUENCE
        }
        modeHintText = when (playbackMode) {
            PlaybackMode.SEQUENCE -> "已切换为顺序播放"
            PlaybackMode.SHUFFLE -> "已切换为随机播放"
            PlaybackMode.SINGLE_LOOP -> "已切换为单曲循环"
        }
        modeHintVersion += 1
    }

    LaunchedEffect(modeHintVersion) {
        if (modeHintVersion == 0 || modeHintText.isNullOrBlank()) return@LaunchedEffect
        val currentVersion = modeHintVersion
        delay(1200)
        if (modeHintVersion == currentVersion) {
            modeHintText = null
        }
    }

    fun openFavoritePicker(song: Song) {
        val targetPlaylists = playlists.filter { it.remoteMediaId != null }
        if (targetPlaylists.isEmpty()) {
            playbackState = PlaybackUiState(message = "请先登录并同步 B 站收藏夹")
        } else {
            favoritePickerState = FavoritePickerState(song)
        }
    }

    fun isSongCollected(song: Song): Boolean {
        return playlists.any { playlist ->
            playlist.remoteMediaId != null && playlist.songs.any { it.isSameMedia(song) }
        }
    }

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


    fun startWebLogin() {
        loginState = loginState.copy(
            qrPayload = null,
            webLoginUrl = BiliIntegration.webLoginUrl(),
            statusText = "请在页面中完成 B 站网页登录授权"
        )
    }

    fun syncSessionFromWebCookies() {
        scope.launch {
            val cookieHeader = CookieManager.getInstance().getCookie("https://bilibili.com")
                ?: CookieManager.getInstance().getCookie("https://www.bilibili.com")
                ?: CookieManager.getInstance().getCookie("https://passport.bilibili.com")
            val session = BiliIntegration.sessionFromCookieHeader(cookieHeader)
            if (session == null) {
                loginState = loginState.copy(statusText = "暂未检测到网页登录完成，请登录后再试")
                return@launch
            }
            runCatching {
                BiliIntegration.restoreSession(session)
                val user = BiliIntegration.getCurrentUserProfile()
                val importedPlaylists = BiliIntegration.importFavoritePlaylists(user.mid)
                replaceImportedPlaylists(importedPlaylists)
                preferences.edit()
                    .putString("sess_data", session.sessData)
                    .putString("bili_jct", session.biliJct)
                    .putString("dede_user_id", session.dedeUserId)
                    .putString("dede_user_id_ckmd5", session.dedeUserIdCkMd5)
                    .apply()
                loginState = loginState.copy(
                    userName = user.name,
                    avatarUrl = user.avatarUrl,
                    webLoginUrl = null,
                    statusText = if (importedPlaylists.isEmpty()) {
                        "已登录 ${user.name}，但暂未同步到可用收藏夹"
                    } else {
                        "已登录 ${user.name}，已同步 ${importedPlaylists.size} 个 B 站收藏夹"
                    }
                )
            }.onFailure { error ->
                loginState = loginState.copy(statusText = error.message ?: "网页登录同步失败")
            }
        }
    }

    fun closeWebLogin() {
        loginState = loginState.copy(webLoginUrl = null)
    }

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
            runCatching {
                BiliIntegration.searchSongs(normalizedKeyword, page = 1)
            }.onSuccess { pageResult ->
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

    fun loadMoreSearchSongs() {
        val keyword = searchState.lastSearchedKeyword.trim()
        if (keyword.isBlank() || searchState.isLoading || searchState.isLoadingMore || !searchState.hasMore) return
        val nextPage = (searchState.currentPage + 1).coerceAtLeast(2)
        scope.launch {
            searchState = searchState.copy(isLoadingMore = true)
            runCatching {
                BiliIntegration.searchSongs(keyword, page = nextPage)
            }.onSuccess { pageResult ->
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

    fun logout() {
        preferences.edit()
            .remove("sess_data")
            .remove("bili_jct")
            .remove("dede_user_id")
            .remove("dede_user_id_ckmd5")
            .apply()
        CookieManager.getInstance().removeAllCookies(null)
        CookieManager.getInstance().flush()
        playlists.clear()
        playbackQueue = emptyList()
        currentSourcePlaylistId = 0
        loginState = LoginUiState(statusText = "已退出登录")
        showMessage("已退出登录")
    }

    fun syncFavoritePlaylists() {
        val userName = loginState.userName
        if (userName.isNullOrBlank()) {
            showMessage("请先登录后再同步收藏夹")
            return
        }
        scope.launch {
            loginState = loginState.copy(isBusy = true, statusText = "正在同步最新收藏夹…")
            runCatching {
                val user = BiliIntegration.getCurrentUserProfile()
                val importedPlaylists = BiliIntegration.importFavoritePlaylists(user.mid)
                user to importedPlaylists
            }.onSuccess { (user, importedPlaylists) ->
                refreshImportedPlaylists(importedPlaylists)
                persistHiddenPlaylists()
                loginState = loginState.copy(
                    userName = user.name,
                    avatarUrl = user.avatarUrl,
                    isBusy = false,
                    statusText = if (importedPlaylists.isEmpty()) {
                        "已同步最新收藏夹，但当前没有可用收藏夹"
                    } else {
                        "已同步最新收藏夹，共 ${importedPlaylists.size} 个"
                    }
                )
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

    LaunchedEffect(mediaPlayer, currentSongId, isPlaying) {
        while (true) {
            delay(500)
            if (mediaPlayer.isPlaying) {
                val duration = mediaPlayer.duration.takeIf { it > 0 } ?: continue
                progress = (mediaPlayer.currentPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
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
        val savedSessData = preferences.getString("sess_data", null)
        if (!savedSessData.isNullOrBlank()) {
            runCatching {
                BiliIntegration.restoreSession(
                    BiliSession(
                        sessData = savedSessData,
                        biliJct = preferences.getString("bili_jct", null),
                        dedeUserId = preferences.getString("dede_user_id", null),
                        dedeUserIdCkMd5 = preferences.getString("dede_user_id_ckmd5", null)
                    )
                )
                val user = BiliIntegration.getCurrentUserProfile()
                val importedPlaylists = BiliIntegration.importFavoritePlaylists(user.mid)
                replaceImportedPlaylists(importedPlaylists)
                loginState = loginState.copy(
                    userName = user.name,
                    avatarUrl = user.avatarUrl,
                    statusText = if (importedPlaylists.isEmpty()) {
                        "已恢复登录 ${user.name}，但暂未同步到可用收藏夹"
                    } else {
                        "已恢复登录 ${user.name}，已同步 ${importedPlaylists.size} 个 B 站收藏夹"
                    }
                )
            }.onFailure {
                preferences.edit().clear().apply()
                loginState = loginState.copy(
                    userName = null,
                    avatarUrl = null,
                    statusText = "登录态已失效，请重新扫码登录"
                )
            }
        }
    }

    LaunchedEffect(playlists.toList(), currentSourcePlaylistId) {
        if (currentSourcePlaylistId != 0) {
            syncPlaybackQueueWithPlaylist(currentSourcePlaylistId)
        }
    }

    LaunchedEffect(searchState.results, currentSourcePlaylistId) {
        if (currentSourcePlaylistId == 0 && searchState.results.isNotEmpty()) {
            playbackQueue = searchState.results.distinctBy { it.stableKey }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            context.stopService(Intent(context, PlaybackControlService::class.java))
            abandonPlaybackAudioFocus()
            mediaPlayer.release()
        }
    }

    LaunchedEffect(Unit) {
        PlaybackControlBridge.commands.collect { command ->
            val song = latestActivePlayerSong ?: return@collect
            when (command) {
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
                    val previous = latestPreviousSong(song)
                    latestPlaySong(previous)
                }
            }
        }
    }

    LaunchedEffect(activePlayerSong?.id, isPlaying, progress) {
        val song = activePlayerSong
        if (song == null) {
            context.stopService(Intent(context, PlaybackControlService::class.java))
        } else {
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
                        (song.durationSeconds * 1000L * progress.coerceIn(0f, 1f)).toLong()
                    )
                }
            )
        }
    }

    MusicPrototypeTheme(themeMode = themeMode) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    val hideTabs = isPlayerRoute ||
                        currentRoute?.startsWith("playlist/") == true ||
                        currentRoute?.startsWith("settings") == true
                    Column {
                        AnimatedVisibility(
                            visible = !isPlayerRoute &&
                                currentRoute?.startsWith("settings") != true &&
                                currentSong != null
                        ) {
                            currentSong?.let { song ->
                                MiniPlayer(
                                    song = song,
                                    isPlaying = isPlaying,
                                    darkTheme = darkTheme,
                                    onOpenPlayer = { navigateToPlayerSong(song) },
                                    onPlayPause = { togglePlayback(song) },
                                    onNext = { playSong(nextSong(song)) }
                                )
                            }
                        }
                        if (!hideTabs) {
                            BottomTabs(
                                navController = navController,
                                tabs = tabs,
                                darkTheme = darkTheme
                            )
                        }
                    }
                }
            ) { padding ->
                Box(modifier = Modifier.fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = RootScreen.My.route,
                        modifier = Modifier
                            .fillMaxSize()
                            .let { if (isPlayerRoute) it else it.padding(padding) }
                    ) {
                        composable(
                            RootScreen.Search.route,
                            enterTransition = {
                                slideInHorizontally(
                                    initialOffsetX = { -it },
                                    animationSpec = tween(240)
                                )
                            },
                            exitTransition = {
                                slideOutHorizontally(
                                    targetOffsetX = { -it },
                                    animationSpec = tween(240)
                                )
                            },
                            popEnterTransition = {
                                slideInHorizontally(
                                    initialOffsetX = { -it },
                                    animationSpec = tween(240)
                                )
                            },
                            popExitTransition = {
                                slideOutHorizontally(
                                    targetOffsetX = { -it },
                                    animationSpec = tween(240)
                                )
                            }
                        ) {
                        SearchPage(
                            searchState = searchState,
                            favorites = searchState.results.filter(::isSongCollected).map { it.stableKey }.toSet(),
                            darkTheme = darkTheme,
                            onKeywordChange = { keyword ->
                                searchState = searchState.copy(keyword = keyword)
                            },
                            onSearch = {
                                searchSongs(searchState.keyword)
                            },
                            onLoadMore = { loadMoreSearchSongs() },
                            onToggleFavorite = { id ->
                                allPlayableSongs.firstOrNull { it.id == id }?.let(::openFavoritePicker)
                            },
                            onPlaySong = { song ->
                                playSong(
                                    song,
                                    sourcePlaylistId = if (playbackQueue.isNotEmpty() && currentSourcePlaylistId != 0) {
                                        null
                                    } else {
                                        0
                                    }
                                )
                                playbackState = PlaybackUiState(message = "正在播放 ${song.title}")
                            }
                        )
                    }
                        composable(
                            RootScreen.My.route,
                            enterTransition = {
                                slideInHorizontally(
                                    initialOffsetX = { it },
                                    animationSpec = tween(240)
                                )
                            },
                            exitTransition = {
                                slideOutHorizontally(
                                    targetOffsetX = { it },
                                    animationSpec = tween(240)
                                )
                            },
                            popEnterTransition = {
                                if (initialState.destination.route == RootScreen.Search.route) {
                                    slideInHorizontally(
                                        initialOffsetX = { it },
                                        animationSpec = tween(240)
                                    )
                                } else {
                                    null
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
                                onStartQrLogin = {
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
                                                    val user = BiliIntegration.finalizeLogin(poll.confirmUrl)
                                                    val importedPlaylists = BiliIntegration.importFavoritePlaylists(user.mid)
                                                    replaceImportedPlaylists(importedPlaylists)
                                                    BiliIntegration.exportSession()?.let { session ->
                                                        preferences.edit()
                                                            .putString("sess_data", session.sessData)
                                                            .putString("bili_jct", session.biliJct)
                                                            .putString("dede_user_id", session.dedeUserId)
                                                            .putString("dede_user_id_ckmd5", session.dedeUserIdCkMd5)
                                                            .apply()
                                                    }
                                                    loginState = loginState.copy(
                                                        userName = user.name,
                                                        avatarUrl = user.avatarUrl,
                                                        qrPayload = null,
                                                        isBusy = false,
                                                        statusText = if (importedPlaylists.isEmpty()) {
                                                            "已登录 ${user.name}，但暂未同步到可用收藏夹"
                                                        } else {
                                                            "已登录 ${user.name}，已同步 ${importedPlaylists.size} 个 B 站收藏夹"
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
                            },
                                onStartWebLogin = {
                                    startWebLogin()
                                },
                                onSyncWebLogin = {
                                    syncSessionFromWebCookies()
                                },
                                onCloseWebLogin = {
                                    closeWebLogin()
                                },
                                onSyncFavorites = {
                                    syncFavoritesConfirmVisible = true
                                },
                                onOpenSettings = {
                                    navController.navigate(RootScreen.Settings.route)
                                },
                                onLogout = {
                                    logoutConfirmVisible = true
                                },
                                onHidePlaylist = { playlistId ->
                                    if (!hiddenPlaylistIds.contains(playlistId)) {
                                        hiddenPlaylistIds.add(playlistId)
                                        persistHiddenPlaylists()
                                        showMessage("已隐藏收藏夹")
                                    }
                                },
                                onOpenPlaylist = { playlistId ->
                                    navController.navigate(RootScreen.PlaylistDetail.create(playlistId))
                                }
                            )
                        }
                    composable(
                        RootScreen.Settings.route,
                        enterTransition = {
                            slideInHorizontally(
                                initialOffsetX = { it },
                                animationSpec = tween(240)
                            )
                        },
                        exitTransition = {
                            slideOutHorizontally(
                                targetOffsetX = { -it / 5 },
                                animationSpec = tween(220)
                            )
                        },
                        popEnterTransition = {
                            slideInHorizontally(
                                initialOffsetX = { -it / 5 },
                                animationSpec = tween(220)
                            )
                        },
                        popExitTransition = {
                            slideOutHorizontally(
                                targetOffsetX = { it },
                                animationSpec = tween(240)
                            )
                        }
                    ) {
                        SettingsPage(
                            darkTheme = darkTheme,
                            allowAudioMixing = allowAudioMixing,
                            onBack = { navController.popBackStack() },
                            onToggleAudioMixing = ::updateAllowAudioMixing,
                            onOpenAppearance = {
                                navController.navigate(RootScreen.SettingsAppearance.route)
                            },
                            onOpenHiddenPlaylists = {
                                navController.navigate(RootScreen.SettingsHiddenPlaylists.route)
                            }
                        )
                    }
                    composable(
                        RootScreen.SettingsAppearance.route,
                        enterTransition = {
                            slideInHorizontally(
                                initialOffsetX = { it },
                                animationSpec = tween(240)
                            )
                        },
                        exitTransition = {
                            slideOutHorizontally(
                                targetOffsetX = { -it / 5 },
                                animationSpec = tween(220)
                            )
                        },
                        popEnterTransition = {
                            slideInHorizontally(
                                initialOffsetX = { -it / 5 },
                                animationSpec = tween(220)
                            )
                        },
                        popExitTransition = {
                            slideOutHorizontally(
                                targetOffsetX = { it },
                                animationSpec = tween(220)
                            )
                        }
                    ) {
                        AppearanceSettingsPage(
                            darkTheme = darkTheme,
                            themeMode = themeMode,
                            onBack = { navController.popBackStack() },
                            onThemeModeChange = ::updateThemeMode
                        )
                    }
                    composable(
                        RootScreen.SettingsHiddenPlaylists.route,
                        enterTransition = {
                            slideInHorizontally(
                                initialOffsetX = { it },
                                animationSpec = tween(240)
                            )
                        },
                        exitTransition = {
                            slideOutHorizontally(
                                targetOffsetX = { -it / 5 },
                                animationSpec = tween(220)
                            )
                        },
                        popEnterTransition = {
                            slideInHorizontally(
                                initialOffsetX = { -it / 5 },
                                animationSpec = tween(220)
                            )
                        },
                        popExitTransition = {
                            slideOutHorizontally(
                                targetOffsetX = { it },
                                animationSpec = tween(220)
                            )
                        }
                    ) {
                        HiddenPlaylistsSettingsPage(
                            darkTheme = darkTheme,
                            playlists = playlists,
                            hiddenPlaylistIds = hiddenPlaylistIds,
                            onBack = { navController.popBackStack() },
                            onTogglePlaylistVisibility = { playlistId ->
                                if (hiddenPlaylistIds.contains(playlistId)) {
                                    hiddenPlaylistIds.remove(playlistId)
                                } else {
                                    hiddenPlaylistIds.add(playlistId)
                                }
                                persistHiddenPlaylists()
                            },
                            onRestoreAllPlaylists = {
                                hiddenPlaylistIds.clear()
                                persistHiddenPlaylists()
                            }
                        )
                    }
                    composable(
                        route = RootScreen.PlaylistDetail.route,
                        arguments = listOf(navArgument("id") { type = NavType.IntType }),
                        enterTransition = {
                            slideInHorizontally(
                                initialOffsetX = { it },
                                animationSpec = tween(260)
                            )
                        },
                        exitTransition = {
                            slideOutHorizontally(
                                targetOffsetX = { -it / 8 },
                                animationSpec = tween(220)
                            )
                        },
                        popEnterTransition = {
                            null
                        },
                        popExitTransition = {
                            slideOutHorizontally(
                                targetOffsetX = { it },
                                animationSpec = tween(260)
                            )
                        }
                    ) { entry ->
                        val playlistId = entry.arguments?.getInt("id") ?: return@composable
                        val playlist = playlists.firstOrNull { it.id == playlistId } ?: return@composable
                        PlaylistDetailPage(
                            playlist = playlist,
                            darkTheme = darkTheme,
                            currentPlayingSong = activePlayerSong,
                            onBack = { navController.popBackStack() },
                            onPlayAll = {
                                syncPlaybackQueueWithPlaylist(playlist.id)
                                playlist.songs.firstOrNull()?.let { firstSong ->
                                    playSong(firstSong, sourcePlaylistId = playlist.id)
                                    navigateToPlayerSong(firstSong)
                                }
                            },
                            onPlaySong = { song ->
                                syncPlaybackQueueWithPlaylist(playlist.id)
                                playSong(song, sourcePlaylistId = playlist.id)
                                navigateToPlayerSong(song)
                            },
                            onPlayNext = { song ->
                                enqueueAsNext(song, preferredPlaylistId = playlist.id)
                                showMessage("已添加到下一首播放")
                            },
                            onBatchRemove = { songs ->
                                scope.launch {
                                    val remotePlaylist = playlists.firstOrNull { it.id == playlist.id && it.remoteMediaId != null }
                                        ?: return@launch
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
                        )
                    }
                        composable(
                            route = RootScreen.Player.route,
                            arguments = listOf(navArgument("id") { type = NavType.IntType }),
                            enterTransition = {
                                slideInVertically(
                                    initialOffsetY = { it },
                                    animationSpec = tween(260)
                                )
                            },
                            exitTransition = {
                                slideOutVertically(
                                    targetOffsetY = { it },
                                    animationSpec = tween(240)
                                )
                            },
                            popEnterTransition = {
                                slideInVertically(
                                    initialOffsetY = { it / 5 },
                                    animationSpec = tween(220)
                                )
                            },
                            popExitTransition = {
                                slideOutVertically(
                                    targetOffsetY = { it },
                                    animationSpec = tween(260)
                                )
                            }
                        ) { entry ->
                            val songId = entry.arguments?.getInt("id") ?: currentSongId
                            val routeSong = allPlayableSongs.firstOrNull { it.id == songId }
                                ?: currentSongSnapshot?.takeIf { it.id == songId }
                            val song = activePlayerSong ?: routeSong ?: return@composable
                            LaunchedEffect(song.id) {
                                currentSongId = song.id
                                currentSongSnapshot = song
                            }
                            PlayerPage(
                                song = song,
                            progress = progress,
                            isPlaying = isPlaying,
                            isFavorite = isSongCollected(song),
                            playbackMode = playbackMode,
                            modeHint = modeHintText,
                            darkTheme = darkTheme,
                            onBack = {
                                currentSongSnapshot = song
                                navController.popBackStack()
                            },
                            onOpenSource = { openSongSource(song) },
                            onToggleFavorite = {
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
                            },
                            onProgressChange = { seekSong(song, it) },
                            onPlayPause = { togglePlayback(song) },
                            onPrev = {
                                val prev = previousSong(song)
                                playSong(prev)
                                navigateToPlayerSong(prev)
                            },
                            onNext = {
                                val next = nextSong(song)
                                playSong(next)
                                navigateToPlayerSong(next)
                            },
                            onTogglePlaybackMode = { cyclePlaybackMode() }
                            )
                        }
                    }

                    if (!isPlayerRoute) {
                        TopHintOverlay(
                            message = modeHintText,
                            darkTheme = darkTheme,
                            modifier = Modifier
                                .statusBarsPadding()
                                .padding(top = 10.dp)
                                .wrapContentSize()
                        )
                    }
                }
            }

            favoritePickerState?.let { picker ->
                FavoritePlaylistDialog(
                    song = picker.song,
                    playlists = playlists.filter { it.remoteMediaId != null },
                    darkTheme = darkTheme,
                    onDismiss = { favoritePickerState = null },
                    onTogglePlaylist = { playlist, isCollected ->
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
                                val message = if (isCollected) {
                                    "已从 ${playlist.name} 移除"
                                } else {
                                    "已收藏到 ${playlist.name}"
                                }
                                showMessage(message)
                            }.onFailure { error ->
                                playbackState = PlaybackUiState(message = error.message ?: "操作失败")
                            }
                        }
                    }
                )
            }

            if (logoutConfirmVisible) {
                AlertDialog(
                    onDismissRequest = { logoutConfirmVisible = false },
                    title = { Text("退出登录") },
                    text = { Text("确定退出当前账号吗？") },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                logoutConfirmVisible = false
                                logout()
                            }
                        ) {
                            Text("退出")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { logoutConfirmVisible = false }) {
                            Text("取消")
                        }
                    }
                )
            }

            if (syncFavoritesConfirmVisible) {
                AlertDialog(
                    onDismissRequest = { syncFavoritesConfirmVisible = false },
                    title = { Text("同步收藏夹") },
                    text = { Text("确定同步最新的哔哩哔哩收藏夹和收藏夹明细吗？已隐藏的收藏夹会继续保持隐藏。") },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                syncFavoritesConfirmVisible = false
                                syncFavoritePlaylists()
                            }
                        ) {
                            Text("同步")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { syncFavoritesConfirmVisible = false }) {
                            Text("取消")
                        }
                    }
                )
            }
        }
    }
}

private fun Int.floorMod(size: Int): Int = ((this % size) + size) % size
