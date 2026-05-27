package com.codex.musicprototype

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

enum class PlaybackControlCommand {
    PLAY,
    PAUSE,
    TOGGLE,
    NEXT,
    PREVIOUS,
    SEEK_TO
}

// 通知和系统媒体控件会通过这里把控制事件桥接回 Compose 播放状态。
data class PlaybackControlEvent(
    val command: PlaybackControlCommand,
    val positionMs: Long? = null
)

object PlaybackControlBridge {
    private val _commands = MutableSharedFlow<PlaybackControlEvent>(extraBufferCapacity = 8)
    val commands = _commands.asSharedFlow()

    fun dispatch(command: PlaybackControlCommand, positionMs: Long? = null) {
        _commands.tryEmit(PlaybackControlEvent(command = command, positionMs = positionMs))
    }
}
