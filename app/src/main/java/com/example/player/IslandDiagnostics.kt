package com.example.player

import android.app.ActivityManager
import android.app.Application
import android.app.ApplicationExitInfo
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

data class DiagnosticsSnapshot(
    val exitReasonsText: String = "",
    val lastCrashPreview: String = "",
    val lastCrashFull: String = "",
    val serviceLogPreview: String = "",
    val serviceLogFull: String = "",
    val mostRecentExitHint: String? = null
)

/**
 * Local-only diagnostics storage under filesDir/diagnostics/ to help diagnose
 * why the Dynamic Island accessibility service stops. No network calls or extra permissions.
 */
object IslandDiagnostics {
    private const val DIR_NAME = "diagnostics"
    private const val FILE_LAST_CRASH = "last_crash.txt"
    private const val FILE_EXIT_REASONS = "exit_reasons.txt"
    private const val FILE_ISLAND_LOG = "island_log.txt"

    private const val CRASH_DELIMITER = "=== CRASH ==="
    private const val MAX_CRASHES = 3
    private const val MAX_CRASH_STACK_LINES = 40
    private const val MAX_CRASH_PREVIEW_LINES = 12
    private const val MAX_CRASH_FILE_BYTES = 20 * 1024
    private const val MAX_LOG_LINES = 100
    private const val MAX_LOG_PREVIEW_LINES = 15
    private const val MAX_EXIT_REASONS = 5

    private val lock = Any()
    private val crashHandlerInstalled = AtomicBoolean(false)

    private fun diagnosticsDir(context: Context): File {
        val dir = File(context.filesDir, DIR_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    private fun formatTimestamp(timeMs: Long): String = runCatching {
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date(timeMs))
    }.getOrDefault(timeMs.toString())

    private fun readAppVersion(context: Context): String = runCatching {
        val pm = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, 0)
        }
        val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }
        "${info.versionName ?: "unknown"} ($versionCode)"
    }.getOrDefault("unknown")

    fun installCrashHandler(application: Application) {
        if (!crashHandlerInstalled.compareAndSet(false, true)) return
        val appContext = application.applicationContext
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                recordCrash(appContext, thread, throwable)
            }
            if (previousHandler != null) {
                previousHandler.uncaughtException(thread, throwable)
            }
        }
    }

    private fun recordCrash(context: Context, thread: Thread, throwable: Throwable) {
        val traceLines = buildList {
            add("${throwable.javaClass.name}: ${throwable.message ?: ""}".trimEnd())
            throwable.stackTrace.forEach { add("    at $it") }
            var cause = throwable.cause
            var depth = 0
            while (cause != null && depth < 3) {
                add("Caused by: ${cause.javaClass.name}: ${cause.message ?: ""}".trimEnd())
                cause.stackTrace.forEach { add("    at $it") }
                cause = cause.cause
                depth++
            }
        }.take(MAX_CRASH_STACK_LINES)

        val entry = buildString {
            appendLine(CRASH_DELIMITER)
            appendLine("Time: ${formatTimestamp(System.currentTimeMillis())}")
            appendLine("Thread: ${thread.name}")
            appendLine("Version: ${readAppVersion(context)}")
            appendLine("Stack:")
            traceLines.forEach { appendLine(it) }
        }.trimEnd()

        synchronized(lock) {
            runCatching {
                val file = File(diagnosticsDir(context), FILE_LAST_CRASH)
                val existingEntries = if (file.exists()) {
                    splitCrashEntries(file.readText(Charsets.UTF_8))
                } else {
                    emptyList()
                }
                val combined = (listOf(entry) + existingEntries)
                    .take(MAX_CRASHES)
                    .toMutableList()

                var content = combined.joinToString("\n\n") + "\n"
                while (combined.size > 1 && content.toByteArray(Charsets.UTF_8).size > MAX_CRASH_FILE_BYTES) {
                    combined.removeAt(combined.lastIndex)
                    content = combined.joinToString("\n\n") + "\n"
                }
                val bytes = content.toByteArray(Charsets.UTF_8)
                val finalContent = if (bytes.size > MAX_CRASH_FILE_BYTES) {
                    String(bytes, 0, MAX_CRASH_FILE_BYTES, Charsets.UTF_8)
                } else {
                    content
                }
                file.writeText(finalContent, Charsets.UTF_8)
            }
        }
    }

    private fun splitCrashEntries(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return raw.split(CRASH_DELIMITER)
            .mapNotNull { chunk ->
                val trimmed = chunk.trim()
                if (trimmed.isEmpty()) null else "$CRASH_DELIMITER\n$trimmed"
            }
    }

    fun recordProcessExitReasons(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        synchronized(lock) {
            runCatching {
                val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return
                val reasons = am.getHistoricalProcessExitReasons(context.packageName, 0, MAX_EXIT_REASONS)
                val content = if (reasons.isEmpty()) {
                    "No exit reasons recorded yet.\n"
                } else {
                    buildString {
                        reasons.forEachIndexed { index, info ->
                            val reasonName = exitReasonName(info.reason)
                            val desc = info.description?.takeIf { it.isNotBlank() } ?: "-"
                            append("${index + 1}. ")
                            append("time=${formatTimestamp(info.timestamp)}")
                            append(" | reason=$reasonName")
                            append(" | importance=${info.importance}")
                            append(" | status=${info.status}")
                            append(" | desc=$desc")
                            appendLine()
                        }
                    }
                }
                val file = File(diagnosticsDir(context), FILE_EXIT_REASONS)
                file.writeText(content, Charsets.UTF_8)
            }
        }
    }

    fun logIslandEvent(context: Context, source: String, event: String, detail: String? = null) {
        val cleanDetail = detail
            ?.replace('\n', ' ')
            ?.replace('\r', ' ')
            ?.trim()
            ?.take(220)
        val line = buildString {
            append("[${formatTimestamp(System.currentTimeMillis())}] ")
            append("[$source] ")
            append(event)
            if (!cleanDetail.isNullOrEmpty()) {
                append(": ")
                append(cleanDetail)
            }
        }
        synchronized(lock) {
            runCatching {
                val file = File(diagnosticsDir(context), FILE_ISLAND_LOG)
                val existingLines = if (file.exists()) {
                    file.readLines(Charsets.UTF_8)
                } else {
                    emptyList()
                }
                val updated = (existingLines + line).takeLast(MAX_LOG_LINES)
                file.writeText(updated.joinToString("\n") + "\n", Charsets.UTF_8)
            }
        }
    }

    fun readMostRecentExitReasonHuman(context: Context): String? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val fromApi = runCatching {
                val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                val latest = am?.getHistoricalProcessExitReasons(context.packageName, 0, 1)?.firstOrNull()
                if (latest != null) {
                    val reasonName = exitReasonName(latest.reason)
                    val desc = latest.description.orEmpty()
                    val timeStr = formatShortTime(latest.timestamp)
                    "${translateExitReasonHuman(reasonName, desc)} ($timeStr)"
                } else {
                    null
                }
            }.getOrNull()
            if (fromApi != null) return fromApi
        }

        return synchronized(lock) {
            runCatching {
                val file = File(diagnosticsDir(context), FILE_EXIT_REASONS)
                if (!file.exists()) return@runCatching null
                val firstLine = file.readLines(Charsets.UTF_8).firstOrNull { it.contains("reason=") }
                    ?: return@runCatching null
                val reasonName = Regex("reason=([A-Z0-9_]+)").find(firstLine)?.groupValues?.getOrNull(1)
                    ?: return@runCatching null
                val desc = Regex("desc=(.*)$").find(firstLine)?.groupValues?.getOrNull(1).orEmpty()
                val rawTime = Regex("time=([0-9\\-: .]+)").find(firstLine)?.groupValues?.getOrNull(1)?.trim()
                val timeDisplay = if (!rawTime.isNullOrBlank()) {
                    rawTime.substringAfter(' ').take(5).ifBlank { rawTime }
                } else {
                    ""
                }
                val translated = translateExitReasonHuman(reasonName, desc)
                if (timeDisplay.isNotBlank()) "$translated ($timeDisplay)" else translated
            }.getOrNull()
        }
    }

    private fun formatShortTime(timeMs: Long): String = runCatching {
        SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(Date(timeMs))
    }.getOrDefault(formatTimestamp(timeMs))

    private fun translateExitReasonHuman(reasonName: String, description: String): String {
        val descLower = description.lowercase(Locale.ROOT)
        return when {
            reasonName == "REASON_USER_REQUESTED" && descLower.contains("remove task") ->
                "আপনি Recents থেকে app সরিয়েছিলেন / You swiped the app away"
            reasonName == "REASON_OTHER" && (descLower.contains("empty") || descLower.contains("cachedclean")) ->
                "ফোন app-টা মেরে ফেলেছে (battery cleaner) / The phone's cleaner stopped the app"
            reasonName == "REASON_LOW_MEMORY" ->
                "মেমোরি কম ছিল / Low memory"
            reasonName == "REASON_CRASH" ->
                "app crash করেছে / App crashed"
            else -> "Last stop: $reasonName (${exitReasonPlainNote(reasonName)})"
        }
    }

    fun readMostRecentExitReasonHint(context: Context): String? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val fromApi = runCatching {
                val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                val latest = am?.getHistoricalProcessExitReasons(context.packageName, 0, 1)?.firstOrNull()
                if (latest != null) {
                    val name = exitReasonName(latest.reason)
                    val note = exitReasonPlainNote(name)
                    "Last stop: $name ($note)"
                } else {
                    null
                }
            }.getOrNull()
            if (fromApi != null) return fromApi
        }

        return synchronized(lock) {
            runCatching {
                val file = File(diagnosticsDir(context), FILE_EXIT_REASONS)
                if (!file.exists()) return@runCatching null
                val firstLine = file.readLines(Charsets.UTF_8).firstOrNull { it.contains("reason=") }
                    ?: return@runCatching null
                val reasonName = Regex("reason=([A-Z0-9_]+)").find(firstLine)?.groupValues?.getOrNull(1)
                    ?: return@runCatching null
                "Last stop: $reasonName (${exitReasonPlainNote(reasonName)})"
            }.getOrNull()
        }
    }

    fun readSnapshot(context: Context): DiagnosticsSnapshot = synchronized(lock) {
        val dir = diagnosticsDir(context)
        val exitFile = File(dir, FILE_EXIT_REASONS)
        val crashFile = File(dir, FILE_LAST_CRASH)
        val logFile = File(dir, FILE_ISLAND_LOG)

        val exitText = runCatching {
            if (exitFile.exists()) exitFile.readText(Charsets.UTF_8).trim() else ""
        }.getOrDefault("")

        val crashFull = runCatching {
            if (crashFile.exists()) crashFile.readText(Charsets.UTF_8).trim() else ""
        }.getOrDefault("")
        val latestCrash = splitCrashEntries(crashFull).firstOrNull().orEmpty()
        val crashPreview = if (latestCrash.isBlank()) {
            ""
        } else {
            latestCrash.lines().take(MAX_CRASH_PREVIEW_LINES).joinToString("\n")
        }

        val logLines = runCatching {
            if (logFile.exists()) logFile.readLines(Charsets.UTF_8).filter { it.isNotBlank() } else emptyList()
        }.getOrDefault(emptyList())
        val logFull = logLines.joinToString("\n")
        val logPreview = logLines.takeLast(MAX_LOG_PREVIEW_LINES).joinToString("\n")

        val hint = exitText.lines().firstOrNull { it.contains("reason=") }?.let { line ->
            val name = Regex("reason=([A-Z0-9_]+)").find(line)?.groupValues?.getOrNull(1)
            if (name != null) "Last stop: $name (${exitReasonPlainNote(name)})" else null
        }

        DiagnosticsSnapshot(
            exitReasonsText = exitText,
            lastCrashPreview = crashPreview,
            lastCrashFull = crashFull,
            serviceLogPreview = logPreview,
            serviceLogFull = logFull,
            mostRecentExitHint = hint
        )
    }

    fun formatFullReport(context: Context, snapshot: DiagnosticsSnapshot): String = buildString {
        appendLine("ABIR PLAYER — Dynamic Island Diagnostics")
        appendLine("App version: ${readAppVersion(context)}")
        appendLine("Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
        appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
        appendLine()
        appendLine("--- Process Exit Reasons (last 5) ---")
        appendLine(snapshot.exitReasonsText.ifBlank { "None recorded." })
        appendLine()
        appendLine("--- Last Crashes (up to 3) ---")
        appendLine(snapshot.lastCrashFull.ifBlank { "No crashes recorded." })
        appendLine()
        appendLine("--- Service Lifecycle Log (last 100 lines) ---")
        appendLine(snapshot.serviceLogFull.ifBlank { "No log entries recorded." })
    }.trimEnd()

    fun clearAll(context: Context) {
        synchronized(lock) {
            runCatching {
                val dir = diagnosticsDir(context)
                File(dir, FILE_LAST_CRASH).delete()
                File(dir, FILE_EXIT_REASONS).delete()
                File(dir, FILE_ISLAND_LOG).delete()
            }
        }
    }

    private fun exitReasonName(reason: Int): String = when (reason) {
        ApplicationExitInfo.REASON_UNKNOWN -> "REASON_UNKNOWN"
        ApplicationExitInfo.REASON_EXIT_SELF -> "REASON_EXIT_SELF"
        ApplicationExitInfo.REASON_SIGNALED -> "REASON_SIGNALED"
        ApplicationExitInfo.REASON_LOW_MEMORY -> "REASON_LOW_MEMORY"
        ApplicationExitInfo.REASON_CRASH -> "REASON_CRASH"
        ApplicationExitInfo.REASON_CRASH_NATIVE -> "REASON_CRASH_NATIVE"
        ApplicationExitInfo.REASON_ANR -> "REASON_ANR"
        ApplicationExitInfo.REASON_INITIALIZATION_FAILURE -> "REASON_INITIALIZATION_FAILURE"
        ApplicationExitInfo.REASON_PERMISSION_CHANGE -> "REASON_PERMISSION_CHANGE"
        ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "REASON_EXCESSIVE_RESOURCE_USAGE"
        ApplicationExitInfo.REASON_USER_REQUESTED -> "REASON_USER_REQUESTED"
        ApplicationExitInfo.REASON_USER_STOPPED -> "REASON_USER_STOPPED"
        ApplicationExitInfo.REASON_DEPENDENCY_DIED -> "REASON_DEPENDENCY_DIED"
        ApplicationExitInfo.REASON_OTHER -> "REASON_OTHER"
        ApplicationExitInfo.REASON_FREEZER -> "REASON_FREEZER"
        ApplicationExitInfo.REASON_PACKAGE_STATE_CHANGE -> "REASON_PACKAGE_STATE_CHANGE"
        ApplicationExitInfo.REASON_PACKAGE_UPDATED -> "REASON_PACKAGE_UPDATED"
        else -> "REASON_$reason"
    }

    private fun exitReasonPlainNote(reasonName: String): String = when (reasonName) {
        "REASON_CRASH" -> "app crashed"
        "REASON_CRASH_NATIVE" -> "native crash"
        "REASON_ANR" -> "app stopped responding"
        "REASON_LOW_MEMORY" -> "low memory kill"
        "REASON_USER_REQUESTED" -> "closed by user"
        "REASON_USER_STOPPED" -> "force stopped by user"
        "REASON_SIGNALED" -> "killed by signal"
        "REASON_EXCESSIVE_RESOURCE_USAGE" -> "battery/CPU limit"
        "REASON_FREEZER" -> "frozen by system"
        "REASON_OTHER" -> "system killed the app"
        "REASON_EXIT_SELF" -> "app exited itself"
        "REASON_DEPENDENCY_DIED" -> "dependency process died"
        "REASON_PERMISSION_CHANGE" -> "permission changed"
        "REASON_PACKAGE_UPDATED" -> "app updated"
        "REASON_PACKAGE_STATE_CHANGE" -> "app state changed"
        "REASON_INITIALIZATION_FAILURE" -> "failed to start"
        else -> "stopped by system"
    }
}
