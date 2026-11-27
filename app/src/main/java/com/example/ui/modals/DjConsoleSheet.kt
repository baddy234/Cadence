package com.example.ui.modals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.DjAudioSettings
import com.example.data.model.EqPreset
import com.example.data.model.ReverbOption
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioPillBadge
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.IndigoContainer
import com.example.ui.theme.IndigoGlow
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.MonoTimeStyle
import com.example.ui.theme.StudioCarbon
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioIndigo
import com.example.ui.theme.StudioWhite
import com.example.ui.theme.ZincMuted
import com.example.ui.theme.ZincSubtle
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DjConsoleSheet(
    dj: DjAudioSettings,
    isCrossfading: Boolean,
    crossfadeProgress: Float,
    onDismiss: () -> Unit,
    onUpdateDj: ((DjAudioSettings) -> DjAudioSettings) -> Unit,
    onApplyEqPreset: (EqPreset) -> Unit,
    onUpdateEqBand: (Int, Int) -> Unit,
    onUpdateReverb: (ReverbOption) -> Unit,
    onCrossfadeNow: () -> Unit,
    onResetDeck: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Mix, 1 = Pitch, 2 = FX & EQ

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StudioCarbon,
        contentColor = StudioWhite,
        modifier = Modifier.testTag("dj_console_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column {
                    Text(
                        text = "DJ Studio Console",
                        style = MaterialTheme.typography.headlineSmall,
                        color = StudioWhite
                    )
                    Text(
                        text = "Dual-deck crossfade, pitch & real-time DSP",
                        style = MaterialTheme.typography.bodySmall,
                        color = ZincMuted
                    )
                }

                OutlinedButton(
                    onClick = onResetDeck,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ZincMuted),
                    modifier = Modifier.testTag("dj_reset_button")
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset")
                }
            }

            // Segmented Tabs (Mix | Pitch | FX & EQ)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ElevatedSurface)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(10.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Mix & Fade", "Pitch & Speed", "FX & EQ").forEachIndexed { idx, label ->
                    val selected = selectedTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) StudioIndigo else Color.Transparent)
                            .clickable { selectedTab = idx }
                            .padding(vertical = 10.dp)
                            .testTag("dj_tab_$idx"),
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

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (selectedTab) {
                    0 -> DjMixTab(
                        dj = dj,
                        isCrossfading = isCrossfading,
                        crossfadeProgress = crossfadeProgress,
                        onUpdateDj = onUpdateDj,
                        onCrossfadeNow = onCrossfadeNow
                    )
                    1 -> DjPitchTab(
                        dj = dj,
                        onUpdateDj = onUpdateDj
                    )
                    else -> DjFxEqTab(
                        dj = dj,
                        onUpdateDj = onUpdateDj,
                        onApplyEqPreset = onApplyEqPreset,
                        onUpdateEqBand = onUpdateEqBand,
                        onUpdateReverb = onUpdateReverb
                    )
                }
            }
        }
    }
}

@Composable
private fun DjMixTab(
    dj: DjAudioSettings,
    isCrossfading: Boolean,
    crossfadeProgress: Float,
    onUpdateDj: ((DjAudioSettings) -> DjAudioSettings) -> Unit,
    onCrossfadeNow: () -> Unit
) {
    StudioCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Dual-Deck Crossfade", style = MaterialTheme.typography.titleMedium, color = StudioWhite)
                    Text("Equal-power overlap into next track", style = MaterialTheme.typography.bodySmall, color = ZincMuted)
                }
                StudioPillBadge(
                    text = if (dj.crossfadeDurationSec == 0) "OFF" else "${dj.crossfadeDurationSec}s",
                    highlighted = dj.crossfadeDurationSec > 0
                )
            }

            // Equal-power crossfade curve Canvas visualization
            CrossfadeCurvePreview(
                enabled = dj.crossfadeDurationSec > 0,
                isCrossfading = isCrossfading,
                progress = crossfadeProgress,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
            )

            Slider(
                value = dj.crossfadeDurationSec.toFloat(),
                onValueChange = { value ->
                    onUpdateDj { it.copy(crossfadeDurationSec = value.roundToInt()) }
                },
                valueRange = 0f..12f,
                steps = 11,
                colors = SliderDefaults.colors(
                    thumbColor = StudioWhite,
                    activeTrackColor = StudioIndigo,
                    inactiveTrackColor = HairlineBorder
                ),
                modifier = Modifier.testTag("dj_crossfade_slider")
            )

            Button(
                onClick = onCrossfadeNow,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dj_crossfade_now_sheet_button"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = StudioIndigo)
            ) {
                Icon(Icons.Rounded.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isCrossfading) "Crossfading Live…" else "Crossfade Into Next Track Now")
            }
        }
    }

    StudioCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Fade In / Fade Out Envelopes", style = MaterialTheme.typography.titleMedium, color = StudioWhite)

            LabeledMonoSlider(
                label = "Fade In on Play",
                valueText = String.format(Locale.US, "%.1fs", dj.fadeInDurationMs / 1000f),
                value = dj.fadeInDurationMs.toFloat(),
                range = 0f..5000f,
                onValueChange = { ms ->
                    val snapped = ((ms / 100f).roundToInt() * 100)
                    onUpdateDj { it.copy(fadeInDurationMs = snapped) }
                },
                testTag = "dj_fade_in_slider"
            )

            LabeledMonoSlider(
                label = "Fade Out on Pause",
                valueText = String.format(Locale.US, "%.1fs", dj.fadeOutDurationMs / 1000f),
                value = dj.fadeOutDurationMs.toFloat(),
                range = 0f..5000f,
                onValueChange = { ms ->
                    val snapped = ((ms / 100f).roundToInt() * 100)
                    onUpdateDj { it.copy(fadeOutDurationMs = snapped) }
                },
                testTag = "dj_fade_out_slider"
            )
        }
    }
}

@Composable
private fun CrossfadeCurvePreview(
    enabled: Boolean,
    isCrossfading: Boolean,
    progress: Float,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(StudioCarbon)
            .border(1.dp, HairlineBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        val w = size.width
        val h = size.height
        val outgoingPath = Path()
        val incomingPath = Path()
        val steps = 36

        for (i in 0..steps) {
            val t = i.toFloat() / steps.toFloat()
            val x = w * t
            val outY = h * (1f - cos(t * PI * 0.5).toFloat())
            val inY = h * (1f - sin(t * PI * 0.5).toFloat())
            if (i == 0) {
                outgoingPath.moveTo(x, outY)
                incomingPath.moveTo(x, inY)
            } else {
                outgoingPath.lineTo(x, outY)
                incomingPath.lineTo(x, inY)
            }
        }

        drawPath(
            path = outgoingPath,
            color = if (enabled) ZincMuted.copy(alpha = 0.7f) else ZincSubtle.copy(alpha = 0.3f),
            style = Stroke(width = 3f, cap = StrokeCap.Round)
        )
        drawPath(
            path = incomingPath,
            color = if (enabled) StudioIndigo else ZincSubtle.copy(alpha = 0.3f),
            style = Stroke(width = 3.5f, cap = StrokeCap.Round)
        )

        if (isCrossfading) {
            val px = w * progress.coerceIn(0f, 1f)
            drawLine(
                color = StudioEmerald,
                start = Offset(px, 0f),
                end = Offset(px, h),
                strokeWidth = 3f
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DjPitchTab(
    dj: DjAudioSettings,
    onUpdateDj: ((DjAudioSettings) -> DjAudioSettings) -> Unit
) {
    StudioCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LabeledMonoSlider(
                label = "Tempo / Playback Speed",
                valueText = String.format(Locale.US, "%.2fx", dj.playbackSpeed),
                value = dj.playbackSpeed,
                range = 0.5f..2.0f,
                onValueChange = { speed ->
                    val snapped = (speed * 20f).roundToInt() / 20f
                    onUpdateDj { it.copy(playbackSpeed = snapped) }
                },
                testTag = "dj_speed_slider"
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(0.75f, 0.9f, 1.0f, 1.15f, 1.25f, 1.5f).forEach { speed ->
                    val selected = abs(dj.playbackSpeed - speed) < 0.02f
                    FilterChip(
                        selected = selected,
                        onClick = { onUpdateDj { it.copy(playbackSpeed = speed) } },
                        label = { Text(String.format(Locale.US, "%.2gx", speed)) },
                        shape = RoundedCornerShape(8.dp),
                        colors = studioChipColors()
                    )
                }
            }
        }
    }

    StudioCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Vinyl Link Mode", style = MaterialTheme.typography.titleMedium, color = StudioWhite)
                    Text(
                        text = "Couple pitch directly to tempo like a turntable",
                        style = MaterialTheme.typography.bodySmall,
                        color = ZincMuted
                    )
                }
                Switch(
                    checked = dj.vinylLinkEnabled,
                    onCheckedChange = { enabled -> onUpdateDj { it.copy(vinylLinkEnabled = enabled) } },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = StudioWhite,
                        checkedTrackColor = StudioIndigo
                    ),
                    modifier = Modifier.testTag("dj_vinyl_link_switch")
                )
            }

            val semitoneLabel = if (dj.vinylLinkEnabled) {
                String.format(Locale.US, "Linked (%.2fx)", dj.playbackSpeed)
            } else {
                val sign = if (dj.pitchSemitones > 0f) "+" else ""
                String.format(Locale.US, "%s%.1f st", sign, dj.pitchSemitones)
            }

            LabeledMonoSlider(
                label = "Key / Pitch Shift",
                valueText = semitoneLabel,
                value = dj.pitchSemitones,
                range = -12f..12f,
                enabled = !dj.vinylLinkEnabled,
                onValueChange = { st ->
                    val snapped = (st * 2f).roundToInt() / 2f
                    onUpdateDj { it.copy(pitchSemitones = snapped) }
                },
                testTag = "dj_pitch_slider"
            )

            if (!dj.vinylLinkEnabled) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(-4f, -2f, 0f, 2f, 4f).forEach { st ->
                        val selected = abs(dj.pitchSemitones - st) < 0.2f
                        val label = if (st > 0) "+${st.toInt()}st" else "${st.toInt()}st"
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateDj { it.copy(pitchSemitones = st) } },
                            label = { Text(label) },
                            shape = RoundedCornerShape(8.dp),
                            colors = studioChipColors()
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DjFxEqTab(
    dj: DjAudioSettings,
    onUpdateDj: ((DjAudioSettings) -> DjAudioSettings) -> Unit,
    onApplyEqPreset: (EqPreset) -> Unit,
    onUpdateEqBand: (Int, Int) -> Unit,
    onUpdateReverb: (ReverbOption) -> Unit
) {
    // Master FX Switch
    StudioCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Real-Time Audio FX Rack", style = MaterialTheme.typography.titleMedium, color = StudioWhite)
                Text(
                    text = if (dj.fxEnabled) "Filter, EQ, Bass & Reverb active" else "Bypassed (clean signal)",
                    style = MaterialTheme.typography.bodySmall,
                    color = ZincMuted
                )
            }
            Switch(
                checked = dj.fxEnabled,
                onCheckedChange = { enabled -> onUpdateDj { it.copy(fxEnabled = enabled) } },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = StudioWhite,
                    checkedTrackColor = StudioIndigo
                ),
                modifier = Modifier.testTag("dj_master_fx_switch")
            )
        }
    }

    // One-Knob DJ Sweep Filter (LPF <-> Bypass <-> HPF)
    StudioCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val filterBadge = when {
                !dj.fxEnabled || abs(dj.djFilterSweep) <= 0.03f -> "BYPASS"
                dj.djFilterSweep < 0f -> "LPF ${(abs(dj.djFilterSweep) * 100).toInt()}%"
                else -> "HPF ${(dj.djFilterSweep * 100).toInt()}%"
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("DJ Sweep Filter", style = MaterialTheme.typography.titleMedium, color = StudioWhite)
                    Text("Low-pass left • High-pass right", style = MaterialTheme.typography.bodySmall, color = ZincMuted)
                }
                StudioPillBadge(
                    text = filterBadge,
                    highlighted = dj.fxEnabled && abs(dj.djFilterSweep) > 0.03f
                )
            }

            Slider(
                value = dj.djFilterSweep,
                onValueChange = { sweep ->
                    val snapped = if (abs(sweep) < 0.05f) 0f else sweep
                    onUpdateDj { it.copy(djFilterSweep = snapped, fxEnabled = true) }
                },
                valueRange = -1f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = StudioWhite,
                    activeTrackColor = IndigoGlow,
                    inactiveTrackColor = HairlineBorder
                ),
                modifier = Modifier.testTag("dj_filter_sweep_slider")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("DEEP LPF", style = MaterialTheme.typography.labelSmall, color = ZincSubtle)
                Text(
                    text = "Center Bypass",
                    style = MaterialTheme.typography.labelMedium,
                    color = IndigoGlow,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onUpdateDj { it.copy(djFilterSweep = 0f) } }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
                Text("AIR HPF", style = MaterialTheme.typography.labelSmall, color = ZincSubtle)
            }
        }
    }

    // 5-Band Equalizer + Genre Presets
    StudioCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("5-Band Equalizer", style = MaterialTheme.typography.titleMedium, color = StudioWhite)

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EqPreset.entries.filter { it != EqPreset.CUSTOM }.forEach { preset ->
                    val selected = dj.eqPreset == preset
                    FilterChip(
                        selected = selected,
                        onClick = { onApplyEqPreset(preset) },
                        label = { Text(preset.label) },
                        shape = RoundedCornerShape(8.dp),
                        colors = studioChipColors()
                    )
                }
            }

            val bandLabels = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")
            bandLabels.forEachIndexed { idx, freqLabel ->
                val levelMb = dj.eqBandLevels.getOrElse(idx) { 0 }
                val dbText = String.format(Locale.US, "%+.1f dB", levelMb / 100f)
                LabeledMonoSlider(
                    label = freqLabel,
                    valueText = dbText,
                    value = levelMb.toFloat(),
                    range = -1200f..1200f,
                    enabled = dj.fxEnabled,
                    onValueChange = { v -> onUpdateEqBand(idx, (v / 50f).roundToInt() * 50) },
                    testTag = "dj_eq_band_$idx"
                )
            }
        }
    }

    // Bass Boost, Stereo Virtualizer & Studio Reverb
    StudioCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Space & Dynamics", style = MaterialTheme.typography.titleMedium, color = StudioWhite)

            LabeledMonoSlider(
                label = "Bass Boost",
                valueText = "${dj.bassBoostStrength / 10}%",
                value = dj.bassBoostStrength.toFloat(),
                range = 0f..1000f,
                enabled = dj.fxEnabled,
                onValueChange = { v ->
                    onUpdateDj { it.copy(bassBoostStrength = (v / 50f).roundToInt() * 50, fxEnabled = true) }
                },
                testTag = "dj_bass_boost_slider"
            )

            LabeledMonoSlider(
                label = "3D Stereo Virtualizer",
                valueText = "${dj.virtualizerStrength / 10}%",
                value = dj.virtualizerStrength.toFloat(),
                range = 0f..1000f,
                enabled = dj.fxEnabled,
                onValueChange = { v ->
                    onUpdateDj { it.copy(virtualizerStrength = (v / 50f).roundToInt() * 50, fxEnabled = true) }
                },
                testTag = "dj_virtualizer_slider"
            )

            Text("Studio Reverb", style = MaterialTheme.typography.titleSmall, color = ZincMuted)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReverbOption.entries.forEach { option ->
                    val selected = dj.reverbOption == option
                    FilterChip(
                        selected = selected,
                        onClick = { onUpdateReverb(option) },
                        label = { Text(option.label) },
                        shape = RoundedCornerShape(8.dp),
                        colors = studioChipColors()
                    )
                }
            }
        }
    }
}

@Composable
private fun LabeledMonoSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    testTag: String,
    enabled: Boolean = true
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (enabled) StudioWhite else ZincSubtle
            )
            Text(
                text = valueText,
                style = MonoTimeStyle,
                color = if (enabled) IndigoGlow else ZincSubtle
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = StudioWhite,
                activeTrackColor = StudioIndigo,
                inactiveTrackColor = HairlineBorder
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun studioChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = StudioCarbon,
    labelColor = ZincMuted,
    selectedContainerColor = IndigoContainer,
    selectedLabelColor = IndigoSoft
)
