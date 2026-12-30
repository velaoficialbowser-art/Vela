package com.example.data

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.webkit.CookieManager
import android.webkit.MimeTypeMap
import android.webkit.URLUtil
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.example.ui.i18n.VelaLang
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

sealed class DownloadOpenResult {
    data object Opened : DownloadOpenResult()
    data object NeedsInstallPermission : DownloadOpenResult()
    data object Failed : DownloadOpenResult()
}

/**
 * Real Android DownloadManager wrapper saving files into public Downloads/Vela storage,
 * with FileProvider fallback and system APK installer handoff.
 */
class DownloadTracker(private val context: Context) {

    private val downloadManager: DownloadManager =
        context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager

    private val prefs = context.getSharedPreferences("vela_download_ids", Context.MODE_PRIVATE)

    fun enqueueDownload(
        url: String,
        userAgent: String?,
        contentDisposition: String?,
        mimeType: String?
    ): Long? {
        return try {
            val guessedName = URLUtil.guessFileName(url, contentDisposition, mimeType)
            val safeName = sanitizeFileName(guessedName)
            val resolvedMime = resolveMimeType(safeName, mimeType)

            // Ensure target folder exists on legacy APIs where DownloadManager doesn't auto-create it
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                runCatching {
                    val dir = File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                        VELA_FOLDER
                    )
                    if (!dir.exists()) dir.mkdirs()
                }
            }

            val request = DownloadManager.Request(url.toUri()).apply {
                setTitle(safeName)
                setDescription(VelaLang.tr("Baixando pelo Vela", "Downloading with Vela"))
                if (!resolvedMime.isNullOrBlank()) {
                    setMimeType(resolvedMime)
                }
                if (!userAgent.isNullOrBlank()) {
                    addRequestHeader("User-Agent", userAgent)
                }
                val cookies = runCatching { CookieManager.getInstance().getCookie(url) }.getOrNull()
                if (!cookies.isNullOrBlank()) {
                    addRequestHeader("Cookie", cookies)
                }
                setAllowedOverMetered(true)
                setAllowedOverRoaming(true)
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                @Suppress("DEPRECATION")
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                    allowScanningByMediaScanner()
                }
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "$VELA_FOLDER/$safeName")
            }

            val id = downloadManager.enqueue(request)
            val ids = getTrackedIds().toMutableSet()
            ids.add(id.toString())
            prefs.edit().putStringSet(KEY_IDS, ids).apply()
            id
        } catch (_: Exception) {
            null
        }
    }

    suspend fun queryDownloads(): List<DownloadItem> = withContext(Dispatchers.IO) {
        val ids = getTrackedIds().mapNotNull { it.toLongOrNull() }.toLongArray()
        if (ids.isEmpty()) return@withContext emptyList()
        val query = DownloadManager.Query().setFilterById(*ids)
        val result = mutableListOf<DownloadItem>()
        try {
            downloadManager.query(query)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DownloadManager.COLUMN_ID)
                val titleIdx = cursor.getColumnIndex(DownloadManager.COLUMN_TITLE)
                val localUriIdx = cursor.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)
                val mimeIdx = cursor.getColumnIndex(DownloadManager.COLUMN_MEDIA_TYPE)
                val downIdx = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                val totalIdx = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                val statusIdx = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                val modIdx = cursor.getColumnIndex(DownloadManager.COLUMN_LAST_MODIFIED_TIMESTAMP)

                while (cursor.moveToNext()) {
                    val id = if (idIdx >= 0) cursor.getLong(idIdx) else continue
                    val fallbackName = VelaLang.tr("Arquivo", "File")
                    val title = if (titleIdx >= 0) cursor.getString(titleIdx) ?: fallbackName else fallbackName
                    val localUri = if (localUriIdx >= 0) cursor.getString(localUriIdx) else null
                    val rawMime = if (mimeIdx >= 0) cursor.getString(mimeIdx) else null
                    val fileName = localUri?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: title
                    val mime = resolveMimeType(fileName, rawMime)
                    val bytesDown = if (downIdx >= 0) cursor.getLong(downIdx).coerceAtLeast(0L) else 0L
                    val total = if (totalIdx >= 0) cursor.getLong(totalIdx) else -1L
                    val statusInt = if (statusIdx >= 0) cursor.getInt(statusIdx) else DownloadManager.STATUS_PENDING
                    val mod = if (modIdx >= 0) cursor.getLong(modIdx) else System.currentTimeMillis()
                    val status = when (statusInt) {
                        DownloadManager.STATUS_RUNNING -> DownloadStatus.RUNNING
                        DownloadManager.STATUS_PAUSED -> DownloadStatus.PAUSED
                        DownloadManager.STATUS_SUCCESSFUL -> DownloadStatus.SUCCESSFUL
                        DownloadManager.STATUS_FAILED -> DownloadStatus.FAILED
                        else -> DownloadStatus.PENDING
                    }
                    result.add(
                        DownloadItem(
                            id = id,
                            title = title,
                            fileName = Uri.decode(fileName),
                            mimeType = mime,
                            bytesDownloaded = bytesDown,
                            totalBytes = total,
                            status = status,
                            localUri = localUri,
                            lastModifiedMs = mod,
                            isPausedOrWaiting = status == DownloadStatus.PAUSED || status == DownloadStatus.PENDING
                        )
                    )
                }
            }
        } catch (_: Exception) {
            return@withContext emptyList()
        }
        result.sortedByDescending { it.lastModifiedMs }
    }

    fun isTrackedId(id: Long): Boolean = id.toString() in getTrackedIds()

    fun getFileNameForId(id: Long): String? {
        return try {
            downloadManager.query(DownloadManager.Query().setFilterById(id))?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(DownloadManager.COLUMN_TITLE)
                    if (idx >= 0) c.getString(idx) else null
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun removeDownload(id: Long) {
        try {
            downloadManager.remove(id)
        } catch (_: Exception) {
        }
        val ids = getTrackedIds().toMutableSet()
        ids.remove(id.toString())
        prefs.edit().putStringSet(KEY_IDS, ids).apply()
    }

    fun openDownload(item: DownloadItem): DownloadOpenResult {
        val isApk = isApkDownload(item)
        if (isApk && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canInstall = runCatching { context.packageManager.canRequestPackageInstalls() }
                .getOrDefault(true)
            if (!canInstall) {
                return DownloadOpenResult.NeedsInstallPermission
            }
        }

        val uri = resolveShareableUri(item) ?: return DownloadOpenResult.Failed
        val mime = if (isApk) APK_MIME_TYPE else (resolveMimeType(item.fileName, item.mimeType) ?: "*/*")

        return try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            DownloadOpenResult.Opened
        } catch (_: Exception) {
            if (isApk) DownloadOpenResult.Failed else {
                // Retry with generic wildcard MIME type if exact type has no handler
                try {
                    val fallback = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, "*/*")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(fallback)
                    DownloadOpenResult.Opened
                } catch (_: Exception) {
                    DownloadOpenResult.Failed
                }
            }
        }
    }

    fun openDownloadsFolder(): Boolean {
        return try {
            val intent = Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun isApkDownload(item: DownloadItem): Boolean =
        item.fileName.endsWith(".apk", ignoreCase = true) ||
            item.title.endsWith(".apk", ignoreCase = true) ||
            item.mimeType.equals(APK_MIME_TYPE, ignoreCase = true)

    private fun resolveShareableUri(item: DownloadItem): Uri? {
        // 1. Official content:// URI from DownloadManager
        val dmUri = runCatching { downloadManager.getUriForDownloadedFile(item.id) }.getOrNull()
        if (dmUri != null && dmUri.scheme == "content") return dmUri

        // 2. Convert file:// URI safely via FileProvider
        val rawFilePath = item.localUri?.let { Uri.parse(it) }?.takeIf { it.scheme == "file" }?.path
        if (!rawFilePath.isNullOrBlank()) {
            val file = File(rawFilePath)
            if (file.exists()) {
                val fpUri = runCatching {
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                }.getOrNull()
                if (fpUri != null) return fpUri
            }
        }

        // 3. Direct lookup inside public Downloads/Vela folder
        val publicFile = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "$VELA_FOLDER/${item.fileName}"
        )
        if (publicFile.exists()) {
            return runCatching {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", publicFile)
            }.getOrNull()
        }

        return dmUri
    }

    private fun resolveMimeType(fileName: String, serverMime: String?): String? {
        if (fileName.endsWith(".apk", ignoreCase = true)) return APK_MIME_TYPE
        val ext = fileName.substringAfterLast('.', "").lowercase()
        if (ext.isNotEmpty()) {
            val guessed = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            if (!guessed.isNullOrBlank() && (serverMime.isNullOrBlank() || serverMime == "application/octet-stream")) {
                return guessed
            }
        }
        return serverMime?.takeIf { it.isNotBlank() }
    }

    private fun sanitizeFileName(raw: String): String {
        val cleaned = raw
            .replace('/', '_')
            .replace('\\', '_')
            .replace(Regex("[:*?\"<>|]"), "_")
            .trim()
        return cleaned.ifBlank { "download_${System.currentTimeMillis()}" }
    }

    fun getAvailableStorageBytes(): Long {
        return try {
            val stat = StatFs(Environment.getExternalStorageDirectory().path)
            stat.availableBlocksLong * stat.blockSizeLong
        } catch (_: Exception) {
            0L
        }
    }

    private fun getTrackedIds(): Set<String> =
        prefs.getStringSet(KEY_IDS, emptySet()) ?: emptySet()

    companion object {
        private const val KEY_IDS = "tracked_download_ids"
        private const val VELA_FOLDER = "Vela"
        const val APK_MIME_TYPE = "application/vnd.android.package-archive"
    }
}
