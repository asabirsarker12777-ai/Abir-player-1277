package com.example.data.mediastore

import android.app.RecoverableSecurityException
import android.content.Context
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

sealed interface MediaDeleteOutcome {
    data class Deleted(val deletedUris: List<String>) : MediaDeleteOutcome
    data class NeedsUserConsent(
        val intentSender: IntentSender,
        val pendingUris: List<String>,
        val alreadyDeletedUris: List<String>
    ) : MediaDeleteOutcome
    data class Failed(val message: String) : MediaDeleteOutcome
}

object MediaDeleteHelper {

    suspend fun deleteMediaUris(
        context: Context,
        rawUris: List<String>
    ): MediaDeleteOutcome = withContext(Dispatchers.IO) {
        val uniqueUris = rawUris.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (uniqueUris.isEmpty()) {
            return@withContext MediaDeleteOutcome.Failed("No media selected to delete.")
        }

        val deletedDirectly = mutableListOf<String>()
        val mediaStoreUris = mutableListOf<Uri>()
        val safUris = mutableListOf<Uri>()

        uniqueUris.forEach { raw ->
            val parsed = runCatching { Uri.parse(raw) }.getOrNull() ?: return@forEach
            when {
                parsed.scheme.equals("file", ignoreCase = true) -> {
                    val path = parsed.path
                    if (!path.isNullOrBlank() && runCatching { File(path).delete() }.getOrDefault(false)) {
                        deletedDirectly += raw
                    }
                }
                parsed.authority == "${context.packageName}.fileprovider" -> {
                    // Delete app-scoped FileProvider target if present in filesDir / externalFilesDir
                    val deletedAppFile = deleteAppScopedFileProviderUri(context, parsed)
                    if (deletedAppFile) {
                        deletedDirectly += raw
                    }
                }
                parsed.scheme.equals("content", ignoreCase = true) &&
                    parsed.authority == MediaStore.AUTHORITY -> {
                    mediaStoreUris += parsed
                }
                parsed.scheme.equals("content", ignoreCase = true) &&
                    DocumentsContract.isDocumentUri(context, parsed) -> {
                    safUris += parsed
                }
                else -> {
                    mediaStoreUris += parsed
                }
            }
        }

        safUris.forEach { docUri ->
            val ok = runCatching {
                DocumentsContract.deleteDocument(context.contentResolver, docUri)
            }.getOrDefault(false)
            if (ok) {
                deletedDirectly += docUri.toString()
            }
        }

        if (mediaStoreUris.isEmpty()) {
            return@withContext if (deletedDirectly.isNotEmpty()) {
                MediaDeleteOutcome.Deleted(deletedDirectly)
            } else {
                MediaDeleteOutcome.Failed("Could not delete the selected file(s).")
            }
        }

        val remainingMediaStoreUris = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && MediaStore.canManageMedia(context)) {
            val remaining = mutableListOf<Uri>()
            for (target in mediaStoreUris) {
                val count = runCatching {
                    context.contentResolver.delete(target, null, null)
                }.getOrDefault(0)
                if (count > 0) {
                    deletedDirectly += target.toString()
                } else {
                    remaining += target
                }
            }
            if (remaining.isEmpty()) {
                return@withContext if (deletedDirectly.isNotEmpty()) {
                    MediaDeleteOutcome.Deleted(deletedDirectly)
                } else {
                    MediaDeleteOutcome.Failed("Could not delete the selected file(s).")
                }
            }
            remaining
        } else {
            mediaStoreUris
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val pendingIntent = runCatching {
                MediaStore.createDeleteRequest(context.contentResolver, remainingMediaStoreUris)
            }.getOrNull()
            if (pendingIntent != null) {
                return@withContext MediaDeleteOutcome.NeedsUserConsent(
                    intentSender = pendingIntent.intentSender,
                    pendingUris = remainingMediaStoreUris.map { it.toString() },
                    alreadyDeletedUris = deletedDirectly
                )
            }
        }

        // Android 10 (Q) or pre-Q fallback
        for (idx in remainingMediaStoreUris.indices) {
            val target = remainingMediaStoreUris[idx]
            try {
                val count = context.contentResolver.delete(target, null, null)
                if (count > 0) {
                    deletedDirectly += target.toString()
                }
            } catch (sec: SecurityException) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && sec is RecoverableSecurityException) {
                    val remaining = remainingMediaStoreUris.drop(idx).map { it.toString() }
                    return@withContext MediaDeleteOutcome.NeedsUserConsent(
                        intentSender = sec.userAction.actionIntent.intentSender,
                        pendingUris = remaining,
                        alreadyDeletedUris = deletedDirectly
                    )
                }
            } catch (_: Exception) {
                // Ignore individual failure and try remaining
            }
        }

        if (deletedDirectly.isNotEmpty()) {
            MediaDeleteOutcome.Deleted(deletedDirectly)
        } else {
            MediaDeleteOutcome.Failed("Permission required by Android to delete these file(s).")
        }
    }

    private fun deleteAppScopedFileProviderUri(context: Context, uri: Uri): Boolean {
        val segments = uri.pathSegments
        if (segments.isEmpty()) return false
        val relPath = segments.drop(1).joinToString("/")
        val roots = buildList {
            add(context.filesDir)
            context.getExternalFilesDir(null)?.let { add(it) }
            add(context.cacheDir)
        }
        for (root in roots) {
            val candidate = File(root, relPath)
            if (candidate.exists() && candidate.delete()) {
                return true
            }
        }
        return false
    }
}
