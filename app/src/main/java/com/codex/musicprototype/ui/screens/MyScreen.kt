package com.codex.musicprototype

import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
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
    showLoginStatus: Boolean,
    bottomContentPadding: Dp = 0.dp,
    onStartQrLogin: () -> Unit,
    onStartWebLogin: () -> Unit,
    onSyncWebLogin: () -> Unit,
    onCloseWebLogin: () -> Unit,
    onSyncFavorites: () -> Unit,
    onOpenSettings: () -> Unit,
    onLogout: () -> Unit,
    onReorderPlaylists: (List<Int>) -> Unit,
    onHidePlaylist: (Int) -> Unit,
    onOpenPlaylist: (Int) -> Unit
) {
    val importedPlaylists = playlists.filter { it.remoteMediaId != null && !hiddenPlaylistIds.contains(it.id) }
    val importedPlaylistIds = importedPlaylists.map { it.id }
    val importedPlaylistMap = remember(importedPlaylists) { importedPlaylists.associateBy { it.id } }
    val density = LocalDensity.current
    var playlistRowHeightPx by remember { mutableIntStateOf(0) }
    val reorderStepPx = playlistRowHeightPx.takeIf { it > 0 }?.toFloat() ?: with(density) { 54.dp.toPx() }
    var draggingPlaylistId by remember { mutableStateOf<Int?>(null) }
    var dragOffsetY by remember { mutableStateOf(0f) }
    val orderedPlaylistIds = remember { mutableStateListOf<Int>() }
    val latestImportedPlaylistIds by rememberUpdatedState(importedPlaylistIds)

    LaunchedEffect(importedPlaylistIds, draggingPlaylistId) {
        if (draggingPlaylistId != null) return@LaunchedEffect
        orderedPlaylistIds.clear()
        orderedPlaylistIds.addAll(importedPlaylistIds)
    }

    GradientBackground(darkTheme = darkTheme, modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 20.dp + bottomContentPadding),
            userScrollEnabled = draggingPlaylistId == null
        ) {
            item("topActions") {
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
            }
            item("profile") {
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
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = "退出登录",
                                tint = if (darkTheme) Emerald400 else Pink500
                            )
                        }
                    }
                }
            }
            item("profileSpacer") { Spacer(modifier = Modifier.height(16.dp)) }
            if (showLoginStatus) {
                item("loginStatus") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (darkTheme) Zinc800 else Color.White)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (loginState.isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = if (darkTheme) Emerald400 else Pink500
                            )
                        }
                        Text(
                            text = loginState.statusText,
                            color = if (darkTheme) Zinc400 else Zinc500
                        )
                    }
                }
                item("loginStatusSpacer") { Spacer(modifier = Modifier.height(14.dp)) }
            }
            if (loginState.userName == null) {
                item("loginActions") {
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
                }
                if (loginState.qrPayload != null) {
                    item("qrLoginSpacer") { Spacer(modifier = Modifier.height(18.dp)) }
                    item("qrLoginCard") {
                        QrLoginCard(
                            darkTheme = darkTheme,
                            qrPayload = loginState.qrPayload,
                            isBusy = loginState.isBusy
                        )
                    }
                }
                if (!loginState.webLoginUrl.isNullOrBlank()) {
                    item("webLoginSpacer") { Spacer(modifier = Modifier.height(18.dp)) }
                    item("webLoginCard") {
                        WebLoginCard(
                            darkTheme = darkTheme,
                            url = loginState.webLoginUrl,
                            onSync = onSyncWebLogin,
                            onClose = onCloseWebLogin
                        )
                    }
                }
            }
            item("playlistSectionTopSpacer") { Spacer(modifier = Modifier.height(32.dp)) }
            if (orderedPlaylistIds.isNotEmpty()) {
                item("playlistHeader") {
                    Text(
                        text = "B站收藏夹",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                item("playlistHeaderSpacer") { Spacer(modifier = Modifier.height(6.dp)) }
                itemsIndexed(
                    items = orderedPlaylistIds,
                    key = { _, playlistId -> playlistId }
                ) { index, playlistId ->
                    val playlist = importedPlaylistMap[playlistId] ?: return@itemsIndexed
                    PlaylistCollectionRow(
                        playlist = playlist,
                        darkTheme = darkTheme,
                        isDragging = draggingPlaylistId == playlist.id,
                        dragOffsetY = if (draggingPlaylistId == playlist.id) dragOffsetY else 0f,
                        shape = when {
                            orderedPlaylistIds.size == 1 -> RoundedCornerShape(24.dp)
                            index == 0 -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                            index == orderedPlaylistIds.lastIndex -> RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
                            else -> RoundedCornerShape(18.dp)
                        },
                        showDivider = index != orderedPlaylistIds.lastIndex,
                        onDragMove = { deltaY ->
                            dragOffsetY += deltaY
                            var currentIndex = orderedPlaylistIds.indexOf(playlist.id)
                            while (dragOffsetY >= reorderStepPx && currentIndex in 0 until orderedPlaylistIds.lastIndex) {
                                orderedPlaylistIds.removeAt(currentIndex)
                                orderedPlaylistIds.add(currentIndex + 1, playlist.id)
                                dragOffsetY -= reorderStepPx
                                currentIndex += 1
                            }
                            while (dragOffsetY <= -reorderStepPx && currentIndex > 0) {
                                orderedPlaylistIds.removeAt(currentIndex)
                                orderedPlaylistIds.add(currentIndex - 1, playlist.id)
                                dragOffsetY += reorderStepPx
                                currentIndex -= 1
                            }
                        },
                        onDragStart = {
                            draggingPlaylistId = playlist.id
                            dragOffsetY = 0f
                        },
                        onDragEnd = {
                            if (orderedPlaylistIds.toList() != latestImportedPlaylistIds) {
                                onReorderPlaylists(orderedPlaylistIds.toList())
                            }
                            draggingPlaylistId = null
                            dragOffsetY = 0f
                        },
                        onMeasuredHeight = { measuredHeight ->
                            if (measuredHeight > 0) {
                                playlistRowHeightPx = measuredHeight
                            }
                        },
                        onHide = { onHidePlaylist(playlist.id) },
                        onClick = { onOpenPlaylist(playlist.id) }
                    )
                }
            }
            item("pageBottomSpacer") { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun PlaylistCollectionRow(
    playlist: Playlist,
    darkTheme: Boolean,
    isDragging: Boolean,
    dragOffsetY: Float,
    shape: RoundedCornerShape,
    showDivider: Boolean,
    onDragStart: () -> Unit,
    onDragMove: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onMeasuredHeight: (Int) -> Unit,
    onHide: () -> Unit,
    onClick: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationY = dragOffsetY
                alpha = if (isDragging) 0.96f else 1f
            }
            .zIndex(if (isDragging) 1f else 0f)
            .clip(shape)
            .background(if (isDragging) {
                if (darkTheme) Color.White.copy(alpha = 0.03f) else Color(0xFFFDF2F8)
            } else {
                Color.Transparent
            })
            .onSizeChanged { onMeasuredHeight(it.height) }
            .pointerInput(playlist.id) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { onDragStart() },
                    onDragEnd = onDragEnd,
                    onDragCancel = onDragEnd,
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDragMove(dragAmount.y)
                    }
                )
            }
            .clickable { onClick() }
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SongArtwork(
            coverUrl = playlist.coverUrl ?: playlist.songs.firstOrNull()?.coverUrl,
            darkTheme = darkTheme,
            modifier = Modifier.size(52.dp),
            shape = RoundedCornerShape(percent = 9),
            iconSize = 24.dp
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = playlist.name,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${playlist.totalCount}首",
                fontSize = MaterialTheme.typography.bodySmall.fontSize,
                color = if (darkTheme) Zinc400 else Zinc500
            )
        }
        Box {
            IconButton(onClick = { expanded = true }, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "更多操作",
                    tint = Zinc400
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text("隐藏") },
                    onClick = {
                        expanded = false
                        onHide()
                    }
                )
            }
        }
    }
    if (showDivider) {
        HorizontalDivider(
            modifier = Modifier.padding(start = 70.dp),
            color = if (darkTheme) Color.White.copy(alpha = 0.05f) else com.codex.musicprototype.ui.theme.Pink100,
            thickness = 1.dp
        )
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
