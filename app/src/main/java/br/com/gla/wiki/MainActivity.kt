package br.com.gla.wiki

import android.annotation.SuppressLint
import android.content.Context
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import br.com.gla.wiki.data.WikiPage
import br.com.gla.wiki.data.WikiRepository
import br.com.gla.wiki.data.SyncWorker
import br.com.gla.wiki.data.AppUpdate
import br.com.gla.wiki.data.AppUpdateInstaller
import br.com.gla.wiki.data.AppUpdateRepository
import br.com.gla.wiki.ui.WikiBackground
import br.com.gla.wiki.ui.WikiTheme
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import android.widget.Toast

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("wiki_gla", Context.MODE_PRIVATE)
        val darkTheme = prefs.getString("theme", "dark") != "light"
        enableEdgeToEdge(
            statusBarStyle = if (darkTheme) {
                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
            },
            navigationBarStyle = if (darkTheme) {
                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
            }
        )
        scheduleWikiSync()
        setContent {
            WikiApp(applicationContext, this)
        }
    }
}

private fun MainActivity.scheduleWikiSync() {
    WorkManager.getInstance(this).enqueueUniqueWork(
        "wiki-data-sync-now",
        androidx.work.ExistingWorkPolicy.REPLACE,
        OneTimeWorkRequestBuilder<SyncWorker>().build()
    )
    val work = PeriodicWorkRequestBuilder<SyncWorker>(12, TimeUnit.HOURS)
        .setConstraints(Constraints.Builder().setRequiredNetworkType(androidx.work.NetworkType.CONNECTED).build())
        .build()
    WorkManager.getInstance(this).enqueueUniquePeriodicWork(
        "wiki-data-sync",
        ExistingPeriodicWorkPolicy.KEEP,
        work
    )
}

private enum class AppDestination(val route: String) {
    Home("home"),
    Categories("categories"),
    Favorites("favorites"),
    History("history"),
    Search("search"),
    About("about")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WikiApp(context: Context, activity: ComponentActivity) {
    val nav = rememberNavController()
    val repository = remember { WikiRepository(context) }
    val prefs = remember { context.getSharedPreferences("wiki_gla", Context.MODE_PRIVATE) }
    var language by remember { mutableStateOf(prefs.getString("language", "pt") ?: "pt") }
    var darkTheme by remember { mutableStateOf(prefs.getString("theme", "dark") != "light") }
    var snowEnabled by remember { mutableStateOf(prefs.getBoolean("snow_enabled", true)) }
    var selectedPage by remember { mutableStateOf<String?>(null) }
    var update by remember { mutableStateOf<AppUpdate?>(null) }
    var downloadedUpdate by remember { mutableStateOf<java.io.File?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        try {
            update = AppUpdateRepository(context).check(BuildConfig.VERSION_NAME)
        } catch (_: Exception) {
            // Falha ao verificar atualização não impede o uso do app.
        }
    }
    var favoriteTitles by remember {
        mutableStateOf(prefs.getStringSet("favorites", emptySet())?.toSet().orEmpty())
    }
    val title = if (language == "pt") "Wiki GLA" else "GLA Wiki"

    LaunchedEffect(darkTheme) {
        activity?.enableEdgeToEdge(
            statusBarStyle = if (darkTheme) {
                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
            },
            navigationBarStyle = if (darkTheme) {
                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
            }
        )
    }

    MaterialTheme(
        colorScheme = if (darkTheme) WikiTheme.Dark else WikiTheme.Light
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            WikiBackground(darkTheme, snowEnabled, context)
            Scaffold(
                containerColor = Color.Transparent,
                topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                ),
                title = { Text(title) },
                navigationIcon = {
                    if (selectedPage != null) {
                        IconButton(onClick = { selectedPage = null }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                        }
                    } else {
                        Image(
                            painter = painterResource(R.drawable.gla_logo),
                            contentDescription = "Logo Wiki GLA",
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        darkTheme = !darkTheme
                        prefs.edit().putString("theme", if (darkTheme) "dark" else "light").apply()
                    }) {
                        Icon(
                            if (darkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            contentDescription = if (darkTheme) "Usar tema claro" else "Usar tema escuro"
                        )
                    }
                    IconButton(onClick = {
                        snowEnabled = !snowEnabled
                        prefs.edit().putBoolean("snow_enabled", snowEnabled).apply()
                    }) {
                        Icon(
                            Icons.Filled.AcUnit,
                            contentDescription = if (snowEnabled) "Desligar neve" else "Ligar neve",
                            tint = if (snowEnabled) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = {
                        language = if (language == "pt") "en" else "pt"
                        prefs.edit().putString("language", language).apply()
                    }) { Text(language.uppercase()) }
                    TextButton(onClick = { nav.navigate(AppDestination.About.route) }) {
                        Text(if (language == "pt") "Sobre" else "About")
                    }
                    if (selectedPage != null) {
                        IconButton(onClick = {
                            val updated = if (selectedPage in favoriteTitles) {
                                favoriteTitles - selectedPage!!
                            } else {
                                favoriteTitles + selectedPage!!
                            }
                            favoriteTitles = updated
                            prefs.edit().putStringSet("favorites", updated).apply()
                        }) {
                            Icon(
                                Icons.Filled.Star,
                                contentDescription = "Favorito",
                                tint = if (selectedPage in favoriteTitles)
                                    MaterialTheme.colorScheme.primary
                                else
                                    MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (selectedPage == null) BottomNav(nav, language)
        }
            ) { padding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.84f))
                ) {
        if (selectedPage != null) {
            ArticleScreen(
                title = selectedPage!!,
                repository = repository,
                context = context,
                darkTheme = darkTheme,
                modifier = Modifier.fillMaxSize(),
                onOpen = { selectedPage = it }
            )
        } else {
            NavHost(
                navController = nav,
                startDestination = AppDestination.Home.route,
                modifier = Modifier.fillMaxSize()
            ) {
                composable(AppDestination.Home.route) {
                    ArticleScreen("Página principal", repository, context, darkTheme, Modifier.fillMaxSize()) {
                        selectedPage = it
                    }
                }
                composable(AppDestination.Categories.route) {
                    CategoriesScreen(repository, language) { selectedPage = it }
                }
                composable(AppDestination.Favorites.route) {
                    SavedScreen(context, "favorites", language) { selectedPage = it }
                }
                composable(AppDestination.History.route) {
                    SavedScreen(context, "history", language) { selectedPage = it }
                }
                composable(AppDestination.Search.route) {
                    SearchScreen(repository, language) { selectedPage = it }
                }
                composable(AppDestination.About.route) {
                    AboutScreen(language)
                }
            }
            update?.let { available ->
                AlertDialog(
                    onDismissRequest = { update = null },
                    title = { Text(if (language == "pt") "Atualização disponível" else "Update available") },
                    text = { Text("${available.tag}\n\n${if (language == "pt") "Baixar e verificar o SHA-256 antes de instalar?" else "Download and verify SHA-256 before installing?"}") },
                    confirmButton = {
                        Button(onClick = {
                            scope.launch {
                                try {
                                    downloadedUpdate = AppUpdateRepository(context).downloadVerified(available)
                                } catch (_: Exception) {
                                    Toast.makeText(context, "Falha ao validar atualização.", Toast.LENGTH_LONG).show()
                                    update = null
                                }
                            }
                        }) { Text(if (language == "pt") "Baixar" else "Download") }
                    },
                    dismissButton = {
                        TextButton(onClick = { update = null }) { Text(if (language == "pt") "Depois" else "Later") }
                    }
                )
            }
            downloadedUpdate?.let { apk ->
                AlertDialog(
                    onDismissRequest = { downloadedUpdate = null },
                    title = { Text(if (language == "pt") "Instalar atualização?" else "Install update?") },
                    text = { Text(if (language == "pt") "O APK foi baixado e o SHA-256 foi confirmado." else "The APK was downloaded and SHA-256 was verified.") },
                    confirmButton = {
                        Button(onClick = {
                            AppUpdateInstaller.install(context, apk)
                            downloadedUpdate = null
                            update = null
                        }) { Text(if (language == "pt") "Instalar" else "Install") }
                    },
                    dismissButton = {
                        TextButton(onClick = { downloadedUpdate = null }) { Text(if (language == "pt") "Cancelar" else "Cancel") }
                    }
                )
            }
        }
                }
            }
        }
    }
}

@Composable
private fun BottomNav(nav: NavHostController, language: String) {
    val items = listOf(
        AppDestination.Home to (if (language == "pt") "Início" else "Home"),
        AppDestination.Categories to (if (language == "pt") "Categorias" else "Categories"),
        AppDestination.Search to (if (language == "pt") "Busca" else "Search"),
        AppDestination.Favorites to (if (language == "pt") "Favoritos" else "Favorites"),
        AppDestination.History to (if (language == "pt") "Histórico" else "History")
    )
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)) {
        items.forEach { (destination, label) ->
            NavigationBarItem(
                selected = false,
                onClick = { nav.navigate(destination.route) },
                icon = {
                    Icon(
                        when (destination) {
                            AppDestination.Home -> Icons.Filled.Home
                            AppDestination.Categories -> Icons.Filled.Category
                            AppDestination.Search -> Icons.Filled.Search
                            AppDestination.Favorites -> Icons.Filled.Favorite
                            else -> Icons.Filled.History
                        },
                        contentDescription = label
                    )
                },
                label = { Text(label) }
            )
        }
    }
}

@Composable
private fun ArticleScreen(
    title: String,
    repository: WikiRepository,
    context: Context,
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
    onOpen: (String) -> Unit
) {
    var page by remember(title) { mutableStateOf<WikiPage?>(null) }
    var error by remember(title) { mutableStateOf<String?>(null) }
    LaunchedEffect(title) {
        try {
            page = repository.parsePage(title)
            val prefs = context.getSharedPreferences("wiki_gla", Context.MODE_PRIVATE)
            val history = prefs.getStringSet("history", emptySet())?.toMutableSet().orEmpty()
            prefs.edit().putStringSet("history", (history + title).take(50).toSet()).apply()
        } catch (e: Exception) {
            error = e.message
        }
    }
    Box(modifier.fillMaxSize()) {
        page?.let { WikiWebView(it, darkTheme, onOpen) }
        if (page == null) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (error == null) CircularProgressIndicator()
                else Text(error ?: "Erro")
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun WikiWebView(page: WikiPage, darkTheme: Boolean, onOpen: (String) -> Unit) {
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            WebView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                settings.javaScriptEnabled = false
                settings.builtInZoomControls = true
                settings.displayZoomControls = false
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                        val uri = request.url
                        val allowed = uri.scheme == "https" && uri.host == "wiki.gla.com.br"
                        if (!allowed) return true
                        val internalTitle = uri.path?.removePrefix("/")?.replace("_", " ")
                        if (!internalTitle.isNullOrBlank()) onOpen(internalTitle)
                        return true
                    }
                }
            }
        },
        update = { webView ->
            val pageBg = if (darkTheme) "#222529" else "#ECF0F4"
            val pageText = if (darkTheme) "#CFCCC5" else "#1E2226"
            val heading = if (darkTheme) "#E2DFD8" else "#16202C"
            val link = if (darkTheme) "#86B0D8" else "#1D5CA8"
            val panel = if (darkTheme) "#2A2E33" else "#DFE6EE"
            val border = if (darkTheme) "#3A3F45" else "#AEBBC6"
            val css = """
                <style>
                html,body{background:$pageBg;color:$pageText}
                body{margin:12px;font-family:Roboto,Arial,sans-serif;font-size:16px;line-height:1.55}
                img{max-width:100%!important;height:auto!important}
                table{display:block;max-width:100%;overflow-x:auto;border-collapse:collapse;background:$panel}
                th,td{border:1px solid $border;padding:6px}
                a{color:$link} h1,h2,h3,h4,h5,h6{color:$heading}
                .infobox{max-width:100%!important}
                .gla-explore__link{position:relative;display:block!important}
                .gla-explore__link>span:last-child{position:absolute;left:0;right:0;bottom:0;padding:7px 8px;background:#1b2430;color:#fff!important;font-weight:700}
                </style>
            """.trimIndent()
            val html = "<html><head><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">$css</head><body>${page.html}</body></html>"
            webView.loadDataWithBaseURL(page.baseUrl, html, "text/html", "UTF-8", null)
        }
    )
}

@Composable
private fun CategoriesScreen(repository: WikiRepository, language: String, onOpen: (String) -> Unit) {
    var categories by remember { mutableStateOf<List<String>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        try {
            categories = repository.categories()
        } finally {
            loading = false
        }
    }
    if (loading) CircularProgressIndicator()
    else LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(categories) { category ->
            Card(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                onClick = { onOpen("Categoria:$category") }
            ) { Text(category, modifier = Modifier.padding(16.dp)) }
        }
    }
}

@Composable
private fun SearchScreen(repository: WikiRepository, language: String, onOpen: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<String>>(emptyList()) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(if (language == "pt") "Buscar na wiki" else "Search the wiki") }
        )
        Button(onClick = {
            scope.launch {
                results = repository.search(query)
            }
        }) { Text(if (language == "pt") "Buscar" else "Search") }
        LazyColumn {
            items(results) { title ->
                Card(onClick = { onOpen(title) }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Text(title, modifier = Modifier.padding(16.dp))
                }
            }
        }
    }
}

@Composable
private fun SavedScreen(context: Context, key: String, language: String, onOpen: (String) -> Unit) {
    val prefs = remember { context.getSharedPreferences("wiki_gla", Context.MODE_PRIVATE) }
    var items by remember {
        mutableStateOf(prefs.getStringSet(key, emptySet())?.toList().orEmpty())
    }
    if (items.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(if (language == "pt") "Nenhum item salvo" else "No saved items")
        }
    } else {
        LazyColumn {
            items(items) { title ->
                Card(onClick = { onOpen(title) }, modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                    Text(title, modifier = Modifier.padding(16.dp))
                }
            }
        }
    }
}

@Composable
private fun AboutScreen(language: String) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Image(painterResource(R.drawable.gla_logo), contentDescription = null)
        Text(
            if (language == "pt")
                "Wiki GLA\n\nAplicativo não oficial da comunidade, criado para facilitar o acesso à Wiki GLA."
            else
                "GLA Wiki\n\nCommunity application created to make access to GLA Wiki easier.",
            style = MaterialTheme.typography.bodyLarge
        )
        Text(
            if (language == "pt")
                "Créditos: equipe da Wiki GLA e da comunidade Grand Line Adventures."
            else
                "Credits: GLA Wiki team and Grand Line Adventures community.",
            style = MaterialTheme.typography.titleMedium
        )
    }
}
