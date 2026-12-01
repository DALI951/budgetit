package com.budgetit.app.update

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.budgetit.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

@Serializable
data class GithubReleaseResponse(
    @SerialName("tag_name") val tagName: String = "",
    val name: String = "",
    val body: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    val assets: List<GithubReleaseAsset> = emptyList()
)

@Serializable
data class GithubReleaseAsset(
    val name: String = "",
    val size: Long = 0L,
    @SerialName("browser_download_url") val downloadUrl: String = ""
)

data class UpdateInfo(
    val versionTag: String,
    val title: String,
    val newFeatures: List<String>,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val releasePageUrl: String
)

sealed class UpdateCheckResult {
    data class UpdateAvailable(val info: UpdateInfo) : UpdateCheckResult()
    data class UpToDate(val currentVersion: String) : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

class UpdateManager(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    private fun updatesDir(): File = File(context.cacheDir, "updates").apply { mkdirs() }

    /**
     * Returns the persistent cached APK file for a specific version tag.
     */
    fun apkFileFor(versionTag: String): File {
        val safeTag = versionTag.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return File(updatesDir(), "BudgetIt-$safeTag.apk")
    }

    /**
     * Returns the already-downloaded APK if it exists and matches the expected size (no redownload needed!).
     */
    fun getCachedApkIfValid(info: UpdateInfo): File? {
        val file = apkFileFor(info.versionTag)
        if (!file.exists() || file.length() <= 0L) return null
        if (info.apkSizeBytes > 0L && file.length() != info.apkSizeBytes) return null
        return file
    }

    /**
     * Cleans up older cached APK files for versions other than the current target.
     */
    fun cleanupOldApks(keepVersionTag: String) {
        val keepName = apkFileFor(keepVersionTag).name
        updatesDir().listFiles()?.forEach { f ->
            if (f.name.endsWith(".apk") && f.name != keepName) {
                f.delete()
            }
        }
    }

    suspend fun checkForUpdates(): UpdateCheckResult = withContext(Dispatchers.IO) {
        try {
            val apiUrl = "https://api.github.com/repos/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}/releases/latest"
            val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 15_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "BudgetIt-Android/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            if (code == 404) {
                return@withContext UpdateCheckResult.UpToDate(BuildConfig.VERSION_NAME)
            }
            if (code !in 200..299) {
                return@withContext UpdateCheckResult.Error("GitHub returned HTTP $code")
            }

            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val release = json.decodeFromString<GithubReleaseResponse>(body)
            val apkAsset = release.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
                ?: return@withContext UpdateCheckResult.UpToDate(BuildConfig.VERSION_NAME)

            val remoteVersion = normalizeVersion(release.tagName)
            val localVersion = normalizeVersion(BuildConfig.VERSION_NAME)

            if (compareSemVer(remoteVersion, localVersion) > 0) {
                val features = extractNewFeatures(release.body)
                UpdateCheckResult.UpdateAvailable(
                    UpdateInfo(
                        versionTag = release.tagName.ifBlank { "v$remoteVersion" },
                        title = release.name.ifBlank { "BudgetIt ${release.tagName}" },
                        newFeatures = features,
                        apkDownloadUrl = apkAsset.downloadUrl,
                        apkSizeBytes = apkAsset.size,
                        releasePageUrl = release.htmlUrl
                    )
                )
            } else {
                UpdateCheckResult.UpToDate(BuildConfig.VERSION_NAME)
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.message ?: "Unable to check for updates")
        }
    }

    suspend fun downloadApk(
        info: UpdateInfo,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            // Skip redownload if already cached & valid!
            getCachedApkIfValid(info)?.let { existing ->
                onProgress(1f)
                return@runCatching existing
            }

            cleanupOldApks(info.versionTag)
            val finalFile = apkFileFor(info.versionTag)
            val tmpFile = File(updatesDir(), "${finalFile.name}.part")
            if (tmpFile.exists()) tmpFile.delete()

            val conn = (URL(info.apkDownloadUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 60_000
                setRequestProperty("User-Agent", "BudgetIt-Android/${BuildConfig.VERSION_NAME}")
            }
            val totalBytes = (conn.contentLengthLong.takeIf { it > 0L } ?: info.apkSizeBytes).coerceAtLeast(1L)
            conn.inputStream.use { input ->
                FileOutputStream(tmpFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var downloaded = 0L
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                        downloaded += read
                        onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                    }
                    output.flush()
                }
            }
            conn.disconnect()

            if (finalFile.exists()) finalFile.delete()
            if (!tmpFile.renameTo(finalFile)) {
                tmpFile.copyTo(finalFile, overwrite = true)
                tmpFile.delete()
            }
            onProgress(1f)
            finalFile
        }
    }

    fun buildInstallIntent(apkFile: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    companion object {
        fun normalizeVersion(raw: String): String =
            raw.trim().removePrefix("v").removePrefix("V").substringBefore("-")

        fun compareSemVer(a: String, b: String): Int {
            val aParts = normalizeVersion(a).split(".").map { it.toIntOrNull() ?: 0 }
            val bParts = normalizeVersion(b).split(".").map { it.toIntOrNull() ?: 0 }
            val maxLen = maxOf(aParts.size, bParts.size)
            for (i in 0 until maxLen) {
                val av = aParts.getOrElse(i) { 0 }
                val bv = bParts.getOrElse(i) { 0 }
                if (av != bv) return av.compareTo(bv)
            }
            return 0
        }

        /**
         * Extracts only clean new-feature bullet lines from GitHub release notes,
         * stripping "What's Changed", "Full Changelog", author handles, and URLs.
         */
        fun extractNewFeatures(rawBody: String): List<String> {
            val lines = rawBody.lines()
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .filterNot { line ->
                    line.startsWith("##", ignoreCase = true) ||
                        line.startsWith("# ", ignoreCase = true) ||
                        line.contains("Full Changelog", ignoreCase = true) ||
                        line.startsWith("http://") ||
                        line.startsWith("https://")
                }
                .map { line ->
                    line
                        .removePrefix("* ")
                        .removePrefix("- ")
                        .removePrefix("• ")
                        .replace(Regex("\\s+by\\s+@\\S+.*$", RegexOption.IGNORE_CASE), "")
                        .replace(Regex("https?://\\S+"), "")
                        .replace(Regex("\\(#\\d+\\)"), "")
                        .replace("**", "")
                        .trim()
                }
                .filter { it.isNotBlank() }
                .distinct()

            return if (lines.isNotEmpty()) lines.take(6)
            else listOf("New features and improvements")
        }
    }
}
