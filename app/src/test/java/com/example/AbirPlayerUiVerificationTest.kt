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
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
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
import com.example.ui.components.GlassBottomNavBar
import com.example.ui.components.MainTab
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MusicScreen
import com.example.ui.screens.NetworkScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VideosScreen
import com.example.ui.theme.AbirPlayerTheme
import com.example.ui.theme.LocalAbirPalette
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

        composeRule.onNodeWithText("About ABIR PLAYER").performScrollTo().performClick()
        composeRule.onNodeWithTag("about_overflow_button").assertIsDisplayed()
        composeRule.onNodeWithTag("about_version_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("about_creator_facebook").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("about_creator_gmail").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("about_personal_signature").performScrollTo().assertIsDisplayed()
    }
}
