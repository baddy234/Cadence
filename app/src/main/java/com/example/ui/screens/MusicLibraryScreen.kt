package com.example.ui.screens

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.MediaItemEntity
import com.example.data.model.TextTrackFormat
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
import com.example.ui.theme.StudioIndigo
import com.example.ui.theme.StudioWhite
import com.example.ui.theme.ZincMuted
import com.example.ui.theme.ZincSubtle
import com.example.ui.viewmodel.MusicFilter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MusicLibraryScreen(
    tracks: List<MediaItemEntity>,
    textTrackFormats: Map<Long, TextTrackFormat>,
    activeTrackId: Long?,
    isPlaying: Boolean,
    searchQuery: String,
    selectedFilter: MusicFilter,
    onSearchChange: (String) -> Unit,
    onFilterChange: (MusicFilter) -> Unit,
    onPlayTrack: (MediaItemEntity) -> Unit,
    onShuffleAll: () -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onTrackMenu: (MediaItemEntity) -> Unit,
    onOpenImport: () -> Unit,
    bottomPadding: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 860.dp)
                .fillMaxSize()
                .testTag("music_library_list"),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 12.dp,
                bottom = bottomPadding + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column {
                            Text(
                                text = "Music Library",
                                style = MaterialTheme.typography.headlineMedium,
                                color = StudioWhite
                            )
                            Text(
                                text = "${tracks.size} studio & local tracks",
                                style = MaterialTheme.typography.bodySmall,
                                color = ZincMuted
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onShuffleAll,
                                enabled = tracks.isNotEmpty(),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, HairlineBorder),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioWhite),
                                modifier = Modifier.testTag("shuffle_all_music_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shuffle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Shuffle")
                            }

                            Button(
                                onClick = onOpenImport,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = StudioIndigo,
                                    contentColor = StudioWhite
                                ),
                                modifier = Modifier.testTag("music_import_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Import")
                            }
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("music_search_input"),
                        placeholder = {
                            Text(
                                text = "Search tracks, artists, or albums…",
                                color = ZincSubtle
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = ZincMuted
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear search",
                                        tint = ZincMuted
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = StudioIndigo,
                            unfocusedBorderColor = HairlineBorder,
                            focusedContainerColor = StudioCarbon,
                            unfocusedContainerColor = StudioCarbon,
                            focusedTextColor = StudioWhite,
                            unfocusedTextColor = StudioWhite,
                            cursorColor = StudioIndigo
                        )
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MusicFilter.entries.forEach { filter ->
                            val selected = selectedFilter == filter
                            FilterChip(
                                selected = selected,
                                onClick = { onFilterChange(filter) },
                                label = { Text(filter.label) },
                                shape = RoundedCornerShape(8.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = StudioCarbon,
                                    labelColor = ZincMuted,
                                    selectedContainerColor = IndigoContainer,
                                    selectedLabelColor = IndigoSoft
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = HairlineBorder,
                                    selectedBorderColor = StudioIndigo.copy(alpha = 0.7f)
                                ),
                                modifier = Modifier.testTag("music_filter_${filter.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            if (tracks.isEmpty()) {
                item(key = "empty") {
                    StudioCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LibraryMusic,
                                contentDescription = null,
                                tint = IndigoGlow,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "No matching tracks",
                                style = MaterialTheme.typography.titleLarge,
                                color = StudioWhite
                            )
                            Text(
                                text = "Import local audio files or a music folder to auto-match synced LRC lyrics.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ZincMuted
                            )
                            Button(
                                onClick = onOpenImport,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = StudioIndigo)
                            ) {
                                Text("Import Local Audio")
                            }
                        }
                    }
                }
            } else {
                items(tracks, key = { it.id }) { track ->
                    val isCurrent = track.id == activeTrackId
                    val textFormat = textTrackFormats[track.id]
                    AudioTrackCard(
                        track = track,
                        isCurrent = isCurrent,
                        isPlaying = isCurrent && isPlaying,
                        lyricsBadge = textFormat?.name,
                        onClick = { onPlayTrack(track) },
                        onToggleFavorite = { onToggleFavorite(track) },
                        onMoreClick = { onTrackMenu(track) }
                    )
                }
            }
        }
    }
}

@Composable
fun AudioTrackCard(
    track: MediaItemEntity,
    isCurrent: Boolean,
    isPlaying: Boolean,
    lyricsBadge: String?,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoreClick: () -> Unit
) {
    StudioCard(
        elevated = isCurrent,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isCurrent) {
                    Modifier.border(1.dp, StudioIndigo.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                } else Modifier
            )
            .testTag("audio_track_card_${track.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                MediaArtwork(
                    artworkUri = track.artworkUri,
                    title = track.title,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, HairlineBorder, RoundedCornerShape(10.dp))
                )
                if (isCurrent) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioIndigo.copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = if (isPlaying) "Playing" else "Selected",
                            tint = StudioWhite,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    color = if (isCurrent) IndigoSoft else StudioWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = ZincMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatDuration(track.durationMs),
                        style = MonoTimeStyle,
                        color = ZincSubtle
                    )
                    if (lyricsBadge != null) {
                        StudioPillBadge(
                            text = if (lyricsBadge == "LRC") "LRC SYNC" else "LYRICS",
                            highlighted = lyricsBadge == "LRC"
                        )
                    }
                    if (track.isSample) {
                        StudioPillBadge(text = "STUDIO")
                    }
                }
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("favorite_track_${track.id}")
            ) {
                Icon(
                    imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (track.isFavorite) "Remove from favorites" else "Add to favorites",
                    tint = if (track.isFavorite) IndigoGlow else ZincSubtle,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = onMoreClick,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("track_menu_${track.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Track options",
                    tint = ZincMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
