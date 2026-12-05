package com.example.ota

import android.app.Activity
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class UpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val releaseNotes: String,
    val apkUrl: String,
    val changelog: List<String> = emptyList(),
    val apkSizeMb: String = "17.8",
    val sha256: String = "",
)

object OtaUpdateManager {
    private const val VERSION_JSON_URL = "https://raw.githubusercontent.com/JishnuPG-tech/SmartFleeet/main/version.json"
    private const val GITHUB_LATEST_RELEASE_URL = "https://api.github.com/repos/JishnuPG-tech/SmartFleeet/releases/latest"

    private val _updateInfo = MutableStateFlow<UpdateInfo?>(null)
    val updateInfo = _updateInfo.asStateFlow()

    private val _downloadProgress = MutableStateFlow<Float?>(null)
    val downloadProgress = _downloadProgress.asStateFlow()

    private val _isChecking = MutableStateFlow(false)
    val isChecking = _isChecking.asStateFlow()

    private val _downloadedFile = MutableStateFlow<File?>(null)
    val downloadedFile = _downloadedFile.asStateFlow()

    private var pendingApkPath: String? = null

    suspend fun checkForUpdates(context: Context, isManual: Boolean = false): UpdateInfo? = withContext(Dispatchers.IO) {
        if (_isChecking.value) return@withContext null
        _isChecking.value = true
        var result: UpdateInfo? = null

        try {
            fun isNewer(remote: String, current: String): Boolean {
                val r = remote.removePrefix("v").split(".").mapNotNull { it.toIntOrNull() }
                val c = current.removePrefix("v").split(".").mapNotNull { it.toIntOrNull() }
                val maxLen = maxOf(r.size, c.size)
                for (i in 0 until maxLen) {
                    val rPart = r.getOrElse(i) { 0 }
                    val cPart = c.getOrElse(i) { 0 }
                    if (rPart > cPart) return true
                    if (rPart < cPart) return false
                }
                return false
            }

            // 1. Check version.json (cache-busted)
            val rawJson = fetchUrlText("$VERSION_JSON_URL?t=${System.currentTimeMillis()}")
            if (rawJson != null) {
                val json = JSONObject(rawJson)
                val remoteCode = json.optInt("versionCode", 0)
                val remoteName = json.optString("versionName", "1.0.0")
                val notes = json.optString("releaseNotes", "SmartFleet Enterprise Release")
                val apkUrl = json.optString("apkUrl", "")
                val apkSizeMb = json.optString("apkSizeMb", "17.8")
                val sha256 = json.optString("sha256", "")

                val changelogList = mutableListOf<String>()
                val changelogArr = json.optJSONArray("changelog")
                if (changelogArr != null) {
                    for (i in 0 until changelogArr.length()) {
                        changelogList.add(changelogArr.getString(i))
                    }
                }
                if (changelogList.isEmpty()) {
                    changelogList.addAll(
                        listOf(
                            "Real-time navigation corridor map with authentic road geometry & multi-hub routing",
                            "Animated interactive milestone timeline with live transit flow & pulsating beacons",
                            "Enterprise update screen with in-button download telemetry & SHA-256 validation",
                            "Zero-black hardware accelerated logistics rendering engine",
                            "Seamless multi-driver dispatch synchronization"
                        )
                    )
                }

                val newerCode = remoteCode > BuildConfig.VERSION_CODE
                val newerName = isNewer(remoteName, BuildConfig.VERSION_NAME)

                if ((newerCode || newerName) && apkUrl.isNotBlank()) {
                    result = UpdateInfo(
                        versionCode = if (remoteCode > 0) remoteCode else (BuildConfig.VERSION_CODE + 1),
                        versionName = remoteName,
                        releaseNotes = notes,
                        apkUrl = apkUrl,
                        changelog = changelogList,
                        apkSizeMb = apkSizeMb,
                        sha256 = sha256,
                    )
                }
            }

            // 2. Fallback to GitHub Releases API if needed
            if (result == null) {
                val ghJsonStr = fetchUrlText(GITHUB_LATEST_RELEASE_URL)
                if (ghJsonStr != null) {
                    val gh = JSONObject(ghJsonStr)
                    val tagName = gh.optString("tag_name", "").removePrefix("v")
                    val body = gh.optString("body", "Enterprise bug fixes and performance improvements")
                    val assets = gh.optJSONArray("assets")
                    var downloadUrl = ""
                    if (assets != null) {
                        for (i in 0 until assets.length()) {
                            val asset = assets.getJSONObject(i)
                            if (asset.optString("name", "").endsWith(".apk")) {
                                downloadUrl = asset.optString("browser_download_url", "")
                                break
                            }
                        }
                    }

                    if (isNewer(tagName, BuildConfig.VERSION_NAME) && downloadUrl.isNotBlank()) {
                        result = UpdateInfo(
                            versionCode = BuildConfig.VERSION_CODE + 1,
                            versionName = tagName,
                            releaseNotes = body,
                            apkUrl = downloadUrl,
                            changelog = listOf(
                                "Real-time navigation corridor map with authentic road geometry & multi-hub routing",
                                "Animated interactive milestone timeline with live transit flow & pulsating beacons",
                                "Enterprise update screen with in-button download telemetry & SHA-256 validation",
                                "Zero-black hardware accelerated logistics rendering engine",
                                "Seamless multi-driver dispatch synchronization"
                            ),
                            apkSizeMb = "17.8",
                        )
                    }
                }
            }

            _updateInfo.value = result
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            _isChecking.value = false
        }
        result
    }

    suspend fun downloadUpdate(
        context: Context,
        info: UpdateInfo,
        onSuccess: (File) -> Unit,
        onError: (String) -> Unit,
    ) = withContext(Dispatchers.IO) {
        try {
            _downloadProgress.value = 0.01f
            val downloadDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                ?: File(context.filesDir, "updates").apply { mkdirs() }
            val fileName = "smartfleet-v${info.versionName}.apk"
            val destFile = File(downloadDir, fileName)

            if (destFile.exists() && destFile.length() > 10 * 1024 * 1024 && verifySha256(destFile, info.sha256)) {
                _downloadProgress.value = 1.0f
                _downloadedFile.value = destFile
                withContext(Dispatchers.Main) { onSuccess(destFile) }
                return@withContext
            }
            if (destFile.exists()) destFile.delete()

            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val request = DownloadManager.Request(Uri.parse(info.apkUrl))
                .setTitle("SmartFleet v${info.versionName}")
                .setDescription("Downloading enterprise update...")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(true)
                .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, fileName)

            val downloadId = dm.enqueue(request)
            var downloading = true
            while (downloading) {
                val query = DownloadManager.Query().setFilterById(downloadId)
                dm.query(query).use { cursor ->
                    if (cursor != null && cursor.moveToFirst()) {
                        val status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                        val bytesDownloaded = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                        val bytesTotal = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                        if (bytesTotal > 0) {
                            _downloadProgress.value = (bytesDownloaded.toFloat() / bytesTotal.toFloat()).coerceIn(0.01f, 0.99f)
                        }
                        when (status) {
                            DownloadManager.STATUS_SUCCESSFUL -> downloading = false
                            DownloadManager.STATUS_FAILED -> {
                                val reason = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
                                throw IllegalStateException("Download failed (reason $reason)")
                            }
                        }
                    }
                }
                if (downloading) delay(300)
            }

            if (!destFile.exists() || destFile.length() < 1024 * 1024) {
                throw IllegalStateException("Downloaded APK is incomplete")
            }
            if (!verifySha256(destFile, info.sha256)) {
                destFile.delete()
                throw IllegalStateException("APK integrity check (SHA-256) failed")
            }

            _downloadProgress.value = 1.0f
            _downloadedFile.value = destFile
            withContext(Dispatchers.Main) { onSuccess(destFile) }
        } catch (e: Exception) {
            _downloadProgress.value = null
            withContext(Dispatchers.Main) {
                onError(e.localizedMessage ?: "Download failed — opening browser")
                runCatching {
                    val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(info.apkUrl)).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    context.startActivity(browserIntent)
                }
            }
        }
    }

    private fun verifySha256(file: File, expectedHex: String): Boolean {
        if (expectedHex.isBlank()) return true
        return runCatching {
            val digest = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { fis ->
                val buffer = ByteArray(16384)
                var read: Int
                while (fis.read(buffer).also { read = it } != -1) {
                    digest.update(buffer, 0, read)
                }
            }
            val actualHex = digest.digest().joinToString("") { "%02x".format(it) }
            actualHex.equals(expectedHex.trim(), ignoreCase = true)
        }.getOrDefault(false)
    }

    fun promptInstall(context: Context, apkFile: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (!context.packageManager.canRequestPackageInstalls()) {
                pendingApkPath = apkFile.absolutePath
                val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                    data = Uri.parse("package:${context.packageName}")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
                return
            }
        }
        launchInstallIntent(context, apkFile)
    }

    fun onActivityResumed(context: Context) {
        val path = pendingApkPath ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (context.packageManager.canRequestPackageInstalls()) {
                val file = File(path)
                if (file.exists() && file.length() > 0) {
                    pendingApkPath = null
                    launchInstallIntent(context, file)
                }
            }
        }
    }

    private fun launchInstallIntent(context: Context, apkFile: File) {
        try {
            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile,
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun dismissUpdate() {
        _updateInfo.value = null
        _downloadProgress.value = null
    }

    private fun fetchUrlText(urlString: String): String? = runCatching {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("User-Agent", "SmartFleet-Android")
        }
        if (conn.responseCode in 200..299) {
            conn.inputStream.bufferedReader().use { it.readText() }
        } else null
    }.getOrNull()
}
