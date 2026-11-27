package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.Player
import com.example.CadenceApplication
import com.example.data.db.MediaItemEntity
import com.example.data.db.PlaylistSummary
import com.example.data.db.TextTrackEntity
import com.example.data.model.CaptionBackdropStyle
import com.example.data.model.CaptionSizeOption
import com.example.data.model.DjAudioSettings
import com.example.data.model.EqPreset
import com.example.data.model.MediaType
import com.example.data.model.PlayerSettings
import com.example.data.model.RepeatModeOption
import com.example.data.model.ReverbOption
import com.example.data.model.TextTrackFormat
import com.example.data.model.TextTrackType
import com.example.parser.LrcParser
import com.example.parser.ParsedLyrics
import com.example.parser.SubtitleCue
import com.example.parser.SubtitleParser
import com.example.playback.PlaybackSnapshot
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
    MUSIC("Music"),
    VIDEOS("Videos"),
    PLAYLISTS("Playlists")
}

enum class MusicFilter(val label: String) {
    ALL("All"),
    WITH_LYRICS("With Lyrics"),
    FAVORITES("Favorites")
}

enum class VideoFilter(val label: String) {
    ALL("All"),
    CAPTIONED("Captioned")
}

sealed interface PlaylistDetailSelection {
    data object Favorites : PlaylistDetailSelection
    data object RecentlyPlayed : PlaylistDetailSelection
    data class Custom(val id: Long, val name: String) : PlaylistDetailSelection
}

data class ActiveTextState(
    val entity: TextTrackEntity? = null,
    val parsedLyrics: ParsedLyrics = ParsedLyrics(emptyList(), isSynced = false),
    val parsedCues: List<SubtitleCue> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class MediaPlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as CadenceApplication).container
    private val repository = container.mediaRepository
    private val preferences = container.preferencesRepository
    private val playbackBus = container.playbackBus

    private val _selectedTab = MutableStateFlow(AppTab.MUSIC)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _musicQuery = MutableStateFlow("")
    val musicQuery: StateFlow<String> = _musicQuery.asStateFlow()

    private val _musicFilter = MutableStateFlow(MusicFilter.ALL)
    val musicFilter: StateFlow<MusicFilter> = _musicFilter.asStateFlow()

    private val _videoQuery = MutableStateFlow("")
    val videoQuery: StateFlow<String> = _videoQuery.asStateFlow()

    private val _videoFilter = MutableStateFlow(VideoFilter.ALL)
    val videoFilter: StateFlow<VideoFilter> = _videoFilter.asStateFlow()

    private val _selectedPlaylist = MutableStateFlow<PlaylistDetailSelection?>(null)
    val selectedPlaylist: StateFlow<PlaylistDetailSelection?> = _selectedPlaylist.asStateFlow()

    private val _isAudioPlayerExpanded = MutableStateFlow(false)
    val isAudioPlayerExpanded: StateFlow<Boolean> = _isAudioPlayerExpanded.asStateFlow()

    private val _isVideoPlayerOpen = MutableStateFlow(false)
    val isVideoPlayerOpen: StateFlow<Boolean> = _isVideoPlayerOpen.asStateFlow()

    private val _isImporting = MutableStateFlow(false)
    val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    val playbackSnapshot: StateFlow<PlaybackSnapshot> = playbackBus.snapshot
    val activePlayer: StateFlow<Player?> = playbackBus.activePlayer

    val settings: StateFlow<PlayerSettings> = preferences.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PlayerSettings()
    )

    val textTrackFormatByMediaId: StateFlow<Map<Long, TextTrackFormat>> =
        repository.allTextTracks
            .map { list -> list.associate { it.mediaId to it.format } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val allAudioTracks: StateFlow<List<MediaItemEntity>> = repository.audioTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredAudioTracks: StateFlow<List<MediaItemEntity>> = combine(
        repository.audioTracks,
        textTrackFormatByMediaId,
        _musicQuery,
        _musicFilter
    ) { tracks, textMap, query, filter ->
        tracks.filter { item ->
            val matchesFilter = when (filter) {
                MusicFilter.ALL -> true
                MusicFilter.WITH_LYRICS -> textMap.containsKey(item.id)
                MusicFilter.FAVORITES -> item.isFavorite
            }
            val matchesQuery = query.isBlank() ||
                item.title.contains(query, ignoreCase = true) ||
                item.artist.contains(query, ignoreCase = true) ||
                item.album.contains(query, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredVideoTracks: StateFlow<List<MediaItemEntity>> = combine(
        repository.videoTracks,
        textTrackFormatByMediaId,
        _videoQuery,
        _videoFilter
    ) { tracks, textMap, query, filter ->
        tracks.filter { item ->
            val matchesFilter = when (filter) {
                VideoFilter.ALL -> true
                VideoFilter.CAPTIONED -> textMap.containsKey(item.id)
            }
            val matchesQuery = query.isBlank() ||
                item.title.contains(query, ignoreCase = true) ||
                item.artist.contains(query, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<MediaItemEntity>> = repository.favorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyPlayed: StateFlow<List<MediaItemEntity>> = repository.recentlyPlayed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<PlaylistSummary>> = repository.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedPlaylistTracks: StateFlow<List<MediaItemEntity>> = _selectedPlaylist
        .flatMapLatest { sel ->
            when (sel) {
                null -> flowOf(emptyList())
                PlaylistDetailSelection.Favorites -> repository.favorites
                PlaylistDetailSelection.RecentlyPlayed -> repository.recentlyPlayed
                is PlaylistDetailSelection.Custom -> repository.observePlaylistTracks(sel.id)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentTextState: StateFlow<ActiveTextState> = playbackSnapshot
        .map { snap -> snap.currentTrack?.let { it.id to it.mediaType } }
        .distinctUntilChanged()
        .flatMapLatest { pair ->
            if (pair == null) {
                flowOf(ActiveTextState())
            } else {
                val (mediaId, mediaType) = pair
                val type = if (mediaType == MediaType.VIDEO) TextTrackType.CAPTIONS else TextTrackType.LYRICS
                repository.observeTextTrack(mediaId, type).map { entity ->
                    if (entity == null) {
                        ActiveTextState()
                    } else if (type == TextTrackType.LYRICS) {
                        ActiveTextState(
                            entity = entity,
                            parsedLyrics = LrcParser.parse(entity.rawContent)
                        )
                    } else {
                        ActiveTextState(
                            entity = entity,
                            parsedCues = SubtitleParser.parse(entity.rawContent)
                        )
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ActiveTextState())

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            // Restore persisted queue into bus snapshot cleanly even before user hits play
            val savedQueue = repository.getQueueOnce()
            if (savedQueue.isNotEmpty() && playbackBus.snapshot.value.currentTrack == null) {
                playbackBus.updateSnapshot { prev ->
                    if (prev.currentTrack != null) prev else prev.copy(
                        currentTrack = savedQueue.first(),
                        queue = savedQueue,
                        currentIndex = 0,
                        durationMs = savedQueue.first().durationMs
                    )
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun updateMusicQuery(query: String) {
        _musicQuery.value = query
    }

    fun selectMusicFilter(filter: MusicFilter) {
        _musicFilter.value = filter
    }

    fun updateVideoQuery(query: String) {
        _videoQuery.value = query
    }

    fun selectVideoFilter(filter: VideoFilter) {
        _videoFilter.value = filter
    }

    fun openPlaylistDetail(selection: PlaylistDetailSelection) {
        _selectedPlaylist.value = selection
    }

    fun closePlaylistDetail() {
        _selectedPlaylist.value = null
    }

    fun setAudioPlayerExpanded(expanded: Boolean) {
        _isAudioPlayerExpanded.value = expanded
    }

    fun closeVideoPlayer() {
        _isVideoPlayerOpen.value = false
        playbackBus.dispatchIfAttached { it.pauseImmediately() }
    }

    // ---- Playback Controls ----

    fun playAudioTrack(track: MediaItemEntity, contextList: List<MediaItemEntity>) {
        val list = contextList.ifEmpty { listOf(track) }
        val idx = list.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        _isVideoPlayerOpen.value = false
        playbackBus.dispatch(getApplication()) { it.playQueue(list, idx) }
    }

    fun playVideoTrack(video: MediaItemEntity, contextList: List<MediaItemEntity>) {
        val list = contextList.ifEmpty { listOf(video) }
        val idx = list.indexOfFirst { it.id == video.id }.coerceAtLeast(0)
        _isAudioPlayerExpanded.value = false
        _isVideoPlayerOpen.value = true
        playbackBus.dispatch(getApplication()) { it.playQueue(list, idx, startPositionMs = 0L) }
    }

    fun shuffleAllMusic() {
        val tracks = allAudioTracks.value
        if (tracks.isEmpty()) return
        val shuffled = tracks.shuffled()
        viewModelScope.launch { preferences.setShuffleEnabled(true) }
        playbackBus.dispatch(getApplication()) { it.playQueue(shuffled, 0) }
    }

    fun togglePlayPause() {
        playbackBus.dispatch(getApplication()) { it.togglePlayPause() }
    }

    fun seekTo(positionMs: Long) {
        playbackBus.dispatch(getApplication()) { it.seekTo(positionMs) }
    }

    fun skipNext(useCrossfade: Boolean = false) {
        playbackBus.dispatch(getApplication()) { it.skipNext(useCrossfade = useCrossfade) }
    }

    fun skipPrevious() {
        playbackBus.dispatch(getApplication()) { it.skipPrevious() }
    }

    fun crossfadeNow() {
        val snap = playbackSnapshot.value
        if (snap.queue.size < 2) {
            emitMessage("Add at least 2 tracks to the queue to crossfade.")
            return
        }
        playbackBus.dispatch(getApplication()) { it.crossfadeNow() }
        emitMessage("Crossfading into next track…")
    }

    fun playNextInQueue(track: MediaItemEntity) {
        playbackBus.dispatch(getApplication()) { it.playNextInQueue(track) }
        emitMessage("Playing \"${track.title}\" next")
    }

    fun addToQueue(track: MediaItemEntity) {
        playbackBus.dispatch(getApplication()) { it.addToQueue(track) }
        emitMessage("Added \"${track.title}\" to queue")
    }

    fun removeFromQueue(index: Int) {
        playbackBus.dispatch(getApplication()) { it.removeFromQueue(index) }
    }

    fun jumpToQueueIndex(index: Int) {
        playbackBus.dispatch(getApplication()) { it.jumpToQueueIndex(index) }
    }

    fun clearQueue() {
        playbackBus.dispatch(getApplication()) { it.clearQueue() }
        _isAudioPlayerExpanded.value = false
    }

    fun clearPlaybackError() {
        playbackBus.dispatchIfAttached { it.clearError() }
    }

    // ---- SAF Importing & Text Tracks ----

    fun importFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isImporting.value = true
            try {
                val summary = repository.importFiles(uris)
                emitMessage(
                    if (summary.importedCount > 0) {
                        "Imported ${summary.importedCount} media file${if (summary.importedCount == 1) "" else "s"}"
                    } else {
                        "Selected files are already in your library"
                    }
                )
            } catch (_: Exception) {
                emitMessage("Could not import selected files")
            } finally {
                _isImporting.value = false
            }
        }
    }

    fun importFolder(treeUri: Uri) {
        viewModelScope.launch {
            _isImporting.value = true
            try {
                val summary = repository.importFolder(treeUri)
                val pairSuffix = if (summary.pairedTextCount > 0) {
                    " • ${summary.pairedTextCount} lyrics/captions matched"
                } else ""
                emitMessage(
                    if (summary.importedCount > 0 || summary.pairedTextCount > 0) {
                        "Imported ${summary.importedCount} tracks$pairSuffix"
                    } else {
                        "No new supported audio or video files found in folder"
                    }
                )
            } catch (_: Exception) {
                emitMessage("Could not scan selected folder")
            } finally {
                _isImporting.value = false
            }
        }
    }

    fun attachTextFile(media: MediaItemEntity, uri: Uri) {
        viewModelScope.launch {
            val ok = repository.attachTextFile(media.id, media.mediaType, uri)
            val kind = if (media.mediaType == MediaType.VIDEO) "captions" else "lyrics"
            emitMessage(if (ok) "Attached $kind to \"${media.title}\"" else "Could not read $kind file")
        }
    }

    fun saveInlineLyrics(mediaId: Long, rawContent: String) {
        viewModelScope.launch {
            val parsed = LrcParser.parse(rawContent)
            val format = if (parsed.isSynced) TextTrackFormat.LRC else TextTrackFormat.PLAIN
            repository.saveInlineTextTrack(mediaId, TextTrackType.LYRICS, format, rawContent)
            emitMessage(if (parsed.isSynced) "Saved synced LRC lyrics" else "Saved plain lyrics")
        }
    }

    fun nudgeTextTrackOffset(mediaId: Long, type: TextTrackType, deltaMs: Long) {
        viewModelScope.launch {
            val current = repository.getTextTrack(mediaId, type)?.offsetMs ?: 0L
            repository.updateTextTrackOffset(mediaId, type, (current + deltaMs).coerceIn(-15_000L, 15_000L))
        }
    }

    fun resetTextTrackOffset(mediaId: Long, type: TextTrackType) {
        viewModelScope.launch {
            repository.updateTextTrackOffset(mediaId, type, 0L)
        }
    }

    fun removeTextTrack(mediaId: Long, type: TextTrackType) {
        viewModelScope.launch {
            repository.removeTextTrack(mediaId, type)
            emitMessage(if (type == TextTrackType.LYRICS) "Removed lyrics" else "Removed captions")
        }
    }

    // ---- Library & Playlists ----

    fun toggleFavorite(track: MediaItemEntity) {
        viewModelScope.launch {
            repository.toggleFavorite(track)
        }
    }

    fun deleteMedia(track: MediaItemEntity) {
        viewModelScope.launch {
            repository.deleteMedia(track.id)
            emitMessage("Removed \"${track.title}\" from library")
        }
    }

    fun createPlaylist(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createPlaylist(name)
            emitMessage("Created playlist \"${name.trim()}\"")
        }
    }

    fun renamePlaylist(id: Long, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            repository.renamePlaylist(id, newName)
            val sel = _selectedPlaylist.value
            if (sel is PlaylistDetailSelection.Custom && sel.id == id) {
                _selectedPlaylist.value = PlaylistDetailSelection.Custom(id, newName.trim())
            }
            emitMessage("Renamed playlist to \"${newName.trim()}\"")
        }
    }

    fun deletePlaylist(id: Long) {
        viewModelScope.launch {
            repository.deletePlaylist(id)
            val sel = _selectedPlaylist.value
            if (sel is PlaylistDetailSelection.Custom && sel.id == id) {
                _selectedPlaylist.value = null
            }
            emitMessage("Deleted playlist")
        }
    }

    fun addTrackToPlaylist(playlistId: Long, playlistName: String, track: MediaItemEntity) {
        viewModelScope.launch {
            repository.addTrackToPlaylist(playlistId, track.id)
            emitMessage("Added \"${track.title}\" to $playlistName")
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, trackId)
        }
    }

    // ---- Playback, DJ, Caption & Lock Screen Saver Preferences ----

    fun cycleRepeatMode() {
        viewModelScope.launch {
            preferences.setRepeatMode(settings.value.repeatMode.next())
        }
    }

    fun toggleShuffle() {
        viewModelScope.launch {
            preferences.setShuffleEnabled(!settings.value.shuffleEnabled)
        }
    }

    fun updateDj(transform: (DjAudioSettings) -> DjAudioSettings) {
        viewModelScope.launch {
            preferences.updateDjSettings(transform)
        }
    }

    fun applyEqPreset(preset: EqPreset) {
        updateDj { it.copy(eqPreset = preset, eqBandLevels = preset.bandsMb, fxEnabled = true) }
    }

    fun updateEqBand(bandIndex: Int, levelMb: Int) {
        updateDj { current ->
            val updatedBands = current.eqBandLevels.toMutableList()
            if (bandIndex in updatedBands.indices) {
                updatedBands[bandIndex] = levelMb.coerceIn(-1200, 1200)
            }
            current.copy(eqPreset = EqPreset.CUSTOM, eqBandLevels = updatedBands, fxEnabled = true)
        }
    }

    fun updateReverb(option: ReverbOption) {
        updateDj { it.copy(reverbOption = option, fxEnabled = true) }
    }

    fun resetDjDeck() {
        updateDj { DjAudioSettings(crossfadeDurationSec = 4, fadeInDurationMs = 600, fadeOutDurationMs = 500) }
        emitMessage("DJ deck reset to studio defaults")
    }

    fun setCaptionsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setCaptionsEnabled(enabled) }
    }

    fun setCaptionSize(size: CaptionSizeOption) {
        viewModelScope.launch { preferences.setCaptionSize(size) }
    }

    fun setCaptionBackdrop(backdrop: CaptionBackdropStyle) {
        viewModelScope.launch { preferences.setCaptionBackdrop(backdrop) }
    }

    fun setLockScreenSaverEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setLockScreenSaverEnabled(enabled) }
    }

    fun setAmbientShowLyrics(show: Boolean) {
        viewModelScope.launch { preferences.setAmbientShowLyrics(show) }
    }

    private fun emitMessage(message: String) {
        _snackbarMessages.tryEmit(message)
    }
}
