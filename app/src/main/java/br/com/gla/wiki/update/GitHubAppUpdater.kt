package br.com.gla.wiki.update

import android.content.Context
import android.os.SystemClock
import br.com.gla.wiki.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.URI
import java.security.MessageDigest

class GitHubAppUpdater(
    context: Context,
    private val client: OkHttpClient = DEFAULT_CLIENT,
) : AppUpdater {
    private val appContext = context.applicationContext

    override suspend fun check(): AppUpdateCheckResult = withContext(Dispatchers.IO) {
        val currentVersion = appContext.packageManager
            .getPackageInfo(appContext.packageName, 0)
            .versionName ?: "0.0.0"
        val request = Request.Builder()
            .url(LATEST_RELEASE_URL)
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "Wiki-GLA-Android")
            .get()
            .build()
        val response = try {
            client.newCall(request).execute()
        } catch (_: IOException) {
            return@withContext AppUpdateCheckResult.Error(appContext.getString(R.string.app_update_network_error))
        }
        response.use {
            if (it.code == 403 || it.code == 429) return@withContext AppUpdateCheckResult.RateLimited
            if (!it.isSuccessful) return@withContext AppUpdateCheckResult.Error(appContext.getString(R.string.app_update_check_error))
            val body = it.body?.string()?.takeIf(String::isNotBlank)
                ?: return@withContext AppUpdateCheckResult.Error(appContext.getString(R.string.app_update_check_error))
            parseLatestRelease(body, currentVersion) ?: AppUpdateCheckResult.UpToDate
        }
    }

    override suspend fun download(
        update: AppUpdate,
        onProgress: (AppUpdateDownloadProgress) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val downloadUri = safeAssetUri(update.apkUrl)
            ?: throw IOException(appContext.getString(R.string.app_update_invalid_asset))
        val expectedHash = downloadExpectedHash(update.checksumUrl)
        val output = File(appContext.cacheDir, "wiki-gla-${update.versionName}.apk")
        if (output.exists()) output.delete()
        val request = Request.Builder()
            .url(downloadUri.toString())
            .header("Accept", "application/octet-stream")
            .header("User-Agent", "Wiki-GLA-Android")
            .get()
            .build()
        val response = try {
            client.newCall(request).execute()
        } catch (_: IOException) {
            throw IOException(appContext.getString(R.string.app_update_network_error))
        }
        response.use { open ->
            if (!open.isSuccessful) throw IOException(appContext.getString(R.string.app_update_download_error))
            val body = open.body ?: throw IOException(appContext.getString(R.string.app_update_download_error))
            val total = body.contentLength().takeIf { it > 0L } ?: -1L
            if (total > MAX_APK_BYTES) throw IOException(appContext.getString(R.string.app_update_too_large))
            val started = SystemClock.elapsedRealtime()
            var downloaded = 0L
            val digest = MessageDigest.getInstance("SHA-256")
            body.byteStream().use { input ->
                output.outputStream().use { outputStream ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        if (downloaded + read > MAX_APK_BYTES) throw IOException(appContext.getString(R.string.app_update_too_large))
                        downloaded += read
                        digest.update(buffer, 0, read)
                        outputStream.write(buffer, 0, read)
                        val elapsed = (SystemClock.elapsedRealtime() - started).coerceAtLeast(1L)
                        onProgress(AppUpdateDownloadProgress(downloaded, total, downloaded * 1000L / elapsed))
                    }
                    outputStream.flush()
                }
            }
            if (downloaded == 0L) {
                output.delete()
                throw IOException(appContext.getString(R.string.app_update_download_error))
            }
            val actualHash = digest.digest().joinToString("") { "%02x".format(it) }
            if (!actualHash.equals(expectedHash, ignoreCase = true)) {
                output.delete()
                throw IOException(appContext.getString(R.string.app_update_download_error))
            }
            onProgress(AppUpdateDownloadProgress(downloaded, total, downloaded * 1000L /
                (SystemClock.elapsedRealtime() - started).coerceAtLeast(1L)))
            output
        }
    }

    private suspend fun downloadExpectedHash(rawUrl: String): String = withContext(Dispatchers.IO) {
        val uri = safeAssetUri(rawUrl) ?: throw IOException(appContext.getString(R.string.app_update_invalid_asset))
        val request = Request.Builder()
            .url(uri.toString())
            .header("Accept", "application/octet-stream")
            .header("User-Agent", "Wiki-GLA-Android")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException(appContext.getString(R.string.app_update_download_error))
            val text = response.body?.string()?.trim()?.split(Regex("\\s+"))?.firstOrNull()
                ?: throw IOException(appContext.getString(R.string.app_update_download_error))
            if (!Regex("""^[A-Fa-f0-9]{64}$""").matches(text)) {
                throw IOException(appContext.getString(R.string.app_update_download_error))
            }
            text.lowercase()
        }
    }

    companion object {
        private const val LATEST_RELEASE_URL =
            "https://api.github.com/repos/Sanzenkai01/Gla-Wiki-Mobile/releases/latest"
        private const val MAX_APK_BYTES = 200L * 1024L * 1024L
        private val DEFAULT_CLIENT = OkHttpClient.Builder().build()

        fun parseLatestRelease(json: String, currentVersion: String): AppUpdateCheckResult.Available? {
            val root = JSONObject(json)
            val tag = root.opt("tag_name")?.toString().orEmpty().trim()
            val latestVersion = tag.removePrefix("v").removePrefix("V")
            if (!isSemanticVersion(latestVersion) ||
                compareVersions(latestVersion, currentVersion) <= 0
            ) return null
            val assets = root.optJSONArray("assets") ?: JSONArray()
            val apkUrl = findApkAsset(assets) ?: return null
            val checksumUrl = findChecksumAsset(assets) ?: return null
            return AppUpdateCheckResult.Available(
                AppUpdate(
                    versionName = latestVersion,
                    publishedAt = root.opt("published_at")?.toString().orEmpty().trim()
                        .takeIf(String::isNotBlank),
                    notes = root.opt("body")?.toString().orEmpty().trim(),
                    apkUrl = apkUrl,
                    checksumUrl = checksumUrl,
                )
            )
        }

        fun findApkAsset(assets: JSONArray): String? {
            for (index in 0 until assets.length()) {
                val asset = assets.getJSONObject(index)
                val name = asset.getString("name").lowercase()
                if (name != "app-release.apk" && name != "wiki-gla.apk") continue
                val url = asset.getString("browser_download_url")
                if (url.isNotBlank()) return url
            }
            return null
        }

        fun findChecksumAsset(assets: JSONArray): String? {
            for (index in 0 until assets.length()) {
                val asset = assets.getJSONObject(index)
                val name = asset.getString("name").lowercase()
                if (name != "app-release.apk.sha256") continue
                val url = asset.getString("browser_download_url")
                if (url.isNotBlank()) return url
            }
            return null
        }

        fun compareVersions(left: String, right: String): Int {
            val leftParts = left.split('.').map { it.toIntOrNull() ?: 0 }
            val rightParts = right.split('.').map { it.toIntOrNull() ?: 0 }
            val count = maxOf(leftParts.size, rightParts.size)
            for (index in 0 until count) {
                val leftPart = leftParts.getOrElse(index) { 0 }
                val rightPart = rightParts.getOrElse(index) { 0 }
                if (leftPart != rightPart) return leftPart.compareTo(rightPart)
            }
            return 0
        }

        fun isSemanticVersion(value: String): Boolean =
            Regex("""^\d+(?:\.\d+){0,2}$""").matches(value)

        private fun safeAssetUri(rawUrl: String): URI? {
            val uri = try {
                URI(rawUrl)
            } catch (_: Exception) {
                return null
            }
            if (uri.scheme != "https" ||
                uri.userInfo != null ||
                uri.host?.lowercase() !in setOf(
                    "github.com",
                    "objects.githubusercontent.com",
                    "release-assets.githubusercontent.com",
                )
            ) return null
            return uri
        }
    }
}
