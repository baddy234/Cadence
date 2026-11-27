package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ClosedCaptionOff
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.model.CaptionBackdropStyle
import com.example.data.model.PlayerSettings
import com.example.parser.SubtitleParser
import com.example.playback.PlaybackSnapshot
import com.example.ui.components.StudioPillBadge
import com.example.ui.components.formatDuration
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IndigoContainer
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.MonoTimeStyle
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OledBlack
import com.example.ui.theme.StudioCarbon
import com.example.ui.theme.StudioIndigo
import com.example.ui.theme.StudioWhite
import com.example.ui.theme.ZincMuted
import com.example.ui.viewmodel.ActiveTextState
import kotlinx.coroutines.delay
import java.util.Locale

@androidx.annotation.OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
fun VideoPlayerScreen(
    player: Player?,
    snapshot: PlaybackSnapshot,
    settings: PlayerSettings,
    textState: ActiveTextState,
    onClose: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onCycleSpeed: () -> Unit,
    onOpenCaptionsSheet: () -> Unit
) {
    BackHandler(onBack = onClose)

    var controlsVisible by remember { mutableStateOf(true) }
    var isDraggingSlider by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(controlsVisible, snapshot.isPlaying, isDraggingSlider) {
        if (controlsVisible && snapshot.isPlaying && !isDraggingSlider) {
            delay(3600L)
            controlsVisible = false
        }
    }

    val offsetMs = textState.entity?.offsetMs ?: 0L
    val activeCues = remember(textState.parsedCues, snapshot.positionMs, offsetMs, settings.captionsEnabled) {
        if (!settings.captionsEnabled) emptyList()
        else SubtitleParser.findActiveCues(textState.parsedCues, snapshot.positionMs, offsetMs)
    }

    val liveFraction = if (snapshot.durationMs > 0L) {
        (snapshot.positionMs.toFloat() / snapshot.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val sliderValue = if (isDraggingSlider) dragFraction else liveFraction
    val displayedPos = if (isDraggingSlider) (dragFraction * snapshot.durationMs).toLong() else snapshot.positionMs

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { controlsVisible = !controlsVisible }
            .testTag("video_player_screen")
    ) {
        // Media3 Video Surface
        var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }
        DisposableEffect(Unit) {
            onDispose {
                playerViewRef?.player = null
                playerViewRef = null
            }
        }
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    this.player = player
                    playerViewRef = this
                }
            },
            update = { view ->
                playerViewRef = view
                if (view.player != player) {
                    view.player = player
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Live SRT / WebVTT Styled Caption Overlay
        if (activeCues.isNotEmpty()) {
            val captionText = activeCues.joinToString("\n") { it.text }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .systemBarsPadding()
                    .padding(
                        start = 20.dp,
                        end = 20.dp,
                        bottom = if (controlsVisible) 128.dp else 36.dp
                    )
                    .widthIn(max = 680.dp)
                    .testTag("video_caption_overlay"),
                contentAlignment = Alignment.Center
            ) {
                CaptionOverlayText(
                    text = captionText,
                    fontSizeSp = settings.captionSize.fontSizeSp,
                    backdropStyle = settings.captionBackdrop
                )
            }
        }

        // Studio HUD Overlay Controls
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianVoid.copy(alpha = 0.78f),
                                Color.Transparent,
                                Color.Transparent,
                                ObsidianVoid.copy(alpha = 0.88f)
                            )
                        )
                    )
                    .systemBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("video_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Exit video",
                            tint = StudioWhite
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = snapshot.currentTrack?.title ?: "Video",
                            style = MaterialTheme.typography.titleLarge,
                            color = StudioWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (textState.entity != null) {
                            Text(
                                text = "${textState.entity.format.name} Captions • ${if (settings.captionsEnabled) "On" else "Off"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = IndigoSoft
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            onClick = onCycleSpeed,
                            shape = RoundedCornerShape(8.dp),
                            color = StudioCarbon.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.testTag("video_speed_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Speed, contentDescription = null, tint = ZincMuted, modifier = Modifier.size(16.dp))
                                Text(
                                    text = String.format(Locale.US, "%.2gx", settings.dj.playbackSpeed),
                                    style = MonoTimeStyle,
                                    color = StudioWhite
                                )
                            }
                        }

                        Surface(
                            onClick = onOpenCaptionsSheet,
                            shape = RoundedCornerShape(8.dp),
                            color = if (settings.captionsEnabled && textState.parsedCues.isNotEmpty()) {
                                IndigoContainer
                            } else StudioCarbon.copy(alpha = 0.85f),
                            border = BorderStroke(
                                1.dp,
                                if (settings.captionsEnabled) StudioIndigo.copy(alpha = 0.7f) else HairlineBorder
                            ),
                            modifier = Modifier.testTag("video_cc_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (settings.captionsEnabled) {
                                        Icons.Rounded.ClosedCaption
                                    } else Icons.Rounded.ClosedCaptionOff,
                                    contentDescription = "Caption settings",
                                    tint = if (settings.captionsEnabled) IndigoSoft else ZincMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "CC",
                                    style = MonoTimeStyle,
                                    color = StudioWhite
                                )
                            }
                        }
                    }
                }

                // Center Play/Seek Controls
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onSeek((snapshot.positionMs - 10_000L).coerceAtLeast(0L)) },
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(ObsidianVoid.copy(alpha = 0.65f))
                            .border(1.dp, HairlineBorder, CircleShape)
                            .testTag("video_rewind_10_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Replay10,
                            contentDescription = "Rewind 10 seconds",
                            tint = StudioWhite,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Surface(
                        onClick = onTogglePlayPause,
                        shape = CircleShape,
                        color = StudioIndigo,
                        modifier = Modifier
                            .size(66.dp)
                            .testTag("video_play_pause_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (snapshot.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "Play or pause video",
                                tint = StudioWhite,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            onSeek((snapshot.positionMs + 10_000L).coerceAtMost(snapshot.durationMs.coerceAtLeast(0L)))
                        },
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(ObsidianVoid.copy(alpha = 0.65f))
                            .border(1.dp, HairlineBorder, CircleShape)
                            .testTag("video_forward_10_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Forward10,
                            contentDescription = "Forward 10 seconds",
                            tint = StudioWhite,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                // Bottom Timeline
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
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
                            .testTag("video_scrubber_slider")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = formatDuration(displayedPos), style = MonoTimeStyle, color = StudioWhite)
                        if (textState.entity != null && offsetMs != 0L) {
                            val sign = if (offsetMs > 0) "+" else ""
                            StudioPillBadge(text = "CC ${sign}${offsetMs}ms")
                        }
                        Text(text = formatDuration(snapshot.durationMs), style = MonoTimeStyle, color = ZincMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun CaptionOverlayText(
    text: String,
    fontSizeSp: Float,
    backdropStyle: CaptionBackdropStyle
) {
    when (backdropStyle) {
        CaptionBackdropStyle.OBSIDIAN_PILL -> {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(ObsidianVoid.copy(alpha = 0.80f))
                    .border(1.dp, HairlineBorder.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * 1.35f).sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = StudioWhite,
                    textAlign = TextAlign.Center
                )
            }
        }
        CaptionBackdropStyle.HIGH_CONTRAST -> {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(OledBlack)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * 1.35f).sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color(0xFFFEF08A),
                    textAlign = TextAlign.Center
                )
            }
        }
        CaptionBackdropStyle.SUBTLE_SHADOW -> {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = fontSizeSp.sp,
                    lineHeight = (fontSizeSp * 1.35f).sp,
                    fontWeight = FontWeight.SemiBold,
                    shadow = Shadow(
                        color = OledBlack,
                        offset = Offset(2f, 2f),
                        blurRadius = 8f
                    )
                ),
                color = StudioWhite,
                textAlign = TextAlign.Center
            )
        }
    }
}
