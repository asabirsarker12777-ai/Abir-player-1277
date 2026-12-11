package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "favorite_tracks")
data class FavoriteTrackEntity(
    @PrimaryKey val uri: String,
    val mediaId: Long,
    val title: String,
    val artist: String,
    val album: String,
    val artworkUri: String?,
    val durationMs: Long,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
    val coverUri: String? = null
)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "trackUri"],
    indices = [Index(value = ["playlistId"])]
)
data class PlaylistTrackEntity(
    val playlistId: Long,
    val trackUri: String,
    val mediaId: Long,
    val title: String,
    val artist: String,
    val album: String,
    val artworkUri: String?,
    val durationMs: Long,
    val addedAt: Long = System.currentTimeMillis()
)

data class PlaylistWithTracks(
    @Embedded val playlist: PlaylistEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "playlistId"
    )
    val tracks: List<PlaylistTrackEntity>
)

@Entity(tableName = "network_streams")
data class NetworkStreamEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val url: String,
    val protocol: String,
    val preferredEngine: String = "AUTO",
    val isSaved: Boolean = true,
    val lastPlayedAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val lastError: String? = null
)

@Entity(tableName = "stream_playlists")
data class StreamPlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val sourceUrl: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val lastUpdatedAt: Long = 0L
)

@Entity(
    tableName = "stream_playlist_items",
    indices = [Index(value = ["playlistId"])]
)
data class StreamPlaylistItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val playlistId: Long,
    val name: String,
    val url: String,
    val protocol: String,
    val preferredEngine: String = "AUTO",
    val addedAt: Long = System.currentTimeMillis(),
    val category: String = "",
    val logoUrl: String? = null,
    val userAgent: String? = null,
    val referrer: String? = null
)

data class StreamPlaylistWithItems(
    @Embedded val playlist: StreamPlaylistEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "playlistId"
    )
    val items: List<StreamPlaylistItemEntity>
)

@Entity(tableName = "playback_progress")
data class PlaybackProgressEntity(
    @PrimaryKey val mediaUri: String,
    val title: String,
    val mediaType: String,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "download_items")
data class DownloadItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sourceUrl: String,
    val downloadUrl: String,
    val title: String,
    val author: String,
    val thumbnailUrl: String? = null,
    val mediaType: String, // MP4 or AUDIO
    val qualityLabel: String,
    val mimeType: String,
    val status: String, // QUEUED, DOWNLOADING, PAUSED, COMPLETED, FAILED, CANCELED
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = -1L,
    val supportsResume: Boolean = false,
    val partFilePath: String = "",
    val localUri: String? = null,
    val localArtworkPath: String? = null,
    val errorMessage: String? = null,
    val userPaused: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "private_media")
data class PrivateMediaEntity(
    @PrimaryKey val uri: String,
    val mediaType: String, // AUDIO or VIDEO
    val title: String,
    val subtitle: String,
    val durationMs: Long = 0L,
    val sizeBytes: Long = 0L,
    val mimeType: String = "video/*",
    val artworkUri: String? = null,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "xtream_servers")
data class XtreamServerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val serverUrl: String,
    val username: String,
    val password: String,
    val lastConnectedAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
)

