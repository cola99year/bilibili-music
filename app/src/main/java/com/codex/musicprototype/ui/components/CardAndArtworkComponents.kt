package com.codex.musicprototype

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
import com.codex.musicprototype.ui.theme.Zinc800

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
        androidx.compose.foundation.layout.Row(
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
                    imageVector = Icons.AutoMirrored.Filled.NavigateNext,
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
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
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
        androidx.compose.foundation.layout.Row(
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
                fontWeight = FontWeight.SemiBold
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
    val firstCover = playlist.coverUrl ?: playlist.songs.firstOrNull()?.coverUrl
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
