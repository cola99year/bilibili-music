package com.codex.musicprototype

data class Song(
    val id: Int,
    val title: String,
    val artist: String,
    val album: String,
    val durationSeconds: Int,
    val lyrics: List<String> = emptyList(),
    val streamInfo: BiliStreamInfo? = null,
    val coverUrl: String? = null,
    val sourceUrl: String? = null
)

data class Playlist(
    val id: Int,
    val name: String,
    val songs: List<Song>,
    val coverUrl: String? = null,
    val remoteMediaId: Long? = null,
    val totalCount: Int = songs.size,
    val isLoaded: Boolean = true,
    val isLoading: Boolean = false,
    val loadError: String? = null
)

val Song.stableKey: String
    get() = streamInfo?.bvid ?: id.toString()

fun Song.isSameMedia(other: Song): Boolean {
    val bvid = streamInfo?.bvid
    val otherBvid = other.streamInfo?.bvid
    return if (!bvid.isNullOrBlank() && !otherBvid.isNullOrBlank()) {
        bvid == otherBvid
    } else {
        id == other.id
    }
}
