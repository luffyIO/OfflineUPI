package com.v.monee.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody
import com.google.gson.Gson
import kotlinx.coroutines.*
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.concurrent.TimeUnit

data class UpdateInfo(
    val versionName: String,
    val versionCode: Int,
    val downloadUrl: String,
    val releaseNotes: String?
)

private data class GitHubRelease(
    val tag_name: String,
    val body: String?,
    val assets: List<GitHubAsset>
)

private data class GitHubAsset(
    val browser_download_url: String,
    val name: String
)

/**
 * UpdateManager — checks GitHub releases for new versions, downloads the APK,
 * and triggers installation. Network is used ONLY for updates; all payments
 * and balance checks remain on the offline USSD *99# channel.
 */
object UpdateManager {

    private const val GITHUB_REPO = "luffyIO/OfflineUPI"
    private const val GITHUB_API_URL = "https://api.github.com/repos/$GITHUB_REPO/releases/latest"

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()

    /**
     * Checks GitHub for the latest release. Returns an UpdateInfo if a newer
     * version is available, or null if up to date / on error.
     */
    suspend fun checkForUpdates(context: Context): UpdateInfo? {
        val currentVersion = context.packageManager
            .getPackageInfo(context.packageName, 0)
            .versionName
        val currentCode = context.packageManager
            .getPackageInfo(context.packageName, 0)
            .versionCode

        val request = Request.Builder()
            .url(GITHUB_API_URL)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "Monee-App/$currentVersion")
            .build()

        return try {
            val response = client.newCall(request).execute()
            val body = response.body?.string() ?: return null
            response.close()

            val release: GitHubRelease = gson.fromJson(body, GitHubRelease::class.java)
            val latestCode = extractVersionCode(release.tag_name)

            var result: UpdateInfo? = null
            if (latestCode > currentCode) {
                val asset = release.assets.firstOrNull { it.name.endsWith(".apk") }
                if (asset != null) {
                    result = UpdateInfo(
                        versionName = release.tag_name,
                        versionCode = latestCode,
                        downloadUrl = asset.browser_download_url,
                        releaseNotes = release.body
                    )
                }
            }
            result
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Downloads the APK and triggers installation via a file provider URI.
     * Returns true on success, false on failure.
     */
    suspend fun downloadAndInstall(
        context: Context,
        updateInfo: UpdateInfo,
        onProgress: (progress: Int) -> Unit = {}
    ): Boolean {
        return try {
            val request = Request.Builder()
                .url(updateInfo.downloadUrl)
                .build()

            val response: Response = client.newCall(request).execute()
            val body: ResponseBody? = response.body
            if (body == null) return false
            val contentLength: Long = body.contentLength() ?: 0L

            val apkFile = File(
                context.getExternalCacheDir(),
                "monee_update_${updateInfo.versionName}.apk"
            )

            var bytesRead = 0L
            val buffer = ByteArray(8192)
            var input: InputStream? = null
            var output: FileOutputStream? = null

            try {
                input = body.byteStream()
                output = FileOutputStream(apkFile)

                while (true) {
                    val read = input!!.read(buffer)
                    if (read == -1) break
                    output!!.write(buffer, 0, read)
                    bytesRead += read
                    if (contentLength != null && contentLength > 0) {
                        val progress = ((bytesRead * 100) / contentLength).toInt()
                        onProgress(progress.coerceIn(0, 100))
                    }
                }
                output!!.flush()
            } finally {
                input?.close()
                output?.close()
                body.close()
                response.close()
            }

            installApk(context, apkFile)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    private fun installApk(context: Context, apkFile: File) {
        val apkUri: Uri
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
        } else {
            apkUri = Uri.fromFile(apkFile)
        }

        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_NEW_TASK
        }

        context.startActivity(intent)
    }

    private fun extractVersionCode(tagName: String): Int {
        val cleaned = tagName.removePrefix("v").removePrefix("V")
        val parts = cleaned.split(".").filter { it.matches(Regex("\\d+")) }
        return if (parts.isNotEmpty()) parts[0].toInt() else 0
    }
}
