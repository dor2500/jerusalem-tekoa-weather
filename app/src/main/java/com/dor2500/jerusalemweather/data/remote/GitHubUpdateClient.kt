package com.dor2500.jerusalemweather.data.remote

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.contentLength
import io.ktor.http.isSuccess
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

data class GitHubAssetInfo(
    val name: String,
    val downloadUrl: String,
    val sizeBytes: Long
)

data class GitHubReleaseInfo(
    val tagName: String,
    val title: String,
    val notes: String,
    val htmlUrl: String,
    val publishedAt: String,
    val apkAsset: GitHubAssetInfo?
)

sealed interface ApkInstallLaunchResult {
    data object LaunchedInstaller : ApkInstallLaunchResult
    data class NeedsUnknownSourcesPermission(val settingsIntent: Intent) : ApkInstallLaunchResult
}

/**
 * Checks GitHub Releases for `dor2500/jerusalem-tekoa-weather`, downloads APK assets
 * with streaming progress, and launches the Android package installer via FileProvider.
 */
class GitHubUpdateClient(
    private val httpClient: HttpClient = createDefaultClient(),
    private val json: Json = ZeroTwoWsScraper.DefaultJson
) {
    suspend fun fetchLatestRelease(): GitHubReleaseInfo {
        val response = httpClient.get(LATEST_RELEASE_URL) {
            header(HttpHeaders.Accept, "application/vnd.github+json")
            header(HttpHeaders.UserAgent, "JerusalemTekoaWeather-Android")
        }
        if (!response.status.isSuccess()) {
            error("GitHub API החזיר שגיאה (${response.status.value})")
        }
        return parseReleaseJson(response.bodyAsText())
    }

    fun parseReleaseJson(rawJson: String): GitHubReleaseInfo {
        val dto = json.decodeFromString<GitHubReleaseDto>(rawJson)
        val apk = dto.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
            ?.let {
                GitHubAssetInfo(
                    name = it.name,
                    downloadUrl = it.browserDownloadUrl,
                    sizeBytes = it.size
                )
            }
        return GitHubReleaseInfo(
            tagName = dto.tagName.trim(),
            title = dto.name.ifBlank { dto.tagName }.trim(),
            notes = dto.body.trim(),
            htmlUrl = dto.htmlUrl.ifBlank { RELEASES_PAGE_URL },
            publishedAt = dto.publishedAt,
            apkAsset = apk
        )
    }

    suspend fun downloadApk(
        context: Context,
        asset: GitHubAssetInfo,
        onProgress: (Float) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Clean stale APKs before downloading the new release
        updatesDir.listFiles()?.forEach { old ->
            if (old.isFile && old.name != asset.name) old.delete()
        }
        val targetFile = File(updatesDir, asset.name)
        val tempFile = File(updatesDir, "${asset.name}.part")
        if (tempFile.exists()) tempFile.delete()

        httpClient.prepareGet(asset.downloadUrl) {
            header(HttpHeaders.UserAgent, "JerusalemTekoaWeather-Android")
        }.execute { response ->
            if (!response.status.isSuccess()) {
                error("הורדת העדכון נכשלה (${response.status.value})")
            }
            val totalBytes = (response.contentLength() ?: asset.sizeBytes).coerceAtLeast(1L)
            val channel = response.bodyAsChannel()
            val buffer = ByteArray(16 * 1024)
            var downloaded = 0L

            tempFile.outputStream().use { out ->
                while (!channel.isClosedForRead) {
                    val read = channel.readAvailable(buffer, 0, buffer.size)
                    if (read <= 0) break
                    out.write(buffer, 0, read)
                    downloaded += read
                    onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                }
            }
        }

        if (targetFile.exists()) targetFile.delete()
        if (!tempFile.renameTo(targetFile)) {
            tempFile.copyTo(targetFile, overwrite = true)
            tempFile.delete()
        }
        onProgress(1f)
        targetFile
    }

    fun launchApkInstaller(context: Context, apkFile: File): ApkInstallLaunchResult {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return ApkInstallLaunchResult.NeedsUnknownSourcesPermission(settingsIntent)
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
        return ApkInstallLaunchResult.LaunchedInstaller
    }

    companion object {
        const val RELEASES_PAGE_URL =
            "https://github.com/dor2500/jerusalem-tekoa-weather/releases"
        const val LATEST_RELEASE_URL =
            "https://api.github.com/repos/dor2500/jerusalem-tekoa-weather/releases/latest"

        fun isNewerVersion(latestTag: String, currentVersion: String): Boolean {
            val latestParts = parseVersionParts(latestTag)
            val currentParts = parseVersionParts(currentVersion)
            val maxLen = maxOf(latestParts.size, currentParts.size)
            for (i in 0 until maxLen) {
                val l = latestParts.getOrElse(i) { 0 }
                val c = currentParts.getOrElse(i) { 0 }
                if (l != c) return l > c
            }
            return false
        }

        private fun parseVersionParts(raw: String): List<Int> {
            val cleaned = raw.trim().removePrefix("v").removePrefix("V").substringBefore("-")
            return cleaned.split(".")
                .mapNotNull { segment ->
                    segment.takeWhile { it.isDigit() }.toIntOrNull()
                }
        }

        private fun createDefaultClient(): HttpClient = HttpClient(OkHttp) {
            install(HttpTimeout) {
                requestTimeoutMillis = 30_000
                connectTimeoutMillis = 15_000
                socketTimeoutMillis = 30_000
            }
        }
    }
}

@Serializable
private data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String = "",
    val body: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    @SerialName("published_at") val publishedAt: String = "",
    val assets: List<GitHubAssetDto> = emptyList()
)

@Serializable
private data class GitHubAssetDto(
    val name: String = "",
    @SerialName("browser_download_url") val browserDownloadUrl: String = "",
    val size: Long = 0L
)
