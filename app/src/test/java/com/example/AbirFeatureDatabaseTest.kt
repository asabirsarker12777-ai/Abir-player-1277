package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AbirDatabase
import com.example.data.local.NetworkStreamEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.StreamPlaylistEntity
import com.example.data.local.StreamPlaylistItemEntity
import com.example.data.local.XtreamServerEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], manifest = Config.NONE)
class AbirFeatureDatabaseTest {

    @Test
    fun migration6To7_addsCoverUriColumnToPlaylists() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = context.getDatabasePath("migration_test_6_7.db")
        dbFile.parentFile?.mkdirs()
        if (dbFile.exists()) dbFile.delete()

        val sqlite = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS playlists (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, createdAt INTEGER NOT NULL)")
        sqlite.execSQL("INSERT INTO playlists (name, createdAt) VALUES ('Roadtrip', 1000)")
        sqlite.version = 6
        sqlite.close()

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbFile.absolutePath)
                .callback(object : SupportSQLiteOpenHelper.Callback(7) {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {}
                    override fun onUpgrade(
                        db: androidx.sqlite.db.SupportSQLiteDatabase,
                        oldVersion: Int,
                        newVersion: Int
                    ) {
                        AbirDatabase.MIGRATION_6_7.migrate(db)
                    }
                })
                .build()
        )
        val upgraded = helper.writableDatabase
        upgraded.query("PRAGMA table_info(playlists)").use { cursor ->
            val columns = mutableListOf<String>()
            val nameIdx = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) {
                columns.add(cursor.getString(nameIdx))
            }
            assertTrue(columns.contains("coverUri"))
        }
        upgraded.query("SELECT name, coverUri FROM playlists WHERE name = 'Roadtrip'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("Roadtrip", c.getString(0))
        }
        helper.close()
        dbFile.delete()
    }

    @Test
    fun daoEditAndBatchDeleteOperations_updateAndDeleteAllTargets() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AbirDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val dao = db.abirDao()

        try {
            // Music Playlist cover + title update
            val plId = dao.createPlaylist(PlaylistEntity(name = "Chill Mix"))
            dao.updatePlaylistDetails(plId, "Obsidian Chill", "file:///covers/chill.jpg")
            val playlists = dao.observePlaylistsWithTracks().first()
            assertEquals("Obsidian Chill", playlists.first().playlist.name)
            assertEquals("file:///covers/chill.jpg", playlists.first().playlist.coverUri)

            // Network Stream edit + batch delete
            val s1 = dao.upsertStream(
                NetworkStreamEntity(name = "Live 1", url = "http://old.example.com/1.m3u8", protocol = "HLS")
            )
            val s2 = dao.upsertStream(
                NetworkStreamEntity(name = "Live 2", url = "http://old.example.com/2.m3u8", protocol = "HLS")
            )
            dao.updateStreamDetails(s1, "Live One HD", "https://cdn.example.com/live1.mpd", "DASH", "VLC")
            val updatedStreams = dao.observeSavedStreams().first()
            assertEquals("Live One HD", updatedStreams.first { it.id == s1 }.name)
            assertEquals("https://cdn.example.com/live1.mpd", updatedStreams.first { it.id == s1 }.url)
            assertEquals("VLC", updatedStreams.first { it.id == s1 }.preferredEngine)
            dao.deleteStreamsByIds(listOf(s1, s2))
            assertTrue(dao.observeSavedStreams().first().isEmpty())

            // Stream Playlist edit + item batch delete + playlist batch delete
            val sp1 = dao.createStreamPlaylist(StreamPlaylistEntity(name = "Sports", sourceUrl = "http://old/list.m3u"))
            dao.updateStreamPlaylistDetails(sp1, "Global Sports", "https://new/sports.m3u8")
            dao.insertStreamPlaylistItems(
                listOf(
                    StreamPlaylistItemEntity(playlistId = sp1, name = "Ch A", url = "http://a.m3u8", protocol = "HLS"),
                    StreamPlaylistItemEntity(playlistId = sp1, name = "Ch B", url = "http://b.m3u8", protocol = "HLS")
                )
            )
            val spWithItems = dao.observeStreamPlaylists().first().first()
            assertEquals("Global Sports", spWithItems.playlist.name)
            assertEquals("https://new/sports.m3u8", spWithItems.playlist.sourceUrl)
            assertEquals(2, spWithItems.items.size)
            dao.deleteStreamPlaylistItemsByIds(spWithItems.items.map { it.id })
            assertTrue(dao.observeStreamPlaylists().first().first().items.isEmpty())
            dao.clearStreamPlaylistItemsForPlaylists(listOf(sp1))
            dao.deleteStreamPlaylistsByIds(listOf(sp1))
            assertTrue(dao.observeStreamPlaylists().first().isEmpty())

            // Xtream Server edit + batch delete
            val x1 = dao.upsertXtreamServer(
                XtreamServerEntity(name = "Old IPTV", serverUrl = "http://old:8080", username = "u1", password = "p1")
            )
            dao.updateXtreamServerDetails(x1, "Prime IPTV", "https://prime.tv:8443", "abir", "pass99")
            val server = dao.observeXtreamServers().first().first()
            assertEquals("Prime IPTV", server.name)
            assertEquals("https://prime.tv:8443", server.serverUrl)
            assertEquals("abir", server.username)
            assertEquals("pass99", server.password)
            dao.deleteXtreamServersByIds(listOf(x1))
            assertTrue(dao.observeXtreamServers().first().isEmpty())
        } finally {
            db.close()
        }
    }
}
