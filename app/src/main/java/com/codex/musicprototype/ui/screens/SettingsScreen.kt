package com.codex.musicprototype

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.codex.musicprototype.ui.theme.Emerald400
import com.codex.musicprototype.ui.theme.Pink500
import com.codex.musicprototype.ui.theme.Zinc400
import com.codex.musicprototype.ui.theme.Zinc500
import com.codex.musicprototype.ui.theme.Zinc800

@Composable
fun SettingsPage(
    darkTheme: Boolean,
    allowAudioMixing: Boolean,
    onBack: () -> Unit,
    onToggleAudioMixing: (Boolean) -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenHiddenPlaylists: () -> Unit
) {
    GradientBackground(darkTheme = darkTheme, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(16.dp)
        ) {
            TopSettingsHeader(title = "设置", darkTheme = darkTheme, onBack = onBack)
            Spacer(modifier = Modifier.height(16.dp))
            SettingsToggleCard(
                darkTheme = darkTheme,
                title = "允许与其他应用同时播放",
                subtitle = if (allowAudioMixing) {
                    "开启后，音乐可与其他应用声音同时播放"
                } else {
                    "关闭后，其他应用发声会暂停音乐，结束后自动恢复"
                },
                checked = allowAudioMixing,
                onCheckedChange = onToggleAudioMixing
            )
            Spacer(modifier = Modifier.height(10.dp))
            SettingsEntryCard(
                darkTheme = darkTheme,
                title = "外观",
                subtitle = "深色、浅色、跟随系统",
                onClick = onOpenAppearance
            )
            Spacer(modifier = Modifier.height(10.dp))
            SettingsEntryCard(
                darkTheme = darkTheme,
                title = "已隐藏收藏夹",
                subtitle = "管理在我的页面隐藏的收藏夹",
                onClick = onOpenHiddenPlaylists
            )
        }
    }
}

@Composable
private fun SettingsToggleCard(
    darkTheme: Boolean,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (darkTheme) Zinc800 else Color.White)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = if (darkTheme) Zinc400 else Zinc500
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
fun AppearanceSettingsPage(
    darkTheme: Boolean,
    themeMode: ThemeMode,
    onBack: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit
) {
    GradientBackground(darkTheme = darkTheme, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(16.dp)
        ) {
            TopSettingsHeader(title = "外观", darkTheme = darkTheme, onBack = onBack)
            Spacer(modifier = Modifier.height(16.dp))
            ThemeMode.values().forEach { mode ->
                val selected = themeMode == mode
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (darkTheme) Zinc800 else Color.White)
                        .clickable { onThemeModeChange(mode) }
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = when (mode) {
                                ThemeMode.SYSTEM -> "跟随系统"
                                ThemeMode.LIGHT -> "浅色模式"
                                ThemeMode.DARK -> "深色模式"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = when (mode) {
                                ThemeMode.SYSTEM -> "自动跟随系统深浅色切换"
                                ThemeMode.LIGHT -> "始终使用浅色主题"
                                ThemeMode.DARK -> "始终使用深色主题"
                            },
                            color = if (darkTheme) Zinc400 else Zinc500
                        )
                    }
                    Text(
                        text = if (selected) "当前" else "",
                        color = if (darkTheme) Emerald400 else Pink500,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
fun HiddenPlaylistsSettingsPage(
    darkTheme: Boolean,
    playlists: List<Playlist>,
    hiddenPlaylistIds: Collection<Int>,
    onBack: () -> Unit,
    onTogglePlaylistVisibility: (Int) -> Unit,
    onRestoreAllPlaylists: () -> Unit
) {
    val hiddenPlaylists = playlists
        .filter { it.remoteMediaId != null }
        .filter { hiddenPlaylistIds.contains(it.id) }

    GradientBackground(darkTheme = darkTheme, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(16.dp)
        ) {
            TopSettingsHeader(title = "已隐藏收藏夹", darkTheme = darkTheme, onBack = onBack)
            Spacer(modifier = Modifier.height(10.dp))
            if (hiddenPlaylists.isEmpty()) {
                Text(
                    text = "当前没有已隐藏的收藏夹",
                    color = if (darkTheme) Zinc400 else Zinc500
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "共 ${hiddenPlaylists.size} 个",
                        color = if (darkTheme) Zinc400 else Zinc500
                    )
                    Text(
                        text = "全部恢复",
                        color = if (darkTheme) Emerald400 else Pink500,
                        modifier = Modifier.clickable { onRestoreAllPlaylists() }
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(hiddenPlaylists, key = { it.id }) { playlist ->
                        HiddenPlaylistCard(
                            darkTheme = darkTheme,
                            playlist = playlist,
                            onRestore = { onTogglePlaylistVisibility(playlist.id) }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(12.dp)) }
                }
            }
        }
    }
}

@Composable
private fun TopSettingsHeader(
    title: String,
    darkTheme: Boolean,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.Default.ArrowBack,
                contentDescription = "返回",
                tint = if (darkTheme) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SettingsEntryCard(
    darkTheme: Boolean,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (darkTheme) Zinc800 else Color.White)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = if (darkTheme) Zinc400 else Zinc500
            )
        }
        Icon(
            imageVector = Icons.Default.ExpandMore,
            contentDescription = null,
            tint = if (darkTheme) Zinc400 else Zinc500
        )
    }
}

@Composable
private fun HiddenPlaylistCard(
    darkTheme: Boolean,
    playlist: Playlist,
    onRestore: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (darkTheme) Zinc800 else Color.White)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = playlist.name, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${playlist.totalCount}首",
                color = if (darkTheme) Zinc400 else Zinc500
            )
        }
        IconButton(onClick = onRestore) {
            Icon(
                imageVector = Icons.Default.Visibility,
                contentDescription = "恢复显示",
                tint = if (darkTheme) Emerald400 else Pink500
            )
        }
    }
}
