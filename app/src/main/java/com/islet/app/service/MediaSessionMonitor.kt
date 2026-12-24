package com.islet.app.service

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import com.islet.app.data.MediaInfo
import com.islet.app.util.PermissionHelper

class MediaSessionMonitor(
    private val context: Context,
    private val onMediaChanged: (MediaInfo?) -> Unit
) {

    private val handler = Handler(Looper.getMainLooper())
    private val sessionManager =
        context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
    private val componentName = ComponentName(context, IsletNotificationListener::class.java)

    private var activeController: MediaController? = null
    private var isListening = false
    private val watchedControllers = mutableListOf<MediaController>()

    private val sessionListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        attachToControllers(controllers.orEmpty())
    }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            selectBestAndEmit()
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            selectBestAndEmit()
        }

        override fun onSessionDestroyed() {
            selectBestAndEmit()
        }
    }

    fun start() {
        if (isListening) return
        if (!PermissionHelper.hasNotificationListenerPermission(context)) {
            onMediaChanged(null)
            return
        }
        try {
            sessionManager?.addOnActiveSessionsChangedListener(sessionListener, componentName, handler)
            val current = sessionManager?.getActiveSessions(componentName).orEmpty()
            attachToControllers(current)
            isListening = true
        } catch (_: SecurityException) {
            onMediaChanged(null)
        }
    }

    fun stop() {
        if (!isListening) return
        try {
            sessionManager?.removeOnActiveSessionsChangedListener(sessionListener)
        } catch (_: Exception) {
        }
        clearWatched()
        activeController = null
        isListening = false
    }

    fun refresh() {
        if (!PermissionHelper.hasNotificationListenerPermission(context)) {
            stop()
            onMediaChanged(null)
            return
        }
        if (!isListening) {
            start()
        } else {
            try {
                attachToControllers(sessionManager?.getActiveSessions(componentName).orEmpty())
            } catch (_: SecurityException) {
                onMediaChanged(null)
            }
        }
    }

    fun togglePlayPause() {
        val controller = activeController ?: return
        val state = controller.playbackState?.state
        val controls = controller.transportControls
        if (state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING) {
            controls.pause()
        } else {
            controls.play()
        }
    }

    fun skipNext() {
        activeController?.transportControls?.skipToNext()
    }

    fun skipPrevious() {
        activeController?.transportControls?.skipToPrevious()
    }

    private fun clearWatched() {
        watchedControllers.forEach {
            try {
                it.unregisterCallback(controllerCallback)
            } catch (_: Exception) {
            }
        }
        watchedControllers.clear()
    }

    private fun attachToControllers(controllers: List<MediaController>) {
        clearWatched()
        controllers.forEach {
            try {
                it.registerCallback(controllerCallback, handler)
                watchedControllers.add(it)
            } catch (_: Exception) {
            }
        }
        selectBestAndEmit()
    }

    private fun selectBestAndEmit() {
        val candidate = watchedControllers.firstOrNull { isPlaying(it) }
            ?: watchedControllers.firstOrNull { it.metadata != null }
        activeController = candidate
        if (candidate == null) {
            onMediaChanged(null)
            return
        }
        val meta = candidate.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: ""
        if (title.isBlank()) {
            onMediaChanged(null)
            return
        }
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: ""
        val art = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        val duration = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        val playback = candidate.playbackState
        onMediaChanged(
            MediaInfo(
                packageName = candidate.packageName.orEmpty(),
                title = title,
                artist = artist,
                albumArt = art,
                isPlaying = isPlaying(candidate),
                durationMs = duration,
                positionMs = playback?.position ?: 0L,
                sessionTag = candidate.tag.orEmpty()
            )
        )
    }

    private fun isPlaying(controller: MediaController): Boolean {
        val state = controller.playbackState?.state
        return state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
    }
}
