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
    val isBuffering: Boolean = false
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

data class CacheSettingsUiState(
    val selectedLimit: ArtworkCacheLimit = ArtworkCacheLimit.MEDIUM,
    val currentUsageBytes: Long = 0L,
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
