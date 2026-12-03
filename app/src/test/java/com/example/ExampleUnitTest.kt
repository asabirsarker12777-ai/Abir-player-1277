package com.example

import androidx.compose.ui.graphics.Color
import com.example.data.download.MediaDownloadManager
import com.example.data.mediastore.isDistinctAlbumName
import com.example.data.network.XtreamApiClient
import com.example.data.repository.MediaRepository
import com.example.model.AccentPreset
import com.example.model.AudioTrack
import com.example.model.SortField
import com.example.model.StreamProtocol
import com.example.model.VideoItem
import com.example.ui.MainViewModel
import com.example.ui.theme.buildAbirGlassPalette
import com.example.ui.util.formatDuration
import com.example.ui.util.formatFileSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun streamProtocolDetection_isAccurate() {
        assertEquals(StreamProtocol.RTSP, StreamProtocol.detect("rtsp://192.168.1.50:554/stream1"))
        assertEquals(StreamProtocol.RTMP, StreamProtocol.detect("rtmp://live.example.com/app/streamKey"))
        assertEquals(StreamProtocol.RTMP, StreamProtocol.detect("rtmps://live.example.com/app/streamKey"))
        assertEquals(StreamProtocol.DASH, StreamProtocol.detect("https://cdn.example.com/manifest.mpd"))
        assertEquals(StreamProtocol.HLS, StreamProtocol.detect("https://example.com/live/master.m3u8"))
        assertEquals(StreamProtocol.HTTPS, StreamProtocol.detect("https://cdn.example.com/video.mp4"))
        assertEquals(StreamProtocol.HTTP, StreamProtocol.detect("http://192.168.0.10:8080/movie.mkv"))
    }

    @Test
    fun durationFormatting_isAccurate() {
        assertEquals("0:00", formatDuration(0L))
        assertEquals("0:45", formatDuration(45_000L))
        assertEquals("3:05", formatDuration(185_000L))
        assertEquals("1:02:09", formatDuration(3_729_000L))
    }

    @Test
    fun fileSizeFormatting_isAccurate() {
        assertEquals("", formatFileSize(0L))
        assertEquals("512 KB", formatFileSize(512L * 1024L))
        assertEquals("12.5 MB", formatFileSize((12.5 * 1024 * 1024).toLong()))
    }

    @Test
    fun youtubeVideoIdExtraction_supportsStandardShortAndShortsLinks() {
        assertEquals("dQw4w9WgXcQ", MediaDownloadManager.extractYouTubeVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", MediaDownloadManager.extractYouTubeVideoId("https://youtu.be/dQw4w9WgXcQ?si=123"))
        assertEquals("abc123XYZ", MediaDownloadManager.extractYouTubeVideoId("https://youtube.com/shorts/abc123XYZ"))
        assertEquals("liveId99", MediaDownloadManager.extractYouTubeVideoId("https://m.youtube.com/live/liveId99"))
        assertNull(MediaDownloadManager.extractYouTubeVideoId("https://cdn.example.com/video.mp4"))
    }

    @Test
    fun httpUrlNormalization_validatesSchemeAndWhitespace() {
        assertEquals("https://example.com/video.mp4", MediaDownloadManager.normalizeHttpUrl("  HTTPS://example.com/video.mp4 "))
        assertEquals("http://example.com/audio.m4a", MediaDownloadManager.normalizeHttpUrl("http://example.com/audio.m4a"))
        assertNull(MediaDownloadManager.normalizeHttpUrl("ftp://example.com/file.mp4"))
        assertNull(MediaDownloadManager.normalizeHttpUrl(""))
    }

    @Test
    fun pinHashing_isDeterministicAndDistinct() {
        val hash1 = MainViewModel.hashPin("1234")
        val hash2 = MainViewModel.hashPin("1234")
        val hashOther = MainViewModel.hashPin("4321")
        assertEquals(64, hash1.length)
        assertEquals(hash1, hash2)
        assertNotEquals(hash1, hashOther)
    }

    @Test
    fun audioSorting_supportsNameDateSizeAndDuration() {
        val tracks = listOf(
            AudioTrack(1, "u1", "Zulu", "A", "Alb", 1, 180_000L, "audio/mpeg", 3_000L, 100L, null, "Music", "MP3"),
            AudioTrack(2, "u2", "Alpha", "B", "Alb", 1, 60_000L, "audio/mpeg", 9_000L, 300L, null, "Music", "MP3"),
            AudioTrack(3, "u3", "Mango", "C", "Alb", 1, 240_000L, "audio/mpeg", 1_000L, 200L, null, "Music", "MP3")
        )

        assertEquals(listOf("Alpha", "Mango", "Zulu"), MainViewModel.sortAudioTracks(tracks, SortField.NAME, true).map { it.title })
        assertEquals(listOf("Zulu", "Mango", "Alpha"), MainViewModel.sortAudioTracks(tracks, SortField.NAME, false).map { it.title })
        assertEquals(listOf("Zulu", "Mango", "Alpha"), MainViewModel.sortAudioTracks(tracks, SortField.DATE, true).map { it.title })
        assertEquals(listOf("Alpha", "Mango", "Zulu"), MainViewModel.sortAudioTracks(tracks, SortField.DATE, false).map { it.title })
        assertEquals(listOf("Mango", "Zulu", "Alpha"), MainViewModel.sortAudioTracks(tracks, SortField.SIZE, true).map { it.title })
        assertEquals(listOf("Alpha", "Zulu", "Mango"), MainViewModel.sortAudioTracks(tracks, SortField.DURATION, true).map { it.title })
    }

    @Test
    fun videoSorting_supportsNameDateSizeAndDuration() {
        val videos = listOf(
            VideoItem(1, "v1", "Zebra", "Cam", "b1", 50_000L, 1920, 1080, 500L, 20L, "video/mp4"),
            VideoItem(2, "v2", "Beta", "Cam", "b1", 10_000L, 1280, 720, 900L, 30L, "video/mp4"),
            VideoItem(3, "v3", "Apollo", "Cam", "b1", 90_000L, 3840, 2160, 100L, 10L, "video/mp4")
        )

        assertEquals(listOf("Apollo", "Beta", "Zebra"), MainViewModel.sortVideos(videos, SortField.NAME, true).map { it.title })
        assertEquals(listOf("Apollo", "Zebra", "Beta"), MainViewModel.sortVideos(videos, SortField.DATE, true).map { it.title })
        assertEquals(listOf("Beta", "Zebra", "Apollo"), MainViewModel.sortVideos(videos, SortField.SIZE, false).map { it.title })
        assertEquals(listOf("Beta", "Zebra", "Apollo"), MainViewModel.sortVideos(videos, SortField.DURATION, true).map { it.title })
    }

    @Test
    fun xtreamServerUrlAndLiveBuilder_formatUrlsCorrectly() {
        assertEquals("http://tv.example.com:8080", XtreamApiClient.normalizeServerUrl("tv.example.com:8080/"))
        assertEquals("https://iptv.example.com", XtreamApiClient.normalizeServerUrl("https://iptv.example.com/player_api.php?username=a"))
        assertEquals(
            "http://tv.example.com:8080/live/alice/secret/42.m3u8",
            XtreamApiClient.buildLiveStreamUrl("tv.example.com:8080", "alice", "secret", "42", useHls = true)
        )
        assertEquals(
            "http://tv.example.com:8080/live/alice/secret/42.ts",
            XtreamApiClient.buildLiveStreamUrl("http://tv.example.com:8080/", "alice", "secret", "42", useHls = false)
        )
    }

    @Test
    fun albumArtFallback_rejectsGenericOrFolderNamedAlbums() {
        assertFalse(isDistinctAlbumName("Singles", "Music"))
        assertFalse(isDistinctAlbumName("Download", "Download"))
        assertFalse(isDistinctAlbumName("Unknown", "Music"))
        assertFalse(isDistinctAlbumName("MyMix", "MyMix"))
        assertTrue(isDistinctAlbumName("Random Access Memories", "Music"))
    }

    @Test
    fun m3uParser_extractsLogosCategoriesHeadersAndNewProtocols() {
        val sampleM3u = """
            #EXTM3U
            #EXTINF:-1 tvg-name="Sports One" tvg-logo="https://cdn.example.com/sports.png" group-title="Sports",Sports One HD
            #EXTVLCOPT:http-user-agent=AbirAgent/1.0
            #EXTVLCOPT:http-referrer=https://portal.example.com/
            https://stream.example.com/live/sports.mpd
            #EXTINF:-1,RTMP Cam
            #EXTGRP:Cameras
            rtmp://cam.example.com/live/cam1
        """.trimIndent()

        val channels = MediaRepository.parseM3uContent(sampleM3u)
        assertEquals(2, channels.size)
        assertEquals("Sports One HD", channels[0].name)
        assertEquals("Sports", channels[0].category)
        assertEquals("https://cdn.example.com/sports.png", channels[0].logoUrl)
        assertEquals("AbirAgent/1.0", channels[0].userAgent)
        assertEquals("https://portal.example.com/", channels[0].referrer)
        assertEquals("https://stream.example.com/live/sports.mpd", channels[0].url)

        assertEquals("RTMP Cam", channels[1].name)
        assertEquals("Cameras", channels[1].category)
        assertNull(channels[1].logoUrl)
        assertEquals("rtmp://cam.example.com/live/cam1", channels[1].url)
    }

    @Test
    fun securityAnswerHash_normalizesWhitespaceAndCase() {
        val h1 = MainViewModel.hashSecurityAnswer("  Fluffy  ")
        val h2 = MainViewModel.hashSecurityAnswer("fluffy")
        val h3 = MainViewModel.hashSecurityAnswer("Rex")
        assertEquals(64, h1.length)
        assertEquals(h1, h2)
        assertNotEquals(h1, h3)
    }

    @Test
    fun customAccentPalette_computesContrastAndTranslucency() {
        val brightAccent = buildAbirGlassPalette(
            isDark = true,
            accentPreset = AccentPreset.RED,
            customAccentHex = 0xFFFFFF00L,
            hasCustomBackground = true
        )
        assertEquals(Color(0xFFFFFF00L), brightAccent.accent)
        assertEquals(Color.Black, brightAccent.onAccent)
        assertTrue(brightAccent.glassSurface.alpha < 0.7f)
    }

    @Test
    fun signedCdnMp4Url_parsesIntactAndUsesPlayerUserAgent() {
        val signedUrl = "https://bcdn.hakunaymatata.com/resource/h265/fd4f8cb653e97288234e8b2edc98eb4e.mp4?sign=aa6fc016dfa11a63035e56aef352266e&t=1796130666"
        val resolved = com.example.data.network.NetworkHttpClient.parseStreamUrlAndHeaders(signedUrl)
        assertEquals(signedUrl, resolved.url)
        assertEquals(com.example.data.network.NetworkHttpClient.DEFAULT_USER_AGENT, resolved.userAgent)
        assertFalse(resolved.userAgent.startsWith("Mozilla/5.0"))
        assertEquals(StreamProtocol.HTTPS, StreamProtocol.detect(resolved.url))

        val m3u = """
            #EXTM3U
            #EXTINF:-1,Dragon Ball Super H265
            https://bcdn.hakunaymatata.com/resource/h265/fd4f8cb653e97288234e8b2edc98eb4e.mp4?sign=aa6fc016dfa11a63035e56aef352266e&amp;t=1796130666
        """.trimIndent()
        val parsed = MediaRepository.parseM3uContent(m3u)
        assertEquals(1, parsed.size)
        assertEquals(signedUrl, parsed[0].url)
    }

    @Test
    fun ffmpegPriorityMimes_coverDolbyDtsAndBroadcastAudio() {
        assertTrue(com.example.player.AbirRenderersFactory.shouldPreferFfmpegForMime(androidx.media3.common.MimeTypes.AUDIO_AC3))
        assertTrue(com.example.player.AbirRenderersFactory.shouldPreferFfmpegForMime(androidx.media3.common.MimeTypes.AUDIO_E_AC3))
        assertTrue(com.example.player.AbirRenderersFactory.shouldPreferFfmpegForMime(androidx.media3.common.MimeTypes.AUDIO_DTS))
        assertTrue(com.example.player.AbirRenderersFactory.shouldPreferFfmpegForMime(androidx.media3.common.MimeTypes.AUDIO_DTS_HD))
        assertTrue(com.example.player.AbirRenderersFactory.shouldPreferFfmpegForMime(androidx.media3.common.MimeTypes.AUDIO_TRUEHD))
        assertTrue(com.example.player.AbirRenderersFactory.shouldPreferFfmpegForMime(androidx.media3.common.MimeTypes.AUDIO_MPEG_L2))
        assertFalse(com.example.player.AbirRenderersFactory.shouldPreferFfmpegForMime(androidx.media3.common.MimeTypes.AUDIO_AAC))
    }

    @Test
    fun appUpdateUrlNormalization_mapsGithubRepoAndRejectsInvalid() {
        assertEquals(
            "https://api.github.com/repos/asabirsarker12777-ai/Abir-player/releases/latest",
            com.example.data.update.AppUpdateManager.normalizeUpdateUrl(
                com.example.data.update.AppUpdateManager.DEFAULT_UPDATE_SOURCE_URL
            )
        )
        assertEquals(
            "https://api.github.com/repos/asabirsarker12777-ai/Abir-player/releases/latest",
            com.example.data.update.AppUpdateManager.normalizeUpdateUrl(
                "https://github.com/asabirsarker12777-ai/Abir-player/commits?author=asabirsarker12777-ai"
            )
        )
        assertEquals(
            "https://api.github.com/repos/abir/abir-player/releases/latest",
            com.example.data.update.AppUpdateManager.normalizeUpdateUrl("https://github.com/abir/abir-player")
        )
        assertEquals(
            "https://api.github.com/repos/abir/abir-player/releases/latest",
            com.example.data.update.AppUpdateManager.normalizeUpdateUrl("github.com/abir/abir-player/releases/latest")
        )
        assertEquals(
            "https://cdn.example.com/abir/version.json",
            com.example.data.update.AppUpdateManager.normalizeUpdateUrl("https://cdn.example.com/abir/version.json")
        )
        assertNull(com.example.data.update.AppUpdateManager.normalizeUpdateUrl("ftp://example.com/version.json"))
        assertNull(com.example.data.update.AppUpdateManager.normalizeUpdateUrl("  "))
    }

    @Test
    fun appUpdateManifestParser_parsesGithubAndCustomJsonAndComparesVersions() {
        val githubJson = """
            {
              "tag_name": "v1.2.0",
              "name": "ABIR PLAYER v1.2",
              "body": "Improved Xtreme Audio\nversionCode: 4",
              "assets": [
                {
                  "name": "abir-player-release.apk",
                  "size": 24123456,
                  "browser_download_url": "https://github.com/abir/abir-player/releases/download/v1.2.0/abir-player-release.apk"
                }
              ]
            }
        """.trimIndent()

        val ghInfo = com.example.data.update.AppUpdateManager.parseUpdateManifest(githubJson).getOrThrow()
        assertEquals(4, ghInfo.versionCode)
        assertEquals("1.2.0", ghInfo.versionName)
        assertEquals(24123456L, ghInfo.sizeBytes)
        assertTrue(ghInfo.apkUrl.endsWith(".apk"))
        assertTrue(
            com.example.data.update.AppUpdateManager.isRemoteVersionNewer(
                remoteCode = ghInfo.versionCode,
                remoteName = ghInfo.versionName,
                currentCode = 1,
                currentName = "1.0"
            )
        )

        val customJson = """
            {
              "versionCode": 1,
              "versionName": "1.0.2",
              "apkUrl": "https://mysite.com/builds/abir-1.0.2.apk",
              "changelog": "Minor patch"
            }
        """.trimIndent()
        val customInfo = com.example.data.update.AppUpdateManager.parseUpdateManifest(customJson).getOrThrow()
        assertEquals("1.0.2", customInfo.versionName)
        assertTrue(
            com.example.data.update.AppUpdateManager.isRemoteVersionNewer(
                remoteCode = customInfo.versionCode,
                remoteName = customInfo.versionName,
                currentCode = 1,
                currentName = "1.0"
            )
        )
        assertFalse(
            com.example.data.update.AppUpdateManager.isRemoteVersionNewer(
                remoteCode = 1,
                remoteName = "1.0",
                currentCode = 1,
                currentName = "1.0"
            )
        )
    }
}
