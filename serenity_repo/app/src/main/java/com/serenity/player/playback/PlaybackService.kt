package com.serenity.player.playback

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.media.app.NotificationCompat.MediaStyle
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import com.google.android.exoplayer2.C
import com.google.android.exoplayer2.ExoPlayer
import com.google.android.exoplayer2.MediaItem
import com.google.android.exoplayer2.Player
import com.serenity.player.MainActivity
import com.serenity.player.R
import com.serenity.player.data.MediaEntity
import com.serenity.player.util.withAppLocale

class PlaybackService : Service() {
    inner class LocalBinder : Binder() {
        fun getService(): PlaybackService = this@PlaybackService
    }

    private val binder = LocalBinder()
    lateinit var player: ExoPlayer
        private set
    private lateinit var mediaSession: MediaSessionCompat
    private lateinit var wakeLock: PowerManager.WakeLock
    private val timerHandler = Handler(Looper.getMainLooper())
    private var sleepAtTrackEnd = false
    private var sleepTimerDeadlineMs: Long? = null
    private var sleepTimerFadeDurationMs = 0L
    private var sleepTimerStartVolume = 1f
    private var queueItems: List<MediaEntity> = emptyList()
    private val sleepTimer = object : Runnable {
        override fun run() {
            val remaining = (sleepTimerDeadlineMs ?: return) - SystemClock.elapsedRealtime()
            if (remaining <= 0) {
                player.pause()
                player.volume = sleepTimerStartVolume
                sleepTimerDeadlineMs = null
            } else {
                val fadeFraction = (remaining.toFloat() / sleepTimerFadeDurationMs).coerceIn(0f, 1f)
                player.volume = sleepTimerStartVolume * fadeFraction
                timerHandler.postDelayed(this, SLEEP_TIMER_UPDATE_INTERVAL_MS)
            }
        }
    }
    private val sleepEndTrackWatcher = object : Runnable {
        override fun run() {
            if (!sleepAtTrackEnd) return
            val duration = player.duration
            val remaining = duration - player.currentPosition
            if (duration > 0 && remaining in 1..SLEEP_TIMER_FADE_DURATION_MS) {
                sleepAtTrackEnd = false
                setSleepTimer(remaining)
            } else if (player.playbackState != Player.STATE_ENDED) {
                timerHandler.postDelayed(this, SLEEP_TIMER_UPDATE_INTERVAL_MS)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        mediaSession = MediaSessionCompat(this, "SerenityPlayer").apply {
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onPlay() = player.play()
                override fun onPause() = player.pause()
                override fun onSkipToNext() = player.seekToNext()
                override fun onSkipToPrevious() = player.seekToPrevious()
                override fun onSeekTo(pos: Long) = player.seekTo(pos)
            })
            isActive = true
        }
        player = ExoPlayer.Builder(this).build().apply {
            setAudioAttributes(
                com.google.android.exoplayer2.audio.AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true
            )
        }
        wakeLock = (getSystemService(POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "SerenityPlayer:Playback")
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying && !wakeLock.isHeld) wakeLock.acquire()
                if (!isPlaying && wakeLock.isHeld) wakeLock.release()
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                updateMetadata()
                if (sleepAtTrackEnd && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                    sleepAtTrackEnd = false
                    timerHandler.removeCallbacks(sleepEndTrackWatcher)
                    player.pause()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (sleepAtTrackEnd && playbackState == Player.STATE_ENDED) {
                    sleepAtTrackEnd = false
                    timerHandler.removeCallbacks(sleepEndTrackWatcher)
                }
            }

            override fun onEvents(player: Player, events: Player.Events) {
                updateSession()
                startForeground(NOTIFICATION_ID, buildNotification())
            }
        })
        startForeground(NOTIFICATION_ID, buildNotification())
    }

    override fun onBind(intent: Intent?): IBinder = binder

    fun playQueue(items: List<MediaEntity>, startIndex: Int) {
        if (items.isEmpty() || startIndex !in items.indices) return
        queueItems = items
        val localizedResources = withAppLocale()
        val mediaItems = items.map { item ->
            MediaItem.Builder()
                .setMediaId(item.id)
                .setUri(item.filePath)
                .setMediaMetadata(
                    com.google.android.exoplayer2.MediaMetadata.Builder()
                        .setTitle(item.displayTitle)
                        .setArtist(item.displayArtist.ifBlank { localizedResources.getString(R.string.unknown_artist) })
                        .setAlbumTitle(item.displayAlbum)
                        .build()
                )
                .build()
        }
        player.setMediaItems(mediaItems, startIndex, items[startIndex].playbackPosition)
        player.prepare()
        player.play()
        updateMetadata(items[startIndex])
        updateSession()
    }

    fun getQueue(): List<MediaEntity> = queueItems

    fun playQueueIndex(index: Int) {
        if (index in queueItems.indices) {
            player.seekToDefaultPosition(index)
            player.play()
        }
    }

    fun removeQueueItem(index: Int) {
        if (index !in queueItems.indices) return
        player.removeMediaItem(index)
        queueItems = queueItems.toMutableList().also { it.removeAt(index) }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        if (fromIndex !in queueItems.indices || toIndex !in queueItems.indices) return
        player.moveMediaItem(fromIndex, toIndex)
        queueItems = queueItems.toMutableList().also { it.add(toIndex, it.removeAt(fromIndex)) }
    }

    fun clearQueueKeepCurrent() {
        val currentIndex = player.currentMediaItemIndex
        if (currentIndex < 0) return
        val current = queueItems.getOrNull(currentIndex) ?: return
        player.setMediaItem(
            MediaItem.Builder()
                .setMediaId(current.id)
                .setUri(current.filePath)
                .setMediaMetadata(
                    com.google.android.exoplayer2.MediaMetadata.Builder()
                        .setTitle(current.displayTitle)
                        .setArtist(current.displayArtist)
                        .setAlbumTitle(current.displayAlbum)
                        .build()
                )
                .build(),
            player.currentPosition
        )
        player.prepare()
        queueItems = listOf(current)
    }

    fun setSilenceSkippingEnabled(enabled: Boolean) {
        player.skipSilenceEnabled = enabled
    }

    fun setSleepTimer(durationMs: Long) {
        require(durationMs > 0) { "Sleep timer duration must be positive." }
        timerHandler.removeCallbacks(sleepTimer)
        timerHandler.removeCallbacks(sleepEndTrackWatcher)
        if (sleepTimerDeadlineMs != null) player.volume = sleepTimerStartVolume
        sleepAtTrackEnd = false
        sleepTimerStartVolume = player.volume
        sleepTimerFadeDurationMs = minOf(SLEEP_TIMER_FADE_DURATION_MS, durationMs)
        sleepTimerDeadlineMs = SystemClock.elapsedRealtime() + durationMs
        timerHandler.postDelayed(
            sleepTimer,
            (durationMs - sleepTimerFadeDurationMs).coerceAtLeast(0)
        )
    }

    fun setSleepTimerEndOfTrack() {
        timerHandler.removeCallbacks(sleepTimer)
        timerHandler.removeCallbacks(sleepEndTrackWatcher)
        sleepTimerDeadlineMs = null
        player.volume = sleepTimerStartVolume
        sleepAtTrackEnd = true
        timerHandler.post(sleepEndTrackWatcher)
    }

    fun cancelSleepTimer() {
        timerHandler.removeCallbacks(sleepTimer)
        timerHandler.removeCallbacks(sleepEndTrackWatcher)
        sleepTimerDeadlineMs = null
        player.volume = sleepTimerStartVolume
        sleepAtTrackEnd = false
    }

    fun getSleepTimerRemainingMs(): Long {
        val deadline = sleepTimerDeadlineMs ?: return 0L
        return (deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0)
    }

    private fun updateMetadata(item: MediaEntity? = null) {
        val metadata = player.currentMediaItem?.mediaMetadata ?: return
        val localizedResources = withAppLocale()
        mediaSession.setMetadata(
            MediaMetadataCompat.Builder()
                .putString(
                    MediaMetadataCompat.METADATA_KEY_TITLE,
                    item?.displayTitle?.ifBlank { localizedResources.getString(R.string.nothing_playing) }
                        ?: metadata.title?.toString()
                )
                .putString(
                    MediaMetadataCompat.METADATA_KEY_ARTIST,
                    item?.displayArtist?.ifBlank { localizedResources.getString(R.string.unknown_artist) }
                        ?: metadata.artist?.toString()
                )
                .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, item?.duration ?: 0L)
                .build()
        )
    }

    fun togglePlayback() {
        if (player.isPlaying) player.pause() else player.play()
    }

    private fun updateSession() {
        if (!::player.isInitialized) return
        val state = when (player.playbackState) {
            Player.STATE_BUFFERING -> PlaybackStateCompat.STATE_BUFFERING
            Player.STATE_READY -> if (player.isPlaying) PlaybackStateCompat.STATE_PLAYING
            else PlaybackStateCompat.STATE_PAUSED
            Player.STATE_ENDED -> PlaybackStateCompat.STATE_STOPPED
            else -> PlaybackStateCompat.STATE_NONE
        }
        mediaSession.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setActions(
                    PlaybackStateCompat.ACTION_PLAY or PlaybackStateCompat.ACTION_PAUSE or
                        PlaybackStateCompat.ACTION_SKIP_TO_NEXT or PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
                        PlaybackStateCompat.ACTION_SEEK_TO
                )
                .setState(state, player.currentPosition, if (player.isPlaying) 1f else 0f)
                .build()
        )
    }

    private fun buildNotification(): Notification {
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val playPause = PendingIntent.getService(
            this,
            1,
            Intent(this, PlaybackService::class.java).setAction(ACTION_TOGGLE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val previous = PendingIntent.getService(
            this,
            2,
            Intent(this, PlaybackService::class.java).setAction(ACTION_PREVIOUS),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val next = PendingIntent.getService(
            this,
            3,
            Intent(this, PlaybackService::class.java).setAction(ACTION_NEXT),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val metadata = player.currentMediaItem?.mediaMetadata
        val localizedResources = withAppLocale()
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(metadata?.title ?: localizedResources.getString(R.string.app_name))
            .setContentText(metadata?.artist ?: localizedResources.getString(R.string.ready_to_play))
            .setContentIntent(openApp)
            .setOngoing(player.isPlaying)
            .addAction(android.R.drawable.ic_media_previous, localizedResources.getString(R.string.previous), previous)
            .addAction(
                if (player.isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                if (player.isPlaying) localizedResources.getString(R.string.pause)
                else localizedResources.getString(R.string.play),
                playPause
            )
            .addAction(android.R.drawable.ic_media_next, localizedResources.getString(R.string.next), next)
            .setStyle(
                MediaStyle()
                    .setMediaSession(mediaSession.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2)
            )
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                withAppLocale().getString(R.string.playback_notification_channel),
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE -> togglePlayback()
            ACTION_NEXT -> player.seekToNext()
            ACTION_PREVIOUS -> player.seekToPrevious()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        timerHandler.removeCallbacks(sleepTimer)
        timerHandler.removeCallbacks(sleepEndTrackWatcher)
        if (::wakeLock.isInitialized && wakeLock.isHeld) wakeLock.release()
        player.release()
        mediaSession.release()
        super.onDestroy()
    }

    companion object {
        const val ACTION_TOGGLE = "com.serenity.player.TOGGLE"
        const val ACTION_NEXT = "com.serenity.player.NEXT"
        const val ACTION_PREVIOUS = "com.serenity.player.PREVIOUS"
        private const val CHANNEL_ID = "serenity_playback"
        private const val NOTIFICATION_ID = 41
        private const val SLEEP_TIMER_FADE_DURATION_MS = 10_000L
        private const val SLEEP_TIMER_UPDATE_INTERVAL_MS = 200L
    }
}
