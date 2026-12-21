package com.codex.musicprototype

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.net.CookieHandler
import java.net.CookieManager
import java.net.CookiePolicy
import java.net.HttpCookie
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import kotlin.math.abs

data class BiliUserProfile(
    val mid: Long,
    val name: String,
    val avatarUrl: String? = null
)

data class BiliSearchPageResult(
    val songs: List<Song>,
    val rawCount: Int
)

data class BiliSession(
    val sessData: String,
    val biliJct: String?,
    val dedeUserId: String?,
    val dedeUserIdCkMd5: String?
)

data class BiliStreamInfo(
    val bvid: String,
    val cid: Long? = null,
    val aid: Long? = null
)

data class BiliPlayableSource(
    val audioUrl: String,
    val durationMillis: Long,
    val referer: String,
    val qualityLabel: String? = null,
    val qualityKey: String? = null
)

data class BiliVideoSource(
    val videoUrl: String,
    val width: Int,
    val height: Int,
    val bandwidth: Int,
    val qualityLabel: String
)

data class BiliPlayableMediaSource(
    val audioUrl: String,
    val videoUrl: String,
    val durationMillis: Long,
    val referer: String,
    val qualityLabel: String
)

data class BiliAudioQualityOption(
    val key: String,
    val label: String,
    val bandwidth: Int
)

data class BiliChapter(
    val title: String,
    val startMillis: Long,
    val endMillis: Long? = null
)

data class BiliComment(
    val id: Long,
    val rootId: Long,
    val authorName: String,
    val authorAvatarUrl: String?,
    val message: String,
    val likeCount: Int,
    val replyCount: Int,
    val publishTimeText: String,
    val replies: List<BiliComment> = emptyList()
)

data class BiliCommentPage(
    val comments: List<BiliComment>,
    val page: Int,
    val totalCount: Int,
    val hasMore: Boolean
)

data class BiliQrLoginPayload(
    val loginUrl: String,
    val qrKey: String,
    val qrImage: ImageBitmap
)

enum class BiliQrPollStatus {
    WaitingScan,
    WaitingConfirm,
    Success,
    Expired
}

data class BiliQrPollResult(
    val status: BiliQrPollStatus,
    val message: String,
    val confirmUrl: String? = null
)

private data class HttpResponse(
    val code: Int,
    val body: String,
    val headers: Map<String, List<String>>
)

private data class CachedPlayableEntry(
    val source: BiliPlayableSource,
    val cachedAtMillis: Long
)

private data class CachedPlayableMediaEntry(
    val source: BiliPlayableMediaSource,
    val cachedAtMillis: Long
)

private object BiliCookieStore {
    val manager: CookieManager = CookieManager().apply {
        setCookiePolicy(CookiePolicy.ACCEPT_ALL)
    }

    init {
        CookieHandler.setDefault(manager)
    }

    fun clear() {
        manager.cookieStore.removeAll()
    }

    fun cookieHeader(url: String): String {
        val cookies = manager.cookieStore.get(URI(url))
        return cookies.joinToString("; ") { "${it.name}=${it.value}" }
    }

    fun saveCookiesFromLoginUrl(url: String) {
        val uri = Uri.parse(url)
        val candidates = listOf("SESSDATA", "bili_jct", "DedeUserID", "DedeUserID__ckMd5")
        candidates.forEach { name ->
            uri.getQueryParameter(name)?.takeIf { it.isNotBlank() }?.let { value ->
                saveCookie(name, value)
            }
        }
    }

    private fun saveCookie(name: String, value: String) {
        val cookie = HttpCookie(name, value).apply {
            domain = ".bilibili.com"
            path = "/"
        }
        manager.cookieStore.add(URI("https://api.bilibili.com"), cookie)
        manager.cookieStore.add(URI("https://passport.bilibili.com"), cookie)
    }

    fun restoreCookie(name: String, value: String) {
        saveCookie(name, value)
    }
}

object BiliIntegration {
    private val cidCache = linkedMapOf<String, Long>()
    private val playableSourceCache = linkedMapOf<String, CachedPlayableEntry>()
    private val playableMediaSourceCache = linkedMapOf<String, CachedPlayableMediaEntry>()
    private val playableOptionsCache = linkedMapOf<String, List<BiliAudioQualityOption>>()
    private val chapterCache = linkedMapOf<String, List<BiliChapter>>()
    private val playbackTimelineCache = linkedMapOf<String, PlaybackTimeline>()
    private val playableSourceInFlight = linkedMapOf<String, CompletableDeferred<BiliPlayableSource>>()
    private val playableMediaSourceInFlight = linkedMapOf<String, CompletableDeferred<BiliPlayableMediaSource>>()
    private val playableSourceLock = Any()
    private val playableMediaSourceLock = Any()
    private const val PLAYABLE_SOURCE_CACHE_TTL_MS = 10 * 60 * 1000L

    fun webLoginUrl(): String = "https://passport.bilibili.com/h5-app/passport/login"

    fun sessionFromCookieHeader(cookieHeader: String?): BiliSession? {
        if (cookieHeader.isNullOrBlank()) return null
        val cookieMap = buildMap {
            cookieHeader.split(";").forEach { item ->
                val separator = item.indexOf('=')
                if (separator > 0) {
                    put(
                        item.substring(0, separator).trim(),
                        item.substring(separator + 1).trim()
                    )
                }
            }
        }
        val sessData = cookieMap["SESSDATA"] ?: return null
        return BiliSession(
            sessData = sessData,
            biliJct = cookieMap["bili_jct"],
            dedeUserId = cookieMap["DedeUserID"],
            dedeUserIdCkMd5 = cookieMap["DedeUserID__ckMd5"]
        )
    }

    suspend fun searchSongs(
        keyword: String,
        page: Int = 1
    ): BiliSearchPageResult = withContext(Dispatchers.IO) {
        val encodedKeyword = URLEncoder.encode(keyword, "UTF-8")
        val signedUrl = buildWbiSignedUrl(
            path = "/x/web-interface/wbi/search/type",
            params = linkedMapOf(
                "search_type" to "video",
                "keyword" to keyword,
                "page" to page.toString()
            )
        )
        val response = retryJson(
            times = 3,
            retryOnBanned = true
        ) {
            getJson(
                url = signedUrl,
                referer = "https://search.bilibili.com/all?keyword=$encodedKeyword"
            )
        }
        val result = requireData(response).optJSONArray("result") ?: JSONArray()
        val songs = buildList {
            for (index in 0 until result.length()) {
                val item = result.optJSONObject(index) ?: continue
                val bvid = item.optString("bvid")
                if (bvid.isBlank()) continue
                val title = item.optString("title")
                    .replace(Regex("<.*?>"), "")
                    .replace("&quot;", "\"")
                    .replace("&#39;", "'")
                    .trim()
                if (title.isBlank()) continue
                val author = item.optString("author").ifBlank { "B站UP主" }
                val duration = parseDurationSeconds(item.optString("duration"))
                add(
                    Song(
                        id = safeNegativeId(abs((bvid.hashCode() + index).toLong())),
                        title = title,
                        artist = author,
                        album = "B站搜索结果",
                        durationSeconds = duration,
                        streamInfo = BiliStreamInfo(
                            bvid = bvid,
                            aid = item.optLong("aid").takeIf { it > 0 }
                        ),
                        coverUrl = normalizeCover(item.optString("pic")),
                        sourceUrl = "https://www.bilibili.com/video/$bvid"
                    )
                )
            }
        }
        BiliSearchPageResult(
            songs = songs,
            rawCount = result.length()
        )
    }

    suspend fun generateQrLogin(): BiliQrLoginPayload = withContext(Dispatchers.IO) {
        BiliCookieStore.clear()
        val response = getJson("https://passport.bilibili.com/x/passport-login/web/qrcode/generate")
        val data = requireData(response)
        val loginUrl = data.optString("url")
        val qrKey = data.optString("qrcode_key")
        if (loginUrl.isBlank() || qrKey.isBlank()) {
            error("未获取到扫码登录二维码")
        }
        BiliQrLoginPayload(
            loginUrl = loginUrl,
            qrKey = qrKey,
            qrImage = generateQrBitmap(loginUrl)
        )
    }

    suspend fun pollQrLogin(qrKey: String): BiliQrPollResult = withContext(Dispatchers.IO) {
        val encodedKey = URLEncoder.encode(qrKey, "UTF-8")
        val response = getJson("https://passport.bilibili.com/x/passport-login/web/qrcode/poll?qrcode_key=$encodedKey")
        val data = requireData(response)
        when (data.optInt("code")) {
            86101 -> BiliQrPollResult(BiliQrPollStatus.WaitingScan, "等待扫码")
            86090 -> BiliQrPollResult(BiliQrPollStatus.WaitingConfirm, "已扫码，请在手机上确认")
            0 -> BiliQrPollResult(
                status = BiliQrPollStatus.Success,
                message = "授权成功，正在同步收藏夹",
                confirmUrl = data.optString("url")
            )

            86038 -> BiliQrPollResult(BiliQrPollStatus.Expired, "二维码已失效，请重新生成")
            else -> error(data.optString("message").ifBlank { "扫码登录状态异常" })
        }
    }

    suspend fun finalizeLogin(confirmUrl: String?): BiliUserProfile = withContext(Dispatchers.IO) {
        val targetUrl = confirmUrl?.takeIf { it.isNotBlank() }
            ?: error("未获取到登录确认地址")

        BiliCookieStore.saveCookiesFromLoginUrl(targetUrl)
        runCatching { rawGet(targetUrl, referer = "https://www.bilibili.com/") }

        val navResponse = getJson(
            url = "https://api.bilibili.com/x/web-interface/nav",
            referer = "https://www.bilibili.com/"
        )
        val data = requireData(navResponse)
        BiliUserProfile(
            mid = data.optLong("mid"),
            name = data.optString("uname").ifBlank { "B站用户" },
            avatarUrl = normalizeCover(data.optString("face"))
        )
    }

    suspend fun importFavoritePlaylists(mid: Long): List<Playlist> = withContext(Dispatchers.IO) {
        val folderResponse = getJson(
            url = "https://api.bilibili.com/x/v3/fav/folder/created/list-all?up_mid=$mid",
            referer = "https://space.bilibili.com/$mid/favlist"
        )
        val folders = requireData(folderResponse).optJSONArray("list") ?: JSONArray()
        buildList {
            for (index in 0 until folders.length()) {
                val folder = folders.optJSONObject(index) ?: continue
                val mediaId = folder.optLong("id")
                val title = folder.optString("title").ifBlank { "B站收藏夹" }
                val totalCount = folder.optInt("media_count").takeIf { it >= 0 } ?: 0
                add(
                    Playlist(
                        id = safeNegativeId(mediaId),
                        name = title,
                        songs = emptyList(),
                        coverUrl = extractPlaylistCover(folder),
                        remoteMediaId = mediaId,
                        totalCount = totalCount,
                        isLoaded = false
                    )
                )
            }
        }
    }

    suspend fun loadFavoritePlaylistDetails(playlist: Playlist): Playlist = withContext(Dispatchers.IO) {
        val mediaId = playlist.remoteMediaId ?: return@withContext playlist
        val songs = loadFavoriteFolderSongs(mediaId)
        playlist.copy(
            songs = songs,
            coverUrl = songs.firstOrNull()?.coverUrl ?: playlist.coverUrl,
            totalCount = playlist.totalCount.coerceAtLeast(songs.size),
            isLoaded = true,
            isLoading = false,
            loadError = null
        )
    }

    suspend fun addSongToFavoriteFolder(playlist: Playlist, song: Song): Playlist = withContext(Dispatchers.IO) {
        val mediaId = playlist.remoteMediaId ?: error("当前歌单不是 B 站收藏夹")
        val streamInfo = song.streamInfo ?: error("当前内容没有可收藏的 B 站音源")
        val csrf = managerCookies()["bili_jct"] ?: error("登录态缺少 CSRF，请重新登录")
        val aid = resolveAid(streamInfo.bvid)
        submitFavoriteFolderChange(
            streamInfo = streamInfo,
            csrf = csrf,
            aid = aid,
            addMediaIds = mediaId.toString(),
            delMediaIds = ""
        )
        val refreshedSongs = loadFavoriteFolderSongs(mediaId)
        playlist.copy(
            songs = refreshedSongs,
            coverUrl = refreshedSongs.firstOrNull()?.coverUrl ?: playlist.coverUrl,
            totalCount = (playlist.totalCount + 1).coerceAtLeast(refreshedSongs.size),
            isLoaded = true,
            isLoading = false,
            loadError = null
        )
    }

    suspend fun removeSongFromFavoriteFolder(playlist: Playlist, song: Song): Playlist = withContext(Dispatchers.IO) {
        val mediaId = playlist.remoteMediaId ?: error("当前歌单不是 B 站收藏夹")
        val streamInfo = song.streamInfo ?: error("当前内容没有可收藏的 B 站音源")
        val csrf = managerCookies()["bili_jct"] ?: error("登录态缺少 CSRF，请重新登录")
        val aid = resolveAid(streamInfo.bvid)
        submitFavoriteFolderChange(
            streamInfo = streamInfo,
            csrf = csrf,
            aid = aid,
            addMediaIds = "",
            delMediaIds = mediaId.toString()
        )
        val refreshedSongs = loadFavoriteFolderSongs(mediaId)
        playlist.copy(
            songs = refreshedSongs,
            coverUrl = refreshedSongs.firstOrNull()?.coverUrl ?: playlist.coverUrl,
            totalCount = (playlist.totalCount - 1).coerceAtLeast(refreshedSongs.size).coerceAtLeast(0),
            isLoaded = true,
            isLoading = false,
            loadError = null
        )
    }

    private fun loadFavoriteFolderSongs(mediaId: Long): List<Song> {
        val pageSize = 20
        val songs = mutableListOf<Song>()
        var page = 1
        var expectedTotal: Int? = null

        while (true) {
            val resourceResponse = getJson(
                url = "https://api.bilibili.com/x/v3/fav/resource/list?media_id=$mediaId&pn=$page&ps=$pageSize&keyword=&order=mtime&type=0&tid=0&platform=web",
                referer = "https://space.bilibili.com/favlist?fid=$mediaId"
            )
            val data = requireData(resourceResponse)
            if (expectedTotal == null) {
                expectedTotal = data.optJSONObject("info")?.optInt("media_count")?.takeIf { it >= 0 }
            }
            val medias = data.optJSONArray("medias") ?: JSONArray()
            if (medias.length() == 0) break

            for (index in 0 until medias.length()) {
                val media = medias.optJSONObject(index) ?: continue
                val songIdSeed = media.optLong("id").takeIf { it != 0L } ?: media.optLong("bv_id")
                val title = media.optString("title")
                if (title.isBlank()) continue
                val bvid = media.optString("bvid")
                if (bvid.isBlank()) continue
                val artist = media.optJSONObject("upper")?.optString("name").orEmpty().ifBlank { "B站UP主" }
                val duration = media.optInt("duration").takeIf { it > 0 } ?: 180
                songs += Song(
                    id = safeNegativeId(songIdSeed + mediaId + songs.size),
                    title = title,
                    artist = artist,
                    album = "B站收藏夹",
                    durationSeconds = duration,
                    streamInfo = BiliStreamInfo(
                        bvid = bvid,
                        cid = null,
                        aid = media.optLong("id").takeIf { it > 0 }
                    ),
                    coverUrl = normalizeCover(media.optString("cover")),
                    sourceUrl = "https://www.bilibili.com/video/$bvid"
                )
            }

            val loadedAllByCount = expectedTotal?.let { songs.size >= it } == true
            val reachedLastPage = medias.length() < pageSize
            if (loadedAllByCount || reachedLastPage) break
            page += 1
        }

        return songs
    }

    suspend fun resolvePlayableSource(
        streamInfo: BiliStreamInfo,
        preferredQualityKey: String? = null
    ): BiliPlayableSource = withContext(Dispatchers.IO) {
        val cid = streamInfo.cid ?: resolveCid(streamInfo.bvid)
        val cacheKey = "${streamInfo.bvid}:$cid:${preferredQualityKey.orEmpty()}"
        playableSourceCache[cacheKey]
            ?.takeIf { System.currentTimeMillis() - it.cachedAtMillis <= PLAYABLE_SOURCE_CACHE_TTL_MS }
            ?.let { return@withContext it.source }
            ?: playableSourceCache.remove(cacheKey)
        val (deferred, shouldResolve) = synchronized(playableSourceLock) {
            playableSourceCache[cacheKey]
                ?.takeIf { System.currentTimeMillis() - it.cachedAtMillis <= PLAYABLE_SOURCE_CACHE_TTL_MS }
                ?.let { cached ->
                    return@synchronized CompletableDeferred(cached.source) to false
                }
                ?: playableSourceCache.remove(cacheKey)
            playableSourceInFlight[cacheKey]?.let { inFlight ->
                return@synchronized inFlight to false
            }
            val created = CompletableDeferred<BiliPlayableSource>()
            playableSourceInFlight[cacheKey] = created
            created to true
        }
        if (!shouldResolve) {
            return@withContext deferred.await()
        }
        runCatching {
            val playUrlResponse = getJson(
                url = "https://api.bilibili.com/x/player/playurl?bvid=${streamInfo.bvid}&cid=$cid&fnval=16&fnver=0&fourk=0&try_look=0",
                referer = "https://www.bilibili.com/video/${streamInfo.bvid}"
            )
            val data = requireData(playUrlResponse)
            val candidates = collectAudioTracks(data)
            if (candidates.isEmpty()) error("未找到可用音频地址")
            cachePlayableOptions("${streamInfo.bvid}:$cid", candidates.map(::toQualityOption))
            val audio = selectPreferredAudioTrack(
                candidates = candidates,
                preferredQualityKey = preferredQualityKey
            )
                ?: candidates.firstOrNull()
                ?: error("未找到可用音频地址")
            val qualityLabel = toQualityOption(audio).label
            BiliPlayableSource(
                audioUrl = audio.url,
                durationMillis = data.optLong("timelength"),
                referer = "https://www.bilibili.com/video/${streamInfo.bvid}",
                qualityLabel = qualityLabel,
                qualityKey = audio.key
            ).also { source ->
                cachePlayableSource(cacheKey, source)
            }
        }.onSuccess { source ->
            deferred.complete(source)
        }.onFailure { error ->
            deferred.completeExceptionally(error)
        }
        synchronized(playableSourceLock) {
            playableSourceInFlight.remove(cacheKey)
        }
        return@withContext deferred.await()
    }

    suspend fun resolvePlayableMediaSource(
        streamInfo: BiliStreamInfo,
        preferredQualityKey: String? = null
    ): BiliPlayableMediaSource = withContext(Dispatchers.IO) {
        val cid = streamInfo.cid ?: resolveCid(streamInfo.bvid)
        val cacheKey = "${streamInfo.bvid}:$cid:${preferredQualityKey.orEmpty()}:video"
        playableMediaSourceCache[cacheKey]
            ?.takeIf { System.currentTimeMillis() - it.cachedAtMillis <= PLAYABLE_SOURCE_CACHE_TTL_MS }
            ?.let { return@withContext it.source }
            ?: playableMediaSourceCache.remove(cacheKey)
        val (deferred, shouldResolve) = synchronized(playableMediaSourceLock) {
            playableMediaSourceCache[cacheKey]
                ?.takeIf { System.currentTimeMillis() - it.cachedAtMillis <= PLAYABLE_SOURCE_CACHE_TTL_MS }
                ?.let { cached ->
                    return@synchronized CompletableDeferred(cached.source) to false
                }
                ?: playableMediaSourceCache.remove(cacheKey)
            playableMediaSourceInFlight[cacheKey]?.let { inFlight ->
                return@synchronized inFlight to false
            }
            val created = CompletableDeferred<BiliPlayableMediaSource>()
            playableMediaSourceInFlight[cacheKey] = created
            created to true
        }
        if (!shouldResolve) {
            return@withContext deferred.await()
        }
        runCatching {
            val playUrlResponse = getJson(
                url = "https://api.bilibili.com/x/player/playurl?bvid=${streamInfo.bvid}&cid=$cid&fnval=16&fnver=0&fourk=0&try_look=0",
                referer = "https://www.bilibili.com/video/${streamInfo.bvid}"
            )
            val data = requireData(playUrlResponse)
            val audioCandidates = collectAudioTracks(data)
            if (audioCandidates.isEmpty()) error("未找到可用音频地址")
            val videoCandidates = collectVideoTracks(data)
            if (videoCandidates.isEmpty()) error("未找到可用视频地址")

            val audio = selectPreferredAudioTrack(
                candidates = audioCandidates,
                preferredQualityKey = preferredQualityKey
            ) ?: audioCandidates.first()
            val video = videoCandidates.first()
            val qualityLabel = toQualityOption(audio).label
            BiliPlayableMediaSource(
                audioUrl = audio.url,
                videoUrl = video.videoUrl,
                durationMillis = data.optLong("timelength"),
                referer = "https://www.bilibili.com/video/${streamInfo.bvid}",
                qualityLabel = qualityLabel
            ).also { source ->
                cachePlayableMediaSource(cacheKey, source)
            }
        }.onSuccess { source ->
            deferred.complete(source)
        }.onFailure { error ->
            deferred.completeExceptionally(error)
        }
        synchronized(playableMediaSourceLock) {
            playableMediaSourceInFlight.remove(cacheKey)
        }
        return@withContext deferred.await()
    }

    suspend fun getAudioQualityOptions(streamInfo: BiliStreamInfo): List<BiliAudioQualityOption> = withContext(Dispatchers.IO) {
        val cid = streamInfo.cid ?: resolveCid(streamInfo.bvid)
        val cacheKey = "${streamInfo.bvid}:$cid"
        playableOptionsCache[cacheKey]?.let { return@withContext it }
        val playUrlResponse = getJson(
            url = "https://api.bilibili.com/x/player/playurl?bvid=${streamInfo.bvid}&cid=$cid&fnval=16&fnver=0&fourk=0&try_look=0",
            referer = "https://www.bilibili.com/video/${streamInfo.bvid}"
        )
        val options = collectAudioTracks(requireData(playUrlResponse)).map(::toQualityOption).distinctBy { it.key }
        cachePlayableOptions(cacheKey, options)
        options
    }

    suspend fun warmPlayableSource(
        streamInfo: BiliStreamInfo?,
        preferredQualityKey: String? = null
    ) = withContext(Dispatchers.IO) {
        if (streamInfo == null) return@withContext
        runCatching { resolvePlayableSource(streamInfo, preferredQualityKey = preferredQualityKey) }
    }

    suspend fun warmPlayableMediaSource(
        streamInfo: BiliStreamInfo?,
        preferredQualityKey: String? = null
    ) = withContext(Dispatchers.IO) {
        if (streamInfo == null) return@withContext
        runCatching { resolvePlayableMediaSource(streamInfo, preferredQualityKey = preferredQualityKey) }
    }

    suspend fun getPlaybackTimeline(streamInfo: BiliStreamInfo): PlaybackTimeline = withContext(Dispatchers.IO) {
        val timeline = synchronized(playbackTimelineCache) { playbackTimelineCache[streamInfo.bvid] }
            ?: run {
                val response = getJson(
                    url = "https://api.bilibili.com/x/web-interface/view?bvid=${streamInfo.bvid}",
                    referer = "https://www.bilibili.com/video/${streamInfo.bvid}"
                )
                val pages = requireData(response).optJSONArray("pages") ?: error("未找到视频分P信息")
                var startMillis = 0L
                val parts = buildList {
                    for (index in 0 until pages.length()) {
                        val page = pages.optJSONObject(index) ?: continue
                        val cid = page.optLong("cid").takeIf { it > 0L } ?: continue
                        val durationMillis = page.optLong("duration").takeIf { it > 0L }
                            ?.times(1000L) ?: continue
                        add(PlaybackPart(cid, page.optString("part"), startMillis, durationMillis))
                        startMillis += durationMillis
                    }
                }
                if (parts.isEmpty()) error("未找到可播放分P")
                PlaybackTimeline(streamInfo.bvid, parts).also { loaded ->
                    synchronized(playbackTimelineCache) {
                        if (playbackTimelineCache.size >= 64) {
                            playbackTimelineCache.keys.firstOrNull()?.let(playbackTimelineCache::remove)
                        }
                        playbackTimelineCache[streamInfo.bvid] = loaded
                    }
                }
            }
        if (streamInfo.cid == null) {
            timeline
        } else {
            val part = timeline.parts.firstOrNull { it.cid == streamInfo.cid }
                ?: error("未找到指定分P")
            PlaybackTimeline(timeline.bvid, listOf(part.copy(startMillis = 0L)))
        }
    }

    suspend fun getChapters(streamInfo: BiliStreamInfo): List<BiliChapter> = withContext(Dispatchers.IO) {
        val timeline = getPlaybackTimeline(streamInfo)
        if (timeline.parts.size > 1) {
            return@withContext timeline.parts.map { part ->
                BiliChapter(part.title, part.startMillis, part.endMillis)
            }
        }
        val cid = streamInfo.cid ?: resolveCid(streamInfo.bvid)
        val cacheKey = "${streamInfo.bvid}:$cid"
        chapterCache[cacheKey]?.let { return@withContext it }
        val response = getJson(
            url = "https://api.bilibili.com/x/player/v2?bvid=${streamInfo.bvid}&cid=$cid",
            referer = "https://www.bilibili.com/video/${streamInfo.bvid}"
        )
        val chapters = requireData(response)
            .optJSONArray("view_points")
            ?.let(::parseChapters)
            .orEmpty()
        cacheChapters(cacheKey, chapters)
        chapters
    }

    suspend fun getComments(
        streamInfo: BiliStreamInfo,
        page: Int = 1,
        pageSize: Int = 20
    ): BiliCommentPage = withContext(Dispatchers.IO) {
        val aid = streamInfo.aid ?: resolveAid(streamInfo.bvid)
        val response = getJson(
            url = "https://api.bilibili.com/x/v2/reply?type=1&oid=$aid&sort=1&ps=$pageSize&pn=$page&nohot=1",
            referer = "https://www.bilibili.com/video/${streamInfo.bvid}"
        )
        val data = requireData(response)
        val pageJson = data.optJSONObject("page")
        val totalCount = pageJson?.optInt("count")?.coerceAtLeast(0) ?: 0
        val comments = parseCommentArray(data.optJSONArray("replies"))
        BiliCommentPage(
            comments = comments,
            page = page,
            totalCount = totalCount,
            hasMore = (page * pageSize) < totalCount
        )
    }

    suspend fun getCommentReplies(
        streamInfo: BiliStreamInfo,
        rootId: Long,
        page: Int = 1,
        pageSize: Int = 20
    ): BiliCommentPage = withContext(Dispatchers.IO) {
        val aid = streamInfo.aid ?: resolveAid(streamInfo.bvid)
        val response = getJson(
            url = "https://api.bilibili.com/x/v2/reply/reply?type=1&oid=$aid&root=$rootId&pn=$page&ps=$pageSize",
            referer = "https://www.bilibili.com/video/${streamInfo.bvid}"
        )
        val data = requireData(response)
        val pageJson = data.optJSONObject("page")
        val totalCount = pageJson?.optInt("count")?.coerceAtLeast(0) ?: 0
        val replies = parseCommentArray(data.optJSONArray("replies"))
        BiliCommentPage(
            comments = replies,
            page = page,
            totalCount = totalCount,
            hasMore = (page * pageSize) < totalCount
        )
    }

    fun invalidatePlayableCaches(streamInfo: BiliStreamInfo?) {
        val bvid = streamInfo?.bvid?.takeIf { it.isNotBlank() } ?: return
        synchronized(playableSourceLock) {
            playableSourceCache.keys
                .filter { it.startsWith("$bvid:") }
                .toList()
                .forEach(playableSourceCache::remove)
            playableSourceInFlight.keys
                .filter { it.startsWith("$bvid:") }
                .toList()
                .forEach(playableSourceInFlight::remove)
        }
        playableOptionsCache.keys
            .filter { it.startsWith("$bvid:") }
            .toList()
            .forEach(playableOptionsCache::remove)
        playableMediaSourceCache.keys
            .filter { it.startsWith("$bvid:") }
            .toList()
            .forEach(playableMediaSourceCache::remove)
        synchronized(playableMediaSourceLock) {
            playableMediaSourceInFlight.keys
                .filter { it.startsWith("$bvid:") }
                .toList()
                .forEach(playableMediaSourceInFlight::remove)
        }
        chapterCache.keys
            .filter { it.startsWith("$bvid:") }
            .toList()
            .forEach(chapterCache::remove)
    }

    private fun resolveCid(bvid: String): Long {
        cidCache[bvid]?.let { return it }
        val viewResponse = getJson(
            url = "https://api.bilibili.com/x/web-interface/view?bvid=$bvid",
            referer = "https://www.bilibili.com/video/$bvid"
        )
        val data = requireData(viewResponse)
        val pages = data.optJSONArray("pages") ?: error("未找到视频分P信息")
        val firstPage = pages.optJSONObject(0) ?: error("未找到可播放分P")
        return firstPage.optLong("cid").takeIf { it > 0 }?.also { cid ->
            cacheCid(bvid, cid)
        } ?: error("未解析到 cid")
    }

    private fun resolveAid(bvid: String): Long {
        val viewResponse = getJson(
            url = "https://api.bilibili.com/x/web-interface/view?bvid=$bvid",
            referer = "https://www.bilibili.com/video/$bvid"
        )
        val data = requireData(viewResponse)
        return data.optLong("aid").takeIf { it > 0 } ?: error("未解析到 aid")
    }

    fun exportSession(): BiliSession? {
        val cookies = managerCookies()
        val sessData = cookies["SESSDATA"] ?: return null
        return BiliSession(
            sessData = sessData,
            biliJct = cookies["bili_jct"],
            dedeUserId = cookies["DedeUserID"],
            dedeUserIdCkMd5 = cookies["DedeUserID__ckMd5"]
        )
    }

    fun restoreSession(session: BiliSession) {
        BiliCookieStore.clear()
        BiliCookieStore.restoreCookie("SESSDATA", session.sessData)
        session.biliJct?.let { BiliCookieStore.restoreCookie("bili_jct", it) }
        session.dedeUserId?.let { BiliCookieStore.restoreCookie("DedeUserID", it) }
        session.dedeUserIdCkMd5?.let { BiliCookieStore.restoreCookie("DedeUserID__ckMd5", it) }
    }

    suspend fun getCurrentUserProfile(): BiliUserProfile = withContext(Dispatchers.IO) {
        val navResponse = getJson(
            url = "https://api.bilibili.com/x/web-interface/nav",
            referer = "https://www.bilibili.com/"
        )
        val data = requireData(navResponse)
        BiliUserProfile(
            mid = data.optLong("mid"),
            name = data.optString("uname").ifBlank { "B站用户" },
            avatarUrl = normalizeCover(data.optString("face"))
        )
    }

    private fun getJson(url: String, referer: String = "https://www.bilibili.com/"): JSONObject {
        val response = rawGet(url, referer)
        return JSONObject(response.body)
    }

    private fun retryJson(
        times: Int,
        retryOnBanned: Boolean = false,
        block: () -> JSONObject
    ): JSONObject {
        var lastError: Throwable? = null
        repeat(times) { index ->
            runCatching(block).onSuccess { return it }.onFailure { error ->
                lastError = error
                val message = error.message.orEmpty()
                val shouldRetry = index < times - 1 && (!retryOnBanned || message.contains("request was banned", ignoreCase = true))
                if (shouldRetry) {
                    Thread.sleep(700L * (index + 1))
                }
            }
        }
        throw (lastError ?: IllegalStateException("请求失败"))
    }

    private fun rawGet(url: String, referer: String = "https://www.bilibili.com/"): HttpResponse {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = 15_000
            readTimeout = 15_000
            setRequestProperty(
                "User-Agent",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                    "(KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
            )
            setRequestProperty("Referer", referer)
            setRequestProperty("Accept", "application/json, text/plain, */*")
            val cookieHeader = BiliCookieStore.cookieHeader(url)
            if (cookieHeader.isNotBlank()) {
                setRequestProperty("Cookie", cookieHeader)
            }
        }

        return try {
            val stream = if (connection.responseCode in 200..299) {
                BufferedInputStream(connection.inputStream)
            } else {
                BufferedInputStream(connection.errorStream)
            }
            HttpResponse(
                code = connection.responseCode,
                body = stream.bufferedReader().use { reader -> reader.readText() },
                headers = connection.headerFields.orEmpty()
            )
        } finally {
            connection.disconnect()
        }
    }

    private fun postForm(
        url: String,
        formBody: String,
        referer: String = "https://www.bilibili.com/"
    ): JSONObject {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            instanceFollowRedirects = true
            connectTimeout = 15_000
            readTimeout = 15_000
            doOutput = true
            setRequestProperty(
                "User-Agent",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                    "(KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
            )
            setRequestProperty("Referer", referer)
            setRequestProperty("Origin", "https://www.bilibili.com")
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
            setRequestProperty("Accept", "application/json, text/plain, */*")
            val cookieHeader = BiliCookieStore.cookieHeader(url)
            if (cookieHeader.isNotBlank()) {
                setRequestProperty("Cookie", cookieHeader)
            }
        }

        return try {
            connection.outputStream.bufferedWriter(Charsets.UTF_8).use { it.write(formBody) }
            val stream = if (connection.responseCode in 200..299) {
                BufferedInputStream(connection.inputStream)
            } else {
                BufferedInputStream(connection.errorStream)
            }
            JSONObject(stream.bufferedReader().use { reader -> reader.readText() })
        } finally {
            connection.disconnect()
        }
    }

    private fun submitFavoriteFolderChange(
        streamInfo: BiliStreamInfo,
        csrf: String,
        aid: Long,
        addMediaIds: String,
        delMediaIds: String
    ) {
        val body = buildString {
            append("rid=").append(aid)
            append("&type=2")
            append("&add_media_ids=").append(addMediaIds)
            append("&del_media_ids=").append(delMediaIds)
            append("&csrf=").append(URLEncoder.encode(csrf, "UTF-8"))
        }
        val response = retryJson(times = 2) {
            postForm(
                url = "https://api.bilibili.com/x/v3/fav/resource/deal",
                formBody = body,
                referer = "https://www.bilibili.com/video/${streamInfo.bvid}"
            )
        }
        requireData(response)
    }

    private fun requireData(json: JSONObject): JSONObject {
        val code = json.optInt("code", -1)
        if (code != 0) {
            error(json.optString("message").ifBlank { "B站接口返回异常：$code" })
        }
        return json.optJSONObject("data") ?: JSONObject()
    }

    private fun generateQrBitmap(content: String): ImageBitmap {
        val bitMatrix = QRCodeWriter().encode(
            content,
            BarcodeFormat.QR_CODE,
            720,
            720,
            mapOf(EncodeHintType.MARGIN to 1)
        )
        val bitmap = Bitmap.createBitmap(bitMatrix.width, bitMatrix.height, Bitmap.Config.ARGB_8888)
        for (x in 0 until bitMatrix.width) {
            for (y in 0 until bitMatrix.height) {
                bitmap.setPixel(x, y, if (bitMatrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
            }
        }
        return bitmap.asImageBitmap()
    }

    private fun safeNegativeId(value: Long): Int {
        val normalized = (value % Int.MAX_VALUE).toInt().let { if (it == Int.MIN_VALUE) 1 else kotlin.math.abs(it) }
        return -normalized
    }

    private fun parseDurationSeconds(raw: String): Int {
        val parts = raw.split(":").mapNotNull { it.toIntOrNull() }
        if (parts.isEmpty()) return 180
        return parts.fold(0) { total, part -> total * 60 + part }
    }

    private fun normalizeCover(raw: String): String? {
        if (raw.isBlank()) return null
        return when {
            raw.startsWith("//") -> "https:$raw"
            raw.startsWith("http://") -> raw.replaceFirst("http://", "https://")
            else -> raw
        }
    }

    private fun formatUnixTime(seconds: Long): String {
        return runCatching {
            java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault())
                .format(java.util.Date(seconds * 1000L))
        }.getOrDefault("")
    }

    private fun parseCommentArray(array: JSONArray?): List<BiliComment> {
        if (array == null) return emptyList()
        return buildList {
            for (index in 0 until array.length()) {
                parseComment(array.optJSONObject(index))?.let(::add)
            }
        }
    }

    private fun parseComment(json: JSONObject?): BiliComment? {
        if (json == null) return null
        val member = json.optJSONObject("member")
        val content = json.optJSONObject("content")
        val message = content?.optString("message").orEmpty().trim()
        if (message.isBlank()) return null
        val rootId = json.optLong("root").takeIf { it > 0L } ?: json.optLong("rpid")
        return BiliComment(
            id = json.optLong("rpid"),
            rootId = rootId,
            authorName = member?.optString("uname").orEmpty().ifBlank { "B站用户" },
            authorAvatarUrl = normalizeCover(member?.optString("avatar").orEmpty()),
            message = message,
            likeCount = json.optInt("like").coerceAtLeast(0),
            replyCount = json.optInt("rcount").coerceAtLeast(0),
            publishTimeText = member?.optString("stime_desc").orEmpty().ifBlank {
                json.optLong("ctime")
                    .takeIf { it > 0L }
                    ?.let(::formatUnixTime)
                    ?: ""
            }
        )
    }

    private fun extractPlaylistCover(folder: JSONObject): String? {
        val directCandidates = listOf(
            folder.optString("cover"),
            folder.optString("cover_url"),
            folder.optString("cover_img")
        )
        directCandidates.firstNotNullOfOrNull(::normalizeCover)?.let { return it }

        val previewArrays = listOf(
            folder.optJSONArray("medias"),
            folder.optJSONArray("media_list")
        )
        previewArrays.forEach { array ->
            val firstItem = array?.optJSONObject(0) ?: return@forEach
            listOf(
                firstItem.optString("cover"),
                firstItem.optString("pic")
            ).firstNotNullOfOrNull(::normalizeCover)?.let { return it }
        }
        return null
    }

    private fun buildWbiSignedUrl(
        path: String,
        params: LinkedHashMap<String, String>
    ): String {
        val nav = getJson(
            url = "https://api.bilibili.com/x/web-interface/nav",
            referer = "https://www.bilibili.com/"
        )
        val wbiImg = requireData(nav).optJSONObject("wbi_img") ?: error("未获取到 WBI 签名参数")
        val imgKey = wbiImg.optString("img_url").substringAfterLast("/").substringBefore(".")
        val subKey = wbiImg.optString("sub_url").substringAfterLast("/").substringBefore(".")
        val mixinKey = getMixinKey(imgKey + subKey)
        val queryMap = linkedMapOf<String, String>()
        queryMap.putAll(params)
        queryMap["wts"] = (System.currentTimeMillis() / 1000L).toString()
        val sanitized = queryMap.toSortedMap().mapValues { (_, value) ->
            value.filterNot { it == '!' || it == '\'' || it == '(' || it == ')' || it == '*' }
        }
        val query = sanitized.entries.joinToString("&") { (key, value) ->
            "${URLEncoder.encode(key, "UTF-8")}=${URLEncoder.encode(value, "UTF-8")}"
        }
        val wRid = md5(query + mixinKey)
        return "https://api.bilibili.com$path?$query&w_rid=$wRid"
    }

    private fun getMixinKey(original: String): String {
        val mixinKeyEncTab = intArrayOf(
            46, 47, 18, 2, 53, 8, 23, 32, 15, 50, 10, 31, 58, 3, 45, 35,
            27, 43, 5, 49, 33, 9, 42, 19, 29, 28, 14, 39, 12, 38, 41, 13,
            37, 48, 7, 16, 24, 55, 40, 61, 26, 17, 0, 1, 60, 51, 30, 4,
            22, 25, 54, 21, 56, 59, 6, 63, 57, 62, 11, 36, 20, 34, 44, 52
        )
        return buildString {
            mixinKeyEncTab.forEach { index ->
                if (index in original.indices) append(original[index])
            }
        }.take(32)
    }

    private fun md5(raw: String): String {
        val bytes = MessageDigest.getInstance("MD5").digest(raw.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun managerCookies(): Map<String, String> {
        return BiliCookieStore.manager.cookieStore.cookies.associate { it.name to it.value }
    }

    private fun cacheCid(bvid: String, cid: Long) {
        if (cidCache.size >= 128) {
            val firstKey = cidCache.entries.firstOrNull()?.key
            if (firstKey != null) cidCache.remove(firstKey)
        }
        cidCache[bvid] = cid
    }

    private fun cachePlayableSource(key: String, source: BiliPlayableSource) {
        if (playableSourceCache.size >= 64) {
            val firstKey = playableSourceCache.entries.firstOrNull()?.key
            if (firstKey != null) playableSourceCache.remove(firstKey)
        }
        playableSourceCache[key] = CachedPlayableEntry(
            source = source,
            cachedAtMillis = System.currentTimeMillis()
        )
    }

    private fun cachePlayableMediaSource(key: String, source: BiliPlayableMediaSource) {
        if (playableMediaSourceCache.size >= 32) {
            val firstKey = playableMediaSourceCache.entries.firstOrNull()?.key
            if (firstKey != null) playableMediaSourceCache.remove(firstKey)
        }
        playableMediaSourceCache[key] = CachedPlayableMediaEntry(
            source = source,
            cachedAtMillis = System.currentTimeMillis()
        )
    }

    private fun cachePlayableOptions(key: String, options: List<BiliAudioQualityOption>) {
        if (playableOptionsCache.size >= 64) {
            val firstKey = playableOptionsCache.entries.firstOrNull()?.key
            if (firstKey != null) playableOptionsCache.remove(firstKey)
        }
        playableOptionsCache[key] = options
    }

    private fun cacheChapters(key: String, chapters: List<BiliChapter>) {
        if (chapterCache.size >= 64) {
            val firstKey = chapterCache.entries.firstOrNull()?.key
            if (firstKey != null) chapterCache.remove(firstKey)
        }
        chapterCache[key] = chapters
    }

    private fun selectPreferredAudioTrack(
        candidates: List<SelectedAudio>,
        preferredQualityKey: String?
    ): SelectedAudio? {
        if (candidates.isEmpty()) return null
        return candidates.firstOrNull { it.key == preferredQualityKey }
            ?: candidates.firstOrNull()
    }

    private data class SelectedAudio(
        val key: String,
        val url: String,
        val bandwidth: Int,
        val sourceLabel: String
    )

    private fun collectAudioTracks(data: JSONObject): List<SelectedAudio> {
        val candidates = mutableListOf<SelectedAudio>()
        val flacAudio = data.optJSONObject("flac")?.optJSONObject("audio")
        if (flacAudio != null) {
            parseAudioCandidate(flacAudio, "无损")?.let(candidates::add)
        }
        val dolbyAudio = data.optJSONObject("dolby")?.optJSONObject("audio")
        if (dolbyAudio != null) {
            parseAudioCandidate(dolbyAudio, "杜比")?.let(candidates::add)
        }
        val dashAudios = data.optJSONObject("dash")?.optJSONArray("audio")
        if (dashAudios != null) {
            for (index in 0 until dashAudios.length()) {
                val item = dashAudios.optJSONObject(index) ?: continue
                parseAudioCandidate(item, "标准")?.let(candidates::add)
            }
        }
        return candidates.sortedByDescending { it.bandwidth }.distinctBy { it.key }
    }

    private fun parseAudioCandidate(audio: JSONObject, label: String): SelectedAudio? {
        val url = audio.optString("baseUrl").ifBlank { audio.optString("base_url") }
        if (url.isBlank()) return null
        val id = audio.optInt("id").takeIf { it > 0 }?.toString()
            ?: "${label}_${audio.optInt("bandwidth")}"
        return SelectedAudio(
            key = id,
            url = url,
            bandwidth = audio.optInt("bandwidth"),
            sourceLabel = label
        )
    }

    private fun toQualityOption(audio: SelectedAudio): BiliAudioQualityOption {
        return BiliAudioQualityOption(
            key = audio.key,
            label = when {
                audio.sourceLabel == "无损" -> "无损音质"
                audio.sourceLabel == "杜比" -> "杜比音质"
                audio.bandwidth >= 180_000 -> "高码率"
                audio.bandwidth >= 120_000 -> "较高码率"
                else -> "标准音质"
            },
            bandwidth = audio.bandwidth
        )
    }

    private fun collectVideoTracks(data: JSONObject): List<BiliVideoSource> {
        val videos = mutableListOf<BiliVideoSource>()
        val dashVideos = data.optJSONObject("dash")?.optJSONArray("video") ?: return emptyList()
        for (index in 0 until dashVideos.length()) {
            val item = dashVideos.optJSONObject(index) ?: continue
            val videoUrl = item.optString("baseUrl").ifBlank { item.optString("base_url") }
            if (videoUrl.isBlank()) continue
            videos += BiliVideoSource(
                videoUrl = videoUrl,
                width = item.optInt("width"),
                height = item.optInt("height"),
                bandwidth = item.optInt("bandwidth"),
                qualityLabel = buildString {
                    val width = item.optInt("width")
                    val height = item.optInt("height")
                    if (width > 0 && height > 0) {
                        append("${width}x$height")
                    } else {
                        append("视频")
                    }
                }
            )
        }
        return videos.sortedByDescending { it.bandwidth }
    }

    private fun parseChapters(viewPoints: JSONArray): List<BiliChapter> {
        return buildList {
            for (index in 0 until viewPoints.length()) {
                val item = viewPoints.optJSONObject(index) ?: continue
                val title = item.optString("content").ifBlank { item.optString("title") }.trim()
                val startSeconds = item.optLong("from").takeIf { it >= 0L } ?: continue
                val endSeconds = item.optLong("to").takeIf { it > startSeconds }
                if (title.isBlank()) continue
                add(
                    BiliChapter(
                        title = title,
                        startMillis = startSeconds * 1000L,
                        endMillis = endSeconds?.times(1000L)
                    )
                )
            }
        }
    }
}
