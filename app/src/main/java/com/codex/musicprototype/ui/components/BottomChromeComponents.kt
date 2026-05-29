package com.codex.musicprototype

import android.graphics.BlurMaskFilter
import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.codex.musicprototype.ui.theme.Emerald400
import com.codex.musicprototype.ui.theme.Pink500
import com.codex.musicprototype.ui.theme.Zinc400
import com.codex.musicprototype.ui.theme.Zinc500
import com.codex.musicprototype.ui.theme.Zinc900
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
internal fun MiniPlayer(
    song: Song,
    isPlaying: Boolean,
    artworkRotationController: ArtworkRotationController,
    artworkStyle: PlayerArtworkStyle,
    isFullyCached: Boolean = false,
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
            ) { onOpenPlayer() }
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
                    artworkRotationController = artworkRotationController,
                    songKey = song.stableKey,
                    darkTheme = darkTheme,
                    shouldRotate = isPlaying && artworkStyle == PlayerArtworkStyle.ROTATING_DISC,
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = song.artist,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (darkTheme) Zinc400 else Zinc500,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isFullyCached) {
                            Spacer(modifier = Modifier.width(6.dp))
                            CachedMediaBadge(darkTheme = darkTheme, kind = CacheBadgeKind.FULL)
                        }
                    }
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
    artworkRotationController: ArtworkRotationController,
    songKey: String,
    darkTheme: Boolean,
    shouldRotate: Boolean,
    modifier: Modifier = Modifier
) {
    val rotationDegrees = rememberPlaybackArtworkRotationDegrees(
        controller = artworkRotationController.takeIf { shouldRotate || it.currentDegrees() > 0f },
        rotationKey = songKey
    )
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
