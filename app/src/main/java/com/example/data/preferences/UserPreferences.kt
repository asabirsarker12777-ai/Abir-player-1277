package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.download.MediaDownloadManager
import com.example.data.update.AppUpdateManager
import com.example.model.AccentPreset
import com.example.model.AppThemeMode
import com.example.model.BackgroundPreset
import com.example.model.DynamicIslandMode
import com.example.model.PlaybackEngine
import com.example.model.PrivateLockType
import com.example.model.SortField
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "abir_player_prefs")

data class PlayerSettings(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val accentPreset: AccentPreset = AccentPreset.MONOCHROME_GLOW,
    val backgroundPreset: BackgroundPreset = BackgroundPreset.MIDNIGHT_SLATE,
    val customAccentHex: Long? = null,
    val customBackgroundPath: String? = null,
    val defaultNetworkEngine: PlaybackEngine = PlaybackEngine.AUTO,
    val defaultVideoSpeed: Float = 1.0f,
    val resumeVideoPlayback: Boolean = true,
    val resumeAudioPlayback: Boolean = true,
    val autoPlayNextAudio: Boolean = true,
    val vlcHardwareAcceleration: Boolean = true,
    val gestureControlsEnabled: Boolean = true,
    val autoResumeOnLaunch: Boolean = false,
    val videoBackgroundPlay: Boolean = false,
    val privatePinHash: String? = null,
    val privateLockType: PrivateLockType = PrivateLockType.PIN,
    val privateTouchLockEnabled: Boolean = false,
    val privateSecurityQuestion: String? = null,
    val privateSecurityAnswerHash: String? = null,
    val musicSortField: SortField = SortField.NAME,
    val musicSortAscending: Boolean = true,
    val musicGridView: Boolean = false,
    val videoSortField: SortField = SortField.DATE,
    val videoSortAscending: Boolean = false,
    val lastMediaType: String? = null, // AUDIO or VIDEO
    val lastAudioUri: String? = null,
    val lastAudioArtworkUri: String? = null,
    val lastAudioPositionMs: Long = 0L,
    val lastVideoUri: String? = null,
    val lastVideoTitle: String? = null,
    val lastVideoPositionMs: Long = 0L,
    val lastVideoIsStream: Boolean = false,
    val updateManifestUrl: String = AppUpdateManager.DEFAULT_UPDATE_SOURCE_URL,
    val autoCheckUpdates: Boolean = true,
    val lastNotifiedUpdateKey: String? = null,
    val updateNotificationPrompted: Boolean = false,
    val snowfallOnRefresh: Boolean = true,
    val downloaderServerUrl: String = MediaDownloadManager.API_BASE_URL,
    val manageMediaPromptShown: Boolean = false,
    val dynamicIslandEnabled: Boolean = true,
    val dynamicIslandUserChoice: Boolean = false,
    val dynamicIslandDontAskAgain: Boolean = false,
    val dynamicIslandSnoozeUntilMs: Long = 0L,
    val dynamicIslandLastNotifMs: Long = 0L,
    val dynamicIslandMode: DynamicIslandMode = DynamicIslandMode.SHOW_WHILE_PLAYING,
    val dynamicIslandSizePercent: Int = 100,
    val dynamicIslandTopOffsetDp: Int = 4,
    val dynamicIslandHideInLandscape: Boolean = true,
    val dynamicIslandKeepAliveEnabled: Boolean = true,
    val dynamicIslandAboveStatusBar: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val ACCENT_GLOW_DEFAULT_MIGRATED = booleanPreferencesKey("accent_glow_default_v2")
        val UI2_DEFAULT_MIGRATED = booleanPreferencesKey("ui2_default_migrated_v1")
        val REDESIGN_V4_MIGRATED = booleanPreferencesKey("redesign_v4_migrated")
        val LIQUID_GLOW_V5_MIGRATED = booleanPreferencesKey("liquid_glow_v5_migrated")
        val BACKGROUND_PRESET = stringPreferencesKey("background_preset")
        val CUSTOM_ACCENT_HEX = longPreferencesKey("custom_accent_hex")
        val CUSTOM_BACKGROUND_PATH = stringPreferencesKey("custom_background_path")
        val DEFAULT_NETWORK_ENGINE = stringPreferencesKey("default_network_engine")
        val DEFAULT_VIDEO_SPEED = floatPreferencesKey("default_video_speed")
        val RESUME_VIDEO_PLAYBACK = booleanPreferencesKey("resume_video_playback")
        val RESUME_AUDIO_PLAYBACK = booleanPreferencesKey("resume_audio_playback")
        val AUTO_PLAY_NEXT_AUDIO = booleanPreferencesKey("auto_play_next_audio")
        val VLC_HW_ACCEL = booleanPreferencesKey("vlc_hw_accel")
        val GESTURE_CONTROLS = booleanPreferencesKey("gesture_controls")
        val AUTO_RESUME_ON_LAUNCH = booleanPreferencesKey("auto_resume_on_launch")
        val VIDEO_BACKGROUND_PLAY = booleanPreferencesKey("video_background_play")
        val PRIVATE_PIN_HASH = stringPreferencesKey("private_pin_hash")
        val PRIVATE_LOCK_TYPE = stringPreferencesKey("private_lock_type")
        val PRIVATE_TOUCH_LOCK = booleanPreferencesKey("private_touch_lock")
        val PRIVATE_SECURITY_QUESTION = stringPreferencesKey("private_security_question")
        val PRIVATE_SECURITY_ANSWER_HASH = stringPreferencesKey("private_security_answer_hash")
        val MUSIC_SORT_FIELD = stringPreferencesKey("music_sort_field")
        val MUSIC_SORT_ASC = booleanPreferencesKey("music_sort_asc")
        val MUSIC_GRID_VIEW = booleanPreferencesKey("music_grid_view")
        val VIDEO_SORT_FIELD = stringPreferencesKey("video_sort_field")
        val VIDEO_SORT_ASC = booleanPreferencesKey("video_sort_asc")
        val LAST_MEDIA_TYPE = stringPreferencesKey("last_media_type")
        val LAST_AUDIO_URI = stringPreferencesKey("last_audio_uri")
        val LAST_AUDIO_ARTWORK_URI = stringPreferencesKey("last_audio_artwork_uri")
        val LAST_AUDIO_POSITION = longPreferencesKey("last_audio_position")
        val LAST_VIDEO_URI = stringPreferencesKey("last_video_uri")
        val LAST_VIDEO_TITLE = stringPreferencesKey("last_video_title")
        val LAST_VIDEO_POSITION = longPreferencesKey("last_video_position")
        val LAST_VIDEO_IS_STREAM = booleanPreferencesKey("last_video_is_stream")
        val UPDATE_MANIFEST_URL = stringPreferencesKey("update_manifest_url")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val LAST_NOTIFIED_UPDATE_KEY = stringPreferencesKey("last_notified_update_key")
        val UPDATE_NOTIFICATION_PROMPTED = booleanPreferencesKey("update_notification_prompted")
        val SNOWFALL_ON_REFRESH = booleanPreferencesKey("snowfall_on_refresh")
        val DOWNLOADER_SERVER_URL = stringPreferencesKey("downloader_server_url")
        val MANAGE_MEDIA_PROMPT_SHOWN = booleanPreferencesKey("manage_media_prompt_shown")
        val DYNAMIC_ISLAND_ENABLED = booleanPreferencesKey("dynamic_island_enabled")
        val DYNAMIC_ISLAND_USER_CHOICE = booleanPreferencesKey("dynamic_island_user_choice")
        val DYNAMIC_ISLAND_DONT_ASK_AGAIN = booleanPreferencesKey("dynamic_island_dont_ask_again")
        val DYNAMIC_ISLAND_SNOOZE_UNTIL_MS = longPreferencesKey("dynamic_island_snooze_until_ms")
        val DYNAMIC_ISLAND_LAST_NOTIF_MS = longPreferencesKey("dynamic_island_last_notif_ms")
        val DYNAMIC_ISLAND_MODE = stringPreferencesKey("dynamic_island_mode")
        val DYNAMIC_ISLAND_SIZE_PERCENT = intPreferencesKey("dynamic_island_size_percent")
        val DYNAMIC_ISLAND_TOP_OFFSET_DP = intPreferencesKey("dynamic_island_top_offset_dp")
        val DYNAMIC_ISLAND_HIDE_IN_LANDSCAPE = booleanPreferencesKey("dynamic_island_hide_in_landscape")
        val DYNAMIC_ISLAND_KEEP_ALIVE_ENABLED = booleanPreferencesKey("dynamic_island_keep_alive_enabled")
        val DYNAMIC_ISLAND_ABOVE_STATUS_BAR = booleanPreferencesKey("dynamic_island_above_status_bar")
    }

    val settingsFlow: Flow<PlayerSettings> = context.dataStore.data.map { prefs ->
        val themeName = prefs[Keys.THEME_MODE] ?: AppThemeMode.SYSTEM.name
        val themeMode = runCatching { AppThemeMode.valueOf(themeName) }.getOrDefault(AppThemeMode.SYSTEM)
        val migratedGlow = prefs[Keys.ACCENT_GLOW_DEFAULT_MIGRATED] == true
        val migratedUi2 = prefs[Keys.UI2_DEFAULT_MIGRATED] == true
        val migratedV4 = prefs[Keys.REDESIGN_V4_MIGRATED] == true
        val migratedV5 = prefs[Keys.LIQUID_GLOW_V5_MIGRATED] == true
        val accentName = prefs[Keys.ACCENT_PRESET]
        val accentPreset = when {
            accentName == null -> AccentPreset.MONOCHROME_GLOW
            !migratedV5 && (accentName == AccentPreset.TEAL.name || accentName == AccentPreset.VIOLET.name || accentName == AccentPreset.RED.name) -> AccentPreset.MONOCHROME_GLOW
            !migratedV4 && (accentName == AccentPreset.VIOLET.name || accentName == AccentPreset.RED.name) -> AccentPreset.MONOCHROME_GLOW
            !migratedUi2 && accentName == AccentPreset.RED.name -> AccentPreset.MONOCHROME_GLOW
            !migratedGlow && accentName == AccentPreset.RED.name -> AccentPreset.MONOCHROME_GLOW
            else -> runCatching { AccentPreset.valueOf(accentName) }.getOrDefault(AccentPreset.MONOCHROME_GLOW)
        }
        val backgroundName = prefs[Keys.BACKGROUND_PRESET]
        val backgroundPreset = when {
            backgroundName == null -> BackgroundPreset.MIDNIGHT_SLATE
            !migratedUi2 && backgroundName == BackgroundPreset.OBSIDIAN_BLACK.name -> BackgroundPreset.MIDNIGHT_SLATE
            else -> runCatching { BackgroundPreset.valueOf(backgroundName) }.getOrDefault(BackgroundPreset.MIDNIGHT_SLATE)
        }
        val lockTypeName = prefs[Keys.PRIVATE_LOCK_TYPE] ?: PrivateLockType.PIN.name
        val privateLockType = runCatching { PrivateLockType.valueOf(lockTypeName) }
            .getOrDefault(PrivateLockType.PIN)
        val engineName = prefs[Keys.DEFAULT_NETWORK_ENGINE] ?: PlaybackEngine.AUTO.name
        val engine = runCatching { PlaybackEngine.valueOf(engineName) }.getOrDefault(PlaybackEngine.AUTO)
        val musicSortField = runCatching {
            SortField.valueOf(prefs[Keys.MUSIC_SORT_FIELD] ?: SortField.NAME.name)
        }.getOrDefault(SortField.NAME)
        val videoSortField = runCatching {
            SortField.valueOf(prefs[Keys.VIDEO_SORT_FIELD] ?: SortField.DATE.name)
        }.getOrDefault(SortField.DATE)

        PlayerSettings(
            themeMode = themeMode,
            accentPreset = accentPreset,
            backgroundPreset = backgroundPreset,
            customAccentHex = prefs[Keys.CUSTOM_ACCENT_HEX],
            customBackgroundPath = prefs[Keys.CUSTOM_BACKGROUND_PATH],
            defaultNetworkEngine = engine,
            defaultVideoSpeed = prefs[Keys.DEFAULT_VIDEO_SPEED] ?: 1.0f,
            resumeVideoPlayback = prefs[Keys.RESUME_VIDEO_PLAYBACK] ?: true,
            resumeAudioPlayback = prefs[Keys.RESUME_AUDIO_PLAYBACK] ?: true,
            autoPlayNextAudio = prefs[Keys.AUTO_PLAY_NEXT_AUDIO] ?: true,
            vlcHardwareAcceleration = prefs[Keys.VLC_HW_ACCEL] ?: true,
            gestureControlsEnabled = prefs[Keys.GESTURE_CONTROLS] ?: true,
            autoResumeOnLaunch = prefs[Keys.AUTO_RESUME_ON_LAUNCH] ?: false,
            videoBackgroundPlay = prefs[Keys.VIDEO_BACKGROUND_PLAY] ?: false,
            privatePinHash = prefs[Keys.PRIVATE_PIN_HASH],
            privateLockType = privateLockType,
            privateTouchLockEnabled = prefs[Keys.PRIVATE_TOUCH_LOCK] ?: false,
            privateSecurityQuestion = prefs[Keys.PRIVATE_SECURITY_QUESTION],
            privateSecurityAnswerHash = prefs[Keys.PRIVATE_SECURITY_ANSWER_HASH],
            musicSortField = musicSortField,
            musicSortAscending = prefs[Keys.MUSIC_SORT_ASC] ?: true,
            musicGridView = prefs[Keys.MUSIC_GRID_VIEW] ?: false,
            videoSortField = videoSortField,
            videoSortAscending = prefs[Keys.VIDEO_SORT_ASC] ?: false,
            lastMediaType = prefs[Keys.LAST_MEDIA_TYPE],
            lastAudioUri = prefs[Keys.LAST_AUDIO_URI],
            lastAudioArtworkUri = prefs[Keys.LAST_AUDIO_ARTWORK_URI],
            lastAudioPositionMs = prefs[Keys.LAST_AUDIO_POSITION] ?: 0L,
            lastVideoUri = prefs[Keys.LAST_VIDEO_URI],
            lastVideoTitle = prefs[Keys.LAST_VIDEO_TITLE],
            lastVideoPositionMs = prefs[Keys.LAST_VIDEO_POSITION] ?: 0L,
            lastVideoIsStream = prefs[Keys.LAST_VIDEO_IS_STREAM] ?: false,
            updateManifestUrl = prefs[Keys.UPDATE_MANIFEST_URL]
                ?.trim()
                ?.takeIf {
                    it.isNotBlank() &&
                        !it.trimEnd('/').equals(
                            "https://github.com/asabirsarker12777-ai/Abir-player",
                            ignoreCase = true
                        )
                }
                ?: AppUpdateManager.DEFAULT_UPDATE_SOURCE_URL,
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
            lastNotifiedUpdateKey = prefs[Keys.LAST_NOTIFIED_UPDATE_KEY],
            updateNotificationPrompted = prefs[Keys.UPDATE_NOTIFICATION_PROMPTED] ?: false,
            snowfallOnRefresh = prefs[Keys.SNOWFALL_ON_REFRESH] ?: true,
            downloaderServerUrl = prefs[Keys.DOWNLOADER_SERVER_URL]?.takeIf { it.isNotBlank() }
                ?: MediaDownloadManager.API_BASE_URL,
            manageMediaPromptShown = prefs[Keys.MANAGE_MEDIA_PROMPT_SHOWN] ?: false,
            dynamicIslandUserChoice = prefs[Keys.DYNAMIC_ISLAND_USER_CHOICE] ?: false,
            dynamicIslandEnabled = if (prefs[Keys.DYNAMIC_ISLAND_USER_CHOICE] == true) {
                prefs[Keys.DYNAMIC_ISLAND_ENABLED] ?: true
            } else {
                true
            },
            dynamicIslandDontAskAgain = prefs[Keys.DYNAMIC_ISLAND_DONT_ASK_AGAIN] ?: false,
            dynamicIslandSnoozeUntilMs = prefs[Keys.DYNAMIC_ISLAND_SNOOZE_UNTIL_MS] ?: 0L,
            dynamicIslandLastNotifMs = prefs[Keys.DYNAMIC_ISLAND_LAST_NOTIF_MS] ?: 0L,
            dynamicIslandMode = runCatching {
                DynamicIslandMode.valueOf(
                    prefs[Keys.DYNAMIC_ISLAND_MODE] ?: DynamicIslandMode.SHOW_WHILE_PLAYING.name
                )
            }.getOrDefault(DynamicIslandMode.SHOW_WHILE_PLAYING),
            dynamicIslandSizePercent = (prefs[Keys.DYNAMIC_ISLAND_SIZE_PERCENT] ?: 100).coerceIn(80, 140),
            dynamicIslandTopOffsetDp = (prefs[Keys.DYNAMIC_ISLAND_TOP_OFFSET_DP] ?: 4).coerceIn(-24, 60),
            dynamicIslandHideInLandscape = prefs[Keys.DYNAMIC_ISLAND_HIDE_IN_LANDSCAPE] ?: true,
            dynamicIslandKeepAliveEnabled = prefs[Keys.DYNAMIC_ISLAND_KEEP_ALIVE_ENABLED] ?: true,
            dynamicIslandAboveStatusBar = prefs[Keys.DYNAMIC_ISLAND_ABOVE_STATUS_BAR] ?: false
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentPreset(preset: AccentPreset) {
        context.dataStore.edit {
            it[Keys.ACCENT_PRESET] = preset.name
            it[Keys.ACCENT_GLOW_DEFAULT_MIGRATED] = true
            it[Keys.UI2_DEFAULT_MIGRATED] = true
            it[Keys.REDESIGN_V4_MIGRATED] = true
            it[Keys.LIQUID_GLOW_V5_MIGRATED] = true
            it.remove(Keys.CUSTOM_ACCENT_HEX)
        }
    }

    suspend fun setBackgroundPreset(preset: BackgroundPreset) {
        context.dataStore.edit {
            it[Keys.BACKGROUND_PRESET] = preset.name
            it[Keys.UI2_DEFAULT_MIGRATED] = true
            it[Keys.REDESIGN_V4_MIGRATED] = true
            it[Keys.LIQUID_GLOW_V5_MIGRATED] = true
        }
    }

    suspend fun setCustomAccentHex(colorHex: Long?) {
        context.dataStore.edit {
            it[Keys.ACCENT_GLOW_DEFAULT_MIGRATED] = true
            it[Keys.UI2_DEFAULT_MIGRATED] = true
            it[Keys.REDESIGN_V4_MIGRATED] = true
            it[Keys.LIQUID_GLOW_V5_MIGRATED] = true
            if (colorHex == null) {
                it.remove(Keys.CUSTOM_ACCENT_HEX)
            } else {
                it[Keys.CUSTOM_ACCENT_HEX] = colorHex
            }
        }
    }

    suspend fun setCustomBackgroundPath(path: String?) {
        context.dataStore.edit {
            if (path.isNullOrBlank()) {
                it.remove(Keys.CUSTOM_BACKGROUND_PATH)
            } else {
                it[Keys.CUSTOM_BACKGROUND_PATH] = path
            }
        }
    }

    suspend fun setDefaultNetworkEngine(engine: PlaybackEngine) {
        context.dataStore.edit { it[Keys.DEFAULT_NETWORK_ENGINE] = engine.name }
    }

    suspend fun setDefaultVideoSpeed(speed: Float) {
        context.dataStore.edit { it[Keys.DEFAULT_VIDEO_SPEED] = speed.coerceIn(0.25f, 3.0f) }
    }

    suspend fun setResumeVideoPlayback(enabled: Boolean) {
        context.dataStore.edit { it[Keys.RESUME_VIDEO_PLAYBACK] = enabled }
    }

    suspend fun setResumeAudioPlayback(enabled: Boolean) {
        context.dataStore.edit { it[Keys.RESUME_AUDIO_PLAYBACK] = enabled }
    }

    suspend fun setAutoPlayNextAudio(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_PLAY_NEXT_AUDIO] = enabled }
    }

    suspend fun setVlcHardwareAcceleration(enabled: Boolean) {
        context.dataStore.edit { it[Keys.VLC_HW_ACCEL] = enabled }
    }

    suspend fun setGestureControlsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.GESTURE_CONTROLS] = enabled }
    }

    suspend fun setAutoResumeOnLaunch(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_RESUME_ON_LAUNCH] = enabled }
    }

    suspend fun setVideoBackgroundPlay(enabled: Boolean) {
        context.dataStore.edit { it[Keys.VIDEO_BACKGROUND_PLAY] = enabled }
    }

    suspend fun setPrivatePinHash(hash: String?) {
        context.dataStore.edit {
            if (hash == null) it.remove(Keys.PRIVATE_PIN_HASH) else it[Keys.PRIVATE_PIN_HASH] = hash
        }
    }

    suspend fun setPrivateLockType(lockType: PrivateLockType) {
        context.dataStore.edit { it[Keys.PRIVATE_LOCK_TYPE] = lockType.name }
    }

    suspend fun setPrivateTouchLockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PRIVATE_TOUCH_LOCK] = enabled }
    }

    suspend fun setPrivateSecurityRecovery(question: String?, answerHash: String?) {
        context.dataStore.edit {
            if (question.isNullOrBlank() || answerHash.isNullOrBlank()) {
                it.remove(Keys.PRIVATE_SECURITY_QUESTION)
                it.remove(Keys.PRIVATE_SECURITY_ANSWER_HASH)
            } else {
                it[Keys.PRIVATE_SECURITY_QUESTION] = question.trim()
                it[Keys.PRIVATE_SECURITY_ANSWER_HASH] = answerHash
            }
        }
    }

    suspend fun setMusicSort(field: SortField, ascending: Boolean) {
        context.dataStore.edit {
            it[Keys.MUSIC_SORT_FIELD] = field.name
            it[Keys.MUSIC_SORT_ASC] = ascending
        }
    }

    suspend fun setMusicGridView(enabled: Boolean) {
        context.dataStore.edit {
            it[Keys.MUSIC_GRID_VIEW] = enabled
        }
    }

    suspend fun setVideoSort(field: SortField, ascending: Boolean) {
        context.dataStore.edit {
            it[Keys.VIDEO_SORT_FIELD] = field.name
            it[Keys.VIDEO_SORT_ASC] = ascending
        }
    }

    suspend fun saveLastAudioPlayback(uri: String, positionMs: Long, artworkUri: String? = null) {
        context.dataStore.edit {
            it[Keys.LAST_MEDIA_TYPE] = "AUDIO"
            it[Keys.LAST_AUDIO_URI] = uri
            if (!artworkUri.isNullOrBlank()) {
                it[Keys.LAST_AUDIO_ARTWORK_URI] = artworkUri
            }
            it[Keys.LAST_AUDIO_POSITION] = positionMs
        }
    }

    suspend fun saveLastVideoPlayback(uri: String, title: String, positionMs: Long, isStream: Boolean) {
        context.dataStore.edit {
            it[Keys.LAST_MEDIA_TYPE] = "VIDEO"
            it[Keys.LAST_VIDEO_URI] = uri
            it[Keys.LAST_VIDEO_TITLE] = title
            it[Keys.LAST_VIDEO_POSITION] = positionMs
            it[Keys.LAST_VIDEO_IS_STREAM] = isStream
        }
    }

    suspend fun setUpdateManifestUrl(url: String) {
        context.dataStore.edit {
            val clean = url.trim()
            if (clean.isEmpty()) {
                it.remove(Keys.UPDATE_MANIFEST_URL)
            } else {
                it[Keys.UPDATE_MANIFEST_URL] = clean
            }
        }
    }

    suspend fun setAutoCheckUpdates(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_CHECK_UPDATES] = enabled }
    }

    suspend fun setSnowfallOnRefresh(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SNOWFALL_ON_REFRESH] = enabled }
    }

    suspend fun setDownloaderServerUrl(url: String) {
        context.dataStore.edit {
            val clean = url.trim()
            if (clean.isEmpty()) {
                it.remove(Keys.DOWNLOADER_SERVER_URL)
            } else {
                it[Keys.DOWNLOADER_SERVER_URL] = clean
            }
        }
    }

    suspend fun setManageMediaPromptShown(shown: Boolean) {
        context.dataStore.edit { it[Keys.MANAGE_MEDIA_PROMPT_SHOWN] = shown }
    }

    suspend fun setLastNotifiedUpdateKey(key: String?) {
        context.dataStore.edit {
            val clean = key?.trim().orEmpty()
            if (clean.isEmpty()) {
                it.remove(Keys.LAST_NOTIFIED_UPDATE_KEY)
            } else {
                it[Keys.LAST_NOTIFIED_UPDATE_KEY] = clean
            }
        }
    }

    suspend fun setUpdateNotificationPrompted(prompted: Boolean) {
        context.dataStore.edit { it[Keys.UPDATE_NOTIFICATION_PROMPTED] = prompted }
    }

    suspend fun setDynamicIslandEnabled(enabled: Boolean, userInitiated: Boolean = true) {
        context.dataStore.edit {
            it[Keys.DYNAMIC_ISLAND_ENABLED] = enabled
            if (userInitiated) {
                it[Keys.DYNAMIC_ISLAND_USER_CHOICE] = true
            }
        }
    }

    suspend fun setDynamicIslandDontAskAgain(dontAsk: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_ISLAND_DONT_ASK_AGAIN] = dontAsk }
    }

    suspend fun setDynamicIslandSnoozeUntilMs(untilMs: Long) {
        context.dataStore.edit { it[Keys.DYNAMIC_ISLAND_SNOOZE_UNTIL_MS] = untilMs }
    }

    suspend fun setDynamicIslandLastNotifMs(atMs: Long) {
        context.dataStore.edit { it[Keys.DYNAMIC_ISLAND_LAST_NOTIF_MS] = atMs }
    }

    suspend fun resetDynamicIslandPrompts() {
        context.dataStore.edit {
            it[Keys.DYNAMIC_ISLAND_DONT_ASK_AGAIN] = false
            it[Keys.DYNAMIC_ISLAND_SNOOZE_UNTIL_MS] = 0L
            it[Keys.DYNAMIC_ISLAND_LAST_NOTIF_MS] = 0L
        }
    }

    suspend fun setDynamicIslandMode(mode: DynamicIslandMode) {
        context.dataStore.edit { it[Keys.DYNAMIC_ISLAND_MODE] = mode.name }
    }

    suspend fun setDynamicIslandSizePercent(percent: Int) {
        context.dataStore.edit { it[Keys.DYNAMIC_ISLAND_SIZE_PERCENT] = percent.coerceIn(80, 140) }
    }

    suspend fun setDynamicIslandTopOffsetDp(offsetDp: Int) {
        context.dataStore.edit { it[Keys.DYNAMIC_ISLAND_TOP_OFFSET_DP] = offsetDp.coerceIn(-24, 60) }
    }

    suspend fun setDynamicIslandHideInLandscape(hide: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_ISLAND_HIDE_IN_LANDSCAPE] = hide }
    }

    suspend fun setDynamicIslandKeepAliveEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_ISLAND_KEEP_ALIVE_ENABLED] = enabled }
    }

    suspend fun setDynamicIslandAboveStatusBar(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_ISLAND_ABOVE_STATUS_BAR] = enabled }
    }
}
