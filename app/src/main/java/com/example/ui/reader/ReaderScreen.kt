package com.example.ui.reader

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color as AndroidColor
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
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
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

    // Load offline HTML template once from assets/katex/reader_template.html
    val htmlTemplate = remember {
        context.assets.open("katex/reader_template.html").bufferedReader().use { it.readText() }
    }

    // Flush exact scroll progress when leaving reader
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

    // Inject dynamic CSS variables live into WebView without reloading DOM
    LaunchedEffect(settings, isWebViewReady, content?.renderVersion) {
        val wv = webViewRef ?: return@LaunchedEffect
        val activeContent = content ?: return@LaunchedEffect
        if (!isWebViewReady) return@LaunchedEffect
        val styleJson = settings.toWebViewStyleJson(activeContent.parsed.customColors)
        wv.setBackgroundColor(settings.theme.bgColor.toArgb())
        wv.evaluateJavascript("window.applyReaderStyle($styleJson);", null)
    }

    // Trigger in-document search whenever query changes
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
            TocDrawerSheet(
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
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Reflowing LaTeX equations…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                // Full-bleed hardware-accelerated offline KaTeX WebView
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
                        if (isScrollingUp && !showChrome) {
                            showChrome = true
                        }
                    },
                    onSearchMatchesUpdated = { current, total ->
                        searchCurrentMatch = current
                        searchTotalMatches = total
                    }
                )
            }

            // Subtle persistent hairline reading progress bar when chrome is hidden
            if (!showChrome && content != null) {
                LinearProgressIndicator(
                    progress = { liveProgress.coerceIn(0f, 1f) },
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                    trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(2.dp)
                        .align(Alignment.TopCenter)
                )
            }

            // Auto-hiding Top Bar (or In-Document Search Bar)
            AnimatedVisibility(
                visible = showChrome || showSearchBar,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                if (showSearchBar) {
                    ReaderSearchTopBar(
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
                    ReaderTopChromeBar(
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

            // Auto-hiding Bottom Reading Comfort & Progress Bar
            AnimatedVisibility(
                visible = showChrome && !showSearchBar && content != null,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                ReaderBottomChromeBar(
                    progress = liveProgress,
                    activeTheme = settings.theme,
                    onSelectTheme = onSelectTheme,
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

    // Keep latest callbacks accessible from JavascriptInterface without recreating WebView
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
                    blockNetworkLoads = true // Strictly enforces 100% offline execution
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
        mainHandler.post {
            callbacks.onScrollProgress(percent, activeSectionId)
        }
    }

    @JavascriptInterface
    fun onSingleTap() {
        mainHandler.post {
            callbacks.onSingleTap()
        }
    }

    @JavascriptInterface
    fun onScrollDirection(isScrollingUp: Boolean) {
        mainHandler.post {
            callbacks.onScrollDirection(isScrollingUp)
        }
    }

    @JavascriptInterface
    fun onSearchMatchesUpdated(currentIndex: Int, totalCount: Int) {
        mainHandler.post {
            callbacks.onSearchMatchesUpdated(currentIndex, totalCount)
        }
    }

    @JavascriptInterface
    fun onRenderReady() {
        mainHandler.post {
            callbacks.onRenderReady(webView)
        }
    }
}

@Composable
private fun ReaderTopChromeBar(
    title: String,
    activeSection: String?,
    hasToc: Boolean,
    onBack: () -> Unit,
    onOpenSearch: () -> Unit,
    onEditSource: () -> Unit,
    onOpenToc: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        shadowElevation = 3.dp,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("reader_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to Vault"
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!activeSection.isNullOrBlank()) {
                    Text(
                        text = activeSection,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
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
                    contentDescription = "Find in document"
                )
            }

            IconButton(
                onClick = onEditSource,
                modifier = Modifier.testTag("reader_edit_source_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.EditNote,
                    contentDescription = "Edit LaTeX source"
                )
            }

            if (hasToc) {
                IconButton(
                    onClick = onOpenToc,
                    modifier = Modifier.testTag("reader_toc_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                        contentDescription = "Document Outline"
                    )
                }
            }
        }
    }
}

@Composable
private fun ReaderSearchTopBar(
    query: String,
    currentMatch: Int,
    totalMatches: Int,
    onQueryChange: (String) -> Unit,
    onPrevMatch: () -> Unit,
    onNextMatch: () -> Unit,
    onClose: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
        shadowElevation = 4.dp,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Find in document…") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        Text(
                            text = if (totalMatches > 0) "$currentMatch/$totalMatches" else "0/0",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("reader_search_input")
            )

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
    }
}

@Composable
private fun ReaderBottomChromeBar(
    progress: Float,
    activeTheme: ReadingTheme,
    onSelectTheme: (ReadingTheme) -> Unit,
    onOpenTypography: () -> Unit
) {
    val percent = (progress * 100f).roundToInt().coerceIn(0, 100)

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        shadowElevation = 6.dp,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
                Text(
                    text = "$percent%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Quick 1-tap Eye-Care Theme Swatch Row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ReadingTheme.entries.forEach { theme ->
                        val selected = theme == activeTheme
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(theme.bgColor)
                                .border(
                                    width = if (selected) 2.5.dp else 1.2.dp,
                                    color = if (selected) theme.accentColor else theme.outlineColor,
                                    shape = CircleShape
                                )
                                .clickable { onSelectTheme(theme) }
                                .testTag("quick_theme_dot_${theme.id}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(theme.accentColor)
                            )
                        }
                    }
                }

                // Live Typography Control Sheet Trigger
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenTypography)
                        .testTag("reader_typography_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TextFields,
                            contentDescription = "Reading Typography Settings",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Aa",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TocDrawerSheet(
    documentTitle: String,
    toc: List<TocEntry>,
    activeSectionId: String?,
    onSelectSection: (TocEntry) -> Unit,
    onClose: () -> Unit
) {
    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .width(310.dp)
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
                    .padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "OUTLINE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = documentTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.Close, contentDescription = "Close outline")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            if (toc.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                ) {
                    Text(
                        text = "No section headings found in this LaTeX document.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("reader_toc_list")
                ) {
                    items(toc, key = { it.id }) { entry ->
                        val isActive = entry.id == activeSectionId
                        val indentDp = when (entry.level) {
                            1 -> 8.dp
                            2 -> 14.dp
                            else -> 28.dp
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isActive) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectSection(entry) }
                                .testTag("toc_item_${entry.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(
                                    start = indentDp,
                                    end = 12.dp,
                                    top = 10.dp,
                                    bottom = 10.dp
                                )
                            ) {
                                if (isActive) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(
                                    text = entry.plainTitle,
                                    style = when (entry.level) {
                                        1 -> MaterialTheme.typography.titleSmall
                                        2 -> MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold
                                        )
                                        else -> MaterialTheme.typography.bodySmall
                                    },
                                    color = if (isActive) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else if (entry.level == 3) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
