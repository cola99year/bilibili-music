package com.codex.musicprototype

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.codex.musicprototype.ui.theme.Zinc400
import com.codex.musicprototype.ui.theme.Zinc800
import com.codex.musicprototype.ui.theme.Emerald400
import com.codex.musicprototype.ui.theme.Pink500

@Composable
fun SearchPage(
    searchState: SearchUiState,
    favorites: Set<String>,
    cachedSongBadgeKinds: Map<String, CacheBadgeKind> = emptyMap(),
    darkTheme: Boolean,
    bottomContentPadding: Dp = 0.dp,
    initialScrollSnapshot: ListScrollSnapshot = ListScrollSnapshot(),
    searchHistory: List<String>,
    onKeywordChange: (String) -> Unit,
    onSearch: () -> Unit,
    onLoadMore: () -> Unit,
    onHistorySelected: (String) -> Unit,
    onRemoveHistoryItem: (String) -> Unit,
    onClearHistory: () -> Unit,
    onToggleFavorite: (Int) -> Unit,
    onPlaySong: (Song) -> Unit,
    onScrollSnapshotChange: (ListScrollSnapshot) -> Unit = {}
) {
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = initialScrollSnapshot.firstVisibleItemIndex,
        initialFirstVisibleItemScrollOffset = initialScrollSnapshot.firstVisibleItemScrollOffset
    )
    val keyboardController = LocalSoftwareKeyboardController.current
    val footerVisibleTrigger by remember(searchState.hasMore, searchState.isLoading, searchState.isLoadingMore, searchState.results.size) {
        derivedStateOf {
            val lastVisibleIndex = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            val lastSongIndex = searchState.results.lastIndex
            searchState.hasMore &&
                !searchState.isLoading &&
                !searchState.isLoadingMore &&
                searchState.results.isNotEmpty() &&
                lastSongIndex >= 0 &&
                lastVisibleIndex >= lastSongIndex
        }
    }

    LaunchedEffect(footerVisibleTrigger) {
        if (footerVisibleTrigger) {
            onLoadMore()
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

    GradientBackground(darkTheme = darkTheme, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SearchField(
                    value = searchState.keyword,
                    placeholder = "搜索歌曲",
                    darkTheme = darkTheme,
                    onValueChange = onKeywordChange,
                    onSearch = {
                        keyboardController?.hide()
                        onSearch()
                    },
                    onClear = { onKeywordChange("") },
                    modifier = Modifier.weight(1f)
                )
                GradientButton(
                    label = if (searchState.isLoading) "搜索中…" else "搜索",
                    darkTheme = darkTheme,
                    icon = Icons.Default.Search,
                    compact = true,
                    onClick = {
                        keyboardController?.hide()
                        onSearch()
                    }
                )
            }
            if (searchHistory.isNotEmpty()) {
                SearchHistorySection(
                    history = searchHistory,
                    darkTheme = darkTheme,
                    onSelect = {
                        keyboardController?.hide()
                        onHistorySelected(it)
                    },
                    onRemove = onRemoveHistoryItem,
                    onClear = onClearHistory
                )
            } else {
                Spacer(modifier = Modifier.height(12.dp))
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = bottomContentPadding + 12.dp),
                verticalArrangement = Arrangement.Top
            ) {
                if (searchState.isLoading) {
                } else if (searchState.results.isEmpty()) {
                } else {
                    itemsIndexed(searchState.results, key = { _, song -> song.id }) { _, song ->
                        SongRow(
                            song = song,
                            darkTheme = darkTheme,
                            isFavorite = favorites.contains(song.stableKey),
                            cacheBadgeKind = cachedSongBadgeKinds[song.stableKey],
                            onClick = { onPlaySong(song) },
                            onToggleFavorite = { onToggleFavorite(song.id) }
                        )
                    }
                    if (searchState.hasMore || searchState.isLoadingMore) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                if (searchState.isLoadingMore) {
                                    CircularProgressIndicator(strokeWidth = 2.dp)
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "继续下拉底部加载更多",
                                        tint = if (darkTheme) Emerald400 else Pink500
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchHistorySection(
    history: List<String>,
    darkTheme: Boolean,
    onSelect: (String) -> Unit,
    onRemove: (String) -> Unit,
    onClear: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "搜索历史")
            Box(modifier = Modifier.clickable { onClear() }.padding(4.dp)) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "清空搜索历史",
                    tint = Zinc400
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            history.forEach { keyword ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (darkTheme) Zinc800 else Color.White)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp)
                    ) {
                        Text(
                            text = keyword,
                            modifier = Modifier.clickable { onSelect(keyword) }
                        )
                        Box(
                            modifier = Modifier
                                .padding(start = 2.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onRemove(keyword) }
                                .padding(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "删除历史记录",
                                tint = Zinc400,
                                modifier = Modifier
                            )
                        }
                    }
                }
            }
        }
    }
}
