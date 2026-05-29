package com.codex.musicprototype

private const val DefaultSearchMessage = "请输入关键词搜索 B 站视频音源"

data class FavoritePickerState(
    val song: Song
)

data class LoginUiState(
    val userName: String? = null,
    val avatarUrl: String? = null,
    val qrPayload: BiliQrLoginPayload? = null,
    val statusText: String = "登录后可同步您的 B 站收藏夹",
    val isBusy: Boolean = false,
    val webLoginUrl: String? = null
)

data class PlaybackUiState(
    val message: String? = null,
    val isBuffering: Boolean = false,
    val currentAudioQualityLabel: String? = null
)

enum class PlaybackMode {
    SEQUENCE,
    SHUFFLE,
    SINGLE_LOOP
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class PlayerArtworkStyle(
    val label: String,
    val description: String
) {
    ROUNDED_SQUARE(
        label = "圆角方形",
        description = "即正方形专辑封面"
    ),
    ROTATING_DISC(
        label = "旋转唱片",
        description = "圆形唱片样式，按播放状态持续旋转"
    );

    companion object {
        fun fromStored(value: String?): PlayerArtworkStyle {
            return entries.firstOrNull { it.name == value } ?: ROUNDED_SQUARE
        }
    }
}

enum class PlayerBackgroundStyle(
    val label: String,
    val description: String
) {
    DYNAMIC_PALETTE(
        label = "动态取色",
        description = "根据当前封面取色生成渐变背景"
    ),
    BLURRED_COVER(
        label = "模糊封面",
        description = "使用当前封面全屏铺底，并叠加模糊氛围"
    );

    companion object {
        fun fromStored(value: String?): PlayerBackgroundStyle {
            return entries.firstOrNull { it.name == value } ?: DYNAMIC_PALETTE
        }
    }
}

enum class PlayerContentMode {
    ARTWORK,
    VIDEO
}

data class CacheSettingsUiState(
    val selectedLimit: ArtworkCacheLimit = ArtworkCacheLimit.MEDIUM,
    val currentUsageBytes: Long = 0L,
    val mediaUsageBytes: Long = 0L,
    val cachedEntries: List<CachedMediaEntry> = emptyList(),
    val autoCacheFavorites: Boolean = false,
    val cacheAudioOnly: Boolean = true,
    val isClearing: Boolean = false
)

data class SearchUiState(
    val keyword: String = "",
    val results: List<Song> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val currentPage: Int = 0,
    val lastSearchedKeyword: String = "",
    val lastRawResultCount: Int = 0,
    val message: String = DefaultSearchMessage
)

fun defaultSearchMessage(): String = DefaultSearchMessage
