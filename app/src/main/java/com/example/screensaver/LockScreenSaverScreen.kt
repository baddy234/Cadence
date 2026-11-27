package com.example.screensaver

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PlayerSettings
import com.example.playback.PlaybackSnapshot
import com.example.ui.components.MediaArtwork
import com.example.ui.components.StudioPillBadge
import com.example.ui.components.formatDuration
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IndigoGlow
import com.example.ui.theme.MonoTimeStyle
import com.example.ui.theme.OledBlack
import com.example.ui.theme.StudioCarbon
import com.example.ui.theme.StudioIndigo
import com.example.ui.theme.StudioWhite
import com.example.ui.theme.ZincMuted
import com.example.ui.theme.ZincSubtle
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LockScreenSaverScreen(
    snapshot: PlaybackSnapshot,
    settings: PlayerSettings,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onDismiss: () -> Unit
) {
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var burnInStep by remember { mutableIntStateOf(0) }

    // Clock update every 5s + subtle OLED burn-in pixel shift every 45s
    LaunchedEffect(Unit) {
        var ticks = 0
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(5000L)
            ticks++
            if (ticks % 9 == 0) {
                burnInStep = (burnInStep + 1) % 5
            }
        }
    }

    val driftOffsets = remember {
        listOf(0.dp to 0.dp, 6.dp to (-5).dp, (-6).dp to 4.dp, 4.dp to 6.dp, (-5).dp to (-4).dp)
    }
    val targetOffset = driftOffsets[burnInStep]
    val driftX by animateDpAsState(targetValue = targetOffset.first, animationSpec = tween(1800), label = "driftX")
    val driftY by animateDpAsState(targetValue = targetOffset.second, animationSpec = tween(1800), label = "driftY")

    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateFormatter = remember { SimpleDateFormat("EEE, MMM d", Locale.getDefault()) }

    val timeStr = remember(nowMillis / 5_000L) {
        timeFormatter.format(Date(nowMillis))
    }
    val dateStr = remember(nowMillis / 60_000L) {
        dateFormatter.format(Date(nowMillis)).uppercase(Locale.getDefault())
    }

    val progress = if (snapshot.durationMs > 0L) {
        (snapshot.positionMs.toFloat() / snapshot.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
            .pointerInput(Unit) {
                var cumulativeDrag = 0f
                detectVerticalDragGestures(
                    onDragStart = { cumulativeDrag = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        cumulativeDrag += dragAmount
                        if (cumulativeDrag < -110f) {
                            onDismiss()
                        }
                    }
                )
            }
            .systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp)
            .testTag("lock_screen_saver_root")
    ) {
        // Subtle radial indigo studio aura behind artwork
        Box(
            modifier = Modifier
                .size(340.dp)
                .align(Alignment.Center)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            StudioIndigo.copy(alpha = if (snapshot.isPlaying) 0.16f else 0.07f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )

        // Top dismiss pill
        IconButton(
            onClick = onDismiss,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(48.dp)
                .clip(CircleShape)
                .background(StudioCarbon.copy(alpha = 0.65f))
                .border(1.dp, HairlineBorder, CircleShape)
                .testTag("screensaver_close_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Exit screen saver",
                tint = ZincMuted
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .offset(x = driftX, y = driftY),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Digital OLED Clock
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = timeStr,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 62.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = StudioWhite.copy(alpha = 0.94f)
                )
                Text(
                    text = dateStr,
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.sp),
                    color = ZincSubtle
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Track Artwork
            MediaArtwork(
                artworkUri = snapshot.currentTrack?.artworkUri,
                title = snapshot.currentTrack?.title ?: "Cadence",
                modifier = Modifier
                    .size(168.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.dp, HairlineBorder.copy(alpha = 0.9f), RoundedCornerShape(20.dp))
            )

            // Track Metadata
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = snapshot.currentTrack?.title ?: "No Track Playing",
                    style = MaterialTheme.typography.headlineSmall,
                    color = StudioWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = snapshot.currentTrack?.artist ?: "Start playback in Cadence",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ZincMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }

            // Live Synced Lyric Line (OLED Highlight)
            if (settings.ambientShowLyrics) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = snapshot.activeLyricLine,
                        transitionSpec = {
                            fadeIn(tween(260)) togetherWith fadeOut(tween(220))
                        },
                        label = "ambientLyric"
                    ) { line ->
                        if (!line.isNullOrBlank()) {
                            Text(
                                text = line,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                    lineHeight = 22.sp
                                ),
                                color = IndigoGlow,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                        }
                    }
                }
            }

            // Active DJ Telemetry Pills (Wrap cleanly if multiple)
            if (settings.dj.hasActiveModulation || snapshot.isCrossfading) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (snapshot.isCrossfading) {
                        StudioPillBadge(
                            text = "CROSSFADING ${(snapshot.crossfadeProgress * 100).toInt()}%",
                            highlighted = true
                        )
                    } else if (settings.dj.crossfadeDurationSec > 0) {
                        StudioPillBadge(text = "CF ${settings.dj.crossfadeDurationSec}s")
                    }
                    if (kotlin.math.abs(settings.dj.playbackSpeed - 1f) > 0.01f) {
                        StudioPillBadge(text = String.format(Locale.US, "%.2fx", settings.dj.playbackSpeed))
                    }
                    if (kotlin.math.abs(settings.dj.pitchSemitones) > 0.05f && !settings.dj.vinylLinkEnabled) {
                        val sign = if (settings.dj.pitchSemitones > 0) "+" else ""
                        StudioPillBadge(text = "$sign${settings.dj.pitchSemitones.toInt()}st")
                    }
                    if (settings.dj.fxEnabled && kotlin.math.abs(settings.dj.djFilterSweep) > 0.03f) {
                        val mode = if (settings.dj.djFilterSweep < 0) "LPF" else "HPF"
                        StudioPillBadge(text = "$mode ACTIVE", highlighted = true)
                    }
                }
            }

            // Hairline Progress + Tabular Timecodes
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(CircleShape),
                    color = StudioIndigo,
                    trackColor = HairlineBorder
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatDuration(snapshot.positionMs),
                        style = MonoTimeStyle,
                        color = ZincSubtle
                    )
                    Text(
                        text = formatDuration(snapshot.durationMs),
                        style = MonoTimeStyle,
                        color = ZincSubtle
                    )
                }
            }

            // Minimal Tactile Controls (all >= 48dp)
            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onPrevious,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(StudioCarbon.copy(alpha = 0.7f))
                        .border(1.dp, HairlineBorder, CircleShape)
                        .testTag("screensaver_prev_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous track",
                        tint = StudioWhite,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Surface(
                    onClick = onTogglePlayPause,
                    shape = CircleShape,
                    color = StudioIndigo,
                    modifier = Modifier
                        .size(64.dp)
                        .testTag("screensaver_play_pause_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (snapshot.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play or pause",
                            tint = StudioWhite,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onNext,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(StudioCarbon.copy(alpha = 0.7f))
                        .border(1.dp, HairlineBorder, CircleShape)
                        .testTag("screensaver_next_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next track",
                        tint = StudioWhite,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }

        // Swipe up hint at bottom
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowUp,
                contentDescription = null,
                tint = ZincSubtle,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "SWIPE UP TO DISMISS",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                color = ZincSubtle
            )
        }
    }
}
