package com.example

import com.example.ui.screens.isYouTubeVideoUrl
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class YouTubeUrlDetectionTest {

    @Test
    fun `detects all supported youtube domains`() {
        assertTrue(isYouTubeVideoUrl("https://youtube.com/watch?v=dQw4w9WgXcQ"))
        assertTrue(isYouTubeVideoUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertTrue(isYouTubeVideoUrl("https://m.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertTrue(isYouTubeVideoUrl("https://youtu.be/dQw4w9WgXcQ"))
        assertTrue(isYouTubeVideoUrl("https://www.youtube-nocookie.com/embed/dQw4w9WgXcQ"))
        assertTrue(isYouTubeVideoUrl("https://youtube-nocookie.com/embed/dQw4w9WgXcQ"))
        assertTrue(isYouTubeVideoUrl("youtu.be/dQw4w9WgXcQ"))
    }

    @Test
    fun `rejects non youtube and spoofed domains`() {
        assertFalse(isYouTubeVideoUrl(""))
        assertFalse(isYouTubeVideoUrl("   "))
        assertFalse(isYouTubeVideoUrl("https://example.com/video.mp4"))
        assertFalse(isYouTubeVideoUrl("https://vimeo.com/123456"))
        assertFalse(isYouTubeVideoUrl("https://notyoutube.com/watch?v=abc"))
        assertFalse(isYouTubeVideoUrl("https://youtube.com.evil.example/watch?v=abc"))
        assertFalse(isYouTubeVideoUrl("ftp://youtube.com/watch?v=abc"))
    }
}
