package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface AbirDao {

    // Favorites
    @Query("SELECT * FROM favorite_tracks ORDER BY addedAt DESC")
    fun observeFavorites(): Flow<List<FavoriteTrackEntity>>

    @Query("SELECT uri FROM favorite_tracks")
    fun observeFavoriteUris(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(item: FavoriteTrackEntity)

    @Query("DELETE FROM favorite_tracks WHERE uri = :uri")
    suspend fun deleteFavorite(uri: String)

    @Query("DELETE FROM favorite_tracks WHERE uri IN (:uris)")
    suspend fun deleteFavoritesByUris(uris: List<String>)

    // Music Playlists
    @Transaction
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun observePlaylistsWithTracks(): Flow<List<PlaylistWithTracks>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun createPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name, coverUri = :coverUri WHERE id = :playlistId")
    suspend fun updatePlaylistDetails(playlistId: Long, name: String, coverUri: String?)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun clearPlaylistTracks(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addTrackToPlaylist(entry: PlaylistTrackEntity)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackUri = :trackUri")
    suspend fun removeTrackFromPlaylist(playlistId: Long, trackUri: String)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackUri IN (:trackUris)")
    suspend fun removeTracksFromPlaylist(playlistId: Long, trackUris: List<String>)

    @Query("DELETE FROM playlist_tracks WHERE trackUri IN (:trackUris)")
    suspend fun deletePlaylistTracksByUris(trackUris: List<String>)

    // Network Streams
    @Query("SELECT * FROM network_streams WHERE isSaved = 1 ORDER BY createdAt DESC")
    fun observeSavedStreams(): Flow<List<NetworkStreamEntity>>

    @Query("SELECT * FROM network_streams WHERE lastPlayedAt > 0 ORDER BY lastPlayedAt DESC LIMIT 20")
    fun observeRecentStreams(): Flow<List<NetworkStreamEntity>>

    @Query("SELECT * FROM network_streams WHERE url = :url LIMIT 1")
    suspend fun findStreamByUrl(url: String): NetworkStreamEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStream(stream: NetworkStreamEntity): Long

    @Query("UPDATE network_streams SET name = :name, url = :url, protocol = :protocol, preferredEngine = :preferredEngine WHERE id = :id")
    suspend fun updateStreamDetails(id: Long, name: String, url: String, protocol: String, preferredEngine: String)

    @Query("DELETE FROM network_streams WHERE id = :id")
    suspend fun deleteStream(id: Long)

    @Query("DELETE FROM network_streams WHERE id IN (:ids)")
    suspend fun deleteStreamsByIds(ids: List<Long>)

    @Query("UPDATE network_streams SET lastPlayedAt = :timestamp, lastError = :error WHERE id = :id")
    suspend fun updateStreamPlaybackStatus(id: Long, timestamp: Long, error: String?)

    // Network Stream Playlists
    @Transaction
    @Query("SELECT * FROM stream_playlists ORDER BY createdAt DESC")
    fun observeStreamPlaylists(): Flow<List<StreamPlaylistWithItems>>

    @Query("SELECT * FROM stream_playlists ORDER BY createdAt DESC")
    suspend fun getAllStreamPlaylists(): List<StreamPlaylistEntity>

    @Query("SELECT * FROM stream_playlists WHERE id = :playlistId LIMIT 1")
    suspend fun getStreamPlaylistById(playlistId: Long): StreamPlaylistEntity?

    @Query("UPDATE stream_playlists SET lastUpdatedAt = :updatedAt WHERE id = :playlistId")
    suspend fun updateStreamPlaylistTimestamp(playlistId: Long, updatedAt: Long)

    @Query("UPDATE stream_playlists SET name = :name, sourceUrl = :sourceUrl WHERE id = :playlistId")
    suspend fun updateStreamPlaylistDetails(playlistId: Long, name: String, sourceUrl: String?)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun createStreamPlaylist(playlist: StreamPlaylistEntity): Long

    @Query("DELETE FROM stream_playlists WHERE id = :playlistId")
    suspend fun deleteStreamPlaylist(playlistId: Long)

    @Query("DELETE FROM stream_playlists WHERE id IN (:playlistIds)")
    suspend fun deleteStreamPlaylistsByIds(playlistIds: List<Long>)

    @Query("DELETE FROM stream_playlist_items WHERE playlistId = :playlistId")
    suspend fun clearStreamPlaylistItems(playlistId: Long)

    @Query("DELETE FROM stream_playlist_items WHERE playlistId IN (:playlistIds)")
    suspend fun clearStreamPlaylistItemsForPlaylists(playlistIds: List<Long>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStreamPlaylistItems(items: List<StreamPlaylistItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStreamPlaylistItem(item: StreamPlaylistItemEntity)

    @Query("DELETE FROM stream_playlist_items WHERE id = :itemId")
    suspend fun deleteStreamPlaylistItem(itemId: Long)

    @Query("DELETE FROM stream_playlist_items WHERE id IN (:itemIds)")
    suspend fun deleteStreamPlaylistItemsByIds(itemIds: List<Long>)

    // Playback Resume Progress
    @Query("SELECT * FROM playback_progress ORDER BY updatedAt DESC")
    fun observeAllProgress(): Flow<List<PlaybackProgressEntity>>

    @Query("SELECT * FROM playback_progress WHERE mediaType = 'VIDEO' ORDER BY updatedAt DESC LIMIT 10")
    fun observeRecentVideos(): Flow<List<PlaybackProgressEntity>>

    @Query("SELECT * FROM playback_progress WHERE mediaType = 'VIDEO' ORDER BY updatedAt DESC")
    fun observeVideoProgress(): Flow<List<PlaybackProgressEntity>>

    @Query("SELECT * FROM playback_progress WHERE mediaType = 'AUDIO' ORDER BY updatedAt DESC")
    fun observeAudioProgress(): Flow<List<PlaybackProgressEntity>>

    @Query("SELECT * FROM playback_progress WHERE mediaUri = :uri LIMIT 1")
    suspend fun getProgress(uri: String): PlaybackProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(progress: PlaybackProgressEntity)

    @Query("DELETE FROM playback_progress WHERE mediaUri = :uri")
    suspend fun deleteProgress(uri: String)

    @Query("DELETE FROM playback_progress WHERE mediaUri IN (:uris)")
    suspend fun deleteProgressByUris(uris: List<String>)

    // Downloads & History
    @Query("SELECT * FROM download_items ORDER BY createdAt DESC")
    fun observeDownloads(): Flow<List<DownloadItemEntity>>

    @Query("SELECT * FROM download_items WHERE id = :id LIMIT 1")
    suspend fun getDownloadById(id: Long): DownloadItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDownload(item: DownloadItemEntity): Long

    @Query("UPDATE download_items SET downloadedBytes = :downloadedBytes, totalBytes = :totalBytes, supportsResume = :supportsResume, status = :status, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateDownloadProgress(
        id: Long,
        downloadedBytes: Long,
        totalBytes: Long,
        supportsResume: Boolean,
        status: String,
        updatedAt: Long
    )

    @Query("UPDATE download_items SET status = :status, errorMessage = :errorMessage, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateDownloadStatus(id: Long, status: String, errorMessage: String?, updatedAt: Long)

    @Query("UPDATE download_items SET status = :status, errorMessage = :errorMessage, userPaused = :userPaused, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateDownloadStatusWithUserPaused(
        id: Long,
        status: String,
        errorMessage: String?,
        userPaused: Boolean,
        updatedAt: Long
    )

    @Query("UPDATE download_items SET downloadUrl = :downloadUrl, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateDownloadUrl(id: Long, downloadUrl: String, updatedAt: Long)

    @Query("UPDATE download_items SET partFilePath = :partFilePath WHERE id = :id")
    suspend fun updateDownloadPartPath(id: Long, partFilePath: String)

    @Query("UPDATE download_items SET localArtworkPath = :localArtworkPath WHERE id = :id")
    suspend fun updateDownloadLocalArtworkPath(id: Long, localArtworkPath: String?)

    @Query("SELECT * FROM download_items WHERE status = 'COMPLETED' ORDER BY updatedAt DESC")
    suspend fun getCompletedDownloads(): List<DownloadItemEntity>

    @Query("SELECT * FROM download_items WHERE status = 'COMPLETED' ORDER BY updatedAt DESC")
    fun getCompletedDownloadsSync(): List<DownloadItemEntity>

    @Query("UPDATE download_items SET status = 'COMPLETED', downloadedBytes = :totalBytes, totalBytes = :totalBytes, localUri = :localUri, errorMessage = NULL, updatedAt = :updatedAt WHERE id = :id")
    suspend fun markDownloadCompleted(id: Long, totalBytes: Long, localUri: String, updatedAt: Long)

    @Query("DELETE FROM download_items WHERE id = :id")
    suspend fun deleteDownload(id: Long)

    @Query("DELETE FROM download_items WHERE status IN ('COMPLETED', 'CANCELED', 'FAILED')")
    suspend fun clearFinishedDownloads()

    // Private Folder
    @Query("SELECT * FROM private_media ORDER BY addedAt DESC")
    fun observePrivateMedia(): Flow<List<PrivateMediaEntity>>

    @Query("SELECT uri FROM private_media")
    fun observePrivateUris(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrivateMedia(item: PrivateMediaEntity)

    @Query("DELETE FROM private_media WHERE uri = :uri")
    suspend fun deletePrivateMedia(uri: String)

    @Query("DELETE FROM private_media WHERE uri IN (:uris)")
    suspend fun deletePrivateMediaByUris(uris: List<String>)

    // Xtream Codes Servers
    @Query("SELECT * FROM xtream_servers ORDER BY lastConnectedAt DESC")
    fun observeXtreamServers(): Flow<List<XtreamServerEntity>>

    @Query("SELECT * FROM xtream_servers WHERE serverUrl = :serverUrl AND username = :username LIMIT 1")
    suspend fun findXtreamServer(serverUrl: String, username: String): XtreamServerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertXtreamServer(server: XtreamServerEntity): Long

    @Query("UPDATE xtream_servers SET name = :name, serverUrl = :serverUrl, username = :username, password = :password WHERE id = :id")
    suspend fun updateXtreamServerDetails(id: Long, name: String, serverUrl: String, username: String, password: String)

    @Query("DELETE FROM xtream_servers WHERE id = :id")
    suspend fun deleteXtreamServer(id: Long)

    @Query("DELETE FROM xtream_servers WHERE id IN (:ids)")
    suspend fun deleteXtreamServersByIds(ids: List<Long>)
}

