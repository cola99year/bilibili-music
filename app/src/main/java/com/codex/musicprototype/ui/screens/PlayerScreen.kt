package com.codex.musicprototype

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.NavigateNext
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codex.musicprototype.ui.theme.Pink500
import com.codex.musicprototype.ui.theme.Zinc400
import com.codex.musicprototype.ui.theme.Zinc800
import com.codex.musicprototype.ui.theme.Zinc900
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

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

@Composable
fun PlayerPage(
    song: Song,
    progress: Float,
    isPlaying: Boolean,
    isFavorite: Boolean,
    playbackMode: PlaybackMode,
    modeHint: String?,
    artworkStyle: PlayerArtworkStyle,
    artworkRotationDegrees: Float,
    darkTheme: Boolean,
    onBack: () -> Unit,
    chapters: List<BiliChapter>,
    chaptersLoading: Boolean,
    playQueue: List<Song>,
    onSelectChapter: (BiliChapter) -> Unit,
    onSelectQueueSong: (Song) -> Unit,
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
        targetValue = artworkPalette.primaryContent,
        animationSpec = tween(durationMillis = 650),
        label = "playerPrimaryContent"
    )
    val secondaryContentColor by animateColorAsState(
        targetValue = artworkPalette.secondaryContent,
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
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(backgroundTop, backgroundMid, backgroundBottom)
                )
            )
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

        Box(
            modifier = Modifier
                .matchParentSize()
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
                .matchParentSize()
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
            if (compactWindow) {
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                ) {
                    Spacer(modifier = Modifier.height(12.dp))
                    PlayerArtworkHero(
                        song = song,
                        darkTheme = darkTheme,
                        artworkStyle = artworkStyle,
                        artworkRotationDegrees = artworkRotationDegrees,
                        coverSize = coverSize,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                    Spacer(modifier = Modifier.height(sectionSpacing))
                    Column(
                        modifier = Modifier.fillMaxWidth(),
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
                                    titleOverflow = layoutResult.lineCount > 3 || layoutResult.hasVisualOverflow
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = song.artist,
                            modifier = Modifier.fillMaxWidth(),
                            style = MaterialTheme.typography.titleMedium,
                            color = secondaryContentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    PlayerArtworkHero(
                        song = song,
                        darkTheme = darkTheme,
                        artworkStyle = artworkStyle,
                        artworkRotationDegrees = artworkRotationDegrees,
                        coverSize = coverSize
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Column(
                        modifier = Modifier.fillMaxWidth(),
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
                                    titleOverflow = layoutResult.lineCount > 3 || layoutResult.hasVisualOverflow
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = song.artist,
                            modifier = Modifier.fillMaxWidth(),
                            style = MaterialTheme.typography.titleMedium,
                            color = secondaryContentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (compactWindow) 4.dp else 8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = { showQueueSheet = true }) {
                    Icon(
                        imageVector = Icons.Default.PlaylistPlay,
                        contentDescription = "查看播放列表",
                        tint = secondaryContentColor
                    )
                }
            }
            Slider(
                value = progress.coerceIn(0f, 1f),
                onValueChange = onProgressChange,
                modifier = Modifier.fillMaxWidth(),
                colors = SliderDefaults.colors(
                    thumbColor = progressTrackColor,
                    activeTrackColor = progressTrackColor,
                    inactiveTrackColor = progressInactiveColor
                )
            )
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
                .shadow(22.dp, RoundedCornerShape(percent = 9))
                .clip(RoundedCornerShape(percent = 9))
                .background(if (darkTheme) Zinc800 else Color(0xFFF9F9FA)),
            contentAlignment = Alignment.Center
        ) {
            SongArtwork(
                coverUrl = song.coverUrl,
                darkTheme = darkTheme,
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(percent = 9),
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

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun FavoritePlaylistDialog(
    song: Song,
    playlists: List<Playlist>,
    darkTheme: Boolean,
    onDismiss: () -> Unit,
    onTogglePlaylist: (Playlist, Boolean) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (darkTheme) Zinc900 else Color(0xFFFFFBFE)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(playlists, key = { it.id }) { playlist ->
                val isCollected = playlist.songs.any { it.isSameMedia(song) }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onTogglePlaylist(playlist, isCollected) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (darkTheme) Zinc800 else Color.White
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlaylistArtwork(
                            playlist = playlist,
                            darkTheme = darkTheme,
                            modifier = Modifier.size(40.dp),
                            shape = RoundedCornerShape(10.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = playlist.name,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = (if (isCollected) "已收藏，点击移除" else "未收藏，点击加入") + " · ${playlist.totalCount}首",
                                    fontSize = 12.sp,
                                    color = if (darkTheme) Zinc400 else com.codex.musicprototype.ui.theme.Zinc500
                                )
                        }
                        Icon(
                            imageVector = if (isCollected) Icons.Default.Favorite else Icons.Default.NavigateNext,
                            contentDescription = null,
                            tint = if (isCollected) Pink500 else Zinc400
                        )
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(18.dp)) }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun BatchPlaylistSelectionSheet(
    darkTheme: Boolean,
    title: String,
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (Playlist) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = if (darkTheme) Zinc900 else Color(0xFFFFFBFE)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = title,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 10.dp)
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(playlists, key = { it.id }) { playlist ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectPlaylist(playlist) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (darkTheme) Zinc800 else Color.White
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlaylistArtwork(
                                playlist = playlist,
                                darkTheme = darkTheme,
                                modifier = Modifier.size(40.dp),
                                shape = RoundedCornerShape(10.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = playlist.name,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${playlist.totalCount}首",
                                    fontSize = 12.sp,
                                    color = if (darkTheme) Zinc400 else com.codex.musicprototype.ui.theme.Zinc500
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.NavigateNext,
                                contentDescription = null,
                                tint = Zinc400
                            )
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(18.dp)) }
            }
        }
    }
}
