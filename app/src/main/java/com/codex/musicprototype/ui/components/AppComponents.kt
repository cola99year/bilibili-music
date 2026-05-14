package com.codex.musicprototype

import android.graphics.BlurMaskFilter
import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NavigateNext
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import coil.compose.AsyncImage
import com.codex.musicprototype.ui.theme.Emerald400
import com.codex.musicprototype.ui.theme.Emerald600
import com.codex.musicprototype.ui.theme.Emerald900
import com.codex.musicprototype.ui.theme.Pink100
import com.codex.musicprototype.ui.theme.Pink200
import com.codex.musicprototype.ui.theme.Pink400
import com.codex.musicprototype.ui.theme.Pink500
import com.codex.musicprototype.ui.theme.Zinc400
import com.codex.musicprototype.ui.theme.Zinc500
import com.codex.musicprototype.ui.theme.Zinc700
import com.codex.musicprototype.ui.theme.Zinc800
import com.codex.musicprototype.ui.theme.Zinc900
import com.codex.musicprototype.ui.theme.Zinc950
import kotlinx.coroutines.delay

@Composable
fun BottomTabs(
    navController: NavHostController,
    tabs: List<NavTab>,
    darkTheme: Boolean
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val insetPadding = with(LocalDensity.current) { WindowInsets.navigationBars.getBottom(this).toDp() }
    var lastNavigationAt by remember { mutableLongStateOf(0L) }
    var pendingRoute by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(currentRoute, pendingRoute) {
        val targetRoute = pendingRoute ?: return@LaunchedEffect
        if (currentRoute == targetRoute) {
            delay(260)
            if (currentRoute == targetRoute) {
                pendingRoute = null
            }
        } else if (SystemClock.elapsedRealtime() - lastNavigationAt > 320L) {
            pendingRoute = null
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (darkTheme) Zinc900 else Color.White)
            .padding(top = 0.dp, bottom = 2.dp + insetPadding),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        tabs.forEach { tab ->
            val selected = currentRoute == tab.route || pendingRoute == tab.route
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        val now = SystemClock.elapsedRealtime()
                        if (selected || now - lastNavigationAt < 220L) return@clickable
                        lastNavigationAt = now
                        pendingRoute = tab.route
                        navController.navigate(tab.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                inclusive = false
                            }
                            launchSingleTop = true
                        }
                    }
                    .padding(horizontal = 18.dp, vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = tab.label,
                    tint = if (selected) {
                        if (darkTheme) Emerald400 else Pink500
                    } else {
                        Zinc400
                    }
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = tab.label,
                    fontSize = 10.sp,
                    color = if (selected) {
                        if (darkTheme) Emerald400 else Pink500
                    } else {
                        Zinc400
                    }
                )
            }
        }
    }
}

@Composable
fun MiniPlayer(
    song: Song,
    isPlaying: Boolean,
    rotationDegrees: Float,
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
    onOpenPlayer: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit
) {
    val density = LocalDensity.current
    val miniHeight = with(density) { 58.sp.toDp() }.coerceIn(56.dp, 66.dp)
    val shape = RoundedCornerShape(percent = 50)
    val containerColor = if (darkTheme) Color(0xFF181B20) else Color(0xFFFCFCFE)
    val shadowColor = if (darkTheme) {
        Color.Black.copy(alpha = 0.44f)
    } else {
        Color.Black.copy(alpha = 0.20f)
    }
    Box(
        modifier = Modifier
            .then(modifier)
            .fillMaxWidth()
            .padding(start = 10.dp, top = 10.dp, end = 10.dp, bottom = 4.dp)
            .drawBehind {
                val blurRadiusPx = 30.dp.toPx()
                val spreadInsetPx = 6.dp.toPx()
                val left = spreadInsetPx
                val top = spreadInsetPx
                val right = size.width - spreadInsetPx
                val bottom = size.height - spreadInsetPx
                val radius = (bottom - top) / 2f

                drawIntoCanvas { canvas ->
                    val paint = android.graphics.Paint().apply {
                        isAntiAlias = true
                        color = shadowColor.toArgb()
                        maskFilter = BlurMaskFilter(blurRadiusPx, BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.nativeCanvas.drawRoundRect(
                        left,
                        top,
                        right,
                        bottom,
                        radius,
                        radius,
                        paint
                    )
                }
            }
            .zIndex(1f)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onOpenPlayer() },
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = shape,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            border = null,
            colors = CardDefaults.cardColors(containerColor = containerColor)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(miniHeight)
                    .padding(start = 4.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RotatingMiniArtwork(
                    coverUrl = song.coverUrl,
                    darkTheme = darkTheme,
                    rotationDegrees = rotationDegrees,
                    modifier = Modifier.size(miniHeight - 6.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = song.artist,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (darkTheme) Zinc400 else Zinc500
                    )
                }
                IconButton(onClick = onPlayPause, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "播放暂停",
                        tint = if (darkTheme) Emerald400 else Pink500
                    )
                }
                IconButton(onClick = onNext, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "下一首",
                        tint = if (darkTheme) Emerald400 else Pink500
                    )
                }
            }
        }
    }
}

@Composable
private fun RotatingMiniArtwork(
    coverUrl: String?,
    darkTheme: Boolean,
    rotationDegrees: Float,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .shadow(10.dp, CircleShape)
                .clip(CircleShape)
                .background(if (darkTheme) Color(0xFF101217) else Color.White)
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { rotationZ = rotationDegrees },
            contentAlignment = Alignment.Center
        ) {
            SongArtwork(
                coverUrl = coverUrl,
                darkTheme = darkTheme,
                modifier = Modifier.matchParentSize(),
                shape = CircleShape,
                iconSize = 22.dp
            )
        }
    }
}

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
            .clip(RoundedCornerShape(14.dp))
            .background(if (darkTheme) Zinc800 else Color.White)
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
                    .clip(CircleShape)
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
    HorizontalDivider(color = if (darkTheme) Color.White.copy(alpha = 0.05f) else Pink100, thickness = 1.dp)
}

@Composable
fun PlaylistSongRow(
    song: Song,
    darkTheme: Boolean,
    isCurrentPlaying: Boolean = false,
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
            modifier = Modifier.weight(1f)
        )
        if (!selectionMode) {
            Spacer(modifier = Modifier.width(10.dp))
            IconButton(
                onClick = onPlayNext,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PlaylistPlay,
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
    HorizontalDivider(color = if (darkTheme) Color.White.copy(alpha = 0.05f) else Pink100, thickness = 1.dp)
}

@Composable
private fun PlaylistSongMeta(
    song: Song,
    darkTheme: Boolean,
    isCurrentPlaying: Boolean = false,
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
fun SettingCard(
    darkTheme: Boolean,
    label: String,
    count: String,
    onHide: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (darkTheme) Zinc800 else Color.White
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
            Text(text = count, color = if (darkTheme) Zinc400 else Zinc500)
            if (onHide != null) {
                Box {
                    IconButton(onClick = { expanded = true }) {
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
            } else {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Default.NavigateNext,
                    contentDescription = null,
                    tint = Zinc400
                )
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    darkTheme: Boolean,
    title: String,
    subtitle: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (darkTheme) Zinc800 else Color.White
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = if (darkTheme) Emerald400 else Pink500,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(text = title, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                textAlign = TextAlign.Center,
                color = if (darkTheme) Zinc400 else Zinc500
            )
        }
    }
}

@Composable
fun GradientButton(
    label: String,
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    compact: Boolean = false,
    onClick: () -> Unit = {}
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(
                Brush.linearGradient(
                    colors = if (darkTheme) listOf(Emerald600, Emerald400) else listOf(Pink400, Pink500)
                )
            )
            .clickable { onClick() }
            .padding(
                horizontal = if (compact) 14.dp else 24.dp,
                vertical = if (compact) 11.dp else 14.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = if (compact) 13.sp else 14.sp
            )
        }
    }
}

@Composable
fun SongArtwork(
    coverUrl: String?,
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
    shape: Shape,
    iconSize: Dp
) {
    if (!coverUrl.isNullOrBlank()) {
        AsyncImage(
            model = coverUrl,
            imageLoader = LocalArtworkImageLoader.current,
            contentDescription = null,
            modifier = modifier
                .clip(shape)
                .background(if (darkTheme) Zinc800 else Color.White),
            contentScale = ContentScale.Crop
        )
    } else {
        Box(
            modifier = modifier
                .clip(shape)
                .background(
                    Brush.linearGradient(
                        colors = if (darkTheme) listOf(Emerald900, Zinc800) else listOf(Pink100, Color.White)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = null,
                tint = if (darkTheme) Emerald400 else Pink500,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

@Composable
fun PlaylistArtwork(
    playlist: Playlist,
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
    shape: Shape
) {
    val firstCover = playlist.songs.firstOrNull()?.coverUrl
    if (!firstCover.isNullOrBlank()) {
        SongArtwork(
            coverUrl = firstCover,
            darkTheme = darkTheme,
            modifier = modifier,
            shape = shape,
            iconSize = 20.dp
        )
    } else {
        Box(
            modifier = modifier
                .clip(shape)
                .background(
                    Brush.linearGradient(
                        colors = if (darkTheme) listOf(Emerald900, Emerald600) else listOf(Pink200, Pink400)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.LibraryMusic, contentDescription = null, tint = Color.White)
        }
    }
}

@Composable
fun QrLoginCard(
    darkTheme: Boolean,
    qrPayload: BiliQrLoginPayload,
    isBusy: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (darkTheme) Zinc800 else Color.White
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "使用 B 站 App 扫描二维码",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(14.dp))
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val boxSize = maxWidth.coerceAtMost(280.dp)
                Box(
                    modifier = Modifier
                        .size(boxSize)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.White)
                        .padding(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = qrPayload.qrImage,
                        contentDescription = "B站扫码登录二维码",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                    if (isBusy) {
                        CircularProgressIndicator(
                            color = Pink500,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "扫码后请在手机上确认，本页会自动同步你的 B 站收藏夹。",
                textAlign = TextAlign.Center,
                color = if (darkTheme) Zinc400 else Zinc500
            )
        }
    }
}

@Composable
fun SecondaryControl(
    icon: ImageVector,
    darkTheme: Boolean,
    buttonSize: Dp = 52.dp,
    iconSize: Dp = 28.dp,
    tint: Color = if (darkTheme) Zinc400 else Zinc500,
    onClick: () -> Unit = {}
) {
    IconButton(onClick = onClick, modifier = Modifier.size(buttonSize)) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun PrimaryControl(
    icon: ImageVector,
    darkTheme: Boolean,
    gradientColors: List<Color> = if (darkTheme) listOf(Emerald600, Emerald400) else listOf(Pink400, Pink500),
    iconTint: Color = Color.White,
    onClick: () -> Unit
) {
    val buttonSize = 62.dp
    val iconSize = 28.dp
    Box(
        modifier = Modifier
            .requiredSize(buttonSize)
            .shadow(14.dp, CircleShape)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = gradientColors,
                    start = Offset.Zero,
                    end = Offset.Infinite
                )
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun GradientBackground(
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val backgroundBrush = remember(darkTheme) {
        Brush.verticalGradient(
            colors = if (darkTheme) listOf(Zinc950, Zinc900) else listOf(Color(0xFFFDF2F8), Color.White)
        )
    }
    Box(
        modifier = modifier.background(backgroundBrush)
    ) {
        content()
    }
}

@Composable
fun TopHintOverlay(
    message: String?,
    darkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    if (message.isNullOrBlank()) return
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .shadow(14.dp, RoundedCornerShape(999.dp), clip = false)
                .clip(RoundedCornerShape(999.dp))
                .background(
                    if (darkTheme) Color(0xD9262C35) else Color(0xE6892D5C)
                )
                .padding(horizontal = 15.dp, vertical = 8.dp)
        )
    }
}

@Composable
fun AppSnackbar(
    data: SnackbarData,
    darkTheme: Boolean
) {
    Snackbar(
        snackbarData = data,
        containerColor = if (darkTheme) Zinc800 else Color.White,
        contentColor = if (darkTheme) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface
    )
}

fun formatTime(seconds: Int): String {
    val minute = seconds / 60
    val second = seconds % 60
    return "%d:%02d".format(minute, second)
}
