package com.codex.musicprototype

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

enum class PlaybackControlCommand {
    PLAY,
    PAUSE,
    TOGGLE,
    NEXT,
    PREVIOUS
}

object PlaybackControlBridge {
    private val _commands = MutableSharedFlow<PlaybackControlCommand>(extraBufferCapacity = 8)
    val commands = _commands.asSharedFlow()

    fun dispatch(command: PlaybackControlCommand) {
        _commands.tryEmit(command)
    }
}
