package com.codex.musicprototype

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.graphics.vector.ImageVector

sealed class RootScreen(val route: String) {
    data object Search : RootScreen("search")
    data object My : RootScreen("my")
    data object Settings : RootScreen("settings")
    data object SettingsAppearance : RootScreen("settings/appearance")
    data object SettingsHiddenPlaylists : RootScreen("settings/hidden-playlists")
    data object SettingsPlayback : RootScreen("settings/playback")
    data object SettingsCache : RootScreen("settings/cache")
    data object PlaylistDetail : RootScreen("playlist/{id}") {
        fun create(id: Int) = "playlist/$id"
    }

    data object Player : RootScreen("player/{id}?nonce={nonce}") {
        fun create(id: Int, nonce: Int) = "player/$id?nonce=$nonce"
    }

    data object PlayerComments : RootScreen("player/{id}/comments") {
        fun create(id: Int) = "player/$id/comments"
    }
}

data class NavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

fun appTabs(): List<NavTab> = listOf(
    NavTab(RootScreen.Search.route, "搜索", Icons.Default.Search),
    NavTab(RootScreen.My.route, "我的", Icons.Default.Person)
)
