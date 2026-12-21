package com.codex.musicprototype

import org.json.JSONArray
import org.json.JSONObject

internal const val PlaylistCoverCachePreferenceKey = "playlist_cover_cache"
internal const val SearchHistoryPreferenceKey = "search_history"
internal const val PlaybackSessionSongPreferenceKey = "playback_session_song"
internal const val PlaybackSessionQueuePreferenceKey = "playback_session_queue"
internal const val PlaybackSessionSourcePreferenceKey = "playback_session_source"
internal const val PlaybackSessionProgressPreferenceKey = "playback_session_progress"
internal const val PlaybackTimelinePreferencePrefix = "playback_timeline_"

internal fun serializePlaybackTimeline(timeline: PlaybackTimeline): String = JSONObject().apply {
    put("bvid", timeline.bvid)
    put("parts", JSONArray().apply {
        timeline.parts.forEach { part ->
            put(JSONObject().apply {
                put("cid", part.cid)
                put("title", part.title)
                put("startMillis", part.startMillis)
                put("durationMillis", part.durationMillis)
            })
        }
    })
}.toString()

internal fun parsePlaybackTimeline(raw: String?): PlaybackTimeline? = runCatching {
    val json = JSONObject(raw ?: return null)
    val bvid = json.getString("bvid")
    val array = json.getJSONArray("parts")
    var startMillis = 0L
    val parts = buildList {
        for (index in 0 until array.length()) {
            val item = array.getJSONObject(index)
            val duration = item.getLong("durationMillis")
            require(duration > 0L)
            add(PlaybackPart(item.getLong("cid"), item.getString("title"), startMillis, duration))
            startMillis += duration
        }
    }
    require(parts.isNotEmpty())
    PlaybackTimeline(bvid, parts)
}.getOrNull()

internal const val PlaybackSessionWasPlayingPreferenceKey = "playback_session_was_playing"
internal const val PlaybackSessionFavoritePreferenceKey = "playback_session_favorite"
internal const val PlaybackModePreferenceKey = "playback_mode"
internal const val AutoPlayLastSongPreferenceKey = "auto_play_last_song"
internal const val PlaybackSpeedPreferenceKey = "playback_speed"
internal const val PlaybackSpeedPitchFollowsSpeedPreferenceKey = "playback_speed_pitch_follows_speed"
internal const val AutoCacheFavoritesPreferenceKey = "auto_cache_favorites"
internal const val CacheAudioOnlyPreferenceKey = "cache_audio_only"

/**
 * 解析歌单封面缓存的本地 JSON 表示。
 */
internal fun parsePlaylistCoverCache(raw: String?): Map<Int, String> {
    if (raw.isNullOrBlank()) return emptyMap()
    val json = runCatching { JSONObject(raw) }.getOrNull() ?: return emptyMap()
    return buildMap {
        json.keys().forEach { key ->
            key.toIntOrNull()?.let { playlistId ->
                json.optString(key)
                    .takeIf { it.isNotBlank() }
                    ?.let { coverUrl -> put(playlistId, coverUrl) }
            }
        }
    }
}

/**
 * 将歌单封面缓存序列化为 JSON 字符串。
 */
internal fun serializePlaylistCoverCache(cache: Map<Int, String>): String {
    return JSONObject().apply {
        cache.forEach { (playlistId, coverUrl) ->
            put(playlistId.toString(), coverUrl)
        }
    }.toString()
}

/**
 * 将歌曲对象转换为可持久化的 JSON 结构。
 */
internal fun Song.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("title", title)
    put("artist", artist)
    put("album", album)
    put("durationSeconds", durationSeconds)
    put("coverUrl", coverUrl)
    put("sourceUrl", sourceUrl)
    streamInfo?.let { info ->
        put(
            "streamInfo",
            JSONObject().apply {
                put("bvid", info.bvid)
                put("cid", info.cid)
                put("aid", info.aid)
            }
        )
    }
}

/**
 * 从 JSON 结构恢复单首歌曲对象。
 */
internal fun parseSong(raw: JSONObject?): Song? {
    if (raw == null) return null
    val id = raw.optInt("id", 0)
    val title = raw.optString("title")
    if (id == 0 || title.isBlank()) return null
    val streamInfoJson = raw.optJSONObject("streamInfo")
    return Song(
        id = id,
        title = title,
        artist = raw.optString("artist"),
        album = raw.optString("album"),
        durationSeconds = raw.optInt("durationSeconds", 0).coerceAtLeast(0),
        streamInfo = streamInfoJson?.optString("bvid")
            ?.takeIf { it.isNotBlank() }
            ?.let { bvid ->
                BiliStreamInfo(
                    bvid = bvid,
                    cid = streamInfoJson.optLong("cid").takeIf { it > 0 },
                    aid = streamInfoJson.optLong("aid").takeIf { it > 0 }
                )
            },
        coverUrl = raw.optString("coverUrl").takeIf { it.isNotBlank() },
        sourceUrl = raw.optString("sourceUrl").takeIf { it.isNotBlank() }
    )
}

/**
 * 将歌曲列表序列化为 JSON 数组字符串。
 */
internal fun serializeSongs(songs: List<Song>): String = JSONArray().apply {
    songs.forEach { put(it.toJson()) }
}.toString()

/**
 * 从 JSON 数组字符串恢复歌曲列表。
 */
internal fun parseSongs(raw: String?): List<Song> {
    if (raw.isNullOrBlank()) return emptyList()
    val array = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
    return buildList {
        for (index in 0 until array.length()) {
            parseSong(array.optJSONObject(index))?.let(::add)
        }
    }
}

/**
 * 将字符串列表序列化为 JSON 数组字符串。
 */
internal fun serializeStringList(values: List<String>): String = JSONArray().apply {
    values.forEach(::put)
}.toString()

/**
 * 从 JSON 数组字符串恢复字符串列表。
 */
internal fun parseStringList(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return emptyList()
    val array = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
    return buildList {
        for (index in 0 until array.length()) {
            array.optString(index)
                .takeIf { it.isNotBlank() }
                ?.let(::add)
        }
    }
}
