package com.example

import androidx.compose.ui.graphics.Color
import com.example.data.download.MediaDownloadManager
import com.example.data.mediastore.isDistinctAlbumName
import com.example.data.network.XtreamApiClient
import com.example.data.repository.MediaRepository
import com.example.model.AccentPreset
import com.example.model.AudioTrack
import com.example.model.BackgroundPreset
import com.example.model.PrivateLockType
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
    fun resolutionBadgeFormatting_usesShorterSideAndCommonNames() {
        assertEquals("1080p", com.example.ui.util.formatResolutionBadge(1080, 1920))
        assertEquals("1080p", com.example.ui.util.formatResolutionBadge(1920, 1080))
        assertEquals("720p", com.example.ui.util.formatResolutionBadge(720, 1280))
        assertEquals("4K", com.example.ui.util.formatResolutionBadge(2160, 3840))
        assertEquals("4K", com.example.ui.util.formatResolutionBadge(3840, 2160))
        assertEquals("2K", com.example.ui.util.formatResolutionBadge(1440, 2560))
        assertEquals("720p", com.example.ui.util.formatResolutionBadge(0, 720))
        assertNull(com.example.ui.util.formatResolutionBadge(0, 0))
    }

    @Test
    fun mediaDownloaderApiParsers_parseInfoAndDownloadLinksAccurately() {
        assertEquals("https://abir-media-server.onrender.com", MediaDownloadManager.API_BASE_URL)

        val infoJson = """
            {
              "title": "Sample Archive Clip",
              "author": "Personal Archive",
              "thumbnail": "https://cdn.example.com/thumb.jpg",
              "durationLabel": "04:12",
              "formats": [
                { "formatId": "720p", "label": "720p MP4", "ext": "mp4", "mediaType": "VIDEO", "sizeBytes": 12582912 },
                { "formatId": "1080p_v", "label": "1080p MP4", "ext": "mp4", "mediaType": "video", "downloadUrl": "https://cdn.example.com/v1080.mp4", "audioUrl": "https://cdn.example.com/a128.m4a", "sizeBytes": -1 },
                { "formatId": "480p", "label": "480p MP4", "ext": "mp4", "mediaType": "VIDEO", "sizeBytes": 7340032 },
                { "formatId": "mp3", "label": "MP3 Audio", "ext": "mp3", "mediaType": "AUDIO", "sizeBytes": 3145728 }
              ]
            }
        """.trimIndent()

        val parsedInfo = MediaDownloadManager.parseMediaInfoResponse("https://example.com/archive/clip", infoJson).getOrThrow()
        assertEquals("Sample Archive Clip", parsedInfo.title)
        assertEquals("Personal Archive", parsedInfo.author)
        assertEquals("https://cdn.example.com/thumb.jpg", parsedInfo.thumbnailUrl)
        assertEquals("04:12", parsedInfo.durationLabel)
        assertEquals(4, parsedInfo.options.size)
        assertEquals("720p MP4", parsedInfo.options[0].label)
        assertNull(parsedInfo.options[0].audioUrl)
        assertEquals("1080p MP4", parsedInfo.options[1].label)
        assertEquals(com.example.model.DownloadMediaType.MP4, parsedInfo.options[1].mediaType)
        assertEquals("https://cdn.example.com/v1080.mp4", parsedInfo.options[1].downloadUrl)
        assertEquals("https://cdn.example.com/a128.m4a", parsedInfo.options[1].audioUrl)
        assertEquals(com.example.model.DownloadMediaType.AUDIO, parsedInfo.options[3].mediaType)
        assertEquals("audio/mpeg", parsedInfo.options[3].mimeType)

        assertTrue(com.example.data.download.YoutubeExtractor.isYoutubeUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertTrue(com.example.data.download.YoutubeExtractor.isYoutubeUrl("https://youtu.be/dQw4w9WgXcQ"))
        assertFalse(com.example.data.download.YoutubeExtractor.isYoutubeUrl("https://www.facebook.com/reel/123456789"))
        assertFalse(com.example.data.download.YoutubeExtractor.isYoutubeUrl("https://www.instagram.com/reel/ABC123/"))
        assertFalse(com.example.data.download.YoutubeExtractor.isYoutubeUrl("https://vimeo.com/123456"))

        assertTrue(MediaDownloadManager.parseMediaInfoResponse("https://example.com/archive/clip", """{"title":"No Formats"}""").isFailure)

        val directLink = MediaDownloadManager.parseDownloadLinkResponse("""{"downloadUrl":"/files/clip_720p.mp4"}""").getOrThrow()
        assertEquals("https://abir-media-server.onrender.com/files/clip_720p.mp4", directLink)

        val unreachableMsg = MediaDownloadManager.mapBackendFailureMessage(java.net.ConnectException("Connection refused"), "/api/info")
        assertTrue(unreachableMsg.contains("https://abir-media-server.onrender.com"))

        val customUnreachableMsg = MediaDownloadManager.mapBackendFailureMessage(
            java.net.ConnectException("Connection refused"),
            "/api/info",
            "https://abir-media.onrender.com"
        )
        assertTrue(customUnreachableMsg.contains("https://abir-media.onrender.com"))
    }

    @Test
    fun downloaderServerUrlNormalization_supportsLocalhostRenderAndRejectsInvalid() {
        assertEquals("http://localhost:5000", MediaDownloadManager.normalizeServerBaseUrl("http://localhost:5000/"))
        assertEquals("http://localhost:5000", MediaDownloadManager.normalizeServerBaseUrl("localhost:5000"))
        assertEquals("http://192.168.1.25:5000", MediaDownloadManager.normalizeServerBaseUrl("192.168.1.25:5000/"))
        assertEquals("https://abir-media.onrender.com", MediaDownloadManager.normalizeServerBaseUrl("https://abir-media.onrender.com/"))
        assertEquals("https://abir-media.onrender.com", MediaDownloadManager.normalizeServerBaseUrl("abir-media.onrender.com"))
        assertNull(MediaDownloadManager.normalizeServerBaseUrl("ftp://abir-media.onrender.com"))
        assertNull(MediaDownloadManager.normalizeServerBaseUrl("   "))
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
            "https://api.github.com/repos/asabirsarker12777-ai/Abir-player-1277/releases/latest",
            com.example.data.update.AppUpdateManager.normalizeUpdateUrl(
                com.example.data.update.AppUpdateManager.DEFAULT_UPDATE_SOURCE_URL
            )
        )
        assertEquals(
            "https://api.github.com/repos/asabirsarker12777-ai/Abir-player-1277/releases/latest",
            com.example.data.update.AppUpdateManager.normalizeUpdateUrl(
                "https://github.com/asabirsarker12777-ai/Abir-player-1277/commits?author=asabirsarker12777-ai"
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
              "fallbackApkUrl": "https://mirror.mysite.com/abir-1.0.2.apk",
              "changelog": "Minor patch"
            }
        """.trimIndent()
        val customInfo = com.example.data.update.AppUpdateManager.parseUpdateManifest(customJson).getOrThrow()
        assertEquals("1.0.2", customInfo.versionName)
        assertEquals(listOf("https://mirror.mysite.com/abir-1.0.2.apk"), customInfo.fallbackApkUrls)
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

        val repoRef = com.example.data.update.AppUpdateManager.extractGitHubRepoRef(
            com.example.data.update.AppUpdateManager.DEFAULT_UPDATE_SOURCE_URL
        )
        assertEquals("asabirsarker12777-ai", repoRef?.owner)
        assertEquals("Abir-player-1277", repoRef?.repo)
        val candidates = com.example.data.update.AppUpdateManager.buildCandidateManifestUrls(
            "https://api.github.com/repos/asabirsarker12777-ai/Abir-player-1277/releases/latest",
            repoRef
        )
        assertTrue(candidates.contains("https://asabirsarker12777-ai.github.io/Abir-player-1277/version.json"))
        assertTrue(candidates.contains("https://raw.githubusercontent.com/asabirsarker12777-ai/Abir-player-1277/main/docs/version.json"))
    }

    @Test
    fun vaultMultiLockValidationAndHashing_supportsPinPatternAndAlphanumeric() {
        assertEquals("0-1-4-8", MainViewModel.formatPatternNodes(listOf(0, 1, 4, 4, 8, 99)))
        assertNull(MainViewModel.validateVaultSecret(PrivateLockType.PIN, "2580"))
        assertTrue(MainViewModel.validateVaultSecret(PrivateLockType.PIN, "12") != null)
        assertNull(MainViewModel.validateVaultSecret(PrivateLockType.PATTERN, "0-1-2-5"))
        assertTrue(MainViewModel.validateVaultSecret(PrivateLockType.PATTERN, "0-1-2") != null)
        assertNull(MainViewModel.validateVaultSecret(PrivateLockType.ALPHANUMERIC, "Abir2026"))
        assertTrue(MainViewModel.validateVaultSecret(PrivateLockType.ALPHANUMERIC, "ab1") != null)

        val patternHash1 = MainViewModel.hashVaultSecret(PrivateLockType.PATTERN, "0-1-4-7")
        val patternHash2 = MainViewModel.hashVaultSecret(PrivateLockType.PATTERN, "0-1-4-7-1")
        val alphaHash = MainViewModel.hashVaultSecret(PrivateLockType.ALPHANUMERIC, "Abir2026")
        assertEquals(64, patternHash1.length)
        assertEquals(patternHash1, patternHash2)
        assertNotEquals(patternHash1, alphaHash)
        assertEquals(
            MainViewModel.hashPin("1234"),
            MainViewModel.hashVaultSecret(PrivateLockType.PIN, "1234")
        )
    }

    @Test
    fun backgroundPresetPalettes_produceDistinctDarkAndWhiteGradients() {
        val darkBlue = buildAbirGlassPalette(
            isDark = true,
            accentPreset = AccentPreset.BLUE,
            backgroundPreset = BackgroundPreset.PREMIUM_DARK_BLUE
        )
        val whiteDarkBlue = buildAbirGlassPalette(
            isDark = false,
            accentPreset = AccentPreset.BLUE,
            backgroundPreset = BackgroundPreset.PREMIUM_DARK_BLUE
        )
        val royalDark = buildAbirGlassPalette(
            isDark = true,
            accentPreset = AccentPreset.ROYAL_BLUE,
            backgroundPreset = BackgroundPreset.ROYAL_INDIGO
        )
        val pastelWhite = buildAbirGlassPalette(
            isDark = false,
            accentPreset = AccentPreset.ROYAL_BLUE,
            backgroundPreset = BackgroundPreset.PASTEL_MIST
        )

        assertEquals(3, darkBlue.backgroundGradient.size)
        assertEquals(3, whiteDarkBlue.backgroundGradient.size)
        assertNotEquals(darkBlue.background, whiteDarkBlue.background)
        assertNotEquals(darkBlue.backgroundGradient, royalDark.backgroundGradient)
        assertNotEquals(whiteDarkBlue.backgroundGradient, pastelWhite.backgroundGradient)
    }

    @Test
    fun snowfallPhysics_generatesValidBoundedFlakes() {
        val flakes = com.example.ui.components.SnowfallPhysics.generateSnowflakes(count = 58, seed = 42L)
        assertEquals(58, flakes.size)
        assertTrue(flakes.all { it.startXFraction in 0f..1f })
        assertTrue(flakes.all { it.radiusDp > 0f && it.speedDpPerSec > 0f })
        assertTrue(flakes.all { it.baseAlpha in 0f..1f })
        assertTrue(flakes.any { it.isCrystal })
        assertTrue(com.example.ui.components.SnowfallPhysics.generateSnowflakes(0).isEmpty())
    }

    @Test
    fun videoToAudioConverter_sanitizesTitlesAndBuildsValidWavHeader() {
        assertEquals("Concert Clip", com.example.data.converter.VideoToAudioConverter.stripExtension("Concert Clip.mp4"))
        assertEquals("My_Song_2026", com.example.data.converter.VideoToAudioConverter.sanitizeFileTitle("My/Song:2026.mkv"))
        assertTrue(com.example.data.converter.VideoToAudioConverter.sanitizeFileTitle("   ").startsWith("abir_audio_"))

        val header = com.example.data.converter.VideoToAudioConverter.buildWavHeader(
            pcmDataSize = 1024L,
            sampleRate = 48_000,
            channels = 2,
            bitsPerSample = 16
        )
        assertEquals(44, header.size)
        assertEquals("RIFF", String(header.copyOfRange(0, 4), Charsets.US_ASCII))
        assertEquals("WAVE", String(header.copyOfRange(8, 12), Charsets.US_ASCII))
        assertEquals("fmt ", String(header.copyOfRange(12, 16), Charsets.US_ASCII))
        assertEquals("data", String(header.copyOfRange(36, 40), Charsets.US_ASCII))
    }

    @Test
    fun dualStreamDownloadHelpers_encodeParseAndContentRangeWorkCorrectly() {
        val videoUrl = "https://rr1---sn-example.googlevideo.com/videoplayback?itag=137"
        val audioUrl = "https://rr1---sn-example.googlevideo.com/videoplayback?itag=140"
        val encoded = MediaDownloadManager.encodeDualStreamUrls(videoUrl, audioUrl)
        val parsed = MediaDownloadManager.parseDualStreamUrls(encoded)
        assertEquals(videoUrl to audioUrl, parsed)
        assertNull(MediaDownloadManager.parseDualStreamUrls(videoUrl))

        assertEquals(26_214_400L, MediaDownloadManager.parseTotalFromContentRange("bytes 0-9437183/26214400"))
        assertEquals(5_120_000L, MediaDownloadManager.parseTotalFromContentRange("bytes */5120000"))
        assertNull(MediaDownloadManager.parseTotalFromContentRange("bytes 0-100/*"))
        assertNull(MediaDownloadManager.parseTotalFromContentRange(null))
        assertEquals(9L * 1024L * 1024L, MediaDownloadManager.CHUNK_SIZE_BYTES)
    }

    @Test
    fun youtubeStreamRefreshMatcher_selectsExactQualityAndStreamMode() {
        val options = listOf(
            com.example.model.DownloadOption(
                id = "prog_360",
                label = "360p MP4",
                mediaType = com.example.model.DownloadMediaType.MP4,
                formatId = "18",
                ext = "mp4",
                mimeType = "video/mp4",
                downloadUrl = "https://fresh.googlevideo.com/prog360",
                audioUrl = null
            ),
            com.example.model.DownloadOption(
                id = "vonly_1080",
                label = "1080p MP4",
                mediaType = com.example.model.DownloadMediaType.MP4,
                formatId = "137",
                ext = "mp4",
                mimeType = "video/mp4",
                downloadUrl = "https://fresh.googlevideo.com/v1080",
                audioUrl = "https://fresh.googlevideo.com/a140"
            ),
            com.example.model.DownloadOption(
                id = "aud_128",
                label = "Audio 128kbps M4A",
                mediaType = com.example.model.DownloadMediaType.AUDIO,
                formatId = "140",
                ext = "m4a",
                mimeType = "audio/mp4",
                downloadUrl = "https://fresh.googlevideo.com/a140",
                audioUrl = null
            )
        )

        val matchedDual = MediaDownloadManager.selectMatchingRefreshOption(
            options = options,
            qualityLabel = "1080p MP4",
            mediaType = com.example.model.DownloadMediaType.MP4.name,
            mimeType = "video/mp4",
            requireDualStream = true
        )
        assertEquals("https://fresh.googlevideo.com/v1080", matchedDual?.downloadUrl)
        assertEquals("https://fresh.googlevideo.com/a140", matchedDual?.audioUrl)

        val matchedAudio = MediaDownloadManager.selectMatchingRefreshOption(
            options = options,
            qualityLabel = "Audio 128kbps M4A",
            mediaType = com.example.model.DownloadMediaType.AUDIO.name,
            mimeType = "audio/mp4",
            requireDualStream = false
        )
        assertEquals("https://fresh.googlevideo.com/a140", matchedAudio?.downloadUrl)
        assertNull(matchedAudio?.audioUrl)
    }

    @Test
    fun youtubeMultiAudioHelpers_formatLabelsAndApplySelectedTrack() {
        assertEquals(
            "English",
            com.example.data.download.YoutubeExtractor.resolveReadableLanguage(
                locale = java.util.Locale.ENGLISH,
                rawTrackName = "English original",
                includeCountry = false
            )
        )
        assertEquals(
            "Hindi",
            com.example.data.download.YoutubeExtractor.resolveReadableLanguage(
                locale = java.util.Locale.forLanguageTag("hi"),
                rawTrackName = "Hindi (dubbed)",
                includeCountry = false
            )
        )
        assertEquals(
            "English (original)",
            com.example.data.download.YoutubeExtractor.formatAudioTrackChipLabel(
                language = "English",
                trackType = org.schabi.newpipe.extractor.stream.AudioTrackType.ORIGINAL
            )
        )
        assertEquals(
            "Hindi (dubbed)",
            com.example.data.download.YoutubeExtractor.formatAudioTrackChipLabel(
                language = "Hindi",
                trackType = org.schabi.newpipe.extractor.stream.AudioTrackType.DUBBED
            )
        )

        val originalTrack = com.example.model.AudioTrackOption(
            id = "en_orig",
            label = "English (original)",
            language = "English",
            isOriginal = true,
            url = "https://cdn.example.com/audio_en.m4a"
        )
        val hindiTrack = com.example.model.AudioTrackOption(
            id = "hi_dub",
            label = "Hindi (dubbed)",
            language = "Hindi",
            isOriginal = false,
            url = "https://cdn.example.com/audio_hi.m4a"
        )

        val videoOnlyOption = com.example.model.DownloadOption(
            id = "vonly_720",
            label = "720p MP4",
            mediaType = com.example.model.DownloadMediaType.MP4,
            formatId = "136",
            ext = "mp4",
            mimeType = "video/mp4",
            downloadUrl = "https://cdn.example.com/video_720.mp4",
            audioUrl = originalTrack.url,
            audioTracks = listOf(originalTrack, hindiTrack)
        )
        val audioOnlyOption = com.example.model.DownloadOption(
            id = "aud_128",
            label = "Audio 128kbps M4A",
            mediaType = com.example.model.DownloadMediaType.AUDIO,
            formatId = "140",
            ext = "m4a",
            mimeType = "audio/mp4",
            downloadUrl = originalTrack.url,
            audioTracks = listOf(originalTrack, hindiTrack)
        )

        val appliedVideoOriginal = com.example.data.download.YoutubeExtractor.applySelectedAudioTrack(videoOnlyOption, originalTrack)
        assertEquals("720p MP4", appliedVideoOriginal.label)
        assertEquals(originalTrack.url, appliedVideoOriginal.audioUrl)

        val appliedVideoHindi = com.example.data.download.YoutubeExtractor.applySelectedAudioTrack(videoOnlyOption, hindiTrack)
        assertEquals("720p MP4 • Hindi", appliedVideoHindi.label)
        assertEquals(hindiTrack.url, appliedVideoHindi.audioUrl)

        val appliedAudioHindi = com.example.data.download.YoutubeExtractor.applySelectedAudioTrack(audioOnlyOption, hindiTrack)
        assertEquals("Audio 128kbps M4A • Hindi", appliedAudioHindi.label)
        assertEquals(hindiTrack.url, appliedAudioHindi.downloadUrl)
    }

    @Test
    fun whiteFrostedLiquidGlassPalette_scalesOpacityWithIntensityAndToggle() {
        val subtle = buildAbirGlassPalette(
            isDark = true,
            accentPreset = AccentPreset.MONOCHROME_GLOW,
            liquidGlassEnabled = true,
            liquidGlassIntensity = 0.0f
        )
        val strong = buildAbirGlassPalette(
            isDark = true,
            accentPreset = AccentPreset.MONOCHROME_GLOW,
            liquidGlassEnabled = true,
            liquidGlassIntensity = 1.0f
        )
        val disabled = buildAbirGlassPalette(
            isDark = true,
            accentPreset = AccentPreset.MONOCHROME_GLOW,
            liquidGlassEnabled = false,
            liquidGlassIntensity = 1.0f
        )

        // Dark mode Liquid Glass uses pure translucent white frost instead of black fill
        assertEquals(1f, subtle.glassSurface.red, 0.001f)
        assertEquals(1f, subtle.glassSurface.green, 0.001f)
        assertEquals(1f, subtle.glassSurface.blue, 0.001f)
        assertEquals(1f, strong.glassSurface.red, 0.001f)
        assertEquals(1f, strong.glassSurface.green, 0.001f)
        assertEquals(1f, strong.glassSurface.blue, 0.001f)

        assertTrue(subtle.glassSurface.alpha < strong.glassSurface.alpha)
        assertTrue(strong.glassSurface.alpha < 0.7f)
        assertTrue(disabled.glassSurface.alpha > 0.8f)
        assertFalse(disabled.liquidGlassEnabled)

        val lightGlass = buildAbirGlassPalette(
            isDark = false,
            accentPreset = AccentPreset.BLUE,
            liquidGlassEnabled = true,
            liquidGlassIntensity = 0.65f
        )
        assertTrue(lightGlass.glassSurface.alpha in 0.4f..0.95f)
    }

    @Test
    fun miniLabelTypography_matchesToggleBarBodyFontFamily() {
        assertEquals(
            com.example.ui.theme.BodyFontFamily,
            com.example.ui.theme.AbirTypography.labelMedium.fontFamily
        )
        assertEquals(
            com.example.ui.theme.BodyFontFamily,
            com.example.ui.theme.AbirTypography.labelSmall.fontFamily
        )
        assertEquals(
            com.example.ui.theme.AbirTypography.bodyMedium.fontFamily,
            com.example.ui.theme.AbirTypography.labelSmall.fontFamily
        )
    }

    @Test
    fun youtubeThumbnailSelector_prefersHttpsAndLargestResolution() {
        val thumbs = listOf(
            org.schabi.newpipe.extractor.Image(
                "http://i.ytimg.com/vi/abc/maxresdefault.jpg",
                720,
                1280,
                org.schabi.newpipe.extractor.Image.ResolutionLevel.HIGH
            ),
            org.schabi.newpipe.extractor.Image(
                "https://i.ytimg.com/vi/abc/hqdefault.jpg",
                360,
                480,
                org.schabi.newpipe.extractor.Image.ResolutionLevel.MEDIUM
            ),
            org.schabi.newpipe.extractor.Image(
                "//i.ytimg.com/vi/abc/maxresdefault.jpg",
                720,
                1280,
                org.schabi.newpipe.extractor.Image.ResolutionLevel.HIGH
            )
        )
        assertEquals(
            "https://i.ytimg.com/vi/abc/maxresdefault.jpg",
            com.example.data.download.YoutubeExtractor.selectBestThumbnailUrl(thumbs)
        )
    }

    @Test
    fun audioMetadataTagger_embedsMp4AtomsAndUpdatesStcoChunkOffsets() {
        fun u32(v: Int): ByteArray = byteArrayOf(
            ((v ushr 24) and 0xFF).toByte(),
            ((v ushr 16) and 0xFF).toByte(),
            ((v ushr 8) and 0xFF).toByte(),
            (v and 0xFF).toByte()
        )
        fun box(type: String, payload: ByteArray): ByteArray {
            val size = 8 + payload.size
            return u32(size) + type.toByteArray(Charsets.US_ASCII) + payload
        }

        val ftyp = box("ftyp", "M4A ".toByteArray(Charsets.US_ASCII) + u32(0) + "M4A ".toByteArray(Charsets.US_ASCII))
        val mdatPayload = ByteArray(32) { 0x5A }
        val mdat = box("mdat", mdatPayload)

        val initialStcoOffset = ftyp.size + 8 // placeholder before we compute final offset
        // Build stco -> stbl -> minf -> mdia -> trak -> moov (where mdat follows moov)
        fun buildMoov(chunkOffset: Int): ByteArray {
            val stco = box("stco", u32(0) + u32(1) + u32(chunkOffset))
            val stbl = box("stbl", stco)
            val minf = box("minf", stbl)
            val mdia = box("mdia", minf)
            val trak = box("trak", mdia)
            val mvhd = box("mvhd", ByteArray(24))
            return box("moov", mvhd + trak)
        }

        val probeMoov = buildMoov(initialStcoOffset)
        val originalChunkOffset = ftyp.size + probeMoov.size + 8
        val moov = buildMoov(originalChunkOffset)
        val originalBytes = ftyp + moov + mdat

        val tempFile = java.io.File.createTempFile("test_abir_", ".m4a")
        try {
            tempFile.writeBytes(originalBytes)
            val fakeJpeg = byteArrayOf(
                0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(),
                0x00, 0x10, 'J'.code.toByte(), 'F'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(),
                0x00, 0x01, 0x01, 0x00, 0x00, 0x01, 0xFF.toByte(), 0xD9.toByte()
            )

            val ok = com.example.data.download.AudioMetadataTagger.embedAudioMetadata(
                audioFile = tempFile,
                mimeType = "audio/mp4",
                title = "Night Drive",
                artist = "Abir Studio",
                album = "Abir Studio",
                coverJpegBytes = fakeJpeg
            )
            assertTrue(ok)

            val updated = tempFile.readBytes()
            val asIso = String(updated, Charsets.ISO_8859_1)
            assertTrue(asIso.contains("ilst"))
            assertTrue(asIso.contains("covr"))
            assertTrue(asIso.contains("Night Drive"))
            assertTrue(asIso.contains("Abir Studio"))

            // Locate mdat data start and check stco chunk offset matches exactly
            var cursor = 0
            var newMdatDataOffset = -1
            var newStcoChunkOffset = -1
            fun readInt(pos: Int): Int =
                ((updated[pos].toInt() and 0xFF) shl 24) or
                    ((updated[pos + 1].toInt() and 0xFF) shl 16) or
                    ((updated[pos + 2].toInt() and 0xFF) shl 8) or
                    (updated[pos + 3].toInt() and 0xFF)

            while (cursor + 8 <= updated.size) {
                val sz = readInt(cursor)
                val tp = String(updated, cursor + 4, 4, Charsets.US_ASCII)
                if (tp == "mdat") {
                    newMdatDataOffset = cursor + 8
                }
                cursor += sz
            }
            val stcoPos = asIso.indexOf("stco")
            assertTrue(stcoPos > 8)
            newStcoChunkOffset = readInt(stcoPos + 12)
            assertTrue(newMdatDataOffset > originalChunkOffset)
            assertEquals(newMdatDataOffset, newStcoChunkOffset)
        } finally {
            tempFile.delete()
        }
    }

    @Test
    fun audioMetadataTagger_embedsId3v23TagsAndApicIntoMp3() {
        val tempFile = java.io.File.createTempFile("test_abir_", ".mp3")
        try {
            // Minimal MP3 frame sync header + dummy frame body
            val mp3Bytes = ByteArray(128)
            mp3Bytes[0] = 0xFF.toByte()
            mp3Bytes[1] = 0xFB.toByte()
            tempFile.writeBytes(mp3Bytes)

            val fakeJpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte())
            val ok = com.example.data.download.AudioMetadataTagger.embedAudioMetadata(
                audioFile = tempFile,
                mimeType = "audio/mpeg",
                title = "Skyline",
                artist = "Abir Channel",
                album = "Abir Channel",
                coverJpegBytes = fakeJpeg
            )
            assertTrue(ok)
            val updated = tempFile.readBytes()
            assertEquals('I'.code.toByte(), updated[0])
            assertEquals('D'.code.toByte(), updated[1])
            assertEquals('3'.code.toByte(), updated[2])
            assertEquals(3.toByte(), updated[3]) // ID3v2.3
            val ascii = String(updated, Charsets.ISO_8859_1)
            assertTrue(ascii.contains("TIT2"))
            assertTrue(ascii.contains("TPE1"))
            assertTrue(ascii.contains("TALB"))
            assertTrue(ascii.contains("APIC"))
            assertTrue(ascii.contains("image/jpeg"))
        } finally {
            tempFile.delete()
        }
    }

    @Test
    fun hazeGlassConfig_computesBlurRadiusAndWhiteFrostTints() {
        val defaultPalette = buildAbirGlassPalette(
            isDark = true,
            accentPreset = AccentPreset.BLUE,
            liquidGlassEnabled = true,
            liquidGlassIntensity = 0.45f
        )
        val disabledPalette = buildAbirGlassPalette(
            isDark = true,
            accentPreset = AccentPreset.BLUE,
            liquidGlassEnabled = false,
            liquidGlassIntensity = 0.45f
        )

        assertEquals(5.15f, com.example.ui.components.hyperGlassBlurDp(defaultPalette).value, 0.01f)
        assertEquals(0f, com.example.ui.components.hyperGlassBlurDp(disabledPalette).value, 0.01f)
        val tints = com.example.ui.components.hyperGlassHazeTints(defaultPalette, highlighted = false, elevated = true)
        assertEquals(1, tints.size)
        assertTrue(tints[0].color.alpha in 0.015f..0.085f)
    }
}

