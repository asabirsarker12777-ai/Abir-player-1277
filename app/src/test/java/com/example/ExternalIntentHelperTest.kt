package com.example

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.graphics.Color
import com.example.model.StreamProtocol
import com.example.ui.components.resolveJointSeekBarColors
import com.example.ui.util.ExternalIntentHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ExternalIntentHelperTest {

    @Test
    fun directMediaUrls_detectedProperlyAndExcludeYouTube() {
        assertTrue(ExternalIntentHelper.isDirectMediaUrl("https://cdn.example.com/movie.mp4"))
        assertTrue(ExternalIntentHelper.isDirectMediaUrl("https://cdn.example.com/live/master.m3u8?token=abc"))
        assertTrue(ExternalIntentHelper.isDirectMediaUrl("https://cdn.example.com/stream.mpd"))
        assertTrue(ExternalIntentHelper.isDirectMediaUrl("https://cdn.example.com/video.mkv"))
        assertTrue(ExternalIntentHelper.isDirectMediaUrl("https://cdn.example.com/clip.webm"))
        assertTrue(ExternalIntentHelper.isDirectMediaUrl("https://cdn.example.com/track.mp3"))
        assertTrue(ExternalIntentHelper.isDirectMediaUrl("https://cdn.example.com/track.m4a"))
        assertTrue(ExternalIntentHelper.isDirectMediaUrl("https://cdn.example.com/seg.ts"))
        assertTrue(ExternalIntentHelper.isDirectMediaUrl("https://example.com/watch", "video/mp4"))
        assertTrue(ExternalIntentHelper.isDirectMediaUrl("https://example.com/stream", "application/dash+xml"))

        assertFalse(ExternalIntentHelper.isDirectMediaUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertFalse(ExternalIntentHelper.isDirectMediaUrl("https://youtu.be/dQw4w9WgXcQ"))
        assertFalse(ExternalIntentHelper.isDirectMediaUrl("https://example.com/article/news"))
    }

    @Test
    fun liveStreamSchemes_includeRtspRtmpAndMms() {
        assertTrue(ExternalIntentHelper.isLiveStreamScheme("rtsp"))
        assertTrue(ExternalIntentHelper.isLiveStreamScheme("rtsps"))
        assertTrue(ExternalIntentHelper.isLiveStreamScheme("rtmp"))
        assertTrue(ExternalIntentHelper.isLiveStreamScheme("rtmps"))
        assertTrue(ExternalIntentHelper.isLiveStreamScheme("mms"))
        assertFalse(ExternalIntentHelper.isLiveStreamScheme("http"))
        assertEquals(StreamProtocol.MMS, StreamProtocol.detect("mms://live.example.com/radio"))
    }

    @Test
    fun m3uTextDetection_distinguishesIptvPlaylistFromHlsManifest() {
        val iptv = """
            #EXTM3U
            #EXTINF:-1 tvg-name="News HD",News HD
            https://example.com/news.m3u8
            #EXTINF:-1 tvg-name="Sports",Sports
            https://example.com/sports.m3u8
        """.trimIndent()
        val hlsMedia = """
            #EXTM3U
            #EXT-X-VERSION:3
            #EXT-X-TARGETDURATION:6
            #EXT-X-MEDIA-SEQUENCE:100
            #EXTINF:6.0,
            segment100.ts
        """.trimIndent()
        val hlsMaster = """
            #EXTM3U
            #EXT-X-STREAM-INF:BANDWIDTH=1280000,RESOLUTION=1280x720
            720p/index.m3u8
        """.trimIndent()

        assertTrue(ExternalIntentHelper.isIptvPlaylistText(iptv))
        assertFalse(ExternalIntentHelper.isIptvPlaylistText(hlsMedia))
        assertFalse(ExternalIntentHelper.isIptvPlaylistText(hlsMaster))
        assertFalse(ExternalIntentHelper.isIptvPlaylistText(""))
    }

    @Test
    fun extractSharedStreamUris_handlesSingleAndMultiple() {
        val u1 = Uri.parse("content://media/external/audio/media/1")
        val u2 = Uri.parse("content://media/external/audio/media/2")

        val singleIntent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/*"
            putExtra(Intent.EXTRA_STREAM, u1)
        }
        assertEquals(listOf(u1), ExternalIntentHelper.extractSharedStreamUris(singleIntent))

        val multiIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "audio/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, arrayListOf(u1, u2))
        }
        assertEquals(listOf(u1, u2), ExternalIntentHelper.extractSharedStreamUris(multiIntent))
    }

    @Test
    fun seekBarColors_matchReferencePaletteAndEndDot() {
        val light = resolveJointSeekBarColors(isDark = false, accentColor = Color(0xFF0A0B10))
        assertEquals(Color(0xFF101218), light.playedTrack)
        assertEquals(Color(0xFFE7E4F0), light.remainingTrack)
        assertEquals(Color(0xFF101218), light.thumbFill)
        assertEquals(Color(0xFF101218), light.endDot)

        val dark = resolveJointSeekBarColors(isDark = true, accentColor = Color.White)
        assertEquals(Color.White, dark.playedTrack)
        assertEquals(Color.White, dark.thumbFill)
        assertEquals(Color.White, dark.endDot)
    }
}
