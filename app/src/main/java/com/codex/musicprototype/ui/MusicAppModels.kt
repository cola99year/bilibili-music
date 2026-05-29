package com.codex.musicprototype

internal data class TransitionUnderlay(
    val route: String,
    val playlistId: Int? = null,
    val scrollSnapshot: ListScrollSnapshot = ListScrollSnapshot(),
    val playerSong: Song? = null,
    val playerContentMode: PlayerContentMode = PlayerContentMode.ARTWORK,
    val playerProgress: Float = 0f
)

internal enum class BatchPlaylistAction {
    COPY,
    MOVE,
    DELETE_CACHE
}

internal data class BatchPlaylistActionState(
    val sourcePlaylistId: Int,
    val songs: List<Song>,
    val action: BatchPlaylistAction
)

enum class CacheBadgeKind {
    AUDIO_ONLY,
    FULL
}

internal enum class CacheClearTarget {
    ARTWORK,
    MEDIA
}

data class ListScrollSnapshot(
    val firstVisibleItemIndex: Int = 0,
    val firstVisibleItemScrollOffset: Int = 0
)
