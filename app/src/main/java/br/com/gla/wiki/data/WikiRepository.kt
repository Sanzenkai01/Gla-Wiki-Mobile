package br.com.gla.wiki.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File

data class WikiPage(
    val title: String,
    val html: String,
    val baseUrl: String = "https://wiki.gla.com.br/"
)

class WikiRepository(context: Context) {
    private val client = OkHttpClient.Builder()
        .retryOnConnectionFailure(false)
        .build()
    private val cacheDir = context.cacheDir.resolve("wiki").apply { mkdirs() }
    private val bundleDir = context.filesDir.resolve("wiki-data")

    suspend fun getMainPage(): WikiPage = parsePage("Página principal")

    suspend fun parsePage(title: String): WikiPage = withContext(Dispatchers.IO) {
        val bundlePage = readBundlePage(title)
        if (bundlePage != null) return@withContext bundlePage
        val url = "https://wiki.gla.com.br/api.php?action=parse&page=${Uri.encode(title)}&prop=text&format=json"
        val json = getJson(url)
        if (json.has("error")) {
            throw IllegalStateException("Página indisponível")
        }
        val parse = json.getJSONObject("parse")
        val html = parse.getJSONObject("text").getString("*")
        cachePage(title, html)
        WikiPage(parse.getString("title"), html)
    }

    suspend fun search(query: String): List<String> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        try {
            val url = "https://wiki.gla.com.br/api.php?action=query&list=search&srsearch=${Uri.encode(query)}&srlimit=30&format=json"
            val json = getJson(url)
            val items = json.getJSONObject("query").getJSONArray("search")
            (0 until items.length()).map { items.getJSONObject(it).getString("title") }
        } catch (_: Exception) {
            filterLocalTitles(bundleTitles(), query)
        }
    }

    suspend fun categories(): List<String> = withContext(Dispatchers.IO) {
        val url = "https://wiki.gla.com.br/api.php?action=query&list=allcategories&aclimit=100&format=json"
        val json = getJson(url)
        json.getJSONObject("query").getJSONArray("allcategories").let { items ->
            (0 until items.length()).map { items.getJSONObject(it).getString("*") }
        }
    }

    suspend fun categoryMembers(category: String): List<String> = withContext(Dispatchers.IO) {
        val url = "https://wiki.gla.com.br/api.php?action=query&list=categorymembers&cmtitle=${Uri.encode("Categoria:$category")}&cmnamespace=0&cmlimit=100&format=json"
        val json = getJson(url)
        json.getJSONObject("query").getJSONArray("categorymembers").let { items ->
            (0 until items.length()).map { items.getJSONObject(it).getString("title") }
        }
    }

    suspend fun bundleTitles(): List<String> = withContext(Dispatchers.IO) {
        val manifestFile = bundleDir.resolve("manifest.json")
        if (!manifestFile.exists()) return@withContext emptyList()
        val manifest = JSONObject(manifestFile.readText())
        val pages = manifest.optJSONObject("pages") ?: return@withContext emptyList()
        pages.keys().asSequence().toList()
    }

    private fun getJson(url: String): JSONObject {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "WikiGLAAndroid/1.0 (public read-only client)")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IllegalStateException("HTTP ${response.code}")
            return JSONObject(response.body?.string().orEmpty())
        }
    }

    private fun cachePage(title: String, html: String) {
        val file = cacheDir.resolve(title.hashCode().toString())
        file.writeText(html)
    }

    private fun readBundlePage(title: String): WikiPage? {
        val manifestFile = bundleDir.resolve("manifest.json")
        if (!manifestFile.exists()) return null
        val manifest = JSONObject(manifestFile.readText())
        val pageName = manifest.optJSONObject("pages")?.optString(title) ?: return null
        val pageFile = bundleDir.resolve("pages").resolve(pageName)
        val html = pageFile.takeIf(File::exists)?.readText() ?: return null
        return WikiPage(title, html, "file://${bundleDir.path}/")
    }
}
