package br.com.gla.wiki

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.util.Base64
import android.graphics.BitmapFactory
import android.text.Html
import android.text.Spanned
import android.graphics.Typeface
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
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
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material.icons.filled.Menu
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
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.FilterChip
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
import br.com.gla.wiki.data.WikiSearchPage
import br.com.gla.wiki.data.WikiSearchResult
import br.com.gla.wiki.data.CategoryMember
import br.com.gla.wiki.data.SidebarGroup
import br.com.gla.wiki.data.SidebarItem
import br.com.gla.wiki.data.languageFallbackWarning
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

private enum class SearchFilter(val label: String, val namespace: String?) {
    CONTENT("Páginas de conteúdo", "0"),
    MEDIA("Multimídia", "6"),
    ALL("Tudo", null),
    ADVANCED("Avançado", "0|6|14"),
}

private fun searchSnippet(snippet: String): AnnotatedString {
    val spanned = Html.fromHtml(snippet, Html.FROM_HTML_MODE_LEGACY)
    val builder = AnnotatedString.Builder(spanned.toString())
    val spans = spanned.getSpans(0, spanned.length, android.text.style.StyleSpan::class.java)
    spans.forEach { span ->
        if (span.style and Typeface.BOLD != 0) {
            builder.addStyle(
                SpanStyle(fontWeight = FontWeight.Bold),
                spanned.getSpanStart(span),
                spanned.getSpanEnd(span),
            )
        }
    }
    return builder.toAnnotatedString()
}

private fun formatSearchTimestamp(timestamp: String): String =
    timestamp.substringBefore("T").ifBlank { "" }

private fun formatSearchSize(bytes: Long): String =
    if (bytes <= 0L) "" else "$bytes B"

private fun wikiSvgIconCss(color: String): String {
    fun icon(path: String, width: Int, height: Int): String {
        val svg = """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 $width $height"><path fill="$color" d="$path"/></svg>"""
        return Base64.encodeToString(svg.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
    }
    fun rule(selector: String, path: String, width: Int, height: Int): String =
        "$selector{background-image:url(\"data:image/svg+xml;base64,${icon(path,width,height)}\")!important}"
    val download = "M288 32c0-17.7-14.3-32-32-32s-32 14.3-32 32V274.7l-73.4-73.4c-12.5-12.5-32.8-12.5-45.3 0s-12.5 32.8 0 45.3l128 128c12.5 12.5 32.8 12.5 45.3 0l128-128c12.5-12.5 12.5-32.8 0-45.3s-32.8-12.5-45.3 0L288 274.7V32zM64 352c-35.3 0-64 28.7-64 64v32c0 35.3 28.7 64 64 64H448c35.3 0 64-28.7 64-64V416c0-35.3-28.7-64-64-64H346.5l-45.3 45.3c-25 25-65.5 25-90.5 0L165.5 352H64zm368 56a24 24 0 1 1 0 48 24 24 0 1 1 0-48z"
    val discord = "M524.531,69.836a1.5,1.5,0,0,0-.764-.7A485.065,485.065,0,0,0,404.081,32.03a1.816,1.816,0,0,0-1.923,.91,337.461,337.461,0,0,0-14.9,30.6,447.311,447.311,0,0,0-134.44,0,309.57,309.57,0,0,0-15.145-30.6,1.89,1.89,0,0,0-1.924-.91A483.2,483.2,0,0,0,116.4,69.136a1.712,1.712,0,0,0-.788,.676C39.068,183.651,18.186,294.69,28.43,404.354a2.016,2.016,0,0,0,.765,1.377A486.041,486.041,0,0,0,146.29,450.5a1.9,1.9,0,0,0,2.06-.676,348.5,348.5,0,0,0,29.13-47.3,1.865,1.865,0,0,0-1.023-2.6,321.16,321.16,0,0,1-48.4-23.14,1.878,1.878,0,0,1-.185-3.113,251.2,251.2,0,0,0,9.56-7.58,1.8,1.8,0,0,1,1.867-.207,346.5,346.5,0,0,0,294.12,0,1.8,1.8,0,0,1,1.89,.205,242.3,242.3,0,0,0,9.56,7.58,1.88,1.88,0,0,1-.18,3.113,302.2,302.2,0,0,1-48.4,23.14,1.864,1.864,0,0,0-1.02,2.6,392.4,392.4,0,0,0,29.13,47.3,1.9,1.9,0,0,0,2.06,.676A485.563,485.563,0,0,0,610.8,405.731a1.97,1.97,0,0,0,.765-1.377C623.157,278.8,590.67,169.6,524.531,69.836ZM222.491,337.3c-29.1,0-52.92-26.73-52.92-59.6s23.4-59.6,52.92-59.6c29.75,0,53.42,26.73,52.92,59.6C275.411,310.57,252.1,337.3,222.491,337.3Zm195.018,0c-29.1,0-52.92-26.73-52.92-59.6s23.4-59.6,52.92-59.6c29.75,0,53.42,26.73,52.92,59.6C470.429,310.57,447.21,337.3,417.509,337.3Z"
    val heart = "M47.6 300.4L228.3 469.1c7.5 7 17.4 10.9 27.7 10.9s20.2-3.9 27.7-10.9L464.4 300.4c30.4-28.3 47.6-68 47.6-109.5v-5.8c0-69.9-50.5-129.5-119.4-141C336.6 36.2 290.3 51.3 256 85.3 221.7 51.3 175.4 36.2 119.4 44.1 50.5 55.5 0 115.1 0 185v5.8c0 41.5 17.2 81.2 47.6 109.6z"
    val youtube = "M549.655 124.083c-6.281-23.65-24.787-42.276-48.284-48.597C458.781 64 288 64 288 64S117.22 64 74.629 75.486c-23.497 6.321-42.003 24.947-48.284 48.597C16 164.8 16 256 16 256s0 91.2 10.345 131.917c6.281 23.65 24.787 42.276 48.284 48.597C117.22 448 288 448 288 448s170.78 0 213.371-11.486c23.497-6.321 42.003-24.947 48.284-48.597C560 347.2 560 256 560 256s0-91.2-10.345-131.917zM232 336V176l142 80-142 80z"
    val tiktok = "M448,209.91a210.06,210.06,0,0,1-122.77-39.25V349.38A162.55,162.55,0,1,1,185,188.5V266.9a85.33,85.33,0,1,0,56.3,80.11V0h85.2A125.1,125.1,0,0,0,448,125.1Z"
    val instagram = "M224.1 141c-63.6 0-114.9 51.3-114.9 114.9S160.5 370.8 224.1 370.8 339 319.5 339 255.9 287.7 141 224.1 141zm0 189.6c-41.1 0-74.7-33.5-74.7-74.7s33.5-74.7 74.7-74.7 74.7 33.5 74.7 74.7-33.6 74.7-74.7 74.7zm146.4-194.3c0 14.9-12 26.8-26.8 26.8-14.9 0-26.8-12-26.8-26.8s12-26.8 26.8-26.8 26.8 12 26.8 26.8zm76.1 27.2c-1.7-35.9-9.9-67.7-36.2-93.9-26.2-26.2-58-34.4-93.9-36.2-37-2.1-147.9-2.1-184.9 0-35.8 1.7-67.6 9.9-93.9 36.1S7.5 80.1 5.7 116c-2.1 37-2.1 147.9 0 184.9 1.7 35.9 9.9 67.7 36.2 93.9s58 34.4 93.9 36.2c37 2.1 147.9 2.1 184.9 0 35.9-1.7 67.7-9.9 93.9-36.2 26.2-26.2 34.4-58 36.2-93.9 2.1-37 2.1-147.8 0-184.8zM398.8 388c-7.8 19.6-22.9 34.7-42.6 42.6-29.5 11.7-99.5 9-132.1 9s-102.7 2.6-132.1-9c-19.6-7.8-34.7-22.9-42.6-42.6-11.7-29.5-9-99.5-9-132.1s-2.6-102.7 9-132.1c7.8-19.6 22.9-34.7 42.6-42.6 29.5-11.7 99.5-9 132.1-9s102.7-2.6 132.1-9c19.6 7.8 34.7 22.9 42.6 42.6 11.7 29.5 9 99.5 9 132.1s2.7 102.7-9 132.1z"
    return listOf(
        rule(".gla-home-v4 .gla-shortcuts .fa-download", download, 512, 512),
        rule(".gla-home-v4 .gla-shortcuts .fa-discord", discord, 640, 512),
        rule(".gla-home-v4 .gla-shortcuts .fa-heart", heart, 512, 512),
        rule(".gla-home-v4 .gla-shortcuts .fa-youtube", youtube, 576, 512),
        rule(".gla-home-v4 .gla-shortcuts .fa-tiktok", tiktok, 448, 512),
        rule(".gla-home-v4 .gla-shortcuts .fa-instagram", instagram, 448, 512),
    ).joinToString("")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WikiApp(context: Context, activity: ComponentActivity) {
    val nav = rememberNavController()
    val repository = remember { WikiRepository(context) }
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val prefs = remember { context.getSharedPreferences("wiki_gla", Context.MODE_PRIVATE) }
    var language by remember { mutableStateOf(prefs.getString("language", "pt") ?: "pt") }
    var darkTheme by remember { mutableStateOf(prefs.getString("theme", "dark") != "light") }
    var snowEnabled by remember { mutableStateOf(prefs.getBoolean("snow_enabled", true)) }
    var pageStack by remember { mutableStateOf<List<String>>(emptyList()) }
    val selectedPage = pageStack.lastOrNull()
    var sidebarGroups by remember { mutableStateOf<List<SidebarGroup>>(emptyList()) }
    LaunchedEffect(language) {
        sidebarGroups = repository.sidebar(language)
    }
    BackHandler(enabled = drawerState.isOpen || pageStack.isNotEmpty()) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            pageStack = popArticle(pageStack)
        }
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
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = drawerState.isOpen,
            drawerContent = {
                SidebarDrawer(
                    context = context,
                    groups = sidebarGroups,
                    darkTheme = darkTheme,
                    language = language,
                    onTheme = {
                        darkTheme = !darkTheme
                        prefs.edit().putString("theme", if (darkTheme) "dark" else "light").apply()
                    },
                    onLanguage = {
                        language = if (language == "pt") "en" else "pt"
                        prefs.edit().putString("language", language).apply()
                    },
                    onItem = { target ->
                        scope.launch { drawerState.close() }
                        val uri = Uri.parse(target)
                        if ((target.startsWith("http://") || target.startsWith("https://")) &&
                            uri.host != "wiki.gla.com.br"
                        ) {
                            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                        } else {
                            val internalTitle = if (uri.host == "wiki.gla.com.br") {
                                uri.path?.removePrefix("/")?.replace("_", " ").orEmpty()
                            } else {
                                target
                            }
                            if (internalTitle.isNotBlank()) pageStack = pushArticle(pageStack, internalTitle)
                        }
                    },
                )
            },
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
                    Row {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Filled.Menu, contentDescription = "Abrir menu")
                        }
                        if (selectedPage != null) {
                            IconButton(onClick = { pageStack = popArticle(pageStack) }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                            }
                        }
                    }
                },
                actions = {
                    if (selectedPage == null) {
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
                                    leadingIcon = {
                                        Icon(
                                            painterResource(if (darkTheme) R.drawable.ic_sun else R.drawable.ic_moon),
                                            contentDescription = if (darkTheme) "Usar tema claro" else "Usar tema escuro",
                                        )
                                    },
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
                        language = language,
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
}

@Composable
private fun BottomNav(nav: NavHostController, language: String) {
    val items = listOf(
        AppDestination.Home to (if (language == "pt") "Início" else "Home"),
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
private fun SidebarDrawer(
    context: Context,
    groups: List<SidebarGroup>,
    darkTheme: Boolean,
    language: String,
    onTheme: () -> Unit,
    onLanguage: () -> Unit,
    onItem: (String) -> Unit,
) {
    ModalDrawerSheet(
        drawerContainerColor = Color(0xFF222529),
        drawerTonalElevation = 0.dp,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Image(
                    painter = painterResource(R.drawable.gla_logo),
                    contentDescription = "Logo Wiki GLA",
                    modifier = Modifier.size(72.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = onTheme) {
                        Icon(
                            painterResource(if (darkTheme) R.drawable.ic_sun else R.drawable.ic_moon),
                            contentDescription = if (darkTheme) "Usar tema claro" else "Usar tema escuro",
                            tint = Color(0xFF86B0D8),
                        )
                    }
                    TextButton(onClick = onLanguage) {
                        Text(if (language == "pt") "🇧🇷 PT" else "🇺🇸 EN", color = Color(0xFF86B0D8))
                    }
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(groups) { group ->
                    SidebarGroupPanel(context, group, onItem)
                }
            }
        }
    }
}

@Composable
private fun SidebarGroupPanel(
    context: Context,
    group: SidebarGroup,
    onItem: (String) -> Unit,
) {
    androidx.compose.material3.Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF2A2E33),
        tonalElevation = 0.dp,
    ) {
        Box {
            SidebarDecoration(context)
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    group.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFF86B0D8),
                )
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.size(8.dp))
                group.items.forEach { item ->
                    TextButton(
                        onClick = { onItem(item.target) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            item.label,
                            modifier = Modifier.fillMaxWidth(),
                            color = Color(0xFF86B0D8),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SidebarDecoration(context: Context) {
    val sprite = remember {
        val file = context.filesDir.resolve("wiki-data/assets/seasonal-sprite.png")
        file.takeIf(java.io.File::exists)?.let { BitmapFactory.decodeFile(it.absolutePath) }
    }
    if (sprite != null) {
        androidx.compose.foundation.Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
        ) {
            val image = sprite.asImageBitmap()
            val rows = listOf(0, 76, 532)
            rows.forEachIndexed { index, sourceY ->
                drawImage(
                    image = image,
                    srcOffset = IntOffset(0, sourceY),
                    srcSize = IntSize(64, 64),
                    dstOffset = IntOffset((size.width - 96f - index * 38f).toInt(), 0),
                    dstSize = IntSize(64, 64),
                )
            }
        }
    }
}

@Composable
private fun ArticleScreen(
    title: String,
    repository: WikiRepository,
    context: Context,
    darkTheme: Boolean,
    language: String,
    modifier: Modifier = Modifier,
    active: Boolean = true,
    onOpen: (String) -> Unit
) {
    if (title.startsWith("Categoria:", ignoreCase = true)) {
        CategoryMembersScreen(
            repository = repository,
            category = title.removePrefix("Categoria:").removePrefix("categoria:"),
            modifier = modifier,
            onOpen = onOpen,
        )
        return
    }
    var page by remember(title) { mutableStateOf<WikiPage?>(null) }
    var error by remember(title) { mutableStateOf<String?>(null) }
    LaunchedEffect(title, language) {
        try {
            page = repository.parsePage(title, language)
            val prefs = context.getSharedPreferences("wiki_gla", Context.MODE_PRIVATE)
            val history = prefs.getStringSet("history", emptySet())?.toMutableSet().orEmpty()
            prefs.edit().putStringSet("history", (history + title).take(50).toSet()).apply()
        } catch (e: Exception) {
            error = e.message
        }
    }
    Box(modifier.fillMaxSize()) {
        page?.let { WikiWebView(it, darkTheme, language, onOpen) }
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
private fun WikiWebView(
    page: WikiPage,
    darkTheme: Boolean,
    language: String,
    onOpen: (String) -> Unit,
) {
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
            val svgIconCss = wikiSvgIconCss(link)
            val css = """
                <style>
                $svgIconCss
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
                .gla-home-v4 .gla-shortcuts i,.gla-home-v4 .gla-shortcut__support-icon{color:$link!important}
                .gla-home-v4 .gla-shortcuts i{display:inline-flex!important;align-items:center!important;justify-content:center!important;width:18px!important;height:18px!important;background-repeat:no-repeat!important;background-position:center!important;background-size:contain!important;font-size:0!important;font-style:normal!important}
                .gla-home-v4 .gla-shortcut__support-icon{display:block!important;width:18px!important;height:18px!important;background:$link!important;mask:url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 24 24' fill='none' stroke='black' stroke-width='2' stroke-linecap='round'%3E%3Ccircle cx='12' cy='12' r='9'/%3E%3Ccircle cx='12' cy='12' r='4.5'/%3E%3Cpath d='m5.64 5.64 3.18 3.18m6.36 6.36 3.18 3.18m0-12.72-3.18 3.18m-6.36 6.36-3.18 3.18'/%3E%3C/svg%3E") center/contain no-repeat!important}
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
                .gla-language-fallback{margin:12px 0;padding:10px 12px;border:1px solid $border;border-radius:10px;background:$panel;color:$pageText;font-size:14px}
                </style>
            """.trimIndent()
            val fallbackWarning = languageFallbackWarning(page.html, language)
                .takeIf(String::isNotBlank)
                ?.let { "<div class=\"gla-language-fallback\">$it</div>" }
                .orEmpty()
            val shortcutGridCss = """
                <style>
                html body .mw-parser-output nav.gla-shortcuts{display:grid!important;grid-template-columns:repeat(2,minmax(0,1fr))!important;gap:8px!important;width:100%!important;align-items:stretch!important}
                html body .mw-parser-output nav.gla-shortcuts>a{display:flex!important;grid-column:auto!important;box-sizing:border-box!important;align-items:center!important;justify-content:flex-start!important;gap:8px!important;width:100%!important;min-width:0!important;max-width:none!important;min-height:48px!important;padding:8px 10px!important;border:1px solid $border!important;border-radius:10px!important;background:$panel!important;color:$link!important;font-weight:600!important;white-space:normal!important;overflow:hidden!important}
                html body .mw-parser-output nav.gla-shortcuts>a>i,html body .mw-parser-output nav.gla-shortcuts>a>.gla-shortcut__support-icon{display:inline-flex!important;flex:0 0 18px!important;align-items:center!important;justify-content:center!important;width:18px!important;height:18px!important}
                html body .mw-parser-output nav.gla-shortcuts>a>span:last-child{display:block!important;min-width:0!important;max-width:100%!important;margin:0!important;overflow-wrap:anywhere!important;text-overflow:clip!important;white-space:normal!important}
                html body .mw-parser-output nav.gla-shortcuts>a:last-child{grid-column:1/-1!important;justify-self:center!important;width:calc(50% - 4px)!important}
                </style>
            """.trimIndent()
            val languageTag = if (language == "en") "en" else "pt-br"
            val runtimeScript = """
                <script>
                (function(){
                  var key='glaLang';
                  var lang='$languageTag';
                  function normalize(v){v=(v||'').toLowerCase();return v.indexOf('en')===0?'en':'pt';}
                  function apply(v){
                    var norm=normalize(v);
                    var root=document.documentElement;
                    root.setAttribute('data-gla-lang',norm);
                    root.lang=norm==='en'?'en':'pt-BR';
                    try{localStorage.setItem(key,norm==='en'?'en':'pt-br');}catch(e){}
                    document.querySelectorAll('.gla-i18n-pane').forEach(function(pane){
                      var paneLang=(pane.getAttribute('data-lang')||'').toLowerCase();
                      pane.hidden=paneLang.indexOf(norm)!==0;
                    });
                  }
                  apply(lang);
                  window.glaLang={
                    STORAGE_KEY:key,
                    getStored:function(){return lang;},
                    getNorm:function(){return normalize(document.documentElement.getAttribute('data-gla-lang'));},
                    getWidgetLang:function(){return this.getNorm();},
                    applyLang:apply
                  };
                  if(document.readyState==='loading'){document.addEventListener('DOMContentLoaded',function(){apply(lang);});}
                })();
                </script>
            """.trimIndent()
            val html = "<html lang=\"${if (language == "en") "en" else "pt-BR"}\" data-gla-lang=\"$language\"><head><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">$runtimeScript$css</head><body>$fallbackWarning${page.html}$shortcutGridCss</body></html>"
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
    var searchPage by remember { mutableStateOf<WikiSearchPage?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf(SearchFilter.CONTENT) }
    var offset by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    fun runSearch(nextOffset: Int = 0) {
        if (query.isBlank()) return
        offset = nextOffset
        loading = true
        error = false
        searched = true
        scope.launch {
            try {
                searchPage = repository.search(query, filter.namespace, offset)
            } catch (_: Exception) {
                searchPage = null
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
                searchPage = null
            },
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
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
        } else if (searched) {
            SearchResultList(
                page = searchPage,
                filter = filter,
                offset = offset,
                onFilter = {
                    filter = it
                    runSearch(0)
                },
                onPrevious = { runSearch((offset - 10).coerceAtLeast(0)) },
                onNext = { searchPage?.continueOffset?.let(::runSearch) },
                onOpen = onOpen,
                modifier = Modifier.weight(1f),
            )
        } else {
            ArticleScreen(
                title = "Página principal",
                repository = repository,
                context = context,
                darkTheme = darkTheme,
                language = language,
                modifier = Modifier.weight(1f),
                onOpen = onOpen,
            )
        }
    }
}

@Composable
private fun SearchScreen(repository: WikiRepository, language: String, onOpen: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    var searchPage by remember { mutableStateOf<WikiSearchPage?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf(SearchFilter.CONTENT) }
    var offset by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    fun runSearch(nextOffset: Int = 0) {
        if (query.isBlank()) return
        offset = nextOffset
        loading = true
        error = false
        searched = true
        scope.launch {
            try {
                searchPage = repository.search(query, filter.namespace, offset)
            } catch (_: Exception) {
                searchPage = null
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
                Icon(painterResource(R.drawable.ic_search), contentDescription = null)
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
        } else if (searched) {
            SearchResultList(
                page = searchPage,
                filter = filter,
                offset = offset,
                onFilter = {
                    filter = it
                    runSearch(0)
                },
                onPrevious = { runSearch((offset - 10).coerceAtLeast(0)) },
                onNext = { searchPage?.continueOffset?.let(::runSearch) },
                onOpen = onOpen,
                modifier = Modifier.weight(1f),
            )
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun SearchResultList(
    page: WikiSearchPage?,
    filter: SearchFilter,
    offset: Int,
    onFilter: (SearchFilter) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val results = page?.results.orEmpty()
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SearchFilter.entries.forEach { item ->
                FilterChip(
                    selected = item == filter,
                    onClick = { onFilter(item) },
                    label = { Text(item.label) },
                )
            }
        }
        if (page == null || results.isEmpty()) {
            Text(
                "Nada encontrado",
                modifier = Modifier.padding(16.dp),
                color = MaterialTheme.colorScheme.onSurface,
            )
            return
        }
        Text(
            "${page.totalHits} resultados",
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(results) { result ->
                SearchResultCard(result, onOpen)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TextButton(onClick = onPrevious, enabled = offset > 0) {
                Text("Anterior")
            }
            TextButton(onClick = onNext, enabled = page.continueOffset != null) {
                Text("Próxima")
            }
        }
    }
}

@Composable
private fun SearchResultCard(result: WikiSearchResult, onOpen: (String) -> Unit) {
    Card(
        onClick = { onOpen(result.title) },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(result.title, style = MaterialTheme.typography.titleMedium)
            if (result.snippet.isNotBlank()) {
                Text(searchSnippet(result.snippet), style = MaterialTheme.typography.bodyMedium)
            }
            val details = buildList {
                if (result.size > 0L) add(formatSearchSize(result.size))
                if (result.wordCount > 0) add("${result.wordCount} palavras")
                formatSearchTimestamp(result.timestamp).takeIf(String::isNotBlank)?.let(::add)
            }
            if (details.isNotEmpty()) {
                Text(
                    details.joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CategoryMembersScreen(
    repository: WikiRepository,
    category: String,
    modifier: Modifier = Modifier,
    onOpen: (String) -> Unit,
) {
    var members by remember(category) { mutableStateOf<List<CategoryMember>>(emptyList()) }
    var continueToken by remember(category) { mutableStateOf<String?>(null) }
    var loading by remember(category) { mutableStateOf(true) }
    var error by remember(category) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun load(reset: Boolean = false) {
        loading = true
        error = false
        if (reset) members = emptyList()
        val token = if (reset) null else continueToken
        scope.launch {
            try {
                val page = repository.categoryMembers(category, token)
                members = if (reset) page.items else members + page.items
                continueToken = page.continueToken
            } catch (_: Exception) {
                error = true
            } finally {
                loading = false
            }
        }
    }
    LaunchedEffect(category) { load(reset = true) }
    Column(modifier = modifier.fillMaxSize()) {
        Text(
            if (category.isBlank()) "Categoria" else "Categoria: $category",
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (loading && members.isEmpty()) {
            CircularProgressIndicator(modifier = Modifier.padding(16.dp))
        } else if (error && members.isEmpty()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Não foi possível carregar esta categoria.", color = MaterialTheme.colorScheme.onSurface)
                Button(onClick = { load(reset = true) }) { Text("Tentar novamente") }
            }
        } else if (members.isEmpty()) {
            Text("Esta categoria não possui itens.", modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurface)
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(members) { member ->
                    Card(
                        onClick = { onOpen(member.title) },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(member.title, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                when (member.namespace) {
                                    14 -> "Subcategoria"
                                    6 -> "Arquivo"
                                    else -> "Página"
                                },
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
            if (continueToken != null) {
                Button(
                    onClick = { load(reset = false) },
                    modifier = Modifier.padding(12.dp),
                ) { Text("Carregar mais") }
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
