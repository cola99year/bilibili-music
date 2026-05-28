package com.codex.musicprototype

import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerPage(
    song: Song,
    progress: Float,
    isPlaying: Boolean,
    isFavorite: Boolean,
    playbackMode: PlaybackMode,
    playerContentMode: PlayerContentMode,
    artworkStyle: PlayerArtworkStyle,
    backgroundStyle: PlayerBackgroundStyle,
    artworkRotationDegrees: Float,
    darkTheme: Boolean,
    videoPlayer: Player? = null,
    isVideoAvailable: Boolean = false,
    isVideoFullscreen: Boolean = false,
    onBack: () -> Unit,
    chapters: List<BiliChapter>,
    chaptersLoading: Boolean,
    currentAudioQualityLabel: String?,
    audioQualityOptions: List<BiliAudioQualityOption>,
    audioQualityOptionsLoading: Boolean,
    playQueue: List<Song>,
    onTogglePlayerContentMode: () -> Unit,
    onToggleVideoFullscreen: () -> Unit,
    onSelectChapter: (BiliChapter) -> Unit,
    onSelectQueueSong: (Song) -> Unit,
    onOpenComments: () -> Unit,
    onOpenAudioQualitySheet: () -> Unit,
    onDismissAudioQualitySheet: () -> Unit,
    onSelectAudioQuality: (BiliAudioQualityOption) -> Unit,
    onToggleFavorite: () -> Unit,
    onProgressChange: (Float) -> Unit,
    onPlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onTogglePlaybackMode: () -> Unit
) {
    BackHandler(onBack = onBack)

    val elapsed = (song.durationSeconds * progress).toInt()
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
                Spacer(modifier = Modifier.weight(1f))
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
                artworkRotationDegrees = artworkRotationDegrees,
                coverSize = coverSize,
                compactWindow = compactWindow,
                sectionSpacing = sectionSpacing,
                titleHeight = titleHeight,
                titleLineHeight = titleLineHeight,
                primaryContentColor = primaryContentColor,
                secondaryContentColor = secondaryContentColor,
                playerContentMode = playerContentMode,
                videoPlayer = videoPlayer,
                isVideoAvailable = isVideoAvailable,
                isVideoFullscreen = isVideoFullscreen,
                titleScrollState = titleScrollState,
                onTitleOverflowChange = { titleOverflow = it },
                onTogglePlayerContentMode = onTogglePlayerContentMode,
                onToggleVideoFullscreen = onToggleVideoFullscreen
            )

            Spacer(modifier = Modifier.height(if (compactWindow) 4.dp else 8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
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
            Box(modifier = Modifier.fillMaxWidth()) {
                val progressInteractionSource = remember { MutableInteractionSource() }
                Slider(
                    value = progress.coerceIn(0f, 1f),
                    onValueChange = onProgressChange,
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
                    durationSeconds = song.durationSeconds,
                    markerColor = progressTrackColor.copy(alpha = 0.94f),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatTime(elapsed),
                    color = progressTimeColor,
                    fontSize = 12.sp
                )
                Text(
                    text = formatTime(song.durationSeconds),
                    color = progressTimeColor,
                    fontSize = 12.sp
                )
            }
            Spacer(modifier = Modifier.height(if (compactWindow) 8.dp else 12.dp))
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
    }

    if (showChapterSheet) {
        ChapterBottomSheet(
            chapters = chapters,
            chaptersLoading = chaptersLoading,
            currentPositionMillis = elapsed * 1000L,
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

    if (playerContentMode == PlayerContentMode.VIDEO && isVideoFullscreen) {
        FullscreenVideoOverlay(
            player = videoPlayer,
            onToggleVideoFullscreen = onToggleVideoFullscreen
        )
    }
}

@Composable
private fun PlayerTopSection(
    modifier: Modifier = Modifier,
    song: Song,
    darkTheme: Boolean,
    artworkStyle: PlayerArtworkStyle,
    artworkRotationDegrees: Float,
    coverSize: Dp,
    compactWindow: Boolean,
    sectionSpacing: Dp,
    titleHeight: Dp,
    titleLineHeight: androidx.compose.ui.unit.TextUnit,
    primaryContentColor: Color,
    secondaryContentColor: Color,
    playerContentMode: PlayerContentMode,
    videoPlayer: Player?,
    isVideoAvailable: Boolean,
    isVideoFullscreen: Boolean,
    titleScrollState: androidx.compose.foundation.ScrollState,
    onTitleOverflowChange: (Boolean) -> Unit,
    onTogglePlayerContentMode: () -> Unit,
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
                    PlayerArtworkHero(
                        song = song,
                        darkTheme = darkTheme,
                        artworkStyle = artworkStyle,
                        artworkRotationDegrees = artworkRotationDegrees,
                        coverSize = coverSize,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                PlayerContentMode.VIDEO -> VideoContentPanel(
                    song = song,
                    player = videoPlayer,
                    darkTheme = darkTheme,
                    isVideoAvailable = isVideoAvailable,
                    isVideoFullscreen = isVideoFullscreen,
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
            Text(
                text = song.artist,
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.titleMedium,
                color = secondaryContentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(metadataBottomPadding))
        }
    }
}

@Composable
private fun VideoContentPanel(
    song: Song,
    player: Player?,
    darkTheme: Boolean,
    isVideoAvailable: Boolean,
    isVideoFullscreen: Boolean,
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
            PlayerArtworkHero(
                song = song,
                darkTheme = darkTheme,
                artworkStyle = PlayerArtworkStyle.ROUNDED_SQUARE,
                artworkRotationDegrees = 0f,
                coverSize = coverSize,
                modifier = Modifier
                    .align(Alignment.Center)
                    .graphicsLayer {
                        alpha = if (isVideoAvailable && player != null) 0.26f else 0.9f
                    }
            )
            if (!isVideoFullscreen && player != null && isVideoAvailable) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { context ->
                        PlayerView(context).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            setPlayer(player)
                            setUseController(false)
                            setResizeMode(AspectRatioFrameLayout.RESIZE_MODE_ZOOM)
                            setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                            setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                            setKeepContentOnPlayerReset(true)
                            useArtwork = false
                        }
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
    player: Player?,
    onToggleVideoFullscreen: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (player != null) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    PlayerView(context).apply {
                        setPlayer(player)
                        setUseController(false)
                        setResizeMode(AspectRatioFrameLayout.RESIZE_MODE_FIT)
                        setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                        setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                        setKeepContentOnPlayerReset(true)
                    }
                },
                update = { view ->
                    view.setPlayer(player)
                    view.setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                    view.setKeepContentOnPlayerReset(true)
                }
            )
        }
        IconButton(
            onClick = onToggleVideoFullscreen,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
        ) {
            Icon(
                imageVector = Icons.Default.FullscreenExit,
                contentDescription = "退出视频全屏",
                tint = Color.White
            )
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
    artworkRotationDegrees: Float,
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
            rotationDegrees = artworkRotationDegrees,
            coverSize = coverSize,
            modifier = modifier
        )
    }
}

@Composable
private fun RotatingPlayerArtworkHero(
    song: Song,
    darkTheme: Boolean,
    rotationDegrees: Float,
    coverSize: Dp,
    modifier: Modifier = Modifier
) {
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
    val scope = rememberCoroutineScope()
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

    GradientBackground(darkTheme = darkTheme, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        CollapseArrowIcon,
                        contentDescription = "返回评论区",
                        tint = if (darkTheme) Color.White else Color(0xFF1C1C1C)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "评论区",
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = song.title,
                        color = if (darkTheme) Zinc400 else Color(0xFF6B7280),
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
                        color = if (darkTheme) Zinc400 else Color(0xFF6B7280)
                    )
                }

                comments.isEmpty() -> {
                    Text(
                        text = "当前没有读取到评论内容",
                        color = if (darkTheme) Zinc400 else Color(0xFF6B7280)
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(comments, key = { it.id }) { comment ->
                            Column(modifier = Modifier.fillMaxWidth()) {
                                CommentCard(
                                    comment = comment,
                                    darkTheme = darkTheme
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
                                        color = if (darkTheme) Pink500 else Pink500,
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
                                                color = if (darkTheme) Zinc400 else Color(0xFF6B7280),
                                                fontSize = 12.sp
                                            )
                                        }
                                        nestedReplies.forEach { reply ->
                                            Spacer(modifier = Modifier.height(10.dp))
                                            CommentCard(
                                                comment = reply,
                                                darkTheme = darkTheme,
                                                indentLevel = 1
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                HorizontalDivider(
                                    color = if (darkTheme) {
                                        Color.White.copy(alpha = 0.14f)
                                    } else {
                                        Color.Black.copy(alpha = 0.14f)
                                    },
                                    thickness = 1.dp
                                )
                            }
                        }
                        if (hasMore) {
                            item("loadMoreComments") {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (loadingMore) "正在加载更多评论…" else "加载更多评论",
                                    color = if (darkTheme) Pink500 else Pink500,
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
}

@Composable
private fun CommentCard(
    comment: BiliComment,
    darkTheme: Boolean,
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
        Text(text = comment.message)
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
                Text(
                    text = comment.publishTimeText,
                    color = if (darkTheme) Zinc400 else Color(0xFF6B7280),
                    fontSize = 12.sp
                )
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
