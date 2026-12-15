package com.blackpearl.eq.audio

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class NowPlayingInfo(
    val hasNotificationAccess: Boolean = false,
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val artwork: Bitmap? = null,
    val isPlaying: Boolean = false,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val lastPositionUpdateElapsedMs: Long = 0L,
    val playbackSpeed: Float = 1f,
    val sourcePackage: String? = null
) {
    val hasTrack: Boolean get() = !title.isNullOrBlank()

    fun currentPositionMs(nowElapsedMs: Long = SystemClock.elapsedRealtime()): Long {
        if (durationMs <= 0L) return 0L
        val base = positionMs.coerceAtLeast(0L)
        if (!isPlaying || lastPositionUpdateElapsedMs <= 0L) {
            return base.coerceIn(0L, durationMs)
        }
        val delta = ((nowElapsedMs - lastPositionUpdateElapsedMs).coerceAtLeast(0L) * playbackSpeed).toLong()
        return (base + delta).coerceIn(0L, durationMs)
    }
}

class NowPlayingTracker(private val context: Context) {
    private val mediaSessionManager =
        context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
    private val listenerComponent = ComponentName(context, MediaNotificationListener::class.java)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _info = MutableStateFlow(NowPlayingInfo())
    val info: StateFlow<NowPlayingInfo> = _info.asStateFlow()

    private var activeController: MediaController? = null
    private var sessionListenerRegistered = false

    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            updateFromController(activeController)
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            updateFromController(activeController)
        }

        override fun onSessionDestroyed() {
            refresh()
        }
    }

    private val sessionsChangedListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            attachBestController(controllers.orEmpty())
        }

    fun hasPermission(): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ) ?: return false
        return enabled.contains(context.packageName)
    }

    fun start() {
        refresh()
    }

    fun refresh() {
        val granted = hasPermission()
        _info.update { it.copy(hasNotificationAccess = granted) }
        if (!granted) {
            detachController()
            return
        }
        if (!sessionListenerRegistered) {
            runCatching {
                mediaSessionManager.addOnActiveSessionsChangedListener(
                    sessionsChangedListener,
                    listenerComponent,
                    mainHandler
                )
                sessionListenerRegistered = true
            }
        }
        val controllers = runCatching {
            mediaSessionManager.getActiveSessions(listenerComponent)
        }.getOrDefault(emptyList())
        attachBestController(controllers)
    }

    fun stop() {
        detachController()
        if (sessionListenerRegistered) {
            runCatching {
                mediaSessionManager.removeOnActiveSessionsChangedListener(sessionsChangedListener)
            }
            sessionListenerRegistered = false
        }
    }

    fun playPause() {
        val ctrl = activeController ?: return
        val playing = ctrl.playbackState?.state == PlaybackState.STATE_PLAYING
        if (playing) ctrl.transportControls.pause() else ctrl.transportControls.play()
    }

    fun skipToNext() {
        activeController?.transportControls?.skipToNext()
    }

    fun skipToPrevious() {
        activeController?.transportControls?.skipToPrevious()
    }

    fun seekTo(positionMs: Long) {
        val ctrl = activeController ?: return
        ctrl.transportControls.seekTo(positionMs.coerceAtLeast(0L))
        _info.update {
            it.copy(
                positionMs = positionMs.coerceAtLeast(0L),
                lastPositionUpdateElapsedMs = SystemClock.elapsedRealtime()
            )
        }
    }

    private fun attachBestController(controllers: List<MediaController>) {
        val best = controllers.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: controllers.firstOrNull {
            it.metadata != null
        } ?: controllers.firstOrNull()

        if (best?.sessionToken != activeController?.sessionToken) {
            detachController()
            activeController = best
            best?.registerCallback(controllerCallback, mainHandler)
        }
        updateFromController(best)
    }

    private fun detachController() {
        activeController?.let { runCatching { it.unregisterCallback(controllerCallback) } }
        activeController = null
    }

    private fun updateFromController(controller: MediaController?) {
        if (controller == null) {
            _info.update {
                it.copy(
                    title = null,
                    artist = null,
                    album = null,
                    artwork = null,
                    isPlaying = false,
                    sourcePackage = null
                )
            }
            return
        }
        val meta = controller.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
        val album = meta?.getString(MediaMetadata.METADATA_KEY_ALBUM)
        val artwork = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val durationMs = (meta?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L).coerceAtLeast(0L)
        val pbState = controller.playbackState
        val playing = pbState?.state == PlaybackState.STATE_PLAYING
        val positionMs = (pbState?.position ?: 0L).coerceAtLeast(0L)
        val lastUpdate = pbState?.lastPositionUpdateTime ?: SystemClock.elapsedRealtime()
        val speed = pbState?.playbackSpeed?.takeIf { it > 0f } ?: 1f

        _info.update {
            it.copy(
                hasNotificationAccess = true,
                title = title,
                artist = artist,
                album = album,
                artwork = artwork,
                isPlaying = playing,
                durationMs = durationMs,
                positionMs = positionMs,
                lastPositionUpdateElapsedMs = lastUpdate,
                playbackSpeed = speed,
                sourcePackage = controller.packageName
            )
        }
    }
}
