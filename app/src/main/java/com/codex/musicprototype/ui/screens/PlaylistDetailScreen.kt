package com.codex.musicprototype

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DensityMedium
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codex.musicprototype.ui.theme.Emerald400
import com.codex.musicprototype.ui.theme.Emerald900
import com.codex.musicprototype.ui.theme.Pink100
import com.codex.musicprototype.ui.theme.Pink500
import com.codex.musicprototype.ui.theme.Zinc400
import com.codex.musicprototype.ui.theme.Zinc800
import com.codex.musicprototype.ui.theme.Zinc950

@Composable
fun PlaylistDetailPage(
    playlist: Playlist,
    darkTheme: Boolean,
    currentPlayingSong: Song?,
    bottomContentPadding: Dp = 0.dp,
    initialScrollSnapshot: ListScrollSnapshot = ListScrollSnapshot(),
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onPlaySong: (Song) -> Unit,
    onRetryLoad: () -> Unit,
    onPlayNext: (Song) -> Unit,
    onBatchRemove: (List<Song>) -> Unit,
    onScrollSnapshotChange: (ListScrollSnapshot) -> Unit = {}
) {
    var keyword by rememberSaveable(playlist.id) { mutableStateOf("") }
    var selectionMode by rememberSaveable(playlist.id) { mutableStateOf(false) }
    var selectedSongKeys by rememberSaveable(playlist.id) { mutableStateOf(setOf<String>()) }
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = initialScrollSnapshot.firstVisibleItemIndex,
        initialFirstVisibleItemScrollOffset = initialScrollSnapshot.firstVisibleItemScrollOffset
    )
    val scope = rememberCoroutineScope()
    val filteredSongs = remember(keyword, playlist) {
        playlist.songs.filter {
            keyword.isBlank() || it.title.contains(keyword, ignoreCase = true) || it.artist.contains(keyword, ignoreCase = true)
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow {
            ListScrollSnapshot(
                firstVisibleItemIndex = listState.firstVisibleItemIndex,
                firstVisibleItemScrollOffset = listState.firstVisibleItemScrollOffset
            )
        }.collect(onScrollSnapshotChange)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (darkTheme) Zinc950 else Color.White)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = if (darkTheme) listOf(Emerald900, Zinc950) else listOf(Color(0xFFFBCFE8), Pink100)
                    )
                )
                .statusBarsPadding()
                .padding(16.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "返回")
            }
            SearchField(
                value = keyword,
                placeholder = "搜索歌单内歌曲",
                darkTheme = darkTheme,
                onValueChange = { keyword = it },
                onSearch = {},
                onClear = { keyword = "" }
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(if (darkTheme) Emerald400 else Pink500)
                    .clickable {
                        selectionMode = false
                        selectedSongKeys = emptySet()
                        onPlayAll()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "播放全部",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "播放全部",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${playlist.totalCount}首",
                    color = if (darkTheme) Zinc400 else Color(0xFF7B7B82),
                    fontSize = 12.sp
                )
            }
            IconButton(
                onClick = {
                    val currentIndex = filteredSongs.indexOfFirst { song ->
                        currentPlayingSong?.let { song.isSameMedia(it) } == true
                    }
                    if (currentIndex >= 0) {
                        scope.launch {
                            listState.animateScrollToItem(currentIndex)
                        }
                    }
                },
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MyLocation,
                    contentDescription = "定位当前播放",
                    tint = if (darkTheme) Emerald400 else Pink500,
                    modifier = Modifier.size(21.dp)
                )
            }
            IconButton(
                onClick = {
                    selectionMode = !selectionMode
                    if (!selectionMode) {
                        selectedSongKeys = emptySet()
                    }
                },
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = if (selectionMode) Icons.Default.CheckCircle else Icons.Default.DensityMedium,
                    contentDescription = if (selectionMode) "取消选择" else "批量管理",
                    tint = if (darkTheme) MaterialTheme.colorScheme.onSurface else Color(0xFF22222A),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        if (playlist.isLoading && playlist.songs.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        color = if (darkTheme) Emerald400 else Pink500
                    )
                    Text(
                        text = "正在读取收藏夹歌曲…",
                        color = if (darkTheme) Zinc400 else Color(0xFF7B7B82)
                    )
                }
            }
            return
        }
        if (!playlist.loadError.isNullOrBlank() && playlist.songs.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = playlist.loadError,
                        color = if (darkTheme) Zinc400 else Color(0xFF7B7B82)
                    )
                    Text(
                        text = "点此重试",
                        color = if (darkTheme) Emerald400 else Pink500,
                        modifier = Modifier.clickable { onRetryLoad() }
                    )
                }
            }
            return
        }
        if (playlist.isLoaded && playlist.songs.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "这个收藏夹里还没有可播放歌曲",
                    color = if (darkTheme) Zinc400 else Color(0xFF7B7B82)
                )
            }
            return
        }
        if (selectionMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (selectedSongKeys.isEmpty()) "请选择要取消收藏的歌曲" else "已选择 ${selectedSongKeys.size} 首",
                    color = if (darkTheme) Zinc400 else Color(0xFF7B7B82)
                )
                Text(
                    text = "批量取消收藏",
                    color = if (selectedSongKeys.isEmpty()) {
                        if (darkTheme) Zinc400.copy(alpha = 0.5f) else Color(0xFFB0B0B7)
                    } else {
                        Pink500
                    },
                    modifier = Modifier.clickable(enabled = selectedSongKeys.isNotEmpty()) {
                        val songsToRemove = playlist.songs.filter { selectedSongKeys.contains(it.stableKey) }
                        if (songsToRemove.isNotEmpty()) {
                            onBatchRemove(songsToRemove)
                            selectedSongKeys = emptySet()
                            selectionMode = false
                        }
                    }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = bottomContentPadding + 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items(filteredSongs, key = { song -> song.id }) { song ->
                PlaylistSongRow(
                    song = song,
                    darkTheme = darkTheme,
                    isCurrentPlaying = currentPlayingSong?.let { song.isSameMedia(it) } == true,
                    selected = selectedSongKeys.contains(song.stableKey),
                    selectionMode = selectionMode,
                    onToggleSelect = {
                        selectedSongKeys = selectedSongKeys.toMutableSet().also { selected ->
                            if (!selected.add(song.stableKey)) {
                                selected.remove(song.stableKey)
                            }
                        }
                    },
                    onPlayNext = { onPlayNext(song) },
                    onClick = {
                        if (selectionMode) {
                            selectedSongKeys = selectedSongKeys.toMutableSet().also { selected ->
                                if (!selected.add(song.stableKey)) {
                                    selected.remove(song.stableKey)
                                }
                            }
                        } else {
                            onPlaySong(song)
                        }
                    }
                )
            }
        }
    }
}
