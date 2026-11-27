package com.example.playback

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.CadenceApplication
import com.example.data.db.MediaItemEntity
import com.example.data.model.DjAudioSettings
import com.example.data.model.MediaType
import com.example.data.model.PlayerSettings
import com.example.data.model.RepeatModeOption
import com.example.data.model.TextTrackType
import com.example.parser.LrcParser
import com.example.parser.ParsedLyrics
import com.example.screensaver.LockScreenSaverActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService(), PlaybackCommandBridge {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var mainPlayer: ExoPlayer
    private lateinit var tailPlayer: ExoPlayer
    private lateinit var mainFilterProcessor: DjBiquadFilterAudioProcessor
    private lateinit var tailFilterProcessor: DjBiquadFilterAudioProcessor
    private val fxRack = AudioFxRack()

    private var mediaSession: MediaSession? = null
    private var currentSettings: PlayerSettings = PlayerSettings()
    private var lastAppliedDj: DjAudioSettings? = null
    private var lastAppliedMediaType: MediaType? = null

    private var queue: MutableList<MediaItemEntity> = mutableListOf()
    private var queueSnapshot: List<MediaItemEntity> = emptyList()
    private var currentIndex: Int = -1
    private var activeDeckIsA: Boolean = true

    private var activeLyrics: ParsedLyrics? = null
    private var activeLyricsOffsetMs: Long = 0L
    private var lyricsObserveJob: Job? = null

    private var positionTickerJob: Job? = null
    private var fadeJob: Job? = null
    private var crossfadeJob: Job? = null
    private var isCrossfading: Boolean = false
    private var lastPersistedProgressTick: Long = 0L

    private val appContainer
        get() = (application as CadenceApplication).container

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != Intent.ACTION_SCREEN_OFF) return
            val track = currentTrack()
            if (mainPlayer.isPlaying &&
                track?.mediaType == MediaType.AUDIO &&
                currentSettings.lockScreenSaverEnabled
            ) {
                val saverIntent = Intent(this@PlaybackService, LockScreenSaverActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
                runCatching { startActivity(saverIntent) }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()

        mainFilterProcessor = DjBiquadFilterAudioProcessor()
        tailFilterProcessor = DjBiquadFilterAudioProcessor()

        mainPlayer = createDeckPlayer(mainFilterProcessor, handleAudioFocus = true)
        tailPlayer = createDeckPlayer(tailFilterProcessor, handleAudioFocus = false)

        mainPlayer.addListener(mainPlayerListener)
        tailPlayer.addListener(tailPlayerListener)

        mediaSession = MediaSession.Builder(this, mainPlayer)
            .setId("cadence_studio_session")
            .build()

        registerScreenOffReceiver()
        appContainer.playbackBus.attachService(this, mainPlayer)

        observePreferences()
        restorePersistedQueue()
        startPositionTicker()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(screenOffReceiver) }
        appContainer.playbackBus.detachService()
        positionTickerJob?.cancel()
        fadeJob?.cancel()
        crossfadeJob?.cancel()
        lyricsObserveJob?.cancel()
        fxRack.release()
        if (::mainPlayer.isInitialized) {
            mainPlayer.removeListener(mainPlayerListener)
        }
        if (::tailPlayer.isInitialized) {
            tailPlayer.removeListener(tailPlayerListener)
        }
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        if (::tailPlayer.isInitialized) {
            tailPlayer.release()
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun createDeckPlayer(
        filterProcessor: DjBiquadFilterAudioProcessor,
        handleAudioFocus: Boolean
    ): ExoPlayer {
        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setAudioProcessors(arrayOf(filterProcessor))
                    .build()
            }
        }

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        return ExoPlayer.Builder(this, renderersFactory)
            .setAudioAttributes(audioAttributes, handleAudioFocus)
            .setHandleAudioBecomingNoisy(handleAudioFocus)
            .build()
    }

    private fun registerScreenOffReceiver() {
        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(screenOffReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(screenOffReceiver, filter)
        }
    }

    private fun observePreferences() {
        serviceScope.launch {
            appContainer.preferencesRepository.settingsFlow.collectLatest { settings ->
                val djChanged = settings.dj != lastAppliedDj
                currentSettings = settings
                if (djChanged) {
                    applyDjSettingsToPlayers()
                }
            }
        }
    }

    private fun restorePersistedQueue() {
        serviceScope.launch {
            val savedQueue = appContainer.mediaRepository.getQueueOnce()
            if (savedQueue.isNotEmpty() && queue.isEmpty()) {
                val (lastId, lastPos) = runCatching {
                    appContainer.preferencesRepository.getLastPlayback()
                }.getOrDefault(-1L to 0L)
                queue = savedQueue.toMutableList()
                syncQueueSnapshot()
                val restoredIndex = queue.indexOfFirst { it.id == lastId }.takeIf { it >= 0 } ?: 0
                currentIndex = restoredIndex
                val track = queue[currentIndex]
                prepareTrackOnMain(track, startPositionMs = lastPos, autoPlay = false)
                observeLyricsForTrack(track)
                publishSnapshot()
            }
        }
    }

    private fun syncQueueSnapshot() {
        queueSnapshot = queue.toList()
    }

    private fun applyDjSettingsToPlayers(force: Boolean = false) {
        val dj = currentSettings.dj
        val trackType = currentTrack()?.mediaType
        if (!force && dj == lastAppliedDj && trackType == lastAppliedMediaType) return
        lastAppliedDj = dj
        lastAppliedMediaType = trackType

        val effectivePitch = if (trackType == MediaType.VIDEO) 1.0f else dj.pitchRatio
        val params = PlaybackParameters(dj.playbackSpeed, effectivePitch)
        mainPlayer.playbackParameters = params
        tailPlayer.playbackParameters = params

        val applyAudioFilter = trackType != MediaType.VIDEO
        mainFilterProcessor.updateFilter(dj.fxEnabled && applyAudioFilter, dj.djFilterSweep)
        tailFilterProcessor.updateFilter(dj.fxEnabled && applyAudioFilter, dj.djFilterSweep)

        fxRack.rebind(mainPlayer.audioSessionId, dj)
    }

    private val tailPlayerListener = object : Player.Listener {
        override fun onPlayerError(error: PlaybackException) {
            // Gracefully abort tail deck on codec/source error without disrupting main playback
            cancelCrossfade()
            publishSnapshot()
        }
    }

    private val mainPlayerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_READY) {
                fxRack.rebind(mainPlayer.audioSessionId, currentSettings.dj)
            } else if (playbackState == Player.STATE_ENDED && !isCrossfading) {
                handleNaturalTrackEnd()
            }
            publishSnapshot()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) {
                fxRack.rebind(mainPlayer.audioSessionId, currentSettings.dj)
            } else {
                val track = currentTrack()
                if (track != null) {
                    persistLastPositionOnly(track.id, mainPlayer.currentPosition.coerceAtLeast(0L))
                }
            }
            publishSnapshot()
        }

        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            fxRack.rebind(audioSessionId, currentSettings.dj)
        }

        override fun onPlayerError(error: PlaybackException) {
            cancelCrossfade()
            appContainer.playbackBus.updateSnapshot {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    playbackError = "Unable to play this media file. It may have been moved or revoked."
                )
            }
        }
    }

    private fun handleNaturalTrackEnd() {
        val track = currentTrack() ?: return
        if (currentSettings.repeatMode == RepeatModeOption.ONE) {
            mainPlayer.seekTo(0L)
            mainPlayer.play()
            return
        }
        val nextIndex = computeNextIndex()
        if (nextIndex != null) {
            loadAndPlayIndex(nextIndex, useCrossfade = false)
        } else {
            mainPlayer.pause()
            mainPlayer.seekTo(0L)
            publishSnapshot()
        }
    }

    private fun computeNextIndex(): Int? {
        if (queue.isEmpty()) return null
        if (queue.size == 1) {
            return if (currentSettings.repeatMode == RepeatModeOption.ALL) 0 else null
        }
        if (currentSettings.shuffleEnabled) {
            var candidate = Random.nextInt(queue.size)
            if (candidate == currentIndex) {
                candidate = (candidate + 1) % queue.size
            }
            return candidate
        }
        val next = currentIndex + 1
        return when {
            next < queue.size -> next
            currentSettings.repeatMode == RepeatModeOption.ALL -> 0
            else -> null
        }
    }

    private fun currentTrack(): MediaItemEntity? = queue.getOrNull(currentIndex)

    private fun toMedia3Item(entity: MediaItemEntity): MediaItem {
        val metadataBuilder = MediaMetadata.Builder()
            .setTitle(entity.title)
            .setArtist(entity.artist)
            .setAlbumTitle(entity.album)
        entity.artworkUri?.let { metadataBuilder.setArtworkUri(Uri.parse(it)) }

        return MediaItem.Builder()
            .setMediaId(entity.id.toString())
            .setUri(Uri.parse(entity.uri))
            .setMediaMetadata(metadataBuilder.build())
            .build()
    }

    private fun prepareTrackOnMain(track: MediaItemEntity, startPositionMs: Long, autoPlay: Boolean) {
        mainPlayer.setMediaItem(toMedia3Item(track), startPositionMs.coerceAtLeast(0L))
        applyDjSettingsToPlayers()
        mainPlayer.prepare()
        if (autoPlay) {
            startWithFadeIn()
        } else {
            mainPlayer.volume = 1f
            mainPlayer.playWhenReady = false
        }
    }

    private fun startWithFadeIn() {
        fadeJob?.cancel()
        val fadeMs = currentSettings.dj.fadeInDurationMs
        val track = currentTrack()
        if (fadeMs <= 50 || track?.mediaType == MediaType.VIDEO) {
            mainPlayer.volume = 1f
            mainPlayer.play()
            return
        }
        mainPlayer.volume = 0.02f
        mainPlayer.play()
        fadeJob = serviceScope.launch {
            val steps = (fadeMs / 25).coerceAtLeast(1)
            for (step in 1..steps) {
                delay(25L)
                val progress = step.toFloat() / steps.toFloat()
                mainPlayer.volume = sin(progress * PI * 0.5).toFloat().coerceIn(0f, 1f)
            }
            mainPlayer.volume = 1f
        }
    }

    private fun pauseWithFadeOut() {
        fadeJob?.cancel()
        val fadeMs = currentSettings.dj.fadeOutDurationMs
        val track = currentTrack()
        if (fadeMs <= 50 || !mainPlayer.isPlaying || track?.mediaType == MediaType.VIDEO) {
            mainPlayer.pause()
            mainPlayer.volume = 1f
            return
        }
        fadeJob = serviceScope.launch {
            val startVol = mainPlayer.volume.coerceIn(0.05f, 1f)
            val steps = (fadeMs / 25).coerceAtLeast(1)
            for (step in 1..steps) {
                delay(25L)
                val progress = step.toFloat() / steps.toFloat()
                mainPlayer.volume = (startVol * cos(progress * PI * 0.5)).toFloat().coerceIn(0f, 1f)
            }
            mainPlayer.pause()
            mainPlayer.volume = 1f
        }
    }

    private fun loadAndPlayIndex(targetIndex: Int, useCrossfade: Boolean, startPositionMs: Long = 0L) {
        val targetTrack = queue.getOrNull(targetIndex) ?: return
        val outgoingTrack = currentTrack()
        val crossfadeMs = currentSettings.dj.crossfadeDurationSec * 1000L

        val canCrossfade = useCrossfade &&
            crossfadeMs >= 1000L &&
            outgoingTrack != null &&
            outgoingTrack.mediaType == MediaType.AUDIO &&
            targetTrack.mediaType == MediaType.AUDIO &&
            mainPlayer.isPlaying

        if (canCrossfade) {
            performDualDeckCrossfade(outgoingTrack!!, targetIndex, targetTrack, crossfadeMs)
        } else {
            cancelCrossfade()
            currentIndex = targetIndex
            prepareTrackOnMain(targetTrack, startPositionMs = startPositionMs, autoPlay = true)
            observeLyricsForTrack(targetTrack)
            persistProgressAndLastTrack(targetTrack.id, startPositionMs)
            publishSnapshot()
        }
    }

    private fun performDualDeckCrossfade(
        outgoingTrack: MediaItemEntity,
        targetIndex: Int,
        incomingTrack: MediaItemEntity,
        durationMs: Long
    ) {
        cancelCrossfade()
        isCrossfading = true
        activeDeckIsA = !activeDeckIsA

        val outgoingPos = mainPlayer.currentPosition.coerceAtLeast(0L)
        tailPlayer.setMediaItem(toMedia3Item(outgoingTrack), outgoingPos)
        tailPlayer.playbackParameters = mainPlayer.playbackParameters
        tailPlayer.volume = 1f
        tailPlayer.prepare()
        tailPlayer.play()

        currentIndex = targetIndex
        mainPlayer.setMediaItem(toMedia3Item(incomingTrack), 0L)
        applyDjSettingsToPlayers()
        mainPlayer.volume = 0f
        mainPlayer.prepare()
        mainPlayer.play()

        observeLyricsForTrack(incomingTrack)
        persistProgressAndLastTrack(incomingTrack.id, 0L)

        crossfadeJob = serviceScope.launch {
            try {
                val steps = (durationMs / 60L).toInt().coerceAtLeast(8)
                for (step in 1..steps) {
                    delay(60L)
                    if (!isActive || !isCrossfading) break
                    val t = (step.toFloat() / steps.toFloat()).coerceIn(0f, 1f)
                    // Equal-power cosine/sine DJ crossfade curve
                    val outgoingGain = cos(t * PI * 0.5).toFloat().coerceIn(0f, 1f)
                    val incomingGain = sin(t * PI * 0.5).toFloat().coerceIn(0f, 1f)
                    tailPlayer.volume = outgoingGain
                    mainPlayer.volume = incomingGain
                    appContainer.playbackBus.updateSnapshot {
                        it.copy(
                            isCrossfading = true,
                            crossfadeProgress = t,
                            activeDeckLabel = if (activeDeckIsA) "A" else "B"
                        )
                    }
                }
            } finally {
                runCatching {
                    tailPlayer.pause()
                    tailPlayer.stop()
                    tailPlayer.clearMediaItems()
                }
                mainPlayer.volume = 1f
                isCrossfading = false
                publishSnapshot()
            }
        }
    }

    private fun cancelCrossfade() {
        val hadJob = crossfadeJob != null
        crossfadeJob?.cancel()
        crossfadeJob = null
        if (isCrossfading || hadJob) {
            isCrossfading = false
            runCatching {
                tailPlayer.pause()
                tailPlayer.stop()
                tailPlayer.clearMediaItems()
            }
            mainPlayer.volume = 1f
        }
    }

    private fun observeLyricsForTrack(track: MediaItemEntity) {
        lyricsObserveJob?.cancel()
        if (track.mediaType != MediaType.AUDIO) {
            activeLyrics = null
            activeLyricsOffsetMs = 0L
            return
        }
        lyricsObserveJob = serviceScope.launch {
            appContainer.mediaRepository.observeTextTrack(track.id, TextTrackType.LYRICS)
                .collectLatest { entity ->
                    if (entity == null) {
                        activeLyrics = null
                        activeLyricsOffsetMs = 0L
                    } else {
                        activeLyrics = LrcParser.parse(entity.rawContent)
                        activeLyricsOffsetMs = entity.offsetMs
                    }
                    publishSnapshot()
                }
        }
    }

    private fun startPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = serviceScope.launch {
            while (isActive) {
                val playing = mainPlayer.isPlaying
                if (!playing && !isCrossfading) {
                    delay(500L)
                    continue
                }

                val track = currentTrack()
                val pos = mainPlayer.currentPosition.coerceAtLeast(0L)
                val dur = mainPlayer.duration.takeIf { it > 0L } ?: track?.durationMs ?: 0L

                // Auto-trigger dual-deck DJ crossfade near end of audio track
                if (!isCrossfading &&
                    playing &&
                    track?.mediaType == MediaType.AUDIO &&
                    currentSettings.repeatMode != RepeatModeOption.ONE &&
                    currentSettings.dj.crossfadeDurationSec > 0 &&
                    dur > 4_000L
                ) {
                    val crossfadeMs = currentSettings.dj.crossfadeDurationSec * 1000L
                    val remaining = dur - pos
                    if (remaining in 400L..crossfadeMs && pos > 2_000L) {
                        val nextIdx = computeNextIndex()
                        if (nextIdx != null && nextIdx != currentIndex) {
                            val nextTrack = queue.getOrNull(nextIdx)
                            if (nextTrack != null && nextTrack.mediaType == MediaType.AUDIO) {
                                performDualDeckCrossfade(
                                    outgoingTrack = track,
                                    targetIndex = nextIdx,
                                    incomingTrack = nextTrack,
                                    durationMs = remaining.coerceAtLeast(1000L)
                                )
                            }
                        }
                    }
                }

                // Periodically checkpoint playback position to DataStore only (every 30s)
                // without invalidating Room tables or re-emitting settingsFlow
                val now = System.currentTimeMillis()
                if (track != null && playing && now - lastPersistedProgressTick > 30_000L) {
                    lastPersistedProgressTick = now
                    persistLastPositionOnly(track.id, pos)
                }

                publishSnapshot(posOverride = pos, durOverride = dur)
                delay(150L)
            }
        }
    }

    private fun persistProgressAndLastTrack(trackId: Long, positionMs: Long) {
        serviceScope.launch(Dispatchers.IO) {
            runCatching { appContainer.mediaRepository.recordProgress(trackId, positionMs) }
            runCatching { appContainer.preferencesRepository.saveLastPlayback(trackId, positionMs) }
        }
    }

    private fun persistLastPositionOnly(trackId: Long, positionMs: Long) {
        serviceScope.launch(Dispatchers.IO) {
            runCatching { appContainer.preferencesRepository.saveLastPlayback(trackId, positionMs) }
        }
    }

    private fun persistQueueToDb() {
        val ids = queueSnapshot.map { it.id }
        serviceScope.launch(Dispatchers.IO) {
            runCatching { appContainer.mediaRepository.replaceQueue(ids) }
        }
    }

    private fun publishSnapshot(posOverride: Long? = null, durOverride: Long? = null) {
        val track = currentTrack()
        val pos = posOverride ?: mainPlayer.currentPosition.coerceAtLeast(0L)
        val dur = durOverride ?: mainPlayer.duration.takeIf { it > 0L } ?: track?.durationMs ?: 0L

        val lyricLineText = activeLyrics?.let { parsed ->
            val idx = LrcParser.findActiveLineIndex(parsed, pos, activeLyricsOffsetMs)
            parsed.lines.getOrNull(idx)?.text
        }

        appContainer.playbackBus.updateSnapshot { prev ->
            prev.copy(
                currentTrack = track,
                queue = queueSnapshot,
                currentIndex = currentIndex,
                isPlaying = mainPlayer.isPlaying,
                isBuffering = mainPlayer.playbackState == Player.STATE_BUFFERING,
                positionMs = pos,
                durationMs = dur,
                isCrossfading = isCrossfading,
                crossfadeProgress = if (isCrossfading) prev.crossfadeProgress else 0f,
                activeDeckLabel = if (activeDeckIsA) "A" else "B",
                activeLyricLine = lyricLineText
            )
        }
    }

    // ---- PlaybackCommandBridge ----

    override fun playQueue(tracks: List<MediaItemEntity>, startIndex: Int, startPositionMs: Long) {
        if (tracks.isEmpty()) return
        cancelCrossfade()
        queue = tracks.toMutableList()
        syncQueueSnapshot()
        val safeIdx = startIndex.coerceIn(0, queue.lastIndex)
        persistQueueToDb()
        loadAndPlayIndex(safeIdx, useCrossfade = false, startPositionMs = startPositionMs)
    }

    override fun togglePlayPause() {
        if (mainPlayer.isPlaying) {
            pauseWithFadeOut()
        } else {
            if (mainPlayer.mediaItemCount == 0 && queue.isNotEmpty()) {
                val safeIdx = currentIndex.coerceIn(0, queue.lastIndex)
                loadAndPlayIndex(safeIdx, useCrossfade = false)
            } else {
                startWithFadeIn()
            }
        }
        publishSnapshot()
    }

    override fun pauseImmediately() {
        fadeJob?.cancel()
        cancelCrossfade()
        mainPlayer.pause()
        mainPlayer.volume = 1f
        publishSnapshot()
    }

    override fun seekTo(positionMs: Long) {
        val target = positionMs.coerceAtLeast(0L)
        mainPlayer.seekTo(target)
        publishSnapshot(posOverride = target)
    }

    override fun skipNext(useCrossfade: Boolean) {
        val nextIdx = computeNextIndex() ?: return
        loadAndPlayIndex(nextIdx, useCrossfade = useCrossfade)
    }

    override fun skipPrevious() {
        if (queue.isEmpty()) return
        if (mainPlayer.currentPosition > 3_500L) {
            mainPlayer.seekTo(0L)
            publishSnapshot(posOverride = 0L)
            return
        }
        val prevIdx = if (currentIndex > 0) currentIndex - 1 else queue.lastIndex
        loadAndPlayIndex(prevIdx, useCrossfade = false)
    }

    override fun crossfadeNow() {
        val nextIdx = computeNextIndex() ?: return
        val outgoing = currentTrack() ?: return
        val incoming = queue.getOrNull(nextIdx) ?: return
        if (outgoing.mediaType == MediaType.AUDIO && incoming.mediaType == MediaType.AUDIO) {
            val durMs = (currentSettings.dj.crossfadeDurationSec.coerceAtLeast(2)) * 1000L
            performDualDeckCrossfade(outgoing, nextIdx, incoming, durMs)
        } else {
            loadAndPlayIndex(nextIdx, useCrossfade = false)
        }
    }

    override fun playNextInQueue(track: MediaItemEntity) {
        val insertPos = (currentIndex + 1).coerceIn(0, queue.size)
        queue.add(insertPos, track)
        syncQueueSnapshot()
        if (currentIndex == -1) {
            currentIndex = 0
            prepareTrackOnMain(track, 0L, autoPlay = false)
            observeLyricsForTrack(track)
        }
        persistQueueToDb()
        publishSnapshot()
    }

    override fun addToQueue(track: MediaItemEntity) {
        queue.add(track)
        syncQueueSnapshot()
        if (currentIndex == -1) {
            currentIndex = 0
            prepareTrackOnMain(track, 0L, autoPlay = false)
            observeLyricsForTrack(track)
        }
        persistQueueToDb()
        publishSnapshot()
    }

    override fun removeFromQueue(index: Int) {
        if (index !in queue.indices) return
        val removingCurrent = index == currentIndex
        queue.removeAt(index)
        syncQueueSnapshot()
        when {
            queue.isEmpty() -> {
                cancelCrossfade()
                currentIndex = -1
                mainPlayer.stop()
                mainPlayer.clearMediaItems()
                activeLyrics = null
            }
            removingCurrent -> {
                val nextIdx = index.coerceAtMost(queue.lastIndex)
                loadAndPlayIndex(nextIdx, useCrossfade = false)
            }
            index < currentIndex -> {
                currentIndex -= 1
            }
        }
        persistQueueToDb()
        publishSnapshot()
    }

    override fun jumpToQueueIndex(index: Int) {
        if (index !in queue.indices) return
        loadAndPlayIndex(index, useCrossfade = false)
    }

    override fun clearQueue() {
        cancelCrossfade()
        queue.clear()
        syncQueueSnapshot()
        currentIndex = -1
        mainPlayer.stop()
        mainPlayer.clearMediaItems()
        activeLyrics = null
        persistQueueToDb()
        publishSnapshot()
    }

    override fun clearError() {
        appContainer.playbackBus.updateSnapshot { it.copy(playbackError = null) }
    }
}
