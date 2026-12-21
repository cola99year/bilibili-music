package com.codex.musicprototype

data class PlaybackPart(
    val cid: Long,
    val title: String,
    val startMillis: Long,
    val durationMillis: Long
) {
    val endMillis: Long
        get() = startMillis + durationMillis
}

data class PlaybackLocation(
    val part: PlaybackPart,
    val positionMillis: Long
)

data class PlaybackTimeline(
    val bvid: String,
    val parts: List<PlaybackPart>
) {
    val durationMillis: Long
        get() = parts.lastOrNull()?.endMillis ?: 0L

    fun locate(positionMillis: Long): PlaybackLocation {
        require(parts.isNotEmpty())
        val position = positionMillis.coerceIn(0L, (durationMillis - 1L).coerceAtLeast(0L))
        val part = parts.firstOrNull { position < it.endMillis } ?: parts.last()
        return PlaybackLocation(part, (position - part.startMillis).coerceAtLeast(0L))
    }

    fun nextPart(cid: Long): PlaybackPart? {
        val index = parts.indexOfFirst { it.cid == cid }
        return if (index >= 0) parts.getOrNull(index + 1) else null
    }

    fun cacheKey(songKey: String, part: PlaybackPart): String =
        if (parts.size > 1) "$songKey:part:${part.cid}" else songKey
}
