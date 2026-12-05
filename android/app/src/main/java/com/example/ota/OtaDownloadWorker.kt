package com.example.ota

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

class OtaDownloadWorker(
    private val context: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val apkUrl = inputData.getString(KEY_APK_URL) ?: return@withContext Result.failure(
            workDataOf(KEY_ERROR to "Missing APK URL")
        )
        val versionName = inputData.getString(KEY_VERSION_NAME) ?: "latest"
        val expectedSha256 = inputData.getString(KEY_SHA256).orEmpty()

        val updateDir = File(context.filesDir, "updates").apply { mkdirs() }
        val destFile = File(updateDir, "smartfleet-v$versionName.apk")
        val tmpFile = File(updateDir, "smartfleet-v$versionName.apk.tmp")

        if (destFile.exists() && destFile.length() > 10 * 1024 * 1024 && verifySha256(destFile, expectedSha256)) {
            setProgress(workDataOf(KEY_PROGRESS to 1.0f))
            return@withContext Result.success(workDataOf(KEY_APK_PATH to destFile.absolutePath))
        }
        if (destFile.exists()) destFile.delete()
        if (tmpFile.exists()) tmpFile.delete()

        try {
            val client = OkHttpClient.Builder()
                .followRedirects(true)
                .followSslRedirects(true)
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(120, TimeUnit.SECONDS)
                .build()

            val request = Request.Builder()
                .url(apkUrl)
                .header("User-Agent", "SmartFleet-OTA/1.0")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        workDataOf(KEY_ERROR to "HTTP ${response.code}: ${response.message}")
                    )
                }
                val body = response.body ?: return@withContext Result.failure(
                    workDataOf(KEY_ERROR to "Empty response body")
                )
                val totalBytes = body.contentLength()
                var downloadedBytes = 0L

                body.byteStream().use { input ->
                    FileOutputStream(tmpFile).use { output ->
                        val buffer = ByteArray(16384)
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            if (isStopped) {
                                tmpFile.delete()
                                return@withContext Result.retry()
                            }
                            output.write(buffer, 0, read)
                            downloadedBytes += read
                            if (totalBytes > 0) {
                                val progress = (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0.01f, 0.99f)
                                setProgress(workDataOf(KEY_PROGRESS to progress))
                            }
                        }
                        output.flush()
                    }
                }
            }

            if (!tmpFile.exists() || tmpFile.length() < 1024 * 1024) {
                tmpFile.delete()
                return@withContext Result.failure(workDataOf(KEY_ERROR to "Downloaded APK is incomplete"))
            }
            if (!verifySha256(tmpFile, expectedSha256)) {
                tmpFile.delete()
                return@withContext Result.failure(workDataOf(KEY_ERROR to "APK integrity check (SHA-256) failed"))
            }

            tmpFile.renameTo(destFile)
            setProgress(workDataOf(KEY_PROGRESS to 1.0f))
            Result.success(workDataOf(KEY_APK_PATH to destFile.absolutePath))
        } catch (e: Exception) {
            tmpFile.delete()
            Result.failure(workDataOf(KEY_ERROR to (e.localizedMessage ?: "Download failed")))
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

    companion object {
        const val KEY_APK_URL = "apk_url"
        const val KEY_VERSION_NAME = "version_name"
        const val KEY_SHA256 = "sha256"
        const val KEY_PROGRESS = "progress"
        const val KEY_APK_PATH = "apk_path"
        const val KEY_ERROR = "error"
    }
}
