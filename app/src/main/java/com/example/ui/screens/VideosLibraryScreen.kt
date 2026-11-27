package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.db.MediaItemEntity
import com.example.data.model.MediaType
import com.example.data.model.TextTrackFormat
import com.example.ui.components.MediaArtwork
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioPillBadge
import com.example.ui.components.formatDuration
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
import com.example.ui.viewmodel.VideoFilter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VideosLibraryScreen(
    videos: List<MediaItemEntity>,
    textTrackFormats: Map<Long, TextTrackFormat>,
    searchQuery: String,
    selectedFilter: VideoFilter,
    onSearchChange: (String) -> Unit,
    onFilterChange: (VideoFilter) -> Unit,
    onPlayVideo: (MediaItemEntity) -> Unit,
    onVideoMenu: (MediaItemEntity) -> Unit,
    onOpenImport: () -> Unit,
    bottomPadding: Dp,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val columns = when {
            maxWidth >= 900.dp -> 3
            maxWidth >= 600.dp -> 2
            else -> 1
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier
                .widthIn(max = 1040.dp)
                .fillMaxSize()
                .testTag("videos_library_grid"),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 12.dp,
                bottom = bottomPadding + 24.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(span = { GridItemSpan(columns) }, key = "videos_header") {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column {
                            Text(
                                text = "Videos",
                                style = MaterialTheme.typography.headlineMedium,
                                color = StudioWhite
                            )
                            Text(
                                text = "${videos.size} clips • SRT & WebVTT captions supported",
                                style = MaterialTheme.typography.bodySmall,
                                color = ZincMuted
                            )
                        }

                        Button(
                            onClick = onOpenImport,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StudioIndigo,
                                contentColor = StudioWhite
                            ),
                            modifier = Modifier.testTag("video_import_button")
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

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("video_search_input"),
                        placeholder = { Text("Search videos…", color = ZincSubtle) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = ZincMuted)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = ZincMuted)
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
                        VideoFilter.entries.forEach { filter ->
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
                                )
                            )
                        }
                    }
                }
            }

            if (videos.isEmpty()) {
                item(span = { GridItemSpan(columns) }, key = "videos_empty") {
                    StudioCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VideoLibrary,
                                contentDescription = null,
                                tint = IndigoGlow,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "No videos found",
                                style = MaterialTheme.typography.titleLarge,
                                color = StudioWhite
                            )
                            Text(
                                text = "Import local video files or folders with matching .srt or .vtt caption files.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ZincMuted
                            )
                            Button(
                                onClick = onOpenImport,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = StudioIndigo)
                            ) {
                                Text("Import Local Videos")
                            }
                        }
                    }
                }
            } else {
                items(videos, key = { it.id }) { video ->
                    val captionFormat = textTrackFormats[video.id]
                    VideoCard(
                        video = video,
                        captionFormat = captionFormat,
                        onClick = { onPlayVideo(video) },
                        onMoreClick = { onVideoMenu(video) }
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoCard(
    video: MediaItemEntity,
    captionFormat: TextTrackFormat?,
    onClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    StudioCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("video_card_${video.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            ) {
                MediaArtwork(
                    artworkUri = video.artworkUri,
                    title = video.title,
                    mediaType = MediaType.VIDEO,
                    modifier = Modifier.fillMaxSize()
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, ObsidianVoid.copy(alpha = 0.72f))
                            )
                        )
                )

                // Center Play Emblem
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ObsidianVoid.copy(alpha = 0.72f))
                        .border(1.dp, StudioIndigo.copy(alpha = 0.8f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play video",
                        tint = StudioWhite,
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Bottom-left caption badge + bottom-right duration pill
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (captionFormat != null) {
                        StudioPillBadge(text = "CC ${captionFormat.name}", highlighted = true)
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(ObsidianVoid.copy(alpha = 0.82f))
                            .border(1.dp, HairlineBorder, RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = formatDuration(video.durationMs),
                            style = MonoTimeStyle,
                            color = StudioWhite
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = StudioWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = video.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = ZincMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onMoreClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("video_menu_${video.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Video options",
                        tint = ZincMuted
                    )
                }
            }
        }
    }
}
