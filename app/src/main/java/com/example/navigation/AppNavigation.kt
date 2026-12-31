package com.example.navigation

import android.app.Activity
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.SuperWhisperApp
import com.example.components.BackdropBlurState
import com.example.components.BlurFadeDirection
import com.example.components.ChampagneGold
import com.example.components.NewYearBadge
import com.example.components.NewYearSeason
import com.example.components.backdropBlurEffect
import com.example.components.backdropBlurSource
import com.example.components.rememberBackdropBlurState
import com.example.engine.ModelDownloadState
import com.example.engine.ModelLoadState
import com.example.models.OverlayPhase
import com.example.models.ThemeMode
import com.example.screens.dictionary.DictionaryScreen
import com.example.screens.dictionary.DictionaryViewModel
import com.example.screens.home.HomeScreen
import com.example.screens.home.HomeViewModel
import com.example.screens.insights.InsightsScreen
import com.example.screens.insights.InsightsViewModel
import com.example.screens.overlayconfig.OverlayConfigScreen
import com.example.screens.onboarding.OnboardingScreen
import com.example.screens.settings.SettingsScreen
import com.example.screens.settings.SettingsViewModel
import com.example.screens.setup.ModelSetupScreen
import com.example.ui.theme.LocalSuperWhisperExtras
import com.example.ui.theme.SuperWhisperTheme
import com.example.services.TextPasteAccessibilityService
import com.example.utils.PermissionHelper
import com.example.utils.UpdateCheckResult
import com.example.utils.UpdateChecker
import kotlinx.coroutines.launch

object Routes {
    const val MAIN_TABS = "main_tabs"
    const val DICTATE = "dictate"
    const val INSIGHTS = "insights"
    const val DICTIONARY = "dictionary"
    const val SETTINGS = "settings"
    const val OVERLAY_CONFIG = "overlay_config"
}

private data class EditorialTab(
    val route: String,
    val label: String,
    val testTag: String,
)

private val editorialTabs = listOf(
    EditorialTab(
        route = Routes.DICTATE,
        label = "Dictate",
        testTag = "nav_dictate_tab",
    ),
    EditorialTab(
        route = Routes.INSIGHTS,
        label = "Insights",
        testTag = "nav_insights_tab",
    ),
    EditorialTab(
        route = Routes.DICTIONARY,
        label = "Dictionary",
        testTag = "nav_dictionary_tab",
    ),
    EditorialTab(
        route = Routes.SETTINGS,
        label = "Settings",
        testTag = "nav_settings_tab",
    ),
)

@Composable
fun SuperWhisperRoot(
    homeViewModel: HomeViewModel = viewModel(),
    insightsViewModel: InsightsViewModel = viewModel(),
    dictionaryViewModel: DictionaryViewModel = viewModel(),
    settingsViewModel: SettingsViewModel = viewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { editorialTabs.size })

    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()

    val appContainer = remember(context) {
        (context.applicationContext as SuperWhisperApp).container
    }
    val selectedBackend by appContainer.modelDownloader.selectedBackend.collectAsStateWithLifecycle()
    val downloadState by appContainer.modelDownloader.state.collectAsStateWithLifecycle()
    val modelLoadState by appContainer.transcriptionEngine.modelState.collectAsStateWithLifecycle()
    val isModelDownloaded = downloadState is ModelDownloadState.Ready
    val isModelReady = modelLoadState is ModelLoadState.Ready

    LaunchedEffect(selectedBackend, isModelDownloaded) {
        appContainer.switchableEngine.selectBackend(selectedBackend)
        if (isModelDownloaded) {
            appContainer.transcriptionEngine.warmUp()
        }
    }

    // Silently check GitHub Releases once after onboarding completes.
    LaunchedEffect(settingsState.preferences.hasCompletedOnboarding) {
        if (settingsState.preferences.hasCompletedOnboarding) {
            settingsViewModel.checkForUpdates(notifyIfAvailable = true)
        }
    }

    LaunchedEffect(settingsState.updateCheckResult) {
        val result = settingsState.updateCheckResult
        if (result is UpdateCheckResult.UpdateAvailable) {
            val res = snackbarHostState.showSnackbar(
                message = "Bolo! ${result.release.versionTag} is available",
                actionLabel = "Update",
                duration = SnackbarDuration.Long,
            )
            if (res == SnackbarResult.ActionPerformed) {
                UpdateChecker.openReleaseInBrowser(context, result.release.openUrl)
            }
        }
    }

    var pendingStartAfterPermission by remember { mutableStateOf(false) }
    var pendingDictationAfterMic by remember { mutableStateOf(false) }
    var showOverlayPermissionDialog by remember { mutableStateOf(false) }
    var showAutoPasteDisclosureDialog by remember { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        homeViewModel.refreshPermissions()
        settingsViewModel.refreshPermissions()
        if (!granted) {
            scope.launch {
                snackbarHostState.showSnackbar("Notification permission denied. Service can still run with limited status UI.")
            }
        }
    }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        homeViewModel.refreshPermissions()
        settingsViewModel.refreshPermissions()
        val shouldStart = pendingDictationAfterMic
        pendingDictationAfterMic = false
        if (granted && shouldStart) {
            homeViewModel.startDictation()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar(
                    if (granted) {
                        "Microphone permission granted for offline dictation."
                    } else {
                        "Microphone permission is required for offline speech-to-text."
                    },
                )
            }
        }
    }

    fun requestStartOverlayFlow() {
        homeViewModel.refreshPermissions()
        if (!PermissionHelper.canDrawOverlays(context)) {
            showOverlayPermissionDialog = true
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !PermissionHelper.hasNotificationPermission(context)
        ) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        val started = homeViewModel.setFloatingServiceEnabled(true)
        if (started) {
            scope.launch {
                snackbarHostState.showSnackbar("Floating pill started — switch apps to try it!")
            }
        }
    }

    // Re-check overlay, notification, and mic permissions whenever returning from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                homeViewModel.refreshPermissions()
                settingsViewModel.refreshPermissions()
                if (pendingStartAfterPermission && PermissionHelper.canDrawOverlays(context)) {
                    pendingStartAfterPermission = false
                    requestStartOverlayFlow()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Surface any runtime overlay service error cleanly
    LaunchedEffect(homeState.lastError) {
        homeState.lastError?.let { err ->
            snackbarHostState.showSnackbar(err)
            homeViewModel.clearError()
        }
    }

    SuperWhisperTheme(
        themeMode = settingsState.preferences.themeMode,
        fontMode = settingsState.preferences.fontMode,
        accentColor = settingsState.preferences.accentColor,
    ) {
        val extras = LocalSuperWhisperExtras.current
        val isDarkActive = when (settingsState.preferences.themeMode) {
            ThemeMode.DARK, ThemeMode.AMOLED -> true
            ThemeMode.LIGHT -> false
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
        }
        val view = LocalView.current
        if (!view.isInEditMode) {
            SideEffect {
                val window = (view.context as? Activity)?.window ?: return@SideEffect
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isDarkActive
                controller.isAppearanceLightNavigationBars = !isDarkActive
            }
        }
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route
        val showEditorialChrome = currentRoute == null || currentRoute == Routes.MAIN_TABS

        if (!settingsState.isPreferencesLoaded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
            )
            return@SuperWhisperTheme
        }

        if (!settingsState.preferences.hasCompletedOnboarding) {
            OnboardingScreen(
                permissions = settingsState.permissions,
                onRequestMicPermission = {
                    micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                },
                onRequestOverlayPermission = {
                    runCatching {
                        context.startActivity(PermissionHelper.createOverlaySettingsIntent(context))
                    }.onFailure {
                        scope.launch {
                            snackbarHostState.showSnackbar("Could not open overlay permission settings.")
                        }
                    }
                },
                onRequestAutoPastePermission = {
                    runCatching {
                        context.startActivity(PermissionHelper.createAccessibilitySettingsIntent())
                    }.onFailure {
                        scope.launch {
                            snackbarHostState.showSnackbar("Could not open Accessibility settings.")
                        }
                    }
                },
                onFinish = {
                    scope.launch {
                        appContainer.preferencesRepository.setOnboardingCompleted(true)
                    }
                },
            )
            return@SuperWhisperTheme
        }

        if (!isModelDownloaded) {
            ModelSetupScreen(
                selectedBackend = selectedBackend,
                onSelectBackend = { backend ->
                    appContainer.modelDownloader.selectBackend(backend)
                    appContainer.switchableEngine.selectBackend(backend)
                },
                downloadState = downloadState,
                availableStorageBytes = appContainer.modelDownloader.availableStorageBytes(),
                hasEnoughStorage = appContainer.modelDownloader.hasEnoughStorage(selectedBackend),
                isMeteredNetwork = appContainer.modelDownloader.isOnMeteredNetwork(),
                onStartDownload = {
                    appContainer.modelDownloader.startDownload { backend ->
                        appContainer.switchableEngine.selectBackend(backend)
                        appContainer.transcriptionEngine.warmUp()
                    }
                },
            )
            return@SuperWhisperTheme
        }

        val blurEnabled = settingsState.preferences.blurEffectsEnabled
        val showNewYearDecorations = remember { NewYearSeason.isActive() } &&
            settingsState.preferences.newYearDecorationsEnabled
        val backdropBlurState = rememberBackdropBlurState(enabled = blurEnabled)
        val safeDrawingPadding = WindowInsets.safeDrawing.asPaddingValues()
        val topOverlayPadding = safeDrawingPadding.calculateTopPadding() + 72.dp
        val bottomOverlayPadding = safeDrawingPadding.calculateBottomPadding() + 84.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                        .padding(bottom = if (showEditorialChrome) 74.dp else 8.dp),
                )
            },
        ) { _ ->
            Box(modifier = Modifier.fillMaxSize()) {
                NavHost(
                    navController = navController,
                    startDestination = Routes.MAIN_TABS,
                    enterTransition = {
                        fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 10 }
                    },
                    exitTransition = {
                        fadeOut(tween(140, easing = FastOutSlowInEasing)) +
                            slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { -it / 14 }
                    },
                    popEnterTransition = {
                        fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { -it / 10 }
                    },
                    popExitTransition = {
                        fadeOut(tween(140, easing = FastOutSlowInEasing)) +
                            slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { it / 14 }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .backdropBlurSource(backdropBlurState),
                ) {
                    composable(Routes.MAIN_TABS) {
                        HorizontalPager(
                            state = pagerState,
                            beyondViewportPageCount = 3,
                            key = { index -> editorialTabs[index].route },
                            modifier = Modifier.fillMaxSize(),
                        ) { page ->
                            when (page) {
                                0 -> HomeScreen(
                                    uiState = homeState,
                                    topContentPadding = topOverlayPadding,
                                    bottomContentPadding = bottomOverlayPadding,
                                    animateHeroGradient = pagerState.currentPage == 0 && !pagerState.isScrollInProgress,
                                    showNewYearDecorations = showNewYearDecorations,
                                    onTapToSpeak = {
                                        if (!isModelReady) return@HomeScreen
                                        val needsMic = homeState.dictationPhase == OverlayPhase.COLLAPSED ||
                                            homeState.dictationPhase == OverlayPhase.PREVIEW
                                        if (needsMic && !PermissionHelper.hasMicrophonePermission(context)) {
                                            pendingDictationAfterMic = true
                                            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        } else {
                                            homeViewModel.toggleTapToSpeak()
                                        }
                                    },
                                    onOpenInsights = {
                                        scope.launch {
                                            pagerState.animateScrollToPage(
                                                page = 1,
                                                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                                            )
                                        }
                                    },
                                    onStartInlineDictation = {
                                        if (!isModelReady) return@HomeScreen
                                        if (!PermissionHelper.hasMicrophonePermission(context)) {
                                            pendingDictationAfterMic = true
                                            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        } else {
                                            homeViewModel.startDictation()
                                        }
                                    },
                                    onToggleFloatingMic = {
                                        if (homeState.isServiceRunning) {
                                            homeViewModel.setFloatingServiceEnabled(false)
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Floating pill stopped.")
                                            }
                                        } else {
                                            requestStartOverlayFlow()
                                        }
                                    },
                                    onOpenOverlayConfig = {
                                        navController.navigate(Routes.OVERLAY_CONFIG) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onCopyText = { text ->
                                        if (homeViewModel.copyText(text)) {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Copied to clipboard")
                                            }
                                        }
                                    },
                                    onDeleteHistory = { entry ->
                                        homeViewModel.deleteHistoryEntry(entry)
                                        scope.launch {
                                            val res = snackbarHostState.showSnackbar(
                                                message = "Transcription deleted",
                                                actionLabel = "Undo",
                                                duration = SnackbarDuration.Short,
                                            )
                                            if (res == SnackbarResult.ActionPerformed) {
                                                homeViewModel.undoDeleteHistory()
                                            }
                                        }
                                    },
                                    onClearAllHistory = {
                                        homeViewModel.clearAllHistory()
                                        scope.launch {
                                            snackbarHostState.showSnackbar("All transcription history deleted")
                                        }
                                    },
                                    onHistoryQueryChange = { homeViewModel.updateHistoryQuery(it) },
                                    onSelectHistoryEntry = { homeViewModel.selectHistoryEntry(it) },
                                    onTestPadChange = { homeViewModel.updateTestPad(it) },
                                    onPasteTestPad = {
                                        val pasted = homeViewModel.pasteFromClipboard()
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (pasted) "Pasted from clipboard" else "Clipboard is empty",
                                            )
                                        }
                                    },
                                    onClearTestPad = { homeViewModel.clearTestPad() },
                                    onPauseResumeDictation = { homeViewModel.togglePause() },
                                    onStopDictation = { homeViewModel.stopDictation() },
                                    onInsertToTestPad = { text ->
                                        homeViewModel.insertDraftToTestPad(text)
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Inserted into Test Pad & copied")
                                        }
                                    },
                                    onDismissDictation = { homeViewModel.dismissDictation() },
                                )

                                1 -> {
                                    val insightsStats by insightsViewModel.stats.collectAsStateWithLifecycle()
                                    InsightsScreen(
                                        stats = insightsStats,
                                        topContentPadding = topOverlayPadding,
                                        bottomContentPadding = bottomOverlayPadding,
                                        animateDecorations = pagerState.currentPage == 1 && !pagerState.isScrollInProgress,
                                        showNewYearDecorations = showNewYearDecorations,
                                    )
                                }

                                2 -> {
                                    val dictionaryState by dictionaryViewModel.uiState.collectAsStateWithLifecycle()
                                    DictionaryScreen(
                                        uiState = dictionaryState,
                                        topContentPadding = topOverlayPadding,
                                        bottomContentPadding = bottomOverlayPadding,
                                        animateDecorations = pagerState.currentPage == 2 && !pagerState.isScrollInProgress,
                                        showNewYearDecorations = showNewYearDecorations,
                                        onHotwordsChange = { dictionaryViewModel.updateHotwords(it) },
                                        onContextPromptChange = { dictionaryViewModel.updateContextPrompt(it) },
                                        onSaveContextChanges = {
                                            dictionaryViewModel.saveContextChanges()
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Dictionary saved")
                                            }
                                        },
                                        onSelectRow = { dictionaryViewModel.selectRow(it) },
                                        onAddClick = { dictionaryViewModel.openAddDialog() },
                                        onEditRow = { dictionaryViewModel.openEditDialog(it) },
                                        onRemoveSelected = {
                                            val removed = dictionaryViewModel.removeSelectedReplacement()
                                            if (removed != null) {
                                                scope.launch {
                                                    val res = snackbarHostState.showSnackbar(
                                                        message = "Removed \"${removed.term}\"",
                                                        actionLabel = "Undo",
                                                        duration = SnackbarDuration.Short,
                                                    )
                                                    if (res == SnackbarResult.ActionPerformed) {
                                                        dictionaryViewModel.undoRemove()
                                                    }
                                                }
                                            }
                                        },
                                        onSaveReplacement = { heard, replaceWith ->
                                            dictionaryViewModel.saveReplacement(heard, replaceWith)
                                        },
                                        onDismissDialog = { dictionaryViewModel.dismissDialog() },
                                    )
                                }

                                3 -> SettingsScreen(
                                    uiState = settingsState,
                                    topContentPadding = topOverlayPadding,
                                    bottomContentPadding = bottomOverlayPadding,
                                    animateDecorations = pagerState.currentPage == 3 && !pagerState.isScrollInProgress,
                                    showNewYearDecorations = showNewYearDecorations,
                                    onOpenOverlayConfig = {
                                        navController.navigate(Routes.OVERLAY_CONFIG) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onSelectBackend = { backend ->
                                        settingsViewModel.selectSpeechBackend(backend) { alreadyDownloaded ->
                                            if (alreadyDownloaded) {
                                                scope.launch {
                                                    snackbarHostState.showSnackbar("Switched to ${backend.displayName}")
                                                }
                                            }
                                        }
                                    },
                                    onThemeSelected = { settingsViewModel.setThemeMode(it) },
                                    onFontModeSelected = { settingsViewModel.setFontMode(it) },
                                    onAccentColorSelected = { settingsViewModel.setAccentColor(it) },
                                    onBlurEffectsChanged = { settingsViewModel.setBlurEffectsEnabled(it) },
                                    onNewYearDecorationsChanged = { settingsViewModel.setNewYearDecorationsEnabled(it) },
                                    onLanguageSelected = { settingsViewModel.setDefaultLanguage(it) },
                                    onMicModeSelected = { settingsViewModel.setMicPermissionMode(it) },
                                    onAutoPasteOnStopChanged = { settingsViewModel.setAutoPasteOnStop(it) },
                                    onMinimalRecordingPillChanged = { settingsViewModel.setMinimalRecordingPill(it) },
                                    onHapticsChanged = { settingsViewModel.setHapticFeedback(it) },
                                    onAutoSaveChanged = { settingsViewModel.setAutoSaveHistory(it) },
                                    onCheckForUpdates = { settingsViewModel.checkForUpdates(notifyIfAvailable = false) },
                                    onOpenUpdateUrl = { url -> UpdateChecker.openReleaseInBrowser(context, url) },
                                    historyCount = homeState.totalHistoryCount,
                                    onClearAllHistory = {
                                        homeViewModel.clearAllHistory()
                                        scope.launch {
                                            snackbarHostState.showSnackbar("All transcription history deleted")
                                        }
                                    },
                                    onPauseAutoPasteForPayments = {
                                        val paused = TextPasteAccessibilityService.disableForPayments()
                                        settingsViewModel.refreshPermissions()
                                        homeViewModel.refreshPermissions()
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (paused) {
                                                    "Auto-Paste paused — safe to use payment apps."
                                                } else {
                                                    "Open Accessibility settings to turn off Auto-Paste."
                                                },
                                            )
                                        }
                                    },
                                    onOpenAccessibilitySettings = {
                                        runCatching {
                                            context.startActivity(PermissionHelper.createAccessibilitySettingsIntent())
                                        }.onFailure {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Could not open Accessibility settings.")
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }

                    composable(Routes.OVERLAY_CONFIG) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .windowInsetsPadding(WindowInsets.safeDrawing),
                        ) {
                            OverlayConfigScreen(
                                preferences = settingsState.preferences,
                                permissions = settingsState.permissions,
                                isServiceRunning = settingsState.isServiceRunning,
                                onBack = { navController.popBackStack() },
                                onToggleOverlay = { enable ->
                                    if (enable) {
                                        requestStartOverlayFlow()
                                    } else {
                                        settingsViewModel.setFloatingServiceEnabled(false)
                                    }
                                },
                                onStartService = { requestStartOverlayFlow() },
                                onStopService = {
                                    settingsViewModel.setFloatingServiceEnabled(false)
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Floating pill service stopped.")
                                    }
                                },
                                onRequestOverlayPermission = {
                                    pendingStartAfterPermission = true
                                    runCatching {
                                        context.startActivity(PermissionHelper.createOverlaySettingsIntent(context))
                                    }.onFailure {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Could not open overlay permission settings.")
                                        }
                                    }
                                },
                                onRequestNotificationPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                onRequestMicPermission = {
                                    micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                },
                                onRequestAutoPastePermission = {
                                    showAutoPasteDisclosureDialog = true
                                },
                                onAutoPasteOnStopChanged = {
                                    settingsViewModel.setAutoPasteOnStop(it)
                                },
                                onStyleSelected = { settingsViewModel.setOverlayStyle(it) },
                                onDockSideSelected = { settingsViewModel.setDockSide(it) },
                                onSizeSelected = { settingsViewModel.setButtonSize(it) },
                            )
                        }
                    }
                }

                if (showEditorialChrome) {
                    EditorialTopHeader(
                        title = "Bolo!",
                        blurEnabled = blurEnabled,
                        showNewYearDecorations = showNewYearDecorations,
                        backdropBlurState = backdropBlurState,
                        modifier = Modifier.align(Alignment.TopCenter),
                    )

                    FloatingPillBottomNav(
                        selectedTabIndex = pagerState.currentPage,
                        blurEnabled = blurEnabled,
                        showNewYearDecorations = showNewYearDecorations,
                        backdropBlurState = backdropBlurState,
                        onSelectTab = { index ->
                            scope.launch {
                                pagerState.animateScrollToPage(
                                    page = index,
                                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                                )
                            }
                        },
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }
        }

        if (showOverlayPermissionDialog) {
            AlertDialog(
                onDismissRequest = { showOverlayPermissionDialog = false },
                containerColor = MaterialTheme.colorScheme.surface,
                title = {
                    Text(
                        text = "Allow Display Over Other Apps",
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                text = {
                    Text(
                        "Bolo! uses Android's overlay permission to show the draggable floating pill above your other apps when your keyboard opens. Return here after enabling it to start the service.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showOverlayPermissionDialog = false
                            pendingStartAfterPermission = true
                            runCatching {
                                context.startActivity(PermissionHelper.createOverlaySettingsIntent(context))
                            }.onFailure {
                                scope.launch {
                                    snackbarHostState.showSnackbar("Could not open overlay settings.")
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        shape = CircleShape,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("dialog_open_overlay_settings"),
                    ) {
                        Text("Open Settings")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showOverlayPermissionDialog = false },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("Not Now", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
            )
        }

        if (showAutoPasteDisclosureDialog) {
            AlertDialog(
                onDismissRequest = { showAutoPasteDisclosureDialog = false },
                containerColor = MaterialTheme.colorScheme.surface,
                title = {
                    Text(
                        text = "Enable Auto-Paste Helper",
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                text = {
                    Text(
                        "To show the floating pill only when your keyboard opens and paste transcribed text into other apps' input fields, Bolo! uses Android's Accessibility Service.\n\n" +
                            "• Only inspects keyboard window bounds — never reads text or keystrokes\n" +
                            "• Only pastes when you trigger Stop or Insert\n" +
                            "• Strictly skips password fields\n\n" +
                            "Find \"Bolo! Auto-Paste\" in Accessibility Settings and turn it on.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showAutoPasteDisclosureDialog = false
                            runCatching {
                                context.startActivity(PermissionHelper.createAccessibilitySettingsIntent())
                            }.onFailure {
                                scope.launch {
                                    snackbarHostState.showSnackbar("Could not open Accessibility settings.")
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        shape = CircleShape,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("dialog_open_accessibility_settings"),
                    ) {
                        Text("Open Settings")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showAutoPasteDisclosureDialog = false },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("Not Now", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
            )
        }
    }
}

@Composable
private fun EditorialTopHeader(
    title: String,
    blurEnabled: Boolean,
    showNewYearDecorations: Boolean,
    backdropBlurState: BackdropBlurState,
    modifier: Modifier = Modifier,
) {
    val extras = LocalSuperWhisperExtras.current
    val baseBg = MaterialTheme.colorScheme.background

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (blurEnabled) {
                    Modifier.backdropBlurEffect(
                        state = backdropBlurState,
                        tint = baseBg.copy(alpha = if (backdropBlurState.isSupported) 0.56f else 0.84f),
                        blurRadius = 22.dp,
                        progressiveFadeFraction = 0.30f,
                        progressiveFadeDirection = BlurFadeDirection.TOP,
                    )
                } else {
                    Modifier.background(baseBg)
                },
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (showNewYearDecorations) {
                    NewYearBadge()
                }
            }
        }

        if (blurEnabled) {
            // Tail height masked progressively by DstIn inside backdropBlurEffect
            Spacer(Modifier.height(26.dp))
        } else {
            HorizontalDivider(color = extras.outlineSubtle)
        }
    }
}

@Composable
private fun FloatingPillBottomNav(
    selectedTabIndex: Int,
    blurEnabled: Boolean,
    showNewYearDecorations: Boolean,
    backdropBlurState: BackdropBlurState,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = LocalSuperWhisperExtras.current
    val baseBg = MaterialTheme.colorScheme.background

    // Bottom progressive blur fade mirroring the top bar (transparent when blur is off)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (blurEnabled) {
                    Modifier.backdropBlurEffect(
                        state = backdropBlurState,
                        tint = baseBg.copy(alpha = if (backdropBlurState.isSupported) 0.56f else 0.82f),
                        blurRadius = 22.dp,
                        progressiveFadeFraction = 0.45f,
                        progressiveFadeDirection = BlurFadeDirection.BOTTOM,
                    )
                } else {
                    Modifier
                },
            )
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
            )
            .padding(start = 16.dp, end = 16.dp, top = if (blurEnabled) 24.dp else 10.dp, bottom = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = if (blurEnabled) Color.Transparent else extras.surfaceElevated,
            border = BorderStroke(
                1.dp,
                if (showNewYearDecorations) {
                    ChampagneGold.copy(alpha = if (extras.isDark) 0.42f else 0.50f)
                } else {
                    extras.outlineSubtle.copy(alpha = if (blurEnabled) 0.9f else 1f)
                },
            ),
            shadowElevation = if (blurEnabled) 8.dp else 6.dp,
            modifier = Modifier
                .widthIn(max = 520.dp)
                .then(
                    if (blurEnabled) {
                        Modifier.backdropBlurEffect(
                            state = backdropBlurState,
                            tint = extras.surfaceElevated.copy(
                                alpha = if (backdropBlurState.isSupported) 0.58f else 0.84f,
                            ),
                            blurRadius = 22.dp,
                            shape = CircleShape,
                        )
                    } else {
                        Modifier
                    },
                ),
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                editorialTabs.forEachIndexed { index, tab ->
                    val selected = selectedTabIndex == index
                    val containerColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.Transparent
                        },
                        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                        label = "tab_bg_color",
                    )
                    val labelColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                        label = "tab_label_color",
                    )
                    Box(
                        modifier = Modifier
                            .heightIn(min = 42.dp)
                            .clip(CircleShape)
                            .background(containerColor)
                            .clickable { onSelectTab(index) }
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                            .testTag(tab.testTag),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = labelColor,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
