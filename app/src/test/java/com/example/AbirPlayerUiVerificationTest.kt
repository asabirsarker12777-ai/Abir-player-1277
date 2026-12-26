package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import com.example.data.local.DownloadItemEntity
import com.example.data.local.NetworkStreamEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackEntity
import com.example.data.local.PlaylistWithTracks
import com.example.data.local.StreamPlaylistEntity
import com.example.data.local.StreamPlaylistItemEntity
import com.example.data.local.StreamPlaylistWithItems
import com.example.data.local.XtreamServerEntity
import com.example.data.preferences.PlayerSettings
import com.example.model.AccentPreset
import com.example.model.AlbumSummary
import com.example.model.AppThemeMode
import com.example.model.ArtistSummary
import com.example.model.AudioPlaybackState
import com.example.model.AudioTrack
import com.example.model.BackgroundPreset
import com.example.model.DownloadMediaType
import com.example.model.DownloadOption
import com.example.model.DownloadStatus
import com.example.model.InspectedMediaInfo
import com.example.model.MusicFolderSummary
import com.example.model.PlaybackEngine
import com.example.model.SortField
import com.example.model.VideoFolderSummary
import com.example.model.VideoItem
import com.example.model.XtreamBrowserState
import com.example.model.XtreamCategory
import com.example.model.XtreamContentType
import com.example.model.XtreamStreamItem
import com.example.ui.components.AudioMiniPlayerBar
import com.example.ui.components.AudioVisualizerBars
import com.example.ui.components.DownloadStatusMorphBadge
import com.example.ui.components.GlassBottomNavBar
import com.example.ui.components.MainTab
import com.example.ui.components.MorphingFavoriteIcon
import com.example.ui.components.MorphingPlayPauseIcon
import com.example.ui.screens.AboutScreenContent
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MusicScreen
import com.example.ui.screens.NetworkScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VideosScreen
import com.example.ui.theme.AbirPlayerTheme
import com.example.ui.theme.LocalAbirPalette
import com.example.ui.util.formatCount
import com.example.ui.util.formatSpeed
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class AbirPlayerUiVerificationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleTrack = AudioTrack(
        id = 1L,
        uri = "content://media/external/audio/1",
        title = "Midnight Horizon",
        artist = "Abir Sarker",
        album = "Obsidian",
        albumId = 10L,
        durationMs = 210_000L,
        mimeType = "audio/mpeg",
        sizeBytes = 4_200_000L,
        dateAddedSec = 1700000000L,
        artworkUri = null,
        folderName = "Music",
        formatBadge = "MP3"
    )

    private val sampleVideo = VideoItem(
        id = 2L,
        uri = "content://media/external/video/2",
        title = "4K Nature Showcase",
        folderName = "Movies",
        bucketId = "movies_1",
        durationMs = 360_000L,
        width = 3840,
        height = 2160,
        sizeBytes = 128_000_000L,
        dateAddedSec = 1700000100L,
        mimeType = "video/mp4"
    )

    @Test
    fun lightAndDarkThemes_provideDistinctContrastPalettes() {
        var darkPaletteFlag = false
        var lightPaletteFlag = true
        composeRule.setContent {
            AbirPlayerTheme(
                themeMode = AppThemeMode.DARK,
                accentPreset = AccentPreset.VIOLET,
                backgroundPreset = BackgroundPreset.MIDNIGHT_SLATE
            ) {
                darkPaletteFlag = LocalAbirPalette.current.isDark
            }
            AbirPlayerTheme(
                themeMode = AppThemeMode.WHITE,
                accentPreset = AccentPreset.VIOLET,
                backgroundPreset = BackgroundPreset.MIDNIGHT_SLATE
            ) {
                lightPaletteFlag = LocalAbirPalette.current.isDark
            }
        }
        composeRule.waitForIdle()
        assertTrue(darkPaletteFlag)
        assertFalse(lightPaletteFlag)
    }

    @Test
    fun homeScreen_displaysQuickAccessCardsAndSearchDialog() {
        var navigatedTab: MainTab? = null
        composeRule.setContent {
            AbirPlayerTheme(themeMode = AppThemeMode.DARK) {
                HomeScreen(
                    musicCount = 12,
                    videoCount = 4,
                    streamCount = 2,
                    isRefreshing = false,
                    recentVideos = emptyList(),
                    favoriteTracks = listOf(sampleTrack),
                    recentStreams = emptyList(),
                    allTracks = listOf(sampleTrack),
                    allVideos = listOf(sampleVideo),
                    onToggleDarkWhite = {},
                    onOpenSettings = {},
                    onOpenDownloads = {},
                    onOpenVideoToAudio = {},
                    onOpenAudioOutput = {},
                    onOpenSleepTimer = {},
                    onNavigateTab = { navigatedTab = it },
                    onRefresh = {},
                    onPickAudioSaf = {},
                    onPickVideoSaf = {},
                    onResumeVideo = {},
                    onPlayFavorite = { _, _ -> },
                    onToggleFavorite = {},
                    onShareTrack = {},
                    onPlayStream = {},
                    onShareStream = {},
                    onEditStream = { _, _, _, _ -> null },
                    onDeleteStream = {},
                    contentBottomPadding = 94.dp
                )
            }
        }
        composeRule.onNodeWithTag("home_search_button").performClick()
        composeRule.onNodeWithText("Search Library").assertIsDisplayed()
        composeRule.onNodeWithTag("home_search_input").performTextInput("Midnight")
        composeRule.onNode(hasText("Midnight Horizon") and hasAnyAncestor(isDialog())).assertIsDisplayed()
        composeRule.onNodeWithText("Close").performClick()
        composeRule.onNodeWithTag("home_shortcut_music").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("home_shortcut_videos").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("home_shortcut_network").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("home_shortcut_iptv").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("home_shortcut_xtreme").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("home_shortcut_music").performScrollTo().performClick()
        assertEquals(MainTab.MUSIC, navigatedTab)
    }

    @Test
    fun musicScreen_searchGridMultiSelectAndPlaylistsWork() {
        composeRule.setContent {
            AbirPlayerTheme(themeMode = AppThemeMode.DARK) {
                MusicScreen(
                    tracks = listOf(sampleTrack),
                    albums = listOf(AlbumSummary(10L, "Obsidian", "Abir Sarker", null, 1)),
                    artists = listOf(ArtistSummary("Abir Sarker", 1, 1)),
                    folders = listOf(MusicFolderSummary("Music", 1, null)),
                    recentTracks = listOf(sampleTrack),
                    playlists = listOf(
                        PlaylistWithTracks(
                            playlist = PlaylistEntity(id = 1L, name = "Focus Mix"),
                            tracks = listOf(
                                PlaylistTrackEntity(
                                    playlistId = 1L,
                                    trackUri = sampleTrack.uri,
                                    mediaId = 1L,
                                    title = sampleTrack.title,
                                    artist = sampleTrack.artist,
                                    album = sampleTrack.album,
                                    artworkUri = null,
                                    durationMs = sampleTrack.durationMs
                                )
                            )
                        )
                    ),
                    favorites = listOf(sampleTrack),
                    favoriteUris = setOf(sampleTrack.uri),
                    activeTrackUri = sampleTrack.uri,
                    hasAudioPermission = true,
                    isScanning = false,
                    sortField = SortField.NAME,
                    sortAscending = true,
                    draftPlaylistCoverUri = null,
                    onPickPlaylistCover = {},
                    onSetDraftPlaylistCover = {},
                    onChangeSort = { _, _ -> },
                    onRequestAudioPermission = {},
                    onRefreshAudio = {},
                    onPickSafAudio = {},
                    onPlayQueue = { _, _ -> },
                    onPlayPlaylist = { _, _ -> },
                    onToggleFavorite = {},
                    onShareTrack = {},
                    onHideTrackToPrivate = {},
                    onHideTracksToPrivate = {},
                    onDeleteTracks = {},
                    onCreatePlaylist = { _, _ -> },
                    onEditPlaylist = { _, _, _ -> },
                    onDeletePlaylist = {},
                    onAddTrackToPlaylist = { _, _ -> },
                    onAddTracksToPlaylist = { _, _ -> },
                    onRemoveTrackFromPlaylist = { _, _ -> },
                    onRemoveTracksFromPlaylist = { _, _ -> },
                    contentBottomPadding = 94.dp
                )
            }
        }
        composeRule.onNodeWithTag("music_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("music_track_active_indicator", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("music_grid_toggle").performClick()
        composeRule.onNodeWithTag("music_multi_select_toggle").performClick()
        composeRule.onNodeWithTag("music_multi_select_toggle").performClick()
        composeRule.onNodeWithTag("music_tab_playlists").performClick()
        composeRule.onNodeWithTag("create_playlist_button").assertIsDisplayed()
    }

    @Test
    fun videosScreen_gridSearchFoldersAndSortWork() {
        composeRule.setContent {
            AbirPlayerTheme(themeMode = AppThemeMode.WHITE) {
                VideosScreen(
                    videos = listOf(sampleVideo),
                    folders = listOf(VideoFolderSummary("movies_1", "Movies", 1)),
                    recentVideos = emptyList(),
                    hasVideoPermission = true,
                    isScanning = false,
                    sortField = SortField.NAME,
                    sortAscending = true,
                    onChangeSort = { _, _ -> },
                    onRequestVideoPermission = {},
                    onRefreshVideos = {},
                    onPickSafVideo = {},
                    onOpenVideo = {},
                    onShareVideo = {},
                    onHideVideoToPrivate = {},
                    onHideVideosToPrivate = {},
                    onDeleteVideos = {},
                    onExtractAudio = {},
                    contentBottomPadding = 94.dp
                )
            }
        }
        composeRule.onNodeWithTag("video_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("video_grid_toggle").performClick()
        composeRule.onNodeWithText("4K Nature Showcase").assertIsDisplayed()
        composeRule.onNodeWithTag("sort_direction_toggle").assertIsDisplayed()
        composeRule.onNodeWithTag("video_tab_folders").performClick()
        composeRule.onNodeWithText("Movies").assertIsDisplayed()
    }

    @Test
    fun networkScreen_supportsStreamsPlaylistsAndXtreamBrowser() {
        val samplePlaylist = StreamPlaylistWithItems(
            playlist = StreamPlaylistEntity(id = 7L, name = "Global IPTV", sourceUrl = "https://example.com/list.m3u"),
            items = listOf(
                StreamPlaylistItemEntity(
                    id = 71L,
                    playlistId = 7L,
                    name = "Sports HD",
                    url = "https://example.com/sports.m3u8",
                    category = "Sports",
                    protocol = "HLS"
                )
            )
        )
        val server = XtreamServerEntity(
            id = 5L,
            name = "Abir IPTV Pro",
            serverUrl = "http://iptv.example.com:8080",
            username = "demo",
            password = "secret"
        )
        composeRule.setContent {
            AbirPlayerTheme(themeMode = AppThemeMode.DARK) {
                NetworkScreen(
                    savedStreams = listOf(
                        NetworkStreamEntity(
                            id = 1L,
                            name = "Demo Live",
                            url = "https://example.com/live.m3u8",
                            protocol = "HLS"
                        )
                    ),
                    recentStreams = emptyList(),
                    streamPlaylists = listOf(samplePlaylist),
                    xtreamServers = listOf(server),
                    xtreamState = XtreamBrowserState(
                        activeServer = server,
                        contentType = XtreamContentType.LIVE,
                        categories = listOf(XtreamCategory("1", "News")),
                        items = listOf(
                            XtreamStreamItem(
                                id = "100",
                                name = "World News HD",
                                streamIcon = null,
                                categoryId = "1",
                                containerExtension = "m3u8",
                                contentType = XtreamContentType.LIVE,
                                streamUrl = "http://iptv.example.com:8080/live/demo/secret/100.m3u8"
                            )
                        )
                    ),
                    defaultEngine = PlaybackEngine.AUTO,
                    isImportingM3u = false,
                    isRefreshing = false,
                    onRefreshAll = {},
                    onPlayStreamUrl = { _, _, _, _, _, _ -> null },
                    onSaveStreamOnly = { _, _, _ -> null },
                    onEditStream = { _, _, _, _ -> null },
                    onDeleteStream = {},
                    onDeleteStreams = {},
                    onCreateStreamPlaylist = {},
                    onEditStreamPlaylist = { _, _, _, _ -> },
                    onDeleteStreamPlaylist = {},
                    onDeleteStreamPlaylists = {},
                    onRefreshStreamPlaylist = {},
                    onAddStreamToPlaylist = { _, _, _, _ -> },
                    onDeleteStreamPlaylistItem = {},
                    onDeleteStreamPlaylistItems = {},
                    onImportM3uUrl = { _, _, _ -> },
                    onPickM3uFile = {},
                    onConnectXtreamServer = { _, _, _, _ -> },
                    onConnectSavedXtream = {},
                    onEditXtreamServer = { _, _, _, _, _, _ -> null },
                    onDeleteXtreamServer = {},
                    onDeleteXtreamServers = {},
                    onSwitchXtreamContentType = {},
                    onRefreshXtreamSection = {},
                    onSelectXtreamCategory = {},
                    onSearchXtreamQuery = {},
                    onToggleXtreamLiveFormat = {},
                    onOpenXtreamSeries = {},
                    onCloseXtreamSeries = {},
                    onDisconnectXtreamServer = {},
                    onPlayXtreamStream = { _, _ -> },
                    onOpenDownloads = {},
                    onShareStream = { _, _ -> },
                    contentBottomPadding = 94.dp
                )
            }
        }
        composeRule.onNodeWithTag("network_tab_playlists").performClick()
        composeRule.onNodeWithText("Global IPTV").performClick()
        composeRule.onNodeWithTag("playlist_search_input").assertIsDisplayed()
        composeRule.onNodeWithText("Sports HD").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back").performClick()

        composeRule.onNodeWithTag("network_tab_xtreme").performClick()
        composeRule.onNodeWithTag("xtream_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("xtream_disconnect_button").assertIsDisplayed()
    }

    @Test
    fun settingsNavigationAndBackgroundPlaybackMiniPlayerWork() {
        var playPauseClicked = false
        var nextClicked = false
        var returnToVideoClicked = false
        composeRule.setContent {
            var currentTab by remember { mutableStateOf(MainTab.HOME) }
            var currentTheme by remember { mutableStateOf(AppThemeMode.DARK) }
            AbirPlayerTheme(themeMode = currentTheme) {
                androidx.compose.foundation.layout.Column {
                    AudioMiniPlayerBar(
                        playbackState = AudioPlaybackState(
                            currentTrack = sampleTrack,
                            queue = listOf(sampleTrack),
                            currentIndex = 0,
                            isPlaying = true,
                            isBackgroundVideo = true
                        ),
                        onExpand = {},
                        onTogglePlayPause = { playPauseClicked = true },
                        onNext = { nextClicked = true },
                        onReturnToVideo = { returnToVideoClicked = true }
                    )
                    GlassBottomNavBar(
                        selectedTab = currentTab,
                        onSelectTab = { currentTab = it },
                        onLongPressHome = {},
                        pageOffsetFloat = currentTab.ordinal.toFloat()
                    )
                    androidx.compose.foundation.layout.Box(
                        modifier = androidx.compose.ui.Modifier.weight(1f)
                    ) {
                        SettingsScreen(
                            settings = PlayerSettings(themeMode = currentTheme),
                            onBack = {},
                            onChangeThemeMode = { currentTheme = it },
                            onChangeBackgroundPreset = {},
                            onChangeAccentPreset = {},
                            onChangeCustomAccentHex = {},
                            onPickBackgroundPhoto = {},
                            onClearBackgroundPhoto = {},
                            onChangeNetworkEngine = {},
                            onChangeDefaultSpeed = {},
                            onToggleResumeVideo = {},
                            onToggleResumeAudio = {},
                            onToggleVideoBackgroundPlay = {},
                            onToggleAutoPlayNext = {},
                            onToggleGestureControls = {},
                            onToggleVlcHwAccel = {},
                            onOpenPrivateFolder = {},
                            onOpenAudioOutput = {},
                            onOpenSleepTimer = {},
                            onRescanLibraries = {}
                        )
                    }
                }
            }
        }
        composeRule.onNodeWithTag("audio_mini_player").assertIsDisplayed()
        composeRule.onNodeWithTag("mini_player_play_pause").performClick()
        composeRule.onNodeWithTag("mini_player_next").performClick()
        composeRule.onNodeWithTag("mini_player_return_video").performClick()
        assertTrue(playPauseClicked)
        assertTrue(nextClicked)
        assertTrue(returnToVideoClicked)

        composeRule.onNodeWithTag("nav_music").performClick()
        composeRule.onNodeWithTag("nav_videos").performClick()
        composeRule.onNodeWithTag("nav_network").performClick()

        composeRule.onNodeWithText("Appearance").performScrollTo().performClick()
        composeRule.onNodeWithTag("settings_theme_white").performClick()
        composeRule.onNodeWithTag("settings_back_button").performClick()

        composeRule.onNodeWithText("Blur & motion").performScrollTo().performClick()
        composeRule.onNodeWithText("Snowfall on refresh").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_back_button").performClick()

        composeRule.onNodeWithText("Customization").performScrollTo().performClick()
        composeRule.onNodeWithText("Video background play").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_back_button").performClick()

        composeRule.onNodeWithText("Performance").performScrollTo().performClick()
        composeRule.onNodeWithText("Hardware decoding").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_back_button").performClick()

        composeRule.onNodeWithTag("settings_root_list")
            .performScrollToNode(hasText("DYNAMIC ISLAND"))
        composeRule.onNodeWithText("DYNAMIC ISLAND").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_root_list")
            .performScrollToNode(hasText("About ABIR PLAYER"))
        composeRule.onNodeWithText("About ABIR PLAYER").performClick()
        composeRule.mainClock.advanceTimeBy(4800L)
        composeRule.onNodeWithTag("about_logo_intro").assertDoesNotExist()
        composeRule.onNodeWithTag("about_overflow_button").assertIsDisplayed()
        composeRule.onNodeWithTag("about_hero_tagline").assertIsDisplayed()
        composeRule.onNodeWithTag("about_version_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("about_creator_facebook").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("about_creator_gmail").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("about_personal_signature").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("about_scroll_list").performScrollToKey("about_card_links")
        composeRule.mainClock.advanceTimeBy(500L)
        composeRule.onNodeWithTag("about_link_privacy").assertIsDisplayed()
        composeRule.onNodeWithTag("about_link_terms").assertIsDisplayed()
        composeRule.onNodeWithTag("about_link_licenses").assertIsDisplayed()
        composeRule.onNodeWithTag("about_link_contact").assertIsDisplayed()
    }

    @Test
    fun themeTokens_matchSoftLavenderLightDeepDarkAndMinimalTeal() {
        var darkBg = Color.Transparent
        var lightBg = Color.Transparent
        var accent = Color.Transparent
        composeRule.setContent {
            AbirPlayerTheme(
                themeMode = AppThemeMode.DARK,
                accentPreset = AccentPreset.TEAL,
                backgroundPreset = BackgroundPreset.MIDNIGHT_SLATE
            ) {
                darkBg = LocalAbirPalette.current.background
                accent = LocalAbirPalette.current.accent
            }
            AbirPlayerTheme(
                themeMode = AppThemeMode.WHITE,
                accentPreset = AccentPreset.TEAL,
                backgroundPreset = BackgroundPreset.MIDNIGHT_SLATE
            ) {
                lightBg = LocalAbirPalette.current.background
            }
        }
        composeRule.waitForIdle()
        assertEquals(Color(0xFF0D0F14), darkBg)
        assertEquals(Color(0xFFF4F1FA), lightBg)
        assertEquals(Color(0xFF14B8A6), accent)
    }

    @Test
    fun downloadsScreen_separatesAudioAndVideoWithSectionsSpeedAndActions() {
        val sampleDownloads = listOf(
            DownloadItemEntity(
                id = 101L,
                sourceUrl = "https://example.com/song.mp3",
                title = "Ocean Breeze Audio",
                author = "Artist",
                mediaType = DownloadMediaType.AUDIO.name,
                qualityLabel = "MP3 320k",
                downloadUrl = "https://example.com/song.mp3",
                mimeType = "audio/mpeg",
                status = DownloadStatus.DOWNLOADING.name,
                downloadedBytes = 1_500_000L,
                totalBytes = 3_000_000L
            ),
            DownloadItemEntity(
                id = 102L,
                sourceUrl = "https://example.com/done.m4a",
                title = "Finished Track",
                author = "Artist",
                mediaType = DownloadMediaType.AUDIO.name,
                qualityLabel = "M4A",
                downloadUrl = "https://example.com/done.m4a",
                mimeType = "audio/mp4",
                status = DownloadStatus.COMPLETED.name,
                downloadedBytes = 4_000_000L,
                totalBytes = 4_000_000L,
                localUri = "content://media/external/audio/102"
            ),
            DownloadItemEntity(
                id = 103L,
                sourceUrl = "https://example.com/fail.mp3",
                title = "Failed Track",
                author = "Artist",
                mediaType = DownloadMediaType.AUDIO.name,
                qualityLabel = "MP3",
                downloadUrl = "https://example.com/fail.mp3",
                mimeType = "audio/mpeg",
                status = DownloadStatus.FAILED.name,
                errorMessage = "Network disconnected"
            ),
            DownloadItemEntity(
                id = 201L,
                sourceUrl = "https://example.com/clip.mp4",
                title = "Sample 1080p Clip",
                author = "Creator",
                mediaType = DownloadMediaType.MP4.name,
                qualityLabel = "1080p MP4",
                downloadUrl = "https://example.com/clip.mp4",
                mimeType = "video/mp4",
                status = DownloadStatus.COMPLETED.name,
                downloadedBytes = 25_000_000L,
                totalBytes = 25_000_000L,
                localUri = "content://media/external/video/201"
            )
        )
        var playedId: Long? = null
        var sharedId: Long? = null
        var deletedId: Long? = null
        var pausedId: Long? = null

        composeRule.setContent {
            AbirPlayerTheme(themeMode = AppThemeMode.WHITE) {
                DownloadsScreen(
                    downloads = sampleDownloads,
                    inspectedMedia = null,
                    isInspecting = false,
                    isStartingDownload = false,
                    inspectError = null,
                    serverBaseUrl = "https://example.com",
                    downloadSpeeds = mapOf(101L to 2L * 1024L * 1024L),
                    onBack = {},
                    onOpenRunningDownloads = {},
                    onFetchMedia = {},
                    onClearInspected = {},
                    onSaveServerUrl = { true },
                    onStartDownload = { _, _ -> },
                    onPauseDownload = { pausedId = it },
                    onResumeDownload = {},
                    onCancelDownload = {},
                    onDeleteDownload = { deletedId = it },
                    onClearFinishedHistory = {},
                    onPlayDownloadedItem = { playedId = it.id },
                    onShareDownload = { sharedId = it.id }
                )
            }
        }

        // Audio tab active by default
        composeRule.onNodeWithTag("downloads_tab_audio").assertIsDisplayed()
        composeRule.onNodeWithTag("downloads_tab_video").assertIsDisplayed()
        composeRule.onNodeWithText("Running Audio Downloads").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("2.0 MB/s").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("download_pause_101").performScrollTo().performClick()
        assertEquals(101L, pausedId)

        composeRule.onNodeWithText("Completed Audio Downloads").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("download_play_102").performScrollTo().performClick()
        composeRule.onNodeWithTag("download_share_102").performScrollTo().performClick()
        composeRule.onNodeWithTag("download_delete_102").performScrollTo().performClick()
        assertEquals(102L, playedId)
        assertEquals(102L, sharedId)
        assertEquals(102L, deletedId)

        composeRule.onNodeWithText("Failed Audio Downloads").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Network disconnected").performScrollTo().assertIsDisplayed()

        // Switch to Video tab
        composeRule.onNodeWithTag("downloads_tab_video").performScrollTo().performClick()
        composeRule.onNodeWithText("Completed Video Downloads").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Sample 1080p Clip").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("download_share_201").performScrollTo().performClick()
        assertEquals(201L, sharedId)
    }

    @Test
    fun aboutScreen_rendersLightModeCleanlyWithSignatureAndLinks() {
        composeRule.setContent {
            AbirPlayerTheme(
                themeMode = AppThemeMode.WHITE,
                accentPreset = AccentPreset.TEAL,
                backgroundPreset = BackgroundPreset.MIDNIGHT_SLATE
            ) {
                AboutScreenContent(settings = PlayerSettings(themeMode = AppThemeMode.WHITE))
            }
        }
        composeRule.mainClock.advanceTimeBy(4800L)
        composeRule.onNodeWithTag("about_logo_intro").assertDoesNotExist()
        composeRule.onNodeWithTag("about_hero_tagline").assertIsDisplayed()
        composeRule.onNodeWithTag("about_version_badge").assertIsDisplayed()
        composeRule.onNodeWithText("Abir Sarker").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("about_creator_facebook").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("about_creator_gmail").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("about_personal_signature").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("about_scroll_list").performScrollToKey("about_card_links")
        composeRule.mainClock.advanceTimeBy(500L)
        composeRule.onNodeWithTag("about_link_privacy").performClick()
        composeRule.onNodeWithTag("about_dialog_privacy").assertIsDisplayed()
        composeRule.onNodeWithTag("about_legal_dialog_close").performClick()
        composeRule.onNodeWithTag("about_dialog_privacy").assertDoesNotExist()
        composeRule.onNodeWithTag("about_link_licenses").performClick()
        composeRule.onNodeWithTag("about_dialog_licenses").assertIsDisplayed()
        composeRule.onNodeWithTag("about_legal_dialog_close").performClick()
    }

    @Test
    fun aboutScreen_introTapSkipsImmediatelyAndRemovesOverlay() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            AbirPlayerTheme(
                themeMode = AppThemeMode.DARK,
                accentPreset = AccentPreset.TEAL,
                backgroundPreset = BackgroundPreset.MIDNIGHT_SLATE
            ) {
                AboutScreenContent(settings = PlayerSettings(themeMode = AppThemeMode.DARK))
            }
        }
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.onNodeWithTag("about_logo_intro").assertIsDisplayed()
        composeRule.onNodeWithTag("about_intro_skip").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(700L)
        composeRule.onNodeWithTag("about_logo_intro").assertDoesNotExist()
        composeRule.onNodeWithTag("about_hero_tagline").assertIsDisplayed()
        composeRule.onNodeWithTag("about_version_badge").assertIsDisplayed()
        composeRule.mainClock.autoAdvance = true
    }

    @Test
    fun musicScreen_invokesExternalGridToggleCallback() {
        var gridState = false
        var toggleCalls = 0
        composeRule.setContent {
            var currentGrid by remember { mutableStateOf(false) }
            AbirPlayerTheme(themeMode = AppThemeMode.DARK) {
                MusicScreen(
                    tracks = listOf(sampleTrack),
                    albums = listOf(AlbumSummary(10L, "Obsidian", "Abir Sarker", null, 1)),
                    artists = listOf(ArtistSummary("Abir Sarker", 1, 1)),
                    folders = listOf(MusicFolderSummary("Music", 1, null)),
                    recentTracks = listOf(sampleTrack),
                    playlists = emptyList(),
                    favorites = emptyList(),
                    favoriteUris = emptySet(),
                    activeTrackUri = null,
                    hasAudioPermission = true,
                    isScanning = false,
                    sortField = SortField.NAME,
                    sortAscending = true,
                    draftPlaylistCoverUri = null,
                    onPickPlaylistCover = {},
                    onSetDraftPlaylistCover = {},
                    onChangeSort = { _, _ -> },
                    onRequestAudioPermission = {},
                    onRefreshAudio = {},
                    onPickSafAudio = {},
                    onPlayQueue = { _, _ -> },
                    onPlayPlaylist = { _, _ -> },
                    onToggleFavorite = {},
                    onShareTrack = {},
                    onHideTrackToPrivate = {},
                    onHideTracksToPrivate = {},
                    onDeleteTracks = {},
                    onCreatePlaylist = { _, _ -> },
                    onEditPlaylist = { _, _, _ -> },
                    onDeletePlaylist = {},
                    onAddTrackToPlaylist = { _, _ -> },
                    onAddTracksToPlaylist = { _, _ -> },
                    onRemoveTrackFromPlaylist = { _, _ -> },
                    onRemoveTracksFromPlaylist = { _, _ -> },
                    contentBottomPadding = 108.dp,
                    isGridView = currentGrid,
                    onToggleGridView = {
                        toggleCalls++
                        currentGrid = !currentGrid
                        gridState = currentGrid
                    }
                )
            }
        }
        composeRule.onNodeWithText("1 album").assertIsDisplayed()
        composeRule.onNodeWithText("1 folder").assertIsDisplayed()
        composeRule.onNodeWithTag("music_grid_toggle").performClick()
        assertEquals(1, toggleCalls)
        assertTrue(gridState)
        composeRule.onNodeWithTag("music_grid_toggle").performClick()
        assertEquals(2, toggleCalls)
        assertFalse(gridState)
    }

    @Test
    fun formatUtils_formatsCountsAndSpeedsCorrectly() {
        assertEquals("1 album", formatCount(1, "album"))
        assertEquals("0 albums", formatCount(0, "album"))
        assertEquals("5 folders", formatCount(5, "folder"))
        assertEquals("", formatSpeed(0L))
        assertEquals("512 B/s", formatSpeed(512L))
        assertEquals("250 KB/s", formatSpeed(250L * 1024L))
        assertEquals("2.5 MB/s", formatSpeed((2.5 * 1024 * 1024).toLong()))
    }

    @Test
    fun firstLaunchDefaults_useSystemThemeAndLiquidGlowAccent() {
        val defaults = PlayerSettings()
        assertEquals(AppThemeMode.SYSTEM, defaults.themeMode)
        assertEquals(AccentPreset.MONOCHROME_GLOW, defaults.accentPreset)
        assertEquals(AccentPreset.MONOCHROME_GLOW, AccentPreset.entries.first())

        var darkAccent = Color.Transparent
        var darkOnAccent = Color.Transparent
        var darkSecondary = Color.Transparent
        var lightAccent = Color.Transparent
        var lightOnAccent = Color.Transparent
        var lightSecondary = Color.Transparent

        composeRule.setContent {
            AbirPlayerTheme(
                themeMode = AppThemeMode.DARK,
                accentPreset = AccentPreset.MONOCHROME_GLOW
            ) {
                darkAccent = LocalAbirPalette.current.accent
                darkOnAccent = LocalAbirPalette.current.onAccent
                darkSecondary = LocalAbirPalette.current.secondaryAccent
            }
            AbirPlayerTheme(
                themeMode = AppThemeMode.WHITE,
                accentPreset = AccentPreset.MONOCHROME_GLOW
            ) {
                lightAccent = LocalAbirPalette.current.accent
                lightOnAccent = LocalAbirPalette.current.onAccent
                lightSecondary = LocalAbirPalette.current.secondaryAccent
            }
        }
        composeRule.waitForIdle()

        assertEquals(Color(0xFFFFFFFF), darkAccent)
        assertEquals(Color.Black, darkOnAccent)
        assertTrue(darkSecondary != Color(0xFF0D9488))
        assertEquals(Color(0xFF0A0B10), lightAccent)
        assertEquals(Color.White, lightOnAccent)
        assertTrue(lightSecondary != Color(0xFF0F766E))
    }

    @Test
    fun homeScreen_repeatedThemeSwitchingKeepsFreshContrastTokens() {
        var currentMode by mutableStateOf(AppThemeMode.WHITE)
        var observedAccent = Color.Transparent
        var observedTextPrimary = Color.Transparent

        composeRule.setContent {
            AbirPlayerTheme(
                themeMode = currentMode,
                accentPreset = AccentPreset.MONOCHROME_GLOW
            ) {
                observedAccent = LocalAbirPalette.current.accent
                observedTextPrimary = LocalAbirPalette.current.textPrimary
                HomeScreen(
                    musicCount = 5,
                    videoCount = 2,
                    streamCount = 1,
                    isRefreshing = false,
                    recentVideos = emptyList(),
                    favoriteTracks = emptyList(),
                    recentStreams = emptyList(),
                    onToggleDarkWhite = {
                        currentMode = if (currentMode == AppThemeMode.DARK) AppThemeMode.WHITE else AppThemeMode.DARK
                    },
                    onOpenSettings = {},
                    onOpenDownloads = {},
                    onOpenVideoToAudio = {},
                    onOpenAudioOutput = {},
                    onOpenSleepTimer = {},
                    onNavigateTab = {},
                    onRefresh = {},
                    onPickAudioSaf = {},
                    onPickVideoSaf = {},
                    onResumeVideo = {},
                    onPlayFavorite = { _, _ -> },
                    onToggleFavorite = {},
                    onShareTrack = {},
                    onPlayStream = {},
                    onShareStream = {},
                    onEditStream = { _, _, _, _ -> null },
                    onDeleteStream = {},
                    contentBottomPadding = 94.dp
                )
            }
        }
        composeRule.waitForIdle()
        assertEquals(Color(0xFF0A0B10), observedAccent)

        // Toggle White -> Dark -> White -> Dark repeatedly
        repeat(3) {
            composeRule.onNodeWithTag("home_theme_toggle").performClick()
            composeRule.waitForIdle()
        }
        assertEquals(AppThemeMode.DARK, currentMode)
        assertEquals(Color(0xFFFFFFFF), observedAccent)
        assertEquals(Color(0xFFFFFFFF), observedTextPrimary)
        composeRule.onNodeWithTag("home_shortcut_music").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun downloadsScreen_separatesAudioBitratesAndVideoResolutionsIndependently() {
        val mixedInfo = InspectedMediaInfo(
            originalUrl = "https://example.com/watch?v=demo",
            title = "Workflow Verification Clip",
            author = "Creator",
            thumbnailUrl = null,
            durationLabel = "3:20",
            options = listOf(
                DownloadOption(
                    id = "v_1080_mp4",
                    label = "1080p MP4",
                    mediaType = DownloadMediaType.MP4,
                    formatId = "137",
                    ext = "mp4",
                    mimeType = "video/mp4",
                    downloadUrl = "https://example.com/v1080.mp4",
                    sizeBytes = 40_000_000L
                ),
                DownloadOption(
                    id = "v_720_webm",
                    label = "720p WebM",
                    mediaType = DownloadMediaType.MP4,
                    formatId = "247",
                    ext = "webm",
                    mimeType = "video/webm",
                    downloadUrl = "https://example.com/v720.webm",
                    sizeBytes = 18_000_000L
                ),
                DownloadOption(
                    id = "a_320_mp3",
                    label = "Audio 320kbps MP3",
                    mediaType = DownloadMediaType.AUDIO,
                    formatId = "a320",
                    ext = "mp3",
                    mimeType = "audio/mpeg",
                    downloadUrl = "https://example.com/a320.mp3",
                    sizeBytes = 8_000_000L
                ),
                DownloadOption(
                    id = "a_128_m4a",
                    label = "Audio 128kbps M4A",
                    mediaType = DownloadMediaType.AUDIO,
                    formatId = "140",
                    ext = "m4a",
                    mimeType = "audio/mp4",
                    downloadUrl = "https://example.com/a128.m4a",
                    sizeBytes = 3_200_000L
                )
            )
        )
        var startedOptionId: String? = null

        composeRule.setContent {
            AbirPlayerTheme(themeMode = AppThemeMode.DARK) {
                DownloadsScreen(
                    downloads = emptyList(),
                    inspectedMedia = mixedInfo,
                    isInspecting = false,
                    isStartingDownload = false,
                    inspectError = null,
                    serverBaseUrl = "https://example.com",
                    onBack = {},
                    onOpenRunningDownloads = {},
                    onFetchMedia = {},
                    onClearInspected = {},
                    onSaveServerUrl = { true },
                    onStartDownload = { _, opt -> startedOptionId = opt.id },
                    onPauseDownload = {},
                    onResumeDownload = {},
                    onCancelDownload = {},
                    onDeleteDownload = {},
                    onClearFinishedHistory = {},
                    onPlayDownloadedItem = {}
                )
            }
        }

        // Audio workflow: must show Audio Format & Bitrate ONLY (no video resolutions)
        composeRule.onNodeWithText("Audio Format").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Audio Quality / Bitrate").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("download_audio_format_mp3").assertIsDisplayed()
        composeRule.onNodeWithTag("download_audio_format_m4a").assertIsDisplayed()
        composeRule.onNodeWithTag("download_option_v_1080_mp4").assertDoesNotExist()
        composeRule.onNodeWithTag("download_option_a_320_mp3").assertIsDisplayed()
        composeRule.onNodeWithTag("downloads_start_button").performScrollTo().performClick()
        assertEquals("a_320_mp3", startedOptionId)

        // Switch to Video workflow: must show Video Format & Resolution ONLY (no audio bitrates)
        composeRule.onNodeWithTag("downloads_tab_video").performScrollTo().performClick()
        composeRule.onNodeWithText("Video Format").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Video Resolution").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("download_video_format_mp4").assertIsDisplayed()
        composeRule.onNodeWithTag("download_video_format_webm").assertIsDisplayed()
        composeRule.onNodeWithTag("download_option_a_320_mp3").assertDoesNotExist()
        composeRule.onNodeWithTag("download_option_v_1080_mp4").assertIsDisplayed()
        composeRule.onNodeWithTag("downloads_start_button").performScrollTo().performClick()
        assertEquals("v_1080_mp4", startedOptionId)
    }

    @Test
    fun motionComponents_composeAndTransitionCleanly() {
        var playing by mutableStateOf(false)
        var fav by mutableStateOf(false)
        var dlStatus by mutableStateOf(DownloadStatus.DOWNLOADING)

        composeRule.setContent {
            AbirPlayerTheme(themeMode = AppThemeMode.DARK) {
                MorphingPlayPauseIcon(isPlaying = playing, tint = Color.White)
                MorphingFavoriteIcon(isFavorite = fav, activeTint = Color.White, inactiveTint = Color.Gray)
                AudioVisualizerBars(isPlaying = playing, color = Color.White)
                DownloadStatusMorphBadge(
                    status = dlStatus,
                    progressFraction = 0.6f,
                    accentColor = Color.White,
                    mutedColor = Color.Gray
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Play").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Favorite").assertIsDisplayed()

        playing = true
        fav = true
        dlStatus = DownloadStatus.COMPLETED
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Pause").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Remove favorite").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Completed").assertIsDisplayed()
    }

    @Test
    fun videoTimeline_usesContrastingStrokeInDarkAndWhiteThemes() {
        val darkColors = com.example.player.resolveVideoTimelineColors(
            isDark = true,
            accentColor = Color(0xFFFFFFFF)
        )
        val lightColors = com.example.player.resolveVideoTimelineColors(
            isDark = false,
            accentColor = Color(0xFF0A0B10)
        )

        // Dark Mode must have a bright contrasting stroke; White Mode must have a dark contrasting stroke.
        assertTrue(darkColors.trackStroke.red > 0.85f && darkColors.trackStroke.green > 0.85f && darkColors.trackStroke.blue > 0.85f)
        assertTrue(lightColors.trackStroke.red < 0.2f && lightColors.trackStroke.green < 0.2f && lightColors.trackStroke.blue < 0.2f)
        assertTrue(darkColors.thumbStroke != darkColors.thumbFill)
        assertTrue(lightColors.thumbStroke != lightColors.thumbFill)

        var currentMode by mutableStateOf(AppThemeMode.DARK)
        var seekValue by mutableStateOf(30_000f)

        composeRule.setContent {
            AbirPlayerTheme(
                themeMode = currentMode,
                accentPreset = AccentPreset.MONOCHROME_GLOW
            ) {
                com.example.player.StrokedVideoTimeline(
                    value = seekValue,
                    onValueChange = { seekValue = it },
                    valueRange = 0f..120_000f,
                    enabled = true
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("video_seek_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("video_seek_track", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("video_seek_thumb", useUnmergedTree = true).assertIsDisplayed()

        // Switch dynamically to White Mode and verify seek bar remains displayed and responsive.
        currentMode = AppThemeMode.WHITE
        seekValue = 75_000f
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("video_seek_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("video_seek_track", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("video_seek_thumb", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun splashLogoAsset_hasTransparentCornersWithoutBlackSquare() {
        val logoFile = java.io.File("src/main/res/drawable/ic_abir_app_logo.png")
        assertTrue("ic_abir_app_logo.png should exist", logoFile.exists())
        val bitmap = android.graphics.BitmapFactory.decodeFile(logoFile.absolutePath)
        assertTrue("Decoded bitmap should not be null", bitmap != null)
        val w = bitmap.width
        val h = bitmap.height
        val cornerAlphas = listOf(
            android.graphics.Color.alpha(bitmap.getPixel(0, 0)),
            android.graphics.Color.alpha(bitmap.getPixel(w - 1, 0)),
            android.graphics.Color.alpha(bitmap.getPixel(0, h - 1)),
            android.graphics.Color.alpha(bitmap.getPixel(w - 1, h - 1))
        )
        assertEquals(listOf(0, 0, 0, 0), cornerAlphas)
        val centerAlpha = android.graphics.Color.alpha(bitmap.getPixel(w / 2, h / 2))
        assertEquals(255, centerAlpha)
    }
}
