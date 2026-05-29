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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
    keepPlayerScreenOn: Boolean,
    autoPlayLastSong: Boolean,
    playerArtworkStyle: PlayerArtworkStyle,
    playerBackgroundStyle: PlayerBackgroundStyle,
    appVersionLabel: String,
    appUpdateStatus: String,
    appUpdateActionLabel: String,
    isCheckingAppUpdate: Boolean,
    onBack: () -> Unit,
    onToggleAudioMixing: (Boolean) -> Unit,
    onToggleKeepPlayerScreenOn: (Boolean) -> Unit,
    onToggleAutoPlayLastSong: (Boolean) -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenPlayerArtworkStyle: () -> Unit,
    onOpenHiddenPlaylists: () -> Unit,
    onOpenCacheSettings: () -> Unit,
    onCheckAppUpdate: () -> Unit
) {
    GradientBackground(darkTheme = darkTheme, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(16.dp)
        ) {
            TopSettingsHeader(title = "设置", darkTheme = darkTheme, onBack = onBack)
            Spacer(modifier = Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(if (darkTheme) Zinc800 else Color.White)
            ) {
                SettingsToggleBoardRow(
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
                BoardDivider(darkTheme = darkTheme)
                SettingsToggleBoardRow(
                    darkTheme = darkTheme,
                    title = "播放页常亮",
                    subtitle = if (keepPlayerScreenOn) {
                        "开启后，进入播放器全屏页会保持亮屏"
                    } else {
                        "关闭后，播放器全屏页跟随系统自动息屏"
                    },
                    checked = keepPlayerScreenOn,
                    onCheckedChange = onToggleKeepPlayerScreenOn
                )
                BoardDivider(darkTheme = darkTheme)
                SettingsToggleBoardRow(
                    darkTheme = darkTheme,
                    title = "打开 App 自动播放上次歌曲",
                    subtitle = if (autoPlayLastSong) {
                        "有上次播放缓存时，启动后会自动续播"
                    } else {
                        "关闭后仅恢复歌曲与进度，不会自动开始播放"
                    },
                    checked = autoPlayLastSong,
                    onCheckedChange = onToggleAutoPlayLastSong
                )
                BoardDivider(darkTheme = darkTheme)
                SettingsEntryBoardRow(
                    darkTheme = darkTheme,
                    title = "外观",
                    subtitle = "深色、浅色、跟随系统",
                    onClick = onOpenAppearance
                )
                BoardDivider(darkTheme = darkTheme)
                SettingsEntryBoardRow(
                    darkTheme = darkTheme,
                    title = "播放器样式",
                    subtitle = "${playerArtworkStyle.label} · ${playerBackgroundStyle.label}",
                    onClick = onOpenPlayerArtworkStyle
                )
                BoardDivider(darkTheme = darkTheme)
                SettingsEntryBoardRow(
                    darkTheme = darkTheme,
                    title = "缓存",
                    subtitle = "管理封面缓存大小与清理",
                    onClick = onOpenCacheSettings
                )
                BoardDivider(darkTheme = darkTheme)
                SettingsEntryBoardRow(
                    darkTheme = darkTheme,
                    title = "已隐藏收藏夹",
                    subtitle = "管理在我的页面隐藏的收藏夹",
                    onClick = onOpenHiddenPlaylists
                )
                BoardDivider(darkTheme = darkTheme)
                SettingsEntryBoardRow(
                    darkTheme = darkTheme,
                    title = "应用更新",
                    subtitle = buildString {
                        append("当前版本 ")
                        append(appVersionLabel)
                        if (appUpdateStatus.isNotBlank()) {
                            append(" · ")
                            append(appUpdateStatus)
                        }
                    },
                    actionLabel = if (isCheckingAppUpdate) "检查中" else appUpdateActionLabel,
                    onClick = onCheckAppUpdate
                )
            }
        }
    }
}

@Composable
private fun BoardDivider(darkTheme: Boolean) {
    HorizontalDivider(
        color = if (darkTheme) Color.White.copy(alpha = 0.06f) else Color(0xFFF3E4ED),
        thickness = 1.dp
    )
}

@Composable
private fun SettingsToggleBoardRow(
    darkTheme: Boolean,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = subtitle, color = if (darkTheme) Zinc400 else Zinc500)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsEntryBoardRow(
    darkTheme: Boolean,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = subtitle, color = if (darkTheme) Zinc400 else Zinc500)
        }
        if (actionLabel.isNullOrBlank()) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.NavigateNext,
                contentDescription = null,
                tint = if (darkTheme) Zinc400 else Zinc500
            )
        } else {
            Text(
                text = actionLabel,
                color = if (darkTheme) Zinc400 else Zinc500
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
fun PlaybackSettingsPage(
    darkTheme: Boolean,
    playerArtworkStyle: PlayerArtworkStyle,
    playerBackgroundStyle: PlayerBackgroundStyle,
    onBack: () -> Unit,
    onArtworkStyleChange: (PlayerArtworkStyle) -> Unit,
    onBackgroundStyleChange: (PlayerBackgroundStyle) -> Unit
) {
    GradientBackground(darkTheme = darkTheme, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(16.dp)
        ) {
            TopSettingsHeader(title = "播放器样式", darkTheme = darkTheme, onBack = onBack)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "封面样式",
                color = if (darkTheme) Zinc400 else Zinc500,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.height(6.dp))
            PlayerArtworkStyle.entries.forEach { style ->
                val selected = playerArtworkStyle == style
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (darkTheme) Zinc800 else Color.White)
                        .clickable { onArtworkStyleChange(style) }
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = style.label,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = style.description,
                            color = if (darkTheme) Zinc400 else Zinc500
                        )
                    }
                    Text(
                        text = if (selected) "当前" else "",
                        color = if (darkTheme) Emerald400 else Pink500,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "背景方案",
                color = if (darkTheme) Zinc400 else Zinc500,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.height(6.dp))
            PlayerBackgroundStyle.entries.forEach { style ->
                val selected = playerBackgroundStyle == style
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (darkTheme) Zinc800 else Color.White)
                        .clickable { onBackgroundStyleChange(style) }
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = style.label,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = style.description,
                            color = if (darkTheme) Zinc400 else Zinc500
                        )
                    }
                    Text(
                        text = if (selected) "当前" else "",
                        color = if (darkTheme) Emerald400 else Pink500,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
            }
        }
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
            Spacer(modifier = Modifier.height(8.dp))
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
                Spacer(modifier = Modifier.height(2.dp))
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
            Spacer(modifier = Modifier.height(6.dp))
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
                Spacer(modifier = Modifier.height(6.dp))
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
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
fun CacheSettingsPage(
    darkTheme: Boolean,
    state: CacheSettingsUiState,
    onBack: () -> Unit,
    onSelectLimit: (ArtworkCacheLimit) -> Unit,
    onToggleAutoCacheFavorites: (Boolean) -> Unit,
    onToggleCacheAudioOnly: (Boolean) -> Unit,
    onClearArtworkCache: () -> Unit,
    onClearMediaCache: () -> Unit,
    onDeleteCachedEntry: (CachedMediaEntry) -> Unit = {}
) {
    var sliderValue by remember(state.selectedLimit) {
        mutableFloatStateOf(ArtworkCacheLimit.entries.indexOf(state.selectedLimit).toFloat())
    }
    GradientBackground(darkTheme = darkTheme, modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(16.dp))
                TopSettingsHeader(title = "缓存", darkTheme = darkTheme, onBack = onBack)
            }
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (darkTheme) Zinc800 else Color.White)
                            .padding(horizontal = 16.dp, vertical = 16.dp)
                    ) {
                        Text(text = "封面缓存最大占用", fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Slider(
                                value = sliderValue,
                                onValueChange = { value ->
                                    sliderValue = value
                                },
                                onValueChangeFinished = {
                                    val index = sliderValue.toInt().coerceIn(0, ArtworkCacheLimit.entries.lastIndex)
                                    sliderValue = index.toFloat()
                                    onSelectLimit(ArtworkCacheLimit.entries[index])
                                },
                                valueRange = 0f..ArtworkCacheLimit.entries.lastIndex.toFloat(),
                                steps = (ArtworkCacheLimit.entries.size - 2).coerceAtLeast(0),
                                modifier = Modifier.weight(1f),
                                colors = SliderDefaults.colors(
                                    thumbColor = if (darkTheme) Emerald400 else Pink500,
                                    activeTrackColor = if (darkTheme) Emerald400 else Pink500
                                )
                            )
                            Text(
                                text = state.selectedLimit.label,
                                modifier = Modifier.padding(start = 12.dp),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "封面图片达到上限后会自动清理最旧缓存。歌曲音频和 MV 缓存独立管理，不受这里限制。",
                            color = if (darkTheme) Zinc400 else Zinc500
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (darkTheme) Zinc800 else Color.White)
                    ) {
                        SettingsToggleBoardRow(
                            darkTheme = darkTheme,
                            title = "自动缓存收藏歌曲",
                            subtitle = if (state.autoCacheFavorites) {
                                "仅自动缓存自己收藏夹里的歌曲，不会缓存临时搜索结果播放。"
                            } else {
                                "默认开启。关闭后只会手动使用缓存，不会自动缓存收藏歌曲。"
                            },
                            checked = state.autoCacheFavorites,
                            onCheckedChange = onToggleAutoCacheFavorites
                        )
                        BoardDivider(darkTheme = darkTheme)
                        SettingsToggleBoardRow(
                            darkTheme = darkTheme,
                            title = "只缓存音频不缓存 MV",
                            subtitle = if (state.cacheAudioOnly) {
                                "默认开启。开启后自动缓存只下载音频，不下载 MV 画面。"
                            } else {
                                "关闭后自动缓存会同时下载音频和 MV。"
                            },
                            checked = state.cacheAudioOnly,
                            onCheckedChange = onToggleCacheAudioOnly
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (darkTheme) Zinc800 else Color.White)
                            .padding(horizontal = 16.dp, vertical = 16.dp)
                    ) {
                        Text(
                            text = "缓存占用",
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "封面缓存：${formatCacheSize(state.currentUsageBytes)}",
                            color = if (darkTheme) Zinc400 else Zinc500
                        )
                        Text(
                            text = "媒体缓存：${formatCacheSize(state.mediaUsageBytes)}",
                            color = if (darkTheme) Zinc400 else Zinc500
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            Text(
                                text = if (state.isClearing) "清理中…" else "清理封面缓存",
                                color = if (darkTheme) Emerald400 else Pink500,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable(enabled = !state.isClearing) { onClearArtworkCache() }
                            )
                            Text(
                                text = if (state.isClearing) "清理中…" else "清理媒体缓存",
                                color = if (darkTheme) Emerald400 else Pink500,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable(enabled = !state.isClearing) { onClearMediaCache() }
                            )
                        }
                    }
                }
            }
            item {
                Text(
                    text = "缓存内容管理",
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            if (state.cachedEntries.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (darkTheme) Zinc800 else Color.White)
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "还没有已缓存完成的歌曲",
                            color = if (darkTheme) Zinc400 else Zinc500
                        )
                    }
                }
            } else {
                items(state.cachedEntries, key = { it.songKey }) { entry ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (darkTheme) Zinc800 else Color.White)
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = entry.title,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = buildString {
                                append(entry.artist)
                                if (!entry.audioQualityLabel.isNullOrBlank()) {
                                    append(" · ")
                                    append(entry.audioQualityLabel)
                                }
                                append(" · ")
                                append(
                                    when {
                                        entry.isComplete -> "音频 + MV"
                                        entry.hasAudio -> "仅音频"
                                        entry.hasVideo -> "仅 MV"
                                        else -> "无缓存"
                                    }
                                )
                                if (entry.totalBytes > 0L) {
                                    append(" · ")
                                    append(formatCacheSize(entry.totalBytes))
                                }
                            },
                            color = if (darkTheme) Zinc400 else Zinc500
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "删除缓存",
                            color = if (darkTheme) Emerald400 else Pink500,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { onDeleteCachedEntry(entry) }
                        )
                    }
                }
            }
            item {
                Spacer(modifier = Modifier.height(16.dp))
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
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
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
            imageVector = Icons.AutoMirrored.Filled.NavigateNext,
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
