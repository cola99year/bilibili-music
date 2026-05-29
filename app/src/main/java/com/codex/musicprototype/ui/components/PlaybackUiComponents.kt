package com.codex.musicprototype

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.codex.musicprototype.ui.theme.Emerald400
import com.codex.musicprototype.ui.theme.Pink500
import com.codex.musicprototype.ui.theme.Zinc500
import com.codex.musicprototype.ui.theme.Zinc800
import com.codex.musicprototype.ui.theme.Zinc900
import com.codex.musicprototype.ui.theme.Zinc950

@Composable
fun SecondaryControl(
    icon: ImageVector,
    darkTheme: Boolean,
    buttonSize: Dp = 52.dp,
    iconSize: Dp = 28.dp,
    tint: Color = if (darkTheme) com.codex.musicprototype.ui.theme.Zinc400 else Zinc500,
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
    containerColor: Color = Color.White,
    shadowColor: Color = Color.Black.copy(alpha = 0.14f),
    iconTint: Color = Color.White,
    onClick: () -> Unit
) {
    val buttonSize = 70.dp
    val iconSize = 31.dp
    Box(
        modifier = Modifier
            .requiredSize(buttonSize)
            .shadow(18.dp, CircleShape, ambientColor = shadowColor, spotColor = shadowColor)
            .clip(CircleShape)
            .background(containerColor)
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
        contentColor = MaterialTheme.colorScheme.onSurface
    )
}

fun formatTime(seconds: Int): String {
    val minute = seconds / 60
    val second = seconds % 60
    return "%d:%02d".format(minute, second)
}

fun formatPlaybackSpeedLabel(speed: Float): String {
    val normalized = ((speed * 20f).toInt() / 20f)
    return if (kotlin.math.abs(normalized * 10f - kotlin.math.round(normalized * 10f)) < 0.001f) {
        String.format("%.1fx", normalized)
    } else {
        String.format("%.2fx", normalized)
    }
}
