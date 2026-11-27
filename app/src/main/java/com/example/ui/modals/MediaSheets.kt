package com.example.ui.modals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.MediaItemEntity
import com.example.data.db.PlaylistSummary
import com.example.data.model.CaptionBackdropStyle
import com.example.data.model.CaptionSizeOption
import com.example.data.model.MediaType
import com.example.data.model.PlayerSettings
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
import com.example.ui.theme.StudioCarbon
import com.example.ui.theme.StudioCrimson
import com.example.ui.theme.StudioIndigo
import com.example.ui.theme.StudioWhite
import com.example.ui.theme.ZincMuted
import com.example.ui.theme.ZincSubtle
import com.example.ui.viewmodel.ActiveTextState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportAndSaverSheet(
    settings: PlayerSettings,
    onDismiss: () -> Unit,
    onImportFiles: () -> Unit,
    onImportFolder: () -> Unit,
    onToggleLockSaver: (Boolean) -> Unit,
    onToggleAmbientLyrics: (Boolean) -> Unit,
    onPreviewAmbientSaver: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = StudioCarbon,
        contentColor = StudioWhite,
        modifier = Modifier.testTag("import_modal_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Import Media & Saver",
                style = MaterialTheme.typography.headlineSmall,
                color = StudioWhite
            )
            Text(
                text = "Zero-permission Storage Access Framework importing",
                style = MaterialTheme.typography.bodySmall,
                color = ZincMuted
            )

            StudioCard(elevated = true, onClick = onImportFolder, modifier = Modifier.fillMaxWidth().testTag("import_folder_action")) {
                SheetActionRow(
                    icon = Icons.Rounded.FolderOpen,
                    title = "Import Local Folder",
                    subtitle = "Scans audio/video & auto-matches .lrc, .srt, .vtt sidecars",
                    accent = IndigoGlow
                )
            }

            StudioCard(elevated = true, onClick = onImportFiles, modifier = Modifier.fillMaxWidth().testTag("import_files_action")) {
                SheetActionRow(
                    icon = Icons.Rounded.AudioFile,
                    title = "Pick Audio or Video Files",
                    subtitle = "Select one or multiple local media files seamlessly",
                    accent = IndigoGlow
                )
            }

            HorizontalDivider(color = HairlineBorder, modifier = Modifier.padding(vertical = 4.dp))

            Text(
                text = "LOCK SCREEN MUSIC SAVER",
                style = MaterialTheme.typography.labelMedium,
                color = ZincSubtle
            )

            StudioCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Show OLED Saver on Screen Off", style = MaterialTheme.typography.titleMedium, color = StudioWhite)
                            Text("Arms lock-screen music saver when music is playing", style = MaterialTheme.typography.bodySmall, color = ZincMuted)
                        }
                        Switch(
                            checked = settings.lockScreenSaverEnabled,
                            onCheckedChange = onToggleLockSaver,
                            colors = SwitchDefaults.colors(checkedThumbColor = StudioWhite, checkedTrackColor = StudioIndigo),
                            modifier = Modifier.testTag("lock_screen_saver_toggle")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Live Synced Lyrics in Saver", style = MaterialTheme.typography.titleMedium, color = StudioWhite)
                            Text("Displays active LRC line on pure OLED black", style = MaterialTheme.typography.bodySmall, color = ZincMuted)
                        }
                        Switch(
                            checked = settings.ambientShowLyrics,
                            onCheckedChange = onToggleAmbientLyrics,
                            colors = SwitchDefaults.colors(checkedThumbColor = StudioWhite, checkedTrackColor = StudioIndigo)
                        )
                    }

                    OutlinedButton(
                        onClick = onPreviewAmbientSaver,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("preview_ambient_saver_button"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, StudioIndigo.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = IndigoSoft)
                    ) {
                        Icon(Icons.Rounded.Bedtime, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Launch Ambient Music Saver Now")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueModalSheet(
    snapshot: PlaybackSnapshot,
    onDismiss: () -> Unit,
    onJumpToIndex: (Int) -> Unit,
    onRemoveIndex: (Int) -> Unit,
    onClearQueue: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = StudioCarbon,
        contentColor = StudioWhite,
        modifier = Modifier.testTag("queue_modal_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Playback Queue", style = MaterialTheme.typography.headlineSmall, color = StudioWhite)
                    Text("${snapshot.queue.size} persistent tracks", style = MaterialTheme.typography.bodySmall, color = ZincMuted)
                }
                if (snapshot.queue.isNotEmpty()) {
                    TextButton(onClick = onClearQueue) {
                        Text("Clear", color = StudioCrimson)
                    }
                }
            }

            if (snapshot.queue.isEmpty()) {
                Text(
                    text = "Queue is empty. Tap any song to start playing.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ZincMuted,
                    modifier = Modifier.padding(vertical = 20.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(snapshot.queue, key = { idx, item -> "${item.id}_$idx" }) { idx, item ->
                        val isCurrent = idx == snapshot.currentIndex
                        StudioCard(
                            elevated = isCurrent,
                            onClick = { onJumpToIndex(idx) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (isCurrent) {
                                        Modifier.border(1.dp, StudioIndigo.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                                    } else Modifier
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MediaArtwork(
                                    artworkUri = item.artworkUri,
                                    title = item.title,
                                    mediaType = item.mediaType,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isCurrent) IndigoSoft else StudioWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.artist} • ${formatDuration(item.durationMs)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ZincMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { onRemoveIndex(idx) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove from queue", tint = ZincMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LyricsToolsSheet(
    track: MediaItemEntity,
    textState: ActiveTextState,
    onDismiss: () -> Unit,
    onPickLrcFile: () -> Unit,
    onOpenInlineEditor: () -> Unit,
    onNudgeOffset: (Long) -> Unit,
    onResetOffset: () -> Unit,
    onRemoveLyrics: () -> Unit
) {
    val offsetMs = textState.entity?.offsetMs ?: 0L
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = StudioCarbon,
        contentColor = StudioWhite,
        modifier = Modifier.testTag("lyrics_tools_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Lyrics Tools", style = MaterialTheme.typography.headlineSmall, color = StudioWhite)
            Text(track.title, style = MaterialTheme.typography.bodySmall, color = ZincMuted)

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onPickLrcFile,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StudioIndigo),
                    modifier = Modifier.testTag("import_lrc_file_button")
                ) {
                    Icon(Icons.Rounded.Lyrics, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import .LRC / .TXT")
                }

                OutlinedButton(
                    onClick = onOpenInlineEditor,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioWhite),
                    modifier = Modifier.testTag("edit_lyrics_inline_button")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Edit / Paste")
                }
            }

            if (textState.entity != null) {
                StudioCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Timing Sync Offset", style = MaterialTheme.typography.titleMedium, color = StudioWhite)
                            val sign = if (offsetMs > 0) "+" else ""
                            StudioPillBadge(text = "${sign}${offsetMs}ms", highlighted = offsetMs != 0L)
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(-500L to "-500ms", -100L to "-100ms", 100L to "+100ms", 500L to "+500ms").forEach { (delta, label) ->
                                OutlinedButton(
                                    onClick = { onNudgeOffset(delta) },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, HairlineBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioWhite)
                                ) {
                                    Text(label, style = MonoTimeStyle)
                                }
                            }
                            TextButton(onClick = onResetOffset) {
                                Text("Reset", color = IndigoGlow)
                            }
                        }
                    }
                }

                TextButton(onClick = onRemoveLyrics) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = StudioCrimson, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Remove Attached Lyrics", color = StudioCrimson)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CaptionsModalSheet(
    video: MediaItemEntity,
    textState: ActiveTextState,
    settings: PlayerSettings,
    onDismiss: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onPickSubtitleFile: () -> Unit,
    onSelectSize: (CaptionSizeOption) -> Unit,
    onSelectBackdrop: (CaptionBackdropStyle) -> Unit,
    onNudgeOffset: (Long) -> Unit,
    onResetOffset: () -> Unit,
    onRemoveCaptions: () -> Unit
) {
    val offsetMs = textState.entity?.offsetMs ?: 0L
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = StudioCarbon,
        contentColor = StudioWhite,
        modifier = Modifier.testTag("captions_modal_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Video Captions (SRT / VTT)", style = MaterialTheme.typography.headlineSmall, color = StudioWhite)
                    Text(
                        text = if (textState.parsedCues.isNotEmpty()) {
                            "${textState.parsedCues.size} cues loaded (${textState.entity?.format?.name})"
                        } else "No subtitle file attached to ${video.title}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ZincMuted
                    )
                }
                Switch(
                    checked = settings.captionsEnabled,
                    onCheckedChange = onToggleEnabled,
                    colors = SwitchDefaults.colors(checkedThumbColor = StudioWhite, checkedTrackColor = StudioIndigo),
                    modifier = Modifier.testTag("captions_enabled_switch")
                )
            }

            Button(
                onClick = onPickSubtitleFile,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = StudioIndigo),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("import_subtitle_file_button")
            ) {
                Icon(Icons.Rounded.ClosedCaption, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Import External .SRT or .VTT File")
            }

            StudioCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Caption Size", style = MaterialTheme.typography.titleSmall, color = ZincMuted)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CaptionSizeOption.entries.forEach { size ->
                            FilterChip(
                                selected = settings.captionSize == size,
                                onClick = { onSelectSize(size) },
                                label = { Text(size.label) },
                                shape = RoundedCornerShape(8.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = StudioCarbon,
                                    labelColor = ZincMuted,
                                    selectedContainerColor = IndigoContainer,
                                    selectedLabelColor = IndigoSoft
                                )
                            )
                        }
                    }

                    Text("Backdrop Style", style = MaterialTheme.typography.titleSmall, color = ZincMuted)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CaptionBackdropStyle.entries.forEach { style ->
                            FilterChip(
                                selected = settings.captionBackdrop == style,
                                onClick = { onSelectBackdrop(style) },
                                label = { Text(style.label) },
                                shape = RoundedCornerShape(8.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = StudioCarbon,
                                    labelColor = ZincMuted,
                                    selectedContainerColor = IndigoContainer,
                                    selectedLabelColor = IndigoSoft
                                )
                            )
                        }
                    }
                }
            }

            if (textState.entity != null) {
                StudioCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Caption Sync Offset", style = MaterialTheme.typography.titleSmall, color = StudioWhite)
                            val sign = if (offsetMs > 0) "+" else ""
                            StudioPillBadge(text = "${sign}${offsetMs}ms", highlighted = offsetMs != 0L)
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(-500L to "-500ms", -100L to "-100ms", 100L to "+100ms", 500L to "+500ms").forEach { (delta, label) ->
                                OutlinedButton(
                                    onClick = { onNudgeOffset(delta) },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, HairlineBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioWhite)
                                ) {
                                    Text(label, style = MonoTimeStyle)
                                }
                            }
                            TextButton(onClick = onResetOffset) {
                                Text("Reset", color = IndigoGlow)
                            }
                        }
                    }
                }

                TextButton(onClick = onRemoveCaptions) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = StudioCrimson, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Remove Attached Captions", color = StudioCrimson)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackActionsSheet(
    track: MediaItemEntity,
    onDismiss: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onAttachTextFile: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = StudioCarbon,
        contentColor = StudioWhite,
        modifier = Modifier.testTag("track_actions_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MediaArtwork(
                    artworkUri = track.artworkUri,
                    title = track.title,
                    mediaType = track.mediaType,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.title, style = MaterialTheme.typography.titleMedium, color = StudioWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track.artist, style = MaterialTheme.typography.bodySmall, color = ZincMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            HorizontalDivider(color = HairlineBorder, modifier = Modifier.padding(vertical = 6.dp))

            if (track.mediaType == MediaType.AUDIO) {
                ActionMenuItem(Icons.Rounded.SkipNext, "Play Next", onClick = onPlayNext)
                ActionMenuItem(Icons.AutoMirrored.Rounded.QueueMusic, "Add to Queue", onClick = onAddToQueue)
                ActionMenuItem(Icons.AutoMirrored.Rounded.PlaylistAdd, "Add to Playlist", onClick = onAddToPlaylist)
            }

            ActionMenuItem(
                icon = if (track.mediaType == MediaType.VIDEO) Icons.Rounded.ClosedCaption else Icons.Rounded.Lyrics,
                title = if (track.mediaType == MediaType.VIDEO) "Attach SRT / VTT Captions" else "Attach LRC / TXT Lyrics",
                onClick = onAttachTextFile
            )

            ActionMenuItem(
                icon = Icons.Rounded.Favorite,
                title = if (track.isFavorite) "Remove from Favorites" else "Add to Favorites",
                onClick = onToggleFavorite
            )

            ActionMenuItem(
                icon = Icons.Rounded.DeleteOutline,
                title = "Remove from Library",
                tint = StudioCrimson,
                onClick = onDelete
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistSheet(
    track: MediaItemEntity,
    playlists: List<PlaylistSummary>,
    onDismiss: () -> Unit,
    onCreateNew: () -> Unit,
    onSelectPlaylist: (PlaylistSummary) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = StudioCarbon,
        contentColor = StudioWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Add to Playlist", style = MaterialTheme.typography.headlineSmall, color = StudioWhite)
                TextButton(onClick = onCreateNew) {
                    Text("+ New", color = IndigoGlow)
                }
            }
            Text(track.title, style = MaterialTheme.typography.bodySmall, color = ZincMuted)

            if (playlists.isEmpty()) {
                Text("No custom playlists yet. Tap + New to create one.", style = MaterialTheme.typography.bodyMedium, color = ZincMuted)
            } else {
                playlists.forEach { playlist ->
                    StudioCard(elevated = true, onClick = { onSelectPlaylist(playlist) }, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(playlist.name, style = MaterialTheme.typography.titleMedium, color = StudioWhite)
                            Text("${playlist.trackCount} tracks", style = MaterialTheme.typography.bodySmall, color = ZincMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PlaylistNameDialog(
    title: String,
    initialName: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedSurface,
        titleContentColor = StudioWhite,
        textContentColor = ZincMuted,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                placeholder = { Text("e.g., Afterhours Deep Mix", color = ZincSubtle) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = StudioIndigo,
                    unfocusedBorderColor = HairlineBorder,
                    focusedTextColor = StudioWhite,
                    unfocusedTextColor = StudioWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("playlist_name_input")
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = StudioIndigo)
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = ZincMuted)
            }
        }
    )
}

@Composable
fun InlineLyricsEditorDialog(
    initialContent: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var text by remember { mutableStateOf(initialContent) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedSurface,
        titleContentColor = StudioWhite,
        title = { Text("Edit Lyrics (LRC or Plain)", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Include [mm:ss.xx] timestamps for synced tap-to-seek lyrics.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ZincMuted
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    placeholder = { Text("[00:05.00] First line of your song…", color = ZincSubtle) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = StudioIndigo,
                        unfocusedBorderColor = HairlineBorder,
                        focusedTextColor = StudioWhite,
                        unfocusedTextColor = StudioWhite
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(text) },
                enabled = text.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = StudioIndigo)
            ) {
                Text("Save Lyrics")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = ZincMuted)
            }
        }
    )
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = StudioWhite)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = ZincMuted)
        }
    }
}

@Composable
private fun ActionMenuItem(
    icon: ImageVector,
    title: String,
    tint: Color = StudioWhite,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, color = tint)
    }
}
