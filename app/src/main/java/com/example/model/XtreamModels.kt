package com.example.model

import androidx.compose.runtime.Immutable
import com.example.data.local.XtreamServerEntity

enum class XtreamContentType(val label: String) {
    LIVE("Live TV"),
    VOD("Movies"),
    SERIES("Series")
}

@Immutable
data class XtreamAccountInfo(
    val status: String,
    val expiryLabel: String,
    val activeConnections: String,
    val maxConnections: String
)

@Immutable
data class XtreamCategory(
    val categoryId: String,
    val categoryName: String
)

@Immutable
data class XtreamStreamItem(
    val id: String,
    val name: String,
    val streamIcon: String?,
    val categoryId: String,
    val containerExtension: String,
    val contentType: XtreamContentType,
    val streamUrl: String
)

@Immutable
data class XtreamEpisode(
    val id: String,
    val title: String,
    val season: Int,
    val episodeNumber: Int,
    val containerExtension: String,
    val streamUrl: String
)

@Immutable
data class XtreamSeriesDetail(
    val seriesId: String,
    val title: String,
    val coverUrl: String?,
    val seasons: Map<Int, List<XtreamEpisode>>
)

@Immutable
data class XtreamBrowserState(
    val activeServer: XtreamServerEntity? = null,
    val isConnecting: Boolean = false,
    val isLoadingSection: Boolean = false,
    val errorMessage: String? = null,
    val accountInfo: XtreamAccountInfo? = null,
    val contentType: XtreamContentType = XtreamContentType.LIVE,
    val categories: List<XtreamCategory> = emptyList(),
    val items: List<XtreamStreamItem> = emptyList(),
    val selectedCategoryId: String? = null,
    val searchQuery: String = "",
    val useHlsForLive: Boolean = true,
    val selectedSeries: XtreamSeriesDetail? = null,
    val isLoadingSeries: Boolean = false
)
