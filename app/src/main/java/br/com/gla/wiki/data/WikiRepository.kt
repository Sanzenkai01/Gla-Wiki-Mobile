package br.com.gla.wiki.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder

data class WikiPage(
    val title: String,
    val html: String,
    val baseUrl: String = "https://wiki.gla.com.br/"
)

data class WikiSearchResult(
    val title: String,
    val snippet: String,
    val size: Long,
    val wordCount: Int,
    val timestamp: String,
)

data class WikiSearchPage(
    val totalHits: Int,
    val results: List<WikiSearchResult>,
    val continueOffset: Int?,
)

data class CategoryMember(
    val pageId: Int,
    val title: String,
    val namespace: Int,
)

data class CategoryMembersPage(
    val items: List<CategoryMember>,
    val continueToken: String?,
)

data class SidebarItem(
    val label: String,
    val target: String,
)

data class SidebarGroup(
    val title: String,
    val items: List<SidebarItem>,
)

class WikiRepository(context: Context) {
    private val client = OkHttpClient.Builder()
        .retryOnConnectionFailure(false)
        .build()
    private val cacheDir = context.cacheDir.resolve("wiki").apply { mkdirs() }
    private val bundleDir = context.filesDir.resolve("wiki-data")

    suspend fun getMainPage(language: String = "pt"): WikiPage = parsePage("Página principal", language)

    suspend fun parsePage(title: String, language: String = "pt"): WikiPage = withContext(Dispatchers.IO) {
        val bundlePage = readBundlePage(title)
        if (bundlePage != null) return@withContext bundlePage
        val cachedPage = readCachedPage(title, language)
        if (cachedPage != null) return@withContext cachedPage
        val url = "https://wiki.gla.com.br/api.php?action=parse&page=${Uri.encode(title)}&prop=text&uselang=$language&format=json"
        val json = getJson(url)
        if (json.has("error")) {
            throw IllegalStateException("Página indisponível")
        }
        val parse = json.getJSONObject("parse")
        val html = parse.getJSONObject("text").getString("*")
        cachePage(title, language, html)
        WikiPage(parse.getString("title"), html)
    }

    suspend fun search(
        query: String,
        namespace: String? = null,
        offset: Int = 0,
    ): WikiSearchPage = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext WikiSearchPage(0, emptyList(), null)
        try {
            val namespaceParam = namespace?.let { "&srnamespace=$it" }.orEmpty()
            val offsetParam = if (offset > 0) "&sroffset=$offset" else ""
            val url = buildSearchUrl(query, namespaceParam, offsetParam)
            val json = getJson(url)
            val queryObject = json.getJSONObject("query")
            val items = queryObject.getJSONArray("search")
            val results = (0 until items.length()).map { index ->
                val item = items.getJSONObject(index)
                WikiSearchResult(
                    title = item.getString("title"),
                    snippet = item.optString("snippet"),
                    size = item.optLong("size"),
                    wordCount = item.optInt("wordcount"),
                    timestamp = item.optString("timestamp"),
                )
            }

            val total = queryObject.optJSONObject("searchinfo")?.optInt("totalhits") ?: results.size
            val continueOffset = json.optJSONObject("continue")?.optInt("sroffset")
            if (results.isNotEmpty() || total > 0) {
                WikiSearchPage(total, results, continueOffset)
            } else {
                val allLocal = filterLocalTitles(bundleTitles(), query)
                val local = allLocal
                    .drop(offset)
                    .take(10)
                    .map { WikiSearchResult(it, "", 0L, 0, "") }
                WikiSearchPage(allLocal.size, local, null)
            }
        } catch (_: Exception) {
            val local = filterLocalTitles(bundleTitles(), query)
                .drop(offset)
                .take(10)
                .map { WikiSearchResult(it, "", 0L, 0, "") }
            WikiSearchPage(local.size, local, null)
        }
    }

    suspend fun categories(): List<String> = withContext(Dispatchers.IO) {
        try {
            val url = "https://wiki.gla.com.br/api.php?action=query&list=allcategories&aclimit=100&format=json"
            val json = getJson(url)
            json.getJSONObject("query").getJSONArray("allcategories").let { items ->
                (0 until items.length()).map { items.getJSONObject(it).getString("*") }
            }
        } catch (_: Exception) {
            val file = bundleDir.resolve("categories.json")
            if (!file.exists()) emptyList()
            else JSONObject(file.readText()).optJSONArray("categories")?.let { items ->
                (0 until items.length()).map { items.getString(it) }
            }.orEmpty()
        }
    }

    suspend fun sidebar(language: String = "pt"): List<SidebarGroup> = withContext(Dispatchers.IO) {
        try {
            val url = "https://wiki.gla.com.br/api.php?action=query&prop=revisions&rvprop=content&rvslots=main&titles=MediaWiki%3ASidebar&format=json"
            val json = getJson(url)
            val pages = json.getJSONObject("query").getJSONObject("pages")
            val page = pages.getJSONObject(pages.keys().next())
            val content = page
                .getJSONArray("revisions")
                .getJSONObject(0)
                .getJSONObject("slots")
                .getJSONObject("main")
                .getString("*")
            parseSidebar(content, language)
        } catch (_: Exception) {
            readBundleSidebar(language)
        }
    }

    private fun readBundleSidebar(language: String): List<SidebarGroup> {
        val file = bundleDir.resolve("sidebar.json")
        if (!file.exists()) return emptyList()
        val root = JSONObject(file.readText())
        val groups = root.optJSONArray("groups") ?: return emptyList()
        return (0 until groups.length()).map { index ->
            val group = groups.getJSONObject(index)
            val items = group.optJSONArray("items") ?: org.json.JSONArray()
            SidebarGroup(
                title = if (language == "en") {
                    EnglishSidebarTitle(group.getString("title"))
                } else {
                    group.getString("title")
                },
                items = (0 until items.length()).map { itemIndex ->
                    val item = items.getJSONObject(itemIndex)
                    SidebarItem(
                        if (language == "en") EnglishSidebarLabel(item.getString("label")) else item.getString("label"),
                        item.getString("target"),
                    )
                },
            )
        }
    }

    private fun EnglishSidebarTitle(title: String): String =
            mapOf(
                "Gameplay" to "Gameplay",
                "Sistemas" to "Systems",
                "Utilidades" to "Utilities",
                "Conteúdo" to "Content",
                "Conta e suporte" to "Account and support",
                "Comunidade" to "Community",
            )[title] ?: title

    private fun EnglishSidebarLabel(label: String): String =
            mapOf(
                "Personagens" to "Characters",
                "Missões" to "Quests",
                "Itens" to "Items",
                "Baús" to "Chests",
                "Melhoria de Equipamentos" to "Enhance Equipment",
                "Torneios" to "Tournaments",
                "Aliança" to "Alliance",
                "Indicação" to "Referrals",
                "Proezas" to "Feats",
                "Conquistas" to "Achievements",
                "Respostas Foxy Quiz" to "Foxy Quiz Answers",
                "Calculadora de EXP" to "EXP Potion Calculator",
                "Lista de Wanted Pirates" to "Wanted Pirates List",
                "Pacientes da Kureha" to "Kureha Patients",
                "Eventos Globais" to "Global Events",
                "Tumbas" to "Noland Tales",
                "Corrida Colosseum" to "Colosseum Race",
                "Abrir ticket" to "Open ticket",
                "Autorização de Máquina" to "Machine Authorization",
                "Problemas de Conexão" to "Connection Issues",
                "Doações" to "Donations",
                "Criadores de Conteúdo" to "Content Creators",
            )[label] ?: label

    suspend fun categoryMembers(
        category: String,
        continueToken: String? = null,
    ): CategoryMembersPage = withContext(Dispatchers.IO) {
        try {
            val continueParam = continueToken?.let { "&cmcontinue=${Uri.encode(it)}" }.orEmpty()
            val url = "https://wiki.gla.com.br/api.php?action=query&list=categorymembers&cmtitle=${Uri.encode("Categoria:$category")}&cmnamespace=0%7C14%7C6&cmprop=ids%7Ctitle%7Csortkey&cmlimit=50&format=json$continueParam"
            val json = getJson(url)
            val items = json.getJSONObject("query").getJSONArray("categorymembers")
            val members = (0 until items.length()).map { index ->
                val item = items.getJSONObject(index)
                CategoryMember(item.optInt("pageid"), item.getString("title"), item.optInt("ns"))
            }
            CategoryMembersPage(members, json.optJSONObject("continue")?.optString("cmcontinue"))
        } catch (_: Exception) {
            readBundleCategoryMembers(category)
        }
    }

    private fun readBundleCategoryMembers(category: String): CategoryMembersPage {
        val file = bundleDir.resolve("category-members.json")
        if (!file.exists()) return CategoryMembersPage(emptyList(), null)
        val root = JSONObject(file.readText())
        val items = root.optJSONObject(category) ?: return CategoryMembersPage(emptyList(), null)
        val members = items.optJSONArray("members") ?: return CategoryMembersPage(emptyList(), null)
        return CategoryMembersPage(
            (0 until members.length()).map { index ->
                val item = members.getJSONObject(index)
                CategoryMember(item.optInt("pageid"), item.getString("title"), item.optInt("ns"))
            },
            null,
        )
    }

    suspend fun bundleTitles(): List<String> = withContext(Dispatchers.IO) {
        val manifestFile = bundleDir.resolve("manifest.json")
        if (!manifestFile.exists()) return@withContext emptyList()
        val manifest = JSONObject(manifestFile.readText())
        val pages = manifest.optJSONObject("pages") ?: return@withContext emptyList()
        pages.keys().asSequence().toList()
    }

    companion object {
        internal fun buildSearchUrl(query: String, namespaceParam: String, offsetParam: String): String =
            "https://wiki.gla.com.br/api.php?action=query&list=search&srsearch=${URLEncoder.encode(query, "UTF-8")}&srwhat=text&srlimit=10&srprop=snippet%7Csize%7Cwordcount%7Ctimestamp$namespaceParam$offsetParam&format=json"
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

    private fun cachePage(title: String, language: String, html: String) {
        val file = cacheDir.resolve("${language}-${title.hashCode()}")
        file.writeText(html)
    }

    private fun readCachedPage(title: String, language: String): WikiPage? {
        val file = cacheDir.resolve("${language}-${title.hashCode()}")
        if (!file.exists()) return null
        return WikiPage(title, file.readText())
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
