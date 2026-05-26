package com.codex.musicprototype

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.AudioFocusRequest
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.view.WindowManager
import android.webkit.CookieManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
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
import com.codex.musicprototype.ui.theme.MusicPrototypeTheme
import com.codex.musicprototype.ui.theme.Zinc900
import com.codex.musicprototype.ui.theme.Zinc950
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private data class TransitionUnderlay(
    val route: String,
    val playlistId: Int? = null,
    val scrollSnapshot: ListScrollSnapshot = ListScrollSnapshot()
)

private enum class BatchPlaylistAction {
    COPY,
    MOVE
}

private data class BatchPlaylistActionState(
    val sourcePlaylistId: Int,
    val songs: List<Song>,
    val action: BatchPlaylistAction
)

data class ListScrollSnapshot(
    val firstVisibleItemIndex: Int = 0,
    val firstVisibleItemScrollOffset: Int = 0
)

private const val PlaylistCoverCachePreferenceKey = "playlist_cover_cache"
private const val SearchHistoryPreferenceKey = "search_history"
private const val PlaybackSessionSongPreferenceKey = "playback_session_song"
private const val PlaybackSessionQueuePreferenceKey = "playback_session_queue"
private const val PlaybackSessionSourcePreferenceKey = "playback_session_source"
private const val PlaybackSessionProgressPreferenceKey = "playback_session_progress"
private const val PlaybackSessionWasPlayingPreferenceKey = "playback_session_was_playing"

private fun parsePlaylistCoverCache(raw: String?): Map<Int, String> {
    if (raw.isNullOrBlank()) return emptyMap()
    val json = runCatching { JSONObject(raw) }.getOrNull() ?: return emptyMap()
    return buildMap {
        json.keys().forEach { key ->
            key.toIntOrNull()?.let { playlistId ->
                json.optString(key)
                    .takeIf { it.isNotBlank() }
                    ?.let { coverUrl -> put(playlistId, coverUrl) }
            }
        }
    }
}

private fun serializePlaylistCoverCache(cache: Map<Int, String>): String {
    return JSONObject().apply {
        cache.forEach { (playlistId, coverUrl) ->
            put(playlistId.toString(), coverUrl)
        }
    }.toString()
}

private fun Song.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("title", title)
    put("artist", artist)
    put("album", album)
    put("durationSeconds", durationSeconds)
    put("coverUrl", coverUrl)
    put("sourceUrl", sourceUrl)
    streamInfo?.let { info ->
        put(
            "streamInfo",
            JSONObject().apply {
                put("bvid", info.bvid)
                put("cid", info.cid)
            }
        )
    }
}

private fun parseSong(raw: JSONObject?): Song? {
    if (raw == null) return null
    val id = raw.optInt("id", 0)
    val title = raw.optString("title")
    if (id == 0 || title.isBlank()) return null
    val streamInfoJson = raw.optJSONObject("streamInfo")
    return Song(
        id = id,
        title = title,
        artist = raw.optString("artist"),
        album = raw.optString("album"),
        durationSeconds = raw.optInt("durationSeconds", 0).coerceAtLeast(0),
        streamInfo = streamInfoJson?.optString("bvid")
            ?.takeIf { it.isNotBlank() }
            ?.let { bvid ->
                BiliStreamInfo(
                    bvid = bvid,
                    cid = streamInfoJson.optLong("cid").takeIf { it > 0 }
                )
            },
        coverUrl = raw.optString("coverUrl").takeIf { it.isNotBlank() },
        sourceUrl = raw.optString("sourceUrl").takeIf { it.isNotBlank() }
    )
}

private fun serializeSongs(songs: List<Song>): String = JSONArray().apply {
    songs.forEach { put(it.toJson()) }
}.toString()

private fun parseSongs(raw: String?): List<Song> {
    if (raw.isNullOrBlank()) return emptyList()
    val array = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
    return buildList {
        for (index in 0 until array.length()) {
            parseSong(array.optJSONObject(index))?.let(::add)
        }
    }
}

private fun serializeStringList(values: List<String>): String = JSONArray().apply {
    values.forEach(::put)
}.toString()

private fun parseStringList(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return emptyList()
    val array = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
    return buildList {
        for (index in 0 until array.length()) {
            array.optString(index)
                .takeIf { it.isNotBlank() }
                ?.let(::add)
        }
    }
}

private class BottomChromeState(
    initialIsPlayerRoute: Boolean,
    initialBottomChromeVisible: Boolean,
    initialTabsVisible: Boolean,
    initialMiniPlayerVisible: Boolean,
    initialSong: Song?
) {
    var ready by mutableStateOf(!initialIsPlayerRoute && initialBottomChromeVisible)
        private set
    var displayed by mutableStateOf(initialBottomChromeVisible)
        private set
    var displayedTabsVisible by mutableStateOf(initialTabsVisible)
        private set
    var displayedMiniPlayerVisible by mutableStateOf(initialMiniPlayerVisible)
        private set
    var displayedMiniPlayerSong by mutableStateOf(initialSong)
        private set
    var heightPx by mutableIntStateOf(0)
    val offsetPx = Animatable(0f)
    val alpha = Animatable(1f)
    private var previousIsPlayerRoute by mutableStateOf(initialIsPlayerRoute)

    suspend fun syncVisibility(
        isPlayerRoute: Boolean,
        bottomChromeVisible: Boolean,
        tabsVisible: Boolean,
        miniPlayerVisible: Boolean,
        currentSong: Song?,
        shouldDelayHide: Boolean,
        hiddenOffsetPx: Float,
        revealDelayMs: Long,
        revealDurationMs: Int
    ) {
        if (!bottomChromeVisible) {
            if (shouldDelayHide && displayed) {
                alpha.stop()
                alpha.snapTo(1f)
                alpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 180)
                )
                displayed = false
                displayedTabsVisible = false
                displayedMiniPlayerVisible = false
                displayedMiniPlayerSong = null
                alpha.snapTo(1f)
            } else {
                displayed = false
                displayedTabsVisible = false
                displayedMiniPlayerVisible = false
                displayedMiniPlayerSong = null
            }
            ready = false
        } else if (previousIsPlayerRoute) {
            displayed = true
            displayedTabsVisible = tabsVisible
            displayedMiniPlayerVisible = miniPlayerVisible
            displayedMiniPlayerSong = currentSong
            alpha.snapTo(1f)
            offsetPx.stop()
            offsetPx.snapTo(
                heightPx.takeIf { it > 0 }?.toFloat()?.plus(hiddenOffsetPx * 0.12f)
                    ?: hiddenOffsetPx
            )
            delay(revealDelayMs)
            ready = true
            offsetPx.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = revealDurationMs)
            )
        } else {
            displayed = true
            displayedTabsVisible = tabsVisible
            displayedMiniPlayerVisible = miniPlayerVisible
            displayedMiniPlayerSong = currentSong
            alpha.snapTo(1f)
            ready = true
            offsetPx.snapTo(0f)
        }
        previousIsPlayerRoute = isPlayerRoute
    }

    fun syncDisplayedContent(
        isPlayerRoute: Boolean,
        tabsVisible: Boolean,
        miniPlayerVisible: Boolean,
        currentSong: Song?
    ) {
        if (isPlayerRoute || !displayed) return
        displayedTabsVisible = tabsVisible
        displayedMiniPlayerVisible = miniPlayerVisible
        displayedMiniPlayerSong = currentSong
    }

    suspend fun prepareForOverlayOpen(shouldAnimate: Boolean) {
        if (!shouldAnimate) return
        ready = false
        runCatching {
            offsetPx.stop()
            offsetPx.snapTo(offsetPx.value.coerceAtLeast(0f))
            offsetPx.animateTo(
                targetValue = 48f,
                animationSpec = tween(
                    durationMillis = 52,
                    easing = LinearEasing
                )
            )
        }
    }
}

@Composable
private fun rememberBottomChromeState(
    isPlayerRoute: Boolean,
    bottomChromeVisible: Boolean,
    tabsVisible: Boolean,
    miniPlayerVisible: Boolean,
    currentSong: Song?
): BottomChromeState = remember {
    BottomChromeState(
        initialIsPlayerRoute = isPlayerRoute,
        initialBottomChromeVisible = bottomChromeVisible,
        initialTabsVisible = tabsVisible,
        initialMiniPlayerVisible = miniPlayerVisible,
        initialSong = currentSong
    )
}

@Composable
fun MusicApp(
    activity: Activity? = null
) {
    val navController = rememberNavController()
    val context = LocalContext.current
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
    var playerArtworkStyle by rememberSaveable {
        mutableStateOf(
            PlayerArtworkStyle.fromStored(
                preferences.getString("player_artwork_style", PlayerArtworkStyle.ROUNDED_SQUARE.name)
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
            CacheSettingsUiState(selectedLimit = artworkCacheLimit)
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
    var playbackMode by rememberSaveable { mutableStateOf(PlaybackMode.SEQUENCE) }
    var isPlaying by rememberSaveable { mutableStateOf(false) }
    var progress by rememberSaveable { mutableFloatStateOf(0f) }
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
    var favoritePickerState by remember { mutableStateOf<FavoritePickerState?>(null) }
    var batchPlaylistActionState by remember { mutableStateOf<BatchPlaylistActionState?>(null) }
    var currentSongSnapshot by remember { mutableStateOf<Song?>(null) }
    var playbackQueue by remember { mutableStateOf<List<Song>>(emptyList()) }
    var playbackHistory by remember { mutableStateOf<List<Song>>(emptyList()) }
    var queuedPrioritySongs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var modeHintText by remember { mutableStateOf<String?>(null) }
    var modeHintVersion by remember { mutableIntStateOf(0) }
    var logoutConfirmVisible by remember { mutableStateOf(false) }
    var syncFavoritesConfirmVisible by remember { mutableStateOf(false) }
    var clearCacheConfirmVisible by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var isResolvedPlayerPrepared by remember { mutableStateOf(false) }
    var shouldResumeAfterFocusLoss by remember { mutableStateOf(false) }
    var resumePositionMs by remember { mutableStateOf<Long?>(null) }
    var playbackRequestToken by remember { mutableIntStateOf(0) }
    var playbackSessionSyncVersion by remember { mutableIntStateOf(0) }
    var playerOpenNonce by remember { mutableIntStateOf(0) }
    var transitionUnderlay by remember { mutableStateOf<TransitionUnderlay?>(null) }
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
                        resumePositionMs = runCatching { mediaPlayer.currentPosition.toLong() }.getOrNull()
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

    fun persistPlaylistOrder() {
        preferences.edit()
            .putString(
                "playlist_order_ids",
                playlistOrderIds.joinToString(",")
            )
            .apply()
    }

    fun applyImportedPlaylistOrder(importedPlaylists: List<Playlist>): List<Playlist> {
        if (playlistOrderIds.isEmpty()) return importedPlaylists
        val importedById = importedPlaylists.associateBy { it.id }
        val ordered = playlistOrderIds.mapNotNull(importedById::get)
        return ordered + importedPlaylists.filterNot { playlist -> playlistOrderIds.contains(playlist.id) }
    }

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

    fun persistHiddenPlaylists() {
        preferences.edit()
            .putStringSet("hidden_playlist_ids", hiddenPlaylistIds.map { it.toString() }.toSet())
            .apply()
    }

    fun updateThemeMode(mode: ThemeMode) {
        themeMode = mode
        preferences.edit().putString("theme_mode", mode.name).apply()
    }

    fun updateKeepPlayerScreenOn(enabled: Boolean) {
        keepPlayerScreenOn = enabled
        preferences.edit().putBoolean("keep_player_screen_on", enabled).apply()
    }

    fun updatePlayerArtworkStyle(style: PlayerArtworkStyle) {
        playerArtworkStyle = style
        preferences.edit().putString("player_artwork_style", style.name).apply()
    }

    fun updateArtworkCacheLimit(limit: ArtworkCacheLimit) {
        artworkCacheLimit = limit
        cacheSettingsState = cacheSettingsState.copy(selectedLimit = limit)
        preferences.edit().putString("artwork_cache_limit", limit.name).apply()
        playbackState = PlaybackUiState(message = "已将封面缓存上限设为 ${limit.label}")
        modeHintText = "已将封面缓存上限设为 ${limit.label}"
        modeHintVersion += 1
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

    fun persistSearchHistory(history: List<String>) {
        searchHistory = history.take(10)
        preferences.edit()
            .putString(SearchHistoryPreferenceKey, serializeStringList(searchHistory))
            .apply()
    }

    fun rememberSearchKeyword(keyword: String) {
        val normalizedKeyword = keyword.trim()
        if (normalizedKeyword.isBlank()) return
        persistSearchHistory(
            listOf(normalizedKeyword) + searchHistory.filterNot {
                it.equals(normalizedKeyword, ignoreCase = true)
            }
        )
    }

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

    fun requestPlaybackSessionSync() {
        playbackSessionSyncVersion += 1
    }

    fun showMessage(message: String) {
        playbackState = PlaybackUiState(message = message)
        modeHintText = message
        modeHintVersion += 1
    }

    val allPlayableSongs = remember(searchState.results, playlists.toList()) {
        (searchState.results + playlists.flatMap { it.songs }).distinctBy { it.stableKey }
    }
    val activeQueue = currentResolvedQueue()
    val currentSong = allPlayableSongs.firstOrNull { it.id == currentSongId }
        ?: currentSongSnapshot?.takeIf { it.id == currentSongId }
    val activePlayerSong = currentSong ?: currentSongSnapshot
    val displayPlayQueue = activeQueue.takeIf { it.isNotEmpty() } ?: listOfNotNull(activePlayerSong)
    var miniPlayerArtworkRotationDegrees by remember { mutableFloatStateOf(0f) }
    val latestActivePlayerSong by rememberUpdatedState(activePlayerSong)
    val latestIsPlaying by rememberUpdatedState(isPlaying)
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val currentPlaylistRouteId = backStackEntry?.arguments?.getInt("id")
    var searchScrollSnapshot by remember { mutableStateOf(ListScrollSnapshot()) }
    var playlistDetailScrollSnapshot by remember { mutableStateOf(ListScrollSnapshot()) }
    fun String?.isPlayerDestination(): Boolean = this?.startsWith("player") == true
    fun String?.isSettingsDestination(): Boolean = this?.startsWith("settings") == true
    fun String?.isPlaylistDestination(): Boolean = this?.startsWith("playlist") == true
    fun String?.shouldKeepUnderlyingScreenStill(): Boolean =
        isPlayerDestination() || isSettingsDestination() || isPlaylistDestination()
    val isPlayerRoute = currentRoute.isPlayerDestination()
    fun currentTransitionUnderlay(): TransitionUnderlay? = when {
        currentRoute == null -> null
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
    val transitionUnderlayVisible = transitionUnderlay != null &&
        (currentRoute.isSettingsDestination() || currentRoute.isPlayerDestination())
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

    LaunchedEffect(activePlayerSong?.stableKey) {
        miniPlayerArtworkRotationDegrees = 0f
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

    LaunchedEffect(activePlayerSong?.stableKey, isPlaying, miniPlayerVisible, isPlayerRoute) {
        if (activePlayerSong == null || !isPlaying || (!miniPlayerVisible && !isPlayerRoute)) return@LaunchedEffect
        var lastFrameNanos = 0L
        while (isActive) {
            withFrameNanos { frameNanos ->
                if (lastFrameNanos != 0L) {
                    val deltaSeconds = (frameNanos - lastFrameNanos) / 1_000_000_000f
                    miniPlayerArtworkRotationDegrees =
                        (miniPlayerArtworkRotationDegrees + deltaSeconds * 12f) % 360f
                }
                lastFrameNanos = frameNanos
            }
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

    fun collapsePlayer() {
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

    BackHandler(enabled = isPlayerRoute) {
        collapsePlayer()
    }

    SideEffect {
        activity?.let { host ->
            host.window.decorView.setBackgroundColor(windowBackgroundColor.toArgb())
            host.window.statusBarColor = android.graphics.Color.TRANSPARENT
            host.window.navigationBarColor = android.graphics.Color.TRANSPARENT
            WindowCompat.getInsetsController(host.window, host.window.decorView).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
            if (keepPlayerScreenOn && isPlayerRoute) {
                host.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                host.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    fun openPlayerFullscreen(song: Song) {
        currentSongId = song.id
        currentSongSnapshot = song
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

    fun navigateToPlayerSong(song: Song) {
        if (currentRoute.isPlayerDestination()) {
            currentSongId = song.id
            currentSongSnapshot = song
        } else {
            openPlayerFullscreen(song)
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

    fun updatePlaybackSource(sourcePlaylistId: Int) {
        val sourceChanged = currentSourcePlaylistId != sourcePlaylistId
        currentSourcePlaylistId = sourcePlaylistId
        if (sourcePlaylistId != 0) {
            syncPlaybackQueueWithPlaylist(sourcePlaylistId)
        } else {
            syncPlaybackQueueWithSearchResults()
        }
        if (sourceChanged) {
            queuedPrioritySongs = emptyList()
        }
    }

    fun rememberPlaybackHistory(song: Song) {
        val updated = (playbackHistory + song)
            .takeLast(300)
        playbackHistory = updated
    }

    fun consumePreviousHistorySong(): Song? {
        val previous = playbackHistory.lastOrNull() ?: return null
        playbackHistory = playbackHistory.dropLast(1)
        return previous
    }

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

    fun enqueueAsNext(song: Song, preferredPlaylistId: Int? = null) {
        enqueueSongsAsNext(listOf(song), preferredPlaylistId)
    }

    fun startMockPlayback(song: Song) {
        playbackRequestToken += 1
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
        requestPlaybackSessionSync()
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
            requestPlaybackSessionSync()
        }
    }

    fun seekMock(value: Float) {
        progress = value.coerceIn(0f, 1f)
        if (progress >= 1f) {
            isPlaying = false
        }
        requestPlaybackSessionSync()
    }

    fun startResolvedPlayback(
        song: Song,
        initialPositionMs: Long? = null,
        forceRefreshSource: Boolean = false
    ) {
        playbackRequestToken += 1
        val requestToken = playbackRequestToken
        currentSongId = song.id
        currentSongSnapshot = song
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
                val source = BiliIntegration.resolvePlayableSource(streamInfo)
                if (requestToken != playbackRequestToken || currentSongSnapshot?.isSameMedia(song) != true) {
                    return@launch
                }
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
                    if (requestToken != playbackRequestToken || currentSongSnapshot?.isSameMedia(song) != true) {
                        runCatching { player.reset() }
                        return@setOnPreparedListener
                    }
                    isResolvedPlayerPrepared = true
                    initialPositionMs?.takeIf { it > 0L }?.let { player.seekTo(it.toInt()) }
                    player.start()
                    resumePositionMs = null
                    isPlaying = true
                    playbackState = PlaybackUiState(
                        message = source.qualityLabel?.let { "正在播放 $it 音质" }
                    )
                    requestPlaybackSessionSync()
                    if (activeQueue.size > 1) {
                        val currentIndex = activeQueue.indexOfFirst { it.isSameMedia(song) }.coerceAtLeast(0)
                        val nextCandidate = activeQueue[(currentIndex + 1) % activeQueue.size]
                        nextCandidate.streamInfo?.let { nextStream ->
                            scope.launch { BiliIntegration.warmPlayableSource(nextStream) }
                        }
                    }
                }
                mediaPlayer.setOnErrorListener { _, _, _ ->
                    if (requestToken != playbackRequestToken) return@setOnErrorListener true
                    val retryPositionMs = runCatching { mediaPlayer.currentPosition.toLong() }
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
                            forceRefreshSource = true
                        )
                    } else {
                        abandonPlaybackAudioFocus()
                        playbackState = PlaybackUiState(message = "播放失败，请重试")
                    }
                    true
                }
                mediaPlayer.setOnCompletionListener {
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
                        forceRefreshSource = true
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

    fun playSong(
        song: Song,
        sourcePlaylistId: Int? = null,
        addCurrentToHistory: Boolean = true,
        forceRestart: Boolean = false
    ) {
        currentSongSnapshot?.takeIf {
            addCurrentToHistory &&
                !it.isSameMedia(song)
        }?.let(::rememberPlaybackHistory)
        if (currentSongSnapshot?.isSameMedia(song) != true || forceRestart) {
            resumePositionMs = null
        }
        currentSongSnapshot = song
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
                if (queueSnapshot.size > 2) {
                    queueSnapshot.getOrNull((currentIndex + 2) % queueSnapshot.size)
                        ?.takeUnless { candidate ->
                            candidate.isSameMedia(song) || any { it.isSameMedia(candidate) }
                        }
                        ?.let(::add)
                }
                queueSnapshot.getOrNull((currentIndex - 1).floorMod(queueSnapshot.size))
                    ?.takeUnless { candidate ->
                        candidate.isSameMedia(song) || any { it.isSameMedia(candidate) }
                    }
                    ?.let(::add)
            }
            if (preloadCandidates.isNotEmpty()) {
                scope.launch {
                    preloadCandidates.forEach { candidate ->
                        BiliIntegration.warmPlayableSource(candidate.streamInfo)
                    }
                }
            }
        }
        requestPlaybackSessionSync()
        if (song.streamInfo != null) startResolvedPlayback(song, initialPositionMs = resumePositionMs) else startMockPlayback(song)
    }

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

    fun togglePlayback(song: Song) {
        if (song.streamInfo != null) {
            if (currentSongId != song.id) {
                startResolvedPlayback(song)
            } else if (playbackState.isBuffering) {
                playbackState = playbackState.copy(message = "音频正在缓冲，请稍候…")
            } else if (mediaPlayer.isPlaying) {
                resumePositionMs = runCatching { mediaPlayer.currentPosition.toLong() }
                    .getOrElse { (song.durationSeconds * progress).toLong() * 1000L }
                mediaPlayer.pause()
                isPlaying = false
                shouldResumeAfterFocusLoss = false
                abandonPlaybackAudioFocus()
                requestPlaybackSessionSync()
            } else if (isResolvedPlayerPrepared) {
                if (!requestPlaybackAudioFocus()) {
                    playbackState = PlaybackUiState(message = "当前无法获取音频焦点")
                    return
                }
                runCatching {
                    mediaPlayer.start()
                    isPlaying = true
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

    fun seekSong(song: Song, value: Float) {
        if (song.streamInfo != null) {
            runCatching {
                val duration = mediaPlayer.duration
                if (duration > 0) {
                    val target = (duration * value.coerceIn(0f, 1f)).toInt()
                    mediaPlayer.seekTo(target)
                    progress = value.coerceIn(0f, 1f)
                    resumePositionMs = target.toLong()
                    requestPlaybackSessionSync()
                }
            }
        } else {
            seekMock(value)
        }
    }

    fun jumpToChapter(song: Song, chapter: BiliChapter) {
        val targetMs = chapter.startMillis.coerceAtLeast(0L)
        if (song.streamInfo == null) return
        if (currentSongId != song.id) {
            currentSongId = song.id
            currentSongSnapshot = song
            startResolvedPlayback(song, initialPositionMs = targetMs)
            return
        }
        if (isResolvedPlayerPrepared) {
            runCatching {
                mediaPlayer.seekTo(targetMs.toInt())
                progress = if (song.durationSeconds > 0) {
                    (targetMs.toFloat() / (song.durationSeconds * 1000f)).coerceIn(0f, 1f)
                } else {
                    0f
                }
                if (!mediaPlayer.isPlaying) {
                    if (!requestPlaybackAudioFocus()) {
                        playbackState = PlaybackUiState(message = "当前无法获取音频焦点")
                        return
                    }
                    mediaPlayer.start()
                    isPlaying = true
                }
                resumePositionMs = targetMs
                playbackState = PlaybackUiState(message = "已切换到章节：${chapter.title}")
                requestPlaybackSessionSync()
            }.onFailure {
                startResolvedPlayback(song, initialPositionMs = targetMs, forceRefreshSource = true)
            }
        } else {
            startResolvedPlayback(song, initialPositionMs = targetMs)
        }
    }

    fun nextSong(from: Song): Song {
        queuedPrioritySongs.firstOrNull()
            ?.takeUnless { it.isSameMedia(from) }
            ?.let { return it }
        if (queuedPrioritySongs.firstOrNull()?.isSameMedia(from) == true) {
            queuedPrioritySongs = queuedPrioritySongs.drop(1)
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
            return playbackHistory.lastOrNull() ?: from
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
        val targetPlaylists = playlists.filter {
            it.remoteMediaId != null && !hiddenPlaylistIds.contains(it.id)
        }
        if (targetPlaylists.isEmpty()) {
            playbackState = PlaybackUiState(message = "当前没有可显示的收藏夹，请先到设置恢复或同步")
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

    fun selectPlaylistStartSong(playlistSongs: List<Song>): Song? {
        val distinctSongs = playlistSongs.distinctBy { it.stableKey }
        return when (playbackMode) {
            PlaybackMode.SHUFFLE -> distinctSongs.randomOrNull()
            PlaybackMode.SEQUENCE,
            PlaybackMode.SINGLE_LOOP -> distinctSongs.firstOrNull()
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
                loginState = loginState.copy(
                    isBusy = true,
                    statusText = "网页登录成功，正在读取收藏夹列表…"
                )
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
                    isBusy = false,
                    webLoginUrl = null,
                    statusText = if (importedPlaylists.isEmpty()) {
                        "已登录 ${user.name}，但暂未同步到可用收藏夹"
                    } else {
                        "已登录 ${user.name}，已读取 ${importedPlaylists.size} 个 B 站收藏夹，歌曲将在打开时加载"
                    }
                )
            }.onFailure { error ->
                loginState = loginState.copy(
                    isBusy = false,
                    statusText = error.message ?: "网页登录同步失败"
                )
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
            .remove(PlaylistCoverCachePreferenceKey)
            .apply()
        playlistCoverCache = emptyMap()
        CookieManager.getInstance().removeAllCookies(null)
        CookieManager.getInstance().flush()
        playlists.clear()
        playbackQueue = emptyList()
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
            .apply()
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
                        "已同步最新收藏夹，共 ${importedPlaylists.size} 个，歌曲将在打开时加载"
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

    LaunchedEffect(mediaPlayer, currentSongId, isPlaying, isPlayerRoute) {
        while (true) {
            delay(if (isPlayerRoute) 350 else 900)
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
        if (restoredSong != null) {
            currentSongSnapshot = restoredSong
            currentSongId = restoredSong.id
            playbackQueue = restoredQueue
            currentSourcePlaylistId = restoredSourcePlaylistId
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
                        "已恢复登录 ${user.name}，已读取 ${importedPlaylists.size} 个 B 站收藏夹"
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

    LaunchedEffect(artworkCacheLimit) {
        val usage = ArtworkImageLoaderProvider.cacheUsageBytes(context)
        cacheSettingsState = cacheSettingsState.copy(
            selectedLimit = artworkCacheLimit,
            currentUsageBytes = usage
        )
    }

    LaunchedEffect(activePlayerSong?.stableKey, currentSourcePlaylistId, playbackQueue) {
        val song = activePlayerSong
        if (song == null) {
            preferences.edit()
                .remove(PlaybackSessionSongPreferenceKey)
                .remove(PlaybackSessionQueuePreferenceKey)
                .remove(PlaybackSessionSourcePreferenceKey)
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
            .apply()
    }

    LaunchedEffect(
        activePlayerSong?.stableKey,
        isPlaying,
        ((activePlayerSong?.durationSeconds ?: 0) * progress).toInt() / 5
    ) {
        preferences.edit()
            .putFloat(PlaybackSessionProgressPreferenceKey, progress.coerceIn(0f, 1f))
            .putBoolean(PlaybackSessionWasPlayingPreferenceKey, isPlaying)
            .apply()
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
                    val previous = if (playbackMode == PlaybackMode.SHUFFLE) {
                        consumePreviousHistorySong() ?: latestPreviousSong(song)
                    } else {
                        latestPreviousSong(song)
                    }
                    playSong(previous, addCurrentToHistory = false)
                }
            }
        }
    }

    LaunchedEffect(activePlayerSong?.stableKey, isPlaying, playbackSessionSyncVersion) {
        val song = activePlayerSong
        if (song == null) {
            context.stopService(Intent(context, PlaybackControlService::class.java))
        } else {
            val currentPosition = runCatching { mediaPlayer.currentPosition.toLong() }
                .getOrElse { (song.durationSeconds * 1000L * progress.coerceIn(0f, 1f)).toLong() }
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
            Box(modifier = Modifier.fillMaxSize()) {
                if (transitionUnderlayVisible) {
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
                                    .filter(::isSongCollected)
                                    .map { it.stableKey }
                                    .toSet(),
                                darkTheme = darkTheme,
                                bottomContentPadding = underlayBottomContentPadding,
                                initialScrollSnapshot = underlay.scrollSnapshot,
                                searchHistory = emptyList(),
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

                            else -> Unit
                        }
                    }
                }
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
                            popEnterTransition = {
                                EnterTransition.None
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
                            bottomContentPadding = pageBottomContentPadding,
                            initialScrollSnapshot = searchScrollSnapshot,
                            searchHistory = searchHistory,
                            onKeywordChange = { keyword ->
                                searchState = searchState.copy(keyword = keyword)
                            },
                            onSearch = {
                                searchSongs(searchState.keyword)
                            },
                            onLoadMore = { loadMoreSearchSongs() },
                            onHistorySelected = { keyword ->
                                searchState = searchState.copy(keyword = keyword)
                                searchSongs(keyword)
                            },
                            onRemoveHistoryItem = { keyword ->
                                persistSearchHistory(searchHistory.filterNot { it == keyword })
                            },
                            onClearHistory = {
                                persistSearchHistory(emptyList())
                            },
                            onToggleFavorite = { id ->
                                allPlayableSongs.firstOrNull { it.id == id }?.let(::openFavoritePicker)
                            },
                            onPlaySong = { song ->
                                playSong(
                                    song,
                                    sourcePlaylistId = 0
                                )
                                playbackState = PlaybackUiState(message = "正在播放 ${song.title}")
                            },
                            onScrollSnapshotChange = { snapshot ->
                                searchScrollSnapshot = snapshot
                            }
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
                                    transitionUnderlay = currentTransitionUnderlay()
                                    navController.navigate(RootScreen.Settings.route) {
                                        launchSingleTop = true
                                    }
                                },
                                onLogout = {
                                    logoutConfirmVisible = true
                                },
                                onReorderPlaylists = ::setImportedPlaylistOrder,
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
                        popEnterTransition = {
                            EnterTransition.None
                        },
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
                            playerArtworkStyle = playerArtworkStyle,
                            onBack = { navController.popBackStack() },
                            onToggleAudioMixing = ::updateAllowAudioMixing,
                            onToggleKeepPlayerScreenOn = ::updateKeepPlayerScreenOn,
                            onOpenAppearance = {
                                navController.navigate(RootScreen.SettingsAppearance.route) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenPlayerArtworkStyle = {
                                navController.navigate(RootScreen.SettingsPlayback.route) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenHiddenPlaylists = {
                                navController.navigate(RootScreen.SettingsHiddenPlaylists.route) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenCacheSettings = {
                                navController.navigate(RootScreen.SettingsCache.route) {
                                    launchSingleTop = true
                                }
                            }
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
                        popEnterTransition = {
                            EnterTransition.None
                        },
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
                            onBack = { navController.popBackStack() },
                            onArtworkStyleChange = ::updatePlayerArtworkStyle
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
                        popEnterTransition = {
                            EnterTransition.None
                        },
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
                            onThemeModeChange = ::updateThemeMode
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
                        popEnterTransition = {
                            EnterTransition.None
                        },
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
                        popEnterTransition = {
                            EnterTransition.None
                        },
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
                            onSelectLimit = ::updateArtworkCacheLimit,
                            onClearCache = { clearCacheConfirmVisible = true }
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
                        popEnterTransition = {
                            EnterTransition.None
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
                        LaunchedEffect(playlist.id, playlist.isLoaded, playlist.isLoading) {
                            if (!playlist.isLoaded && !playlist.isLoading) {
                                ensurePlaylistSongsLoaded(playlist.id)
                            }
                        }
                        PlaylistDetailPage(
                            playlist = playlist,
                            darkTheme = darkTheme,
                            currentPlayingSong = activePlayerSong,
                            bottomContentPadding = pageBottomContentPadding,
                            initialScrollSnapshot = playlistDetailScrollSnapshot,
                            onBack = { navController.popBackStack() },
                            onPlayAll = {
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
                                    ensurePlaylistSongsLoaded(playlist.id) { loadedPlaylist ->
                                        startPlaylistPlayback(loadedPlaylist)
                                    }
                                }
                            },
                            onPlaySong = { song ->
                                playSongAndOpenPlayer(
                                    song = song,
                                    sourcePlaylistId = playlist.id
                                )
                            },
                            onRetryLoad = {
                                ensurePlaylistSongsLoaded(playlist.id, forceRefresh = true)
                            },
                            onPlayNext = { song ->
                                enqueueAsNext(song, preferredPlaylistId = playlist.id)
                                showMessage("已添加到下一首播放")
                            },
                            onBatchPlayNext = { songs ->
                                enqueueSongsAsNext(songs, preferredPlaylistId = playlist.id)
                                showMessage("已添加 ${songs.size} 首到下一首播放")
                            },
                            onBatchCopy = { songs ->
                                val hasTarget = playlists.any {
                                    it.remoteMediaId != null &&
                                        !hiddenPlaylistIds.contains(it.id) &&
                                        it.id != playlist.id
                                }
                                if (!hasTarget) {
                                    showMessage("当前没有可用的目标歌单")
                                } else {
                                    batchPlaylistActionState = BatchPlaylistActionState(
                                        sourcePlaylistId = playlist.id,
                                        songs = songs,
                                        action = BatchPlaylistAction.COPY
                                    )
                                }
                            },
                            onBatchMove = { songs ->
                                val hasTarget = playlists.any {
                                    it.remoteMediaId != null &&
                                        !hiddenPlaylistIds.contains(it.id) &&
                                        it.id != playlist.id
                                }
                                if (!hasTarget) {
                                    showMessage("当前没有可用的目标歌单")
                                } else {
                                    batchPlaylistActionState = BatchPlaylistActionState(
                                        sourcePlaylistId = playlist.id,
                                        songs = songs,
                                        action = BatchPlaylistAction.MOVE
                                    )
                                }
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
                            },
                            onScrollSnapshotChange = { snapshot ->
                                playlistDetailScrollSnapshot = snapshot
                            }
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
                            exitTransition = {
                                ExitTransition.None
                            },
                            popEnterTransition = {
                                EnterTransition.None
                            },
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
                            artworkStyle = playerArtworkStyle,
                            artworkRotationDegrees = miniPlayerArtworkRotationDegrees,
                            darkTheme = darkTheme,
                            onBack = {
                                currentSongSnapshot = song
                                collapsePlayer()
                            },
                            chapters = currentChapters,
                            chaptersLoading = chaptersLoading,
                            playQueue = displayPlayQueue,
                            onSelectChapter = { chapter -> jumpToChapter(song, chapter) },
                            onSelectQueueSong = { selectedSong -> playSong(selectedSong) },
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
                                val prev = if (playbackMode == PlaybackMode.SHUFFLE) {
                                    consumePreviousHistorySong() ?: previousSong(song)
                                } else {
                                    previousSong(song)
                                }
                                playSong(prev, addCurrentToHistory = false)
                            },
                            onNext = {
                                val next = nextSong(song)
                                playSong(next)
                            },
                            onTogglePlaybackMode = { cyclePlaybackMode() }
                            )
                        }
                }

                if (bottomChromeState.displayed) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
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
                                isPlaying = isPlaying,
                                rotationDegrees = miniPlayerArtworkRotationDegrees,
                                darkTheme = darkTheme,
                                modifier = Modifier
                                    .padding(
                                        bottom = if (bottomChromeState.displayedTabsVisible) 0.dp else 4.dp + bottomInset
                                    ),
                                onOpenPlayer = { navigateToPlayerSong(song) },
                                onPlayPause = { togglePlayback(song) },
                                onNext = { playSong(nextSong(song)) }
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

                TopHintOverlay(
                    message = modeHintText,
                    darkTheme = darkTheme,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = if (isPlayerRoute) 14.dp else 10.dp, start = 20.dp, end = 20.dp)
                )
            }

            favoritePickerState?.let { picker ->
                FavoritePlaylistDialog(
                    song = picker.song,
                    playlists = playlists.filter {
                        it.remoteMediaId != null && !hiddenPlaylistIds.contains(it.id)
                    },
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

            batchPlaylistActionState?.let { batchState ->
                BatchPlaylistSelectionSheet(
                    darkTheme = darkTheme,
                    title = if (batchState.action == BatchPlaylistAction.COPY) "复制到歌单" else "移动到歌单",
                    playlists = playlists.filter {
                        it.remoteMediaId != null &&
                            !hiddenPlaylistIds.contains(it.id) &&
                            it.id != batchState.sourcePlaylistId
                    },
                    onDismiss = { batchPlaylistActionState = null },
                    onSelectPlaylist = { targetPlaylist ->
                        val actionState = batchPlaylistActionState ?: return@BatchPlaylistSelectionSheet
                        batchPlaylistActionState = null
                        scope.launch {
                            val sourcePlaylist = playlists.firstOrNull { it.id == actionState.sourcePlaylistId && it.remoteMediaId != null }
                                ?: return@launch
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
                )
            }

            if (clearCacheConfirmVisible) {
                AlertDialog(
                    onDismissRequest = { clearCacheConfirmVisible = false },
                    title = { Text("清理缓存") },
                    text = { Text("确定清理封面缓存吗？这里只有图片缓存，清理后不会删除登录态，也不会影响在线音源播放。") },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                clearCacheConfirmVisible = false
                                scope.launch {
                                    cacheSettingsState = cacheSettingsState.copy(isClearing = true)
                                    ArtworkImageLoaderProvider.clearAll(context)
                                    cacheSettingsState = cacheSettingsState.copy(
                                        isClearing = false,
                                        currentUsageBytes = ArtworkImageLoaderProvider.cacheUsageBytes(context)
                                    )
                                    showMessage("缓存已清理")
                                }
                            }
                        ) {
                            Text("清理")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { clearCacheConfirmVisible = false }) {
                            Text("取消")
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
}

private fun Int.floorMod(size: Int): Int = ((this % size) + size) % size
