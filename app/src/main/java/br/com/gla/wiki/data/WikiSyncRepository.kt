package br.com.gla.wiki.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.zip.ZipFile

data class SyncResult(val updated: Boolean, val message: String)

class WikiSyncRepository(private val context: Context) {
    private val client = OkHttpClient.Builder()
        .retryOnConnectionFailure(false)
        .build()
    private val baseUrl =
        "https://raw.githubusercontent.com/Sanzenkai01/Gla-Wiki-Mobile/wiki-data/"

    suspend fun sync(): SyncResult = withContext(Dispatchers.IO) {
        val manifest = downloadJson("${baseUrl}latest.json")
        val pageCount = manifest.optInt("page_count", -1)
        val packageName = manifest.optString("package")
        val expectedSha = manifest.optString("sha256")
        if (pageCount <= 0 || packageName.isBlank() || expectedSha.length != 64) {
            return@withContext SyncResult(false, "Manifesto inválido; pacote anterior mantido.")
        }

        val prefs = context.getSharedPreferences("wiki_gla", Context.MODE_PRIVATE)
        val previousCount = prefs.getInt("wiki_bundle_page_count", 0)
        if (previousCount > 0 && pageCount < previousCount * 0.8) {
            return@withContext SyncResult(
                false,
                "Pacote muito menor; mantemos $previousCount páginas."
            )
        }

        val tempDir = context.cacheDir.resolve("wiki-sync-${System.currentTimeMillis()}")
        tempDir.mkdirs()
        try {
            val packageFile = tempDir.resolve(packageName)
            downloadFile("${baseUrl}packages/$packageName", packageFile)
            val actualSha = sha256(packageFile)
            if (!actualSha.equals(expectedSha, ignoreCase = true)) {
                return@withContext SyncResult(false, "Checksum inválido; pacote anterior mantido.")
            }

            val extracted = tempDir.resolve("extracted")
            extracted.mkdirs()
            unzip(packageFile, extracted)
            val bundleManifest = JSONObject(extracted.resolve("manifest.json").readText())
            val extractedCount = bundleManifest.optInt("page_count", -1)
            if (extractedCount <= 0 || extractedCount != pageCount) {
                return@withContext SyncResult(false, "Pacote vazio ou inconsistente; anterior mantido.")
            }

            val destination = context.filesDir.resolve("wiki-data")
            val old = context.filesDir.resolve("wiki-data-old")
            if (old.exists()) old.deleteRecursively()
            if (destination.exists()) destination.renameTo(old)
            if (!extracted.renameTo(destination)) {
                old.renameTo(destination)
                return@withContext SyncResult(false, "Não foi possível ativar o pacote.")
            }
            old.deleteRecursively()
            prefs.edit().putInt("wiki_bundle_page_count", pageCount).apply()
            SyncResult(true, "Sincronização concluída: $pageCount páginas.")
        } catch (error: Exception) {
            Log.w("WikiSync", "Falha na sincronização", error)
            SyncResult(false, "Falha de sincronização; conteúdo anterior mantido.")
        } finally {
            tempDir.deleteRecursively()
        }
    }

    private fun downloadJson(url: String): JSONObject {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "WikiGLAAndroid/1.0")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IllegalStateException("HTTP ${response.code}")
            return JSONObject(response.body?.string().orEmpty())
        }
    }

    private fun downloadFile(url: String, output: File) {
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

    private fun unzip(zipFile: File, destination: File) {
        ZipFile(zipFile).use { zip ->
            zip.entries().asSequence().forEach { entry ->
                val target = destination.resolve(entry.name).canonicalFile
                val root = destination.canonicalFile
                if (target != root && !target.path.startsWith(root.path + File.separator)) {
                    throw SecurityException("Entrada ZIP fora do destino")
                }
                if (entry.isDirectory) {
                    target.mkdirs()
                } else {
                    target.parentFile?.mkdirs()
                    zip.getInputStream(entry).use { input ->
                        target.outputStream().use { output -> input.copyTo(output) }
                    }
                }
            }
        }
    }
}
