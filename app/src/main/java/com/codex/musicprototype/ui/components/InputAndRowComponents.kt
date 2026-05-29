package com.codex.musicprototype

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codex.musicprototype.ui.theme.Emerald400
import com.codex.musicprototype.ui.theme.Pink100
import com.codex.musicprototype.ui.theme.Pink500
import com.codex.musicprototype.ui.theme.Zinc400
import com.codex.musicprototype.ui.theme.Zinc500
import com.codex.musicprototype.ui.theme.Zinc800

@Composable
fun SearchField(
    value: String,
    placeholder: String,
    darkTheme: Boolean,
    onValueChange: (String) -> Unit,
    onSearch: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .background(if (darkTheme) Zinc800 else androidx.compose.ui.graphics.Color.White, RoundedCornerShape(14.dp))
            .padding(start = 14.dp, end = 10.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = Zinc400
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch() }),
            textStyle = TextStyle(
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp
            ),
            modifier = Modifier
                .weight(1f)
                .onPreviewKeyEvent {
                    if (it.type == KeyEventType.KeyUp && (it.key == Key.Enter || it.key == Key.NumPadEnter)) {
                        onSearch()
                        true
                    } else {
                        false
                    }
                },
            decorationBox = { innerTextField ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (value.isBlank()) {
                            Text(text = placeholder, color = Zinc400)
                        }
                        innerTextField()
                    }
                }
            }
        )
        if (value.isNotBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .background(androidx.compose.ui.graphics.Color.Transparent, CircleShape)
                    .clickable { onClear() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "清空搜索",
                    tint = Zinc400,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun SongRow(
    song: Song,
    darkTheme: Boolean,
    isFavorite: Boolean,
    cacheBadgeKind: CacheBadgeKind? = null,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SongArtwork(
            coverUrl = song.coverUrl,
            darkTheme = darkTheme,
            modifier = Modifier.size(40.dp),
            shape = RoundedCornerShape(percent = 9),
            iconSize = 20.dp
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = song.artist,
                    fontSize = 12.sp,
                    color = if (darkTheme) Zinc400 else Zinc500,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (cacheBadgeKind != null) {
                    Spacer(modifier = Modifier.width(6.dp))
                    CachedMediaBadge(darkTheme = darkTheme, kind = cacheBadgeKind)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = formatTime(song.durationSeconds),
                    fontSize = 12.sp,
                    color = Zinc400
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = "收藏",
                tint = if (isFavorite) Pink500 else Zinc400,
                modifier = Modifier.size(22.dp)
            )
        }
    }
    HorizontalDivider(
        color = if (darkTheme) androidx.compose.ui.graphics.Color.White.copy(alpha = 0.05f) else Pink100,
        thickness = 1.dp
    )
}

@Composable
fun PlaylistSongRow(
    song: Song,
    darkTheme: Boolean,
    isCurrentPlaying: Boolean = false,
    cacheBadgeKind: CacheBadgeKind? = null,
    selected: Boolean = false,
    selectionMode: Boolean = false,
    onToggleSelect: () -> Unit = {},
    onPlayNext: () -> Unit = {},
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SongArtwork(
            coverUrl = song.coverUrl,
            darkTheme = darkTheme,
            modifier = Modifier.size(40.dp),
            shape = RoundedCornerShape(percent = 9),
            iconSize = 20.dp
        )
        Spacer(modifier = Modifier.width(12.dp))
        PlaylistSongMeta(
            song = song,
            darkTheme = darkTheme,
            isCurrentPlaying = isCurrentPlaying,
            cacheBadgeKind = cacheBadgeKind,
            modifier = Modifier.weight(1f)
        )
        if (!selectionMode) {
            Spacer(modifier = Modifier.width(10.dp))
            IconButton(
                onClick = onPlayNext,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
                    contentDescription = "下一首播放",
                    tint = if (darkTheme) Emerald400 else Pink500,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        if (selectionMode) {
            Spacer(modifier = Modifier.width(12.dp))
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "选择状态",
                tint = if (selected) {
                    if (darkTheme) Emerald400 else Pink500
                } else {
                    Zinc400.copy(alpha = 0.45f)
                },
                modifier = Modifier
                    .size(20.dp)
                    .clickable { onToggleSelect() }
            )
        }
    }
    HorizontalDivider(
        color = if (darkTheme) androidx.compose.ui.graphics.Color.White.copy(alpha = 0.05f) else Pink100,
        thickness = 1.dp
    )
}

@Composable
private fun PlaylistSongMeta(
    song: Song,
    darkTheme: Boolean,
    isCurrentPlaying: Boolean = false,
    cacheBadgeKind: CacheBadgeKind? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = song.title,
            fontWeight = FontWeight.Medium,
            color = if (isCurrentPlaying) {
                if (darkTheme) Emerald400 else Pink500
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            maxLines = 1,
            modifier = Modifier.fillMaxWidth(),
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = song.artist,
                fontSize = 12.sp,
                color = if (darkTheme) Zinc400 else Zinc500,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (cacheBadgeKind != null) {
                Spacer(modifier = Modifier.width(6.dp))
                CachedMediaBadge(darkTheme = darkTheme, kind = cacheBadgeKind)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = formatTime(song.durationSeconds),
                fontSize = 12.sp,
                color = Zinc400
            )
        }
    }
}

@Composable
fun CachedMediaBadge(
    darkTheme: Boolean,
    kind: CacheBadgeKind,
    modifier: Modifier = Modifier
) {
    Icon(
        imageVector = if (kind == CacheBadgeKind.FULL) Icons.Default.OfflinePin else Icons.Default.GraphicEq,
        contentDescription = if (kind == CacheBadgeKind.FULL) "已缓存音频和 MV" else "已缓存音频",
        tint = if (darkTheme) Emerald400 else Pink500,
        modifier = modifier.size(14.dp)
    )
}
