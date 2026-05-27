package com.codex.musicprototype

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

/**
 * 管理底部标签栏和迷你播放器的显示、动画与过渡状态。
 */
internal class BottomChromeState(
    initialIsPlayerRoute: Boolean,
    initialBottomChromeVisible: Boolean,
    initialTabsVisible: Boolean,
    initialMiniPlayerVisible: Boolean,
    initialSong: Song?
) {
    var ready by mutableStateOf(!initialIsPlayerRoute && initialBottomChromeVisible)
        private set
    var displayed by mutableStateOf(initialBottomChromeVisible)
        private set
    var displayedTabsVisible by mutableStateOf(initialTabsVisible)
        private set
    var displayedMiniPlayerVisible by mutableStateOf(initialMiniPlayerVisible)
        private set
    var displayedMiniPlayerSong by mutableStateOf(initialSong)
        private set
    var heightPx by mutableIntStateOf(0)
    val offsetPx = Animatable(0f)
    val alpha = Animatable(1f)
    private var previousIsPlayerRoute by mutableStateOf(initialIsPlayerRoute)

    /**
     * 根据当前路由和内容状态同步底部区域的显隐动画。
     */
    suspend fun syncVisibility(
        isPlayerRoute: Boolean,
        bottomChromeVisible: Boolean,
        tabsVisible: Boolean,
        miniPlayerVisible: Boolean,
        currentSong: Song?,
        shouldDelayHide: Boolean,
        hiddenOffsetPx: Float,
        revealDelayMs: Long,
        revealDurationMs: Int
    ) {
        if (!bottomChromeVisible) {
            if (shouldDelayHide && displayed) {
                alpha.stop()
                alpha.snapTo(1f)
                alpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 180)
                )
                displayed = false
                displayedTabsVisible = false
                displayedMiniPlayerVisible = false
                displayedMiniPlayerSong = null
                alpha.snapTo(1f)
            } else {
                displayed = false
                displayedTabsVisible = false
                displayedMiniPlayerVisible = false
                displayedMiniPlayerSong = null
            }
            ready = false
        } else if (previousIsPlayerRoute) {
            displayed = true
            displayedTabsVisible = tabsVisible
            displayedMiniPlayerVisible = miniPlayerVisible
            displayedMiniPlayerSong = currentSong
            alpha.snapTo(1f)
            offsetPx.stop()
            offsetPx.snapTo(
                heightPx.takeIf { it > 0 }?.toFloat()?.plus(hiddenOffsetPx * 0.12f)
                    ?: hiddenOffsetPx
            )
            delay(revealDelayMs)
            ready = true
            offsetPx.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = revealDurationMs)
            )
        } else {
            displayed = true
            displayedTabsVisible = tabsVisible
            displayedMiniPlayerVisible = miniPlayerVisible
            displayedMiniPlayerSong = currentSong
            alpha.snapTo(1f)
            ready = true
            offsetPx.snapTo(0f)
        }
        previousIsPlayerRoute = isPlayerRoute
    }

    /**
     * 在非全屏播放器场景下刷新底部区域承载的内容。
     */
    fun syncDisplayedContent(
        isPlayerRoute: Boolean,
        tabsVisible: Boolean,
        miniPlayerVisible: Boolean,
        currentSong: Song?
    ) {
        if (isPlayerRoute || !displayed) return
        displayedTabsVisible = tabsVisible
        displayedMiniPlayerVisible = miniPlayerVisible
        displayedMiniPlayerSong = currentSong
    }

    /**
     * 在打开全屏浮层前预先收起底部区域，避免转场冲突。
     */
    suspend fun prepareForOverlayOpen(shouldAnimate: Boolean) {
        if (!shouldAnimate) return
        ready = false
        runCatching {
            offsetPx.stop()
            offsetPx.snapTo(offsetPx.value.coerceAtLeast(0f))
            offsetPx.animateTo(
                targetValue = 48f,
                animationSpec = tween(
                    durationMillis = 52,
                    easing = LinearEasing
                )
            )
        }
    }
}

/**
 * 记忆底部区域的可动画显示状态。
 */
@Composable
internal fun rememberBottomChromeState(
    isPlayerRoute: Boolean,
    bottomChromeVisible: Boolean,
    tabsVisible: Boolean,
    miniPlayerVisible: Boolean,
    currentSong: Song?
): BottomChromeState = remember {
    BottomChromeState(
        initialIsPlayerRoute = isPlayerRoute,
        initialBottomChromeVisible = bottomChromeVisible,
        initialTabsVisible = tabsVisible,
        initialMiniPlayerVisible = miniPlayerVisible,
        initialSong = currentSong
    )
}
