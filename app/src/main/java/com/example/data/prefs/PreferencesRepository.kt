package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.CaptionBackdropStyle
import com.example.data.model.CaptionSizeOption
import com.example.data.model.DjAudioSettings
import com.example.data.model.EqPreset
import com.example.data.model.PlayerSettings
import com.example.data.model.RepeatModeOption
import com.example.data.model.ReverbOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.cadenceDataStore: DataStore<Preferences> by preferencesDataStore(name = "cadence_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val CROSSFADE_SEC = intPreferencesKey("crossfade_sec")
        val FADE_IN_MS = intPreferencesKey("fade_in_ms")
        val FADE_OUT_MS = intPreferencesKey("fade_out_ms")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val PITCH_SEMITONES = floatPreferencesKey("pitch_semitones")
        val VINYL_LINK = booleanPreferencesKey("vinyl_link")
        val FX_ENABLED = booleanPreferencesKey("fx_enabled")
        val DJ_FILTER_SWEEP = floatPreferencesKey("dj_filter_sweep")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_BANDS = stringPreferencesKey("eq_bands")
        val BASS_BOOST = intPreferencesKey("bass_boost")
        val VIRTUALIZER = intPreferencesKey("virtualizer")
        val REVERB = stringPreferencesKey("reverb")

        val REPEAT_MODE = stringPreferencesKey("repeat_mode")
        val SHUFFLE = booleanPreferencesKey("shuffle")
        val CAPTIONS_ENABLED = booleanPreferencesKey("captions_enabled")
        val CAPTION_SIZE = stringPreferencesKey("caption_size")
        val CAPTION_BACKDROP = stringPreferencesKey("caption_backdrop")
        val LOCK_SCREEN_SAVER = booleanPreferencesKey("lock_screen_saver")
        val AMBIENT_SHOW_LYRICS = booleanPreferencesKey("ambient_show_lyrics")
        val LAST_TRACK_ID = longPreferencesKey("last_track_id")
        val LAST_POSITION_MS = longPreferencesKey("last_position_ms")
    }

    val settingsFlow: Flow<PlayerSettings> = context.cadenceDataStore.data.map { prefs ->
        val eqPreset = prefs[Keys.EQ_PRESET]
            ?.let { runCatching { EqPreset.valueOf(it) }.getOrNull() }
            ?: EqPreset.FLAT

        val eqBands = prefs[Keys.EQ_BANDS]
            ?.split(",")
            ?.mapNotNull { it.toIntOrNull() }
            ?.takeIf { it.size == 5 }
            ?: eqPreset.bandsMb

        val reverb = prefs[Keys.REVERB]
            ?.let { runCatching { ReverbOption.valueOf(it) }.getOrNull() }
            ?: ReverbOption.NONE

        val repeat = prefs[Keys.REPEAT_MODE]
            ?.let { runCatching { RepeatModeOption.valueOf(it) }.getOrNull() }
            ?: RepeatModeOption.ALL

        val captionSize = prefs[Keys.CAPTION_SIZE]
            ?.let { runCatching { CaptionSizeOption.valueOf(it) }.getOrNull() }
            ?: CaptionSizeOption.MEDIUM

        val captionBackdrop = prefs[Keys.CAPTION_BACKDROP]
            ?.let { runCatching { CaptionBackdropStyle.valueOf(it) }.getOrNull() }
            ?: CaptionBackdropStyle.OBSIDIAN_PILL

        PlayerSettings(
            dj = DjAudioSettings(
                crossfadeDurationSec = (prefs[Keys.CROSSFADE_SEC] ?: 4).coerceIn(0, 12),
                fadeInDurationMs = (prefs[Keys.FADE_IN_MS] ?: 600).coerceIn(0, 5000),
                fadeOutDurationMs = (prefs[Keys.FADE_OUT_MS] ?: 500).coerceIn(0, 5000),
                playbackSpeed = (prefs[Keys.PLAYBACK_SPEED] ?: 1.0f).coerceIn(0.5f, 2.0f),
                pitchSemitones = (prefs[Keys.PITCH_SEMITONES] ?: 0.0f).coerceIn(-12f, 12f),
                vinylLinkEnabled = prefs[Keys.VINYL_LINK] ?: false,
                fxEnabled = prefs[Keys.FX_ENABLED] ?: true,
                djFilterSweep = (prefs[Keys.DJ_FILTER_SWEEP] ?: 0.0f).coerceIn(-1f, 1f),
                eqPreset = eqPreset,
                eqBandLevels = eqBands,
                bassBoostStrength = (prefs[Keys.BASS_BOOST] ?: 0).coerceIn(0, 1000),
                virtualizerStrength = (prefs[Keys.VIRTUALIZER] ?: 0).coerceIn(0, 1000),
                reverbOption = reverb
            ),
            repeatMode = repeat,
            shuffleEnabled = prefs[Keys.SHUFFLE] ?: false,
            captionsEnabled = prefs[Keys.CAPTIONS_ENABLED] ?: true,
            captionSize = captionSize,
            captionBackdrop = captionBackdrop,
            lockScreenSaverEnabled = prefs[Keys.LOCK_SCREEN_SAVER] ?: true,
            ambientShowLyrics = prefs[Keys.AMBIENT_SHOW_LYRICS] ?: true
        )
    }.distinctUntilChanged()

    suspend fun updateDjSettings(transform: (DjAudioSettings) -> DjAudioSettings) {
        context.cadenceDataStore.edit { prefs ->
            val currentPreset = prefs[Keys.EQ_PRESET]
                ?.let { runCatching { EqPreset.valueOf(it) }.getOrNull() }
                ?: EqPreset.FLAT
            val currentBands = prefs[Keys.EQ_BANDS]
                ?.split(",")
                ?.mapNotNull { it.toIntOrNull() }
                ?.takeIf { it.size == 5 }
                ?: currentPreset.bandsMb
            val currentReverb = prefs[Keys.REVERB]
                ?.let { runCatching { ReverbOption.valueOf(it) }.getOrNull() }
                ?: ReverbOption.NONE

            val current = DjAudioSettings(
                crossfadeDurationSec = prefs[Keys.CROSSFADE_SEC] ?: 4,
                fadeInDurationMs = prefs[Keys.FADE_IN_MS] ?: 600,
                fadeOutDurationMs = prefs[Keys.FADE_OUT_MS] ?: 500,
                playbackSpeed = prefs[Keys.PLAYBACK_SPEED] ?: 1.0f,
                pitchSemitones = prefs[Keys.PITCH_SEMITONES] ?: 0.0f,
                vinylLinkEnabled = prefs[Keys.VINYL_LINK] ?: false,
                fxEnabled = prefs[Keys.FX_ENABLED] ?: true,
                djFilterSweep = prefs[Keys.DJ_FILTER_SWEEP] ?: 0.0f,
                eqPreset = currentPreset,
                eqBandLevels = currentBands,
                bassBoostStrength = prefs[Keys.BASS_BOOST] ?: 0,
                virtualizerStrength = prefs[Keys.VIRTUALIZER] ?: 0,
                reverbOption = currentReverb
            )

            val updated = transform(current)
            prefs[Keys.CROSSFADE_SEC] = updated.crossfadeDurationSec.coerceIn(0, 12)
            prefs[Keys.FADE_IN_MS] = updated.fadeInDurationMs.coerceIn(0, 5000)
            prefs[Keys.FADE_OUT_MS] = updated.fadeOutDurationMs.coerceIn(0, 5000)
            prefs[Keys.PLAYBACK_SPEED] = updated.playbackSpeed.coerceIn(0.5f, 2.0f)
            prefs[Keys.PITCH_SEMITONES] = updated.pitchSemitones.coerceIn(-12f, 12f)
            prefs[Keys.VINYL_LINK] = updated.vinylLinkEnabled
            prefs[Keys.FX_ENABLED] = updated.fxEnabled
            prefs[Keys.DJ_FILTER_SWEEP] = updated.djFilterSweep.coerceIn(-1f, 1f)
            prefs[Keys.EQ_PRESET] = updated.eqPreset.name
            prefs[Keys.EQ_BANDS] = updated.eqBandLevels.take(5).joinToString(",")
            prefs[Keys.BASS_BOOST] = updated.bassBoostStrength.coerceIn(0, 1000)
            prefs[Keys.VIRTUALIZER] = updated.virtualizerStrength.coerceIn(0, 1000)
            prefs[Keys.REVERB] = updated.reverbOption.name
        }
    }

    suspend fun setRepeatMode(mode: RepeatModeOption) {
        context.cadenceDataStore.edit { it[Keys.REPEAT_MODE] = mode.name }
    }

    suspend fun setShuffleEnabled(enabled: Boolean) {
        context.cadenceDataStore.edit { it[Keys.SHUFFLE] = enabled }
    }

    suspend fun setCaptionsEnabled(enabled: Boolean) {
        context.cadenceDataStore.edit { it[Keys.CAPTIONS_ENABLED] = enabled }
    }

    suspend fun setCaptionSize(size: CaptionSizeOption) {
        context.cadenceDataStore.edit { it[Keys.CAPTION_SIZE] = size.name }
    }

    suspend fun setCaptionBackdrop(backdrop: CaptionBackdropStyle) {
        context.cadenceDataStore.edit { it[Keys.CAPTION_BACKDROP] = backdrop.name }
    }

    suspend fun setLockScreenSaverEnabled(enabled: Boolean) {
        context.cadenceDataStore.edit { it[Keys.LOCK_SCREEN_SAVER] = enabled }
    }

    suspend fun setAmbientShowLyrics(show: Boolean) {
        context.cadenceDataStore.edit { it[Keys.AMBIENT_SHOW_LYRICS] = show }
    }

    suspend fun getLastPlayback(): Pair<Long, Long> {
        val prefs = context.cadenceDataStore.data.first()
        return (prefs[Keys.LAST_TRACK_ID] ?: -1L) to (prefs[Keys.LAST_POSITION_MS] ?: 0L)
    }

    suspend fun saveLastPlayback(trackId: Long, positionMs: Long) {
        context.cadenceDataStore.edit {
            it[Keys.LAST_TRACK_ID] = trackId
            it[Keys.LAST_POSITION_MS] = positionMs
        }
    }
}
