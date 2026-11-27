package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.MediaItemEntity
import com.example.data.model.PlayerSettings
import com.example.data.model.RepeatModeOption
import com.example.parser.LrcParser
import com.example.playback.PlaybackSnapshot
import com.example.ui.components.MediaArtwork
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioPillBadge
import com.example.ui.components.formatDuration
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IndigoContainer
import com.example.ui.theme.IndigoGlow
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.MonoTimeStyle
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StudioCarbon
import com.example.ui.theme.StudioIndigo
import com.example.ui.theme.StudioWhite
import com.example.ui.theme.ZincMuted
import com.example.ui.theme.ZincSubtle
import com.example.ui.viewmodel.ActiveTextState
import java.util.Locale

@Composable
fun AudioPlayerScreen(
    snapshot: PlaybackSnapshot,
    settings: PlayerSettings,
    textState: ActiveTextState,
    onCollapse: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onCrossfadeNow: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onOpenDjConsole: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenLyricsTools: () -> Unit,
    onLaunchAmbientSaver: () -> Unit
) {
    BackHandler(onBack = onCollapse)

    val track = snapshot.currentTrack ?: return
    var selectedSegment by remember { mutableIntStateOf(0) } // 0 = Player, 1 = Lyrics

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(IndigoContainer.copy(alpha = 0.28f), ObsidianVoid, ObsidianVoid)
                )
            )
            .systemBarsPadding()
            .testTag("audio_player_screen")
    ) {
        val isWideSplit = maxWidth >= 680.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onCollapse,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("audio_player_collapse_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Collapse player",
                        tint = StudioWhite,
                        modifier = Modifier.size(28.dp)
                    )
                }

                if (!isWideSplit) {
                    SegmentedPlayerSwitcher(
                        selectedIndex = selectedSegment,
                        hasLyrics = textState.parsedLyrics.lines.isNotEmpty(),
                        onSelect = { selectedSegment = it }
                    )
                } else {
                    Text(
                        text = "NOW PLAYING • DECK ${snapshot.activeDeckLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ZincMuted
                    )
                }

                IconButton(
                    onClick = { onToggleFavorite(track) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("audio_player_favorite_button")
                ) {
                    Icon(
                        imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Toggle favorite",
                        tint = if (track.isFavorite) IndigoGlow else ZincMuted
                    )
                }
            }

            if (isWideSplit) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        PlayerDeckPane(
                            track = track,
                            snapshot = snapshot,
                            settings = settings,
                            onTogglePlayPause = onTogglePlayPause,
                            onSeek = onSeek,
                            onNext = onNext,
                            onPrevious = onPrevious,
                            onCrossfadeNow = onCrossfadeNow,
                            onToggleShuffle = onToggleShuffle,
                            onCycleRepeat = onCycleRepeat,
                            onOpenDjConsole = onOpenDjConsole,
                            onOpenQueue = onOpenQueue,
                            onOpenLyricsTools = onOpenLyricsTools,
                            onLaunchAmbientSaver = onLaunchAmbientSaver
                        )
                    }
                    StudioCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(bottom = 16.dp)
                    ) {
                        SyncedLyricsPane(
                            textState = textState,
                            positionMs = snapshot.positionMs,
                            onSeekToLyric = onSeek,
                            onOpenLyricsTools = onOpenLyricsTools
                        )
                    }
                }
            } else {
                if (selectedSegment == 0) {
                    PlayerDeckPane(
                        track = track,
                        snapshot = snapshot,
                        settings = settings,
                        onTogglePlayPause = onTogglePlayPause,
                        onSeek = onSeek,
                        onNext = onNext,
                        onPrevious = onPrevious,
                        onCrossfadeNow = onCrossfadeNow,
                        onToggleShuffle = onToggleShuffle,
                        onCycleRepeat = onCycleRepeat,
                        onOpenDjConsole = onOpenDjConsole,
                        onOpenQueue = onOpenQueue,
                        onOpenLyricsTools = onOpenLyricsTools,
                        onLaunchAmbientSaver = onLaunchAmbientSaver,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 22.dp)
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp)
                    ) {
                        SyncedLyricsPane(
                            textState = textState,
                            positionMs = snapshot.positionMs,
                            onSeekToLyric = onSeek,
                            onOpenLyricsTools = onOpenLyricsTools,
                            modifier = Modifier.weight(1f)
                        )
                        // Compact transport bar at bottom of Lyrics View
                        CompactLyricsTransportBar(
                            snapshot = snapshot,
                            onTogglePlayPause = onTogglePlayPause,
                            onNext = onNext,
                            onPrevious = onPrevious,
                            onOpenLyricsTools = onOpenLyricsTools
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SegmentedPlayerSwitcher(
    selectedIndex: Int,
    hasLyrics: Boolean,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(StudioCarbon)
            .border(1.dp, HairlineBorder, RoundedCornerShape(10.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        listOf("Player", if (hasLyrics) "Lyrics •" else "Lyrics").forEachIndexed { idx, label ->
            val selected = selectedIndex == idx
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (selected) ElevatedSurface else Color.Transparent)
                    .clickable { onSelect(idx) }
                    .padding(horizontal = 16.dp, vertical = 7.dp)
                    .testTag("player_segment_$idx"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) StudioWhite else ZincMuted
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayerDeckPane(
    track: MediaItemEntity,
    snapshot: PlaybackSnapshot,
    settings: PlayerSettings,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onCrossfadeNow: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onOpenDjConsole: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenLyricsTools: () -> Unit,
    onLaunchAmbientSaver: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isDraggingSlider by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val liveFraction = if (snapshot.durationMs > 0L) {
        (snapshot.positionMs.toFloat() / snapshot.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val sliderValue = if (isDraggingSlider) dragFraction else liveFraction
    val displayedPosition = if (isDraggingSlider) {
        (dragFraction * snapshot.durationMs).toLong()
    } else snapshot.positionMs

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Artwork
        MediaArtwork(
            artworkUri = track.artworkUri,
            title = track.title,
            modifier = Modifier
                .widthIn(max = 310.dp)
                .fillMaxWidth(0.84f)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(22.dp))
                .border(1.dp, HairlineBorder, RoundedCornerShape(22.dp))
        )

        // Track Title + Artist + Active DJ Badges
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.headlineSmall,
                color = StudioWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = "${track.artist} • ${track.album}",
                style = MaterialTheme.typography.bodyMedium,
                color = ZincMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )

            if (snapshot.isCrossfading || settings.dj.hasActiveModulation) {
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (snapshot.isCrossfading) {
                        StudioPillBadge(
                            text = "CROSSFADE ${(snapshot.crossfadeProgress * 100).toInt()}%",
                            highlighted = true
                        )
                    } else if (settings.dj.crossfadeDurationSec > 0) {
                        StudioPillBadge(text = "CF ${settings.dj.crossfadeDurationSec}s")
                    }
                    if (kotlin.math.abs(settings.dj.playbackSpeed - 1f) > 0.01f) {
                        StudioPillBadge(
                            text = String.format(Locale.US, "%.2fx", settings.dj.playbackSpeed),
                            highlighted = true
                        )
                    }
                    if (kotlin.math.abs(settings.dj.pitchSemitones) > 0.05f || settings.dj.vinylLinkEnabled) {
                        val label = if (settings.dj.vinylLinkEnabled) {
                            "VINYL"
                        } else {
                            val sign = if (settings.dj.pitchSemitones > 0) "+" else ""
                            "${sign}${settings.dj.pitchSemitones.toInt()}st"
                        }
                        StudioPillBadge(text = label, highlighted = true)
                    }
                    if (settings.dj.fxEnabled && kotlin.math.abs(settings.dj.djFilterSweep) > 0.03f) {
                        StudioPillBadge(
                            text = if (settings.dj.djFilterSweep < 0) "LPF" else "HPF",
                            highlighted = true
                        )
                    }
                }
            }
        }

        // Scrubber
        Column(modifier = Modifier.fillMaxWidth()) {
            Slider(
                value = sliderValue,
                onValueChange = {
                    isDraggingSlider = true
                    dragFraction = it
                },
                onValueChangeFinished = {
                    isDraggingSlider = false
                    onSeek((dragFraction * snapshot.durationMs).toLong())
                },
                colors = SliderDefaults.colors(
                    thumbColor = StudioWhite,
                    activeTrackColor = StudioIndigo,
                    inactiveTrackColor = HairlineBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("audio_scrubber_slider")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = formatDuration(displayedPosition), style = MonoTimeStyle, color = ZincMuted)
                Text(text = formatDuration(snapshot.durationMs), style = MonoTimeStyle, color = ZincSubtle)
            }
        }

        // Primary Transport Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onToggleShuffle,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("player_shuffle_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = "Toggle shuffle",
                    tint = if (settings.shuffleEnabled) IndigoGlow else ZincSubtle
                )
            }

            IconButton(
                onClick = onPrevious,
                modifier = Modifier
                    .size(54.dp)
                    .testTag("player_prev_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = "Previous track",
                    tint = StudioWhite,
                    modifier = Modifier.size(32.dp)
                )
            }

            Surface(
                onClick = onTogglePlayPause,
                shape = CircleShape,
                color = StudioIndigo,
                modifier = Modifier
                    .size(68.dp)
                    .testTag("player_play_pause_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (snapshot.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play or pause",
                        tint = StudioWhite,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            IconButton(
                onClick = onNext,
                modifier = Modifier
                    .size(54.dp)
                    .testTag("player_next_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next track",
                    tint = StudioWhite,
                    modifier = Modifier.size(32.dp)
                )
            }

            IconButton(
                onClick = onCycleRepeat,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("player_repeat_button")
            ) {
                Icon(
                    imageVector = if (settings.repeatMode == RepeatModeOption.ONE) {
                        Icons.Rounded.RepeatOne
                    } else Icons.Rounded.Repeat,
                    contentDescription = "Repeat mode: ${settings.repeatMode.label}",
                    tint = if (settings.repeatMode != RepeatModeOption.OFF) IndigoGlow else ZincSubtle
                )
            }
        }

        // Wrapping Action Dock (Decluttered into Modals — wraps cleanly on narrow displays)
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PlayerToolPill(
                icon = Icons.Rounded.GraphicEq,
                label = "DJ Console",
                highlighted = settings.dj.hasActiveModulation,
                onClick = onOpenDjConsole,
                testTag = "open_dj_console_button"
            )
            PlayerToolPill(
                icon = Icons.Rounded.CompareArrows,
                label = "Crossfade Now",
                highlighted = snapshot.isCrossfading,
                onClick = onCrossfadeNow,
                testTag = "crossfade_now_button"
            )
            PlayerToolPill(
                icon = Icons.Rounded.Bedtime,
                label = "Ambient Saver",
                highlighted = false,
                onClick = onLaunchAmbientSaver,
                testTag = "launch_ambient_saver_button"
            )
            PlayerToolPill(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                label = "Queue (${snapshot.queue.size})",
                highlighted = false,
                onClick = onOpenQueue,
                testTag = "open_queue_button"
            )
            PlayerToolPill(
                icon = Icons.Rounded.Lyrics,
                label = "Lyrics Tools",
                highlighted = false,
                onClick = onOpenLyricsTools,
                testTag = "open_lyrics_tools_button"
            )
        }
    }
}

@Composable
private fun PlayerToolPill(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (highlighted) IndigoContainer else StudioCarbon,
        border = BorderStroke(1.dp, if (highlighted) StudioIndigo.copy(alpha = 0.7f) else HairlineBorder),
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) IndigoSoft else ZincMuted,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (highlighted) StudioWhite else ZincMuted
            )
        }
    }
}

@Composable
private fun SyncedLyricsPane(
    textState: ActiveTextState,
    positionMs: Long,
    onSeekToLyric: (Long) -> Unit,
    onOpenLyricsTools: () -> Unit,
    modifier: Modifier = Modifier
) {
    val parsed = textState.parsedLyrics
    val offsetMs = textState.entity?.offsetMs ?: 0L
    val activeIdx = remember(parsed, positionMs, offsetMs) {
        LrcParser.findActiveLineIndex(parsed, positionMs, offsetMs)
    }
    val listState = rememberLazyListState()

    LaunchedEffect(activeIdx) {
        if (activeIdx >= 0 && activeIdx < parsed.lines.size) {
            listState.animateScrollToItem(
                index = (activeIdx - 2).coerceAtLeast(0)
            )
        }
    }

    if (parsed.lines.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lyrics,
                    contentDescription = null,
                    tint = IndigoGlow,
                    modifier = Modifier.size(40.dp)
                )
                Text(
                    text = "No lyrics attached",
                    style = MaterialTheme.typography.titleLarge,
                    color = StudioWhite
                )
                Text(
                    text = "Import a synced .lrc file or paste lyrics inline for tap-to-seek listening.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ZincMuted,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onOpenLyricsTools,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StudioIndigo),
                    modifier = Modifier.testTag("empty_lyrics_attach_button")
                ) {
                    Text("Add or Import Lyrics")
                }
            }
        }
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioPillBadge(
                    text = if (parsed.isSynced) "SYNCED LRC • TAP TO SEEK" else "PLAIN TEXT",
                    highlighted = parsed.isSynced
                )
                if (offsetMs != 0L) {
                    val sign = if (offsetMs > 0) "+" else ""
                    StudioPillBadge(text = "${sign}${offsetMs}ms")
                }
            }
            Text(
                text = "Tools",
                style = MaterialTheme.typography.labelLarge,
                color = IndigoGlow,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenLyricsTools)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("synced_lyrics_list"),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            itemsIndexed(parsed.lines) { idx, line ->
                val isActive = parsed.isSynced && idx == activeIdx
                val textColor by animateColorAsState(
                    targetValue = when {
                        isActive -> StudioWhite
                        !parsed.isSynced -> StudioWhite.copy(alpha = 0.88f)
                        idx < activeIdx -> ZincSubtle
                        else -> ZincMuted
                    },
                    animationSpec = tween(220),
                    label = "lyricColor"
                )

                val seekTarget = line.timestampMs?.let { ts ->
                    (ts - offsetMs - parsed.embeddedOffsetMs).coerceAtLeast(0L)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isActive) IndigoContainer.copy(alpha = 0.45f) else Color.Transparent)
                        .then(
                            if (seekTarget != null) {
                                Modifier.clickable { onSeekToLyric(seekTarget) }
                            } else Modifier
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = line.text,
                        style = if (isActive) {
                            MaterialTheme.typography.headlineSmall.copy(
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 28.sp
                            )
                        } else {
                            MaterialTheme.typography.titleLarge.copy(
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium,
                                lineHeight = 25.sp
                            )
                        },
                        color = textColor
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactLyricsTransportBar(
    snapshot: PlaybackSnapshot,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onOpenLyricsTools: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onOpenLyricsTools, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Rounded.Lyrics, contentDescription = "Lyrics tools", tint = IndigoGlow)
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onPrevious, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = StudioWhite)
            }
            Surface(
                onClick = onTogglePlayPause,
                shape = CircleShape,
                color = StudioIndigo,
                modifier = Modifier.size(54.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (snapshot.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play or pause",
                        tint = StudioWhite
                    )
                }
            }
            IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = StudioWhite)
            }
        }
        Text(
            text = formatDuration(snapshot.positionMs),
            style = MonoTimeStyle,
            color = ZincMuted
        )
    }
}
