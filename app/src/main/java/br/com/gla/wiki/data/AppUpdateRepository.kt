package br.com.gla.wiki.data

import android.content.Context
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

data class AppUpdate(
    val tag: String,
    val apkUrl: String,
    val checksumUrl: String,
    val size: Long
)

class AppUpdateRepository(private val context: Context) {
    private val client = OkHttpClient.Builder()
        .retryOnConnectionFailure(false)
        .build()
    private val releaseUrl =
        "https://api.github.com/repos/Sanzenkai01/Gla-Wiki-Mobile/releases/latest"

    suspend fun check(currentVersion: String): AppUpdate? = withContext(Dispatchers.IO) {
        val release = getJson(releaseUrl)
        val tag = release.optString("tag_name")
        if (tag.isBlank() || !isNewer(tag.removePrefix("v"), currentVersion)) return@withContext null
        val assets = release.optJSONArray("assets") ?: return@withContext null
        var apkUrl: String? = null
        var checksumUrl: String? = null
        var size = 0L
        for (index in 0 until assets.length()) {
            val asset = assets.getJSONObject(index)
            val name = asset.optString("name")
            if (name.endsWith(".apk") && !name.endsWith(".sha256")) {
                apkUrl = asset.optString("browser_download_url")
                size = asset.optLong("size")
            }
            if (name.endsWith(".apk.sha256") || name.endsWith(".sha256")) {
                checksumUrl = asset.optString("browser_download_url")
            }
        }
        if (apkUrl == null || checksumUrl == null) return@withContext null
        AppUpdate(tag, apkUrl, checksumUrl, size)
    }

    suspend fun downloadVerified(update: AppUpdate): File = withContext(Dispatchers.IO) {
        val directory = context.cacheDir.resolve("updates").apply { mkdirs() }
        val apk = directory.resolve("wiki-gla-${update.tag}.apk")
        val checksumFile = directory.resolve("wiki-gla-${update.tag}.sha256")
        download(update.apkUrl, apk)
        download(update.checksumUrl, checksumFile)
        val expected = checksumFile.readText()
            .trim()
            .substringBefore(" ")
            .lowercase()
        val actual = sha256(apk)
        if (expected.length != 64 || !expected.equals(actual, ignoreCase = true)) {
            apk.delete()
            checksumFile.delete()
            throw IllegalStateException("SHA-256 do APK inválido")
        }
        apk
    }

    private fun getJson(url: String): JSONObject {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "WikiGLAAndroid/1.0")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IllegalStateException("HTTP ${response.code}")
            return JSONObject(response.body?.string().orEmpty())
        }
    }

    private fun download(url: String, output: File) {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "WikiGLAAndroid/1.0")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IllegalStateException("HTTP ${response.code}")
            response.body?.byteStream()?.use { input ->
                FileOutputStream(output).use { input.copyTo(it) }
            } ?: throw IllegalStateException("Resposta vazia")
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val count = input.read(buffer)
                if (count == -1) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    internal fun isNewer(candidate: String, current: String): Boolean {
        val candidateParts = candidate.split(".").mapNotNull { it.toIntOrNull() }
        val currentParts = current.split(".").mapNotNull { it.toIntOrNull() }
        val length = maxOf(candidateParts.size, currentParts.size)
        for (index in 0 until length) {
            val left = candidateParts.getOrElse(index) { 0 }
            val right = currentParts.getOrElse(index) { 0 }
            if (left != right) return left > right
        }
        return false
    }
}
