package com.codex.musicprototype

import android.content.SharedPreferences
import android.webkit.CookieManager

internal data class WebLoginSyncResult(
    val loginState: LoginUiState,
    val importedPlaylists: List<Playlist>,
    val session: BiliSession
)

internal data class FavoriteSyncResult(
    val loginState: LoginUiState,
    val importedPlaylists: List<Playlist>
)

internal data class SessionRestoreResult(
    val loginState: LoginUiState,
    val importedPlaylists: List<Playlist>
)

/**
 * 从网页登录 Cookie 中恢复 B 站登录态并同步收藏夹。
 */
internal suspend fun syncSessionFromWebCookies(): Result<WebLoginSyncResult> {
    val cookieHeader = CookieManager.getInstance().getCookie("https://bilibili.com")
        ?: CookieManager.getInstance().getCookie("https://www.bilibili.com")
        ?: CookieManager.getInstance().getCookie("https://passport.bilibili.com")
    val session = BiliIntegration.sessionFromCookieHeader(cookieHeader)
        ?: return Result.failure(IllegalStateException("暂未检测到网页登录完成，请登录后再试"))

    return runCatching {
        BiliIntegration.restoreSession(session)
        val user = BiliIntegration.getCurrentUserProfile()
        val importedPlaylists = BiliIntegration.importFavoritePlaylists(user.mid)
        WebLoginSyncResult(
            loginState = LoginUiState(
                userName = user.name,
                avatarUrl = user.avatarUrl,
                statusText = if (importedPlaylists.isEmpty()) {
                    "已登录 ${user.name}，但暂未同步到可用收藏夹"
                } else {
                    "已登录 ${user.name}，已读取 ${importedPlaylists.size} 个 B 站收藏夹，歌曲将在打开时加载"
                }
            ),
            importedPlaylists = importedPlaylists,
            session = session
        )
    }
}

/**
 * 将当前 B 站会话持久化到本地偏好设置。
 */
internal fun persistBiliSession(preferences: SharedPreferences, session: BiliSession) {
    preferences.edit()
        .putString("sess_data", session.sessData)
        .putString("bili_jct", session.biliJct)
        .putString("dede_user_id", session.dedeUserId)
        .putString("dede_user_id_ckmd5", session.dedeUserIdCkMd5)
        .apply()
}

/**
 * 尝试从本地缓存恢复 B 站登录态和收藏夹列表。
 */
internal suspend fun restoreSavedSession(preferences: SharedPreferences): Result<SessionRestoreResult>? {
    val savedSessData = preferences.getString("sess_data", null)
    if (savedSessData.isNullOrBlank()) return null

    return runCatching {
        BiliIntegration.restoreSession(
            BiliSession(
                sessData = savedSessData,
                biliJct = preferences.getString("bili_jct", null),
                dedeUserId = preferences.getString("dede_user_id", null),
                dedeUserIdCkMd5 = preferences.getString("dede_user_id_ckmd5", null)
            )
        )
        val user = BiliIntegration.getCurrentUserProfile()
        val importedPlaylists = BiliIntegration.importFavoritePlaylists(user.mid)
        SessionRestoreResult(
            loginState = LoginUiState(
                userName = user.name,
                avatarUrl = user.avatarUrl,
                statusText = if (importedPlaylists.isEmpty()) {
                    "已恢复登录 ${user.name}，但暂未同步到可用收藏夹"
                } else {
                    "已恢复登录 ${user.name}，已读取 ${importedPlaylists.size} 个 B 站收藏夹"
                }
            ),
            importedPlaylists = importedPlaylists
        )
    }
}

/**
 * 拉取当前账号的最新远程收藏夹列表。
 */
internal suspend fun syncFavoritePlaylists(userName: String?): Result<FavoriteSyncResult> {
    if (userName.isNullOrBlank()) {
        return Result.failure(IllegalStateException("请先登录后再同步收藏夹"))
    }

    return runCatching {
        val user = BiliIntegration.getCurrentUserProfile()
        val importedPlaylists = BiliIntegration.importFavoritePlaylists(user.mid)
        FavoriteSyncResult(
            loginState = LoginUiState(
                userName = user.name,
                avatarUrl = user.avatarUrl,
                statusText = if (importedPlaylists.isEmpty()) {
                    "已同步最新收藏夹，但当前没有可用收藏夹"
                } else {
                    "已同步最新收藏夹，共 ${importedPlaylists.size} 个，歌曲将在打开时加载"
                }
            ),
            importedPlaylists = importedPlaylists
        )
    }
}

/**
 * 请求搜索首页结果。
 */
internal suspend fun searchSongs(keyword: String): Result<BiliSearchPageResult> {
    return runCatching {
        BiliIntegration.searchSongs(keyword, page = 1)
    }
}

/**
 * 请求搜索下一页结果。
 */
internal suspend fun loadMoreSearchSongs(keyword: String, nextPage: Int): Result<BiliSearchPageResult> {
    return runCatching {
        BiliIntegration.searchSongs(keyword, page = nextPage)
    }
}
