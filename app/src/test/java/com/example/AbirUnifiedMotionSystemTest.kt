package com.example

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AccentPreset
import com.example.model.AppThemeMode
import com.example.model.AudioPlaybackState
import com.example.model.AudioTrack
import com.example.model.RepeatModeOption
import com.example.model.SleepTimerState
import com.example.ui.components.AbirJointSeekBar
import com.example.ui.components.AudioMiniPlayerBar
import com.example.ui.components.resolveJointSeekBarColors
import com.example.ui.motion.AumsTrackDirection
import com.example.ui.motion.AumsTransitionKeys
import com.example.ui.motion.JointMotionCoordinator
import com.example.ui.motion.LocalAumsAnimatedVisibilityScope
import com.example.ui.motion.LocalAumsSharedScope
import com.example.ui.motion.MorphingLayoutController
import com.example.ui.motion.PlaybackStateSynchronizer
import com.example.ui.motion.buildThemeAwareArtworkColors
import com.example.ui.motion.sampleDominantColorsFromPixels
import com.example.ui.screens.MusicPlayerSheet
import com.example.ui.theme.AbirPlayerTheme
import com.example.ui.theme.buildAbirGlassPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class AbirUnifiedMotionSystemTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val trackA = AudioTrack(
        id = 1L,
        uri = "content://media/external/audio/101",
        title = "Aurora Pulse",
        artist = "Abir Sarker",
        album = "Horizon",
        albumId = 11L,
        durationMs = 200_000L,
        mimeType = "audio/mpeg",
        sizeBytes = 5_000_000L,
        dateAddedSec = 1700000001L,
        artworkUri = null,
        folderName = "Music",
        formatBadge = "MP3"
    )

    private val trackB = AudioTrack(
        id = 2L,
        uri = "content://media/external/audio/102",
        title = "Midnight Echo",
        artist = "Nova Sound",
        album = "Reflect",
        albumId = 12L,
        durationMs = 180_000L,
        mimeType = "audio/flac",
        sizeBytes = 24_000_000L,
        dateAddedSec = 1700000002L,
        artworkUri = null,
        folderName = "Music",
        formatBadge = "FLAC"
    )

    private val trackC = AudioTrack(
        id = 3L,
        uri = "content://media/external/audio/103",
        title = "Velvet Dusk",
        artist = "Kairo",
        album = "Stillness",
        albumId = 13L,
        durationMs = 240_000L,
        mimeType = "audio/mp4",
        sizeBytes = 6_500_000L,
        dateAddedSec = 1700000003L,
        artworkUri = null,
        folderName = "Music",
        formatBadge = "M4A"
    )

    @Test
    fun morphingLayoutController_interpolatesAllPropertiesFromSingleProgress() {
        val collapsed = MorphingLayoutController.computeMetrics(0f, expandedArtworkSize = 288.dp)
        val mid = MorphingLayoutController.computeMetrics(0.5f, expandedArtworkSize = 288.dp)
        val expanded = MorphingLayoutController.computeMetrics(1f, expandedArtworkSize = 288.dp)

        assertEquals(42.dp, collapsed.artworkSize)
        assertEquals(165.dp, mid.artworkSize)
        assertEquals(288.dp, expanded.artworkSize)
        assertEquals(10.dp, collapsed.artworkCornerRadius)
        assertEquals(24.dp, expanded.artworkCornerRadius)
        assertEquals(14.sp, collapsed.titleSize)
        assertEquals(24.sp, expanded.titleSize)
        assertEquals(0f, collapsed.backdropAlpha, 0.001f)
        assertEquals(1f, expanded.backdropAlpha, 0.001f)

        assertEquals(1f, MorphingLayoutController.dismissalScale(0f), 0.001f)
        assertTrue(MorphingLayoutController.dismissalScale(1f) < 0.92f)
        assertEquals(28.dp, MorphingLayoutController.dismissalCornerRadius(1f))
        assertTrue(MorphingLayoutController.dismissalAlpha(1f) < 0.90f)
    }

    @Test
    fun playbackStateSynchronizer_clampsPositionBufferedAndLiveStreams() {
        val normal = PlaybackStateSynchronizer.compute(
            positionMs = 60_000L,
            durationMs = 200_000L,
            bufferedMs = 120_000L
        )
        assertFalse(normal.isLiveOrUnknown)
        assertEquals(0.30f, normal.progressFraction, 0.001f)
        assertEquals(0.60f, normal.bufferedFraction, 0.001f)

        val live = PlaybackStateSynchronizer.compute(positionMs = 4_000L, durationMs = 0L, bufferedMs = 9_000L)
        assertTrue(live.isLiveOrUnknown)
        assertEquals(0f, live.progressFraction, 0.001f)

        val overflow = PlaybackStateSynchronizer.compute(positionMs = 500_000L, durationMs = 200_000L, bufferedMs = 900_000L)
        assertEquals(200_000L, overflow.positionMs)
        assertEquals(200_000L, overflow.bufferedMs)
        assertEquals(1f, overflow.progressFraction, 0.001f)
    }

    @Test
    fun jointMotionCoordinator_handlesDirectionalAndRapidSwitching() {
        val coord = JointMotionCoordinator()
        coord.onTrackObserved(trackA.uri, 0)
        assertEquals(AumsTrackDirection.NEUTRAL, coord.trackDirection)

        // Rapid Next -> Next -> Previous transitions
        coord.signalTrackAction(AumsTrackDirection.NEXT)
        coord.onTrackObserved(trackB.uri, 1)
        assertEquals(AumsTrackDirection.NEXT, coord.trackDirection)

        coord.signalTrackAction(AumsTrackDirection.NEXT)
        coord.onTrackObserved(trackC.uri, 2)
        assertEquals(AumsTrackDirection.NEXT, coord.trackDirection)

        coord.signalTrackAction(AumsTrackDirection.PREVIOUS)
        coord.onTrackObserved(trackB.uri, 1)
        assertEquals(AumsTrackDirection.PREVIOUS, coord.trackDirection)

        // Focus mode + dismissal reset on collapse
        coord.updateExpanded(true)
        coord.toggleFocusVisualMode()
        coord.updateDismissDrag(0.5f)
        assertTrue(coord.isFocusVisualMode)
        assertEquals(0.5f, coord.effectiveMorphProgress, 0.001f)

        coord.updateExpanded(false)
        assertFalse(coord.isFocusVisualMode)
        assertEquals(0f, coord.dismissDragFraction, 0.001f)

        // Deterministic transition keys remain distinct between library and mini/full player
        assertTrue(AumsTransitionKeys.artwork(trackA.uri) != AumsTransitionKeys.libraryArtwork(trackA.uri))
        assertTrue(AumsTransitionKeys.artwork(trackA.uri) != AumsTransitionKeys.artwork(trackB.uri))
    }

    @Test
    fun artworkColorEngine_extractsDominantSeedAndRespectsDarkWhiteThemes() {
        assertNull(sampleDominantColorsFromPixels(IntArray(0)))

        // Vibrant teal-blue dominant pixels + warm coral secondary pixels
        val teal = android.graphics.Color.rgb(22, 168, 198)
        val coral = android.graphics.Color.rgb(228, 92, 108)
        val pixels = IntArray(64) { idx -> if (idx < 44) teal else coral }
        val seed = sampleDominantColorsFromPixels(pixels)
        assertNotNull(seed)
        assertTrue(seed!!.isExtracted)

        val darkPalette = buildAbirGlassPalette(isDark = true, accentPreset = AccentPreset.MONOCHROME_GLOW)
        val lightPalette = buildAbirGlassPalette(isDark = false, accentPreset = AccentPreset.MONOCHROME_GLOW)
        val (darkTop, _, _) = buildThemeAwareArtworkColors(seed, darkPalette)
        val (lightTop, _, _) = buildThemeAwareArtworkColors(seed, lightPalette)

        assertTrue("Dark mode background must stay deep/dark", darkTop.red < 0.40f && darkTop.green < 0.45f)
        assertTrue("White mode background must stay soft/light", lightTop.red > 0.70f && lightTop.green > 0.75f)
        // Missing artwork gracefully falls back to theme accent wash
        val (fallbackTop, _, _) = buildThemeAwareArtworkColors(null, darkPalette)
        assertEquals(darkPalette.accent.copy(alpha = 0.16f), fallbackTop)
    }

    @OptIn(ExperimentalSharedTransitionApi::class)
    @Test
    fun sharedMiniAndFullPlayer_expandSwitchTracksAndCollapseInBothThemes() {
        val queue = listOf(trackA, trackB, trackC)
        var currentIndex by mutableStateOf(0)
        var isExpanded by mutableStateOf(false)
        var isPlaying by mutableStateOf(true)
        var themeMode by mutableStateOf(AppThemeMode.DARK)
        var shuffleEnabled by mutableStateOf(false)
        var repeatMode by mutableStateOf(RepeatModeOption.OFF)
        val coordinator = JointMotionCoordinator()

        composeRule.setContent {
            val activeTrack = queue[currentIndex]
            val state = AudioPlaybackState(
                currentTrack = activeTrack,
                queue = queue,
                currentIndex = currentIndex,
                isPlaying = isPlaying,
                positionMs = 42_000L,
                bufferedPositionMs = 110_000L,
                durationMs = activeTrack.durationMs,
                shuffleEnabled = shuffleEnabled,
                repeatMode = repeatMode
            )
            AbirPlayerTheme(themeMode = themeMode, accentPreset = AccentPreset.MONOCHROME_GLOW) {
                SharedTransitionLayout {
                    val sharedScope = this
                    AnimatedContent(
                        targetState = isExpanded,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "testSharedMorph"
                    ) { expanded ->
                        val animVis = this
                        CompositionLocalProvider(
                            LocalAumsSharedScope provides sharedScope,
                            LocalAumsAnimatedVisibilityScope provides animVis
                        ) {
                            if (!expanded) {
                                AudioMiniPlayerBar(
                                    playbackState = state,
                                    onExpand = { isExpanded = true },
                                    onTogglePlayPause = { isPlaying = !isPlaying },
                                    onNext = {
                                        coordinator.signalTrackAction(AumsTrackDirection.NEXT)
                                        currentIndex = (currentIndex + 1) % queue.size
                                    }
                                )
                            } else {
                                MusicPlayerSheet(
                                    state = state,
                                    isFavorite = false,
                                    sleepTimerState = SleepTimerState(),
                                    hasCustomAudioOutput = false,
                                    coordinator = coordinator,
                                    onDismiss = { isExpanded = false },
                                    onTogglePlayPause = { isPlaying = !isPlaying },
                                    onNext = {
                                        coordinator.signalTrackAction(AumsTrackDirection.NEXT)
                                        currentIndex = (currentIndex + 1) % queue.size
                                    },
                                    onPrevious = {
                                        coordinator.signalTrackAction(AumsTrackDirection.PREVIOUS)
                                        currentIndex = (currentIndex - 1 + queue.size) % queue.size
                                    },
                                    onSeekTo = {},
                                    onToggleShuffle = { shuffleEnabled = !shuffleEnabled },
                                    onCycleRepeat = {
                                        repeatMode = when (repeatMode) {
                                            RepeatModeOption.OFF -> RepeatModeOption.ALL
                                            RepeatModeOption.ALL -> RepeatModeOption.ONE
                                            RepeatModeOption.ONE -> RepeatModeOption.OFF
                                        }
                                    },
                                    onToggleFavorite = {},
                                    onShareTrack = {},
                                    onOpenAudioOutput = {},
                                    onOpenSleepTimer = {},
                                    onReturnToVideo = {}
                                )
                            }
                        }
                    }
                }
            }
        }

        // 1. Mini Player displayed
        composeRule.onNodeWithTag("audio_mini_player").assertIsDisplayed()
        composeRule.onNodeWithText("Aurora Pulse").assertIsDisplayed()

        // 2. Expand Mini -> Full Player
        composeRule.onNodeWithTag("audio_mini_player").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("music_player_sheet_root").assertIsDisplayed()
        composeRule.onNodeWithTag("music_sheet_seekbar").assertIsDisplayed()
        composeRule.onNodeWithTag("music_sheet_seek_thumb", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Aurora Pulse").assertIsDisplayed()

        // 3. Rapid Next -> Next -> Previous transitions
        composeRule.onNodeWithTag("music_sheet_next").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Midnight Echo").assertIsDisplayed()

        composeRule.onNodeWithTag("music_sheet_next").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Velvet Dusk").assertIsDisplayed()

        composeRule.onNodeWithTag("music_sheet_previous").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Midnight Echo").assertIsDisplayed()

        // 4. Shuffle, Repeat, Play/Pause, Focus mode toggle
        composeRule.onNodeWithTag("music_sheet_shuffle").performClick()
        composeRule.onNodeWithTag("music_sheet_repeat").performClick()
        composeRule.onNodeWithTag("music_sheet_play_pause").performClick()
        composeRule.onNodeWithTag("music_sheet_artwork").performClick()
        composeRule.waitForIdle()
        assertTrue(shuffleEnabled)
        assertEquals(RepeatModeOption.ALL, repeatMode)
        assertFalse(isPlaying)
        assertTrue(coordinator.isFocusVisualMode)

        // 5. Switch to White Mode cleanly inside Full Player
        themeMode = AppThemeMode.WHITE
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("music_sheet_seekbar").assertIsDisplayed()

        // 6. Collapse Full Player -> Mini Player
        composeRule.onNodeWithTag("music_sheet_collapse").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("audio_mini_player").assertIsDisplayed()
        composeRule.onNodeWithText("Midnight Echo").assertIsDisplayed()
    }

    @Test
    fun jointSeekBar_usesConsistentDarkAndWhiteThemePolarity() {
        val dark = resolveJointSeekBarColors(isDark = true, accentColor = Color.White)
        val light = resolveJointSeekBarColors(isDark = false, accentColor = Color(0xFF0A0B10))

        // Dark Mode: light played track, light thumb, light track stroke
        assertEquals(Color.White, dark.playedTrack)
        assertEquals(Color.White, dark.thumbFill)
        assertTrue(dark.trackStroke.red > 0.85f)

        // White Mode: dark played track, dark thumb, dark track stroke
        assertEquals(Color(0xFF101218), light.playedTrack)
        assertEquals(Color(0xFF101218), light.thumbFill)
        assertTrue(light.trackStroke.red < 0.2f)

        var mode by mutableStateOf(AppThemeMode.DARK)
        composeRule.setContent {
            AbirPlayerTheme(themeMode = mode) {
                AbirJointSeekBar(
                    value = 45f,
                    bufferedValue = 70f,
                    onValueChange = {},
                    valueRange = 0f..100f,
                    enabled = true
                )
            }
        }
        composeRule.onNodeWithTag("joint_seek_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("joint_seek_track", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("joint_seek_thumb", useUnmergedTree = true).assertIsDisplayed()

        mode = AppThemeMode.WHITE
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("joint_seek_bar").assertIsDisplayed()
    }
}
