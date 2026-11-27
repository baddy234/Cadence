package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.db.MediaItemEntity
import com.example.data.model.MediaType
import com.example.data.model.TextTrackType
import com.example.screensaver.LockScreenSaverActivity
import com.example.ui.components.MiniPlayerBar
import com.example.ui.modals.AddToPlaylistSheet
import com.example.ui.modals.CaptionsModalSheet
import com.example.ui.modals.DjConsoleSheet
import com.example.ui.modals.ImportAndSaverSheet
import com.example.ui.modals.InlineLyricsEditorDialog
import com.example.ui.modals.LyricsToolsSheet
import com.example.ui.modals.PlaylistNameDialog
import com.example.ui.modals.QueueModalSheet
import com.example.ui.modals.TrackActionsSheet
import com.example.ui.screens.AudioPlayerScreen
import com.example.ui.screens.MusicLibraryScreen
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.screens.VideosLibraryScreen
import com.example.ui.theme.CadenceTheme
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IndigoContainer
import com.example.ui.theme.IndigoGlow
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StudioCarbon
import com.example.ui.theme.StudioWhite
import com.example.ui.theme.ZincMuted
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.MediaPlayerViewModel
import kotlinx.coroutines.flow.collectLatest

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CadenceTheme {
                CadenceAppRoot()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        (application as CadenceApplication).container.playbackBus.bindClient(this)
    }

    override fun onStop() {
        (application as CadenceApplication).container.playbackBus.unbindClient()
        super.onStop()
    }
}

@Composable
private fun CadenceAppRoot(
    viewModel: MediaPlayerViewModel = viewModel()
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val musicTracks by viewModel.filteredAudioTracks.collectAsStateWithLifecycle()
    val videoTracks by viewModel.filteredVideoTracks.collectAsStateWithLifecycle()
    val textFormats by viewModel.textTrackFormatByMediaId.collectAsStateWithLifecycle()
    val musicQuery by viewModel.musicQuery.collectAsStateWithLifecycle()
    val musicFilter by viewModel.musicFilter.collectAsStateWithLifecycle()
    val videoQuery by viewModel.videoQuery.collectAsStateWithLifecycle()
    val videoFilter by viewModel.videoFilter.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val recent by viewModel.recentlyPlayed.collectAsStateWithLifecycle()
    val selectedPlaylist by viewModel.selectedPlaylist.collectAsStateWithLifecycle()
    val playlistDetailTracks by viewModel.selectedPlaylistTracks.collectAsStateWithLifecycle()

    val snapshot by viewModel.playbackSnapshot.collectAsStateWithLifecycle()
    val activePlayer by viewModel.activePlayer.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val currentTextState by viewModel.currentTextState.collectAsStateWithLifecycle()
    val isAudioPlayerExpanded by viewModel.isAudioPlayerExpanded.collectAsStateWithLifecycle()
    val isVideoPlayerOpen by viewModel.isVideoPlayerOpen.collectAsStateWithLifecycle()

    // Modal state
    var showImportSheet by remember { mutableStateOf(false) }
    var showDjSheet by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showLyricsToolsSheet by remember { mutableStateOf(false) }
    var showCaptionsSheet by remember { mutableStateOf(false) }
    var showInlineLyricsDialog by remember { mutableStateOf(false) }
    var menuTrack by remember { mutableStateOf<MediaItemEntity?>(null) }
    var addToPlaylistTrack by remember { mutableStateOf<MediaItemEntity?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var renamePlaylistTarget by remember { mutableStateOf<Pair<Long, String>?>(null) }
    var pendingTextAttachTrack by remember { mutableStateOf<MediaItemEntity?>(null) }

    // Optional Android 13+ notification permission for media controls
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { /* Optional — playback works regardless */ }
    )
    var askedNotifOnce by remember { mutableStateOf(false) }
    fun ensureNotificationPermissionPrompted() {
        if (!askedNotifOnce && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            askedNotifOnce = true
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Zero-Permission SAF Launchers
    val pickFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.importFiles(uris)
    }

    val pickFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) viewModel.importFolder(treeUri)
    }

    val pickTextTrackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val target = pendingTextAttachTrack
        pendingTextAttachTrack = null
        if (uri != null && target != null) {
            viewModel.attachTextFile(target, uri)
        }
    }

    fun launchAmbientSaver() {
        val intent = Intent(context, LockScreenSaverActivity::class.java).apply {
            putExtra(LockScreenSaverActivity.EXTRA_KEEP_SCREEN_ON, true)
        }
        context.startActivity(intent)
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(snapshot.playbackError) {
        val err = snapshot.playbackError
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(err)
            viewModel.clearPlaybackError()
        }
    }

    val showMiniPlayer = snapshot.currentTrack != null &&
        snapshot.currentTrack?.mediaType == MediaType.AUDIO &&
        !isVideoPlayerOpen

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        val isWide = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianVoid,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!isWide) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ObsidianVoid)
                    ) {
                        if (showMiniPlayer) {
                            MiniPlayerBar(
                                snapshot = snapshot,
                                hasActiveDjFx = settings.dj.hasActiveModulation,
                                onExpand = { viewModel.setAudioPlayerExpanded(true) },
                                onTogglePlayPause = {
                                    ensureNotificationPermissionPrompted()
                                    viewModel.togglePlayPause()
                                },
                                onSkipNext = { viewModel.skipNext(useCrossfade = settings.dj.crossfadeDurationSec > 0) },
                                onOpenDjConsole = { showDjSheet = true }
                            )
                        }
                        HorizontalDivider(color = HairlineBorder)
                        NavigationBar(
                            containerColor = StudioCarbon,
                            contentColor = StudioWhite,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = selectedTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = IndigoSoft,
                                        selectedTextColor = StudioWhite,
                                        indicatorColor = IndigoContainer,
                                        unselectedIconColor = ZincMuted,
                                        unselectedTextColor = ZincMuted
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize()) {
                if (isWide) {
                    NavigationRail(
                        containerColor = StudioCarbon,
                        contentColor = StudioWhite,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        Spacer(modifier = Modifier.size(12.dp))
                        AppTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = IndigoSoft,
                                    selectedTextColor = StudioWhite,
                                    indicatorColor = IndigoContainer,
                                    unselectedIconColor = ZincMuted,
                                    unselectedTextColor = ZincMuted
                                ),
                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                    VerticalDivider(color = HairlineBorder)
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .statusBarsPadding()
                ) {
                    // Compact Brand Top Header Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "CADENCE",
                            style = MaterialTheme.typography.titleLarge,
                            color = StudioWhite,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { showDjSheet = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("topbar_dj_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = "Open DJ Console",
                                tint = if (settings.dj.hasActiveModulation) IndigoGlow else ZincMuted
                            )
                        }
                        IconButton(
                            onClick = { launchAmbientSaver() },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("topbar_ambient_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bedtime,
                                contentDescription = "Launch Ambient Music Saver",
                                tint = ZincMuted
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        val contentBottomPadding = if (isWide && showMiniPlayer) 88.dp else innerPadding.calculateBottomPadding()
                        when (selectedTab) {
                            AppTab.MUSIC -> MusicLibraryScreen(
                                tracks = musicTracks,
                                textTrackFormats = textFormats,
                                activeTrackId = snapshot.currentTrack?.id,
                                isPlaying = snapshot.isPlaying,
                                searchQuery = musicQuery,
                                selectedFilter = musicFilter,
                                onSearchChange = viewModel::updateMusicQuery,
                                onFilterChange = viewModel::selectMusicFilter,
                                onPlayTrack = { track ->
                                    ensureNotificationPermissionPrompted()
                                    viewModel.playAudioTrack(track, musicTracks)
                                },
                                onShuffleAll = {
                                    ensureNotificationPermissionPrompted()
                                    viewModel.shuffleAllMusic()
                                },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onTrackMenu = { menuTrack = it },
                                onOpenImport = { showImportSheet = true },
                                bottomPadding = contentBottomPadding
                            )

                            AppTab.VIDEOS -> VideosLibraryScreen(
                                videos = videoTracks,
                                textTrackFormats = textFormats,
                                searchQuery = videoQuery,
                                selectedFilter = videoFilter,
                                onSearchChange = viewModel::updateVideoQuery,
                                onFilterChange = viewModel::selectVideoFilter,
                                onPlayVideo = { video ->
                                    viewModel.playVideoTrack(video, videoTracks)
                                },
                                onVideoMenu = { menuTrack = it },
                                onOpenImport = { showImportSheet = true },
                                bottomPadding = contentBottomPadding
                            )

                            AppTab.PLAYLISTS -> PlaylistsScreen(
                                playlists = playlists,
                                favoritesCount = favorites.size,
                                recentCount = recent.size,
                                selectedDetail = selectedPlaylist,
                                detailTracks = playlistDetailTracks,
                                textTrackFormats = textFormats,
                                activeTrackId = snapshot.currentTrack?.id,
                                isPlaying = snapshot.isPlaying,
                                onOpenDetail = viewModel::openPlaylistDetail,
                                onCloseDetail = viewModel::closePlaylistDetail,
                                onCreatePlaylistClick = { showCreatePlaylistDialog = true },
                                onRenamePlaylistClick = { id, name -> renamePlaylistTarget = id to name },
                                onDeletePlaylist = viewModel::deletePlaylist,
                                onPlayTrackFromDetail = { track, list ->
                                    if (track.mediaType == MediaType.VIDEO) {
                                        viewModel.playVideoTrack(track, list.filter { it.mediaType == MediaType.VIDEO })
                                    } else {
                                        ensureNotificationPermissionPrompted()
                                        viewModel.playAudioTrack(track, list.filter { it.mediaType == MediaType.AUDIO })
                                    }
                                },
                                onPlayAll = { list, shuffle ->
                                    val audioOnly = list.filter { it.mediaType == MediaType.AUDIO }
                                    if (audioOnly.isNotEmpty()) {
                                        ensureNotificationPermissionPrompted()
                                        val ordered = if (shuffle) audioOnly.shuffled() else audioOnly
                                        viewModel.playAudioTrack(ordered.first(), ordered)
                                    }
                                },
                                onRemoveFromCustomPlaylist = viewModel::removeTrackFromPlaylist,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onTrackMenu = { menuTrack = it },
                                bottomPadding = contentBottomPadding
                            )
                        }

                        if (isWide && showMiniPlayer) {
                            MiniPlayerBar(
                                snapshot = snapshot,
                                hasActiveDjFx = settings.dj.hasActiveModulation,
                                onExpand = { viewModel.setAudioPlayerExpanded(true) },
                                onTogglePlayPause = {
                                    ensureNotificationPermissionPrompted()
                                    viewModel.togglePlayPause()
                                },
                                onSkipNext = { viewModel.skipNext(useCrossfade = settings.dj.crossfadeDurationSec > 0) },
                                onOpenDjConsole = { showDjSheet = true },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .windowInsetsPadding(WindowInsets.navigationBars)
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // Full-Screen Audio Player & Synced Lyrics Overlay
        AnimatedVisibility(
            visible = isAudioPlayerExpanded && snapshot.currentTrack?.mediaType == MediaType.AUDIO,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            AudioPlayerScreen(
                snapshot = snapshot,
                settings = settings,
                textState = currentTextState,
                onCollapse = { viewModel.setAudioPlayerExpanded(false) },
                onTogglePlayPause = viewModel::togglePlayPause,
                onSeek = viewModel::seekTo,
                onNext = { viewModel.skipNext(useCrossfade = settings.dj.crossfadeDurationSec > 0) },
                onPrevious = viewModel::skipPrevious,
                onCrossfadeNow = viewModel::crossfadeNow,
                onToggleShuffle = viewModel::toggleShuffle,
                onCycleRepeat = viewModel::cycleRepeatMode,
                onToggleFavorite = viewModel::toggleFavorite,
                onOpenDjConsole = { showDjSheet = true },
                onOpenQueue = { showQueueSheet = true },
                onOpenLyricsTools = { showLyricsToolsSheet = true },
                onLaunchAmbientSaver = { launchAmbientSaver() }
            )
        }

        // Full-Screen Video Player & Live SRT/VTT Caption Overlay
        AnimatedVisibility(
            visible = isVideoPlayerOpen && snapshot.currentTrack?.mediaType == MediaType.VIDEO,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            VideoPlayerScreen(
                player = activePlayer,
                snapshot = snapshot,
                settings = settings,
                textState = currentTextState,
                onClose = viewModel::closeVideoPlayer,
                onTogglePlayPause = viewModel::togglePlayPause,
                onSeek = viewModel::seekTo,
                onCycleSpeed = {
                    val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
                    val idx = speeds.indexOfFirst { kotlin.math.abs(it - settings.dj.playbackSpeed) < 0.05f }
                    val nextSpeed = speeds[(idx + 1) % speeds.size]
                    viewModel.updateDj { it.copy(playbackSpeed = nextSpeed) }
                },
                onOpenCaptionsSheet = { showCaptionsSheet = true }
            )
        }
    }

    // ---- Decluttered Modals & Dialogs ----

    if (showImportSheet) {
        ImportAndSaverSheet(
            settings = settings,
            onDismiss = { showImportSheet = false },
            onImportFiles = {
                showImportSheet = false
                pickFilesLauncher.launch(arrayOf("audio/*", "video/*"))
            },
            onImportFolder = {
                showImportSheet = false
                pickFolderLauncher.launch(null)
            },
            onToggleLockSaver = viewModel::setLockScreenSaverEnabled,
            onToggleAmbientLyrics = viewModel::setAmbientShowLyrics,
            onPreviewAmbientSaver = {
                showImportSheet = false
                launchAmbientSaver()
            }
        )
    }

    if (showDjSheet) {
        DjConsoleSheet(
            dj = settings.dj,
            isCrossfading = snapshot.isCrossfading,
            crossfadeProgress = snapshot.crossfadeProgress,
            onDismiss = { showDjSheet = false },
            onUpdateDj = viewModel::updateDj,
            onApplyEqPreset = viewModel::applyEqPreset,
            onUpdateEqBand = viewModel::updateEqBand,
            onUpdateReverb = viewModel::updateReverb,
            onCrossfadeNow = viewModel::crossfadeNow,
            onResetDeck = viewModel::resetDjDeck
        )
    }

    if (showQueueSheet) {
        QueueModalSheet(
            snapshot = snapshot,
            onDismiss = { showQueueSheet = false },
            onJumpToIndex = { idx ->
                viewModel.jumpToQueueIndex(idx)
                showQueueSheet = false
            },
            onRemoveIndex = viewModel::removeFromQueue,
            onClearQueue = {
                viewModel.clearQueue()
                showQueueSheet = false
            }
        )
    }

    val activeTrack = snapshot.currentTrack
    if (showLyricsToolsSheet && activeTrack != null && activeTrack.mediaType == MediaType.AUDIO) {
        LyricsToolsSheet(
            track = activeTrack,
            textState = currentTextState,
            onDismiss = { showLyricsToolsSheet = false },
            onPickLrcFile = {
                showLyricsToolsSheet = false
                pendingTextAttachTrack = activeTrack
                pickTextTrackLauncher.launch(arrayOf("text/*", "application/octet-stream", "*/*"))
            },
            onOpenInlineEditor = {
                showLyricsToolsSheet = false
                showInlineLyricsDialog = true
            },
            onNudgeOffset = { delta ->
                viewModel.nudgeTextTrackOffset(activeTrack.id, TextTrackType.LYRICS, delta)
            },
            onResetOffset = {
                viewModel.resetTextTrackOffset(activeTrack.id, TextTrackType.LYRICS)
            },
            onRemoveLyrics = {
                viewModel.removeTextTrack(activeTrack.id, TextTrackType.LYRICS)
                showLyricsToolsSheet = false
            }
        )
    }

    if (showInlineLyricsDialog && activeTrack != null) {
        InlineLyricsEditorDialog(
            initialContent = currentTextState.entity?.rawContent.orEmpty(),
            onDismiss = { showInlineLyricsDialog = false },
            onSave = { content ->
                viewModel.saveInlineLyrics(activeTrack.id, content)
                showInlineLyricsDialog = false
            }
        )
    }

    if (showCaptionsSheet && activeTrack != null && activeTrack.mediaType == MediaType.VIDEO) {
        CaptionsModalSheet(
            video = activeTrack,
            textState = currentTextState,
            settings = settings,
            onDismiss = { showCaptionsSheet = false },
            onToggleEnabled = viewModel::setCaptionsEnabled,
            onPickSubtitleFile = {
                showCaptionsSheet = false
                pendingTextAttachTrack = activeTrack
                pickTextTrackLauncher.launch(arrayOf("text/*", "application/x-subrip", "application/octet-stream", "*/*"))
            },
            onSelectSize = viewModel::setCaptionSize,
            onSelectBackdrop = viewModel::setCaptionBackdrop,
            onNudgeOffset = { delta ->
                viewModel.nudgeTextTrackOffset(activeTrack.id, TextTrackType.CAPTIONS, delta)
            },
            onResetOffset = {
                viewModel.resetTextTrackOffset(activeTrack.id, TextTrackType.CAPTIONS)
            },
            onRemoveCaptions = {
                viewModel.removeTextTrack(activeTrack.id, TextTrackType.CAPTIONS)
                showCaptionsSheet = false
            }
        )
    }

    menuTrack?.let { target ->
        TrackActionsSheet(
            track = target,
            onDismiss = { menuTrack = null },
            onPlayNext = {
                viewModel.playNextInQueue(target)
                menuTrack = null
            },
            onAddToQueue = {
                viewModel.addToQueue(target)
                menuTrack = null
            },
            onAddToPlaylist = {
                menuTrack = null
                addToPlaylistTrack = target
            },
            onAttachTextFile = {
                menuTrack = null
                pendingTextAttachTrack = target
                pickTextTrackLauncher.launch(arrayOf("text/*", "application/x-subrip", "application/octet-stream", "*/*"))
            },
            onToggleFavorite = {
                viewModel.toggleFavorite(target)
                menuTrack = null
            },
            onDelete = {
                viewModel.deleteMedia(target)
                menuTrack = null
            }
        )
    }

    addToPlaylistTrack?.let { target ->
        AddToPlaylistSheet(
            track = target,
            playlists = playlists,
            onDismiss = { addToPlaylistTrack = null },
            onCreateNew = {
                addToPlaylistTrack = null
                showCreatePlaylistDialog = true
            },
            onSelectPlaylist = { playlist ->
                viewModel.addTrackToPlaylist(playlist.id, playlist.name, target)
                addToPlaylistTrack = null
            }
        )
    }

    if (showCreatePlaylistDialog) {
        PlaylistNameDialog(
            title = "New Playlist",
            initialName = "",
            confirmLabel = "Create",
            onDismiss = { showCreatePlaylistDialog = false },
            onConfirm = { name ->
                viewModel.createPlaylist(name)
                showCreatePlaylistDialog = false
            }
        )
    }

    renamePlaylistTarget?.let { (id, oldName) ->
        PlaylistNameDialog(
            title = "Rename Playlist",
            initialName = oldName,
            confirmLabel = "Save",
            onDismiss = { renamePlaylistTarget = null },
            onConfirm = { newName ->
                viewModel.renamePlaylist(id, newName)
                renamePlaylistTarget = null
            }
        )
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.MUSIC -> if (selected) Icons.Rounded.LibraryMusic else Icons.Outlined.LibraryMusic
    AppTab.VIDEOS -> if (selected) Icons.Rounded.VideoLibrary else Icons.Outlined.VideoLibrary
    AppTab.PLAYLISTS -> if (selected) Icons.AutoMirrored.Rounded.QueueMusic else Icons.AutoMirrored.Outlined.QueueMusic
}
