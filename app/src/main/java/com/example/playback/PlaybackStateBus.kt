package com.example.playback

import android.content.ComponentName
import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.db.MediaItemEntity
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PlaybackSnapshot(
    val currentTrack: MediaItemEntity? = null,
    val queue: List<MediaItemEntity> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isCrossfading: Boolean = false,
    val crossfadeProgress: Float = 0f,
    val activeDeckLabel: String = "A",
    val activeLyricLine: String? = null,
    val playbackError: String? = null
)

interface PlaybackCommandBridge {
    fun playQueue(tracks: List<MediaItemEntity>, startIndex: Int, startPositionMs: Long = 0L)
    fun togglePlayPause()
    fun pauseImmediately()
    fun seekTo(positionMs: Long)
    fun skipNext(useCrossfade: Boolean = false)
    fun skipPrevious()
    fun crossfadeNow()
    fun playNextInQueue(track: MediaItemEntity)
    fun addToQueue(track: MediaItemEntity)
    fun removeFromQueue(index: Int)
    fun jumpToQueueIndex(index: Int)
    fun clearQueue()
    fun clearError()
}

class PlaybackStateBus {
    private val _snapshot = MutableStateFlow(PlaybackSnapshot())
    val snapshot: StateFlow<PlaybackSnapshot> = _snapshot.asStateFlow()

    private val _activePlayer = MutableStateFlow<Player?>(null)
    val activePlayer: StateFlow<Player?> = _activePlayer.asStateFlow()

    @Volatile
    private var bridge: PlaybackCommandBridge? = null

    private val mainHandler = Handler(Looper.getMainLooper())
    private val pendingActions = mutableListOf<(PlaybackCommandBridge) -> Unit>()
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var activeClients: Int = 0

    fun bindClient(context: Context) {
        val appContext = context.applicationContext
        synchronized(pendingActions) {
            activeClients++
            ensureControllerLocked(appContext)
        }
    }

    fun unbindClient() {
        synchronized(pendingActions) {
            activeClients = (activeClients - 1).coerceAtLeast(0)
            if (activeClients == 0 && pendingActions.isEmpty()) {
                releaseControllerLocked()
            }
        }
    }

    fun attachService(serviceBridge: PlaybackCommandBridge, player: Player) {
        val toRun = synchronized(pendingActions) {
            bridge = serviceBridge
            _activePlayer.value = player
            val list = pendingActions.toList()
            pendingActions.clear()
            list
        }
        if (toRun.isNotEmpty()) {
            if (Looper.myLooper() == Looper.getMainLooper()) {
                toRun.forEach { it(serviceBridge) }
            } else {
                mainHandler.post { toRun.forEach { it(serviceBridge) } }
            }
        }
    }

    fun detachService() {
        synchronized(pendingActions) {
            bridge = null
            _activePlayer.value = null
            if (activeClients == 0) {
                releaseControllerLocked()
            }
        }
    }

    fun updateSnapshot(transform: (PlaybackSnapshot) -> PlaybackSnapshot) {
        _snapshot.value = transform(_snapshot.value)
    }

    fun dispatch(context: Context, action: (PlaybackCommandBridge) -> Unit) {
        val current = bridge
        if (current != null) {
            if (Looper.myLooper() == Looper.getMainLooper()) {
                action(current)
            } else {
                mainHandler.post { bridge?.let(action) }
            }
            return
        }
        val appContext = context.applicationContext
        synchronized(pendingActions) {
            val recheck = bridge
            if (recheck != null) {
                mainHandler.post { bridge?.let(action) }
            } else {
                pendingActions.add(action)
                ensureControllerLocked(appContext)
            }
        }
    }

    fun dispatchIfAttached(action: (PlaybackCommandBridge) -> Unit) {
        val current = bridge ?: return
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action(current)
        } else {
            mainHandler.post { bridge?.let(action) }
        }
    }

    private fun ensureControllerLocked(appContext: Context) {
        val existing = controllerFuture
        if (existing != null && !existing.isCancelled) {
            if (existing.isDone) {
                val valid = runCatching { existing.get() != null }.getOrDefault(false)
                if (valid) return
                controllerFuture = null
            } else {
                return
            }
        }

        val token = SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
        val future = MediaController.Builder(appContext, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                val failed = runCatching { future.get() }.isFailure
                if (failed) {
                    synchronized(pendingActions) {
                        if (controllerFuture === future) {
                            controllerFuture = null
                        }
                    }
                }
            },
            ContextCompat.getMainExecutor(appContext)
        )
    }

    private fun releaseControllerLocked() {
        val future = controllerFuture ?: return
        controllerFuture = null
        mainHandler.post {
            runCatching { MediaController.releaseFuture(future) }
        }
    }
}
