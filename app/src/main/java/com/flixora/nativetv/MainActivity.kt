package com.flixora.nativetv

import android.os.Bundle
import android.os.Build
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem as ExoMediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.flixora.nativetv.data.SparkBoxCoreRepository
import com.flixora.nativetv.data.TvHomeSection
import com.flixora.nativetv.data.TvMediaItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import org.json.JSONArray
import kotlin.math.abs

private val RobotoSlabFont = FontFamily(
    Font(R.font.roboto_slab_variable, FontWeight.W100),
    Font(R.font.roboto_slab_variable, FontWeight.W200),
    Font(R.font.roboto_slab_variable, FontWeight.W300),
    Font(R.font.roboto_slab_variable, FontWeight.W400),
    Font(R.font.roboto_slab_variable, FontWeight.W500),
    Font(R.font.roboto_slab_variable, FontWeight.W600),
    Font(R.font.roboto_slab_variable, FontWeight.W700),
    Font(R.font.roboto_slab_variable, FontWeight.W800),
    Font(R.font.roboto_slab_variable, FontWeight.W900)
)
private val OpenSansFont = RobotoSlabFont
private val BlackOpsOneFont = FontFamily(Font(R.font.black_ops_one_regular))
private val Black = Color(0xFF080808)
private val Panel = Color(0xFF191919)
private val Gold = Color(0xFFD6AD45)
private val GoldLight = Color(0xFFF2CF75)
internal val FlixoraFocusGoldShine = Brush.linearGradient(listOf(Color(0xFF8A5A12), Color(0xFFFFE9A3), Color(0xFFD6AD45), Color(0xFFFFF4C8), Color(0xFF9B6B18)))
private val Muted = Color(0xFF9A9A9A)
private val MainText = Color.White

class MainActivity : ComponentActivity() {
    private var activePlaybackPlayer: ExoPlayer? = null
    private var notificationNavigation: (() -> Unit)? = null
    fun setActivePlayer(player: ExoPlayer?) { activePlaybackPlayer = player }
    fun setNotificationNavigation(action: (() -> Unit)?) { notificationNavigation = action }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra("flixora_open_downloads", false)) notificationNavigation?.invoke()
    }
    override fun onPause() {
        if (!(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && isInPictureInPictureMode)) {
            activePlaybackPlayer?.pause()
        }
        super.onPause()
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawableResource(android.R.color.black)
        setContent {
            MaterialTheme(
                typography = Typography().let { base ->
                    base.copy(
                        displayLarge = base.displayLarge.copy(fontFamily = RobotoSlabFont),
                        displayMedium = base.displayMedium.copy(fontFamily = RobotoSlabFont),
                        displaySmall = base.displaySmall.copy(fontFamily = RobotoSlabFont),
                        headlineLarge = base.headlineLarge.copy(fontFamily = RobotoSlabFont),
                        headlineMedium = base.headlineMedium.copy(fontFamily = RobotoSlabFont),
                        headlineSmall = base.headlineSmall.copy(fontFamily = RobotoSlabFont),
                        titleLarge = base.titleLarge.copy(fontFamily = RobotoSlabFont),
                        titleMedium = base.titleMedium.copy(fontFamily = RobotoSlabFont),
                        titleSmall = base.titleSmall.copy(fontFamily = RobotoSlabFont),
                        bodyLarge = base.bodyLarge.copy(fontFamily = RobotoSlabFont),
                        bodyMedium = base.bodyMedium.copy(fontFamily = RobotoSlabFont),
                        bodySmall = base.bodySmall.copy(fontFamily = RobotoSlabFont),
                        labelLarge = base.labelLarge.copy(fontFamily = RobotoSlabFont),
                        labelMedium = base.labelMedium.copy(fontFamily = RobotoSlabFont),
                        labelSmall = base.labelSmall.copy(fontFamily = RobotoSlabFont)
                    )
                }
            ) {
                Surface(Modifier.fillMaxSize(), color = Black) { FlixoraTvApp() }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun FlixoraTvApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val connectivityManager = remember { context.getSystemService(ConnectivityManager::class.java) }
    var tvAccount by remember { mutableStateOf(TvAuthRepository.cachedAccount(context)) }
    var authRestoring by remember { mutableStateOf(tvAccount != null) }
    LaunchedEffect(Unit) {
        if (tvAccount != null) {
            runCatching { TvAuthRepository.restore(context) }
                .onSuccess { restored -> if (restored != null) tvAccount = restored }
                .onFailure { tvAccount = TvAuthRepository.cachedAccount(context) }
            authRestoring = false
        }
    }
    var hasValidatedInternet by remember { mutableStateOf(OfflineConnectivity.hasValidatedInternet(context)) }
    fun refreshInternet() { hasValidatedInternet = OfflineConnectivity.hasValidatedInternet(context) }
    DisposableEffect(connectivityManager) {
        refreshInternet()
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { refreshInternet() }
            override fun onLost(network: Network) { refreshInternet() }
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) { refreshInternet() }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            connectivityManager.registerDefaultNetworkCallback(callback)
        }
        onDispose {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) runCatching {
                connectivityManager.unregisterNetworkCallback(callback)
            }
        }
    }
    LaunchedEffect(Unit) {
        while (true) { refreshInternet(); delay(2_000L) }
    }
    val sections = remember { mutableStateListOf<TvHomeSection>() }
    val saved = remember {
        mutableStateListOf<TvMediaItem>().apply { addAll(loadSavedTvItems(context)) }
    }
    var tab by remember { mutableStateOf(if ((context as? MainActivity)?.intent?.getBooleanExtra("flixora_open_downloads", false) == true) "Downloads" else "Home") }
    var selected by remember { mutableStateOf<TvMediaItem?>(null) }
    var detail by remember { mutableStateOf<JSONObject?>(null) }
    var playbackItem by remember { mutableStateOf<TvMediaItem?>(null) }
    var playbackOfflinePath by remember { mutableStateOf<String?>(null) }
    var showOfflineSection by remember { mutableStateOf(false) }
    val hostActivity = context as? MainActivity
    hostActivity?.setNotificationNavigation {
        tab = "Downloads"
        selected = null
        playbackItem = null
        playbackOfflinePath = null
        showOfflineSection = false
    }
    var query by remember { mutableStateOf("") }
    var searchResultsVisible by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<TvMediaItem>>(emptyList()) }
    var suggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var suggestionPosters by remember { mutableStateOf<Map<String, TvMediaItem>>(emptyMap()) }
    var searchLoading by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf("") }
    fun submitSearch(rawQuery: String) {
        val term = rawQuery.trim()
        if (term.isBlank()) return
        query = term
        searchResultsVisible = true
        searchLoading = true
        searchError = ""
        suggestions = emptyList()
        suggestionPosters = emptyMap()
        results = emptyList()
        scope.launch {
            val response = runCatching { SparkBoxCoreRepository.search(term, 1, 30) }
            if (query.trim() == term && searchResultsVisible) {
                response.onSuccess { found ->
                    results = found.distinctBy { it.id }
                    searchLoading = false
                }.onFailure {
                    searchError = "Search is temporarily unavailable. Please try again."
                    searchLoading = false
                }
            }
        }
    }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Loading FLIXORA…") }
    var heroIndex by remember { mutableIntStateOf(0) }
    var heroFocused by remember { mutableStateOf(false) }
    val profilePrefs = remember { context.getSharedPreferences("flixora_tv_profile", android.content.Context.MODE_PRIVATE) }
    var profileImageUri by remember { mutableStateOf(tvAccount?.avatarUrl?.takeIf { it.isNotBlank() } ?: profilePrefs.getString("avatar_uri", null)) }
    LaunchedEffect(tvAccount?.userId, tvAccount?.avatarUrl) {
        tvAccount?.avatarUrl?.takeIf { it.isNotBlank() }?.let { profileImageUri = it }
    }
    var openMeSettings by remember { mutableStateOf(false) }
    val avatarPicker = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            profileImageUri = uri.toString()
            profilePrefs.edit().putString("avatar_uri", profileImageUri).apply()
        }
    }

    val contentSections = remember(sections.toList()) { buildHomeDisplaySections(sections.toList()) }
    val homeListState = rememberLazyListState()
    val homeHeroFocusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    val homeHeroWatchFocusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    val homeHeroSaveFocusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    val homeHeroInfoFocusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    val homeAvatarFocusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    val homeNavigationFocusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    val detailsWatchFocusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    val posterFocusRequesters = remember { mutableMapOf<String, androidx.compose.ui.focus.FocusRequester>() }
    val posterRowStates = remember { mutableMapOf<String, androidx.compose.foundation.lazy.LazyListState>() }
    val browserGridState = rememberLazyGridState()
    var returnFocusRequester by remember { mutableStateOf<androidx.compose.ui.focus.FocusRequester?>(null) }
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val isHomeScrolling = homeListState.isScrollInProgress
    val heroItems = remember(sections.toList()) {
        val featured = contentSections.filter { section ->
            section.ranked || listOf("trending", "popular", "featured", "hot", "top")
                .any { section.title.contains(it, ignoreCase = true) }
        }
        buildList {
            sections.filter { it.isBanner }.forEach { addAll(it.items) }
            featured.forEach { addAll(it.items) }
            contentSections.forEach { addAll(it.items) }
        }.distinctBy { it.id }.filter { it.backdrop.isNotBlank() }
    }
    var heroZoomTarget by remember { mutableFloatStateOf(1f) }
    val heroZoom by animateFloatAsState(heroZoomTarget, tween(if (heroFocused) 0 else 7000), label = "flixoraHeroZoom")

    fun persistSaved() { saveSavedTvItems(context, saved.toList()) }
    fun toggleSaved(item: TvMediaItem) {
        if (saved.any { it.id == item.id }) saved.removeAll { it.id == item.id }
        else saved.add(item)
        persistSaved()
    }
    fun showOfflineMessage() { showOfflineSection = true }
    fun open(m: TvMediaItem, sourceFocus: androidx.compose.ui.focus.FocusRequester? = null) {
        if (sourceFocus != null) returnFocusRequester = sourceFocus
        if (!hasValidatedInternet) { showOfflineMessage(); return }
        selected = m
        detail = null
        // Same details-screen prewarm trigger used by Android FLIXORA Build 600.
        SparkBoxCoreRepository.prewarmPlayback(m)
        scope.launch { detail = runCatching { SparkBoxCoreRepository.detail(m) }.getOrNull() }
    }
    fun watch(m: TvMediaItem, sourceFocus: androidx.compose.ui.focus.FocusRequester? = null) {
        if (sourceFocus != null) returnFocusRequester = sourceFocus
        if (!hasValidatedInternet) { showOfflineMessage(); return }
        SparkBoxCoreRepository.prewarmPlayback(m)
        playbackOfflinePath = null
        playbackItem = m
    }
    BackHandler(enabled = showOfflineSection || playbackItem != null || selected != null || tab != "Home") {
        when {
            showOfflineSection -> { showOfflineSection = false }
            playbackItem != null -> { playbackItem = null; playbackOfflinePath = null }
            selected != null -> { selected = null; detail = null }
            tab == "Search" && searchResultsVisible -> { searchResultsVisible = false }
            tab != "Home" -> { tab = "Home"; searchResultsVisible = false }
        }
    }
    LaunchedEffect(tvAccount?.userId) {
        if (tvAccount == null) return@LaunchedEffect
        sections.clear()
        busy = true
        runCatching {
            SparkBoxCoreRepository.setSafeContentFilter()
            SparkBoxCoreRepository.loadHome()
        }.onSuccess {
            sections.addAll(it)
            status = if (it.isEmpty()) "No content available." else ""
        }.onFailure { status = it.message ?: "Unable to load content." }
        busy = false
    }
    LaunchedEffect(tab, query, searchResultsVisible) {
        val term = query.trim()
        if (tab != "Search" || searchResultsVisible || term.length < 2) {
            suggestions = emptyList()
            suggestionPosters = emptyMap()
        } else {
            delay(350)
            val foundSuggestions = runCatching { SparkBoxCoreRepository.suggest(term) }
                .getOrDefault(emptyList())
                .filter { it.isNotBlank() }
                .distinct()
                .take(7)
            if (tab == "Search" && !searchResultsVisible && query.trim() == term) {
                suggestions = foundSuggestions
                suggestionPosters = emptyMap()
                if (foundSuggestions.isNotEmpty()) {
                    val matches = runCatching { SparkBoxCoreRepository.search(term, 1, 30) }
                        .getOrDefault(emptyList())
                    if (tab == "Search" && !searchResultsVisible && query.trim() == term) {
                        suggestionPosters = foundSuggestions.mapNotNull { suggestion ->
                            val match = matches.firstOrNull { it.title.equals(suggestion, true) }
                                ?: matches.firstOrNull { it.title.contains(suggestion, true) || suggestion.contains(it.title, true) }
                            match?.let { suggestion to it }
                        }.toMap()
                    }
                }
            }
        }
    }
    LaunchedEffect(tvAccount?.userId, authRestoring, tab) {
        if (tvAccount != null && !authRestoring && tab == "Home" &&
            playbackItem == null && selected == null
        ) {
            delay(220L)
            runCatching { homeAvatarFocusRequester.requestFocus() }
        }
    }
    LaunchedEffect(heroItems.size) { heroIndex = 0 }
    LaunchedEffect(heroItems.size, tab, isHomeScrolling, heroFocused) {
        if (heroItems.size > 1 && tab == "Home" && !isHomeScrolling && !heroFocused) {
            while (true) {
                delay(8_000)
                heroIndex = (heroIndex + 1) % heroItems.size
            }
        }
    }
    LaunchedEffect(heroIndex, tab, isHomeScrolling, heroFocused) { heroZoomTarget = 1f }
    LaunchedEffect(heroFocused, tab) {
        if (tab == "Home" && heroFocused) homeListState.animateScrollToItem(0)
    }
    LaunchedEffect(selected, playbackItem, tab) {
        if (playbackItem == null && selected != null) {
            delay(100)
            runCatching { detailsWatchFocusRequester.requestFocus() }
        } else if (playbackItem == null && selected == null && returnFocusRequester != null) {
            delay(120)
            runCatching { returnFocusRequester?.requestFocus() }
            returnFocusRequester = null
        }
    }

    val heroItem = heroItems.getOrNull(heroIndex)
    Box(Modifier.fillMaxSize().background(Black)) {
        when {
            tvAccount == null -> TvWelcomeLoginScreen { account ->
                tvAccount = account
                authRestoring = false
                profileImageUri = account.avatarUrl.takeIf { it.isNotBlank() }
                tab = "Home"
            }
            authRestoring -> Center("Restoring your FLIXORA account…")
            showOfflineSection -> TvOfflineSectionScreen(
                onRetry = {
                    refreshInternet()
                    if (OfflineConnectivity.hasValidatedInternet(context)) showOfflineSection = false
                },
                onSettings = { OfflineConnectivity.openWifiSettings(context) },
                onBack = { showOfflineSection = false }
            )
            playbackItem != null -> TvPlaybackScreen(
                item = playbackItem!!,
                isOnline = hasValidatedInternet,
                onBack = { playbackItem = null; playbackOfflinePath = null },
                isSaved = saved.any { it.id == playbackItem!!.id },
                onToggleSaved = { toggleSaved(playbackItem!!) },
                onOpenDownloads = { playbackItem = null; playbackOfflinePath = null; selected = null; detail = null; tab = "Downloads" },
                offlineFilePath = playbackOfflinePath,
                recommendedItems = contentSections.flatMap { it.items }.distinctBy { it.id },
                onOpenRecommended = { related -> playbackItem = null; playbackOfflinePath = null; open(related) }
            )
            selected != null -> TvDetailsScreen(selected!!, detail,
                { selected = null; detail = null }, { watch(selected!!, detailsWatchFocusRequester) }, detailsWatchFocusRequester)
            else -> Box(Modifier.fillMaxSize()) {
                when (tab) {
                    "Home" -> {
                        if (sections.isEmpty()) Center(if (busy) "Loading…" else status)
                        else LazyColumn(
                            state = homeListState,
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(0.dp),
                            contentPadding = PaddingValues(bottom = 112.dp)
                        ) {
                            item {
                                TvHero(
                                    item = heroItem,
                                    items = heroItems,
                                    index = heroIndex,
                                    count = heroItems.size,
                                    zoom = heroZoom,
                                    onWatch = { heroItem?.let { watch(it, homeHeroWatchFocusRequester) } },
                                    isSaved = heroItem?.let { m -> saved.any { it.id == m.id } } == true,
                                    onSave = { heroItem?.let(::toggleSaved) },
                                    onInfo = { heroItem?.let { open(it, homeHeroInfoFocusRequester) } },
                                    onIndex = { heroIndex = it },
                                    onDownToFirstPoster = {
                                        scope.launch {
                                            val firstSection = contentSections.firstOrNull()
                                            val firstItem = firstSection?.items?.firstOrNull()
                                            if (firstSection != null && firstItem != null) {
                                                homeListState.animateScrollToItem(if (hasValidatedInternet) 1 else 2)
                                                delay(180L)
                                                runCatching {
                                                    posterFocusRequesters[firstSection.title + "::" + firstItem.id]?.requestFocus()
                                                }
                                            }
                                        }
                                    },
                                    onFocusChange = { heroFocused = it },
                                    focusRequester = homeHeroFocusRequester,
                                    navigationFocusRequester = homeAvatarFocusRequester,
                                    watchFocusRequester = homeHeroWatchFocusRequester,
                                    saveFocusRequester = homeHeroSaveFocusRequester,
                                    infoFocusRequester = homeHeroInfoFocusRequester
                                )
                            }
                            if (!hasValidatedInternet) {
                                item {
                                    HomeOfflineBanner(
                                        onSettings = { OfflineConnectivity.openWifiSettings(context) },
                                        onRetry = { refreshInternet() }
                                    )
                                }
                            }
                            items(contentSections, key = { it.title }) { section ->
                                Column {
                                    Spacer(Modifier.height(18.dp))
                                    SectionHeading(section.title)
                                    ContentRow(
                                        section.title, section.items, posterFocusRequesters, posterRowStates,
                                        onUpToHero = if (section == contentSections.firstOrNull()) {
                                            {
                                                runCatching {
                                                    if (heroItems.isNotEmpty()) homeHeroWatchFocusRequester.requestFocus()
                                                    else homeHeroFocusRequester.requestFocus()
                                                }
                                            }
                                        } else null
                                    ) { item, requester -> open(item, requester) }
                                    if (section.title.equals("Trending Now", ignoreCase = true)) {
                                        TvBrowseCategoryStrip(sections) { selectedType ->
                                            tab = "Browser"
                                            query = selectedType
                                        }
                                    }
                                }
                            }
                        }
                    }
                    "Series" -> {
                        val allSeries = contentSections.flatMap { it.items }.distinctBy { it.id }
                            .filter { it.isSeries || it.subjectType == 2 }
                        Column(Modifier.fillMaxSize()) {
                            Text("Web Series", color = MainText, fontSize = 21.sp, fontWeight = FontWeight.Bold,
                                fontFamily = OpenSansFont, modifier = Modifier.padding(start = 16.dp, top = 96.dp, bottom = 12.dp))
                            if (allSeries.isEmpty()) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Center(if (busy) "Loading…" else "No web series available.")
                                }
                            } else {
                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(minSize = 132.dp),
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 112.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    gridItems(allSeries, key = { it.id }) { item ->
                                        BrowserPoster(item, posterFocusRequesters) { requester -> open(item, requester) }
                                    }
                                }
                            }
                        }
                    }
                    "Browser" -> {
                        val all = contentSections.flatMap { it.items }.distinctBy { it.id }
                            .filter { query.isBlank() || query == "All" || browseKind(it) == query }
                        Column(Modifier.fillMaxSize()) {
                            Text("Browser", color = MainText, fontSize = 21.sp, fontWeight = FontWeight.Bold,
                                fontFamily = OpenSansFont, modifier = Modifier.padding(start = 16.dp, top = 96.dp, bottom = 12.dp))
                            LazyVerticalGrid(
                                state = browserGridState,
                                columns = GridCells.Adaptive(minSize = 132.dp),
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 112.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                gridItems(all, key = { it.id }) { item ->
                                    BrowserPoster(item, posterFocusRequesters) { requester -> open(item, requester) }
                                }
                            }
                        }
                    }
                    "Search" -> Column(Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, top = 92.dp)) {
                        Text(if (searchResultsVisible) "Search Results" else "Search", color = MainText,
                            fontSize = 21.sp, fontWeight = FontWeight.Bold, fontFamily = OpenSansFont)
                        Spacer(Modifier.height(12.dp))
                        if (!searchResultsVisible) {
                            var queryFocused by remember { mutableStateOf(false) }
                            BasicTextField(
                                value = query,
                                onValueChange = {
                                    query = it
                                    searchResultsVisible = false
                                    searchError = ""
                                    results = emptyList()
                                },
                                singleLine = true,
                                textStyle = TextStyle(color = Color.White, fontSize = 14.sp, fontFamily = RobotoSlabFont),
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                    imeAction = androidx.compose.ui.text.input.ImeAction.Search
                                ),
                                keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                                    onSearch = { submitSearch(query) }
                                ),
                                modifier = Modifier.fillMaxWidth().height(46.dp).background(Panel, CircleShape)
                                    .background(if (queryFocused) Color.White.copy(alpha = 0.08f) else Color.Transparent, CircleShape)
                                    .onFocusChanged { queryFocused = it.isFocused }
                                    .onKeyEvent { event ->
                                        if (event.type == KeyEventType.KeyDown &&
                                            (event.key == Key.Enter || event.key == Key.NumPadEnter) && query.isNotBlank()
                                        ) { submitSearch(query); true } else false
                                    }
                                    .padding(horizontal = 16.dp, vertical = 13.dp),
                                decorationBox = { inner -> Box {
                                    if (query.isEmpty()) Text("Search movies, series, anime...", color = Muted, fontSize = 12.sp)
                                    inner()
                                } }
                            )
                            Spacer(Modifier.height(10.dp))
                            if (query.trim().length >= 2 && suggestions.isEmpty()) {
                                Text("Finding suggestions…", color = Muted, fontSize = 11.sp)
                            }
                            suggestions.forEach { suggestion ->
                                var suggestionFocused by remember(suggestion) { mutableStateOf(false) }
                                val posterItem = suggestionPosters[suggestion]
                                Row(
                                    Modifier.fillMaxWidth().padding(bottom = 7.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (suggestionFocused) Gold.copy(alpha = 0.16f) else Panel)
                                        .border(
                                            if (suggestionFocused) BorderStroke(2.dp, Gold)
                                            else BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                                            RoundedCornerShape(9.dp)
                                        )
                                        .onFocusChanged { suggestionFocused = it.isFocused }
                                        .clickable { submitSearch(suggestion) }
                                        .focusable()
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        Modifier.width(42.dp).height(60.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(Color(0xFF292929)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (!posterItem?.cover.isNullOrBlank()) {
                                            AsyncImage(
                                                model = posterItem?.cover,
                                                contentDescription = "$suggestion poster",
                                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Text("▶", color = Gold, fontSize = 17.sp)
                                        }
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                                        Text(suggestion, color = Color.White, fontSize = 13.sp, maxLines = 1,
                                            overflow = TextOverflow.Ellipsis)
                                        posterItem?.let { media ->
                                            val meta = listOf(media.year, media.rating.takeIf { it.isNotBlank() }?.let { "★ $it" })
                                                .filterNotNull().filter { it.isNotBlank() }.joinToString("  •  ")
                                            if (meta.isNotBlank()) Text(meta, color = Gold, fontSize = 10.sp, maxLines = 1)
                                        }
                                    }
                                    Text("›", color = Muted, fontSize = 22.sp)
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            if (query.isNotBlank()) {
                                Text("Choose a suggestion or press Search to see results", color = Muted, fontSize = 11.sp)
                            }
                        } else {
                            when {
                                searchLoading -> Center("Searching FLIXORA…")
                                searchError.isNotBlank() -> Text(searchError, color = Gold, fontSize = 13.sp)
                                results.isEmpty() -> Text("No results found.", color = Muted, fontSize = 13.sp)
                            }
                            LazyColumn(contentPadding = PaddingValues(bottom = 112.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(results, key = { it.id }) { item ->
                                    SearchResultRow(item) { watch(item) }
                                }
                            }
                        }
                    }
                    "Saved" -> if (saved.isEmpty()) Box(Modifier.fillMaxSize().padding(top = 92.dp), contentAlignment = Alignment.Center) { Center("Your saved titles will appear here.") }
                        else LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 92.dp, bottom = 112.dp)) { items(saved) { m ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                Poster(m) { open(m) }
                                Column(Modifier.weight(1f)) {
                                    Text(m.title, color = MainText, fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = OpenSansFont)
                                    Text(m.year + " • " + m.rating, color = Gold, fontSize = 11.sp)
                                }
                                ActionButton("Remove", Modifier) { saved.removeAll { it.id == m.id }; persistSaved() }
                            }
                        } }
                    "Downloads" -> FlixoraDownloadsScreen(
                        navigationBar = {},
                        onPlayOffline = { download ->
                            val isSeries = download.contentType.equals("Series", true)
                            playbackOfflinePath = download.filePath
                            playbackItem = TvMediaItem(
                                id = download.id,
                                title = download.title,
                                isSeries = isSeries,
                                detailPath = "",
                                cover = download.poster,
                                backdrop = download.poster,
                                rating = download.rating,
                                year = "",
                                genre = "",
                                country = "",
                                description = "",
                                durationMin = (download.durationSeconds / 60L).toInt(),
                                subjectType = if (isSeries) 2 else 1
                            )
                        }
                    )
                    "Me" -> TvMeScreen(
                        accountName = tvAccount?.displayName.orEmpty(),
                        accountEmail = tvAccount?.email.orEmpty(),
                        accountId = tvAccount?.userId.orEmpty(),
                        openSettingsInitially = openMeSettings,
                        onSettingsOpened = { openMeSettings = false },
                        profileImageUri = profileImageUri,
                        onAvatarClick = { avatarPicker.launch(arrayOf("image/*")) },
                        onOpenSaved = { tab = "Saved" },
                        onOpenItem = { item -> open(item) },
                        onLogout = {
                            TvAuthRepository.logout(context)
                            tvAccount = null
                            profilePrefs.edit().remove("avatar_uri").apply()
                            profileImageUri = null
                            tab = "Home"
                        }
                    )
                    else -> Column(Modifier.fillMaxSize().padding(top = 92.dp), verticalArrangement = Arrangement.Center) {
                        Text("FLIXORA", color = MainText, fontSize = 30.sp, fontWeight = FontWeight.Bold, fontFamily = OpenSansFont)
                        Text("Native Android TV", color = Gold, fontSize = 16.sp)
                    }
                }
                TvTopNavigationBar(
                    selected = tab,
                    homeFocusRequester = homeNavigationFocusRequester,
                    avatarFocusRequester = homeAvatarFocusRequester,
                    watchFocusRequester = homeHeroWatchFocusRequester,
                    modifier = Modifier.align(Alignment.TopCenter),
                    onDown = {
                        if (tab == "Home" && sections.isNotEmpty()) {
                            scope.launch {
                                homeListState.animateScrollToItem(0)
                                delay(180L)
                                if (heroItems.isNotEmpty()) {
                                    runCatching { homeHeroWatchFocusRequester.requestFocus() }
                                } else {
                                    val firstSection = contentSections.firstOrNull()
                                    val firstItem = firstSection?.items?.firstOrNull()
                                    if (firstSection != null && firstItem != null) {
                                        homeListState.scrollToItem(1)
                                        delay(160L)
                                        runCatching { posterFocusRequesters[firstSection.title + "::" + firstItem.id]?.requestFocus() }
                                    }
                                }
                            }
                        } else focusManager.moveFocus(androidx.compose.ui.focus.FocusDirection.Down)
                    },
                    onNavigate = { destination ->
                        tab = destination
                        if (destination != "Browser") query = ""
                    },
                    onSearch = { tab = "Search" },
                    onSettings = { tab = "Me"; openMeSettings = true },
                    profileImageUri = profileImageUri,
                    onAvatarClick = { tab = "Me"; openMeSettings = false }
                )
            }
        }
        if (busy && selected != null) Text(status, color = Gold, modifier = Modifier.align(Alignment.BottomCenter).padding(18.dp))
    }
}

@Composable
private fun TvTopNavigationBar(
    selected: String,
    homeFocusRequester: androidx.compose.ui.focus.FocusRequester,
    avatarFocusRequester: androidx.compose.ui.focus.FocusRequester,
    watchFocusRequester: androidx.compose.ui.focus.FocusRequester,
    modifier: Modifier = Modifier,
    onDown: () -> Unit,
    onNavigate: (String) -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    profileImageUri: String?,
    onAvatarClick: () -> Unit
) {
    Row(
        modifier.fillMaxWidth()
            .padding(start = 74.dp, end = 74.dp, top = 36.dp)
            .height(42.dp)
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown) {
                    onDown()
                    true
                } else false
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        var avatarFocused by remember { mutableStateOf(false) }
        val otherNavFocusRequesters = remember { List(4) { androidx.compose.ui.focus.FocusRequester() } }
        val navFocusRequesters = listOf(homeFocusRequester) + otherNavFocusRequesters
        val searchFocusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
        val settingsFocusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
        Box(
            Modifier.size(32.dp).focusRequester(avatarFocusRequester)
                .focusProperties { right = homeFocusRequester }
                .clip(CircleShape)
                .background(Color(0xFFD9E2E8))
                .background(if (avatarFocused) Gold.copy(alpha = 0.22f) else Color.Transparent, CircleShape)
                .border(if (avatarFocused) BorderStroke(2.dp, Gold) else BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)), CircleShape)
                .onFocusChanged { avatarFocused = it.isFocused }
                .clickable(onClick = onAvatarClick),
            contentAlignment = Alignment.Center
        ) {
            if (!profileImageUri.isNullOrBlank()) {
                AsyncImage(model = profileImageUri, contentDescription = "Profile photo",
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop)
            } else {
                Canvas(Modifier.size(22.dp)) {
                    val c = Color(0xFF52616B)
                    drawCircle(c, radius = size.minDimension * .19f,
                        center = androidx.compose.ui.geometry.Offset(size.width * .5f, size.height * .34f))
                    drawOval(c, topLeft = androidx.compose.ui.geometry.Offset(size.width * .20f, size.height * .57f),
                        size = androidx.compose.ui.geometry.Size(size.width * .60f, size.height * .38f))
                }
            }
        }
        Spacer(Modifier.width(28.dp))
        val entries = listOf(
            Triple("Home", 92.dp, 22.dp),
            Triple("Browser", 68.dp, 38.dp),
            Triple("Saved", 46.dp, 48.dp),
            Triple("Series", 58.dp, 40.dp),
            Triple("Me", 30.dp, 0.dp)
        )
        entries.forEach { (destination, itemWidth, gapAfter) ->
            var focused by remember { mutableStateOf(false) }
            val active = selected == destination
            val shape = RoundedCornerShape(30.dp)
            Box(
                Modifier.width(itemWidth).height(41.dp)
                    .focusRequester(navFocusRequesters[entries.indexOfFirst { it.first == destination }])
                    .focusProperties {
                        val position = entries.indexOfFirst { it.first == destination }
                        left = if (position == 0) avatarFocusRequester else navFocusRequesters[position - 1]
                        right = if (position == entries.lastIndex) searchFocusRequester else navFocusRequesters[position + 1]
                    }
                    .clip(shape)
                    .background(when { focused -> Gold.copy(alpha = 0.24f); active -> Color.White.copy(alpha = 0.18f); else -> Color.White.copy(alpha = 0.045f) }, shape)
                    .border(if (focused) BorderStroke(2.dp, Gold) else BorderStroke(1.dp, Color.White.copy(alpha = if (active) 0.42f else 0.16f)), shape)
                    .onFocusChanged { focused = it.isFocused }
                    .clickable { onNavigate(destination) }
                    .graphicsLayer { val scale = if (focused) 1.06f else 1f; scaleX = scale; scaleY = scale },
                contentAlignment = Alignment.Center
            ) {
                Text(destination,
                    color = if (active) Gold else Color.White,
                    fontSize = 16.sp,
                    fontWeight = if (active || focused) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 1)
            }
            if (gapAfter > 0.dp) Spacer(Modifier.width(gapAfter))
        }
        Spacer(Modifier.weight(1f))
        var searchFocused by remember { mutableStateOf(false) }
        Box(
            Modifier.size(40.dp).focusRequester(searchFocusRequester)
                .focusProperties { left = navFocusRequesters.last(); right = settingsFocusRequester }
                .clip(CircleShape)
                .background(Color.White.copy(alpha = if (searchFocused) .28f else .16f))
                .border(if (searchFocused) BorderStroke(2.dp, Gold) else BorderStroke(1.dp, Color.Transparent), CircleShape)
                .onFocusChanged { searchFocused = it.isFocused }
                .clickable(onClick = onSearch),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.size(22.dp)) {
                val stroke = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(Color.White, radius = size.width * .29f,
                    center = androidx.compose.ui.geometry.Offset(size.width * .43f, size.height * .42f),
                    style = stroke)
                drawLine(Color.White,
                    androidx.compose.ui.geometry.Offset(size.width * .64f, size.height * .64f),
                    androidx.compose.ui.geometry.Offset(size.width * .88f, size.height * .88f),
                    strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
            }
        }
        Spacer(Modifier.width(16.dp))
        var settingsFocused by remember { mutableStateOf(false) }
        Box(
            Modifier.size(36.dp).focusRequester(settingsFocusRequester)
                .focusProperties { left = searchFocusRequester }
                .clip(CircleShape)
                .background(Color.White.copy(alpha = if (settingsFocused) .28f else .16f))
                .border(if (settingsFocused) BorderStroke(2.dp, Gold) else BorderStroke(1.dp, Color.Transparent), CircleShape)
                .onFocusChanged { settingsFocused = it.isFocused }
                .clickable(onClick = onSettings),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.size(22.dp)) {
                val center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
                val outer = size.minDimension * .38f
                val inner = size.minDimension * .22f
                val path = androidx.compose.ui.graphics.Path()
                for (i in 0 until 24) {
                    val angle = Math.toRadians(i * 15.0)
                    val radius = if (i % 3 == 0 || i % 3 == 1) outer else outer * .82f
                    val x = center.x + kotlin.math.cos(angle).toFloat() * radius
                    val y = center.y + kotlin.math.sin(angle).toFloat() * radius
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                drawPath(path, Color.White, style = Stroke(width = 1.7.dp.toPx()))
                drawCircle(Color.White, inner, center, style = Stroke(width = 1.7.dp.toPx()))
            }
        }
    }
}

@Composable
private fun TvNavigationGlyph(label: String, selected: Boolean) {
    val iconColor = if (selected) Gold else Color.White.copy(alpha = 0.62f)
    val backgroundColor = Panel
    Canvas(Modifier.size(22.dp)) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        fun point(x: Float, y: Float) =
            androidx.compose.ui.geometry.Offset(x * sx, y * sy)
        val line = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)

        when (label) {
            "Home" -> {
                val house = androidx.compose.ui.graphics.Path().apply {
                    moveTo(2f * sx, 11f * sy)
                    lineTo(12f * sx, 3f * sy)
                    lineTo(22f * sx, 11f * sy)
                    moveTo(5f * sx, 10f * sy)
                    lineTo(5f * sx, 21f * sy)
                    lineTo(19f * sx, 21f * sy)
                    lineTo(19f * sx, 10f * sy)
                }
                if (selected) {
                    val filledHouse = androidx.compose.ui.graphics.Path().apply {
                        moveTo(12f * sx, 3f * sy)
                        lineTo(1f * sx, 12f * sy)
                        lineTo(4f * sx, 12f * sy)
                        lineTo(4f * sx, 22f * sy)
                        lineTo(20f * sx, 22f * sy)
                        lineTo(20f * sx, 12f * sy)
                        lineTo(23f * sx, 12f * sy)
                        close()
                    }
                    drawPath(filledHouse, iconColor)
                    drawRect(backgroundColor, topLeft = point(10f, 15f), size = androidx.compose.ui.geometry.Size(4f * sx, 7f * sy))
                } else {
                    drawPath(house, iconColor, style = line)
                }
            }
            "OTT" -> {
                val outerTv = androidx.compose.ui.graphics.Path().apply {
                    moveTo(21f * sx, 6f * sy)
                    lineTo(13.41f * sx, 6f * sy)
                    lineTo(16.7f * sx, 2.71f * sy)
                    lineTo(16f * sx, 2f * sy)
                    lineTo(12f * sx, 6f * sy)
                    lineTo(8f * sx, 2f * sy)
                    lineTo(7.29f * sx, 2.71f * sy)
                    lineTo(10.59f * sx, 6f * sy)
                    lineTo(3f * sx, 6f * sy)
                    cubicTo(1.9f * sx, 6f * sy, 1f * sx, 6.9f * sy, 1f * sx, 8f * sy)
                    lineTo(1f * sx, 19f * sy)
                    cubicTo(1f * sx, 20.1f * sy, 1.9f * sx, 21f * sy, 3f * sx, 21f * sy)
                    lineTo(21f * sx, 21f * sy)
                    cubicTo(22.1f * sx, 21f * sy, 23f * sx, 20.1f * sy, 23f * sx, 19f * sy)
                    lineTo(23f * sx, 8f * sy)
                    cubicTo(23f * sx, 6.9f * sy, 22.1f * sx, 6f * sy, 21f * sx, 6f * sy)
                    close()
                }
                val screen = androidx.compose.ui.graphics.Path().apply {
                    moveTo(21f * sx, 19f * sy)
                    lineTo(3f * sx, 19f * sy)
                    lineTo(3f * sx, 8f * sy)
                    lineTo(21f * sx, 8f * sy)
                    close()
                }
                if (selected) {
                    drawPath(outerTv, iconColor)
                    drawPath(screen, backgroundColor)
                } else {
                    drawPath(outerTv, iconColor, style = line)
                    drawPath(screen, iconColor, style = line)
                }
            }
            "Downloads" -> {
                drawLine(iconColor, point(12f, 2f), point(12f, 15f), line.width)
                drawLine(iconColor, point(7f, 10f), point(12f, 15f), line.width)
                drawLine(iconColor, point(17f, 10f), point(12f, 15f), line.width)
                drawLine(iconColor, point(4f, 21f), point(20f, 21f), line.width)
            }
            "Library" -> {
                val backSheet = androidx.compose.ui.graphics.Path().apply {
                    moveTo(4f * sx, 6f * sy)
                    lineTo(2f * sx, 6f * sy)
                    lineTo(2f * sx, 20f * sy)
                    cubicTo(2f * sx, 21.1f * sy, 2.9f * sx, 22f * sy, 4f * sx, 22f * sy)
                    lineTo(18f * sx, 22f * sy)
                    lineTo(18f * sx, 20f * sy)
                    lineTo(4f * sx, 20f * sy)
                    close()
                }
                val frontSheet = androidx.compose.ui.graphics.Path().apply {
                    moveTo(8f * sx, 2f * sy)
                    lineTo(20f * sx, 2f * sy)
                    cubicTo(21.1f * sx, 2f * sy, 22f * sx, 2.9f * sy, 22f * sx, 4f * sy)
                    lineTo(22f * sx, 16f * sy)
                    cubicTo(22f * sx, 17.1f * sy, 21.1f * sx, 18f * sy, 20f * sx, 18f * sy)
                    lineTo(8f * sx, 18f * sy)
                    cubicTo(6.9f * sx, 18f * sy, 6f * sx, 17.1f * sy, 6f * sx, 16f * sy)
                    lineTo(6f * sx, 4f * sy)
                    cubicTo(6f * sx, 2.9f * sy, 6.9f * sx, 2f * sy, 8f * sx, 2f * sy)
                    close()
                }
                val play = androidx.compose.ui.graphics.Path().apply {
                    moveTo(11f * sx, 6f * sy)
                    lineTo(17f * sx, 10f * sy)
                    lineTo(11f * sx, 14f * sy)
                    close()
                }
                if (selected) {
                    drawPath(backSheet, iconColor)
                    drawPath(frontSheet, iconColor)
                    drawPath(play, backgroundColor)
                } else {
                    drawPath(backSheet, iconColor, style = line)
                    drawPath(frontSheet, iconColor, style = line)
                    drawPath(play, iconColor)
                }
            }
            else -> {
                if (selected) {
                    drawCircle(iconColor, 4f * sx, point(12f, 8f))
                    val person = androidx.compose.ui.graphics.Path().apply {
                        moveTo(4f * sx, 21f * sy)
                        lineTo(4f * sx, 19f * sy)
                        cubicTo(4f * sx, 16.2f * sy, 7.6f * sx, 14f * sy, 12f * sx, 14f * sy)
                        cubicTo(16.4f * sx, 14f * sy, 20f * sx, 16.2f * sy, 20f * sx, 19f * sy)
                        lineTo(20f * sx, 21f * sy)
                        close()
                    }
                    drawPath(person, iconColor)
                } else {
                    drawCircle(iconColor, 4f * sx, point(12f, 8f), style = line)
                    val person = androidx.compose.ui.graphics.Path().apply {
                        moveTo(4f * sx, 21f * sy)
                        lineTo(4f * sx, 19f * sy)
                        cubicTo(4f * sx, 16.2f * sy, 7.6f * sx, 14f * sy, 12f * sx, 14f * sy)
                        cubicTo(16.4f * sx, 14f * sy, 20f * sx, 16.2f * sy, 20f * sx, 19f * sy)
                        lineTo(20f * sx, 21f * sy)
                    }
                    drawPath(person, iconColor, style = line)
                }
            }
        }
    }
}

@Composable
private fun TvOfflineSectionScreen(onRetry:()->Unit,onSettings:()->Unit,onBack:()->Unit){
    Column(Modifier.fillMaxSize().background(Black).padding(horizontal=34.dp,vertical=24.dp),horizontalAlignment=Alignment.CenterHorizontally){
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
            var backFocused by remember{mutableStateOf(false)}
            Text("‹",color=Color.White,fontSize=34.sp,modifier=Modifier
                .background(if(backFocused)Color.White.copy(alpha=.10f)else Color.Transparent,RoundedCornerShape(8.dp))
                .onFocusChanged{backFocused=it.isFocused}.clickable(onClick=onBack).padding(horizontal=12.dp,vertical=4.dp))
            Text("Connect to the internet",color=Color.White,fontSize=22.sp,fontWeight=FontWeight.Bold)
        }
        Spacer(Modifier.weight(1f))
        Column(Modifier.fillMaxWidth(.78f).clip(RoundedCornerShape(22.dp)).background(Color(0xFF0C0C0C))
            .border(1.4.dp,Gold,RoundedCornerShape(22.dp)).padding(horizontal=26.dp,vertical=24.dp),
            horizontalAlignment=Alignment.CenterHorizontally){
            Text("⊘",color=GoldLight,fontSize=64.sp,fontWeight=FontWeight.Light)
            Spacer(Modifier.height(12.dp))
            Text("When your internet connection is restored:",color=Color.White,fontSize=20.sp,fontWeight=FontWeight.Bold)
            Spacer(Modifier.height(18.dp))
            TvOfflineFeatureRow("FREE","Explore various movies, TV series and more")
            TvOfflineFeatureRow("HD","All free download with less data but good quality")
            TvOfflineFeatureRow("(AD)","Watch offline without ads")
        }
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(.78f),horizontalArrangement=Arrangement.spacedBy(14.dp)){
            TvOfflineActionButton("Retry",false,onRetry,Modifier.weight(1f))
            TvOfflineActionButton("Go to Settings",true,onSettings,Modifier.weight(1f))
        }
    }
}
@Composable
private fun TvOfflineFeatureRow(badge:String,description:String){
    Row(Modifier.fillMaxWidth().padding(vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
        Box(Modifier.width(72.dp).height(38.dp).border(1.dp,Gold,RoundedCornerShape(8.dp)),contentAlignment=Alignment.Center){
            Text(badge,color=GoldLight,fontSize=13.sp,fontWeight=FontWeight.Bold)
        }
        Spacer(Modifier.width(14.dp))
        Text(description,color=Color.White.copy(alpha=.88f),fontSize=14.sp,modifier=Modifier.weight(1f))
    }
}
@Composable
private fun TvOfflineActionButton(label:String,gold:Boolean,onClick:()->Unit,modifier:Modifier=Modifier){
    var focused by remember{mutableStateOf(false)}
    Box(modifier.clip(RoundedCornerShape(10.dp))
        .background(if(gold)Brush.linearGradient(listOf(Color(0xFFFFE7A0),Gold,Color(0xFF9B6A16))) else androidx.compose.ui.graphics.SolidColor(Color.White))
        .onFocusChanged{focused=it.isFocused}
        .background(if(focused)Color.White.copy(alpha=.14f)else Color.Transparent,RoundedCornerShape(10.dp))
        .clickable(onClick=onClick).padding(horizontal=14.dp,vertical=14.dp),
        contentAlignment=Alignment.Center){
        Text(label,color=Color(0xFF080808),fontSize=14.sp,fontWeight=FontWeight.Bold,maxLines=1)
    }
}

@Composable
private fun HomeOfflineBanner(onSettings: () -> Unit, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(14.dp)).background(Color(0xFF15120B))
            .border(1.dp, Gold.copy(alpha = .9f), RoundedCornerShape(14.dp)).padding(13.dp)
    ) {
        Text("Connect to the internet", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
            ActionButton("Go to Settings", Modifier.weight(1f), onSettings)
            ActionButton("Retry", Modifier.weight(.72f), onRetry)
        }
    }
}

@Composable
private fun TvBrowseCategoryStrip(sections: List<TvHomeSection>, onSelect: (String) -> Unit) {
    val items = remember(sections) {
        sections.filter { !it.isBanner }.flatMap { section ->
            section.items.map { if (it.sourceSection.isBlank()) it.copy(sourceSection = section.title) else it }
        }.distinctBy { it.id }
    }
    val choices = listOf("All" to "All", "All Movies" to "Movies", "All Drama" to "Drama",
        "All Anime" to "Anime", "All Web Series" to "Web Series")
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        choices.forEach { (label, type) ->
            val poster = if (type == "All") items.firstOrNull() else items.firstOrNull { browseKind(it) == type }
                ?: items.firstOrNull()
            var focused by remember { mutableStateOf(false) }
            Box(Modifier.width(112.dp).height(58.dp).clip(RoundedCornerShape(13.dp)).background(Panel)
                .background(if (focused) Color.White.copy(alpha = 0.10f) else Color.Transparent, RoundedCornerShape(13.dp))
                .border(if (focused) BorderStroke(2.dp, Gold) else BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)), RoundedCornerShape(13.dp))
                .onFocusChanged { focused = it.isFocused }.clickable { onSelect(type) }.focusable(),
                contentAlignment = Alignment.Center) {
                if (poster != null && poster.cover.isNotBlank()) AsyncImage(poster.cover, null,
                    Modifier.fillMaxSize().blur(16.dp).graphicsLayer { alpha = .82f },
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .52f)))
                Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun loadSavedTvItems(context: android.content.Context): List<TvMediaItem> {
    val raw = context.getSharedPreferences("flixora_tv_saved", android.content.Context.MODE_PRIVATE)
        .getString("items", "[]") ?: "[]"
    return runCatching {
        val array = JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                val o = array.optJSONObject(i) ?: continue
                val id = o.optString("id"); val title = o.optString("title")
                if (id.isNotBlank() && title.isNotBlank()) add(TvMediaItem(
                    id, title, o.optBoolean("isSeries"), o.optString("detailPath"), o.optString("cover"),
                    o.optString("backdrop"), o.optString("rating"), o.optString("year"), o.optString("genre"),
                    o.optString("country"), o.optString("description"), o.optInt("durationMin"),
                    o.optInt("subjectType"), o.optString("sourceSection"), o.optString("language")
                ))
            }
        }
    }.getOrDefault(emptyList())
}

private fun saveSavedTvItems(context: android.content.Context, items: List<TvMediaItem>) {
    val array = JSONArray()
    items.forEach { array.put(it.toJson()) }
    context.getSharedPreferences("flixora_tv_saved", android.content.Context.MODE_PRIVATE)
        .edit().putString("items", array.toString()).apply()
}

@Composable
private fun TvHero(
    item: TvMediaItem?,
    items: List<TvMediaItem>,
    index: Int,
    count: Int,
    zoom: Float,
    onWatch: () -> Unit,
    isSaved: Boolean,
    onSave: () -> Unit,
    onInfo: () -> Unit,
    onIndex: (Int) -> Unit,
    onDownToFirstPoster: () -> Unit,
    onFocusChange: (Boolean) -> Unit,
    focusRequester: androidx.compose.ui.focus.FocusRequester,
    navigationFocusRequester: androidx.compose.ui.focus.FocusRequester,
    watchFocusRequester: androidx.compose.ui.focus.FocusRequester,
    saveFocusRequester: androidx.compose.ui.focus.FocusRequester,
    infoFocusRequester: androidx.compose.ui.focus.FocusRequester
) {
    var heroHasFocus by remember { mutableStateOf(false) }
    var heroRootFocused by remember { mutableStateOf(false) }
    val heroFocusManager = androidx.compose.ui.platform.LocalFocusManager.current
    Box(
        Modifier.fillMaxWidth().height(520.dp).background(Black).clipToBounds()
            .border(
                if (heroHasFocus) BorderStroke(3.dp, FlixoraFocusGoldShine)
                else BorderStroke(1.dp, Color.Transparent),
                RoundedCornerShape(20.dp)
            )
            .focusRequester(focusRequester)
            .focusGroup()
            .onFocusChanged {
                heroHasFocus = it.hasFocus
                heroRootFocused = it.isFocused
                onFocusChange(it.hasFocus)
            }
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) false
                else when (event.key) {
                    Key.DirectionUp -> {
                        runCatching { navigationFocusRequester.requestFocus() }
                        true
                    }
                    Key.DirectionDown -> {
                        onDownToFirstPoster()
                        true
                    }
                    Key.DirectionLeft -> if (heroRootFocused && count > 1) {
                        onIndex((index - 1 + count) % count); true
                    } else false
                    Key.DirectionRight -> if (heroRootFocused && count > 1) {
                        onIndex((index + 1) % count); true
                    } else false
                    else -> false
                }
            }
    ) {
        if (item != null) {
            AnimatedContent(
                targetState = index,
                transitionSpec = {
                    (slideInHorizontally(tween(650)) { it } + fadeIn(tween(450))) togetherWith
                        (slideOutHorizontally(tween(650)) { -it / 3 } + fadeOut(tween(450)))
                },
                label = "flixoraHeroSlide"
            ) { page ->
                val slideItem = items.getOrNull(page)
                if (slideItem != null) {
                    AsyncImage(
                        model = slideItem.backdrop.ifBlank { slideItem.cover },
                        contentDescription = slideItem.title,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = zoom; scaleY = zoom }
                    )
                }
            }
            Box(
                Modifier.fillMaxSize().background(Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to Color.Black.copy(alpha = 0.00f),
                        0.34f to Color.Black.copy(alpha = 0.02f),
                        0.48f to Color.Black.copy(alpha = 0.18f),
                        0.62f to Color.Black.copy(alpha = 0.58f),
                        0.76f to Color.Black.copy(alpha = 0.90f),
                        0.88f to Color.Black.copy(alpha = 0.98f),
                        1.00f to Color.Black
                    )
                ))
            )
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .padding(start = 28.dp, end = 28.dp, bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(item.title.uppercase(), color = Color.White, fontSize = 30.sp, lineHeight = 34.sp,
                    fontWeight = FontWeight.Black, fontFamily = OpenSansFont, maxLines = 2, textAlign = TextAlign.Center)
                Spacer(Modifier.height(10.dp))
                val type = when (item.subjectType) {
                    1 -> "Movie"; 2 -> "Series"; 3 -> "Drama"; 4 -> "Anime"; 6 -> "TV Show"
                    else -> if (item.isSeries) "Series" else "Movie"
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    Text("RELEASED", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    if (item.rating.isNotBlank()) {
                        Spacer(Modifier.width(7.dp))
                        Text("★ ${item.rating}", style = TextStyle(
                            brush = Brush.linearGradient(listOf(Color(0xFFFFF3C4), Color(0xFFFFD76A), Gold, Color(0xFFFFE9A3), Color(0xFFB8860B))),
                            fontSize = 11.sp, fontWeight = FontWeight.Bold
                        ))
                    }
                    val meta = listOf(type, item.year.takeIf { it.isNotBlank() }, item.genre.takeIf { it.isNotBlank() })
                        .filterNotNull().joinToString("   |   ")
                    if (meta.isNotBlank()) {
                        Spacer(Modifier.width(7.dp))
                        Text(meta, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (item.description.isNotBlank()) {
                    Spacer(Modifier.height(14.dp))
                    Text(item.description, color = Color.White.copy(alpha = 0.94f), fontSize = 12.sp,
                        lineHeight = 18.sp, maxLines = 3, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                } else Spacer(Modifier.height(14.dp))
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    var watchFocused by remember { mutableStateOf(false) }
                    Box(Modifier.focusRequester(watchFocusRequester)
                        .focusProperties { up = navigationFocusRequester; right = saveFocusRequester }
                        .clip(RoundedCornerShape(40.dp)).background(Color.White)
                        .border(if (watchFocused) BorderStroke(2.dp, FlixoraFocusGoldShine) else BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)), RoundedCornerShape(40.dp))
                        .onFocusChanged { watchFocused = it.isFocused }.clickable(onClick = onWatch)
                        .graphicsLayer { val scale = if (watchFocused) 1.07f else 1f; scaleX = scale; scaleY = scale }
                        .padding(horizontal = 20.dp, vertical = 11.dp), contentAlignment = Alignment.Center) {
                        Text("▶   Watch now", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    var saveFocused by remember { mutableStateOf(false) }
                    Box(Modifier.size(40.dp).focusRequester(saveFocusRequester)
                        .focusProperties { up = navigationFocusRequester; left = watchFocusRequester; right = infoFocusRequester }
                        .border(1.2.dp, Color.White.copy(alpha = 0.82f), CircleShape)
                        .clip(CircleShape).background(if (saveFocused) Gold.copy(alpha = 0.26f) else Color.Transparent)
                        .border(if (saveFocused) BorderStroke(2.dp, FlixoraFocusGoldShine) else BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)), CircleShape)
                        .onFocusChanged { saveFocused = it.isFocused }.clickable(onClick = onSave)
                        .graphicsLayer { val scale = if (saveFocused) 1.12f else 1f; scaleX = scale; scaleY = scale }, contentAlignment = Alignment.Center) {
                        Canvas(Modifier.size(16.dp)) {
                            val w = size.width; val h = size.height
                            val path = androidx.compose.ui.graphics.Path().apply {
                                moveTo(w * .2f, h * .08f); lineTo(w * .8f, h * .08f); lineTo(w * .8f, h * .92f)
                                lineTo(w * .5f, h * .70f); lineTo(w * .2f, h * .92f); close()
                            }
                            drawPath(path, if (isSaved) Gold else Color.White,
                                style = if (isSaved) androidx.compose.ui.graphics.drawscope.Fill else androidx.compose.ui.graphics.drawscope.Stroke(width = 1.8.dp.toPx()))
                        }
                    }
                    var infoFocused by remember { mutableStateOf(false) }
                    Box(Modifier.size(40.dp).focusRequester(infoFocusRequester)
                        .focusProperties { up = navigationFocusRequester; left = saveFocusRequester }
                        .border(1.2.dp, Color.White.copy(alpha = 0.82f), CircleShape)
                        .clip(CircleShape).background(if (infoFocused) Gold.copy(alpha = 0.26f) else Color.Transparent)
                        .border(if (infoFocused) BorderStroke(2.dp, FlixoraFocusGoldShine) else BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)), CircleShape)
                        .onFocusChanged { infoFocused = it.isFocused }.clickable(onClick = onInfo)
                        .graphicsLayer { val scale = if (infoFocused) 1.12f else 1f; scaleX = scale; scaleY = scale }, contentAlignment = Alignment.Center) {
                        Text("ⓘ", color = Color.White, fontSize = 19.sp)
                    }
                }
            }
            if (count > 1) {
                Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    repeat(count) { page ->
                        Box(Modifier.clip(RoundedCornerShape(8.dp))
                            .background(if (page == index) Color.White else Color.White.copy(alpha = .38f))
                            .width(if (page == index) 24.dp else 6.dp).height(6.dp))
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {
                Text("▧", color = Color(0xFF555555), fontSize = 34.sp)
                Spacer(Modifier.height(6.dp))
                Text("Discover something to watch", color = Muted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun SectionHeading(title: String) {
    Text(title, color = MainText, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
        fontFamily = OpenSansFont, modifier = Modifier.padding(horizontal = 16.dp))
}

@Composable
private fun ContentRow(sectionKey: String, items: List<TvMediaItem>, focusRequesters: MutableMap<String, androidx.compose.ui.focus.FocusRequester>, rowStates: MutableMap<String, androidx.compose.foundation.lazy.LazyListState>, onUpToHero: (() -> Unit)? = null, onItemClick: (TvMediaItem, androidx.compose.ui.focus.FocusRequester) -> Unit) {
    val listState = remember(sectionKey) { rowStates.getOrPut(sectionKey) { androidx.compose.foundation.lazy.LazyListState() } }
    val screenWidth = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp
    val visibleCardCount = items.size.coerceAtMost(6).coerceAtLeast(1)
    val cardWidth = ((screenWidth - 32.dp - 10.dp * (visibleCardCount - 1)) / visibleCardCount)
        .coerceIn(132.dp, 210.dp)
    val cardShape = RoundedCornerShape(12.dp)
    LazyRow(
        state = listState,
        modifier = Modifier.fillMaxWidth().focusGroup(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        itemsIndexed(items, key = { _, item -> item.id }) { index, item ->
            val itemFocusRequester = remember(item.id, sectionKey) {
                focusRequesters.getOrPut(sectionKey + "::" + item.id) { androidx.compose.ui.focus.FocusRequester() }
            }
            var focused by remember(item.id) { mutableStateOf(false) }
            Column(
                modifier = Modifier
                    .width(cardWidth)
                    .clip(cardShape)
                    .background(Color(0xFF292929))
                    .border(if (focused) BorderStroke(2.dp, FlixoraFocusGoldShine) else BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)), cardShape)
                    .focusRequester(itemFocusRequester)
                    .onFocusChanged { focused = it.isFocused }
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown &&
                            event.key == Key.DirectionUp && onUpToHero != null
                        ) {
                            onUpToHero()
                            true
                        } else false
                    }
                    .clickable { onItemClick(item, itemFocusRequester) }
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f)
                        .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                        .background(Panel),
                    contentAlignment = Alignment.Center
                ) {
                    if (item.cover.isNotBlank()) {
                        AsyncImage(
                            model = item.cover,
                            contentDescription = item.title,
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text("▧", color = Color(0xFF555555), fontSize = 25.sp)
                    }
                }
                Box(
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp))
                        .background(Color(0xFF292929))
                        .padding(horizontal = 5.dp, vertical = 4.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        item.title, color = MainText, fontSize = 10.sp, maxLines = 1,
                        overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium,
                        fontFamily = OpenSansFont
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchResultRow(item: TvMediaItem, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val type = when (item.subjectType) {
        1 -> "Movie"
        2 -> "TV Series"
        3 -> "Drama"
        4 -> "Anime"
        6 -> "TV Show"
        else -> if (item.isSeries) "TV Series" else "Movie"
    }
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Panel)
            .background(if (focused) Color.White.copy(alpha = 0.06f) else Color.Transparent, RoundedCornerShape(12.dp))
            .border(if (focused) BorderStroke(2.5.dp, Gold) else BorderStroke(1.dp, Color.Transparent), RoundedCornerShape(12.dp))
            .onFocusChanged { focused = it.isFocused }
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        AsyncImage(
            model = item.cover,
            contentDescription = item.title,
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            modifier = Modifier.width(76.dp).height(108.dp).clip(RoundedCornerShape(8.dp))
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(item.title, color = MainText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                fontFamily = OpenSansFont, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (item.rating.isNotBlank()) {
                Text("★  ${item.rating}", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Text(type, color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun BrowserPoster(item: TvMediaItem, focusRequesters: MutableMap<String, androidx.compose.ui.focus.FocusRequester>, onClick: (androidx.compose.ui.focus.FocusRequester) -> Unit) {
    val itemFocusRequester = remember(item.id) { focusRequesters.getOrPut("Browser::" + item.id) { androidx.compose.ui.focus.FocusRequester() } }
    var focused by remember(item.id) { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(if (focused) BorderStroke(2.5.dp, Gold) else BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)), RoundedCornerShape(12.dp))
            .focusRequester(itemFocusRequester)
            .onFocusChanged { focused = it.isFocused }
            .clickable { onClick(itemFocusRequester) }
            .graphicsLayer {
                val scale = if (focused) 1.045f else 1f
                scaleX = scale
                scaleY = scale
            }
    ) {
        Box(
            Modifier.fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(12.dp))
                .background(Panel),
            contentAlignment = Alignment.Center
        ) {
            if (item.cover.isNotBlank()) {
                AsyncImage(
                    model = item.cover,
                    contentDescription = item.title,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text("▧", color = Color(0xFF555555), fontSize = 25.sp)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            item.title,
            color = MainText,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontFamily = OpenSansFont,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp)
        )
    }
}

@Composable
private fun Poster(item: TvMediaItem, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Column(Modifier.width(104.dp).clip(RoundedCornerShape(12.dp))
        .border(if (focused) BorderStroke(2.5.dp, Gold) else BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)), RoundedCornerShape(12.dp))
        .onFocusChanged { focused = it.isFocused }.clickable(onClick = onClick)) {
        Box(Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(RoundedCornerShape(topStart = 11.dp, topEnd = 11.dp))) {
            AsyncImage(item.cover, item.title, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        }
        Spacer(Modifier.height(4.dp))
        Text(item.title, color = MainText, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, fontFamily = OpenSansFont)
    }
}

@Composable
private fun Details(m: TvMediaItem, d: JSONObject?, back: () -> Unit, watch: () -> Unit, save: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Black)) {
        AsyncImage(m.backdrop.ifBlank { m.cover }, null, Modifier.fillMaxWidth().fillMaxHeight(.58f),
            contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Black).padding(horizontal = 42.dp, vertical = 25.dp)) {
            Text(m.title, color = MainText, fontSize = 29.sp, fontWeight = FontWeight.Bold, fontFamily = OpenSansFont)
            Text(m.year + " • " + m.rating + " • " + (if (m.isSeries) "Series" else "Movie"), color = Gold)
            Spacer(Modifier.height(8.dp))
            Text(m.description.ifBlank { d?.optString("description").orEmpty() }, color = Muted, fontSize = 14.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionButton("Watch Now", Modifier, watch); ActionButton("Save", Modifier, save); ActionButton("Back", Modifier, back)
            }
        }
    }
}

@Composable
private fun ActionButton(label: String, modifier: Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val primary = label.equals("Watch Now", true) || label.equals("Watch", true)
    val goldAction = label.equals("Remove", true) || label.equals("Unsaved", true)
    Box(
        modifier.height(42.dp).clip(RoundedCornerShape(if (primary) 40.dp else 22.dp))
            .background(if (primary) Color.White else if (goldAction) Gold else Color(0xFF202020))
            .background(if (focused && !primary && !goldAction) Color.White.copy(alpha = 0.08f) else Color.Transparent)
            .border(if (focused) BorderStroke(2.dp, Gold) else BorderStroke(1.dp, Color.Transparent), RoundedCornerShape(if (primary) 40.dp else 22.dp))
            .onFocusChanged { focused = it.isFocused }.clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (primary || goldAction) Color.Black else Color.White,
            fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = OpenSansFont)
    }
}

@Composable
private fun Center(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, color = Muted, fontSize = 16.sp, fontFamily = RobotoSlabFont)
    }
}

private fun browseKind(item: TvMediaItem): String {
    val section = item.sourceSection.lowercase()
    val genre = item.genre.lowercase()
    val anime = section.contains("anime") || genre.contains("anime") || genre.contains("animation")
    val drama = section.contains("drama") || genre.contains("drama")
    return when {
        anime -> "Anime"
        drama -> "Drama"
        item.subjectType == 1 || (item.subjectType == 0 && !item.isSeries) -> "Movies"
        item.subjectType == 2 || (item.subjectType == 0 && item.isSeries) -> "Web Series"
        item.subjectType == 6 -> "TV Shows"
        else -> "Other"
    }
}

private fun buildHomeDisplaySections(source: List<TvHomeSection>): List<TvHomeSection> {
    val merged = linkedMapOf<String, TvHomeSection>()
    source.filter { !it.isBanner && it.items.isNotEmpty() }.forEach { section ->
        val normalized = section.title.trim().replace(Regex("\\s+"), " ").lowercase()
        val key = section.isBanner.toString() + ":" + normalized
        val previous = merged[key]
        merged[key] = if (previous == null) section.copy(
            title = section.title.trim(), items = section.items.distinctBy { it.id }
        ) else previous.copy(
            items = (previous.items + section.items).distinctBy { it.id },
            ranked = previous.ranked || section.ranked
        )
    }
    val original = merged.values.toList()
    val result = original.toMutableList()
    val allItems = original.flatMap { it.items }.distinctBy { it.id }
    val animeItems = allItems.filter { browseKind(it) == "Anime" }
    fun addIfMissing(title: String, items: List<TvMediaItem>, ranked: Boolean = false) {
        if (items.isEmpty() || result.any { it.title.equals(title, ignoreCase = true) }) return
        result.add(TvHomeSection(title, items.distinctBy { it.id }, ranked, false))
    }
    addIfMissing("New Anime Releases", animeItems.sortedByDescending { it.year.toIntOrNull() ?: 0 })
    val ratedAnime = animeItems.mapNotNull { item ->
        item.rating.toDoubleOrNull()?.let { item to it }
    }.sortedByDescending { it.second }.map { it.first }
    addIfMissing("Top Rated Anime", ratedAnime, ranked = true)
    val theaters = original.filter {
        it.title.contains("theater", true) || it.title.contains("theatre", true) || it.title.contains("cinema", true)
    }.flatMap { it.items }.distinctBy { it.id }
    addIfMissing("Now In Theaters", theaters)
    val latest = original.filter {
        it.title.contains("latest", true) || it.title.contains("release", true) || it.title.contains("new", true)
    }.flatMap { it.items }.distinctBy { it.id }
    addIfMissing("Latest Releases", latest)
    return result
}