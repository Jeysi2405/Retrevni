package com.retrevni.app.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(
    val versionName: String,
    val tagName: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkFileName: String,
    val apkSizeBytes: Long,
)

object VersionComparator {
    /**
     * Returns true if [remoteVersion] is strictly newer than [currentVersion].
     * Handles optional leading "v" (e.g. "v1.2.0") and multi-segment numeric versions.
     */
    fun isNewer(currentVersion: String, remoteVersion: String): Boolean {
        val currentParts = parseParts(currentVersion)
        val remoteParts = parseParts(remoteVersion)
        val maxLen = maxOf(currentParts.size, remoteParts.size)
        for (i in 0 until maxLen) {
            val cur = currentParts.getOrElse(i) { 0 }
            val rem = remoteParts.getOrElse(i) { 0 }
            if (rem != cur) return rem > cur
        }
        return false
    }

    private fun parseParts(raw: String): List<Int> {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
        return cleaned.split('.').map { segment ->
            segment.filter { it.isDigit() }.toIntOrNull() ?: 0
        }
    }
}

class GitHubAppUpdater(
    private val context: Context,
    private val owner: String = "Jeysi2405",
    private val repo: String = "Retrevni",
) {
    private val latestReleaseApiUrl = "https://api.github.com/repos/$owner/$repo/releases/latest"

    suspend fun fetchLatestRelease(): ReleaseInfo = withContext(Dispatchers.IO) {
        val conn = (URL(latestReleaseApiUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "Retrevni-Android-Updater")
        }

        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IOException("GitHub returned HTTP $code")
            }

            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val tagName = json.optString("tag_name").trim()
            val versionName = tagName.removePrefix("v").removePrefix("V").ifBlank {
                json.optString("name").trim()
            }
            val notes = json.optString("body").trim()
            val assets = json.optJSONArray("assets")

            var apkUrl = ""
            var apkName = ""
            var apkSize = 0L

            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    val name = asset.optString("name")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkName = name
                        apkUrl = asset.optString("browser_download_url")
                        apkSize = asset.optLong("size", 0L)
                        break
                    }
                }
            }

            if (apkUrl.isBlank()) {
                throw IOException("No APK asset found in latest release ($tagName)")
            }

            ReleaseInfo(
                versionName = versionName,
                tagName = tagName,
                releaseNotes = notes,
                apkDownloadUrl = apkUrl,
                apkFileName = apkName,
                apkSizeBytes = apkSize
            )
        } finally {
            conn.disconnect()
        }
    }

    suspend fun downloadApk(
        release: ReleaseInfo,
        onProgress: (Float) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Clean previous cached APKs so storage stays tidy
        updatesDir.listFiles()?.forEach { it.delete() }

        val targetFile = File(updatesDir, release.apkFileName.ifBlank { "Retrevni-update.apk" })
        val conn = openFollowingRedirects(release.apkDownloadUrl)

        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IOException("Download failed (HTTP $code)")
            }

            val totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: release.apkSizeBytes
            var downloaded = 0L

            conn.inputStream.use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (totalBytes > 0L) {
                            onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                    output.flush()
                }
            }
            onProgress(1f)
            targetFile
        } catch (t: Throwable) {
            targetFile.delete()
            throw t
        } finally {
            conn.disconnect()
        }
    }

    fun canRequestPackageInstalls(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()
    }

    fun buildInstallPermissionSettingsIntent(): Intent {
        return Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun buildInstallApkIntent(apkFile: File): Intent {
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private fun openFollowingRedirects(initialUrl: String): HttpURLConnection {
        var currentUrl = initialUrl
        repeat(5) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "Retrevni-Android-Updater")
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val next = conn.getHeaderField("Location")
                conn.disconnect()
                if (next.isNullOrBlank()) {
                    throw IOException("Redirect without Location header")
                }
                currentUrl = next
            } else {
                return conn
            }
        }
        throw IOException("Too many redirects while downloading update")
    }
}
