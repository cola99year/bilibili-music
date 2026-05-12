package com.codex.musicprototype

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SearchPage(
    searchState: SearchUiState,
    favorites: Set<String>,
    darkTheme: Boolean,
    onKeywordChange: (String) -> Unit,
    onSearch: () -> Unit,
    onToggleFavorite: (Int) -> Unit,
    onPlaySong: (Song) -> Unit
) {
    GradientBackground(darkTheme = darkTheme, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SearchField(
                    value = searchState.keyword,
                    placeholder = "搜索歌曲",
                    darkTheme = darkTheme,
                    onValueChange = onKeywordChange,
                    onSearch = onSearch,
                    onClear = { onKeywordChange("") },
                    modifier = Modifier.weight(1f)
                )
                GradientButton(
                    label = if (searchState.isLoading) "搜索中…" else "搜索",
                    darkTheme = darkTheme,
                    icon = Icons.Default.Search,
                    compact = true,
                    onClick = onSearch
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (searchState.isLoading) {
                } else if (searchState.results.isEmpty()) {
                } else {
                    itemsIndexed(searchState.results, key = { _, song -> song.id }) { _, song ->
                        SongRow(
                            song = song,
                            darkTheme = darkTheme,
                            isFavorite = favorites.contains(song.stableKey),
                            onClick = { onPlaySong(song) },
                            onToggleFavorite = { onToggleFavorite(song.id) }
                        )
                    }
                }
                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}
