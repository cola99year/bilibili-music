package com.codex.musicprototype

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.sp
import com.codex.musicprototype.ui.theme.Emerald400
import com.codex.musicprototype.ui.theme.Emerald900
import com.codex.musicprototype.ui.theme.Pink500
import com.codex.musicprototype.ui.theme.Zinc400
import com.codex.musicprototype.ui.theme.Zinc700
import com.codex.musicprototype.ui.theme.Zinc800
import com.codex.musicprototype.ui.theme.Zinc900
import com.codex.musicprototype.ui.theme.Zinc950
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
    darkTheme: Boolean,
    onBack: () -> Unit,
    onOpenSource: () -> Unit,
    onToggleFavorite: () -> Unit,
    onProgressChange: (Float) -> Unit,
    onPlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onTogglePlaybackMode: () -> Unit
) {
    val elapsed = (song.durationSeconds * progress).toInt()
    val titleScrollState = rememberScrollState()
    var titleOverflow by remember(song.title) { mutableStateOf(false) }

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
                    colors = if (darkTheme) {
                        listOf(Emerald900, Zinc900, Zinc950)
                    } else {
                        listOf(Color(0xFFE8B2D3), Color(0xFFF1E3EC), Color(0xFFF8F7F8))
                    }
                )
            )
    ) {
        val layoutWidth = maxWidth
        val coverSize = (layoutWidth - 64.dp).coerceAtMost(300.dp).coerceAtLeast(228.dp)
        val bottomControlsHeight = 228.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 28.dp)
                .verticalScroll(rememberScrollState())
                .padding(bottom = bottomControlsHeight)
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onBack) {
                    Icon(CollapseArrowIcon, contentDescription = "收起播放器")
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onOpenSource) {
                    Icon(Icons.Default.OpenInNew, contentDescription = "打开原视频")
                }
            }
            TopHintOverlay(
                message = modeHint,
                darkTheme = darkTheme,
                modifier = Modifier.padding(top = 4.dp)
            )
            Spacer(modifier = Modifier.height(28.dp))
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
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
                    iconSize = 150.dp
                )
            }
            Spacer(modifier = Modifier.height(26.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(76.dp)
                        .verticalScroll(titleScrollState),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = song.title,
                        modifier = Modifier.fillMaxWidth(),
                        fontSize = 16.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (darkTheme) MaterialTheme.colorScheme.onSurface else Color(0xFF1F1F24),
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
                    color = if (darkTheme) Zinc400 else Color(0xFF7B7B82),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(18.dp))
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 28.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp)
        ) {
            Slider(
                value = progress.coerceIn(0f, 1f),
                onValueChange = onProgressChange,
                modifier = Modifier.fillMaxWidth(),
                colors = SliderDefaults.colors(
                    thumbColor = if (darkTheme) Emerald400 else Pink500,
                    activeTrackColor = if (darkTheme) Emerald400 else Pink500,
                    inactiveTrackColor = if (darkTheme) Zinc700 else Color(0xFFD9DDE5)
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatTime(elapsed),
                    color = if (darkTheme) Zinc400 else Color(0xFF9A9AA2),
                    fontSize = 12.sp
                )
                Text(
                    text = formatTime(song.durationSeconds),
                    color = if (darkTheme) Zinc400 else Color(0xFF9A9AA2),
                    fontSize = 12.sp
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .requiredSize(width = layoutWidth - 56.dp, height = 92.dp),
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
                        buttonSize = 54.dp,
                        iconSize = 28.dp,
                        onClick = onTogglePlaybackMode
                    )
                }
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    SecondaryControl(
                        icon = Icons.Default.SkipPrevious,
                        darkTheme = darkTheme,
                        buttonSize = 62.dp,
                        iconSize = 34.dp,
                        onClick = onPrev
                    )
                }
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    PrimaryControl(
                        icon = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        darkTheme = darkTheme,
                        onClick = onPlayPause
                    )
                }
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    SecondaryControl(
                        icon = Icons.Default.SkipNext,
                        darkTheme = darkTheme,
                        buttonSize = 62.dp,
                        iconSize = 34.dp,
                        onClick = onNext
                    )
                }
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.size(54.dp)
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "管理 B 站收藏夹",
                            tint = if (isFavorite) Pink500 else if (darkTheme) Zinc400 else Color(0xFF8B8B92),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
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
