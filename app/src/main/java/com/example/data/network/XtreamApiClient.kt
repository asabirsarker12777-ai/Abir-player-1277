package com.example.data.network

import com.example.model.XtreamAccountInfo
import com.example.model.XtreamCategory
import com.example.model.XtreamContentType
import com.example.model.XtreamEpisode
import com.example.model.XtreamSeriesDetail
import com.example.model.XtreamStreamItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class XtreamSectionPayload(
    val categories: List<XtreamCategory>,
    val items: List<XtreamStreamItem>
)

object XtreamApiClient {

    fun normalizeServerUrl(raw: String): String {
        var cleaned = raw.trim()
        if (cleaned.isEmpty()) return ""
        val lower = cleaned.lowercase(Locale.US)
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
            cleaned = "http://$cleaned"
        }
        cleaned = cleaned
            .substringBefore("/player_api.php")
            .substringBefore("/get.php")
            .trimEnd('/')
        return cleaned
    }

    suspend fun authenticate(
        rawServerUrl: String,
        username: String,
        password: String
    ): Result<XtreamAccountInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = normalizeServerUrl(rawServerUrl)
            require(baseUrl.isNotBlank()) { "Enter Xtream server URL." }
            val user = username.trim()
            val pass = password.trim()
            require(user.isNotBlank() && pass.isNotBlank()) { "Enter username and password." }

            val apiUrl = buildApiUrl(baseUrl, user, pass, action = null)
            val body = httpGet(apiUrl)
            val root = JSONObject(body)
            val userInfo = root.optJSONObject("user_info")
                ?: error("Invalid response from Xtream server.")

            val authVal = userInfo.optString("auth", "1")
            if (authVal == "0") {
                error("Authentication failed. Check username or password.")
            }

            val status = userInfo.optString("status", "Active").ifBlank { "Active" }
            val expRaw = userInfo.optString("exp_date", "")
            val expLabel = expRaw.toLongOrNull()?.takeIf { it > 0L }?.let { sec ->
                SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(sec * 1000L))
            } ?: "Unlimited"
            val activeCons = userInfo.optString("active_cons", "0")
            val maxCons = userInfo.optString("max_connections", "1")

            XtreamAccountInfo(
                status = status,
                expiryLabel = expLabel,
                activeConnections = activeCons,
                maxConnections = maxCons
            )
        }
    }

    suspend fun fetchSection(
        rawServerUrl: String,
        username: String,
        password: String,
        contentType: XtreamContentType,
        useHlsForLive: Boolean
    ): Result<XtreamSectionPayload> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = normalizeServerUrl(rawServerUrl)
            val user = username.trim()
            val pass = password.trim()
            val encUser = URLEncoder.encode(user, "UTF-8")
            val encPass = URLEncoder.encode(pass, "UTF-8")

            val (catAction, streamAction) = when (contentType) {
                XtreamContentType.LIVE -> "get_live_categories" to "get_live_streams"
                XtreamContentType.VOD -> "get_vod_categories" to "get_vod_streams"
                XtreamContentType.SERIES -> "get_series_categories" to "get_series"
            }

            val categoriesJson = runCatching {
                httpGet(buildApiUrl(baseUrl, user, pass, catAction))
            }.getOrDefault("[]")
            val categories = parseCategories(categoriesJson)

            val streamsJson = httpGet(buildApiUrl(baseUrl, user, pass, streamAction))
            val items = parseStreams(
                rawJson = streamsJson,
                baseUrl = baseUrl,
                encUser = encUser,
                encPass = encPass,
                contentType = contentType,
                useHlsForLive = useHlsForLive
            )
            XtreamSectionPayload(categories = categories, items = items)
        }
    }

    suspend fun fetchSeriesDetail(
        rawServerUrl: String,
        username: String,
        password: String,
        seriesId: String,
        title: String,
        coverUrl: String?
    ): Result<XtreamSeriesDetail> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = normalizeServerUrl(rawServerUrl)
            val user = username.trim()
            val pass = password.trim()
            val encUser = URLEncoder.encode(user, "UTF-8")
            val encPass = URLEncoder.encode(pass, "UTF-8")
            val url = "${buildApiUrl(baseUrl, user, pass, "get_series_info")}&series_id=${URLEncoder.encode(seriesId, "UTF-8")}"
            val root = JSONObject(httpGet(url))

            val seasonMap = linkedMapOf<Int, MutableList<XtreamEpisode>>()
            val episodesAny = root.opt("episodes")

            fun addEpisodeObj(obj: JSONObject, fallbackSeason: Int) {
                val epId = obj.optString("id").ifBlank { return }
                val epTitle = obj.optString("title").ifBlank {
                    "Episode ${obj.optInt("episode_num", 1)}"
                }
                val seasonNum = obj.optInt("season", fallbackSeason).coerceAtLeast(1)
                val epNum = obj.optInt("episode_num", 0)
                val ext = obj.optString("container_extension", "mp4").ifBlank { "mp4" }
                val streamUrl = "$baseUrl/series/$encUser/$encPass/$epId.$ext"
                seasonMap.getOrPut(seasonNum) { mutableListOf() }.add(
                    XtreamEpisode(
                        id = epId,
                        title = epTitle,
                        season = seasonNum,
                        episodeNumber = epNum,
                        containerExtension = ext,
                        streamUrl = streamUrl
                    )
                )
            }

            when (episodesAny) {
                is JSONObject -> {
                    val keys = episodesAny.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val fallbackSeason = key.toIntOrNull() ?: 1
                        val arr = episodesAny.optJSONArray(key) ?: continue
                        for (i in 0 until arr.length()) {
                            arr.optJSONObject(i)?.let { addEpisodeObj(it, fallbackSeason) }
                        }
                    }
                }
                is JSONArray -> {
                    for (i in 0 until episodesAny.length()) {
                        episodesAny.optJSONObject(i)?.let { addEpisodeObj(it, 1) }
                    }
                }
            }

            val sortedSeasons = seasonMap.toSortedMap().mapValues { (_, list) ->
                list.sortedBy { it.episodeNumber }
            }
            XtreamSeriesDetail(
                seriesId = seriesId,
                title = title,
                coverUrl = coverUrl,
                seasons = sortedSeasons
            )
        }
    }

    fun buildLiveStreamUrl(
        rawServerUrl: String,
        username: String,
        password: String,
        streamId: String,
        useHls: Boolean
    ): String {
        val baseUrl = normalizeServerUrl(rawServerUrl)
        val encUser = URLEncoder.encode(username.trim(), "UTF-8")
        val encPass = URLEncoder.encode(password.trim(), "UTF-8")
        val ext = if (useHls) "m3u8" else "ts"
        return "$baseUrl/live/$encUser/$encPass/$streamId.$ext"
    }

    private fun buildApiUrl(baseUrl: String, username: String, password: String, action: String?): String {
        val encUser = URLEncoder.encode(username, "UTF-8")
        val encPass = URLEncoder.encode(password, "UTF-8")
        val base = "$baseUrl/player_api.php?username=$encUser&password=$encPass"
        return if (action.isNullOrBlank()) base else "$base&action=$action"
    }

    private fun parseCategories(rawJson: String): List<XtreamCategory> {
        val trimmed = rawJson.trim()
        if (!trimmed.startsWith("[")) return emptyList()
        val arr = JSONArray(trimmed)
        val list = ArrayList<XtreamCategory>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("category_id")
            val name = obj.optString("category_name").trim()
            if (id.isNotBlank() && name.isNotBlank()) {
                list.add(XtreamCategory(categoryId = id, categoryName = name))
            }
        }
        return list
    }

    private fun parseStreams(
        rawJson: String,
        baseUrl: String,
        encUser: String,
        encPass: String,
        contentType: XtreamContentType,
        useHlsForLive: Boolean
    ): List<XtreamStreamItem> {
        val trimmed = rawJson.trim()
        if (!trimmed.startsWith("[")) return emptyList()
        val arr = JSONArray(trimmed)
        val list = ArrayList<XtreamStreamItem>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = when (contentType) {
                XtreamContentType.SERIES -> obj.optString("series_id").ifBlank { obj.optString("stream_id") }
                else -> obj.optString("stream_id").ifBlank { obj.optString("id") }
            }
            if (id.isBlank()) continue
            val name = obj.optString("name").ifBlank { obj.optString("title") }.trim()
            if (name.isBlank()) continue

            val icon = when (contentType) {
                XtreamContentType.SERIES -> obj.optString("cover").ifBlank { obj.optString("stream_icon") }
                else -> obj.optString("stream_icon")
            }.takeIf { it.startsWith("http", ignoreCase = true) }

            val catId = obj.optString("category_id", "")
            val ext = when (contentType) {
                XtreamContentType.LIVE -> if (useHlsForLive) "m3u8" else "ts"
                XtreamContentType.VOD -> obj.optString("container_extension", "mp4").ifBlank { "mp4" }
                XtreamContentType.SERIES -> "mp4"
            }

            val url = when (contentType) {
                XtreamContentType.LIVE -> "$baseUrl/live/$encUser/$encPass/$id.$ext"
                XtreamContentType.VOD -> "$baseUrl/movie/$encUser/$encPass/$id.$ext"
                XtreamContentType.SERIES -> ""
            }

            list.add(
                XtreamStreamItem(
                    id = id,
                    name = name,
                    streamIcon = icon,
                    categoryId = catId,
                    containerExtension = ext,
                    contentType = contentType,
                    streamUrl = url
                )
            )
        }
        return list
    }

    private fun httpGet(urlString: String): String {
        return NetworkHttpClient.fetchText(urlString, accept = "application/json,*/*")
    }
}
