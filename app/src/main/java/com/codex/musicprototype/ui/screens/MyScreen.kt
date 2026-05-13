package com.codex.musicprototype

import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.codex.musicprototype.ui.theme.Emerald400
import com.codex.musicprototype.ui.theme.Emerald600
import com.codex.musicprototype.ui.theme.Pink400
import com.codex.musicprototype.ui.theme.Pink500
import com.codex.musicprototype.ui.theme.Zinc400
import com.codex.musicprototype.ui.theme.Zinc500
import com.codex.musicprototype.ui.theme.Zinc800

@Composable
fun MyPage(
    darkTheme: Boolean,
    playlists: List<Playlist>,
    hiddenPlaylistIds: Collection<Int>,
    loginState: LoginUiState,
    onStartQrLogin: () -> Unit,
    onStartWebLogin: () -> Unit,
    onSyncWebLogin: () -> Unit,
    onCloseWebLogin: () -> Unit,
    onSyncFavorites: () -> Unit,
    onOpenSettings: () -> Unit,
    onLogout: () -> Unit,
    onHidePlaylist: (Int) -> Unit,
    onOpenPlaylist: (Int) -> Unit
) {
    val importedPlaylists = playlists.filter { it.remoteMediaId != null && !hiddenPlaylistIds.contains(it.id) }

    GradientBackground(darkTheme = darkTheme, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                if (loginState.userName != null) {
                    IconButton(onClick = onSyncFavorites) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "同步收藏夹",
                            tint = if (darkTheme) Emerald400 else Pink500
                        )
                    }
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "打开设置",
                        tint = if (darkTheme) Emerald400 else Pink500
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .shadow(12.dp, CircleShape)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = if (darkTheme) listOf(Emerald600, Emerald400) else listOf(Pink400, Pink500)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (!loginState.avatarUrl.isNullOrBlank()) {
                        SongArtwork(
                            coverUrl = loginState.avatarUrl,
                            darkTheme = darkTheme,
                            modifier = Modifier.fillMaxSize(),
                            shape = CircleShape,
                            iconSize = 40.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = loginState.userName ?: "未登录",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (loginState.userName != null) {
                    IconButton(onClick = onLogout) {
                        Icon(
                            imageVector = Icons.Default.ExitToApp,
                            contentDescription = "退出登录",
                            tint = if (darkTheme) Emerald400 else Pink500
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            if (loginState.userName == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GradientButton(
                        label = "扫码",
                        darkTheme = darkTheme,
                        modifier = Modifier.weight(1f),
                        onClick = onStartQrLogin
                    )
                    GradientButton(
                        label = "网页授权",
                        darkTheme = darkTheme,
                        modifier = Modifier.weight(1f),
                        onClick = onStartWebLogin
                    )
                }
                if (loginState.qrPayload != null) {
                    Spacer(modifier = Modifier.height(18.dp))
                    QrLoginCard(
                        darkTheme = darkTheme,
                        qrPayload = loginState.qrPayload,
                        isBusy = loginState.isBusy
                    )
                }
                if (!loginState.webLoginUrl.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(18.dp))
                    WebLoginCard(
                        darkTheme = darkTheme,
                        url = loginState.webLoginUrl,
                        onSync = onSyncWebLogin,
                        onClose = onCloseWebLogin
                    )
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
            if (importedPlaylists.isNotEmpty()) {
                Text(
                    text = "B站收藏夹",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(12.dp))
                importedPlaylists.forEach { playlist ->
                    SettingCard(
                        darkTheme = darkTheme,
                        label = playlist.name,
                        count = "${playlist.totalCount}首",
                        onHide = { onHidePlaylist(playlist.id) },
                        onClick = { onOpenPlaylist(playlist.id) }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun WebLoginCard(
    darkTheme: Boolean,
    url: String,
    onSync: () -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(if (darkTheme) Zinc800 else Color.White)
            .padding(12.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "网页登录授权",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "关闭登录页")
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White)
            ) {
                AndroidView(
                    factory = { context ->
                        WebView(context).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.userAgentString =
                                "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 " +
                                    "(KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
                            webViewClient = WebViewClient()
                            webChromeClient = WebChromeClient()
                            loadUrl(url)
                        }
                    },
                    update = { webView ->
                        if (webView.url != url) {
                            webView.loadUrl(url)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "登录完成后点击下方按钮同步账号和收藏夹。",
                color = if (darkTheme) Zinc400 else Zinc500
            )
            Spacer(modifier = Modifier.height(12.dp))
            GradientButton(
                label = "我已登录，立即同步",
                darkTheme = darkTheme,
                modifier = Modifier.fillMaxWidth(),
                onClick = onSync
            )
        }
    }
}
