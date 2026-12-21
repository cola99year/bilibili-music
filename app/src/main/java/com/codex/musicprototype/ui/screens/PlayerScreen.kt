package com.codex.musicprototype

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.media.AudioManager
import android.content.res.Configuration
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.NavigateNext
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.codex.musicprototype.ui.theme.Pink500
import com.codex.musicprototype.ui.theme.Zinc400
import com.codex.musicprototype.ui.theme.Zinc800
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private val CollapseArrowIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "CollapseArrow",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = SolidColor(Color.Transparent),
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(5f, 8f)
            lineTo(12f, 15f)
            lineTo(19f, 8f)
        }
    }.build()
}

private enum class FullscreenVideoOverlayState {
    HIDDEN,
    FULLSCREEN,
    AWAITING_INLINE_TARGET
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun createTexturePlayerView(
    context: android.content.Context,
    player: Player,
    resizeMode: Int
): PlayerView {
    return PlayerView(context).apply {
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        setPlayer(player)
        setUseController(false)
        setResizeMode(resizeMode)
        setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
        setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
        setKeepContentOnPlayerReset(true)
        useArtwork = false
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlayerPage(
    song: Song,
    progressState: State<Float>,
    isPlayingState: State<Boolean>,
    isFavorite: Boolean,
    cacheBadgeKind: CacheBadgeKind? = null,
    artworkRotationController: ArtworkRotationController,
    playbackMode: PlaybackMode,
    playerContentMode: PlayerContentMode,
    artworkStyle: PlayerArtworkStyle,
    backgroundStyle: PlayerBackgroundStyle,
    darkTheme: Boolean,
    videoPlayer: Player? = null,
    isVideoAvailable: Boolean = false,
    isVideoFullscreen: Boolean = false,
    previousQueueSong: Song? = null,
    nextQueueSong: Song? = null,
    showVideoArtworkPlaceholder: Boolean = true,
    showCommentsOverlay: Boolean = false,
    onBack: () -> Unit,
    chapters: List<BiliChapter>,
    chaptersLoading: Boolean,
    currentAudioQualityLabel: String?,
    currentPlaybackSpeed: Float,
    playbackSpeedPitchFollowsSpeed: Boolean,
    audioQualityOptions: List<BiliAudioQualityOption>,
    audioQualityOptionsLoading: Boolean,
    playQueue: List<Song>,
    onTogglePlayerContentMode: () -> Unit,
    onToggleVideoFullscreen: () -> Unit,
    onSelectChapter: (BiliChapter) -> Unit,
    onSelectQueueSong: (Song) -> Unit,
    onOpenComments: () -> Unit,
    onDismissComments: () -> Unit,
    onOpenAudioQualitySheet: () -> Unit,
    onDismissAudioQualitySheet: () -> Unit,
    onSelectAudioQuality: (BiliAudioQualityOption) -> Unit,
    onUpdatePlaybackSpeed: (Float) -> Unit,
    onTogglePlaybackSpeedPitchMode: (Boolean) -> Unit,
    onToggleFavorite: () -> Unit,
    onProgressChange: (Float) -> Unit,
    onPlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onTogglePlaybackMode: () -> Unit
) {
    val playerScope = rememberCoroutineScope()
    val artworkPalette = rememberPlayerArtworkPalette(song.coverUrl, darkTheme)
    val backgroundTop by animateColorAsState(
        targetValue = artworkPalette.backgroundTop,
        animationSpec = tween(durationMillis = 850),
        label = "playerBackgroundTop"
    )
    val backgroundMid by animateColorAsState(
        targetValue = artworkPalette.backgroundMid,
        animationSpec = tween(durationMillis = 850),
        label = "playerBackgroundMid"
    )
    val backgroundBottom by animateColorAsState(
        targetValue = artworkPalette.backgroundBottom,
        animationSpec = tween(durationMillis = 850),
        label = "playerBackgroundBottom"
    )
    val accentColor by animateColorAsState(
        targetValue = artworkPalette.accent,
        animationSpec = tween(durationMillis = 850),
        label = "playerAccent"
    )
    val glowColor by animateColorAsState(
        targetValue = artworkPalette.glow,
        animationSpec = tween(durationMillis = 850),
        label = "playerGlow"
    )
    val primaryContentColor by animateColorAsState(
        targetValue = if (backgroundStyle == PlayerBackgroundStyle.BLURRED_COVER) {
            Color.White
        } else {
            artworkPalette.primaryContent
        },
        animationSpec = tween(durationMillis = 650),
        label = "playerPrimaryContent"
    )
    val secondaryContentColor by animateColorAsState(
        targetValue = if (backgroundStyle == PlayerBackgroundStyle.BLURRED_COVER) {
            Color.White.copy(alpha = 0.78f)
        } else {
            artworkPalette.secondaryContent
        },
        animationSpec = tween(durationMillis = 650),
        label = "playerSecondaryContent"
    )
    val sheetContainerColor = blendColors(
        backgroundBottom,
        if (darkTheme) Color(0xFF121418) else Color.White,
        if (darkTheme) 0.84f else 0.93f
    )
    val sheetIsLight = androidx.core.graphics.ColorUtils.calculateLuminance(sheetContainerColor.toArgb()) > 0.52
    val sheetPrimaryContentColor = if (sheetIsLight) {
        blendColors(sheetContainerColor, Color.Black, 0.88f)
    } else {
        Color.White.copy(alpha = 0.96f)
    }
    val sheetSecondaryContentColor = if (sheetIsLight) {
        blendColors(sheetContainerColor, Color.Black, 0.58f)
    } else {
        Color.White.copy(alpha = 0.72f)
    }
    val sheetAccentColor = if (sheetIsLight) {
        blendColors(accentColor, Color.Black, 0.36f)
    } else {
        blendColors(accentColor, Color.White, 0.08f)
    }
    val titleScrollState = rememberScrollState()
    var titleOverflow by remember(song.title) { mutableStateOf(false) }
    var showChapterSheet by remember(song.stableKey) { mutableStateOf(false) }
    var showQueueSheet by remember(song.stableKey) { mutableStateOf(false) }
    var showAudioQualitySheet by remember(song.stableKey) { mutableStateOf(false) }
    var showPlaybackSpeedSheet by remember(song.stableKey) { mutableStateOf(false) }
    val configuration = LocalConfiguration.current
    val isLandscapeOrientation = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    var fullscreenOverlayState by remember(song.stableKey) {
        mutableStateOf(
            if (isVideoFullscreen) {
                FullscreenVideoOverlayState.FULLSCREEN
            } else {
                FullscreenVideoOverlayState.HIDDEN
            }
        )
    }
    val showInlineVideoPlayer = !isVideoFullscreen &&
        fullscreenOverlayState == FullscreenVideoOverlayState.HIDDEN
    LaunchedEffect(isVideoFullscreen) {
        if (isVideoFullscreen) {
            fullscreenOverlayState = FullscreenVideoOverlayState.FULLSCREEN
        } else if (fullscreenOverlayState == FullscreenVideoOverlayState.FULLSCREEN) {
            fullscreenOverlayState = FullscreenVideoOverlayState.HIDDEN
        }
    }

    LaunchedEffect(
        isVideoFullscreen,
        isLandscapeOrientation,
        fullscreenOverlayState
    ) {
        if (
            fullscreenOverlayState != FullscreenVideoOverlayState.AWAITING_INLINE_TARGET ||
            isVideoFullscreen ||
            isLandscapeOrientation
        ) {
            return@LaunchedEffect
        }
        fullscreenOverlayState = FullscreenVideoOverlayState.HIDDEN
    }

    fun dismissFullscreenVideoOverlay() {
        if (!isVideoFullscreen || fullscreenOverlayState == FullscreenVideoOverlayState.AWAITING_INLINE_TARGET) {
            return
        }
        fullscreenOverlayState = FullscreenVideoOverlayState.AWAITING_INLINE_TARGET
        playerScope.launch {
            onToggleVideoFullscreen()
        }
    }

    BackHandler {
        if (showCommentsOverlay) {
            onDismissComments()
        } else if (isVideoFullscreen) {
            dismissFullscreenVideoOverlay()
        } else {
            onBack()
        }
    }

    LaunchedEffect(song.title, titleOverflow, titleScrollState.maxValue) {
        if (!titleOverflow) {
            titleScrollState.scrollTo(0)
            return@LaunchedEffect
        }
        while (isActive) {
            delay(1200)
            if (titleScrollState.maxValue > 0) {
                titleScrollState.animateScrollTo(titleScrollState.maxValue)
                delay(1500)
                titleScrollState.animateScrollTo(0)
            }
            delay(800)
        }
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
    ) {
        val layoutWidth = maxWidth
        val layoutHeight = maxHeight
        val density = LocalDensity.current
        val compactWindow = layoutWidth < 360.dp && layoutHeight < 720.dp
        val pageHorizontalPadding = (layoutWidth * 0.06f).coerceIn(18.dp, 22.dp)
        val coverMaxWidth = (layoutWidth - (pageHorizontalPadding * 2.1f)).coerceIn(
            220.dp,
            if (compactWindow) 292.dp else 336.dp
        )
        val coverMaxHeight = (layoutHeight * if (compactWindow) 0.30f else 0.40f).coerceIn(208.dp, 360.dp)
        val coverSize = minOf(coverMaxWidth, coverMaxHeight)
        val titleLineHeight = 24.sp
        val titleHeight = with(density) {
            (titleLineHeight.toDp() * 3) + if (compactWindow) 18.dp else 14.dp
        }
        val sectionSpacing = if (compactWindow) 12.dp else 18.dp
        val controlsBottomPadding = if (compactWindow) 8.dp else 18.dp
        val bottomSafeInset = with(density) {
            WindowInsets.navigationBars.getBottom(this).toDp().coerceAtMost(if (compactWindow) 18.dp else 24.dp)
        }
        val fullPlayerTopShift = if (compactWindow) {
            0.dp
        } else {
            (layoutHeight * 0.038f).coerceIn(14.dp, 32.dp)
        }
        val controlRowHeight = if (compactWindow) 76.dp else 84.dp
        val secondaryButtonSize = if (compactWindow) 48.dp else 54.dp
        val secondaryIconSize = if (compactWindow) 25.dp else 28.dp
        val skipButtonSize = if (compactWindow) 58.dp else 66.dp
        val skipIconSize = if (compactWindow) 32.dp else 36.dp
        val glowRadiusPx = with(density) { (coverSize * 1.18f).toPx() }
        val glowCenterX = with(density) { layoutWidth.toPx() / 2f }
        val glowCenterY = with(density) { (layoutHeight * if (compactWindow) 0.20f else 0.26f).toPx() }
        val favoriteTint = if (isFavorite) accentColor else secondaryContentColor
        val progressTrackColor = primaryContentColor.copy(alpha = 0.96f)
        val progressInactiveColor = secondaryContentColor.copy(alpha = if (darkTheme) 0.30f else 0.24f)
        val progressTimeColor = secondaryContentColor.copy(alpha = if (darkTheme) 0.92f else 0.88f)
        val primaryControlContainerColor = primaryContentColor.copy(alpha = 0.98f)
        val primaryControlIconTint = if (
            androidx.core.graphics.ColorUtils.calculateLuminance(primaryControlContainerColor.toArgb()) > 0.5
        ) {
            Color(0xFF1D2026)
        } else {
            Color.White
        }
        val primaryControlShadowColor = blendColors(
            backgroundBottom,
            Color.Black,
            if (darkTheme) 0.16f else 0.08f
        ).copy(alpha = if (darkTheme) 0.22f else 0.16f)

        PlayerBackgroundLayer(
            song = song,
            darkTheme = darkTheme,
            backgroundStyle = backgroundStyle,
            backgroundTop = backgroundTop,
            backgroundMid = backgroundMid,
            backgroundBottom = backgroundBottom,
            glowColor = glowColor,
            glowCenterX = glowCenterX,
            glowCenterY = glowCenterY,
            glowRadiusPx = glowRadiusPx
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = pageHorizontalPadding)
                .padding(bottom = controlsBottomPadding + bottomSafeInset)
        ) {
            Spacer(modifier = Modifier.height(if (compactWindow) 4.dp else 10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        CollapseArrowIcon,
                        contentDescription = "收起播放器",
                        tint = primaryContentColor
                    )
                }
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CurrentChapterTitleText(
                        chapters = chapters,
                        durationSeconds = song.durationSeconds,
                        progressState = progressState,
                        color = secondaryContentColor,
                    )
                }
                IconButton(onClick = { showChapterSheet = true }) {
                    Icon(
                        Icons.Default.Menu,
                        contentDescription = "查看章节",
                        tint = primaryContentColor
                    )
                }
            }
            if (!compactWindow) {
                Spacer(modifier = Modifier.height(fullPlayerTopShift))
            }
            PlayerTopSection(
                modifier = if (compactWindow) {
                    Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                } else {
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                },
                song = song,
                darkTheme = darkTheme,
                artworkStyle = artworkStyle,
                artworkRotationController = artworkRotationController,
                isPlayingState = isPlayingState,
                coverSize = coverSize,
                compactWindow = compactWindow,
                sectionSpacing = sectionSpacing,
                titleHeight = titleHeight,
                titleLineHeight = titleLineHeight,
                primaryContentColor = primaryContentColor,
                secondaryContentColor = secondaryContentColor,
                cacheBadgeKind = cacheBadgeKind,
                playerContentMode = playerContentMode,
                previousQueueSong = previousQueueSong,
                nextQueueSong = nextQueueSong,
                videoPlayer = videoPlayer,
                isVideoAvailable = isVideoAvailable,
                isVideoFullscreen = isVideoFullscreen,
                showInlineVideoPlayer = showInlineVideoPlayer,
                showVideoArtworkPlaceholder = showVideoArtworkPlaceholder,
                titleScrollState = titleScrollState,
                onTitleOverflowChange = { titleOverflow = it },
                onTogglePlayerContentMode = onTogglePlayerContentMode,
                onSwipeToPreviousSong = { previousQueueSong?.let(onSelectQueueSong) },
                onSwipeToNextSong = { nextQueueSong?.let(onSelectQueueSong) },
                onToggleVideoFullscreen = onToggleVideoFullscreen
            )

            Spacer(modifier = Modifier.height(if (compactWindow) 4.dp else 8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = { showPlaybackSpeedSheet = true }) {
                    Icon(
                        imageVector = Icons.Default.Speed,
                        contentDescription = "调整播放速度",
                        tint = if (currentPlaybackSpeed != 1f) primaryContentColor else secondaryContentColor
                    )
                }
                IconButton(
                    onClick = {
                        showAudioQualitySheet = true
                        onOpenAudioQualitySheet()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = "切换音质",
                        tint = if (currentAudioQualityLabel != null) primaryContentColor else secondaryContentColor
                    )
                }
                IconButton(onClick = onOpenComments) {
                    Icon(
                        imageVector = Icons.Default.ChatBubbleOutline,
                        contentDescription = "查看评论区",
                        tint = secondaryContentColor
                    )
                }
                IconButton(onClick = { showQueueSheet = true }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
                        contentDescription = "查看播放列表",
                        tint = secondaryContentColor
                    )
                }
            }
            PlayerProgressSection(
                durationSeconds = song.durationSeconds,
                chapters = chapters,
                progressState = progressState,
                progressTrackColor = progressTrackColor,
                progressInactiveColor = progressInactiveColor,
                progressTimeColor = progressTimeColor,
                onProgressChange = onProgressChange
            )
            Spacer(modifier = Modifier.height(if (compactWindow) 8.dp else 12.dp))
            PlayerPlaybackControlsRow(
                playbackMode = playbackMode,
                isPlayingState = isPlayingState,
                darkTheme = darkTheme,
                compactWindow = compactWindow,
                controlRowHeight = controlRowHeight,
                secondaryButtonSize = secondaryButtonSize,
                secondaryIconSize = secondaryIconSize,
                skipButtonSize = skipButtonSize,
                skipIconSize = skipIconSize,
                secondaryContentColor = secondaryContentColor,
                primaryControlContainerColor = primaryControlContainerColor,
                primaryControlShadowColor = primaryControlShadowColor,
                primaryControlIconTint = primaryControlIconTint,
                isFavorite = isFavorite,
                favoriteTint = favoriteTint,
                onTogglePlaybackMode = onTogglePlaybackMode,
                onPrev = onPrev,
                onPlayPause = onPlayPause,
                onNext = onNext,
                onToggleFavorite = onToggleFavorite
            )
        }
    }

    if (showChapterSheet) {
        ChapterBottomSheetHost(
            chapters = chapters,
            chaptersLoading = chaptersLoading,
            durationSeconds = song.durationSeconds,
            progressState = progressState,
            primaryContentColor = sheetPrimaryContentColor,
            secondaryContentColor = sheetSecondaryContentColor,
            accentColor = sheetAccentColor,
            sheetContainerColor = sheetContainerColor,
            darkTheme = darkTheme,
            onDismiss = { showChapterSheet = false },
            onSelectChapter = { chapter ->
                showChapterSheet = false
                onSelectChapter(chapter)
            }
        )
    }

    if (showQueueSheet) {
        QueueBottomSheet(
            queue = playQueue,
            currentSong = song,
            primaryContentColor = sheetPrimaryContentColor,
            secondaryContentColor = sheetSecondaryContentColor,
            accentColor = sheetAccentColor,
            sheetContainerColor = sheetContainerColor,
            darkTheme = darkTheme,
            onDismiss = { showQueueSheet = false },
            onSelectSong = { selected ->
                showQueueSheet = false
                onSelectQueueSong(selected)
            }
        )
    }

    if (showAudioQualitySheet) {
        AudioQualityBottomSheet(
            currentAudioQualityLabel = currentAudioQualityLabel,
            options = audioQualityOptions,
            isLoading = audioQualityOptionsLoading,
            primaryContentColor = sheetPrimaryContentColor,
            secondaryContentColor = sheetSecondaryContentColor,
            accentColor = sheetAccentColor,
            sheetContainerColor = sheetContainerColor,
            darkTheme = darkTheme,
            onDismiss = {
                showAudioQualitySheet = false
                onDismissAudioQualitySheet()
            },
            onSelectQuality = { option ->
                showAudioQualitySheet = false
                onSelectAudioQuality(option)
            }
        )
    }

    if (showPlaybackSpeedSheet) {
        PlaybackSpeedBottomSheet(
            currentPlaybackSpeed = currentPlaybackSpeed,
            playbackSpeedPitchFollowsSpeed = playbackSpeedPitchFollowsSpeed,
            primaryContentColor = sheetPrimaryContentColor,
            secondaryContentColor = sheetSecondaryContentColor,
            accentColor = sheetAccentColor,
            sheetContainerColor = sheetContainerColor,
            onDismiss = { showPlaybackSpeedSheet = false },
            onTogglePitchMode = onTogglePlaybackSpeedPitchMode,
            onSelectSpeed = { speed ->
                showPlaybackSpeedSheet = false
                onUpdatePlaybackSpeed(speed)
            }
        )
    }

    if (
        playerContentMode == PlayerContentMode.VIDEO &&
        fullscreenOverlayState != FullscreenVideoOverlayState.HIDDEN
    ) {
        FullscreenVideoOverlay(
            state = fullscreenOverlayState,
            player = videoPlayer,
            isPlayingState = isPlayingState,
            progressState = progressState,
            durationSeconds = song.durationSeconds,
            onToggleVideoFullscreen = ::dismissFullscreenVideoOverlay,
            onSeekToProgress = onProgressChange,
            onPlayPause = onPlayPause,
            onPrev = onPrev,
            onNext = onNext
        )
    }

    PlayerCommentsOverlay(
        visible = showCommentsOverlay,
        song = song,
        darkTheme = darkTheme,
        panelContainerColor = blendColors(
            sheetContainerColor,
            if (darkTheme) Color.Black else Color.White,
            if (darkTheme) 0.34f else 0.08f
        ),
        primaryContentColor = sheetPrimaryContentColor,
        secondaryContentColor = sheetSecondaryContentColor,
        accentColor = sheetAccentColor,
        onDismiss = onDismissComments
    )
}

@Composable
private fun CurrentChapterTitleText(
    chapters: List<BiliChapter>,
    durationSeconds: Int,
    progressState: State<Float>,
    color: Color
) {
    val progress by progressState
    val currentPositionMillis = (durationSeconds * progress.coerceIn(0f, 1f) * 1000f).toLong()
    val currentChapterTitle = remember(chapters, currentPositionMillis) {
        chapters.firstOrNull { chapter ->
            currentPositionMillis >= chapter.startMillis &&
                (chapter.endMillis == null || currentPositionMillis < chapter.endMillis)
        }?.title.orEmpty()
    }
    Text(
        text = currentChapterTitle,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerProgressSection(
    durationSeconds: Int,
    chapters: List<BiliChapter>,
    progressState: State<Float>,
    progressTrackColor: Color,
    progressInactiveColor: Color,
    progressTimeColor: Color,
    onProgressChange: (Float) -> Unit
) {
    val progress by progressState
    var draggedProgress by remember { mutableStateOf<Float?>(null) }
    Box(modifier = Modifier.fillMaxWidth()) {
        val progressInteractionSource = remember { MutableInteractionSource() }
        Slider(
            value = (draggedProgress ?: progress).coerceIn(0f, 1f),
            onValueChange = { draggedProgress = it },
            onValueChangeFinished = {
                draggedProgress?.let(onProgressChange)
                draggedProgress = null
            },
            modifier = Modifier.fillMaxWidth(),
            interactionSource = progressInteractionSource,
            thumb = {
                MinimalSliderThumb(
                    color = progressTrackColor,
                    interactionSource = progressInteractionSource
                )
            },
            colors = SliderDefaults.colors(
                thumbColor = progressTrackColor,
                activeTrackColor = progressTrackColor,
                inactiveTrackColor = progressInactiveColor
            )
        )
        ChapterMarkersOverlay(
            chapters = chapters,
            durationSeconds = durationSeconds,
            markerColor = progressTrackColor.copy(alpha = 0.94f),
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
        )
    }
    PlayerProgressTimeRow(
        durationSeconds = durationSeconds,
        progressState = rememberUpdatedState(draggedProgress ?: progress),
        progressTimeColor = progressTimeColor
    )
}

@Composable
private fun PlayerProgressTimeRow(
    durationSeconds: Int,
    progressState: State<Float>,
    progressTimeColor: Color
) {
    val progress by progressState
    val elapsedSeconds = (durationSeconds * progress.coerceIn(0f, 1f)).toInt()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = formatTime(elapsedSeconds),
            color = progressTimeColor,
            fontSize = 12.sp
        )
        Text(
            text = formatTime(durationSeconds),
            color = progressTimeColor,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun PlayerPlaybackControlsRow(
    playbackMode: PlaybackMode,
    isPlayingState: State<Boolean>,
    darkTheme: Boolean,
    compactWindow: Boolean,
    controlRowHeight: Dp,
    secondaryButtonSize: Dp,
    secondaryIconSize: Dp,
    skipButtonSize: Dp,
    skipIconSize: Dp,
    secondaryContentColor: Color,
    primaryControlContainerColor: Color,
    primaryControlShadowColor: Color,
    primaryControlIconTint: Color,
    isFavorite: Boolean,
    favoriteTint: Color,
    onTogglePlaybackMode: () -> Unit,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val isPlaying by isPlayingState
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(controlRowHeight),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
            SecondaryControl(
                icon = when (playbackMode) {
                    PlaybackMode.SEQUENCE -> Icons.Default.Repeat
                    PlaybackMode.SHUFFLE -> Icons.Default.Shuffle
                    PlaybackMode.SINGLE_LOOP -> Icons.Default.RepeatOne
                },
                darkTheme = darkTheme,
                buttonSize = secondaryButtonSize,
                iconSize = secondaryIconSize,
                tint = secondaryContentColor,
                onClick = onTogglePlaybackMode
            )
        }
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
            SecondaryControl(
                icon = Icons.Default.SkipPrevious,
                darkTheme = darkTheme,
                buttonSize = skipButtonSize,
                iconSize = skipIconSize,
                tint = secondaryContentColor,
                onClick = onPrev
            )
        }
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
            PrimaryControl(
                icon = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                containerColor = primaryControlContainerColor,
                shadowColor = primaryControlShadowColor,
                iconTint = primaryControlIconTint,
                onClick = onPlayPause
            )
        }
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
            SecondaryControl(
                icon = Icons.Default.SkipNext,
                darkTheme = darkTheme,
                buttonSize = skipButtonSize,
                iconSize = skipIconSize,
                tint = secondaryContentColor,
                onClick = onNext
            )
        }
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.size(secondaryButtonSize)
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "管理 B 站收藏夹",
                    tint = favoriteTint,
                    modifier = Modifier.size(if (compactWindow) 28.dp else 30.dp)
                )
            }
        }
    }
}

@Composable
private fun ChapterBottomSheetHost(
    chapters: List<BiliChapter>,
    chaptersLoading: Boolean,
    durationSeconds: Int,
    progressState: State<Float>,
    primaryContentColor: Color,
    secondaryContentColor: Color,
    accentColor: Color,
    sheetContainerColor: Color,
    darkTheme: Boolean,
    onDismiss: () -> Unit,
    onSelectChapter: (BiliChapter) -> Unit
) {
    val progress by progressState
    val currentPositionMillis = (durationSeconds * progress.coerceIn(0f, 1f) * 1000f).toLong()
    ChapterBottomSheet(
        chapters = chapters,
        chaptersLoading = chaptersLoading,
        currentPositionMillis = currentPositionMillis,
        primaryContentColor = primaryContentColor,
        secondaryContentColor = secondaryContentColor,
        accentColor = accentColor,
        sheetContainerColor = sheetContainerColor,
        darkTheme = darkTheme,
        onDismiss = onDismiss,
        onSelectChapter = onSelectChapter
    )
}

@Composable
private fun PlayerTopSection(
    modifier: Modifier = Modifier,
    song: Song,
    darkTheme: Boolean,
    artworkStyle: PlayerArtworkStyle,
    artworkRotationController: ArtworkRotationController,
    isPlayingState: State<Boolean>,
    coverSize: Dp,
    compactWindow: Boolean,
    sectionSpacing: Dp,
    titleHeight: Dp,
    titleLineHeight: androidx.compose.ui.unit.TextUnit,
    primaryContentColor: Color,
    secondaryContentColor: Color,
    playerContentMode: PlayerContentMode,
    cacheBadgeKind: CacheBadgeKind?,
    previousQueueSong: Song?,
    nextQueueSong: Song?,
    videoPlayer: Player?,
    isVideoAvailable: Boolean,
    isVideoFullscreen: Boolean,
    showInlineVideoPlayer: Boolean,
    showVideoArtworkPlaceholder: Boolean,
    titleScrollState: androidx.compose.foundation.ScrollState,
    onTitleOverflowChange: (Boolean) -> Unit,
    onTogglePlayerContentMode: () -> Unit,
    onSwipeToPreviousSong: () -> Unit,
    onSwipeToNextSong: () -> Unit,
    onToggleVideoFullscreen: () -> Unit
) {
    val contentToggleInteractionSource = remember { MutableInteractionSource() }
    val canToggleContentMode = isVideoAvailable || playerContentMode == PlayerContentMode.VIDEO
    var showVideoPanelActions by remember(song.stableKey, playerContentMode) {
        mutableStateOf(false)
    }

    LaunchedEffect(showVideoPanelActions, playerContentMode, isVideoFullscreen) {
        if (playerContentMode != PlayerContentMode.VIDEO || !showVideoPanelActions || isVideoFullscreen) return@LaunchedEffect
        delay(2200)
        showVideoPanelActions = false
    }

    val metadataBottomPadding = 10.dp
    val metadataSpacing = 8.dp
    val metadataReservedHeight = titleHeight + metadataSpacing + 28.dp + metadataBottomPadding

    Box(
        modifier = modifier.clickable(
            enabled = canToggleContentMode,
            interactionSource = contentToggleInteractionSource,
            indication = null,
            onClick = onTogglePlayerContentMode
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(if (compactWindow) Alignment.TopCenter else Alignment.Center)
                .padding(
                    top = if (compactWindow) 12.dp else 0.dp,
                    bottom = if (compactWindow) sectionSpacing else metadataReservedHeight
                ),
            contentAlignment = Alignment.Center
        ) {
            when (playerContentMode) {
                PlayerContentMode.ARTWORK -> {
                    SwipeableArtworkHero(
                        song = song,
                        previousSong = previousQueueSong,
                        nextSong = nextQueueSong,
                        darkTheme = darkTheme,
                        artworkStyle = artworkStyle,
                        artworkRotationController = artworkRotationController,
                        isPlayingState = isPlayingState,
                        coverSize = coverSize,
                        modifier = Modifier.align(Alignment.Center),
                        onSwipePrev = onSwipeToPreviousSong,
                        onSwipeNext = onSwipeToNextSong
                    )
                }

                PlayerContentMode.VIDEO -> VideoContentPanel(
                    song = song,
                    player = videoPlayer,
                    darkTheme = darkTheme,
                    isVideoAvailable = isVideoAvailable,
                    isVideoFullscreen = isVideoFullscreen,
                    showInlineVideoPlayer = showInlineVideoPlayer,
                    showArtworkPlaceholder = showVideoArtworkPlaceholder,
                    coverSize = coverSize,
                    showFullscreenButton = showVideoPanelActions,
                    onVideoFocus = { showVideoPanelActions = true },
                    onToggleVideoFullscreen = onToggleVideoFullscreen
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomStart),
            horizontalAlignment = Alignment.Start
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(titleHeight)
                    .verticalScroll(titleScrollState),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = song.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 2.dp),
                    fontSize = 16.sp,
                    lineHeight = titleLineHeight,
                    fontWeight = FontWeight.Medium,
                    color = primaryContentColor,
                    maxLines = Int.MAX_VALUE,
                    overflow = TextOverflow.Clip,
                    onTextLayout = { layoutResult ->
                        onTitleOverflowChange(
                            layoutResult.lineCount > 3 || layoutResult.hasVisualOverflow
                        )
                    }
                )
            }
            Spacer(modifier = Modifier.height(metadataSpacing))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = song.artist,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    color = secondaryContentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (cacheBadgeKind != null) {
                    Spacer(modifier = Modifier.width(6.dp))
                    CachedMediaBadge(darkTheme = darkTheme, kind = cacheBadgeKind)
                }
            }
            Spacer(modifier = Modifier.height(metadataBottomPadding))
        }
    }
}

@Composable
private fun SwipeableArtworkHero(
    song: Song,
    previousSong: Song?,
    nextSong: Song?,
    darkTheme: Boolean,
    artworkStyle: PlayerArtworkStyle,
    artworkRotationController: ArtworkRotationController,
    isPlayingState: State<Boolean>,
    coverSize: Dp,
    modifier: Modifier = Modifier,
    onSwipePrev: () -> Unit,
    onSwipeNext: () -> Unit
) {
    if (previousSong == null && nextSong == null) {
        PlayerArtworkHero(
            song = song,
            darkTheme = darkTheme,
            artworkStyle = artworkStyle,
            artworkRotationController = artworkRotationController,
            playbackActiveState = isPlayingState,
            coverSize = coverSize,
            modifier = modifier
        )
        return
    }

    val density = LocalDensity.current
    val heroScope = rememberCoroutineScope()
    val latestOnSwipePrev by rememberUpdatedState(onSwipePrev)
    val latestOnSwipeNext by rememberUpdatedState(onSwipeNext)
    val animatedOffsetPx = remember { Animatable(0f) }
    var dragOffsetPx by remember { mutableStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var committedSwipeDirection by remember { mutableIntStateOf(0) }
    var dragStartedAtMs by remember { mutableStateOf(0L) }
    var totalDragDistancePx by remember { mutableStateOf(0f) }
    var frozenPreviousSong by remember { mutableStateOf<Song?>(null) }
    var frozenNextSong by remember { mutableStateOf<Song?>(null) }
    val itemSpacing = coverSize * 1.08f
    val itemSpacingPx = with(density) { itemSpacing.toPx() }
    val coverHalfPx = with(density) { coverSize.toPx() / 2f }
    val swipeThresholdPx = (itemSpacingPx - coverHalfPx).coerceAtLeast(coverHalfPx * 0.2f)
    val quickSwipeMinOffsetPx = coverHalfPx * 0.28f
    val quickSwipeMaxDurationMs = 180L
    val visibleOffsetPx = if (isDragging) dragOffsetPx else animatedOffsetPx.value
    val displayPreviousSong = if (committedSwipeDirection != 0) frozenPreviousSong else previousSong
    val displayNextSong = if (committedSwipeDirection != 0) frozenNextSong else nextSong
    val currentArtworkAlpha = (1f - (kotlin.math.abs(visibleOffsetPx) / itemSpacingPx)).coerceIn(0f, 1f)

    LaunchedEffect(song.stableKey) {
        isDragging = false
        dragOffsetPx = 0f
        committedSwipeDirection = 0
        dragStartedAtMs = 0L
        totalDragDistancePx = 0f
        frozenPreviousSong = null
        frozenNextSong = null
        animatedOffsetPx.snapTo(0f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(song.stableKey, previousSong?.stableKey, nextSong?.stableKey, committedSwipeDirection) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { change, dragAmount ->
                        if (committedSwipeDirection != 0) {
                            change.consume()
                            return@detectHorizontalDragGestures
                        }
                        change.consume()
                        if (!isDragging) {
                            heroScope.launch {
                                animatedOffsetPx.stop()
                            }
                            dragStartedAtMs = System.currentTimeMillis()
                            totalDragDistancePx = 0f
                            dragOffsetPx = animatedOffsetPx.value
                        }
                        isDragging = true
                        totalDragDistancePx += kotlin.math.abs(dragAmount)
                        val proposedOffset = dragOffsetPx + dragAmount
                        dragOffsetPx = when {
                            proposedOffset > 0f && previousSong == null -> 0f
                            proposedOffset < 0f && nextSong == null -> 0f
                            else -> proposedOffset.coerceIn(-itemSpacingPx, itemSpacingPx)
                        }
                    },
                    onDragCancel = {
                        isDragging = false
                        if (committedSwipeDirection != 0) return@detectHorizontalDragGestures
                        val canceledOffsetPx = dragOffsetPx
                        dragStartedAtMs = 0L
                        totalDragDistancePx = 0f
                        frozenPreviousSong = null
                        frozenNextSong = null
                        heroScope.launch {
                            animatedOffsetPx.snapTo(canceledOffsetPx)
                            animatedOffsetPx.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(durationMillis = 220)
                            )
                            dragOffsetPx = 0f
                        }
                    },
                    onDragEnd = {
                        if (committedSwipeDirection != 0) return@detectHorizontalDragGestures
                        val releasedOffsetPx = dragOffsetPx
                        val dragDurationMs = (System.currentTimeMillis() - dragStartedAtMs).coerceAtLeast(0L)
                        val isQuickSwipe =
                            dragDurationMs in 1..quickSwipeMaxDurationMs &&
                                totalDragDistancePx >= quickSwipeMinOffsetPx &&
                                kotlin.math.abs(releasedOffsetPx) >= quickSwipeMinOffsetPx
                        isDragging = false
                        when {
                            (releasedOffsetPx >= swipeThresholdPx ||
                                (isQuickSwipe && releasedOffsetPx > 0f)) && previousSong != null -> {
                                committedSwipeDirection = -1
                                frozenPreviousSong = previousSong
                                frozenNextSong = nextSong
                                heroScope.launch {
                                    animatedOffsetPx.snapTo(releasedOffsetPx)
                                    if (releasedOffsetPx != itemSpacingPx) {
                                        animatedOffsetPx.animateTo(
                                            targetValue = itemSpacingPx,
                                            animationSpec = tween(durationMillis = 180)
                                        )
                                    }
                                    latestOnSwipePrev()
                                }
                            }

                            (releasedOffsetPx <= -swipeThresholdPx ||
                                (isQuickSwipe && releasedOffsetPx < 0f)) && nextSong != null -> {
                                committedSwipeDirection = 1
                                frozenPreviousSong = previousSong
                                frozenNextSong = nextSong
                                heroScope.launch {
                                    animatedOffsetPx.snapTo(releasedOffsetPx)
                                    if (releasedOffsetPx != -itemSpacingPx) {
                                        animatedOffsetPx.animateTo(
                                            targetValue = -itemSpacingPx,
                                            animationSpec = tween(durationMillis = 180)
                                        )
                                    }
                                    latestOnSwipeNext()
                                }
                            }

                            else -> {
                                committedSwipeDirection = 0
                                dragStartedAtMs = 0L
                                totalDragDistancePx = 0f
                                frozenPreviousSong = null
                                frozenNextSong = null
                                heroScope.launch {
                                    animatedOffsetPx.snapTo(releasedOffsetPx)
                                    animatedOffsetPx.animateTo(
                                        targetValue = 0f,
                                        animationSpec = tween(durationMillis = 220)
                                    )
                                    dragOffsetPx = 0f
                                }
                            }
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        displayPreviousSong?.let { previewSong ->
            PlayerArtworkHero(
                song = previewSong,
                darkTheme = darkTheme,
                artworkStyle = artworkStyle,
                coverSize = coverSize,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (visibleOffsetPx - itemSpacingPx).toInt(),
                            y = 0
                        )
                    }
                    .graphicsLayer {
                        alpha = (visibleOffsetPx / itemSpacingPx).coerceIn(0f, 1f)
                    }
            )
        }

        displayNextSong?.let { previewSong ->
            PlayerArtworkHero(
                song = previewSong,
                darkTheme = darkTheme,
                artworkStyle = artworkStyle,
                coverSize = coverSize,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (visibleOffsetPx + itemSpacingPx).toInt(),
                            y = 0
                        )
                    }
                    .graphicsLayer {
                        alpha = ((-visibleOffsetPx) / itemSpacingPx).coerceIn(0f, 1f)
                    }
            )
        }

        PlayerArtworkHero(
            song = song,
            darkTheme = darkTheme,
            artworkStyle = artworkStyle,
            artworkRotationController = artworkRotationController,
            playbackActiveState = isPlayingState,
            coverSize = coverSize,
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = visibleOffsetPx.toInt(),
                        y = 0
                    )
                }
                .graphicsLayer {
                    alpha = currentArtworkAlpha
                }
        )
    }
}

@Composable
private fun VideoContentPanel(
    song: Song,
    player: Player?,
    darkTheme: Boolean,
    isVideoAvailable: Boolean,
    isVideoFullscreen: Boolean,
    showInlineVideoPlayer: Boolean,
    showArtworkPlaceholder: Boolean,
    coverSize: Dp,
    showFullscreenButton: Boolean,
    onVideoFocus: () -> Unit,
    onToggleVideoFullscreen: () -> Unit
) {
    val panelHeight = ((coverSize * 1.18f) * 9f / 16f).coerceIn(180.dp, 320.dp)
    val focusInteractionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(panelHeight),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(panelHeight)
                .clickable(
                    interactionSource = focusInteractionSource,
                    indication = null,
                    onClick = onVideoFocus
                )
        ) {
            if (!isVideoAvailable) {
                PlayerArtworkHero(
                    song = song,
                    darkTheme = darkTheme,
                    artworkStyle = PlayerArtworkStyle.ROUNDED_SQUARE,
                    coverSize = coverSize,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .graphicsLayer {
                            alpha = if (isVideoAvailable) 0.26f else 0.9f
                        }
                )
            } else if (showArtworkPlaceholder) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.96f))
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.22f))
                )
            }
            if (showInlineVideoPlayer && player != null && isVideoAvailable) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { context ->
                        createTexturePlayerView(
                            context = context,
                            player = player,
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        )
                    },
                    update = { view ->
                        view.setPlayer(player)
                        view.setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                        view.setKeepContentOnPlayerReset(true)
                    }
                )
            }
            if (player != null && isVideoAvailable && showFullscreenButton) {
                IconButton(
                    onClick = onToggleVideoFullscreen,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Fullscreen,
                        contentDescription = "进入视频全屏",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun FullscreenVideoOverlay(
    state: FullscreenVideoOverlayState,
    player: Player?,
    isPlayingState: State<Boolean>,
    progressState: State<Float>,
    durationSeconds: Int,
    onToggleVideoFullscreen: () -> Unit,
    onSeekToProgress: (Float) -> Unit,
    onPlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    if (state == FullscreenVideoOverlayState.HIDDEN) return

    var controlsVisible by remember(state) {
        mutableStateOf(state == FullscreenVideoOverlayState.FULLSCREEN)
    }
    val isPlaying by isPlayingState
    val progress by progressState
    var draggedProgress by remember { mutableStateOf<Float?>(null) }
    val controlsAlpha = if (
        state == FullscreenVideoOverlayState.FULLSCREEN && controlsVisible
    ) {
        1f
    } else {
        0f
    }

    LaunchedEffect(state, controlsVisible) {
        if (state != FullscreenVideoOverlayState.FULLSCREEN || !controlsVisible) return@LaunchedEffect
        delay(2400)
        controlsVisible = false
    }

    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    var gestureHint by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(gestureHint) {
        if (gestureHint == null) return@LaunchedEffect
        delay(1200)
        gestureHint = null
    }
    val maxVolume = remember(audioManager) {
        audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 1
    }
    var volumeRatio by remember(audioManager) {
        mutableStateOf(
            audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC)?.toFloat()?.div(maxVolume.toFloat()) ?: 0.5f
        )
    }
    var brightnessRatio by remember(activity) {
        mutableStateOf(
            activity?.window?.attributes?.screenBrightness
                ?.takeIf { it in 0f..1f }
                ?: 0.5f
        )
    }
    val originalWindowBrightness = remember(state, activity) {
        if (state == FullscreenVideoOverlayState.FULLSCREEN) {
            activity?.window?.attributes?.screenBrightness
        } else {
            null
        }
    }
    val elapsedSeconds = (durationSeconds * (draggedProgress ?: progress).coerceIn(0f, 1f)).toInt()
    val toggleControlsInteractionSource = remember { MutableInteractionSource() }
    DisposableEffect(state, activity, originalWindowBrightness) {
        onDispose {
            if (state == FullscreenVideoOverlayState.FULLSCREEN) {
                activity?.window?.let { window ->
                    window.attributes = window.attributes.apply {
                        screenBrightness = originalWindowBrightness ?: -1f
                    }
                }
            }
        }
    }

    BackHandler(enabled = state == FullscreenVideoOverlayState.FULLSCREEN, onBack = onToggleVideoFullscreen)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (player != null) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    createTexturePlayerView(
                        context = context,
                        player = player,
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    )
                },
                update = { view ->
                    view.setPlayer(player)
                    view.setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                    view.setKeepContentOnPlayerReset(true)
                }
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 188.dp)
                .clickable(
                    enabled = state == FullscreenVideoOverlayState.FULLSCREEN,
                    interactionSource = toggleControlsInteractionSource,
                    indication = null
                ) {
                    controlsVisible = !controlsVisible
                }
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(0.3f)
                        .fillMaxHeight()
                        .pointerInput(state) {
                            if (state != FullscreenVideoOverlayState.FULLSCREEN) return@pointerInput
                            detectVerticalDragGestures(
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    val delta = (-dragAmount / size.height).coerceIn(-1f, 1f)
                                    brightnessRatio = (brightnessRatio + delta).coerceIn(0.05f, 1f)
                                    activity?.window?.let { window ->
                                        window.attributes = window.attributes.apply {
                                            screenBrightness = brightnessRatio
                                        }
                                    }
                                    gestureHint = "亮度 ${(brightnessRatio * 100).toInt()}%"
                                }
                            )
                        }
                )
                Spacer(
                    modifier = Modifier
                        .weight(0.4f)
                        .fillMaxHeight()
                )
                Box(
                    modifier = Modifier
                        .weight(0.3f)
                        .fillMaxHeight()
                        .pointerInput(state) {
                            if (state != FullscreenVideoOverlayState.FULLSCREEN) return@pointerInput
                            detectVerticalDragGestures(
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    val delta = (-dragAmount / size.height).coerceIn(-1f, 1f)
                                    volumeRatio = (volumeRatio + delta).coerceIn(0f, 1f)
                                    audioManager?.setStreamVolume(
                                        AudioManager.STREAM_MUSIC,
                                        (maxVolume * volumeRatio).toInt().coerceIn(0, maxVolume),
                                        0
                                    )
                                    gestureHint = "音量 ${(volumeRatio * 100).toInt()}%"
                                }
                            )
                        }
                )
            }
        }
        gestureHint?.let { hint ->
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(text = hint, color = Color.White)
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.48f)
                    )
                )
                .graphicsLayer {
                    alpha = controlsAlpha
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 56.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Slider(
                    value = (draggedProgress ?: progress).coerceIn(0f, 1f),
                    onValueChange = { draggedProgress = it },
                    onValueChangeFinished = {
                        draggedProgress?.let(onSeekToProgress)
                        draggedProgress = null
                    },
                    enabled = controlsVisible && state == FullscreenVideoOverlayState.FULLSCREEN,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = formatTime(elapsedSeconds), color = Color.White.copy(alpha = 0.82f), fontSize = 12.sp)
                    Text(text = formatTime(durationSeconds), color = Color.White.copy(alpha = 0.82f), fontSize = 12.sp)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IconButton(
                            onClick = onPrev,
                            enabled = controlsVisible && state == FullscreenVideoOverlayState.FULLSCREEN
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipPrevious,
                                contentDescription = "播放上一曲",
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        IconButton(
                            onClick = onPlayPause,
                            enabled = controlsVisible && state == FullscreenVideoOverlayState.FULLSCREEN,
                            modifier = Modifier.size(72.dp)
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "暂停播放" else "继续播放",
                                tint = Color.White,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                        IconButton(
                            onClick = onNext,
                            enabled = controlsVisible && state == FullscreenVideoOverlayState.FULLSCREEN
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipNext,
                                contentDescription = "播放下一曲",
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onToggleVideoFullscreen,
                        enabled = controlsVisible && state == FullscreenVideoOverlayState.FULLSCREEN
                    ) {
                        Icon(
                            imageVector = Icons.Default.FullscreenExit,
                            contentDescription = "退出视频全屏",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerBackgroundLayer(
    song: Song,
    darkTheme: Boolean,
    backgroundStyle: PlayerBackgroundStyle,
    backgroundTop: Color,
    backgroundMid: Color,
    backgroundBottom: Color,
    glowColor: Color,
    glowCenterX: Float,
    glowCenterY: Float,
    glowRadiusPx: Float
) {
    when (backgroundStyle) {
        PlayerBackgroundStyle.DYNAMIC_PALETTE -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(backgroundTop, backgroundMid, backgroundBottom)
                        )
                    )
            )
        }

        PlayerBackgroundStyle.BLURRED_COVER -> {
            SongArtwork(
                coverUrl = song.coverUrl,
                darkTheme = darkTheme,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(38.dp),
                shape = RoundedCornerShape(0.dp),
                iconSize = 140.dp
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = if (darkTheme) 0.16f else 0.10f),
                                backgroundMid.copy(alpha = if (darkTheme) 0.62f else 0.42f),
                                backgroundBottom.copy(alpha = if (darkTheme) 0.82f else 0.56f)
                            )
                        )
                    )
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        glowColor.copy(alpha = if (darkTheme) 0.54f else 0.42f),
                        Color.Transparent
                    ),
                    center = Offset(glowCenterX, glowCenterY),
                    radius = glowRadiusPx
                )
            )
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        backgroundBottom.copy(alpha = if (darkTheme) 0.18f else 0.10f),
                        backgroundBottom.copy(alpha = if (darkTheme) 0.42f else 0.24f)
                    )
                )
            )
    )
}

@Composable
private fun ChapterMarkersOverlay(
    chapters: List<BiliChapter>,
    durationSeconds: Int,
    markerColor: Color,
    modifier: Modifier = Modifier
) {
    val durationMillis = durationSeconds * 1000L
    if (chapters.size <= 1 || durationMillis <= 0L) return
    Canvas(modifier = modifier.height(20.dp)) {
        val usableChapters = chapters.drop(1)
        usableChapters.forEach { chapter ->
            val ratio = (chapter.startMillis.toFloat() / durationMillis.toFloat()).coerceIn(0f, 1f)
            drawCircle(
                color = markerColor,
                radius = 2.8.dp.toPx(),
                center = Offset(x = size.width * ratio, y = size.height / 2f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MinimalSliderThumb(
    color: Color,
    interactionSource: MutableInteractionSource
) {
    SliderDefaults.Thumb(
        interactionSource = interactionSource,
        colors = SliderDefaults.colors(thumbColor = color),
        thumbSize = DpSize(15.dp, 15.dp)
    )
}

@Composable
private fun PlayerArtworkHero(
    song: Song,
    darkTheme: Boolean,
    artworkStyle: PlayerArtworkStyle,
    artworkRotationController: ArtworkRotationController? = null,
    playbackActiveState: State<Boolean>? = null,
    coverSize: Dp,
    modifier: Modifier = Modifier
) {
    when (artworkStyle) {
        PlayerArtworkStyle.ROUNDED_SQUARE -> Box(
            modifier = modifier
                .size(coverSize)
                .shadow(22.dp, RoundedCornerShape(percent = 6))
                .clip(RoundedCornerShape(percent = 6))
                .background(if (darkTheme) Zinc800 else Color(0xFFF9F9FA)),
            contentAlignment = Alignment.Center
        ) {
            SongArtwork(
                coverUrl = song.coverUrl,
                darkTheme = darkTheme,
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(percent = 6),
                iconSize = (coverSize * 0.45f).coerceIn(96.dp, 150.dp)
            )
        }

        PlayerArtworkStyle.ROTATING_DISC -> RotatingPlayerArtworkHero(
            song = song,
            darkTheme = darkTheme,
            artworkRotationController = artworkRotationController,
            playbackActiveState = playbackActiveState,
            coverSize = coverSize,
            modifier = modifier
        )
    }
}

@Composable
private fun RotatingPlayerArtworkHero(
    song: Song,
    darkTheme: Boolean,
    artworkRotationController: ArtworkRotationController?,
    playbackActiveState: State<Boolean>?,
    coverSize: Dp,
    modifier: Modifier = Modifier
) {
    val rotationDegrees = rememberPlaybackArtworkRotationDegrees(
        controller = artworkRotationController.takeIf { playbackActiveState != null },
        rotationKey = song.stableKey
    )
    Box(
        modifier = modifier
            .size(coverSize)
            .shadow(28.dp, CircleShape)
            .clip(CircleShape)
            .background(if (darkTheme) Zinc800 else Color(0xFFF9F9FA)),
        contentAlignment = Alignment.Center
    ) {
        SongArtwork(
            coverUrl = song.coverUrl,
            darkTheme = darkTheme,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = rotationDegrees },
            shape = CircleShape,
            iconSize = (coverSize * 0.40f).coerceIn(88.dp, 144.dp)
        )
    }
}

@Composable
private fun rememberPlayerArtworkPalette(
    coverUrl: String?,
    darkTheme: Boolean
): PlayerArtworkPalette {
    val context = LocalContext.current
    val imageLoader = LocalArtworkImageLoader.current
    val cachedPalette = remember(coverUrl, darkTheme) {
        ArtworkPaletteProvider.cachedPlayerPalette(
            coverUrl = coverUrl,
            darkTheme = darkTheme
        )
    }
    return produceState(
        initialValue = cachedPalette ?: PlayerArtworkPalette.fallback(darkTheme),
        key1 = coverUrl,
        key2 = darkTheme,
        key3 = imageLoader
    ) {
        value = ArtworkPaletteProvider.playerPalette(
            context = context,
            imageLoader = imageLoader,
            coverUrl = coverUrl,
            darkTheme = darkTheme
        )
    }.value
}

private fun blendColors(
    first: Color,
    second: Color,
    ratio: Float
): Color = Color(
    androidx.core.graphics.ColorUtils.blendARGB(
        first.toArgb(),
        second.toArgb(),
        ratio.coerceIn(0f, 1f)
    )
)

@Composable
fun PlayerCommentsPage(
    song: Song,
    darkTheme: Boolean,
    onBack: () -> Unit
) {
    val primaryContentColor = if (darkTheme) Color.White.copy(alpha = 0.96f) else Color(0xFF1C1C1C)
    val secondaryContentColor = if (darkTheme) Zinc400 else Color(0xFF6B7280)
    GradientBackground(darkTheme = darkTheme, modifier = Modifier.fillMaxSize()) {
        PlayerCommentsContent(
            song = song,
            darkTheme = darkTheme,
            primaryContentColor = primaryContentColor,
            secondaryContentColor = secondaryContentColor,
            accentColor = Pink500,
            dividerColor = if (darkTheme) {
                Color.White.copy(alpha = 0.14f)
            } else {
                Color.Black.copy(alpha = 0.14f)
            },
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(16.dp),
            onBack = onBack
        )
    }
}

@Composable
private fun PlayerCommentsContent(
    song: Song,
    darkTheme: Boolean,
    primaryContentColor: Color,
    secondaryContentColor: Color,
    accentColor: Color,
    dividerColor: Color,
    modifier: Modifier = Modifier,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    val density = LocalDensity.current
    val bottomInset = with(density) {
        WindowInsets.navigationBars.getBottom(this).toDp()
    }
    val bottomContentPadding = bottomInset + 18.dp
    var commentsLoading by remember(song.stableKey) { mutableStateOf(true) }
    var loadingMore by remember(song.stableKey) { mutableStateOf(false) }
    var hasMore by remember(song.stableKey) { mutableStateOf(false) }
    var currentPage by remember(song.stableKey) { mutableIntStateOf(0) }
    val comments = remember(song.stableKey) { mutableStateListOf<BiliComment>() }
    val expandedRootIds = remember(song.stableKey) { mutableStateListOf<Long>() }
    var loadingReplyRootId by remember(song.stableKey) { mutableStateOf<Long?>(null) }
    val replyPageByRootId = remember(song.stableKey) { mutableStateMapOf<Long, Int>() }
    val replyHasMoreByRootId = remember(song.stableKey) { mutableStateMapOf<Long, Boolean>() }
    val repliesByRootId = remember(song.stableKey) { mutableStateMapOf<Long, List<BiliComment>>() }

    fun updateRootReplies(rootId: Long, replies: List<BiliComment>) {
        comments.replaceAll { comment ->
            if (comment.id == rootId) {
                comment.copy(replies = replies)
            } else {
                comment
            }
        }
    }

    suspend fun loadCommentPage(page: Int, append: Boolean) {
        val streamInfo = song.streamInfo ?: return
        if (append) {
            loadingMore = true
        } else {
            commentsLoading = true
        }
        runCatching {
            BiliIntegration.getComments(streamInfo = streamInfo, page = page)
        }.onSuccess { result ->
            if (!append) comments.clear()
            comments.addAll(result.comments)
            currentPage = result.page
            hasMore = result.hasMore
        }.onFailure {
            if (!append) comments.clear()
            hasMore = false
        }
        commentsLoading = false
        loadingMore = false
    }

    suspend fun loadReplies(rootId: Long, page: Int, append: Boolean) {
        val streamInfo = song.streamInfo ?: return
        loadingReplyRootId = rootId
        runCatching {
            BiliIntegration.getCommentReplies(
                streamInfo = streamInfo,
                rootId = rootId,
                page = page
            )
        }.onSuccess { result ->
            val mergedReplies = if (append) {
                repliesByRootId[rootId].orEmpty() + result.comments
            } else {
                result.comments
            }
            repliesByRootId[rootId] = mergedReplies
            replyPageByRootId[rootId] = result.page
            replyHasMoreByRootId[rootId] = result.hasMore
            updateRootReplies(rootId, mergedReplies)
        }.onFailure {
            if (!append) {
                repliesByRootId[rootId] = emptyList()
                replyHasMoreByRootId[rootId] = false
                updateRootReplies(rootId, emptyList())
            }
        }
        loadingReplyRootId = null
    }

    LaunchedEffect(song.stableKey) {
        comments.clear()
        currentPage = 0
        hasMore = false
        expandedRootIds.clear()
        replyPageByRootId.clear()
        replyHasMoreByRootId.clear()
        repliesByRootId.clear()
        loadCommentPage(page = 1, append = false)
    }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    CollapseArrowIcon,
                    contentDescription = "返回评论区",
                    tint = primaryContentColor
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "评论区",
                    fontWeight = FontWeight.SemiBold,
                    color = primaryContentColor
                )
                Text(
                    text = song.title,
                    color = secondaryContentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        when {
            commentsLoading -> {
                Text(
                    text = "正在读取评论…",
                    color = secondaryContentColor
                )
            }

            comments.isEmpty() -> {
                Text(
                    text = "当前没有读取到评论内容",
                    color = secondaryContentColor
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = bottomContentPadding)
                ) {
                    items(comments, key = { it.id }) { comment ->
                        Column(modifier = Modifier.fillMaxWidth()) {
                            CommentCard(
                                comment = comment,
                                darkTheme = darkTheme,
                                onCopy = { text ->
                                    clipboardManager.setText(AnnotatedString(text))
                                }
                            )
                            if (comment.replyCount > 0) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (expandedRootIds.contains(comment.id)) {
                                        if (replyHasMoreByRootId[comment.id] == true) {
                                            "继续查看回复"
                                        } else {
                                            "收起回复"
                                        }
                                    } else {
                                        "展开 ${comment.replyCount} 条回复"
                                    },
                                    color = accentColor,
                                    fontSize = 13.sp,
                                    modifier = Modifier.clickable {
                                        if (expandedRootIds.contains(comment.id)) {
                                            if (replyHasMoreByRootId[comment.id] == true && loadingReplyRootId != comment.id) {
                                                val nextPage = (replyPageByRootId[comment.id] ?: 1) + 1
                                                scope.launch {
                                                    loadReplies(rootId = comment.id, page = nextPage, append = true)
                                                }
                                            } else {
                                                expandedRootIds.remove(comment.id)
                                            }
                                        } else {
                                            expandedRootIds.add(comment.id)
                                            if (repliesByRootId[comment.id].isNullOrEmpty()) {
                                                scope.launch {
                                                    loadReplies(rootId = comment.id, page = 1, append = false)
                                                }
                                            }
                                        }
                                    }
                                )
                                if (expandedRootIds.contains(comment.id)) {
                                    val nestedReplies = repliesByRootId[comment.id].orEmpty()
                                    if (nestedReplies.isEmpty() && loadingReplyRootId != comment.id) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "正在读取回复…",
                                            color = secondaryContentColor,
                                            fontSize = 12.sp
                                        )
                                    }
                                    nestedReplies.forEach { reply ->
                                        Spacer(modifier = Modifier.height(10.dp))
                                        CommentCard(
                                            comment = reply,
                                            darkTheme = darkTheme,
                                            onCopy = { text ->
                                                clipboardManager.setText(AnnotatedString(text))
                                            },
                                            indentLevel = 1
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(
                                color = dividerColor,
                                thickness = 1.dp
                            )
                        }
                    }
                    if (hasMore) {
                        item("loadMoreComments") {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (loadingMore) "正在加载更多评论…" else "加载更多评论",
                                color = accentColor,
                                modifier = Modifier.clickable(enabled = !loadingMore) {
                                    if (loadingMore) return@clickable
                                    scope.launch {
                                        loadCommentPage(page = currentPage + 1, append = true)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerCommentsOverlay(
    visible: Boolean,
    song: Song,
    darkTheme: Boolean,
    panelContainerColor: Color,
    primaryContentColor: Color,
    secondaryContentColor: Color,
    accentColor: Color,
    onDismiss: () -> Unit
) {
    val overlayInteractionSource = remember { MutableInteractionSource() }
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            initialOffsetY = { fullHeight -> fullHeight },
            animationSpec = tween(durationMillis = 260)
        ) + fadeIn(animationSpec = tween(durationMillis = 220)),
        exit = slideOutVertically(
            targetOffsetY = { fullHeight -> fullHeight },
            animationSpec = tween(durationMillis = 240)
        ) + fadeOut(animationSpec = tween(durationMillis = 180))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(panelContainerColor)
                    .clickable(
                        interactionSource = overlayInteractionSource,
                        indication = null,
                        onClick = {}
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .statusBarsPadding()
            ) {
                PlayerCommentsContent(
                    song = song,
                    darkTheme = darkTheme,
                    primaryContentColor = primaryContentColor,
                    secondaryContentColor = secondaryContentColor,
                    accentColor = accentColor,
                    dividerColor = secondaryContentColor.copy(alpha = if (darkTheme) 0.18f else 0.12f),
                    modifier = Modifier.fillMaxSize(),
                    onBack = onDismiss
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CommentCard(
    comment: BiliComment,
    darkTheme: Boolean,
    onCopy: (String) -> Unit = {},
    indentLevel: Int = 0
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (indentLevel * 18).dp)
    ) {
        Text(
            text = comment.authorName,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = comment.message,
            modifier = Modifier.combinedClickable(
                onClick = {},
                onLongClick = {
                    if (comment.message.isNotBlank()) {
                        onCopy(comment.message)
                    }
                }
            )
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (comment.replyCount > 0) {
                    "赞 ${comment.likeCount} · 回复 ${comment.replyCount}"
                } else {
                    "赞 ${comment.likeCount}"
                },
                color = if (darkTheme) Zinc400 else Color(0xFF6B7280),
                fontSize = 12.sp
            )
            if (comment.publishTimeText.isNotBlank()) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "复制",
                        color = if (darkTheme) Pink500 else Color(0xFFDB2777),
                        fontSize = 12.sp,
                        modifier = Modifier.clickable {
                            if (comment.message.isNotBlank()) {
                                onCopy(comment.message)
                            }
                        }
                    )
                    Text(
                        text = comment.publishTimeText,
                        color = if (darkTheme) Zinc400 else Color(0xFF6B7280),
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun ChapterBottomSheet(
    chapters: List<BiliChapter>,
    chaptersLoading: Boolean,
    currentPositionMillis: Long,
    primaryContentColor: Color,
    secondaryContentColor: Color,
    accentColor: Color,
    sheetContainerColor: Color,
    darkTheme: Boolean,
    onDismiss: () -> Unit,
    onSelectChapter: (BiliChapter) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = sheetContainerColor,
        scrimColor = Color.Transparent,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = "章节",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = primaryContentColor
            )
            Spacer(modifier = Modifier.height(12.dp))
            when {
                chaptersLoading -> {
                    Text(
                        text = "正在读取章节…",
                        color = secondaryContentColor
                    )
                }

                chapters.isEmpty() -> {
                    Text(
                        text = "当前视频没有可切换的章节",
                        color = secondaryContentColor
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp),
                        verticalArrangement = Arrangement.Top
                    ) {
                        items(chapters, key = { it.title + it.startMillis }) { chapter ->
                            val isCurrent = currentPositionMillis >= chapter.startMillis &&
                                (chapter.endMillis == null || currentPositionMillis < chapter.endMillis)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectChapter(chapter) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = chapter.title,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isCurrent) accentColor else primaryContentColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = formatTime((chapter.startMillis / 1000L).toInt()),
                                            fontSize = 12.sp,
                                            color = secondaryContentColor
                                        )
                                    }
                                    if (isCurrent) {
                                        Text(
                                            text = "当前",
                                            color = accentColor,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                HorizontalDivider(
                                    color = secondaryContentColor.copy(alpha = if (darkTheme) 0.16f else 0.12f)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun QueueBottomSheet(
    queue: List<Song>,
    currentSong: Song,
    primaryContentColor: Color,
    secondaryContentColor: Color,
    accentColor: Color,
    sheetContainerColor: Color,
    darkTheme: Boolean,
    onDismiss: () -> Unit,
    onSelectSong: (Song) -> Unit
) {
    val listState = rememberLazyListState()
    LaunchedEffect(queue, currentSong.stableKey) {
        val currentIndex = queue.indexOfFirst { it.isSameMedia(currentSong) }
        if (currentIndex >= 0) {
            listState.scrollToItem(currentIndex)
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = sheetContainerColor,
        scrimColor = Color.Transparent,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = "播放列表",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = primaryContentColor
            )
            Spacer(modifier = Modifier.height(12.dp))
            if (queue.isEmpty()) {
                Text(
                    text = "当前没有可显示的播放队列",
                    color = secondaryContentColor
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.Top
                ) {
                    items(queue, key = { it.stableKey }) { queuedSong ->
                        val isCurrent = queuedSong.isSameMedia(currentSong)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectSong(queuedSong) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = queuedSong.title,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isCurrent) accentColor else primaryContentColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = queuedSong.artist,
                                        fontSize = 12.sp,
                                        color = secondaryContentColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isCurrent) {
                                    Text(
                                        text = "当前",
                                        color = accentColor,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            HorizontalDivider(
                                color = secondaryContentColor.copy(alpha = if (darkTheme) 0.16f else 0.12f)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AudioQualityBottomSheet(
    currentAudioQualityLabel: String?,
    options: List<BiliAudioQualityOption>,
    isLoading: Boolean,
    primaryContentColor: Color,
    secondaryContentColor: Color,
    accentColor: Color,
    sheetContainerColor: Color,
    darkTheme: Boolean,
    onDismiss: () -> Unit,
    onSelectQuality: (BiliAudioQualityOption) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = sheetContainerColor,
        tonalElevation = 0.dp,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .padding(bottom = 18.dp)
        ) {
            Text(
                text = "音质选择",
                color = primaryContentColor,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = currentAudioQualityLabel?.let { "当前：$it" } ?: "切换后对后续播放全局生效",
                color = secondaryContentColor,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(14.dp))
            when {
                isLoading -> {
                    Text(
                        text = "正在读取音质选项…",
                        color = secondaryContentColor,
                        fontSize = 14.sp
                    )
                }

                options.isEmpty() -> {
                    Text(
                        text = "当前没有可切换的音质选项",
                        color = secondaryContentColor,
                        fontSize = 14.sp
                    )
                }

                else -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        options.forEach { option ->
                            val selected = option.label == currentAudioQualityLabel
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onSelectQuality(option) }
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = option.label,
                                    modifier = Modifier.weight(1f),
                                    color = if (selected) accentColor else primaryContentColor,
                                    fontSize = 15.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                                Text(
                                    text = "${option.bandwidth / 1000} kbps",
                                    color = secondaryContentColor,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaybackSpeedBottomSheet(
    currentPlaybackSpeed: Float,
    playbackSpeedPitchFollowsSpeed: Boolean,
    primaryContentColor: Color,
    secondaryContentColor: Color,
    accentColor: Color,
    sheetContainerColor: Color,
    onDismiss: () -> Unit,
    onTogglePitchMode: (Boolean) -> Unit,
    onSelectSpeed: (Float) -> Unit
) {
    var customSpeed by remember(currentPlaybackSpeed) {
        mutableStateOf(currentPlaybackSpeed.coerceIn(0.7f, 2f))
    }
    val speedOptions = remember {
        buildList {
            add(0.9f)
            add(1.0f)
            add(1.2f)
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = sheetContainerColor,
        tonalElevation = 0.dp,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .padding(bottom = 18.dp)
        ) {
            Text(
                text = "播放速度",
                color = primaryContentColor,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "当前：${formatPlaybackSpeedLabel(currentPlaybackSpeed)}，MV 会尽量跟随当前倍速",
                color = secondaryContentColor,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(primaryContentColor.copy(alpha = 0.05f))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "音调随倍速变化",
                        color = primaryContentColor,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (playbackSpeedPitchFollowsSpeed) {
                            "开启后声音音调会跟着升高或降低"
                        } else {
                            "关闭后只改变播放速度，尽量保持原音调"
                        },
                        color = secondaryContentColor,
                        fontSize = 12.sp
                    )
                }
                Switch(
                    checked = playbackSpeedPitchFollowsSpeed,
                    onCheckedChange = onTogglePitchMode
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(primaryContentColor.copy(alpha = 0.05f))
                    .padding(horizontal = 14.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "自定义倍速",
                        modifier = Modifier.weight(1f),
                        color = primaryContentColor,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = formatPlaybackSpeedLabel(customSpeed),
                        color = accentColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Slider(
                    value = customSpeed,
                    onValueChange = { value ->
                        customSpeed = ((kotlin.math.round(value * 20f)) / 20f).coerceIn(0.7f, 2f)
                    },
                    valueRange = 0.7f..2f,
                    colors = SliderDefaults.colors(
                        thumbColor = accentColor,
                        activeTrackColor = accentColor,
                        inactiveTrackColor = secondaryContentColor.copy(alpha = 0.24f)
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "恢复 1.0x",
                        color = if (kotlin.math.abs(customSpeed - 1.0f) < 0.01f) {
                            secondaryContentColor
                        } else {
                            accentColor
                        },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable(
                            enabled = kotlin.math.abs(customSpeed - 1.0f) >= 0.01f
                        ) {
                            customSpeed = 1.0f
                        }
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "应用",
                        color = accentColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable {
                            onSelectSpeed(customSpeed)
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                speedOptions.forEach { speed ->
                    val selected = kotlin.math.abs(speed - currentPlaybackSpeed) < 0.01f
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectSpeed(speed) }
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatPlaybackSpeedLabel(speed),
                            modifier = Modifier.weight(1f),
                            color = if (selected) accentColor else primaryContentColor,
                            fontSize = 15.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                        if (selected) {
                            Text(
                                text = "当前",
                                color = accentColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
