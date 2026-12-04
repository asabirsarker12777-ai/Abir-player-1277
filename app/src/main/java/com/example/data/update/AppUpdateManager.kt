package com.example.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.data.network.NetworkHttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val changelog: String = "",
    val sizeBytes: Long = 0L,
    val sha256: String? = null,
    val releaseTitle: String? = null
)

sealed interface AppUpdateUiState {
    data object Idle : AppUpdateUiState
    data object Checking : AppUpdateUiState
    data class UpToDate(
        val currentVersionName: String,
        val currentVersionCode: Int
    ) : AppUpdateUiState

    data class UpdateAvailable(
        val info: AppUpdateInfo,
        val currentVersionName: String,
        val currentVersionCode: Int
    ) : AppUpdateUiState

    data class Downloading(
        val info: AppUpdateInfo,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val progressFraction: Float?
    ) : AppUpdateUiState

    data class ReadyToInstall(
        val info: AppUpdateInfo,
        val apkFilePath: String,
        val needsInstallPermission: Boolean
    ) : AppUpdateUiState

    data class Error(val message: String) : AppUpdateUiState
}

sealed interface UpdateCheckOutcome {
    data class UpdateFound(val info: AppUpdateInfo) : UpdateCheckOutcome
    data class AlreadyLatest(val currentVersionName: String, val currentVersionCode: Int) : UpdateCheckOutcome
}

object AppUpdateManager {

    const val DEFAULT_UPDATE_SOURCE_URL = "https://github.com/asabirsarker12777-ai/Abir-player-1277"

    suspend fun checkForUpdate(
        rawManifestUrl: String,
        currentVersionCode: Int = BuildConfig.VERSION_CODE,
        currentVersionName: String = BuildConfig.VERSION_NAME
    ): Result<UpdateCheckOutcome> = withContext(Dispatchers.IO) {
        runCatching {
            val normalizedUrl = normalizeUpdateUrl(rawManifestUrl)
                ?: error("Enter a valid https:// update JSON or GitHub repository URL.")

            val reqBuilder = Request.Builder()
                .url(normalizedUrl)
                .header("User-Agent", "ABIR-Player/${currentVersionName}")
            if (normalizedUrl.contains("api.github.com", ignoreCase = true)) {
                reqBuilder.header("Accept", "application/vnd.github+json")
            }

            NetworkHttpClient.apiClient.newCall(reqBuilder.build()).execute().use { response ->
                if (!response.isSuccessful) {
                    val hint = if (response.code == 404 && normalizedUrl.contains("api.github.com")) {
                        "No published GitHub Release found yet (HTTP 404)."
                    } else {
                        "Update server returned HTTP ${response.code}"
                    }
                    error(hint)
                }
                val body = response.body?.string()?.trim().orEmpty()
                if (body.isEmpty()) error("Empty update response")

                val info = parseUpdateManifest(body, normalizedUrl).getOrThrow()
                val newer = isRemoteVersionNewer(
                    remoteCode = info.versionCode,
                    remoteName = info.versionName,
                    currentCode = currentVersionCode,
                    currentName = currentVersionName
                )
                if (newer) {
                    UpdateCheckOutcome.UpdateFound(info)
                } else {
                    UpdateCheckOutcome.AlreadyLatest(currentVersionName, currentVersionCode)
                }
            }
        }
    }

    suspend fun downloadApk(
        context: Context,
        info: AppUpdateInfo,
        onProgress: (downloadedBytes: Long, totalBytes: Long, fraction: Float?) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val apkUrl = info.apkUrl.trim()
            if (!apkUrl.startsWith("http://", ignoreCase = true) &&
                !apkUrl.startsWith("https://", ignoreCase = true)
            ) {
                error("Invalid APK download URL.")
            }

            val updatesDir = File(context.filesDir, "updates").apply { mkdirs() }
            val tempFile = File(updatesDir, "abir-player-update.apk.tmp")
            val finalFile = File(updatesDir, "abir-player-update.apk")
            if (tempFile.exists()) tempFile.delete()

            val request = Request.Builder()
                .url(apkUrl)
                .header("User-Agent", "ABIR-Player/${BuildConfig.VERSION_NAME}")
                .build()

            NetworkHttpClient.apiClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("APK download failed (HTTP ${response.code})")
                }
                val body = response.body ?: error("Empty APK download body")
                val totalBytes = body.contentLength().takeIf { it > 0L } ?: info.sizeBytes
                var downloaded = 0L
                val buffer = ByteArray(16 * 1024)

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val fraction = if (totalBytes > 0L) {
                                (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                            } else {
                                null
                            }
                            onProgress(downloaded, totalBytes, fraction)
                        }
                        output.flush()
                    }
                }
            }

            if (!isLikelyApkArchive(tempFile)) {
                tempFile.delete()
                error("Downloaded file is not a valid APK package.")
            }

            val expectedSha = info.sha256?.trim()?.takeIf { it.isNotEmpty() }
            if (expectedSha != null && !verifySha256(tempFile, expectedSha)) {
                tempFile.delete()
                error("APK integrity verification (SHA-256) failed.")
            }

            if (finalFile.exists()) finalFile.delete()
            if (!tempFile.renameTo(finalFile)) {
                tempFile.copyTo(finalFile, overwrite = true)
                tempFile.delete()
            }
            finalFile
        }
    }

    fun canInstallPackages(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()
    }

    fun buildUnknownSourcesIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildInstallApkIntent(context: Context, apkFile: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${BuildConfig.APPLICATION_ID}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private fun isLikelyApkArchive(file: File): Boolean {
        if (!file.exists() || file.length() < 1024L) return false
        return runCatching {
            file.inputStream().use { input ->
                val header = ByteArray(2)
                input.read(header) == 2 && header[0] == 'P'.code.toByte() && header[1] == 'K'.code.toByte()
            }
        }.getOrDefault(false)
    }

    fun normalizeUpdateUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null

        val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else if (trimmed.startsWith("github.com/", ignoreCase = true)) {
            "https://$trimmed"
        } else {
            return null
        }

        val parsed = runCatching { java.net.URI(withScheme) }.getOrNull() ?: return null
        val host = parsed.host?.lowercase(Locale.ROOT) ?: return null
        val scheme = parsed.scheme?.lowercase(Locale.ROOT)
        if (scheme != "http" && scheme != "https") return null

        if (host == "github.com" || host == "www.github.com") {
            val segments = parsed.path.orEmpty()
                .split('/')
                .filter { it.isNotBlank() }
            val isDirectFileOrReleaseDownload =
                segments.contains("download") ||
                    withScheme.endsWith(".json", ignoreCase = true) ||
                    withScheme.contains("/raw/", ignoreCase = true)
            if (!isDirectFileOrReleaseDownload && segments.size >= 2) {
                val owner = segments[0]
                val repo = segments[1].removeSuffix(".git")
                val tail = segments.drop(2)
                if (tail.isEmpty() ||
                    tail[0] == "releases" ||
                    tail[0] == "commits" ||
                    tail[0] == "tree" ||
                    tail[0] == "blob"
                ) {
                    return "https://api.github.com/repos/$owner/$repo/releases/latest"
                }
            }
        }
        return withScheme
    }

    private fun JsonObject.str(key: String): String =
        (this[key] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()

    private fun JsonObject.intVal(key: String): Int? =
        (this[key] as? JsonPrimitive)?.intOrNull

    private fun JsonObject.longVal(key: String): Long? =
        (this[key] as? JsonPrimitive)?.longOrNull

    private val jsonParser = Json { ignoreUnknownKeys = true }

    fun parseUpdateManifest(rawJson: String, sourceUrlHint: String = ""): Result<AppUpdateInfo> = runCatching {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) error("Empty JSON manifest")
        val element = jsonParser.parseToJsonElement(trimmed)
        val json: JsonObject = when (element) {
            is JsonArray -> {
                if (element.isEmpty()) error("No releases found")
                element[0].jsonObject
            }
            is JsonObject -> element
            else -> error("Invalid JSON manifest root")
        }

        // Format 1: GitHub Releases API JSON (tag_name + assets[])
        if (json.containsKey("tag_name") ||
            (json.containsKey("assets") && !json.containsKey("apkUrl") && !json.containsKey("downloadUrl"))
        ) {
            val tagName = json.str("tag_name")
            val releaseName = json.str("name").takeIf { it.isNotEmpty() }
            val rawVersion = tagName.ifEmpty { releaseName.orEmpty() }.trim()
            val cleanVersionName = rawVersion.removePrefix("v").removePrefix("V").trim()
            val bodyNotes = json.str("body")

            val parsedBodyCode = Regex("""versionCode\s*[:=]\s*(\d+)""", RegexOption.IGNORE_CASE)
                .find(bodyNotes)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0

            val assets = json["assets"] as? JsonArray ?: JsonArray(emptyList())
            var chosenUrl = ""
            var chosenSize = 0L
            var chosenScore = -1
            for (item in assets) {
                val asset = item as? JsonObject ?: continue
                val assetName = asset.str("name")
                val downloadUrl = asset.str("browser_download_url")
                if (assetName.endsWith(".apk", ignoreCase = true) &&
                    (downloadUrl.startsWith("http://", ignoreCase = true) ||
                        downloadUrl.startsWith("https://", ignoreCase = true))
                ) {
                    val lower = assetName.lowercase(Locale.ROOT)
                    val score = when {
                        lower.contains("release") -> 3
                        lower.contains("universal") || lower.contains("arm64") -> 2
                        else -> 1
                    }
                    if (score > chosenScore) {
                        chosenScore = score
                        chosenUrl = downloadUrl
                        chosenSize = asset.longVal("size") ?: 0L
                    }
                }
            }
            if (chosenUrl.isEmpty()) {
                error("No .apk asset attached to release ($tagName)")
            }

            return@runCatching AppUpdateInfo(
                versionCode = parsedBodyCode,
                versionName = cleanVersionName.ifEmpty { "Update" },
                apkUrl = chosenUrl,
                changelog = bodyNotes,
                sizeBytes = chosenSize,
                sha256 = null,
                releaseTitle = releaseName
            )
        }

        // Format 2: Custom version.json manifest
        val versionCode = json.intVal("versionCode") ?: json.intVal("buildNumber") ?: 0
        val versionName = listOf("versionName", "version", "latestVersion", "tag")
            .firstNotNullOfOrNull { key -> json.str(key).takeIf { it.isNotEmpty() } }
            ?.removePrefix("v")
            ?.removePrefix("V")
            ?: if (versionCode > 0) "$versionCode" else ""

        val apkUrl = listOf("apkUrl", "downloadUrl", "apk_url", "url")
            .firstNotNullOfOrNull { key -> json.str(key).takeIf { it.isNotEmpty() } }
            ?: error("Update JSON is missing 'apkUrl'")

        if (!apkUrl.startsWith("http://", ignoreCase = true) &&
            !apkUrl.startsWith("https://", ignoreCase = true)
        ) {
            error("Update JSON 'apkUrl' must start with http:// or https://")
        }

        if (versionCode <= 0 && versionName.isEmpty()) {
            error("Update JSON must include 'versionCode' or 'versionName'")
        }

        val changelog = listOf("changelog", "releaseNotes", "notes", "body", "description")
            .firstNotNullOfOrNull { key -> json.str(key).takeIf { it.isNotEmpty() } }
            .orEmpty()
        val sizeBytes = (json.longVal("sizeBytes") ?: json.longVal("size") ?: 0L).coerceAtLeast(0L)
        val sha256 = json.str("sha256").takeIf { it.length == 64 }
        val releaseTitle = json.str("title").takeIf { it.isNotEmpty() }

        AppUpdateInfo(
            versionCode = versionCode,
            versionName = versionName.ifEmpty { "v$versionCode" },
            apkUrl = apkUrl,
            changelog = changelog,
            sizeBytes = sizeBytes,
            sha256 = sha256,
            releaseTitle = releaseTitle
        )
    }

    fun isRemoteVersionNewer(
        remoteCode: Int,
        remoteName: String,
        currentCode: Int,
        currentName: String
    ): Boolean {
        if (remoteCode > 0 && currentCode > 0) {
            if (remoteCode > currentCode) return true
            if (remoteCode < currentCode) return false
        }
        return compareSemver(remoteName, currentName) > 0
    }

    fun compareSemver(remote: String, current: String): Int {
        val rParts = extractVersionParts(remote)
        val cParts = extractVersionParts(current)
        if (rParts.isEmpty() && cParts.isEmpty()) return 0
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r != c) return r.compareTo(c)
        }
        return 0
    }

    private fun extractVersionParts(raw: String): List<Int> {
        val clean = raw.trim().removePrefix("v").removePrefix("V")
        return Regex("""\d+""").findAll(clean)
            .mapNotNull { it.value.toIntOrNull() }
            .toList()
    }

    fun verifySha256(file: File, expectedHex: String): Boolean {
        if (!file.exists()) return false
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(8192)
        file.inputStream().use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        val actual = digest.digest().joinToString("") { "%02x".format(it) }
        return actual.equals(expectedHex.trim(), ignoreCase = true)
    }

    fun formatByteSize(bytes: Long): String {
        if (bytes <= 0L) return ""
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) {
            String.format(Locale.US, "%.1f MB", mb)
        } else {
            val kb = bytes / 1024.0
            String.format(Locale.US, "%.0f KB", kb)
        }
    }

    val SAMPLE_VERSION_JSON: String = """
        {
          "versionCode": 4,
          "versionName": "1.2.0",
          "apkUrl": "https://github.com/asabirsarker12777-ai/Abir-player-1277/releases/download/v1.2.0/app-debug.apk",
          "changelog": "- Faster IPTV auto-sync\n- Bug fixes"
        }
    """.trimIndent()
}
