package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.db.MediaItemEntity
import com.example.data.db.PlaylistSummary
import com.example.data.model.MediaType
import com.example.data.model.TextTrackFormat
import com.example.ui.components.MediaArtwork
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioPillBadge
import com.example.ui.components.formatDuration
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IndigoContainer
import com.example.ui.theme.IndigoGlow
import com.example.ui.theme.StudioCrimson
import com.example.ui.theme.StudioIndigo
import com.example.ui.theme.StudioWhite
import com.example.ui.theme.ZincMuted
import com.example.ui.theme.ZincSubtle
import com.example.ui.viewmodel.PlaylistDetailSelection

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlaylistsScreen(
    playlists: List<PlaylistSummary>,
    favoritesCount: Int,
    recentCount: Int,
    selectedDetail: PlaylistDetailSelection?,
    detailTracks: List<MediaItemEntity>,
    textTrackFormats: Map<Long, TextTrackFormat>,
    activeTrackId: Long?,
    isPlaying: Boolean,
    onOpenDetail: (PlaylistDetailSelection) -> Unit,
    onCloseDetail: () -> Unit,
    onCreatePlaylistClick: () -> Unit,
    onRenamePlaylistClick: (Long, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onPlayTrackFromDetail: (MediaItemEntity, List<MediaItemEntity>) -> Unit,
    onPlayAll: (List<MediaItemEntity>, Boolean) -> Unit,
    onRemoveFromCustomPlaylist: (Long, Long) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onTrackMenu: (MediaItemEntity) -> Unit,
    bottomPadding: Dp,
    modifier: Modifier = Modifier
) {
    if (selectedDetail != null) {
        BackHandler(onBack = onCloseDetail)
        PlaylistDetailView(
            selection = selectedDetail,
            tracks = detailTracks,
            textTrackFormats = textTrackFormats,
            activeTrackId = activeTrackId,
            isPlaying = isPlaying,
            onBack = onCloseDetail,
            onPlayAll = { shuffle -> onPlayAll(detailTracks, shuffle) },
            onRename = { id, name -> onRenamePlaylistClick(id, name) },
            onDelete = onDeletePlaylist,
            onPlayTrack = { track -> onPlayTrackFromDetail(track, detailTracks) },
            onRemoveTrack = { mediaId ->
                if (selectedDetail is PlaylistDetailSelection.Custom) {
                    onRemoveFromCustomPlaylist(selectedDetail.id, mediaId)
                }
            },
            onToggleFavorite = onToggleFavorite,
            onTrackMenu = onTrackMenu,
            bottomPadding = bottomPadding,
            modifier = modifier
        )
        return
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 860.dp)
                .fillMaxSize()
                .testTag("playlists_list"),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 12.dp,
                bottom = bottomPadding + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column {
                        Text(
                            text = "Playlists",
                            style = MaterialTheme.typography.headlineMedium,
                            color = StudioWhite
                        )
                        Text(
                            text = "Smart collections & custom studio mixes",
                            style = MaterialTheme.typography.bodySmall,
                            color = ZincMuted
                        )
                    }

                    Button(
                        onClick = onCreatePlaylistClick,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StudioIndigo,
                            contentColor = StudioWhite
                        ),
                        modifier = Modifier.testTag("create_playlist_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New Playlist")
                    }
                }
            }

            item(key = "smart_collections") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SmartPlaylistRow(
                        title = "Favorites",
                        subtitle = "$favoritesCount loved tracks",
                        icon = Icons.Rounded.Favorite,
                        onClick = { onOpenDetail(PlaylistDetailSelection.Favorites) },
                        testTag = "smart_playlist_favorites"
                    )
                    SmartPlaylistRow(
                        title = "Recently Played",
                        subtitle = "$recentCount recent items",
                        icon = Icons.Rounded.History,
                        onClick = { onOpenDetail(PlaylistDetailSelection.RecentlyPlayed) },
                        testTag = "smart_playlist_recent"
                    )
                }
            }

            item(key = "custom_section_title") {
                Text(
                    text = "CUSTOM PLAYLISTS",
                    style = MaterialTheme.typography.labelMedium,
                    color = ZincSubtle,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (playlists.isEmpty()) {
                item(key = "empty_playlists") {
                    StudioCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                                contentDescription = null,
                                tint = IndigoGlow,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Create your first mix",
                                style = MaterialTheme.typography.titleMedium,
                                color = StudioWhite
                            )
                            Text(
                                text = "Organize local songs for gapless crossfade sessions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ZincMuted
                            )
                        }
                    }
                }
            } else {
                items(playlists, key = { it.id }) { playlist ->
                    StudioCard(
                        onClick = {
                            onOpenDetail(PlaylistDetailSelection.Custom(playlist.id, playlist.name))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("playlist_card_${playlist.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MediaArtwork(
                                artworkUri = playlist.coverUri,
                                title = playlist.name,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, HairlineBorder, RoundedCornerShape(10.dp))
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = playlist.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = StudioWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${playlist.trackCount} track${if (playlist.trackCount == 1) "" else "s"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ZincMuted
                                )
                            }
                            IconButton(
                                onClick = { onRenamePlaylistClick(playlist.id, playlist.name) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Rename playlist",
                                    tint = ZincMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { onDeletePlaylist(playlist.id) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete playlist",
                                    tint = StudioCrimson.copy(alpha = 0.85f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartPlaylistRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    StudioCard(
        elevated = true,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(IndigoContainer)
                    .border(1.dp, StudioIndigo.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = IndigoGlow)
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium, color = StudioWhite)
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = ZincMuted)
            }
            StudioPillBadge(text = "SMART")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaylistDetailView(
    selection: PlaylistDetailSelection,
    tracks: List<MediaItemEntity>,
    textTrackFormats: Map<Long, TextTrackFormat>,
    activeTrackId: Long?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onPlayAll: (Boolean) -> Unit,
    onRename: (Long, String) -> Unit,
    onDelete: (Long) -> Unit,
    onPlayTrack: (MediaItemEntity) -> Unit,
    onRemoveTrack: (Long) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onTrackMenu: (MediaItemEntity) -> Unit,
    bottomPadding: Dp,
    modifier: Modifier = Modifier
) {
    val title = when (selection) {
        PlaylistDetailSelection.Favorites -> "Favorites"
        PlaylistDetailSelection.RecentlyPlayed -> "Recently Played"
        is PlaylistDetailSelection.Custom -> selection.name
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 860.dp)
                .fillMaxSize()
                .testTag("playlist_detail_list"),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 8.dp,
                bottom = bottomPadding + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "detail_header") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("playlist_detail_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to playlists",
                                tint = StudioWhite
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.headlineSmall,
                                color = StudioWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${tracks.size} items",
                                style = MaterialTheme.typography.bodySmall,
                                color = ZincMuted
                            )
                        }
                        if (selection is PlaylistDetailSelection.Custom) {
                            IconButton(
                                onClick = { onRename(selection.id, selection.name) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Rename", tint = ZincMuted)
                            }
                            IconButton(
                                onClick = { onDelete(selection.id) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete",
                                    tint = StudioCrimson
                                )
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onPlayAll(false) },
                            enabled = tracks.isNotEmpty(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = StudioIndigo)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Play All")
                        }
                        OutlinedButton(
                            onClick = { onPlayAll(true) },
                            enabled = tracks.isNotEmpty(),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, HairlineBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioWhite)
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Shuffle")
                        }
                    }
                }
            }

            if (tracks.isEmpty()) {
                item(key = "detail_empty") {
                    StudioCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No tracks in this playlist yet. Use the ⋯ menu on any track to add it here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ZincMuted,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }
            } else {
                items(tracks, key = { it.id }) { track ->
                    if (selection is PlaylistDetailSelection.Custom) {
                        StudioCard(
                            onClick = { onPlayTrack(track) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MediaArtwork(
                                    artworkUri = track.artworkUri,
                                    title = track.title,
                                    mediaType = track.mediaType,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.dp, HairlineBorder, RoundedCornerShape(10.dp))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (track.id == activeTrackId) IndigoGlow else StudioWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${track.artist} • ${formatDuration(track.durationMs)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ZincMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { onRemoveTrack(track.id) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RemoveCircleOutline,
                                        contentDescription = "Remove from playlist",
                                        tint = ZincMuted
                                    )
                                }
                            }
                        }
                    } else {
                        AudioTrackCard(
                            track = track,
                            isCurrent = track.id == activeTrackId,
                            isPlaying = track.id == activeTrackId && isPlaying,
                            lyricsBadge = if (track.mediaType == MediaType.AUDIO) {
                                textTrackFormats[track.id]?.name
                            } else "VIDEO",
                            onClick = { onPlayTrack(track) },
                            onToggleFavorite = { onToggleFavorite(track) },
                            onMoreClick = { onTrackMenu(track) }
                        )
                    }
                }
            }
        }
    }
}
