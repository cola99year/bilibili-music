package com.codex.musicprototype

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class CachedMediaEntry(
    val songKey: String,
    val title: String,
    val artist: String,
    val audioFileName: String? = null,
    val videoFileName: String? = null,
    val audioQualityKey: String? = null,
    val audioQualityLabel: String? = null,
    val audioBytes: Long = 0L,
    val videoBytes: Long = 0L,
    val updatedAtMillis: Long = 0L
) {
    val hasAudio: Boolean
        get() = !audioFileName.isNullOrBlank()

    val hasVideo: Boolean
        get() = !videoFileName.isNullOrBlank()

    val isComplete: Boolean
        get() = hasAudio && hasVideo

    val totalBytes: Long
        get() = audioBytes + videoBytes
}

data class CachedMediaSnapshot(
    val entries: List<CachedMediaEntry>,
    val totalUsageBytes: Long
)

object MediaCacheManager {
    private const val MetadataPreferencesName = "media_cache_metadata"
    private const val MetadataKey = "media_cache_index"
    private const val ConnectTimeoutMs = 15_000
    private const val ReadTimeoutMs = 30_000
    private val metadataMutex = Mutex()
    private val downloadMutex = Mutex()

    private fun rootDir(context: Context): File = File(context.filesDir, "media-cache").apply { mkdirs() }

    private fun audioDir(context: Context): File = File(rootDir(context), "audio").apply { mkdirs() }

    private fun videoDir(context: Context): File = File(rootDir(context), "video").apply { mkdirs() }

    suspend fun snapshot(context: Context): CachedMediaSnapshot = withContext(Dispatchers.IO) {
        metadataMutex.withLock {
            val cleanedEntries = loadEntriesLocked(context).mapNotNull { entry ->
                val audioBytes = entry.audioFileName?.let { fileName ->
                    File(audioDir(context), fileName).takeIf { it.exists() }?.length()
                } ?: 0L
                val videoBytes = entry.videoFileName?.let { fileName ->
                    File(videoDir(context), fileName).takeIf { it.exists() }?.length()
                } ?: 0L
                if (audioBytes <= 0L && videoBytes <= 0L) {
                    null
                } else {
                    entry.copy(
                        audioFileName = entry.audioFileName.takeIf { audioBytes > 0L },
                        videoFileName = entry.videoFileName.takeIf { videoBytes > 0L },
                        audioBytes = audioBytes,
                        videoBytes = videoBytes
                    )
                }
            }.sortedByDescending { it.updatedAtMillis }
            saveEntriesLocked(context, cleanedEntries)
            CachedMediaSnapshot(
                entries = cleanedEntries,
                totalUsageBytes = cleanedEntries.sumOf { entry ->
                    val audioBytes = entry.audioFileName?.let { File(audioDir(context), it).length() } ?: 0L
                    val videoBytes = entry.videoFileName?.let { File(videoDir(context), it).length() } ?: 0L
                    audioBytes + videoBytes
                }
            )
        }
    }

    suspend fun cachedEntry(context: Context, songKey: String): CachedMediaEntry? = withContext(Dispatchers.IO) {
        metadataMutex.withLock {
            loadEntriesLocked(context).firstOrNull { it.songKey == songKey }
        }
    }

    suspend fun cachedAudioUri(
        context: Context,
        songKey: String,
        preferredQualityKey: String?
    ): Uri? = withContext(Dispatchers.IO) {
        metadataMutex.withLock {
            val matchingEntries = loadEntriesLocked(context).filter { candidate ->
                candidate.songKey == songKey && !candidate.audioFileName.isNullOrBlank()
            }
            val entry = matchingEntries.firstOrNull { candidate ->
                preferredQualityKey.isNullOrBlank() ||
                    candidate.audioQualityKey.isNullOrBlank() ||
                    candidate.audioQualityKey == preferredQualityKey
            } ?: matchingEntries.firstOrNull()
            ?: return@withLock null
            val file = File(audioDir(context), entry.audioFileName ?: return@withLock null)
            if (!file.exists()) {
                cleanupMissingLocked(context, songKey)
                return@withLock null
            }
            Uri.fromFile(file)
        }
    }

    suspend fun cachedVideoUri(context: Context, songKey: String): Uri? = withContext(Dispatchers.IO) {
        metadataMutex.withLock {
            val entry = loadEntriesLocked(context).firstOrNull {
                it.songKey == songKey && !it.videoFileName.isNullOrBlank()
            } ?: return@withLock null
            val file = File(videoDir(context), entry.videoFileName ?: return@withLock null)
            if (!file.exists()) {
                cleanupMissingLocked(context, songKey)
                return@withLock null
            }
            Uri.fromFile(file)
        }
    }

    suspend fun cacheAudio(
        context: Context,
        song: Song,
        source: BiliPlayableSource,
        songKey: String = song.stableKey
    ): Boolean = withContext(Dispatchers.IO) {
        downloadMutex.withLock {
            val existing = metadataMutex.withLock {
                loadEntriesLocked(context).firstOrNull {
                    it.songKey == songKey &&
                        !it.audioFileName.isNullOrBlank() &&
                        it.audioQualityKey == source.qualityKey
                }
            }
            if (existing != null) {
                val existingFile = File(audioDir(context), existing.audioFileName ?: "")
                if (existingFile.exists()) return@withLock true
            }

            val fileName = buildString {
                append(sanitize(songKey))
                append("_")
                append(sanitize(source.qualityKey ?: "audio"))
                append(".audio")
            }
            val targetFile = File(audioDir(context), fileName)
            val tempFile = File(audioDir(context), "$fileName.part")
            downloadToFile(
                sourceUrl = source.audioUrl,
                referer = source.referer,
                targetFile = targetFile,
                tempFile = tempFile
            )
            metadataMutex.withLock {
                val currentEntries = loadEntriesLocked(context).toMutableList()
                val currentEntry = currentEntries.firstOrNull { it.songKey == songKey }
                val updatedEntry = (currentEntry ?: CachedMediaEntry(
                    songKey = songKey,
                    title = song.title,
                    artist = song.artist
                )).copy(
                    title = song.title,
                    artist = song.artist,
                    audioFileName = fileName,
                    audioQualityKey = source.qualityKey,
                    audioQualityLabel = source.qualityLabel,
                    audioBytes = targetFile.length().coerceAtLeast(0L),
                    updatedAtMillis = System.currentTimeMillis()
                )
                currentEntries.removeAll { it.songKey == songKey }
                currentEntries += updatedEntry
                saveEntriesLocked(context, currentEntries)
            }
            true
        }
    }

    suspend fun cacheVideo(
        context: Context,
        song: Song,
        source: BiliPlayableMediaSource,
        songKey: String = song.stableKey
    ): Boolean = withContext(Dispatchers.IO) {
        downloadMutex.withLock {
            val existing = metadataMutex.withLock {
                loadEntriesLocked(context).firstOrNull {
                    it.songKey == songKey && !it.videoFileName.isNullOrBlank()
                }
            }
            if (existing != null) {
                val existingFile = File(videoDir(context), existing.videoFileName ?: "")
                if (existingFile.exists()) return@withLock true
            }

            val fileName = "${sanitize(songKey)}.video"
            val targetFile = File(videoDir(context), fileName)
            val tempFile = File(videoDir(context), "$fileName.part")
            downloadToFile(
                sourceUrl = source.videoUrl,
                referer = source.referer,
                targetFile = targetFile,
                tempFile = tempFile
            )
            metadataMutex.withLock {
                val currentEntries = loadEntriesLocked(context).toMutableList()
                val currentEntry = currentEntries.firstOrNull { it.songKey == songKey }
                val updatedEntry = (currentEntry ?: CachedMediaEntry(
                    songKey = songKey,
                    title = song.title,
                    artist = song.artist
                )).copy(
                    title = song.title,
                    artist = song.artist,
                    videoFileName = fileName,
                    videoBytes = targetFile.length().coerceAtLeast(0L),
                    updatedAtMillis = System.currentTimeMillis()
                )
                currentEntries.removeAll { it.songKey == songKey }
                currentEntries += updatedEntry
                saveEntriesLocked(context, currentEntries)
            }
            true
        }
    }

    suspend fun removeSongCache(context: Context, songKey: String): Boolean = withContext(Dispatchers.IO) {
        metadataMutex.withLock {
            val currentEntries = loadEntriesLocked(context).toMutableList()
            val entry = currentEntries.firstOrNull { it.songKey == songKey } ?: return@withLock false
            entry.audioFileName?.let { File(audioDir(context), it).delete() }
            entry.videoFileName?.let { File(videoDir(context), it).delete() }
            currentEntries.removeAll { it.songKey == songKey }
            saveEntriesLocked(context, currentEntries)
            true
        }
    }

    suspend fun clearAllMediaCache(context: Context) = withContext(Dispatchers.IO) {
        metadataMutex.withLock {
            loadEntriesLocked(context).forEach { entry ->
                entry.audioFileName?.let { File(audioDir(context), it).delete() }
                entry.videoFileName?.let { File(videoDir(context), it).delete() }
            }
            saveEntriesLocked(context, emptyList())
        }
    }

    private fun downloadToFile(
        sourceUrl: String,
        referer: String,
        targetFile: File,
        tempFile: File
    ) {
        if (targetFile.exists() && targetFile.length() > 0L) return
        tempFile.parentFile?.mkdirs()
        val connection = (URL(sourceUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = ConnectTimeoutMs
            readTimeout = ReadTimeoutMs
            instanceFollowRedirects = true
            setRequestProperty("Referer", referer)
            setRequestProperty("User-Agent", "Mozilla/5.0")
        }
        try {
            connection.connect()
            if (connection.responseCode !in 200..299) {
                error("缓存下载失败：HTTP ${connection.responseCode}")
            }
            connection.inputStream.buffered().use { input ->
                FileOutputStream(tempFile).buffered().use { output ->
                    input.copyTo(output)
                }
            }
            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
        } finally {
            connection.disconnect()
            if (tempFile.exists() && (!targetFile.exists() || targetFile.length() <= 0L)) {
                tempFile.delete()
            }
        }
    }

    private fun cleanupMissingLocked(context: Context, songKey: String) {
        val currentEntries = loadEntriesLocked(context).toMutableList()
        currentEntries.firstOrNull { it.songKey == songKey }?.let { entry ->
            val hasAudio = entry.audioFileName?.let { File(audioDir(context), it).exists() } ?: false
            val hasVideo = entry.videoFileName?.let { File(videoDir(context), it).exists() } ?: false
            val replacement = entry.copy(
                audioFileName = if (hasAudio) entry.audioFileName else null,
                videoFileName = if (hasVideo) entry.videoFileName else null,
                audioBytes = if (hasAudio) {
                    entry.audioFileName?.let { File(audioDir(context), it).length() } ?: 0L
                } else {
                    0L
                },
                videoBytes = if (hasVideo) {
                    entry.videoFileName?.let { File(videoDir(context), it).length() } ?: 0L
                } else {
                    0L
                }
            )
            currentEntries.removeAll { it.songKey == songKey }
            if (replacement.hasAudio || replacement.hasVideo) {
                currentEntries += replacement
            }
            saveEntriesLocked(context, currentEntries)
        }
    }

    private fun loadEntriesLocked(context: Context): List<CachedMediaEntry> {
        val json = context.getSharedPreferences(MetadataPreferencesName, Context.MODE_PRIVATE)
            .getString(MetadataKey, null)
            ?: return emptyList()
        val array = runCatching { JSONArray(json) }.getOrNull() ?: return emptyList()
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val songKey = item.optString("songKey")
                if (songKey.isBlank()) continue
                add(
                    CachedMediaEntry(
                        songKey = songKey,
                        title = item.optString("title"),
                        artist = item.optString("artist"),
                        audioFileName = item.optString("audioFileName").ifBlank { null },
                        videoFileName = item.optString("videoFileName").ifBlank { null },
                        audioQualityKey = item.optString("audioQualityKey").ifBlank { null },
                        audioQualityLabel = item.optString("audioQualityLabel").ifBlank { null },
                        audioBytes = item.optLong("audioBytes"),
                        videoBytes = item.optLong("videoBytes"),
                        updatedAtMillis = item.optLong("updatedAtMillis")
                    )
                )
            }
        }
    }

    private fun saveEntriesLocked(context: Context, entries: List<CachedMediaEntry>) {
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(
                JSONObject().apply {
                    put("songKey", entry.songKey)
                    put("title", entry.title)
                    put("artist", entry.artist)
                    put("audioFileName", entry.audioFileName)
                    put("videoFileName", entry.videoFileName)
                    put("audioQualityKey", entry.audioQualityKey)
                    put("audioQualityLabel", entry.audioQualityLabel)
                    put("audioBytes", entry.audioBytes)
                    put("videoBytes", entry.videoBytes)
                    put("updatedAtMillis", entry.updatedAtMillis)
                }
            )
        }
        context.getSharedPreferences(MetadataPreferencesName, Context.MODE_PRIVATE)
            .edit()
            .putString(MetadataKey, array.toString())
            .apply()
    }

    private fun sanitize(value: String): String {
        return value.ifBlank { "unknown" }
            .map { char ->
                when {
                    char.isLetterOrDigit() -> char
                    char == '-' || char == '_' -> char
                    else -> '_'
                }
            }
            .joinToString("")
    }
}
