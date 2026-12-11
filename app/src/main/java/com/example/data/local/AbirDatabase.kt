package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        FavoriteTrackEntity::class,
        PlaylistEntity::class,
        PlaylistTrackEntity::class,
        NetworkStreamEntity::class,
        StreamPlaylistEntity::class,
        StreamPlaylistItemEntity::class,
        PlaybackProgressEntity::class,
        DownloadItemEntity::class,
        PrivateMediaEntity::class,
        XtreamServerEntity::class
    ],
    version = 9,
    exportSchema = false
)
abstract class AbirDatabase : RoomDatabase() {
    abstract fun abirDao(): AbirDao

    companion object {
        @Volatile
        private var INSTANCE: AbirDatabase? = null

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS xtream_servers (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        serverUrl TEXT NOT NULL,
                        username TEXT NOT NULL,
                        password TEXT NOT NULL,
                        lastConnectedAt INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE stream_playlists ADD COLUMN lastUpdatedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE stream_playlist_items ADD COLUMN category TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE stream_playlist_items ADD COLUMN logoUrl TEXT")
                db.execSQL("ALTER TABLE stream_playlist_items ADD COLUMN userAgent TEXT")
                db.execSQL("ALTER TABLE stream_playlist_items ADD COLUMN referrer TEXT")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE playlists ADD COLUMN coverUri TEXT")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE download_items ADD COLUMN userPaused INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE download_items ADD COLUMN localArtworkPath TEXT")
            }
        }

        fun getInstance(context: Context): AbirDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AbirDatabase::class.java,
                    "abir_player.db"
                )
                    .addMigrations(MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
