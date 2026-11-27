package com.example.data

import android.content.Context
import com.example.R
import com.example.data.db.CadenceDatabase
import com.example.data.db.MediaItemEntity
import com.example.data.db.PlaylistEntity
import com.example.data.db.PlaylistTrackCrossRef
import com.example.data.db.TextTrackEntity
import com.example.data.model.MediaType
import com.example.data.model.TextTrackFormat
import com.example.data.model.TextTrackType

class SampleMediaSeeder(
    private val context: Context,
    private val database: CadenceDatabase
) {
    private fun rawUri(resId: Int): String = "android.resource://${context.packageName}/$resId"

    suspend fun seedIfEmpty() {
        val mediaDao = database.mediaDao()
        if (mediaDao.countAll() > 0) return

        val textDao = database.textTrackDao()
        val playlistDao = database.playlistDao()
        val queueDao = database.queueDao()
        val now = System.currentTimeMillis()

        val track1Id = mediaDao.insertIgnore(
            MediaItemEntity(
                mediaType = MediaType.AUDIO,
                uri = rawUri(R.raw.sample_midnight_echo),
                title = "Midnight Echo",
                artist = "Synth Atelier",
                album = "Obsidian Sessions Vol. I",
                durationMs = 28_000L,
                artworkUri = rawUri(R.drawable.img_cover_midnight_echo_1795721274878),
                isFavorite = true,
                isSample = true,
                dateAdded = now - 3000
            )
        )

        val track2Id = mediaDao.insertIgnore(
            MediaItemEntity(
                mediaType = MediaType.AUDIO,
                uri = rawUri(R.raw.sample_indigo_pulse),
                title = "Indigo Pulse",
                artist = "Nova Drift",
                album = "Afterhours Analog",
                durationMs = 26_000L,
                artworkUri = rawUri(R.drawable.img_cover_indigo_pulse_1795721274649),
                isFavorite = false,
                isSample = true,
                dateAdded = now - 2000
            )
        )

        val track3Id = mediaDao.insertIgnore(
            MediaItemEntity(
                mediaType = MediaType.AUDIO,
                uri = rawUri(R.raw.sample_velvet_horizon),
                title = "Velvet Horizon",
                artist = "Glass Harbour",
                album = "Nocturne Studies",
                durationMs = 28_000L,
                artworkUri = rawUri(R.drawable.img_cover_velvet_horizon_1795721276026),
                isFavorite = true,
                isSample = true,
                dateAdded = now - 1000
            )
        )

        val videoId = mediaDao.insertIgnore(
            MediaItemEntity(
                mediaType = MediaType.VIDEO,
                uri = rawUri(R.raw.sample_studio_video),
                title = "Obsidian Studio Session",
                artist = "Cadence Mastering Lab",
                album = "Studio Visuals",
                durationMs = 20_000L,
                artworkUri = rawUri(R.drawable.img_video_studio_session_1795721277238),
                isFavorite = false,
                isSample = true,
                dateAdded = now
            )
        )

        if (track1Id > 0) {
            textDao.upsert(
                TextTrackEntity(
                    mediaId = track1Id,
                    trackType = TextTrackType.LYRICS,
                    format = TextTrackFormat.LRC,
                    rawContent = MIDNIGHT_ECHO_LRC
                )
            )
        }
        if (track2Id > 0) {
            textDao.upsert(
                TextTrackEntity(
                    mediaId = track2Id,
                    trackType = TextTrackType.LYRICS,
                    format = TextTrackFormat.LRC,
                    rawContent = INDIGO_PULSE_LRC
                )
            )
        }
        if (track3Id > 0) {
            textDao.upsert(
                TextTrackEntity(
                    mediaId = track3Id,
                    trackType = TextTrackType.LYRICS,
                    format = TextTrackFormat.LRC,
                    rawContent = VELVET_HORIZON_LRC
                )
            )
        }
        if (videoId > 0) {
            textDao.upsert(
                TextTrackEntity(
                    mediaId = videoId,
                    trackType = TextTrackType.CAPTIONS,
                    format = TextTrackFormat.VTT,
                    rawContent = STUDIO_SESSION_VTT
                )
            )
        }

        val sampleAudioIds = listOf(track1Id, track2Id, track3Id).filter { it > 0 }
        if (sampleAudioIds.isNotEmpty()) {
            val playlistId = playlistDao.insertPlaylist(
                PlaylistEntity(name = "Late Night Studio Mix", createdAt = now)
            )
            sampleAudioIds.forEachIndexed { idx, mediaId ->
                playlistDao.addTrackToPlaylist(
                    PlaylistTrackCrossRef(playlistId = playlistId, mediaId = mediaId, sortOrder = idx)
                )
            }
            queueDao.replaceQueue(sampleAudioIds)
        }
    }

    companion object {
        private val MIDNIGHT_ECHO_LRC = """
            [ti:Midnight Echo]
            [ar:Synth Atelier]
            [00:00.50]Shadows settle on the obsidian console
            [00:04.20]Indigo meters breathing in the dark
            [00:08.00]Every pulse carries a midnight echo
            [00:11.80]Hold the frequency until the skyline glows
            [00:15.60]Soft harmonics drift across the glass
            [00:19.40]Tap any line to jump into the moment
            [00:23.20]Fade the signal gently into tomorrow
        """.trimIndent()

        private val INDIGO_PULSE_LRC = """
            [ti:Indigo Pulse]
            [ar:Nova Drift]
            [00:00.50]Dial in the tempo at one twenty-two
            [00:04.00]Silver rings ripple across anodized steel
            [00:07.80]Sweep the filter low, feel the sub-bass bloom
            [00:11.50]Indigo light cuts through the quiet room
            [00:15.20]Lock the crossfade into the next horizon
            [00:19.00]Hands on the deck, every beat aligned
            [00:22.40]Let the echo carry us past midnight
        """.trimIndent()

        private val VELVET_HORIZON_LRC = """
            [ti:Velvet Horizon]
            [ar:Glass Harbour]
            [00:00.60]Mist rolls slow above the mirror water
            [00:04.80]Cobalt reflections shimmering beneath the haze
            [00:09.00]Time slows down when the velvet chords arrive
            [00:13.20]Pitch the night down into weightless calm
            [00:17.50]Only pure black glass and glowing lines remain
            [00:21.80]Rest inside the quiet edge of sound
        """.trimIndent()

        private val STUDIO_SESSION_VTT = """
            WEBVTT

            00:00.400 --> 00:04.200
            Welcome to Cadence — Obsidian Studio Session.

            00:04.500 --> 00:08.800
            Live SRT and WebVTT captions render cleanly above playback controls.

            00:09.100 --> 00:13.600
            Tap the CC button anytime to load external subtitles, adjust sync, or restyle text.

            00:13.900 --> 00:19.400
            Import your own local videos and audio folders seamlessly with zero intrusive permissions.
        """.trimIndent()
    }
}
