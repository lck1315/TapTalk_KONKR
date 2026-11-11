package com.example.taptalk.service

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

class VideoDownloadManager(private val context: Context) {

    private val videoDir: File = File(context.filesDir, "videos").apply {
        if (!exists()) mkdirs()
    }

    private fun hashUrl(url: String): String {
        val bytes = MessageDigest.getInstance("MD5").digest(url.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) } + ".mp4"
    }

    /**
     * 해당 URL의 비디오가 로컬에 이미 다운로드되어 있는지 확인
     */
    fun getLocalVideoFile(url: String): File? {
        val fileName = hashUrl(url)
        val file = File(videoDir, fileName)
        return if (file.exists() && file.length() > 0) file else null
    }

    fun isDownloaded(url: String): Boolean {
        return getLocalVideoFile(url) != null
    }

    /**
     * 비디오를 백그라운드에서 다운로드하고 진행률을 콜백합니다.
     */
    suspend fun downloadVideo(
        url: String,
        onProgress: (Float) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        if (url.startsWith("asset:///")) {
            onProgress(1f)
            return@withContext Result.success(File(context.cacheDir, "asset_placeholder"))
        }

        val existing = getLocalVideoFile(url)
        if (existing != null) {
            onProgress(1f)
            return@withContext Result.success(existing)
        }

        val targetFile = File(videoDir, hashUrl(url))
        val tempFile = File(videoDir, targetFile.name + ".tmp")

        try {
            var currentUrl = url
            var connection: HttpURLConnection
            var redirectCount = 0
            while (true) {
                android.util.Log.d("VideoDownloadManager", "Connecting to: $currentUrl")
                connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10000
                    readTimeout = 20000
                    requestMethod = "GET"
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 12) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36")
                }
                val code = connection.responseCode
                android.util.Log.d("VideoDownloadManager", "Code: $code for $currentUrl")
                if (code in 300..399 && redirectCount < 5) {
                    val location = connection.getHeaderField("Location")
                    if (!location.isNullOrBlank()) {
                        currentUrl = location
                        redirectCount++
                        continue
                    }
                }
                break
            }

            if (connection.responseCode !in 200..299) {
                android.util.Log.e("VideoDownloadManager", "Failed with HTTP ${connection.responseCode}")
                return@withContext Result.failure(Exception("HTTP Error: ${connection.responseCode}"))
            }

            val totalBytes = connection.contentLength.toFloat()
            var downloadedBytes = 0L

            connection.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(8 * 1024)
                    var bytesRead: Int
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        downloadedBytes += bytesRead
                        if (totalBytes > 0) {
                            onProgress((downloadedBytes / totalBytes).coerceIn(0f, 1f))
                        }
                    }
                    output.flush()
                }
            }

            if (tempFile.exists() && tempFile.length() > 0) {
                tempFile.renameTo(targetFile)
                onProgress(1f)
                return@withContext Result.success(targetFile)
            } else {
                return@withContext Result.failure(Exception("Empty downloaded file"))
            }
        } catch (e: Exception) {
            android.util.Log.e("VideoDownloadManager", "Exception during download: ${e.message}", e)
            if (tempFile.exists()) tempFile.delete()
            return@withContext Result.failure(e)
        }
    }

    /**
     * 로컬 파일 또는 원격 URL을 반환 (asset:/// 프로토콜은 로컬 파일로 안전 추출)
     */
    fun resolvePlaybackUri(url: String): String {
        if (url.startsWith("asset:///")) {
            val assetName = url.removePrefix("asset:///")
            val localAssetFile = File(videoDir, "asset_$assetName")
            if (!localAssetFile.exists() || localAssetFile.length() == 0L) {
                try {
                    context.assets.open(assetName).use { input ->
                        FileOutputStream(localAssetFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.e("VideoDownloadManager", "Failed to extract asset $assetName", e)
                }
            }
            if (localAssetFile.exists() && localAssetFile.length() > 0L) {
                return Uri.fromFile(localAssetFile).toString()
            }
        }
        val local = getLocalVideoFile(url)
        return if (local != null) {
            Uri.fromFile(local).toString()
        } else {
            com.example.taptalk.data.VideoPathResolver.resolveSafePlaybackUri(context, url).toString()
        }
    }
}
