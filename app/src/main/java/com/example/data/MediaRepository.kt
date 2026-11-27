package com.example.data

import android.net.Uri
import com.example.data.db.CadenceDatabase
import com.example.data.db.MediaItemEntity
import com.example.data.db.PlaylistEntity
import com.example.data.db.PlaylistSummary
import com.example.data.db.PlaylistTrackCrossRef
import com.example.data.db.TextTrackEntity
import com.example.data.model.MediaType
import com.example.data.model.TextTrackFormat
import com.example.data.model.TextTrackType
import kotlinx.coroutines.flow.Flow

data class ImportSummary(
    val importedCount: Int,
    val pairedTextCount: Int
)

class MediaRepository(
    private val database: CadenceDatabase,
    private val importer: SafLibraryImporter,
    private val seeder: SampleMediaSeeder
) {
    private val mediaDao = database.mediaDao()
    private val textTrackDao = database.textTrackDao()
    private val playlistDao = database.playlistDao()
    private val queueDao = database.queueDao()

    val audioTracks: Flow<List<MediaItemEntity>> = mediaDao.observeByType(MediaType.AUDIO)
    val videoTracks: Flow<List<MediaItemEntity>> = mediaDao.observeByType(MediaType.VIDEO)
    val allTracks: Flow<List<MediaItemEntity>> = mediaDao.observeAll()
    val favorites: Flow<List<MediaItemEntity>> = mediaDao.observeFavorites()
    val recentlyPlayed: Flow<List<MediaItemEntity>> = mediaDao.observeRecentlyPlayed()
    val allTextTracks: Flow<List<TextTrackEntity>> = textTrackDao.observeAll()
    val playlists: Flow<List<PlaylistSummary>> = playlistDao.observePlaylistSummaries()
    val queueItems: Flow<List<MediaItemEntity>> = queueDao.observeQueueItems()

    suspend fun ensureSeeded() {
        seeder.seedIfEmpty()
    }

    suspend fun getMediaById(id: Long): MediaItemEntity? = mediaDao.getById(id)

    suspend fun getQueueOnce(): List<MediaItemEntity> = queueDao.getQueueItemsOnce()

    fun observeTextTrack(mediaId: Long, type: TextTrackType): Flow<TextTrackEntity?> =
        textTrackDao.observeForMedia(mediaId, type)

    suspend fun getTextTrack(mediaId: Long, type: TextTrackType): TextTrackEntity? =
        textTrackDao.getForMedia(mediaId, type)

    fun observePlaylistTracks(playlistId: Long): Flow<List<MediaItemEntity>> =
        playlistDao.observeTracksForPlaylist(playlistId)

    suspend fun importFiles(uris: List<Uri>): ImportSummary {
        val candidates = importer.importDocuments(uris)
        return persistCandidates(candidates)
    }

    suspend fun importFolder(treeUri: Uri): ImportSummary {
        val candidates = importer.importFolderTree(treeUri)
        return persistCandidates(candidates)
    }

    private suspend fun persistCandidates(candidates: List<ImportedMediaCandidate>): ImportSummary {
        var imported = 0
        var paired = 0
        for (candidate in candidates) {
            val existing = mediaDao.getByUri(candidate.entity.uri)
            val mediaId = if (existing != null) {
                existing.id
            } else {
                val insertedId = mediaDao.insertIgnore(candidate.entity)
                if (insertedId > 0) {
                    imported++
                    insertedId
                } else {
                    mediaDao.getByUri(candidate.entity.uri)?.id ?: continue
                }
            }

            if (!candidate.pairedTextContent.isNullOrBlank() && candidate.pairedTextFormat != null) {
                val trackType = if (candidate.entity.mediaType == MediaType.VIDEO) {
                    TextTrackType.CAPTIONS
                } else {
                    TextTrackType.LYRICS
                }
                textTrackDao.upsert(
                    TextTrackEntity(
                        mediaId = mediaId,
                        trackType = trackType,
                        format = candidate.pairedTextFormat,
                        sourceUri = candidate.pairedTextUri,
                        rawContent = candidate.pairedTextContent
                    )
                )
                paired++
            }
        }
        return ImportSummary(importedCount = imported, pairedTextCount = paired)
    }

    suspend fun attachTextFile(mediaId: Long, mediaType: MediaType, uri: Uri): Boolean {
        val raw = importer.readTextFromUri(uri) ?: return false
        if (raw.isBlank()) return false
        val name = importer.queryDisplayName(uri) ?: "track.txt"
        val format = importer.detectTextFormat(name, mediaType)
        val trackType = if (mediaType == MediaType.VIDEO) TextTrackType.CAPTIONS else TextTrackType.LYRICS
        textTrackDao.upsert(
            TextTrackEntity(
                mediaId = mediaId,
                trackType = trackType,
                format = format,
                sourceUri = uri.toString(),
                rawContent = raw
            )
        )
        return true
    }

    suspend fun saveInlineTextTrack(
        mediaId: Long,
        trackType: TextTrackType,
        format: TextTrackFormat,
        rawContent: String
    ) {
        val existingOffset = textTrackDao.getForMedia(mediaId, trackType)?.offsetMs ?: 0L
        textTrackDao.upsert(
            TextTrackEntity(
                mediaId = mediaId,
                trackType = trackType,
                format = format,
                rawContent = rawContent,
                offsetMs = existingOffset
            )
        )
    }

    suspend fun updateTextTrackOffset(mediaId: Long, trackType: TextTrackType, offsetMs: Long) {
        textTrackDao.updateOffset(mediaId, trackType, offsetMs)
    }

    suspend fun removeTextTrack(mediaId: Long, trackType: TextTrackType) {
        textTrackDao.deleteForMedia(mediaId, trackType)
    }

    suspend fun toggleFavorite(item: MediaItemEntity) {
        mediaDao.setFavorite(item.id, !item.isFavorite)
    }

    suspend fun recordProgress(mediaId: Long, positionMs: Long) {
        mediaDao.updatePlaybackProgress(mediaId, positionMs, System.currentTimeMillis())
    }

    suspend fun deleteMedia(mediaId: Long) {
        mediaDao.deleteById(mediaId)
    }

    suspend fun replaceQueue(mediaIds: List<Long>) {
        queueDao.replaceQueue(mediaIds)
    }

    suspend fun createPlaylist(name: String): Long {
        return playlistDao.insertPlaylist(PlaylistEntity(name = name.trim()))
    }

    suspend fun renamePlaylist(id: Long, newName: String) {
        playlistDao.renamePlaylist(id, newName.trim())
    }

    suspend fun deletePlaylist(id: Long) {
        playlistDao.deletePlaylist(id)
    }

    suspend fun addTrackToPlaylist(playlistId: Long, mediaId: Long) {
        val nextOrder = playlistDao.maxSortOrder(playlistId) + 1
        playlistDao.addTrackToPlaylist(
            PlaylistTrackCrossRef(playlistId = playlistId, mediaId = mediaId, sortOrder = nextOrder)
        )
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, mediaId: Long) {
        playlistDao.removeTrackFromPlaylist(playlistId, mediaId)
    }
}
