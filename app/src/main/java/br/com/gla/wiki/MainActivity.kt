package br.com.gla.wiki

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.util.Base64
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.compose.currentBackStackEntryAsState
import br.com.gla.wiki.data.WikiPage
import br.com.gla.wiki.data.WikiRepository
import br.com.gla.wiki.data.SyncWorker
import br.com.gla.wiki.ui.WikiBackground
import br.com.gla.wiki.ui.WikiTheme
import br.com.gla.wiki.navigation.popArticle
import br.com.gla.wiki.navigation.pushArticle
import br.com.gla.wiki.ui.opening.OpeningAnimation
import br.com.gla.wiki.ui.opening.shouldShowOpeningAnimation
import br.com.gla.wiki.ui.settings.SettingsViewModel
import br.com.gla.wiki.ui.settings.shouldShowStartupAppUpdateFlow
import br.com.gla.wiki.update.AppUpdateInstaller
import br.com.gla.wiki.update.GitHubAppUpdater
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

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
            val settingsViewModel: SettingsViewModel = viewModel {
                SettingsViewModel(GitHubAppUpdater(applicationContext), BuildConfig.VERSION_NAME)
            }
            val updateState by settingsViewModel.uiState.collectAsStateWithLifecycle()
            val showOpeningAnimation = shouldShowOpeningAnimation(
                isNewActivityInstance = savedInstanceState == null,
                isLauncherLaunch = intent.action == Intent.ACTION_MAIN &&
                    intent.hasCategory(Intent.CATEGORY_LAUNCHER),
                animationsEnabled = Settings.Global.getFloat(
                    contentResolver,
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1f,
                ) != 0f,
            )
            var openingAnimationState by rememberSaveable {
                mutableIntStateOf(
                    if (showOpeningAnimation) OPENING_NOT_STARTED else OPENING_FINISHED,
                )
            }
            Box(modifier = androidx.compose.ui.Modifier.fillMaxSize()) {
                WikiApp(applicationContext, this@MainActivity)
                if (openingAnimationState != OPENING_FINISHED ||
                    updateState.shouldShowStartupAppUpdateFlow
                ) {
                    OpeningAnimation(
                        skipEntrance = openingAnimationState == OPENING_RUNNING ||
                            !showOpeningAnimation,
                        animateIcon = showOpeningAnimation,
                        checkingUpdates = updateState.isAppUpdateChecking,
                        update = updateState.appUpdate.takeIf {
                            updateState.shouldShowStartupAppUpdateFlow
                        },
                        isDownloadingUpdate = updateState.isAppUpdateDownloading,
                        downloadProgress = updateState.appUpdateDownloadProgress,
                        downloadedFile = updateState.appUpdateDownloadedFile.takeIf {
                            updateState.shouldShowStartupAppUpdateFlow
                        },
                        updateMessage = updateState.appUpdateMessage,
                        isUpdateError = updateState.isAppUpdateError,
                        shouldHoldForUpdate = updateState.shouldShowStartupAppUpdateFlow,
                        onDownloadUpdate = {
                            updateState.appUpdate?.let(settingsViewModel::downloadAppUpdate)
                        },
                        onDismissUpdate = settingsViewModel::dismissAppUpdatePrompt,
                        onInstallUpdate = ::installAppUpdate,
                        onStarted = {
                            if (openingAnimationState == OPENING_NOT_STARTED) {
                                openingAnimationState = OPENING_RUNNING
                            }
                        },
                        onFinished = { openingAnimationState = OPENING_FINISHED },
                    )
                }
            }
        }
    }

    private fun installAppUpdate(apkFile: java.io.File) {
        try {
            AppUpdateInstaller.install(this, apkFile)
        } catch (error: Exception) {
            android.util.Log.w(TAG, "Could not open update installer.", error)
        }
    }

    private companion object {
        const val OPENING_NOT_STARTED = 0
        const val OPENING_RUNNING = 1
        const val OPENING_FINISHED = 2
        const val TAG = "WikiGlaUpdate"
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
    var pageStack by remember { mutableStateOf<List<String>>(emptyList()) }
    val selectedPage = pageStack.lastOrNull()
    BackHandler(enabled = pageStack.isNotEmpty()) {
        pageStack = popArticle(pageStack)
    }
    var menuExpanded by remember { mutableStateOf(false) }
    var favoriteTitles by remember {
        mutableStateOf(prefs.getStringSet("favorites", emptySet())?.toSet().orEmpty())
    }
    val title = selectedPage ?: if (language == "pt") "Wiki GLA" else "GLA Wiki"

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
        colorScheme = if (darkTheme) WikiTheme.Dark else WikiTheme.Light,
        typography = WikiTheme.Typography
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
                title = {
                    Text(
                        title,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    if (selectedPage != null) {
                        IconButton(onClick = { pageStack = popArticle(pageStack) }) {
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
                    if (selectedPage == null) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(24.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.82f))
                        ) {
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
                            }) {
                                Text(if (language == "pt") "🇧🇷 PT" else "🇺🇸 EN")
                            }
                        }
                        IconButton(onClick = { nav.navigate(AppDestination.About.route) }) {
                            Icon(Icons.Filled.Info, contentDescription = if (language == "pt") "Sobre" else "About")
                        }
                    } else {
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
                        Box {
                            IconButton(onClick = { menuExpanded = true }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "Mais opções")
                            }
                            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                DropdownMenuItem(
                                    text = { Text(if (darkTheme) "Tema claro" else "Tema escuro") },
                                    onClick = {
                                        darkTheme = !darkTheme
                                        prefs.edit().putString("theme", if (darkTheme) "dark" else "light").apply()
                                        menuExpanded = false
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(if (snowEnabled) "Desligar neve" else "Ligar neve") },
                                    onClick = {
                                        snowEnabled = !snowEnabled
                                        prefs.edit().putBoolean("snow_enabled", snowEnabled).apply()
                                        menuExpanded = false
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(if (language == "pt") "English" else "Português") },
                                    onClick = {
                                        language = if (language == "pt") "en" else "pt"
                                        prefs.edit().putString("language", language).apply()
                                        menuExpanded = false
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(if (language == "pt") "Sobre" else "About") },
                                    onClick = {
                                        pageStack = popArticle(pageStack)
                                        nav.navigate(AppDestination.About.route)
                                        menuExpanded = false
                                    },
                                )
                            }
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
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.88f))
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                                RoundedCornerShape(18.dp)
                            )
                ) {
        if (pageStack.isNotEmpty()) {
            Box(modifier = Modifier.fillMaxSize()) {
                pageStack.forEachIndexed { index, pageTitle ->
                    val active = index == pageStack.lastIndex
                    ArticleScreen(
                        title = pageTitle,
                        repository = repository,
                        context = context,
                        darkTheme = darkTheme,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = if (active) 1f else 0f }
                            .zIndex(index.toFloat()),
                        onOpen = { pageStack = pushArticle(pageStack, it) },
                        active = active,
                    )
                }
            }
        } else {
            NavHost(
                navController = nav,
                startDestination = AppDestination.Home.route,
                modifier = Modifier.fillMaxSize()
            ) {
                composable(AppDestination.Home.route) {
                    HomeScreen(
                        repository = repository,
                        context = context,
                        language = language,
                        darkTheme = darkTheme,
                        onOpen = { pageStack = pushArticle(pageStack, it) },
                    )
                }
                composable(AppDestination.Categories.route) {
                    CategoriesScreen(repository, language) {
                        pageStack = pushArticle(pageStack, it)
                    }
                }
                composable(AppDestination.Favorites.route) {
                    SavedScreen(context, "favorites", language) {
                        pageStack = pushArticle(pageStack, it)
                    }
                }
                composable(AppDestination.History.route) {
                    SavedScreen(context, "history", language) {
                        pageStack = pushArticle(pageStack, it)
                    }
                }
                composable(AppDestination.Search.route) {
                    SearchScreen(repository, language) {
                        pageStack = pushArticle(pageStack, it)
                    }
                }
                composable(AppDestination.About.route) {
                    AboutScreen(language)
                }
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
    val backStackEntry by nav.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)) {
        items.forEach { (destination, label) ->
            NavigationBarItem(
                selected = currentRoute == destination.route,
                onClick = { nav.navigate(destination.route) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primary
                ),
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
    active: Boolean = true,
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
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.builtInZoomControls = true
                settings.displayZoomControls = false
                webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                        consoleMessage?.let {
                            android.util.Log.d(
                                "WikiWebView",
                                "${it.sourceId()}:${it.lineNumber()} ${it.message()}",
                            )
                        }
                        return true
                    }
                }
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
            val solidFont = Base64.encodeToString(
                webView.context.assets.open("fontawesome/fa-solid-900.woff2").use { it.readBytes() },
                Base64.NO_WRAP,
            )
            val brandsFont = Base64.encodeToString(
                webView.context.assets.open("fontawesome/fa-brands-400.woff2").use { it.readBytes() },
                Base64.NO_WRAP,
            )
            val css = """
                <style>
                @font-face{font-family:'Font Awesome 6 Free';font-style:normal;font-weight:900;font-display:block;src:url(data:font/woff2;base64,$solidFont) format('woff2')}
                @font-face{font-family:'Font Awesome 6 Brands';font-style:normal;font-weight:400;font-display:block;src:url(data:font/woff2;base64,$brandsFont) format('woff2')}
                .fa-solid,.fas{font-family:'Font Awesome 6 Free'!important;font-weight:900!important}
                .fa-brands,.fab{font-family:'Font Awesome 6 Brands'!important;font-weight:400!important}
                .fa-download:before{content:'\\f019'}
                .fa-discord:before{content:'\\f392'}
                .fa-heart:before{content:'\\f004'}
                .fa-youtube:before{content:'\\f167'}
                .fa-tiktok:before{content:'\\e07b'}
                .fa-instagram:before{content:'\\f16d'}
                .fa-magnifying-glass:before,.fa-search:before{content:'\\f002'}
                html,body{background:$pageBg!important;color:$pageText!important}
                body{margin:12px;font-family:'Noto Sans','Segoe UI',sans-serif;font-size:15px;line-height:1.7}
                img{max-width:100%!important;height:auto!important}
                table{display:block;max-width:100%;overflow-x:auto;border-collapse:collapse;background:$panel}
                th,td{border:1px solid $border;padding:6px}
                a{color:$link} h1,h2,h3,h4,h5,h6{color:$heading}
                .infobox{max-width:100%!important}
                .gla-home-v4{background:$pageBg!important;color:$pageText!important;font-family:'Noto Sans','Segoe UI',sans-serif!important}
                .gla-home-v4 :is(h1,h2,h3,.gla-sec__title){color:$heading!important}
                .gla-home-v4 a,.gla-home-v4 a:visited{color:$link!important}
                .gla-home-v4 .gla-sec__title{display:flex;align-items:center;gap:12px;font-size:18px;font-weight:700;border:0}
                .gla-home-v4 .gla-sec__title::after{content:'';height:1px;flex:1;background:$border}
                .gla-home-v4 .gla-shortcuts{display:grid!important;grid-template-columns:repeat(3,minmax(0,1fr));gap:8px!important;width:100%!important}
                .gla-home-v4 .gla-shortcuts a{display:flex!important;align-items:center!important;justify-content:flex-start!important;min-height:48px!important;padding:8px 10px!important;border:1px solid $border!important;border-radius:10px!important;background:$panel!important;color:$link!important;font-weight:600!important}
                .gla-home-v4 .gla-shortcuts i,.gla-home-v4 .gla-shortcut__support-icon{color:$link!important}
                .gla-home-v4 .gla-shortcuts i{display:inline-flex!important;align-items:center!important;justify-content:center!important;width:18px!important;height:18px!important;font-size:16px!important;font-style:normal!important}
                .gla-home-v4 .gla-shortcut__support-icon{display:block!important;width:18px!important;height:18px!important;background:$link!important;mask:url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 24 24' fill='none' stroke='black' stroke-width='2' stroke-linecap='round'%3E%3Ccircle cx='12' cy='12' r='9'/%3E%3Ccircle cx='12' cy='12' r='4.5'/%3E%3Cpath d='m5.64 5.64 3.18 3.18m6.36 6.36 3.18 3.18m0-12.72-3.18 3.18m-6.36 6.36-3.18 3.18'/%3E%3C/svg%3E") center/contain no-repeat!important}
                .gla-home-v4 .gla-shortcuts a{overflow:visible!important}
                .gla-home-v4 .gla-search form{height:52px!important;border:1px solid $border!important;border-radius:14px!important;background:$panel!important}
                .gla-home-v4 .gla-search{display:none!important}
                .gla-home-v4 .gla-search input[type=search]{color:$pageText!important;background:transparent!important}
                .gla-home-v4 .gla-search input[type=search]::placeholder{color:$pageText!important;opacity:.65}
                .gla-home-v4 .gla-search__icon{display:flex!important;align-items:center!important;justify-content:center!important;color:$link!important}
                .gla-home-v4 .gla-search__icon i{display:inline-flex!important;font-style:normal!important}
                html[data-gla-lang="pt"] .gla-i18n-pane[data-lang="en"]{display:none!important}
                html[data-gla-lang="en"] .gla-i18n-pane[data-lang="pt"]{display:none!important}
                .gla-home-v4 .gla-explore{display:grid!important;grid-template-columns:repeat(2,minmax(0,1fr))!important;gap:14px!important}
                .gla-home-v4 .gla-explore__link{display:block!important;position:relative!important;padding:0!important;background:transparent!important}
                .gla-home-v4 .gla-pg-card{display:block!important;width:100%!important;aspect-ratio:16/10!important;border-radius:10px!important;overflow:hidden!important;background:$panel!important}
                .gla-home-v4 .gla-explore__link>span:last-child{display:block!important;position:static!important;padding:8px 2px 0!important;background:transparent!important;color:$pageText!important;font-weight:600!important}
                </style>
            """.trimIndent()
            val language = webView.context.getSharedPreferences("wiki_gla", android.content.Context.MODE_PRIVATE)
                .getString("language", "pt") ?: "pt"
            val html = "<html lang=\"${if (language == "en") "en" else "pt-BR"}\" data-gla-lang=\"$language\"><head><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\"><script>try{localStorage.setItem('glaLang','$language');}catch(e){}</script>$css</head><body>${page.html}</body></html>"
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
private fun HomeScreen(
    repository: WikiRepository,
    context: Context,
    language: String,
    darkTheme: Boolean,
    onOpen: (String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<String>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun runSearch() {
        if (query.isBlank()) return
        loading = true
        error = false
        searched = true
        scope.launch {
            try {
                results = repository.search(query)
            } catch (_: Exception) {
                results = emptyList()
                error = true
            } finally {
                loading = false
            }
        }
    }
    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = {
                query = it
                searched = false
                error = false
                results = emptyList()
            },
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            ),
            label = { Text(if (language == "pt") "Buscar na wiki" else "Search the wiki") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { runSearch() }),
        )
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.padding(12.dp))
        } else if (error) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Não foi possível buscar agora.")
                Button(onClick = ::runSearch) { Text("Tentar novamente") }
            }
        } else if (searched && results.isEmpty()) {
            Text("Nada encontrado", modifier = Modifier.padding(12.dp))
        } else if (results.isNotEmpty()) {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(results) { title ->
                    Card(
                        onClick = { onOpen(title) },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                    ) { Text(title, modifier = Modifier.padding(16.dp)) }
                }
            }
        } else {
            ArticleScreen(
                title = "Página principal",
                repository = repository,
                context = context,
                darkTheme = darkTheme,
                modifier = Modifier.weight(1f),
                onOpen = onOpen,
            )
        }
    }
}

@Composable
private fun SearchScreen(repository: WikiRepository, language: String, onOpen: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<String>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun runSearch() {
        if (query.isBlank()) return
        loading = true
        error = false
        searched = true
        scope.launch {
            try {
                results = repository.search(query)
            } catch (_: Exception) {
                results = emptyList()
                error = true
            } finally {
                loading = false
            }
        }
    }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = {
                Icon(Icons.Filled.Search, contentDescription = null)
            },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline
            ),
            label = { Text(if (language == "pt") "Buscar na wiki" else "Search the wiki") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { runSearch() }),
        )
        Button(onClick = ::runSearch) { Text(if (language == "pt") "Buscar" else "Search") }
        if (loading) {
            CircularProgressIndicator()
        } else if (error) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (language == "pt") "Não foi possível buscar agora." else "The search could not be completed.")
                Button(onClick = ::runSearch) { Text(if (language == "pt") "Tentar novamente" else "Try again") }
            }
        } else if (searched && results.isEmpty()) {
            Text(if (language == "pt") "Nada encontrado" else "No results")
        } else {
            LazyColumn {
                items(results) { title ->
                    Card(onClick = { onOpen(title) }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Text(title, modifier = Modifier.padding(16.dp))
                    }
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
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        Image(
            painterResource(R.drawable.gla_logo),
            contentDescription = "Logo Wiki GLA",
            modifier = Modifier.size(96.dp)
        )
        Text(
            if (language == "pt") "Wiki GLA" else "GLA Wiki",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            "v${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            if (language == "pt")
                "Aplicativo não oficial da comunidade, criado para facilitar o acesso à Wiki GLA."
            else
                "Community application created to make access to GLA Wiki easier.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            if (language == "pt")
                "Créditos: equipe da Wiki GLA e da comunidade Grand Line Adventures."
            else
                "Credits: GLA Wiki team and Grand Line Adventures community.",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
    }
}
