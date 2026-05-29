package com.codex.musicprototype

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.isActive

@Stable
internal class ArtworkRotationController {
    private var trackedKey: Any? by mutableStateOf(null)
    private var anchorDegrees by mutableFloatStateOf(0f)
    private var anchorElapsedRealtimeMs by mutableLongStateOf(0L)
    private var rotating by mutableStateOf(false)
    private var degreesPerSecond by mutableFloatStateOf(12f)
    private var generationState by mutableIntStateOf(0)

    val generation: Int
        get() = generationState

    val isRotating: Boolean
        get() = rotating

    fun sync(
        rotationKey: Any?,
        shouldRotate: Boolean,
        speedDegreesPerSecond: Float = 12f
    ) {
        val now = SystemClock.elapsedRealtime()
        if (trackedKey != rotationKey) {
            trackedKey = rotationKey
            anchorDegrees = 0f
            anchorElapsedRealtimeMs = now
            degreesPerSecond = speedDegreesPerSecond
            rotating = shouldRotate && rotationKey != null
            generationState += 1
            return
        }

        val currentDegrees = currentDegrees(now)
        var changed = false
        if (degreesPerSecond != speedDegreesPerSecond) {
            degreesPerSecond = speedDegreesPerSecond
            anchorDegrees = currentDegrees
            anchorElapsedRealtimeMs = now
            changed = true
        }
        val targetRotating = shouldRotate && rotationKey != null
        if (rotating != targetRotating) {
            anchorDegrees = currentDegrees
            anchorElapsedRealtimeMs = now
            rotating = targetRotating
            changed = true
        }
        if (changed) {
            generationState += 1
        }
    }

    fun currentDegrees(nowElapsedRealtimeMs: Long = SystemClock.elapsedRealtime()): Float {
        if (trackedKey == null) return 0f
        if (!rotating) return anchorDegrees
        val elapsedMs = (nowElapsedRealtimeMs - anchorElapsedRealtimeMs).coerceAtLeast(0L)
        val degrees = anchorDegrees + (elapsedMs / 1000f) * degreesPerSecond
        val normalized = degrees % 360f
        return if (normalized < 0f) normalized + 360f else normalized
    }
}

@Composable
internal fun rememberArtworkRotationController(): ArtworkRotationController = remember {
    ArtworkRotationController()
}

@Composable
internal fun rememberPlaybackArtworkRotationDegrees(
    controller: ArtworkRotationController?,
    rotationKey: Any?
): Float {
    if (controller == null || rotationKey == null) return 0f

    val generation = controller.generation
    var rotationDegrees by remember(controller, rotationKey) {
        mutableFloatStateOf(controller.currentDegrees())
    }

    LaunchedEffect(controller, rotationKey, generation) {
        rotationDegrees = controller.currentDegrees()
    }

    LaunchedEffect(controller, rotationKey, generation) {
        if (!controller.isRotating) return@LaunchedEffect
        while (isActive) {
            withFrameNanos {
                rotationDegrees = controller.currentDegrees()
            }
        }
    }

    return rotationDegrees
}
