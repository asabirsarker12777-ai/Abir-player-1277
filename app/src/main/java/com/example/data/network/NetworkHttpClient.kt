package com.example.data.network

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import okhttp3.ConnectionSpec
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import java.net.URLDecoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class ResolvedStreamSource(
    val url: String,
    val userAgent: String,
    val headers: Map<String, String>,
    val hasExplicitUserAgent: Boolean = false
)

private class InMemoryCookieJar : CookieJar {
    private val store = ConcurrentHashMap<String, List<Cookie>>()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        if (cookies.isNotEmpty()) {
            store[url.host] = cookies
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val now = System.currentTimeMillis()
        return store[url.host].orEmpty().filter { it.expiresAt >= now }
    }
}

object NetworkHttpClient {

    const val DEFAULT_USER_AGENT =
        "ABIR-Player/1.0 (Linux; Android 14) AndroidXMedia3/1.11.1"

    const val BROWSER_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"

    val FALLBACK_USER_AGENTS = listOf(
        DEFAULT_USER_AGENT,
        BROWSER_USER_AGENT,
        "Lavf/60.16.100"
    )

    private val cookieJar = InMemoryCookieJar()

    val apiClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .cookieJar(cookieJar)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .connectionSpecs(
                listOf(
                    ConnectionSpec.MODERN_TLS,
                    ConnectionSpec.COMPATIBLE_TLS,
                    ConnectionSpec.CLEARTEXT
                )
            )
            .build()
    }

    val playerClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .cookieJar(cookieJar)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .connectionSpecs(
                listOf(
                    ConnectionSpec.MODERN_TLS,
                    ConnectionSpec.COMPATIBLE_TLS,
                    ConnectionSpec.CLEARTEXT
                )
            )
            .build()
    }

    val playerHttp1Client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .protocols(listOf(Protocol.HTTP_1_1))
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .cookieJar(cookieJar)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .connectionSpecs(
                listOf(
                    ConnectionSpec.MODERN_TLS,
                    ConnectionSpec.COMPATIBLE_TLS,
                    ConnectionSpec.CLEARTEXT
                )
            )
            .build()
    }

    fun fetchText(urlString: String, accept: String = "*/*"): String {
        val resolved = parseStreamUrlAndHeaders(urlString)
        val candidates = if (resolved.hasExplicitUserAgent) {
            listOf(resolved.userAgent)
        } else {
            FALLBACK_USER_AGENTS
        }
        var lastCode = 0
        for (ua in candidates) {
            val reqBuilder = Request.Builder()
                .url(resolved.url)
                .get()
                .header("User-Agent", ua)
                .header("Accept", accept)
            resolved.headers.forEach { (key, value) ->
                if (!key.equals("User-Agent", ignoreCase = true)) {
                    reqBuilder.header(key, value)
                }
            }
            apiClient.newCall(reqBuilder.build()).execute().use { response ->
                if (response.isSuccessful) {
                    return response.body?.string().orEmpty()
                }
                lastCode = response.code
                if (lastCode !in setOf(403, 406, 428, 429)) {
                    error("Server returned HTTP $lastCode")
                }
            }
        }
        error("Server returned HTTP $lastCode")
    }

    fun parseStreamUrlAndHeaders(
        rawUrl: String,
        fallbackUserAgent: String? = null,
        fallbackReferrer: String? = null
    ): ResolvedStreamSource {
        val trimmed = rawUrl.trim().replace("&amp;", "&")
        val pipeIndex = trimmed.indexOf('|')
        val cleanUrl = if (pipeIndex > 0) trimmed.substring(0, pipeIndex).trim() else trimmed
        val headers = linkedMapOf<String, String>()
        var explicitUa = false
        var userAgent = fallbackUserAgent?.takeIf { it.isNotBlank() }?.also { explicitUa = true }
            ?: DEFAULT_USER_AGENT
        if (!fallbackReferrer.isNullOrBlank()) {
            headers["Referer"] = fallbackReferrer.trim()
        }

        if (pipeIndex in 1 until trimmed.lastIndex) {
            val headerPart = trimmed.substring(pipeIndex + 1)
            headerPart.split('&').forEach { pair ->
                val eq = pair.indexOf('=')
                if (eq > 0) {
                    val rawKey = pair.substring(0, eq).trim()
                    val rawVal = runCatching {
                        URLDecoder.decode(pair.substring(eq + 1).trim(), "UTF-8")
                    }.getOrElse { pair.substring(eq + 1).trim() }
                    if (rawVal.isNotBlank()) {
                        when {
                            rawKey.equals("user-agent", ignoreCase = true) -> {
                                userAgent = rawVal
                                explicitUa = true
                            }
                            rawKey.equals("referer", ignoreCase = true) ||
                                rawKey.equals("referrer", ignoreCase = true) -> headers["Referer"] = rawVal
                            rawKey.equals("origin", ignoreCase = true) -> headers["Origin"] = rawVal
                            rawKey.equals("cookie", ignoreCase = true) -> headers["Cookie"] = rawVal
                            else -> headers[rawKey] = rawVal
                        }
                    }
                }
            }
        }
        return ResolvedStreamSource(
            url = cleanUrl,
            userAgent = userAgent,
            headers = headers,
            hasExplicitUserAgent = explicitUa
        )
    }

    @OptIn(UnstableApi::class)
    fun buildOkHttpDataSourceFactory(
        userAgent: String = DEFAULT_USER_AGENT,
        headers: Map<String, String> = emptyMap(),
        useHttp1Only: Boolean = false
    ): OkHttpDataSource.Factory {
        val client = if (useHttp1Only) playerHttp1Client else playerClient
        return OkHttpDataSource.Factory(client)
            .setUserAgent(userAgent)
            .apply {
                if (headers.isNotEmpty()) {
                    setDefaultRequestProperties(headers)
                }
            }
    }

    @OptIn(UnstableApi::class)
    fun buildMediaDataSourceFactory(
        context: Context,
        userAgent: String = DEFAULT_USER_AGENT,
        headers: Map<String, String> = emptyMap(),
        useHttp1Only: Boolean = false
    ): DefaultDataSource.Factory {
        return DefaultDataSource.Factory(
            context,
            buildOkHttpDataSourceFactory(
                userAgent = userAgent,
                headers = headers,
                useHttp1Only = useHttp1Only
            )
        )
    }
}
