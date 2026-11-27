package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.model.MediaType
import com.example.data.model.TextTrackType
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaDao {
    @Query("SELECT * FROM media_items WHERE mediaType = :type ORDER BY dateAdded DESC")
    fun observeByType(type: MediaType): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items ORDER BY dateAdded DESC")
    fun observeAll(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE isFavorite = 1 ORDER BY dateAdded DESC")
    fun observeFavorites(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE lastPlayedAt > 0 ORDER BY lastPlayedAt DESC LIMIT 20")
    fun observeRecentlyPlayed(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): MediaItemEntity?

    @Query("SELECT * FROM media_items WHERE uri = :uri LIMIT 1")
    suspend fun getByUri(uri: String): MediaItemEntity?

    @Query("SELECT COUNT(*) FROM media_items")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(item: MediaItemEntity): Long

    @Query("UPDATE media_items SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("UPDATE media_items SET lastPositionMs = :positionMs, lastPlayedAt = :playedAt WHERE id = :id")
    suspend fun updatePlaybackProgress(id: Long, positionMs: Long, playedAt: Long)

    @Query("DELETE FROM media_items WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface TextTrackDao {
    @Query("SELECT * FROM text_tracks")
    fun observeAll(): Flow<List<TextTrackEntity>>

    @Query("SELECT * FROM text_tracks WHERE mediaId = :mediaId AND trackType = :type LIMIT 1")
    fun observeForMedia(mediaId: Long, type: TextTrackType): Flow<TextTrackEntity?>

    @Query("SELECT * FROM text_tracks WHERE mediaId = :mediaId AND trackType = :type LIMIT 1")
    suspend fun getForMedia(mediaId: Long, type: TextTrackType): TextTrackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(track: TextTrackEntity): Long

    @Query("UPDATE text_tracks SET offsetMs = :offsetMs WHERE mediaId = :mediaId AND trackType = :type")
    suspend fun updateOffset(mediaId: Long, type: TextTrackType, offsetMs: Long)

    @Query("DELETE FROM text_tracks WHERE mediaId = :mediaId AND trackType = :type")
    suspend fun deleteForMedia(mediaId: Long, type: TextTrackType)
}

@Dao
interface PlaylistDao {
    @Query(
        """
        SELECT p.id, p.name, p.createdAt,
               COUNT(pt.mediaId) AS trackCount,
               (SELECT m.artworkUri FROM media_items m
                INNER JOIN playlist_tracks pt2 ON m.id = pt2.mediaId
                WHERE pt2.playlistId = p.id AND m.artworkUri IS NOT NULL
                ORDER BY pt2.sortOrder ASC LIMIT 1) AS coverUri
        FROM playlists p
        LEFT JOIN playlist_tracks pt ON p.id = pt.playlistId
        GROUP BY p.id
        ORDER BY p.createdAt DESC
        """
    )
    fun observePlaylistSummaries(): Flow<List<PlaylistSummary>>

    @Query(
        """
        SELECT m.* FROM media_items m
        INNER JOIN playlist_tracks pt ON m.id = pt.mediaId
        WHERE pt.playlistId = :playlistId
        ORDER BY pt.sortOrder ASC
        """
    )
    fun observeTracksForPlaylist(playlistId: Long): Flow<List<MediaItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name WHERE id = :id")
    suspend fun renamePlaylist(id: Long, name: String)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun maxSortOrder(playlistId: Long): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addTrackToPlaylist(ref: PlaylistTrackCrossRef)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND mediaId = :mediaId")
    suspend fun removeTrackFromPlaylist(playlistId: Long, mediaId: Long)
}

@Dao
interface QueueDao {
    @Query(
        """
        SELECT m.* FROM media_items m
        INNER JOIN queue_entries q ON m.id = q.mediaId
        ORDER BY q.sortOrder ASC
        """
    )
    fun observeQueueItems(): Flow<List<MediaItemEntity>>

    @Query(
        """
        SELECT m.* FROM media_items m
        INNER JOIN queue_entries q ON m.id = q.mediaId
        ORDER BY q.sortOrder ASC
        """
    )
    suspend fun getQueueItemsOnce(): List<MediaItemEntity>

    @Query("DELETE FROM queue_entries")
    suspend fun clearQueue()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<QueueEntryEntity>)

    @Transaction
    suspend fun replaceQueue(mediaIds: List<Long>) {
        clearQueue()
        val entries = mediaIds.mapIndexed { idx, id ->
            QueueEntryEntity(mediaId = id, sortOrder = idx)
        }
        if (entries.isNotEmpty()) {
            insertAll(entries)
        }
    }
}
