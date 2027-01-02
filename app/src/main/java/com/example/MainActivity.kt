package com.example

import android.app.Application
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Bundle
import android.view.Display
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.BookEngine
import com.example.data.DataUiState
import com.example.data.RefreshRateMode
import com.example.data.configureAppCheck
import com.example.data.onGoogleSignInClicked
import com.example.data.signOutUser
import com.example.ui.NoctisViewModel
import com.example.ui.components.NoctisLuxurySplash
import com.example.ui.screens.AnnotationsScreen
import com.example.ui.screens.ReaderScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShelfScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.MutedParchment
import com.example.ui.theme.NoctisTheme
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.WarmGoldBright
import com.example.ui.theme.WarmIvory
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class NoctisTab(
    val labelRes: Int,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
    val testTag: String
) {
    HOME(R.string.nav_shelf, Icons.Rounded.AutoStories, Icons.Outlined.AutoStories, "tab_shelf"),
    ANNOTATIONS(R.string.nav_annotations, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "tab_annotations"),
    STATS(R.string.nav_stats, Icons.Rounded.BarChart, Icons.Outlined.BarChart, "tab_stats"),
    SETTINGS(R.string.nav_settings, Icons.Rounded.Person, Icons.Outlined.Person, "tab_settings")
}

class MainActivity : ComponentActivity() {

    private var activeRefreshRateHz: Int = 60
    private var supportedRefreshRatesHz: List<Int> = listOf(60)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        configureAppCheck(this, intent)

        supportedRefreshRatesHz = querySupportedRefreshRates()
        activeRefreshRateHz = applyRefreshRateMode(RefreshRateMode.AUTO)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb())
        )

        setContent {
            NoctisTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = ObsidianBlack) {
                    NoctisRoot(
                        initialRefreshRateHz = activeRefreshRateHz,
                        supportedRefreshRatesHz = supportedRefreshRatesHz,
                        onApplyRefreshRateMode = { mode -> applyRefreshRateMode(mode) }
                    )
                }
            }
        }
    }

    private fun querySupportedRefreshRates(): List<Int> {
        return try {
            val displayManager = getSystemService(DisplayManager::class.java)
            val display = displayManager?.getDisplay(Display.DEFAULT_DISPLAY) ?: return listOf(60)
            val currentMode = display.mode
            display.supportedModes
                .filter {
                    it.physicalWidth == currentMode.physicalWidth &&
                        it.physicalHeight == currentMode.physicalHeight
                }
                .map { it.refreshRate.roundToInt().coerceAtLeast(60) }
                .distinct()
                .sorted()
                .ifEmpty { listOf(currentMode.refreshRate.roundToInt().coerceAtLeast(60)) }
        } catch (_: Exception) {
            listOf(60)
        }
    }

    private fun applyRefreshRateMode(mode: RefreshRateMode): Int {
        return try {
            val displayManager = getSystemService(DisplayManager::class.java)
            val display = displayManager?.getDisplay(Display.DEFAULT_DISPLAY) ?: return 60
            val currentMode = display.mode
            val matchingModes = display.supportedModes.filter {
                it.physicalWidth == currentMode.physicalWidth &&
                    it.physicalHeight == currentMode.physicalHeight
            }.ifEmpty { listOf(currentMode) }

            val targetMode = when (mode) {
                RefreshRateMode.AUTO, RefreshRateMode.HZ_120 -> {
                    matchingModes.filter { it.refreshRate >= 110f }.minByOrNull { abs(it.refreshRate - 120f) }
                        ?: matchingModes.filter { it.refreshRate >= 85f }.minByOrNull { abs(it.refreshRate - 90f) }
                        ?: matchingModes.maxByOrNull { it.refreshRate }
                        ?: currentMode
                }
                RefreshRateMode.HZ_90 -> {
                    matchingModes.minByOrNull { abs(it.refreshRate - 90f) } ?: currentMode
                }
                RefreshRateMode.HZ_60 -> {
                    matchingModes.minByOrNull { abs(it.refreshRate - 60f) } ?: currentMode
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val attrs = window.attributes
                attrs.preferredDisplayModeId = targetMode.modeId
                attrs.preferredRefreshRate = targetMode.refreshRate
                window.attributes = attrs
            }
            val resolvedHz = targetMode.refreshRate.roundToInt().coerceAtLeast(60)
            activeRefreshRateHz = resolvedHz
            resolvedHz
        } catch (_: Exception) {
            60
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        BookEngine.trimMemory(level)
    }
}

/**
 * Instant local-first startup: zero forced login wall, zero waiting for cloud!
 */
@Composable
private fun NoctisRoot(
    initialRefreshRateHz: Int,
    supportedRefreshRatesHz: List<Int>,
    onApplyRefreshRateMode: (RefreshRateMode) -> Int
) {
    val app = LocalContext.current.applicationContext as Application
    val vm: NoctisViewModel = viewModel(
        key = "local_noctis",
        factory = viewModelFactory {
            initializer { NoctisViewModel(app) }
        }
    )
    val booksState by vm.booksState.collectAsStateWithLifecycle()
    val isAppReady = booksState !is DataUiState.Loading

    // Splash plays once per cold launch and is completely removed from composition once exited
    var showSplash by rememberSaveable { mutableStateOf(true) }
    var mountMainShell by rememberSaveable { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBlack)) {
        if (mountMainShell || !showSplash) {
            MainAppShell(
                viewModel = vm,
                initialRefreshRateHz = initialRefreshRateHz,
                supportedRefreshRatesHz = supportedRefreshRatesHz,
                onApplyRefreshRateMode = onApplyRefreshRateMode
            )
        }

        AnimatedVisibility(
            visible = showSplash,
            enter = fadeIn(tween(0)),
            exit = fadeOut(tween(420, easing = FastOutSlowInEasing)) +
                scaleOut(
                    targetScale = 1.035f,
                    animationSpec = tween(420, easing = FastOutSlowInEasing)
                )
        ) {
            NoctisLuxurySplash(
                isAppReady = isAppReady,
                onFinished = {
                    mountMainShell = true
                    showSplash = false
                }
            )
        }
    }
}

@Composable
private fun MainAppShell(
    viewModel: NoctisViewModel,
    initialRefreshRateHz: Int,
    supportedRefreshRatesHz: List<Int>,
    onApplyRefreshRateMode: (RefreshRateMode) -> Int
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var activeTab by rememberSaveable { mutableStateOf(NoctisTab.HOME) }
    val snackbarHostState = remember { SnackbarHostState() }

    val cloudUser by viewModel.cloudUser.collectAsStateWithLifecycle()
    val booksState by viewModel.booksState.collectAsStateWithLifecycle()
    val annotationsState by viewModel.annotationsState.collectAsStateWithLifecycle()
    val sessionsState by viewModel.sessionsState.collectAsStateWithLifecycle()
    val foldersState by viewModel.foldersState.collectAsStateWithLifecycle()
    val preferences by viewModel.preferencesState.collectAsStateWithLifecycle()
    val scanStatus by viewModel.scanStatus.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val activeBook by viewModel.activeBook.collectAsStateWithLifecycle()
    val activeBookContent by viewModel.activeBookContent.collectAsStateWithLifecycle()
    val activeChapterIndex by viewModel.activeChapterIndex.collectAsStateWithLifecycle()
    val activeChapterContent by viewModel.activeChapterContent.collectAsStateWithLifecycle()
    val isChapterLoading by viewModel.isChapterLoading.collectAsStateWithLifecycle()
    val pendingJumpParagraph by viewModel.pendingJumpParagraph.collectAsStateWithLifecycle()
    val isContentLoading by viewModel.isContentLoading.collectAsStateWithLifecycle()
    val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()
    val syncMessage by viewModel.syncMessage.collectAsStateWithLifecycle()
    val isSyncingNow by viewModel.isSyncingNow.collectAsStateWithLifecycle()
    val coverVersion by viewModel.coverVersion.collectAsStateWithLifecycle()

    val books = (booksState as? DataUiState.Success)?.data.orEmpty()
    val allAnnotations = (annotationsState as? DataUiState.Success)?.data.orEmpty()
    val folders = (foldersState as? DataUiState.Success)?.data.orEmpty()
    val customApiKey by viewModel.customApiKeyState.collectAsStateWithLifecycle()
    val apiKeyTestStatus by viewModel.apiKeyTestStatus.collectAsStateWithLifecycle()
    val isTestingApiKey by viewModel.isTestingApiKey.collectAsStateWithLifecycle()
    val refreshRateMode by viewModel.refreshRateModeState.collectAsStateWithLifecycle()
    val cacheSizeBytes by viewModel.cacheSizeBytes.collectAsStateWithLifecycle()
    var activeRefreshRateHz by remember { mutableStateOf(initialRefreshRateHz) }

    LaunchedEffect(activeTab) {
        if (activeTab == NoctisTab.SETTINGS) {
            viewModel.refreshCacheSize()
        }
    }

    LaunchedEffect(refreshRateMode) {
        activeRefreshRateHz = onApplyRefreshRateMode(refreshRateMode)
    }

    LaunchedEffect(syncMessage) {
        val msg = syncMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSyncMessage()
        }
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) viewModel.scanSafFolder(treeUri)
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.importDocuments(uris)
    }

    val launchImportFiles: () -> Unit = {
        documentPickerLauncher.launch(
            arrayOf(
                "application/epub+zip",
                "application/pdf",
                "text/plain",
                "text/html",
                "text/markdown",
                "application/octet-stream",
                "*/*"
            )
        )
    }

    val openBook = activeBook
    if (openBook != null) {
        val currentBookAnnotations = remember(allAnnotations, openBook.id) {
            allAnnotations.filter { it.bookId == openBook.id }
        }
        ReaderScreen(
            book = openBook,
            content = activeBookContent,
            activeChapterIndex = activeChapterIndex,
            activeChapter = activeChapterContent,
            isChapterLoading = isChapterLoading,
            pendingJumpParagraph = pendingJumpParagraph,
            isLoading = isContentLoading,
            bookAnnotations = currentBookAnnotations,
            preferences = preferences,
            ttsState = ttsState,
            aiState = aiState,
            onClose = { viewModel.closeBook() },
            onRetryLoad = { viewModel.openBook(openBook, false) },
            onSelectChapter = { chIdx, pIdx -> viewModel.loadChapter(chIdx, pIdx) },
            onConsumePendingJump = { viewModel.consumePendingJumpParagraph() },
            onOpenApiKeySettings = {
                viewModel.closeBook()
                activeTab = NoctisTab.SETTINGS
            },
            onPositionChanged = { page, total, chapter, totalChapters, title ->
                viewModel.onReadingPositionChanged(openBook, page, total, chapter, totalChapters, title)
            },
            onUpdatePreferences = { transform -> viewModel.updatePreferences(transform) },
            onTtsToggle = { viewModel.toggleTts() },
            onTtsPlayFrom = { idx -> viewModel.playTtsFrom(idx) },
            onTtsPrev = { viewModel.ttsController.previous() },
            onTtsNext = { viewModel.ttsController.next() },
            onTtsRateChange = { rate -> viewModel.ttsController.updateRate(rate) },
            onTtsPitchChange = { pitch -> viewModel.ttsController.updatePitch(pitch) },
            onTtsSleepTimer = { mins -> viewModel.ttsController.setSleepTimer(mins) },
            onGenerateAiAnnotation = { bt, ct, ex -> viewModel.generateAiAnnotation(bt, ct, ex) },
            onGenerateChapterSummary = { bt, ct, body -> viewModel.generateChapterSummary(bt, ct, body) },
            onSaveAnnotation = { bookId, bookTitle, ch, page, ex, note, cat, col ->
                viewModel.saveManualHighlight(bookId, bookTitle, ch, page, ex, note, cat, col)
            },
            onResetAiState = { viewModel.resetAiState() }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(ObsidianBlack)) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBlack,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = SlateSurface,
                        contentColor = WarmIvory,
                        actionColor = ChampagneGold
                    )
                }
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = Color(0xFF0E1016),
                        contentColor = WarmIvory,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        NoctisTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = WarmGoldBright,
                                    selectedTextColor = WarmGoldBright,
                                    indicatorColor = GoldContainer,
                                    unselectedIconColor = MutedParchment.copy(alpha = 0.72f),
                                    unselectedTextColor = MutedParchment.copy(alpha = 0.72f)
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = Color(0xFF0E1016),
                        modifier = Modifier.statusBarsPadding()
                    ) {
                        NoctisTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = WarmGoldBright,
                                    selectedTextColor = WarmGoldBright,
                                    indicatorColor = GoldContainer,
                                    unselectedIconColor = MutedParchment,
                                    unselectedTextColor = MutedParchment
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
                        label = "tab_crossfade"
                    ) { tab ->
                        when (tab) {
                            NoctisTab.HOME -> ShelfScreen(
                                booksState = booksState,
                                scanStatus = scanStatus,
                                coverVersion = coverVersion,
                                onScanFolderClick = { folderPickerLauncher.launch(null) },
                                onImportFilesClick = launchImportFiles,
                                onOpenBook = { book, autoTts -> viewModel.openBook(book, autoTts) },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onMarkStatus = { book, st -> viewModel.markBookStatus(book, st) },
                                onDeleteBook = { viewModel.deleteBook(it) }
                            )
                            NoctisTab.ANNOTATIONS -> AnnotationsScreen(
                                annotationsState = annotationsState,
                                books = books,
                                aiState = aiState,
                                hasCustomApiKey = customApiKey.isNotBlank(),
                                onGenerateAiAnnotation = { bt, ct, ex -> viewModel.generateAiAnnotation(bt, ct, ex) },
                                onSaveAiAnnotation = { bookId, bt, ex, note, cat, col ->
                                    viewModel.saveManualHighlight(bookId, bt, "", 0, ex, note, cat, col)
                                },
                                onResetAiState = { viewModel.resetAiState() },
                                onDeleteAnnotation = { viewModel.deleteAnnotation(it) },
                                onJumpToBook = { id ->
                                    books.firstOrNull { it.id == id }?.let { viewModel.openBook(it, false) }
                                },
                                onOpenApiKeySettings = { activeTab = NoctisTab.SETTINGS }
                            )
                            NoctisTab.STATS -> StatsScreen(
                                books = books,
                                sessionsState = sessionsState,
                                preferences = preferences,
                                onUpdateDailyGoal = { mins ->
                                    viewModel.updatePreferences { it.copy(dailyGoalMinutes = mins) }
                                }
                            )
                            NoctisTab.SETTINGS -> SettingsScreen(
                                isCloudSignedIn = cloudUser != null,
                                userName = cloudUser?.displayName.orEmpty(),
                                userEmail = cloudUser?.email.orEmpty(),
                                isSyncing = isSyncingNow,
                                activeRefreshRateHz = activeRefreshRateHz,
                                supportedRefreshRatesHz = supportedRefreshRatesHz,
                                selectedRefreshRateMode = refreshRateMode,
                                onSelectRefreshRateMode = { mode -> viewModel.setRefreshRateMode(mode) },
                                preferences = preferences,
                                folders = folders,
                                savedGeminiApiKey = customApiKey,
                                apiKeyTestStatus = apiKeyTestStatus,
                                isTestingApiKey = isTestingApiKey,
                                onSaveGeminiApiKey = { key -> viewModel.saveCustomGeminiApiKey(key) },
                                onTestGeminiApiKey = { key -> viewModel.testCustomGeminiApiKey(key) },
                                onUpdatePreferences = { transform -> viewModel.updatePreferences(transform) },
                                onSignInCloud = {
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {
                                            viewModel.syncWithCloudOptional()
                                        },
                                        onAuthError = { errMsg ->
                                            scope.launch { snackbarHostState.showSnackbar(errMsg) }
                                        },
                                        scope = scope
                                    )
                                },
                                onManualSync = { viewModel.syncWithCloudOptional() },
                                onScanFolderClick = { folderPickerLauncher.launch(null) },
                                onRescanFolder = { viewModel.rescanSavedFolder(it) },
                                onRemoveFolder = { viewModel.removeFolder(it) },
                                cacheSizeBytes = cacheSizeBytes,
                                onClearCache = { viewModel.clearBookCache() },
                                onSignOut = {
                                    signOutUser(credentialManager, scope)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
