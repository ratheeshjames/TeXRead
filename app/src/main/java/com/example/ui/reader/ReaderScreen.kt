package com.example.ui.reader

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.domain.parser.TocEntry
import com.example.ui.ActiveReaderContent
import com.example.ui.theme.ReaderFontFamily
import com.example.ui.theme.ReaderSettings
import com.example.ui.theme.ReadingTheme
import com.example.ui.theme.SpacingPreset
import kotlinx.coroutines.launch
import org.json.JSONObject
import kotlin.math.roundToInt

@Composable
fun ReaderScreen(
    content: ActiveReaderContent?,
    isLoading: Boolean,
    settings: ReaderSettings,
    onBack: () -> Unit,
    onEditSource: (Long) -> Unit,
    onScrollChanged: (docId: Long, progress: Float, activeSectionId: String?) -> Unit,
    onFlushProgress: (docId: Long, progress: Float, activeSectionId: String?) -> Unit,
    onSelectTheme: (ReadingTheme) -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onLineHeightChange: (Float) -> Unit,
    onSpacingPresetChange: (SpacingPreset) -> Unit,
    onFontFamilyChange: (ReaderFontFamily) -> Unit,
    onHorizontalMarginChange: (Int) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    var showChrome by remember { mutableStateOf(true) }
    var showTypographySheet by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var searchCurrentMatch by remember { mutableIntStateOf(0) }
    var searchTotalMatches by remember { mutableIntStateOf(0) }

    var liveProgress by remember(content?.document?.id) {
        mutableFloatStateOf(content?.document?.readingProgress ?: 0f)
    }
    var activeSectionId by remember(content?.document?.id) {
        mutableStateOf(content?.document?.lastSectionId ?: content?.parsed?.toc?.firstOrNull()?.id)
    }
    var isWebViewReady by remember(content?.renderVersion) { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val htmlTemplate = remember {
        context.assets.open("katex/reader_template.html").bufferedReader().use { it.readText() }
    }

    DisposableEffect(content?.document?.id) {
        onDispose {
            content?.document?.id?.let { id ->
                onFlushProgress(id, liveProgress, activeSectionId)
            }
        }
    }

    BackHandler {
        when {
            drawerState.isOpen -> scope.launch { drawerState.close() }
            showSearchBar -> {
                showSearchBar = false
                searchQuery = ""
                webViewRef?.evaluateJavascript("window.clearSearch();", null)
            }
            else -> {
                content?.document?.id?.let { id ->
                    onFlushProgress(id, liveProgress, activeSectionId)
                }
                onBack()
            }
        }
    }

    // Live CSS variable injection without reloading DOM
    LaunchedEffect(settings, isWebViewReady, content?.renderVersion) {
        val wv = webViewRef ?: return@LaunchedEffect
        val activeContent = content ?: return@LaunchedEffect
        if (!isWebViewReady) return@LaunchedEffect
        val styleJson = settings.toWebViewStyleJson(activeContent.parsed.customColors)
        wv.setBackgroundColor(settings.theme.bgColor.toArgb())
        wv.evaluateJavascript("window.applyReaderStyle($styleJson);", null)
    }

    LaunchedEffect(searchQuery, isWebViewReady) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (!isWebViewReady || !showSearchBar) return@LaunchedEffect
        val escaped = JSONObject.quote(searchQuery)
        wv.evaluateJavascript("window.searchInDocument($escaped);", null)
    }

    val activeSectionLabel = remember(activeSectionId, content?.parsed?.toc) {
        content?.parsed?.toc?.firstOrNull { it.id == activeSectionId }?.plainTitle
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = drawerState.isOpen,
        drawerContent = {
            SwissTocDrawerSheet(
                documentTitle = content?.document?.title ?: "Outline",
                toc = content?.parsed?.toc ?: emptyList(),
                activeSectionId = activeSectionId,
                onSelectSection = { entry ->
                    activeSectionId = entry.id
                    webViewRef?.evaluateJavascript(
                        "window.scrollToSection(${JSONObject.quote(entry.id)});",
                        null
                    )
                    scope.launch { drawerState.close() }
                },
                onClose = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(settings.theme.bgColor)
        ) {
            if (isLoading || content == null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = "REFLOWING LATEX…",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                OfflineLatexWebView(
                    content = content,
                    htmlTemplate = htmlTemplate,
                    settings = settings,
                    onWebViewCreated = { webViewRef = it },
                    onRenderReady = { wv ->
                        isWebViewReady = true
                        val styleJson = settings.toWebViewStyleJson(content.parsed.customColors)
                        wv.evaluateJavascript("window.applyReaderStyle($styleJson);", null)
                        val savedProgress = content.document.readingProgress
                        if (savedProgress > 0.005f) {
                            wv.evaluateJavascript("window.restoreScrollPercent($savedProgress);", null)
                        }
                    },
                    onScrollProgress = { percent, secId ->
                        liveProgress = percent
                        val resolvedSec = secId.ifBlank { activeSectionId }
                        activeSectionId = resolvedSec
                        onScrollChanged(content.document.id, percent, resolvedSec)
                    },
                    onSingleTap = {
                        if (!showSearchBar) {
                            showChrome = !showChrome
                        }
                    },
                    onScrollDirection = { isScrollingUp ->
                        if (!isScrollingUp && showChrome && !showSearchBar) {
                            showChrome = false
                        } else if (isScrollingUp && !showChrome) {
                            showChrome = true
                        }
                    },
                    onSearchMatchesUpdated = { current, total ->
                        searchCurrentMatch = current
                        searchTotalMatches = total
                    }
                )
            }

            // Razor-thin 2dp persistent reading hairline when chrome is hidden
            if (!showChrome && content != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(2.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                        .align(Alignment.TopCenter)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(liveProgress.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }

            // Auto-hiding Swiss Top Chrome Bar (or In-Document Search Bar)
            AnimatedVisibility(
                visible = showChrome || showSearchBar,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                if (showSearchBar) {
                    SwissReaderSearchBar(
                        query = searchQuery,
                        currentMatch = searchCurrentMatch,
                        totalMatches = searchTotalMatches,
                        onQueryChange = { searchQuery = it },
                        onPrevMatch = { webViewRef?.evaluateJavascript("window.prevSearchMatch();", null) },
                        onNextMatch = { webViewRef?.evaluateJavascript("window.nextSearchMatch();", null) },
                        onClose = {
                            showSearchBar = false
                            searchQuery = ""
                            searchCurrentMatch = 0
                            searchTotalMatches = 0
                            webViewRef?.evaluateJavascript("window.clearSearch();", null)
                        }
                    )
                } else {
                    SwissReaderTopBar(
                        title = content?.document?.title ?: "TeXRead",
                        activeSection = activeSectionLabel,
                        hasToc = (content?.parsed?.toc?.isNotEmpty() == true),
                        onBack = {
                            content?.document?.id?.let { id ->
                                onFlushProgress(id, liveProgress, activeSectionId)
                            }
                            onBack()
                        },
                        onOpenSearch = {
                            showSearchBar = true
                            showChrome = true
                        },
                        onEditSource = {
                            content?.document?.id?.let { id ->
                                onFlushProgress(id, liveProgress, activeSectionId)
                                onEditSource(id)
                            }
                        },
                        onOpenToc = { scope.launch { drawerState.open() } }
                    )
                }
            }

            // Auto-hiding Minimal Bottom Utility Bar
            AnimatedVisibility(
                visible = showChrome && !showSearchBar && content != null,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                MinimalReaderBottomBar(
                    progress = liveProgress,
                    activeTheme = settings.theme,
                    onOpenTypography = { showTypographySheet = true }
                )
            }
        }
    }

    if (showTypographySheet) {
        TypographyControlSheet(
            settings = settings,
            onDismiss = { showTypographySheet = false },
            onSelectTheme = onSelectTheme,
            onFontSizeChange = onFontSizeChange,
            onLineHeightChange = onLineHeightChange,
            onSpacingPresetChange = onSpacingPresetChange,
            onFontFamilyChange = onFontFamilyChange,
            onHorizontalMarginChange = onHorizontalMarginChange
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun OfflineLatexWebView(
    content: ActiveReaderContent,
    htmlTemplate: String,
    settings: ReaderSettings,
    onWebViewCreated: (WebView) -> Unit,
    onRenderReady: (WebView) -> Unit,
    onScrollProgress: (Float, String) -> Unit,
    onSingleTap: () -> Unit,
    onScrollDirection: (Boolean) -> Unit,
    onSearchMatchesUpdated: (Int, Int) -> Unit
) {
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var lastLoadedVersion by remember { mutableStateOf(-1L) }

    val callbacks = remember {
        BridgeCallbacks(
            onScrollProgress = onScrollProgress,
            onSingleTap = onSingleTap,
            onScrollDirection = onScrollDirection,
            onSearchMatchesUpdated = onSearchMatchesUpdated,
            onRenderReady = onRenderReady
        )
    }
    callbacks.onScrollProgress = onScrollProgress
    callbacks.onSingleTap = onSingleTap
    callbacks.onScrollDirection = onScrollDirection
    callbacks.onSearchMatchesUpdated = onSearchMatchesUpdated
    callbacks.onRenderReady = onRenderReady

    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                setLayerType(View.LAYER_TYPE_HARDWARE, null)
                setBackgroundColor(settings.theme.bgColor.toArgb())
                isVerticalScrollBarEnabled = true
                isHorizontalScrollBarEnabled = false
                overScrollMode = View.OVER_SCROLL_NEVER

                with(this.settings) {
                    javaScriptEnabled = true
                    allowFileAccess = true
                    allowContentAccess = false
                    @Suppress("DEPRECATION")
                    allowFileAccessFromFileURLs = false
                    @Suppress("DEPRECATION")
                    allowUniversalAccessFromFileURLs = false
                    blockNetworkLoads = true
                    domStorageEnabled = false
                    cacheMode = WebSettings.LOAD_NO_CACHE
                    builtInZoomControls = false
                    displayZoomControls = false
                    setSupportZoom(false)
                    loadWithOverviewMode = false
                    useWideViewPort = false
                }

                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val url = request?.url ?: return true
                        val scheme = url.scheme?.lowercase()
                        if (scheme == "http" || scheme == "https" || scheme == "mailto") {
                            runCatching {
                                ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url.toString())))
                            }
                        }
                        return true
                    }
                }

                addJavascriptInterface(
                    TeXReadJsBridge(mainHandler, this, callbacks),
                    "TeXReadBridge"
                )
                onWebViewCreated(this)
            }
        },
        update = { webView ->
            webView.setBackgroundColor(settings.theme.bgColor.toArgb())
            if (lastLoadedVersion != content.renderVersion) {
                lastLoadedVersion = content.renderVersion
                val fullHtml = htmlTemplate.replace("__TEX_CONTENT_HTML__", content.parsed.htmlBody)
                webView.loadDataWithBaseURL(
                    "file:///android_asset/katex/",
                    fullHtml,
                    "text/html",
                    "UTF-8",
                    null
                )
            }
        },
        onRelease = { webView ->
            webView.removeJavascriptInterface("TeXReadBridge")
            webView.stopLoading()
            webView.destroy()
        },
        modifier = Modifier
            .fillMaxSize()
            .testTag("reader_katex_webview")
    )
}

private class BridgeCallbacks(
    var onScrollProgress: (Float, String) -> Unit,
    var onSingleTap: () -> Unit,
    var onScrollDirection: (Boolean) -> Unit,
    var onSearchMatchesUpdated: (Int, Int) -> Unit,
    var onRenderReady: (WebView) -> Unit
)

private class TeXReadJsBridge(
    private val mainHandler: Handler,
    private val webView: WebView,
    private val callbacks: BridgeCallbacks
) {
    @JavascriptInterface
    fun onScrollProgress(percent: Float, activeSectionId: String) {
        mainHandler.post { callbacks.onScrollProgress(percent, activeSectionId) }
    }

    @JavascriptInterface
    fun onSingleTap() {
        mainHandler.post { callbacks.onSingleTap() }
    }

    @JavascriptInterface
    fun onScrollDirection(isScrollingUp: Boolean) {
        mainHandler.post { callbacks.onScrollDirection(isScrollingUp) }
    }

    @JavascriptInterface
    fun onSearchMatchesUpdated(currentIndex: Int, totalCount: Int) {
        mainHandler.post { callbacks.onSearchMatchesUpdated(currentIndex, totalCount) }
    }

    @JavascriptInterface
    fun onRenderReady() {
        mainHandler.post { callbacks.onRenderReady(webView) }
    }
}

@Composable
private fun SwissReaderTopBar(
    title: String,
    activeSection: String?,
    hasToc: Boolean,
    onBack: () -> Unit,
    onOpenSearch: () -> Unit,
    onEditSource: () -> Unit,
    onOpenToc: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.97f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("reader_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Archive",
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!activeSection.isNullOrBlank()) {
                        Text(
                            text = activeSection,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onOpenSearch,
                    modifier = Modifier.testTag("reader_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Find in document",
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onEditSource,
                    modifier = Modifier.testTag("reader_edit_source_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.EditNote,
                        contentDescription = "Edit LaTeX source",
                        modifier = Modifier.size(20.dp)
                    )
                }

                if (hasToc) {
                    IconButton(
                        onClick = onOpenToc,
                        modifier = Modifier.testTag("reader_toc_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                            contentDescription = "Document Contents",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun SwissReaderSearchBar(
    query: String,
    currentMatch: Int,
    totalMatches: Int,
    onQueryChange: (String) -> Unit,
    onPrevMatch: () -> Unit,
    onNextMatch: () -> Unit,
    onClose: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.98f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Find in document…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reader_search_input")
                    )
                }
                if (query.isNotEmpty()) {
                    Text(
                        text = if (totalMatches > 0) "$currentMatch/$totalMatches" else "0/0",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }
                IconButton(
                    onClick = onPrevMatch,
                    enabled = totalMatches > 0,
                    modifier = Modifier.testTag("reader_search_prev")
                ) {
                    Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Previous match")
                }
                IconButton(
                    onClick = onNextMatch,
                    enabled = totalMatches > 0,
                    modifier = Modifier.testTag("reader_search_next")
                ) {
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Next match")
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("reader_search_close")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close search")
                }
            }
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.25f))
        }
    }
}

@Composable
private fun MinimalReaderBottomBar(
    progress: Float,
    activeTheme: ReadingTheme,
    onOpenTypography: () -> Unit
) {
    val percent = (progress * 100f).roundToInt().coerceIn(0, 100)

    Surface(
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.96f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            // Razor-thin 2dp full-width reading progress track
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.primary)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp)
            ) {
                // Tabular progress percentage
                Text(
                    text = "$percent%",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(44.dp)
                )

                // Quiet active theme indicator (tapping opens Comfort & Theme sheet)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clickable(onClick = onOpenTypography)
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .background(activeTheme.bgColor, RoundedCornerShape(2.dp))
                            .border(1.5.dp, activeTheme.accentColor, RoundedCornerShape(2.dp))
                    )
                    Text(
                        text = activeTheme.displayName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Clean Aa Typography & Theme Trigger (48dp touch height)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(40.dp)
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(4.dp)
                        )
                        .clickable(onClick = onOpenTypography)
                        .padding(horizontal = 16.dp)
                        .testTag("reader_typography_button")
                ) {
                    Text(
                        text = "Aa",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }
    }
}

@Composable
private fun SwissTocDrawerSheet(
    documentTitle: String,
    toc: List<TocEntry>,
    activeSectionId: String?,
    onSelectSection: (TocEntry) -> Unit,
    onClose: () -> Unit
) {
    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.background,
        drawerShape = RoundedCornerShape(0.dp),
        modifier = Modifier
            .width(308.dp)
            .fillMaxHeight()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 14.dp, bottom = 12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Outline",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = documentTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = "Close outline",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )

            if (toc.isEmpty()) {
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                ) {
                    Text(
                        text = "No sections found in this document.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(vertical = 8.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("reader_toc_list")
                ) {
                    itemsIndexed(toc, key = { _, item -> item.id }) { _, entry ->
                        val isActive = entry.id == activeSectionId
                        val indentDp = when (entry.level) {
                            1 -> 16.dp
                            2 -> 16.dp
                            else -> 32.dp
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isActive) MaterialTheme.colorScheme.surfaceContainerLow
                                    else Color.Transparent
                                )
                                .clickable { onSelectSection(entry) }
                                .padding(
                                    start = indentDp,
                                    end = 16.dp,
                                    top = 12.dp,
                                    bottom = 12.dp
                                )
                                .testTag("toc_item_${entry.id}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(2.5.dp)
                                    .height(16.dp)
                                    .background(
                                        if (isActive) MaterialTheme.colorScheme.primary
                                        else Color.Transparent
                                    )
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = entry.plainTitle,
                                style = when (entry.level) {
                                    1 -> MaterialTheme.typography.titleSmall
                                    2 -> MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium
                                    )
                                    else -> MaterialTheme.typography.bodySmall
                                },
                                color = if (isActive) {
                                    MaterialTheme.colorScheme.primary
                                } else if (entry.level == 3) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
