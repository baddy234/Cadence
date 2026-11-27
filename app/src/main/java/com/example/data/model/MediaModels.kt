package com.example.data.model

import kotlin.math.pow

enum class MediaType {
    AUDIO,
    VIDEO
}

enum class TextTrackType {
    LYRICS,
    CAPTIONS
}

enum class TextTrackFormat {
    LRC,
    PLAIN,
    SRT,
    VTT
}

enum class RepeatModeOption(val label: String) {
    OFF("Off"),
    ALL("All"),
    ONE("One");

    fun next(): RepeatModeOption = when (this) {
        OFF -> ALL
        ALL -> ONE
        ONE -> OFF
    }
}

enum class CaptionSizeOption(val label: String, val fontSizeSp: Float) {
    SMALL("Small", 14f),
    MEDIUM("Medium", 17f),
    LARGE("Large", 21f)
}

enum class CaptionBackdropStyle(val label: String) {
    OBSIDIAN_PILL("Obsidian Pill"),
    SUBTLE_SHADOW("Subtle Shadow"),
    HIGH_CONTRAST("High Contrast")
}

enum class EqPreset(val label: String, val bandsMb: List<Int>) {
    FLAT("Flat", listOf(0, 0, 0, 0, 0)),
    CLUB_BASS("Club Bass", listOf(550, 350, 0, 150, 300)),
    VOCAL_CLARITY("Vocal", listOf(-150, 100, 450, 350, 100)),
    LATE_NIGHT("Late Night", listOf(300, 150, -100, 100, -150)),
    ELECTRONIC("Electronic", listOf(450, 200, -100, 300, 450)),
    ACOUSTIC("Acoustic", listOf(200, 150, 100, 250, 200)),
    CUSTOM("Custom", listOf(0, 0, 0, 0, 0))
}

enum class ReverbOption(val label: String, val presetId: Short) {
    NONE("Off", 0),
    SMALL_ROOM("Room", 1),
    MEDIUM_HALL("Studio", 3),
    LARGE_HALL("Hall", 4),
    PLATE("Plate", 6)
}

data class DjAudioSettings(
    val crossfadeDurationSec: Int = 4,
    val fadeInDurationMs: Int = 600,
    val fadeOutDurationMs: Int = 500,
    val playbackSpeed: Float = 1.0f,
    val pitchSemitones: Float = 0.0f,
    val vinylLinkEnabled: Boolean = false,
    val fxEnabled: Boolean = true,
    val djFilterSweep: Float = 0.0f, // -1.0f (LPF) .. 0.0f (Bypass) .. +1.0f (HPF)
    val eqPreset: EqPreset = EqPreset.FLAT,
    val eqBandLevels: List<Int> = EqPreset.FLAT.bandsMb,
    val bassBoostStrength: Int = 0, // 0..1000
    val virtualizerStrength: Int = 0, // 0..1000
    val reverbOption: ReverbOption = ReverbOption.NONE
) {
    val pitchRatio: Float
        get() = if (vinylLinkEnabled) {
            playbackSpeed.coerceIn(0.5f, 2.0f)
        } else {
            2.0.pow(pitchSemitones / 12.0).toFloat().coerceIn(0.5f, 2.0f)
        }

    val hasActiveModulation: Boolean
        get() = (fxEnabled && (
            kotlin.math.abs(djFilterSweep) > 0.03f ||
                eqBandLevels.any { it != 0 } ||
                bassBoostStrength > 0 ||
                virtualizerStrength > 0 ||
                reverbOption != ReverbOption.NONE
            )) ||
            kotlin.math.abs(playbackSpeed - 1.0f) > 0.01f ||
            kotlin.math.abs(pitchSemitones) > 0.05f ||
            crossfadeDurationSec > 0
}

data class PlayerSettings(
    val dj: DjAudioSettings = DjAudioSettings(),
    val repeatMode: RepeatModeOption = RepeatModeOption.ALL,
    val shuffleEnabled: Boolean = false,
    val captionsEnabled: Boolean = true,
    val captionSize: CaptionSizeOption = CaptionSizeOption.MEDIUM,
    val captionBackdrop: CaptionBackdropStyle = CaptionBackdropStyle.OBSIDIAN_PILL,
    val lockScreenSaverEnabled: Boolean = true,
    val ambientShowLyrics: Boolean = true
)
