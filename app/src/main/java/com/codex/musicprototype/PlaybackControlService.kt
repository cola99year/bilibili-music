package com.codex.musicprototype

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.media.app.NotificationCompat.MediaStyle
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import coil.request.ImageRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class PlaybackControlService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var mediaSession: MediaSessionCompat
    private lateinit var notificationManager: NotificationManager
    private var cachedCoverUrl: String? = null
    private var cachedLargeIcon: Bitmap? = null
    private var hasStartedForeground = false

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureChannel()
        mediaSession = MediaSessionCompat(this, "bilibili_music_session").apply {
            isActive = true
            setFlags(
                MediaSessionCompat.FLAG_HANDLES_MEDIA_BUTTONS or
                    MediaSessionCompat.FLAG_HANDLES_TRANSPORT_CONTROLS
            )
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onPlay() {
                    dispatchControlCommand(PlaybackControlCommand.PLAY)
                }

                override fun onPause() {
                    dispatchControlCommand(PlaybackControlCommand.PAUSE)
                }

                override fun onSkipToNext() {
                    dispatchControlCommand(PlaybackControlCommand.NEXT)
                }

                override fun onSkipToPrevious() {
                    dispatchControlCommand(PlaybackControlCommand.PREVIOUS)
                }

                override fun onSeekTo(pos: Long) {
                    dispatchControlCommand(
                        command = PlaybackControlCommand.SEEK_TO,
                        positionMs = pos.coerceAtLeast(0L)
                    )
                }
            })
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                hasStartedForeground = false
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
            ACTION_PLAY_PAUSE,
            ACTION_NEXT,
            ACTION_PREVIOUS -> {
                when (intent.action) {
                    ACTION_PLAY_PAUSE -> dispatchControlCommand(PlaybackControlCommand.TOGGLE)
                    ACTION_NEXT -> dispatchControlCommand(PlaybackControlCommand.NEXT)
                    ACTION_PREVIOUS -> dispatchControlCommand(PlaybackControlCommand.PREVIOUS)
                }
            }

            ACTION_UPDATE -> {
                val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
                val artist = intent.getStringExtra(EXTRA_ARTIST).orEmpty()
                val coverUrl = intent.getStringExtra(EXTRA_COVER_URL)
                val isPlaying = intent.getBooleanExtra(EXTRA_IS_PLAYING, false)
                val duration = intent.getLongExtra(EXTRA_DURATION, 0L)
                val position = intent.getLongExtra(EXTRA_POSITION, 0L)
                updateSession(title, artist, coverUrl, isPlaying, duration, position)
            }
        }
        return START_STICKY
    }

    private fun updateSession(
        title: String,
        artist: String,
        coverUrl: String?,
        isPlaying: Boolean,
        duration: Long,
        position: Long
    ) {
        serviceScope.launch {
            val largeIcon = if (!coverUrl.isNullOrBlank() && coverUrl == cachedCoverUrl) {
                cachedLargeIcon
            } else {
                loadBitmap(coverUrl).also {
                    cachedCoverUrl = coverUrl
                    cachedLargeIcon = it
                }
            }
            mediaSession.setMetadata(
                MediaMetadataCompat.Builder()
                    .putString(MediaMetadataCompat.METADATA_KEY_TITLE, title)
                    .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, artist)
                    .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, duration)
                    .apply {
                        if (largeIcon != null) {
                            putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, largeIcon)
                        }
                    }
                    .build()
            )
            mediaSession.setPlaybackState(
                PlaybackStateCompat.Builder()
                    .setActions(
                        PlaybackStateCompat.ACTION_PLAY or
                            PlaybackStateCompat.ACTION_PAUSE or
                        PlaybackStateCompat.ACTION_PLAY_PAUSE or
                            PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
                            PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
                            PlaybackStateCompat.ACTION_SEEK_TO
                    )
                    .setState(
                        if (isPlaying) PlaybackStateCompat.STATE_PLAYING else PlaybackStateCompat.STATE_PAUSED,
                        position,
                        if (isPlaying) 1f else 0f
                    )
                    .build()
            )
            val notification = buildNotification(title, artist, isPlaying, largeIcon)
            if (!hasStartedForeground) {
                startForeground(NOTIFICATION_ID, notification)
                hasStartedForeground = true
            } else {
                notificationManager.notify(NOTIFICATION_ID, notification)
            }
        }
    }

    private fun buildNotification(
        title: String,
        artist: String,
        isPlaying: Boolean,
        largeIcon: Bitmap?
    ): Notification {
        val contentIntent = PendingIntent.getActivity(
            this,
            100,
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            pendingIntentFlags()
        )

        val previousIntent = PendingIntent.getService(
            this,
            101,
            Intent(this, PlaybackControlService::class.java).setAction(ACTION_PREVIOUS),
            pendingIntentFlags()
        )
        val playPauseIntent = PendingIntent.getService(
            this,
            102,
            Intent(this, PlaybackControlService::class.java).setAction(ACTION_PLAY_PAUSE),
            pendingIntentFlags()
        )
        val nextIntent = PendingIntent.getService(
            this,
            103,
            Intent(this, PlaybackControlService::class.java).setAction(ACTION_NEXT),
            pendingIntentFlags()
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(title.ifBlank { getString(R.string.app_name) })
            .setContentText(artist.ifBlank { "正在播放" })
            .setContentIntent(contentIntent)
            .setLargeIcon(largeIcon)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(android.R.drawable.ic_media_previous, "上一首", previousIntent)
            .addAction(
                if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                if (isPlaying) "暂停" else "播放",
                playPauseIntent
            )
            .addAction(android.R.drawable.ic_media_next, "下一首", nextIntent)
            .setStyle(
                MediaStyle()
                    .setMediaSession(mediaSession.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2)
            )
            .setOngoing(isPlaying)
            .setSilent(true)
            .build()
    }

    private suspend fun loadBitmap(url: String?): Bitmap? {
        if (url.isNullOrBlank()) return null
        return runCatching {
            val loader = ArtworkImageLoaderProvider.obtain(this)
            val result = loader.execute(
                ImageRequest.Builder(this)
                    .data(url)
                    .allowHardware(false)
                    .build()
            ).drawable
            (result as? BitmapDrawable)?.bitmap
        }.getOrNull()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "播放控制",
                NotificationManager.IMPORTANCE_LOW
            )
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun pendingIntentFlags(): Int {
        return PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
    }

    private fun dispatchControlCommand(command: PlaybackControlCommand, positionMs: Long? = null) {
        PlaybackControlBridge.dispatch(command, positionMs)
    }

    override fun onDestroy() {
        serviceScope.cancel()
        cachedCoverUrl = null
        cachedLargeIcon = null
        hasStartedForeground = false
        mediaSession.release()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "playback_controls"
        const val NOTIFICATION_ID = 2001
        const val ACTION_UPDATE = "com.codex.musicprototype.action.UPDATE"
        const val ACTION_PLAY_PAUSE = "com.codex.musicprototype.action.PLAY_PAUSE"
        const val ACTION_NEXT = "com.codex.musicprototype.action.NEXT"
        const val ACTION_PREVIOUS = "com.codex.musicprototype.action.PREVIOUS"
        const val ACTION_STOP = "com.codex.musicprototype.action.STOP"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_ARTIST = "extra_artist"
        const val EXTRA_COVER_URL = "extra_cover_url"
        const val EXTRA_IS_PLAYING = "extra_is_playing"
        const val EXTRA_DURATION = "extra_duration"
        const val EXTRA_POSITION = "extra_position"
    }
}
