package com.example.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.PresetReverb
import android.media.audiofx.Virtualizer
import androidx.media3.common.C
import com.example.data.model.DjAudioSettings
import com.example.data.model.ReverbOption

/**
 * Manages Android native AudioEffect rack (5-band Equalizer, BassBoost, Virtualizer, PresetReverb)
 * cleanly bound to the active ExoPlayer audioSessionId with graceful fallback on devices
 * that do not support individual hardware effects.
 */
class AudioFxRack {
    private var attemptedSessionId: Int = C.AUDIO_SESSION_ID_UNSET
    private var lastAppliedSettings: DjAudioSettings? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var presetReverb: PresetReverb? = null

    fun rebind(audioSessionId: Int, settings: DjAudioSettings) {
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId == 0) return
        if (attemptedSessionId == audioSessionId) {
            apply(settings)
            return
        }

        release()
        attemptedSessionId = audioSessionId

        equalizer = runCatching { Equalizer(0, audioSessionId) }.getOrNull()
        bassBoost = runCatching { BassBoost(0, audioSessionId) }.getOrNull()
        virtualizer = runCatching { Virtualizer(0, audioSessionId) }.getOrNull()
        presetReverb = runCatching { PresetReverb(0, audioSessionId) }.getOrNull()

        apply(settings, force = true)
    }

    fun apply(settings: DjAudioSettings, force: Boolean = false) {
        if (!force && settings == lastAppliedSettings) return
        lastAppliedSettings = settings

        val active = settings.fxEnabled

        equalizer?.let { eq ->
            runCatching {
                eq.enabled = active
                if (active) {
                    val range = eq.bandLevelRange
                    val minMb = range.getOrElse(0) { -1500 }.toInt()
                    val maxMb = range.getOrElse(1) { 1500 }.toInt()
                    val numBands = eq.numberOfBands.toInt().coerceAtLeast(1)
                    val desired = settings.eqBandLevels
                    for (band in 0 until numBands) {
                        val mappedIdx = ((band.toFloat() / numBands) * desired.size)
                            .toInt()
                            .coerceIn(0, desired.lastIndex)
                        val level = desired[mappedIdx].coerceIn(minMb, maxMb).toShort()
                        eq.setBandLevel(band.toShort(), level)
                    }
                }
            }
        }

        bassBoost?.let { bb ->
            runCatching {
                val strength = settings.bassBoostStrength.coerceIn(0, 1000).toShort()
                bb.enabled = active && strength > 0
                if (bb.strengthSupported) {
                    bb.setStrength(strength)
                }
            }
        }

        virtualizer?.let { virt ->
            runCatching {
                val strength = settings.virtualizerStrength.coerceIn(0, 1000).toShort()
                virt.enabled = active && strength > 0
                if (virt.strengthSupported) {
                    virt.setStrength(strength)
                }
            }
        }

        presetReverb?.let { rev ->
            runCatching {
                val useReverb = active && settings.reverbOption != ReverbOption.NONE
                rev.enabled = useReverb
                if (useReverb) {
                    rev.preset = settings.reverbOption.presetId
                } else {
                    rev.preset = PresetReverb.PRESET_NONE
                }
            }
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { presetReverb?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        presetReverb = null
        attemptedSessionId = C.AUDIO_SESSION_ID_UNSET
        lastAppliedSettings = null
    }
}
