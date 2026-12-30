@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.Nightjar.Th3GradeLibraryKMP

import com.Nightjar.Th3GradeLibraryKMP.theme.expressiveButtonMorph
import com.Nightjar.Th3GradeLibraryKMP.theme.expressiveGlassMorph
import com.Nightjar.Th3GradeLibraryKMP.theme.bounceClick
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.window.core.layout.WindowWidthSizeClass
import androidx.window.core.layout.WindowHeightSizeClass
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import com.Nightjar.Th3GradeLibraryKMP.data.BookItem
import com.Nightjar.Th3GradeLibraryKMP.data.AllItems
import com.Nightjar.Th3GradeLibraryKMP.data.PlatformActionHandler
import com.Nightjar.Th3GradeLibraryKMP.network.SyncEngine
import com.Nightjar.Th3GradeLibraryKMP.theme.Th3GradeTheme
import com.Nightjar.Th3GradeLibraryKMP.theme.liquidGlass
import com.Nightjar.Th3GradeLibraryKMP.theme.parseHexColor
import com.Nightjar.Th3GradeLibraryKMP.ui.*
import com.Nightjar.Th3GradeLibraryKMP.navigation.*
import androidx.lifecycle.viewmodel.compose.viewModel
import com.Nightjar.Th3GradeLibraryKMP.viewmodel.AppViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.Image
import org.jetbrains.compose.resources.painterResource
import androidx.compose.ui.graphics.graphicsLayer
import com.Nightjar.Th3GradeLibraryKMP.generated.resources.Res
import com.Nightjar.Th3GradeLibraryKMP.generated.resources.*
import kotlin.math.roundToInt

@OptIn(ExperimentalAnimationApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun pageEntryLocals(
    isNavigatingBack: Boolean,
    seenKeysForScreen: androidx.compose.runtime.snapshots.SnapshotStateMap<String, Boolean>?,
    screenEntranceKey: String,
    isReturningFromPdf: Boolean,
    isSeenEmpty: Boolean = false,
    content: @Composable () -> Unit
) {
    androidx.compose.runtime.CompositionLocalProvider(
        com.Nightjar.Th3GradeLibraryKMP.theme.LocalIsNavigatingBack provides isNavigatingBack,
        com.Nightjar.Th3GradeLibraryKMP.theme.LocalSeenEntranceItems provides seenKeysForScreen,
        com.Nightjar.Th3GradeLibraryKMP.theme.LocalScreenEntranceKey provides screenEntranceKey,
        com.Nightjar.Th3GradeLibraryKMP.theme.LocalIsReturningFromPdf provides isReturningFromPdf
    ) {
        content()
    }
}

@Composable
fun App(
    platformActionHandler: PlatformActionHandler,
    systemAccentColor: String? = null,
    dynamicLightColorScheme: androidx.compose.material3.ColorScheme? = null,
    dynamicDarkColorScheme: androidx.compose.material3.ColorScheme? = null,
    initialBookId: String? = null,
    initialIsNote: Boolean = false,
    initialPage: String? = null,
    initialSearchQuery: String? = null,
    isProcessDeath: Boolean = false,
    onIntentConsumed: () -> Unit = {},
    bottomBannerAd: @Composable (() -> Unit)? = null
) {
    val appSettings by SyncEngine.appSettings.collectAsState()
    
    LaunchedEffect(platformActionHandler) {
        SyncEngine.platformActionHandler = platformActionHandler
    }

    val isDarkTheme = when (appSettings.theme) {
        "light" -> false
        "dark" -> true
        else -> androidx.compose.foundation.isSystemInDarkTheme()
    }

    val seedColorHex = if (appSettings.useMaterialYou && systemAccentColor != null) {
        systemAccentColor
    } else {
        appSettings.primaryColor
    }

    Th3GradeTheme(
        darkTheme = isDarkTheme,
        pureBlackMode = appSettings.pureBlackMode,
        pureWhiteMode = appSettings.pureWhiteMode,
        seedColorHex = seedColorHex,
        dynamicColorScheme = if (appSettings.useMaterialYou) {
            if (isDarkTheme) dynamicDarkColorScheme else dynamicLightColorScheme
        } else null
    ) {
        CompositionLocalProvider(
            LocalLayoutDirection provides LayoutDirection.Rtl,
            com.Nightjar.Th3GradeLibraryKMP.theme.LocalIsLowEndDevice provides (platformActionHandler?.isLowEndDevice() ?: false)
        ) {
            val isDirectShortcutLaunch = initialBookId != null || (initialPage != null && initialPage != "home")
            var showSplash by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(!isDirectShortcutLaunch) }

            val splashEffectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
            val splashFastEffectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
            val splashSpatialSpec = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
            androidx.compose.animation.AnimatedContent(
                targetState = showSplash,
                transitionSpec = {
                    (androidx.compose.animation.fadeIn(animationSpec = splashEffectsSpec) +
                     androidx.compose.animation.scaleIn(initialScale = 0.95f, animationSpec = splashSpatialSpec)) togetherWith
                    (androidx.compose.animation.fadeOut(animationSpec = splashFastEffectsSpec) +
                     androidx.compose.animation.scaleOut(targetScale = 1.02f, animationSpec = splashSpatialSpec))
                },
                label = "SplashTransition"
            ) { isSplash ->
                if (isSplash) {
                    com.Nightjar.Th3GradeLibraryKMP.ui.AnimatedSplashScreen(
                        onAnimationFinished = { 
                            showSplash = false 
                        }
                    )
                } else {
                    val themeVisualKey = "${isDarkTheme}_${appSettings.pureBlackMode}_${appSettings.pureWhiteMode}_$seedColorHex"
                    val previousThemeKey = remember { mutableStateOf(themeVisualKey) }
                    val themeWaveProgress = remember { androidx.compose.animation.core.Animatable(1f) }
                    val themeWaveSpec = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
                    val themeWaveColor = MaterialTheme.colorScheme.primary
                    LaunchedEffect(themeVisualKey) {
                        if (previousThemeKey.value != themeVisualKey) {
                            previousThemeKey.value = themeVisualKey
                            themeWaveProgress.snapTo(0f)
                            themeWaveProgress.animateTo(1f, animationSpec = themeWaveSpec)
                        }
                    }
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AppContent(
                                platformActionHandler = platformActionHandler,
                                isDark = isDarkTheme,
                                initialBookId = initialBookId,
                                initialIsNote = initialIsNote,
                                initialPage = initialPage,
                                initialSearchQuery = initialSearchQuery,
                                isProcessDeath = isProcessDeath,
                                onIntentConsumed = onIntentConsumed,
                                bottomBannerAd = bottomBannerAd
                            )
                            if (themeWaveProgress.value < 0.999f) {
                                // Clean Telegram-style radial ring wave (zero white strobe over controls)
                                androidx.compose.foundation.Canvas(
                                    modifier = Modifier.fillMaxSize().zIndex(999f)
                                ) {
                                    val p = themeWaveProgress.value
                                    val maxRadius = kotlin.math.sqrt(size.width * size.width + size.height * size.height) * 1.05f
                                    val radius = (maxRadius * p).coerceAtLeast(1f)
                                    val center = Offset(size.width * 0.5f, size.height * 0.72f)
                                    val fade = ((1f - p) * (1f - p)).coerceIn(0f, 1f)
                                    drawCircle(
                                        color = themeWaveColor.copy(alpha = fade * 0.20f),
                                        radius = radius,
                                        center = center,
                                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                                            width = (56f * (1f - p * 0.6f)).coerceAtLeast(2f)
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalAnimationApi::class, ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

val LocalStableStatusBarHeight = staticCompositionLocalOf { 24.dp }

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AppContent(
    platformActionHandler: PlatformActionHandler,
    isDark: Boolean,
    initialBookId: String?,
    initialIsNote: Boolean,
    initialPage: String?,
    initialSearchQuery: String?,
    isProcessDeath: Boolean = false,
    onIntentConsumed: () -> Unit,
    bottomBannerAd: @Composable (() -> Unit)? = null
) {
    val appSettings by SyncEngine.appSettings.collectAsState()
    val toastMessage by ToastManager.toastMessage.collectAsState()
    val scope = rememberCoroutineScope()

    
    // Hoisted scroll/list states for preserving positions across navigation
    val newsLazyGridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    val libraryHomeScrollState = androidx.compose.foundation.rememberScrollState()
    val initialBookIndex = remember(initialBookId, initialIsNote) {
        if (initialBookId != null && !initialIsNote) {
            AllItems.books.indexOfFirst { it.id == initialBookId }.takeIf { it >= 0 } ?: 0
        } else 0
    }
    val initialNoteIndex = remember(initialBookId, initialIsNote) {
        if (initialBookId != null && initialIsNote) {
            AllItems.notes.indexOfFirst { it.id == initialBookId }.takeIf { it >= 0 } ?: 0
        } else 0
    }
    val libraryBooksLazyGridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState(initialFirstVisibleItemIndex = initialBookIndex)
    val libraryNotesLazyGridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState(initialFirstVisibleItemIndex = initialNoteIndex)
    val bookmarksLazyGridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    val shortcutsLazyGridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    val aboutScrollState = androidx.compose.foundation.rememberScrollState()

    val viewModel: AppViewModel = viewModel()

    LaunchedEffect(isProcessDeath, initialPage, initialSearchQuery, initialBookId, initialIsNote) {
        viewModel.initLaunchState(
            isProcessDeath = isProcessDeath,
            initialPage = initialPage,
            initialSearchQuery = initialSearchQuery,
            initialBookId = initialBookId,
            initialIsNote = initialIsNote
        )
        onIntentConsumed()
    }

    val pageHistory = viewModel.pageHistory
    val page = viewModel.page
    val screenNavCounter by viewModel::screenNavCounter
    var isReturningFromPdf by viewModel::isReturningFromPdf

    val density = androidx.compose.ui.platform.LocalDensity.current
    val bottomBarHeightPx = with(density) { 200.dp.toPx() } // Safety height to slide completely off screen under nav bars
    var isBottomBarVisible by remember { mutableStateOf(true) }
    val bottomBarOffsetHeightPx by animateFloatAsState(
        targetValue = if (isBottomBarVisible) 0f else bottomBarHeightPx,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "bottomBarOffset"
    )

    var canCurrentPageScroll by remember { mutableStateOf(false) }
    var accumulatedScrollY by remember { mutableStateOf(0f) }
    val nestedScrollConnection = remember(canCurrentPageScroll) {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            override fun onPostScroll(
                consumed: androidx.compose.ui.geometry.Offset,
                available: androidx.compose.ui.geometry.Offset,
                source: androidx.compose.ui.input.nestedscroll.NestedScrollSource
            ): androidx.compose.ui.geometry.Offset {
                if (!canCurrentPageScroll || page == "home") {
                    isBottomBarVisible = true
                    accumulatedScrollY = 0f
                    return androidx.compose.ui.geometry.Offset.Zero
                }

                val delta = consumed.y
                if (delta == 0f) return androidx.compose.ui.geometry.Offset.Zero
                
                accumulatedScrollY += delta
                if (isBottomBarVisible) {
                    if (accumulatedScrollY < 0) {
                        if (accumulatedScrollY < -150f) {
                            isBottomBarVisible = false
                            accumulatedScrollY = 0f
                        }
                    } else {
                        accumulatedScrollY = 0f
                    }
                } else {
                    if (accumulatedScrollY > 0) {
                        if (accumulatedScrollY > 100f) {
                            isBottomBarVisible = true
                            accumulatedScrollY = 0f
                        }
                    } else {
                        accumulatedScrollY = 0f
                    }
                }
                
                return androidx.compose.ui.geometry.Offset.Zero
            }
        }
    }
    var isNavigatingBack by viewModel::isNavigatingBack

    fun popPage(): Boolean = viewModel.popPage()

    // Connect properties to SyncEngine (Unified Persistent Storage)
    val isGridView by SyncEngine.isGridView.collectAsState()
    val selectedCategory by SyncEngine.selectedCategory.collectAsState()

    var selectedItem by viewModel::selectedItem

    LaunchedEffect(page, selectedCategory, selectedItem) {
        isBottomBarVisible = true
        accumulatedScrollY = 0f
        canCurrentPageScroll = false
    }

    LaunchedEffect(isDark, page) {
        if (page != "pdf") {
            platformActionHandler.updateSystemBars(
                isLightStatusBars = !isDark,
                isLightNavigationBars = !isDark
            )
        }
    }
    var isSearchOpen by viewModel::isSearchOpen
    var searchQuery by viewModel::searchQuery

    var showOnboarding by remember { mutableStateOf(!appSettings.isOnboardingCompleted) }

    // Modal states hoisted in AppViewModel
    var isDrawerOpen by viewModel::isDrawerOpen
    var isAppSettingsOpen by viewModel::isAppSettingsOpen
    var isNewsSettingsOpen by viewModel::isNewsSettingsOpen
    var showClearCacheDialog by viewModel::showClearCacheDialog

    fun navigateTo(newPage: String) = viewModel.navigateTo(newPage)

    // Bookmarks list from SyncEngine (Persistent Cache)
    val savedItemIds by SyncEngine.savedBookmarks.collectAsState()
    val isTransitionActive = com.Nightjar.Th3GradeLibraryKMP.ui.TransitionTargetTracker.isTransitionActive
    val activeTargetId = com.Nightjar.Th3GradeLibraryKMP.ui.TransitionTargetTracker.activeTargetId

    val savedItems = remember(savedItemIds, isTransitionActive, isReturningFromPdf, activeTargetId) {
        com.Nightjar.Th3GradeLibraryKMP.core.SavedItemsSelector.select(
            savedKeys = savedItemIds.toSet(),
            activeTargetId = activeTargetId,
            isTransitionActive = isTransitionActive,
            isReturningFromPdf = isReturningFromPdf
        )
    }
    var pdfInitialPage by viewModel::pdfInitialPage

    // Centralized Unified Back Navigation Handler for ALL Platforms (Android, Desktop, Web, iOS)
    fun handleTopBarBack() {
        when (com.Nightjar.Th3GradeLibraryKMP.core.BackNavigator.decide(
            showClearCacheDialog = showClearCacheDialog,
            isDrawerOpen = isDrawerOpen,
            isNewsSettingsOpen = isNewsSettingsOpen,
            isAppSettingsOpen = isAppSettingsOpen,
            hasSelectedItem = selectedItem != null,
            page = page,
            canPopPage = viewModel.pageHistory.size > 1
        )) {
            com.Nightjar.Th3GradeLibraryKMP.core.BackNavigator.BackAction.CLOSE_CACHE_DIALOG -> showClearCacheDialog = false
            com.Nightjar.Th3GradeLibraryKMP.core.BackNavigator.BackAction.CLOSE_DRAWER -> isDrawerOpen = false
            com.Nightjar.Th3GradeLibraryKMP.core.BackNavigator.BackAction.CLOSE_NEWS_SETTINGS -> isNewsSettingsOpen = false
            com.Nightjar.Th3GradeLibraryKMP.core.BackNavigator.BackAction.CLOSE_APP_SETTINGS -> isAppSettingsOpen = false
            com.Nightjar.Th3GradeLibraryKMP.core.BackNavigator.BackAction.CLOSE_PDF -> {
                isNavigatingBack = true
                viewModel.clearSelectedItem()
            }
            com.Nightjar.Th3GradeLibraryKMP.core.BackNavigator.BackAction.NAVIGATE_HOME -> {
                isNavigatingBack = true
                navigateTo("home")
            }
            com.Nightjar.Th3GradeLibraryKMP.core.BackNavigator.BackAction.POP_PAGE -> {
                isNavigatingBack = true
                if (!popPage()) navigateTo("home")
            }
            com.Nightjar.Th3GradeLibraryKMP.core.BackNavigator.BackAction.STAY -> { /* stay */ }
        }
    }

    // Platform Back Handlers
    val isSettingsOpen = isAppSettingsOpen || isNewsSettingsOpen
    val backEnabled = showClearCacheDialog || isDrawerOpen || isSettingsOpen || page != "home" || selectedItem != null || pageHistory.size > 1
    PlatformBackHandler(enabled = backEnabled) {
        handleTopBarBack()
    }

    // Handle deep link / shortcut / notification parameters reactively
    LaunchedEffect(initialBookId, initialIsNote, initialPage, initialSearchQuery) {
        var consumed = false
        if (initialBookId != null) {
            val target = com.Nightjar.Th3GradeLibraryKMP.core.ItemResolver.findById(initialBookId)
            if (target != null) {
                SyncEngine.saveSelectedCategory(if (target.isNote) "notes" else "books")
                val list = if (target.isNote) AllItems.notes else AllItems.books
                val targetIdx = list.indexOfFirst { it.id == target.id }
                
                if (targetIdx >= 0) {
                    val state = if (target.isNote) libraryNotesLazyGridState else libraryBooksLazyGridState
                    scope.launch {
                        try {
                            state.scrollToItem(targetIdx)
                        } catch (_: Exception) {}
                    }
                }
                
                // Open directly into PDF reader with shared element transition
                com.Nightjar.Th3GradeLibraryKMP.ui.TransitionTargetTracker.activeTargetId = "card_${target.id}"
                com.Nightjar.Th3GradeLibraryKMP.ui.TransitionTargetTracker.isTransitionActive = true
                viewModel.pdfSourcePage = "list"
                viewModel.selectItem(target, SyncEngine.lastReadPages.value[target.id])
                consumed = true
            }
        } else if (initialPage != null) {
            navigateTo(initialPage)
            consumed = true
        }
        if (initialSearchQuery != null) {
            searchQuery = initialSearchQuery
            isSearchOpen = true
            consumed = true
        }
        if (consumed) {
            onIntentConsumed()
        }
    }

    // Auto-fetch on start when the app opens and splash screen finishes
    LaunchedEffect(Unit) {
        scope.launch(kotlinx.coroutines.Dispatchers.Default) {
            SyncEngine.fetchAndSync(forced = true)
        }
    }

    // First time install auto-fetch & notification permission: trigger only after onboarding finish
    LaunchedEffect(showOnboarding) {
        if (!showOnboarding) {
            if (!platformActionHandler.areNotificationsEnabled()) {
                kotlinx.coroutines.delay(600)
                platformActionHandler.requestNotificationPermission()
            }
            // Always sync when the app is fully opened by the user, regardless of background sync interval!
            scope.launch(kotlinx.coroutines.Dispatchers.Default) {
                SyncEngine.fetchAndSync(forced = true)
            }
        }
    }

    SharedTransitionLayout {
        CompositionLocalProvider(LocalSharedTransitionScope provides this@SharedTransitionLayout) {
            val adaptiveInfo = currentWindowAdaptiveInfo()
            val windowSizeClass = adaptiveInfo.windowSizeClass
            val widthClass = windowSizeClass.windowWidthSizeClass
            val heightClass = windowSizeClass.windowHeightSizeClass
            val isWide = widthClass != WindowWidthSizeClass.COMPACT
            val windowInfo = androidx.compose.ui.platform.LocalWindowInfo.current
            val density = androidx.compose.ui.platform.LocalDensity.current
            val screenWidthDp = with(density) { windowInfo.containerSize.width.toDp() }
        
            val currentNavBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val currentStatusBar = WindowInsets.statusBars.add(WindowInsets.captionBar).asPaddingValues().calculateTopPadding()

            // Dynamic per-system insets (landscape/foldables/tablets/flex-mode/DeX): never a fixed measurement.
            val isTabletop = adaptiveInfo.windowPosture.isTabletop
            val topBarHeightGlobal = com.Nightjar.Th3GradeLibraryKMP.adaptation.AdaptiveLayout.topBarHeight(heightClass, widthClass, isTabletop)
            val topBarPaddingVGlobal = com.Nightjar.Th3GradeLibraryKMP.adaptation.AdaptiveLayout.topBarPaddingV(heightClass, isTabletop)
            val topBarBlockHeight = currentStatusBar + topBarHeightGlobal + topBarPaddingVGlobal * 2
        
            val listBottomPadding = (if (isWide) 24.dp else 110.dp) + currentNavBar + (if (bottomBannerAd != null) 56.dp else 0.dp)

            Box(
                modifier = Modifier.fillMaxSize()
            ) {
                CompositionLocalProvider(LocalStableStatusBarHeight provides currentStatusBar) {
                Box(
                    modifier = Modifier.fillMaxSize()
                ) {
                // Background Orbs (Premium Liquid M3 Aesthetics) - Layer 0
                if (platformActionHandler?.isLowEndDevice() != true) {
                    Box(modifier = Modifier.fillMaxSize().zIndex(0f)) {
                    val orbSize = if (isWide) 200.dp else 300.dp
                    Box(
                        modifier = Modifier
                            .size(orbSize)
                            .align(Alignment.TopEnd)
                            .offset(x = (orbSize / 3), y = (-orbSize / 6))
                            .background(
                                Brush.radialGradient(
                                    listOf(
                                        parseHexColor(appSettings.primaryColor).copy(alpha = 0.15f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .size(orbSize)
                            .align(Alignment.BottomStart)
                            .offset(x = (-orbSize / 3), y = (orbSize / 3))
                            .background(
                                Brush.radialGradient(
                                    listOf(
                                        parseHexColor(appSettings.primaryColor).copy(alpha = 0.1f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                }
                }

                // Page Content (Always matches full content area edge-to-edge)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(nestedScrollConnection),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(if (page == "pdf") 500f else 10f)
                    ) {
                        val screenEntranceSeenMap = remember { mutableMapOf<String, androidx.compose.runtime.snapshots.SnapshotStateMap<String, Boolean>>() }
                        val oneUiOffsets = remember { mutableMapOf<String, androidx.compose.animation.core.Animatable<Float, androidx.compose.animation.core.AnimationVector1D>>() }
                        val saveableStateHolder = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
                        val pageSpatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()
                        val pageEffectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
                        val pageFastEffectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
                        val oneUiResetSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()

                        // Smoothly reset other screens' One UI pull-down offsets in the background when switching between tabs,
                        // but KEEP the current screen's offset intact when opening/closing the PDF reader.
                        LaunchedEffect(page) {
                            if (page != "pdf") {
                                oneUiOffsets.forEach { (key, anim) ->
                                    if (key != page && anim.value != 0f) {
                                        anim.animateTo(0f, oneUiResetSpec)
                                    }
                                }
                            }
                        }

                        androidx.compose.animation.AnimatedContent(
                            targetState = page,
                            modifier = Modifier.fillMaxSize(),
                            transitionSpec = {
                                val isToPdf = targetState == "pdf"
                                val isFromPdf = initialState == "pdf"
                                if (isToPdf) {
                                    fadeIn(animationSpec = pageEffectsSpec).togetherWith(
                                        fadeOut(animationSpec = pageFastEffectsSpec)
                                    ).apply { targetContentZIndex = 50f }
                                } else if (isFromPdf) {
                                    fadeIn(animationSpec = pageEffectsSpec).togetherWith(
                                        fadeOut(animationSpec = pageEffectsSpec)
                                    ).apply { targetContentZIndex = -1f }
                                } else {
                                    val pageOrder = listOf("home", "list", "news", "bookmarks", "shortcuts", "about")
                                    val initialIndex = pageOrder.indexOf(initialState).takeIf { it >= 0 } ?: 0
                                    val targetIndex = pageOrder.indexOf(targetState).takeIf { it >= 0 } ?: 0
                                    val direction = if (isNavigatingBack || targetIndex < initialIndex) 1 else -1
                                    (slideInHorizontally(initialOffsetX = { fullWidth -> fullWidth * direction }, animationSpec = pageSpatialSpec) + fadeIn(animationSpec = pageEffectsSpec)).togetherWith(
                                        slideOutHorizontally(targetOffsetX = { fullWidth -> -fullWidth * direction }, animationSpec = pageSpatialSpec) + fadeOut(animationSpec = pageFastEffectsSpec)
                                    )
                                }
                            },
                            label = "PageContent"
                        ) { targetPage ->
                            val currentTransition = this@AnimatedContent.transition
                            LaunchedEffect(currentTransition.currentState, currentTransition.targetState, targetPage) {
                                if (currentTransition.currentState == currentTransition.targetState && page != "pdf") {
                                    com.Nightjar.Th3GradeLibraryKMP.ui.TransitionTargetTracker.isTransitionActive = false
                                    com.Nightjar.Th3GradeLibraryKMP.ui.TransitionTargetTracker.activeTargetId = null
                                }
                            }
                            val pageContentPadding = PaddingValues(
                                end = if (isWide && targetPage in listOf("home", "list", "news", "bookmarks", "shortcuts", "about")) 90.dp else 0.dp
                            )
                            val innerHorizontalInsets = if (targetPage != "pdf") WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal) else WindowInsets(0, 0, 0, 0)
                            val pageOneUiOffset = remember(targetPage) {
                                oneUiOffsets.getOrPut(targetPage) { androidx.compose.animation.core.Animatable(0f) }
                            }
                            val oneUiModifier = if (targetPage != "pdf") {
                                Modifier.oneUiReachability(
                                    enabled = true,
                                    resetWhenDisabled = false,
                                    resetKey = null,
                                    stateOffset = pageOneUiOffset
                                )
                            } else Modifier
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .windowInsetsPadding(innerHorizontalInsets)
                                    .padding(pageContentPadding)
                                    .then(oneUiModifier),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                val seenKeysForScreen = remember(targetPage, screenNavCounter) {
                                    screenEntranceSeenMap.getOrPut("${targetPage}_$screenNavCounter") { androidx.compose.runtime.mutableStateMapOf() }
                                }
                                CompositionLocalProvider(
                                    LocalAnimatedVisibilityScope provides this@AnimatedContent,
                                    com.Nightjar.Th3GradeLibraryKMP.theme.LocalIsNavigatingBack provides isNavigatingBack,
                                    com.Nightjar.Th3GradeLibraryKMP.theme.LocalSeenEntranceItems provides seenKeysForScreen,
                                    com.Nightjar.Th3GradeLibraryKMP.theme.LocalScreenEntranceKey provides "${targetPage}_$screenNavCounter",
                                    com.Nightjar.Th3GradeLibraryKMP.theme.LocalIsReturningFromPdf provides isReturningFromPdf
                                ) {
                                    saveableStateHolder.SaveableStateProvider(targetPage) {
                                        when (targetPage) {
                                            "home" -> RenderHomeDestination(
                                                isGridView = isGridView,
                                                searchQuery = searchQuery,
                                                onSearchQueryChange = { searchQuery = it },
                                                onNavigateToCategory = {
                                                    SyncEngine.saveSelectedCategory(it)
                                                    navigateTo("list")
                                                },
                                                onNavigateToPdf = {
                                                    viewModel.selectItem(it, SyncEngine.lastReadPages.value[it.id])
                                                },
                                                isDark = isDark,
                                                onToggleViewMode = { SyncEngine.saveGridView(!isGridView) },
                                                isSearchOpen = isSearchOpen,
                                                onToggleSearch = { isSearchOpen = !isSearchOpen },
                                                onVoiceSearchTrigger = {
                                                    platformActionHandler.showToast("جاري الاستماع للبحث الصوتي...")
                                                },
                                                bottomPadding = listBottomPadding,
                                                onScrollableStateChanged = { canCurrentPageScroll = it },
                                                scrollState = libraryHomeScrollState
                                            )
                                            "list" -> RenderListDestination(
                                                category = selectedCategory ?: "books",
                                                isGridView = isGridView,
                                                searchQuery = searchQuery,
                                                onSearchQueryChange = { searchQuery = it },
                                                onNavigateToCategory = {
                                                    SyncEngine.saveSelectedCategory(it)
                                                    navigateTo("list")
                                                },
                                                onNavigateToPdf = {
                                                    viewModel.selectItem(it, SyncEngine.lastReadPages.value[it.id])
                                                },
                                                isDark = isDark,
                                                onToggleViewMode = { SyncEngine.saveGridView(!isGridView) },
                                                isSearchOpen = isSearchOpen,
                                                onToggleSearch = { isSearchOpen = !isSearchOpen },
                                                onVoiceSearchTrigger = {
                                                    platformActionHandler.showToast("جاري الاستماع للبحث الصوتي...")
                                                },
                                                bottomPadding = listBottomPadding,
                                                onScrollableStateChanged = { canCurrentPageScroll = it },
                                                lazyGridState = if (selectedCategory == "books") libraryBooksLazyGridState else libraryNotesLazyGridState
                                            )
                                            "news" -> RenderNewsDestination(
                                                onOpenSettings = { isNewsSettingsOpen = true },
                                                onItemClick = { url, _ ->
                                                    platformActionHandler.openCustomTab(url, appSettings.primaryColor)
                                                },
                                                isDark = isDark,
                                                bottomPadding = listBottomPadding,
                                                onScrollableStateChanged = { canCurrentPageScroll = it },
                                                lazyGridState = newsLazyGridState
                                            )
                                            "bookmarks" -> RenderBookmarksDestination(
                                                savedItems = savedItems,
                                                savedItemIds = savedItemIds,
                                                isTransitionActive = isTransitionActive,
                                                isReturningFromPdf = isReturningFromPdf,
                                                activeTargetId = activeTargetId,
                                                isDark = isDark,
                                                onNavigateToPdf = { item, pageIdx ->
                                                    viewModel.selectItem(item, pageIdx, fromBookmarks = true)
                                                },
                                                bottomPadding = listBottomPadding,
                                                onScrollableStateChanged = { canCurrentPageScroll = it },
                                                lazyGridState = bookmarksLazyGridState
                                            )
                                            "shortcuts" -> RenderShortcutsDestination(
                                                platformActionHandler = platformActionHandler,
                                                isDark = isDark,
                                                bottomPadding = listBottomPadding,
                                                onScrollableStateChanged = { canCurrentPageScroll = it },
                                                lazyGridState = shortcutsLazyGridState
                                            )
                                            "about" -> RenderAboutDestination(
                                                onOpenUrl = { url ->
                                                    platformActionHandler.showToast("تحويل إلى تليغرام...")
                                                    platformActionHandler.openUrl(url)
                                                },
                                                isDark = isDark,
                                                bottomPadding = listBottomPadding,
                                                onScrollableStateChanged = { canCurrentPageScroll = it },
                                                scrollState = aboutScrollState
                                            )
                                            "pdf" -> {
                                                val currentItem = selectedItem
                                                if (currentItem != null) {
                                                    RenderPdfDestination(
                                                        item = currentItem,
                                                        savedItemIds = savedItemIds,
                                                        onToggleBookmark = { pageIdx ->
                                                            val result = com.Nightjar.Th3GradeLibraryKMP.core.BookmarkActions.toggle(currentItem, pageIdx)
                                                            platformActionHandler.showToast(result.toastMessage)
                                                        },
                                                        onClose = { handleTopBarBack() },
                                                        initialPage = pdfInitialPage,
                                                        isDark = isDark,
                                                        isFromBookmarks = viewModel.isFromBookmarks,
                                                        sourcePage = viewModel.pdfSourcePage
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                }

                // --- Floating App Bar (Always visible except PDF, WebView, and Onboarding) ---
                androidx.compose.animation.AnimatedVisibility(
                    visible = !showOnboarding && page != "pdf" && page != "web",
                    enter = slideInVertically(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()) { -it } + fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
                    exit = slideOutVertically(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()) { -it } + fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
                    modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().zIndex(200f).then(
                        if (LocalSharedTransitionScope.current != null) {
                            with(LocalSharedTransitionScope.current!!) {
                                Modifier.renderInSharedTransitionScopeOverlay(zIndexInOverlay = 50f)
                            }
                        } else Modifier
                    )
                ) {
                    val topBarHeight = topBarHeightGlobal
                    val topBarPaddingV = topBarPaddingVGlobal
                    // Wide windows show the floating side rail at the END edge (RTL left) - reserve its width so the top bar never collides with it.
                    // NOTE: the reader page ("pdf") is the TOP-MOST layer covering everything below it,
                    // so the side rail must NOT appear over it on wide screens.
                    val sideRailVisible = !showOnboarding && (page in listOf("home", "list", "news", "bookmarks", "shortcuts", "about")) && page != "pdf" && isWide
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.statusBars.add(WindowInsets.captionBar))
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                            .padding(
                                start = if (isWide) 24.dp else 16.dp,
                                end = (if (isWide) 24.dp else 16.dp) + if (sideRailVisible) 96.dp else 0.dp,
                                top = topBarPaddingV,
                                bottom = topBarPaddingV
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 1. Detached Floating Elements (Circle Back/Icon + Oval Title Pill)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // A. Circular Detached Island: Back Button or App Icon
                                val backBtnInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                                Box(
                                    modifier = Modifier
                                        .size(topBarHeight)
                                        .expressiveGlassMorph(
                                            isDark = isDark,
                                            restRadius = topBarHeight / 2,
                                            pressedRadius = 12.dp,
                                            pressedScale = 0.90f,
                                            alpha = 0.95f,
                                            interactionSource = backBtnInteraction
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = (page != "home"),
                                        enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) + scaleIn(initialScale = 0.4f, animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()) + expandHorizontally(expandFrom = Alignment.Start, animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()),
                                        exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) + scaleOut(targetScale = 0.75f, animationSpec = MaterialTheme.motionScheme.fastSpatialSpec())
                                    ) {
                                        IconButton(
                                            onClick = {
                                                handleTopBarBack()
                                            },
                                            interactionSource = backBtnInteraction,
                                            modifier = Modifier.size(topBarHeight)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ChevronRight,
                                                contentDescription = "Back",
                                                tint = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }

                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = (page == "home"),
                                        enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) + scaleIn(initialScale = 0.4f, animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()) + expandHorizontally(expandFrom = Alignment.Start, animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()),
                                        exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) + scaleOut(targetScale = 0.75f, animationSpec = MaterialTheme.motionScheme.fastSpatialSpec())
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(topBarHeight - 8.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.radialGradient(
                                                        listOf(
                                                            parseHexColor(appSettings.primaryColor).copy(alpha = 0.5f),
                                                            Color.Transparent
                                                        )
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Image(
                                                painter = painterResource(com.Nightjar.Th3GradeLibraryKMP.generated.resources.Res.drawable.app_icon),
                                                contentDescription = "App Icon",
                                                modifier = Modifier.size(topBarHeight - 16.dp).clip(CircleShape)
                                            )
                                        }
                                    }
                                }

                                // B. Oval Detached Island: Screen Name Title
                                var savedTitle by remember { mutableStateOf("مكتبة الثالث متوسط") }
                                val appBarTitleRaw = when (page) {
                                    "news" -> "آخر الأخبار"
                                    "bookmarks" -> "المحفوظات"
                                    "shortcuts" -> "إضافة اختصار"
                                    "about" -> "حول التطبيق"
                                    "list" -> if (selectedCategory == "books") "الكتب الرسمية" else "الملازم الدراسية"
                                    else -> "مكتبة الثالث متوسط"
                                }
                                if (page != "pdf" && page != "error") {
                                    savedTitle = appBarTitleRaw
                                }

                                Box(
                                    modifier = Modifier
                                        .height(topBarHeight)
                                        .liquidGlass(isDark, borderRadius = topBarHeight / 2, alpha = 0.95f)
                                        .padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AnimatedContent(
                                        targetState = savedTitle,
                                        transitionSpec = {
                                            (slideInVertically { height -> height / 2 } + fadeIn(tween(220)))
                                                .togetherWith(slideOutVertically { height -> -height / 2 } + fadeOut(tween(220)))
                                        },
                                        label = "titleTransition"
                                    ) { targetTitle ->
                                        Text(
                                            text = targetTitle,
                                            fontSize = if (isWide) 15.sp else 17.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = if (targetTitle == "مكتبة الثالث متوسط") com.Nightjar.Th3GradeLibraryKMP.theme.KufiReemFontFamily else null,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            // 2. Detached Actions: Separate Floating Circular Buttons
                            // Hidden while the side drawer is open so nothing overlaps the drawer panel.
                            androidx.compose.animation.AnimatedVisibility(
                                visible = !isDrawerOpen,
                                enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.6f, animationSpec = spring(dampingRatio = 0.6f, stiffness = 300f)),
                                exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.6f, animationSpec = tween(140))
                            ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val actionSpatialOffsetSpec = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()
                                val actionSpatialSizeSpec = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntSize>()
                                val actionFastSpatialFloatSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
                                val actionEffectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
                                val actionFastEffectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
                                AnimatedContent(
                                    targetState = page,
                                    transitionSpec = {
                                        val isGoingToPdf = targetState == "pdf"
                                        val isComingFromPdf = initialState == "pdf"
                                        if (isGoingToPdf) {
                                            // Slide straight UP into the top edge and vanish without crossing into the side navigation rail
                                            (fadeIn(tween(180))).togetherWith(
                                                slideOutVertically(targetOffsetY = { -it }, animationSpec = spring(dampingRatio = 0.8f, stiffness = 320f)) +
                                                fadeOut(tween(150))
                                            ).using(SizeTransform(clip = false))
                                        } else if (isComingFromPdf) {
                                            (slideInVertically(initialOffsetY = { -it }, animationSpec = actionSpatialOffsetSpec) +
                                             fadeIn(actionEffectsSpec)).togetherWith(
                                                fadeOut(actionFastEffectsSpec)
                                            ).using(SizeTransform(clip = false))
                                        } else {
                                            // Droplet-like entrance: the action islands grow out of the title pill side
                                            (expandHorizontally(expandFrom = Alignment.Start, animationSpec = actionSpatialSizeSpec) +
                                                fadeIn(actionEffectsSpec) +
                                                scaleIn(initialScale = 0.4f, animationSpec = actionFastSpatialFloatSpec))
                                                .togetherWith(
                                                    shrinkHorizontally(shrinkTowards = Alignment.Start, animationSpec = actionSpatialSizeSpec) +
                                                        fadeOut(actionFastEffectsSpec) +
                                                        scaleOut(targetScale = 0.4f, animationSpec = actionFastSpatialFloatSpec)
                                                )
                                                .using(SizeTransform(clip = false))
                                        }
                                    },
                                    label = "topBarActions"
                                ) { targetPage ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (targetPage == "list") {
                                            // Circular Detached Grid/List Toggle Button
                                            val gridBtnInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                                            Box(
                                                modifier = Modifier
                                                    .size(topBarHeight)
                                                    .expressiveGlassMorph(isDark = isDark, restRadius = topBarHeight / 2, pressedRadius = 12.dp, pressedScale = 0.90f, alpha = 0.95f, interactionSource = gridBtnInteraction),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                IconButton(
                                                    onClick = { SyncEngine.saveGridView(!isGridView) },
                                                    interactionSource = gridBtnInteraction,
                                                    modifier = Modifier.size(topBarHeight)
                                                ) {
                                                    androidx.compose.animation.AnimatedContent(
                                                        targetState = isGridView,
                                                        transitionSpec = {
                                                            (fadeIn(tween(180)) + scaleIn(initialScale = 0.55f, animationSpec = spring(dampingRatio = 0.6f, stiffness = 320f))).togetherWith(fadeOut(tween(160)) + scaleOut(targetScale = 0.55f, animationSpec = tween(160)))
                                                        },
                                                        label = "gridToggle"
                                                    ) { isGrid ->
                                                        Icon(
                                                            imageVector = if (isGrid) Icons.Default.ViewList else Icons.Default.GridView,
                                                            contentDescription = "Toggle Grid/List view",
                                                            tint = MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                }
                                            }

                                            // Circular Detached Search Button
                                            val searchBtnInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                                            Box(
                                                modifier = Modifier
                                                    .size(topBarHeight)
                                                    .expressiveGlassMorph(isDark = isDark, restRadius = topBarHeight / 2, pressedRadius = 12.dp, pressedScale = 0.90f, alpha = 0.95f, interactionSource = searchBtnInteraction),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                IconButton(
                                                    onClick = { isSearchOpen = !isSearchOpen },
                                                    interactionSource = searchBtnInteraction,
                                                    modifier = Modifier.size(topBarHeight)
                                                ) {
                                                    androidx.compose.animation.AnimatedContent(
                                                        targetState = isSearchOpen,
                                                        transitionSpec = {
                                                            (fadeIn(tween(180)) + scaleIn(initialScale = 0.55f, animationSpec = spring(dampingRatio = 0.6f, stiffness = 320f))).togetherWith(fadeOut(tween(160)) + scaleOut(targetScale = 0.55f, animationSpec = tween(160)))
                                                        },
                                                        label = "searchToggle"
                                                    ) { isOpen ->
                                                        Icon(
                                                            imageVector = if (isOpen) Icons.Default.Close else Icons.Default.Search,
                                                            contentDescription = "Toggle Search",
                                                            tint = MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                }
                                            }
                                        } else if (targetPage == "news") {
                                            // Circular Detached Settings Button
                                            val newsSettingsBtnInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                                            Box(
                                                modifier = Modifier
                                                    .size(topBarHeight)
                                                    .expressiveGlassMorph(isDark = isDark, restRadius = topBarHeight / 2, pressedRadius = 12.dp, pressedScale = 0.90f, alpha = 0.95f, interactionSource = newsSettingsBtnInteraction),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                IconButton(
                                                    onClick = { isNewsSettingsOpen = true },
                                                    interactionSource = newsSettingsBtnInteraction,
                                                    modifier = Modifier.size(topBarHeight)
                                                ) {
                                                    Icon(
                                                        Icons.Default.Settings,
                                                        contentDescription = "Settings",
                                                        tint = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                        } else {
                                            Spacer(modifier = Modifier.width(0.dp))
                                        }
                                    }
                                }
                            }
                            }
                        }
                    }
                }

                // --- Floating Search Bar (Aligned inside the Main Content Area) ---
                // Isolated overlay modifier: read the scope once from CompositionLocal, then apply
                // the overlay modifier without a second read / unsafe !! (Compose-First scope handling).
                val searchTransitionScope = LocalSharedTransitionScope.current
                val searchOverlayModifier = if (searchTransitionScope != null) {
                    with(searchTransitionScope) {
                        Modifier.renderInSharedTransitionScopeOverlay(zIndexInOverlay = 50f)
                    }
                } else Modifier
                androidx.compose.animation.AnimatedVisibility(
                    visible = !showOnboarding && page == "list" && isSearchOpen,
                    enter = slideInVertically(
                        initialOffsetY = { -it / 2 },
                        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessLow)
                    ) + fadeIn(animationSpec = tween(300)),
                    exit = slideOutVertically(
                        targetOffsetY = { -it / 2 },
                        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow)
                    ) + fadeOut(animationSpec = tween(200)),
                    modifier = Modifier.align(if (isWide) Alignment.TopEnd else Alignment.TopCenter).fillMaxWidth().zIndex(200f).then(searchOverlayModifier)
                ) {
                    val isCompactTopBar = isWide || heightClass == WindowHeightSizeClass.COMPACT
                    val searchBarHeight = if (isCompactTopBar) 44.dp else 52.dp
                    // Dynamic gap: derived from the live top bar block height; kept tight
                    // (2dp) so the search bar hugs the title bar responsively on every layout.
                    // Tight gap (< 5-10dp) between the search bar and the title bar.
                    val searchTopPadding = topBarHeightGlobal + topBarPaddingVGlobal + 2.dp
                    val searchFontSize = if (isCompactTopBar) 14.sp else 15.sp
                    var isListening by remember { mutableStateOf(false) }

                    val clearAnimator = remember { com.Nightjar.Th3GradeLibraryKMP.ui.ClearSearchAnimator() }
                    val isClearingAnimation = clearAnimator.isClearingAnimation
                    val displayClearText = clearAnimator.displayClearText
                    val clearTextSlideOffset = clearAnimator.clearTextSlideOffset
                    val clearTextSlideAlpha = clearAnimator.clearTextSlideAlpha
                    
                    DisposableEffect(Unit) {
                        onDispose {
                            if (isListening) {
                                platformActionHandler.stopVoiceSearch()
                                isListening = false
                            }
                        }
                    }
                    
                    val voicePulseTransition = rememberInfiniteTransition(label = "voice_pulse")
                    val pulseAnim = voicePulseTransition.animateFloat(
                        initialValue = 1f,
                        targetValue = 1.2f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(500, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "voice_pulse_scale"
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.statusBars.add(WindowInsets.captionBar))
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                            .padding(
                                top = searchTopPadding,
                                start = if (isWide) 24.dp else 16.dp,
                                end = (if (isWide) 24.dp else 16.dp) + if (isWide && page == "list") 96.dp else 0.dp
                            ),
                        contentAlignment = if (isWide) Alignment.TopEnd else Alignment.TopCenter
                    ) {
                        Row(
                            modifier = Modifier
                                .widthIn(max = if (isWide) 460.dp else 608.dp)
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = searchBarHeight)
                                .wrapContentHeight()
                                .liquidGlass(isDark, borderRadius = 28.dp, alpha = 0.95f)
                                .animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec())
                                .padding(horizontal = 16.dp, vertical = if (isWide) 4.dp else 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(if (isWide) 20.dp else 24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                BasicTextField(
                                    value = if (isListening) "جاري الاستماع..." else searchQuery,
                                    onValueChange = { if (!isListening && !isClearingAnimation) searchQuery = it },
                                    textStyle = LocalTextStyle.current.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = searchFontSize
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    readOnly = isListening || isClearingAnimation,
                                    decorationBox = { innerTextField ->
                                        Box(
                                            modifier = Modifier.fillMaxWidth(),
                                            contentAlignment = Alignment.CenterStart
                                        ) {
                                            androidx.compose.animation.AnimatedVisibility(
                                                visible = searchQuery.isEmpty() && !isListening && !isClearingAnimation,
                                                enter = androidx.compose.animation.fadeIn(animationSpec = tween(220, delayMillis = 150)),
                                                exit = androidx.compose.animation.fadeOut(animationSpec = tween(120))
                                            ) {
                                                Text(
                                                    text = "ابحث عن ملزمة أو كتاب...",
                                                    style = LocalTextStyle.current.copy(
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                                        fontSize = searchFontSize
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (!isClearingAnimation) {
                                                innerTextField()
                                            }
                                        }
                                    }
                                )
                                if (isClearingAnimation && displayClearText.isNotEmpty()) {
                                    Text(
                                        text = displayClearText,
                                        style = LocalTextStyle.current.copy(
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontSize = searchFontSize
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.graphicsLayer {
                                            translationX = clearTextSlideOffset.value
                                            alpha = clearTextSlideAlpha.value
                                            scaleX = clearTextSlideAlpha.value
                                            scaleY = clearTextSlideAlpha.value
                                        }
                                    )
                                }
                            }
                            
                            val voiceBtnInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                            IconButton(
                                interactionSource = voiceBtnInteraction,
                                onClick = {
                                    if (!isListening) {
                                        isListening = true
                                        platformActionHandler.startVoiceSearch(
                                            onResult = { text ->
                                                searchQuery = text
                                            },
                                            onEnd = {
                                                isListening = false
                                            }
                                        )
                                    } else {
                                        platformActionHandler.stopVoiceSearch()
                                        isListening = false
                                    }
                                },
                                modifier = Modifier
                                    .size(if (isWide) 36.dp else 40.dp)
                                    .expressiveButtonMorph(restRadius = if (isWide) 18.dp else 20.dp, pressedRadius = 8.dp, interactionSource = voiceBtnInteraction)
                                    .graphicsLayer {
                                        val s = if (isListening) pulseAnim.value else 1f
                                        scaleX = s
                                        scaleY = s
                                    }
                                    .background(
                                        color = if (isListening) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else Color.Transparent,
                                        shape = CircleShape
                                    ),
                                enabled = !isClearingAnimation
                            ) {
                                val micSpatialSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
                                val micEffectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
                                androidx.compose.animation.AnimatedContent(
                                    targetState = isListening,
                                    transitionSpec = {
                                        (androidx.compose.animation.scaleIn(initialScale = 0.5f, animationSpec = micSpatialSpec) + androidx.compose.animation.fadeIn(micEffectsSpec)) togetherWith
                                        (androidx.compose.animation.scaleOut(targetScale = 1.4f, animationSpec = micSpatialSpec) + androidx.compose.animation.fadeOut(micEffectsSpec))
                                    }
                                ) { listening ->
                                    Icon(
                                        imageVector = if (listening) Icons.Default.GraphicEq else Icons.Default.Mic,
                                        contentDescription = "Voice search",
                                        tint = if (listening) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(if (isWide) 20.dp else 24.dp)
                                    )
                                }
                            }

                            androidx.compose.animation.AnimatedVisibility(
                                visible = (searchQuery.isNotEmpty() || isClearingAnimation) && !isListening,
                                enter = androidx.compose.animation.fadeIn(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()) + 
                                        androidx.compose.animation.scaleIn(initialScale = 0.8f, animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()) +
                                        androidx.compose.animation.expandHorizontally(expandFrom = Alignment.End, animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()),
                                exit = androidx.compose.animation.fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()) + 
                                       androidx.compose.animation.scaleOut(targetScale = 0.5f, animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()) + 
                                       androidx.compose.animation.slideOutVertically(targetOffsetY = { it / 2 }, animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()) +
                                       androidx.compose.animation.shrinkHorizontally(shrinkTowards = Alignment.End, animationSpec = MaterialTheme.motionScheme.fastSpatialSpec())
                            ) {
                                val clearSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                                IconButton(
                                    onClick = {
                                        val textToClear = searchQuery
                                        if (textToClear.isNotEmpty()) {
                                            searchQuery = ""
                                            clearAnimator.startClear(scope, textToClear)
                                        }
                                    },
                                    modifier = Modifier
                                        .size(if (isWide) 36.dp else 40.dp)
                                        .expressiveButtonMorph(
                                            restRadius = if (isWide) 18.dp else 20.dp,
                                            pressedRadius = 8.dp,
                                            interactionSource = clearSource
                                        ),
                                    interactionSource = clearSource
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Clear search",
                                        modifier = Modifier.size(if (isWide) 18.dp else 22.dp)
                                    )
                                }
                            }
                        }
                    }
                }



        // --- Dynamic Navigation & Banner Heights Calculation ---
        val mainTabs = listOf("home", "list", "news", "bookmarks", "shortcuts", "about")
        val hasBottomNavBar = !showOnboarding && page in mainTabs && !isWide
        val targetBannerBottomPadding = if (hasBottomNavBar && isBottomBarVisible) 78.dp else 0.dp
        val rawAnimatedBannerBottomPadding by animateDpAsState(
            targetValue = targetBannerBottomPadding,
            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
            label = "bannerBottomPadding"
        )
        val animatedBannerBottomPadding = rawAnimatedBannerBottomPadding.coerceAtLeast(0.dp)

        // --- Bottom Banner Ad (Google AdMob Anchored Adaptive Banner - Positioned ABOVE bottom nav bar) ---
        androidx.compose.animation.AnimatedVisibility(
            visible = !showOnboarding && page != "pdf" && bottomBannerAd != null && !com.Nightjar.Th3GradeLibraryKMP.ui.TransitionTargetTracker.isTransitionActive,
            enter = slideInVertically(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()) { it } + fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
            exit = slideOutVertically(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()) { it } + fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                .padding(bottom = animatedBannerBottomPadding)
                .zIndex(250f)
                .then(
                    if (LocalSharedTransitionScope.current != null) {
                        with(LocalSharedTransitionScope.current!!) {
                            Modifier.renderInSharedTransitionScopeOverlay(zIndexInOverlay = 50f)
                        }
                    } else Modifier
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                bottomBannerAd?.invoke()
            }
        }

        // --- Mobile Bottom Navigation Capsule (Only visible on small screens and main tabs) ---
        androidx.compose.animation.AnimatedVisibility(
            visible = hasBottomNavBar,
            enter = slideInVertically(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()) { it } + fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
            exit = slideOutVertically(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()) { it } + fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().zIndex(200f).then(
                if (LocalSharedTransitionScope.current != null) {
                    with(LocalSharedTransitionScope.current!!) {
                        Modifier.renderInSharedTransitionScopeOverlay(zIndexInOverlay = 50f)
                    }
                } else Modifier
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                    .graphicsLayer { translationY = bottomBarOffsetHeightPx }
                    .padding(bottom = 18.dp, start = if (screenWidthDp < 320.dp) 6.dp else 16.dp, end = if (screenWidthDp < 320.dp) 6.dp else 16.dp),
                contentAlignment = Alignment.Center
            ) {
                val mainNavItems = listOf(
                    Triple("المكتبة", Icons.Default.Home) {
                        navigateTo("home")
                        SyncEngine.saveSelectedCategory(null)
                    },
                    Triple("الأخبار", Icons.Default.Newspaper) { navigateTo("news") },
                    Triple("المحفوظات", Icons.Default.Star) { navigateTo("bookmarks") }
                )

                val isMainActive = listOf(page == "home" || page == "list", page == "news", page == "bookmarks")
                var lastValidIndex by remember { mutableStateOf(0) }
                val currentIndex = isMainActive.indexOfFirst { it }.takeIf { it >= 0 }
                if (currentIndex != null) {
                    lastValidIndex = currentIndex
                }
                val selectedIndex = lastValidIndex
                val isMenuButtonActive = isDrawerOpen || page == "about" || page == "shortcuts"

                Row(
                    modifier = Modifier
                        .widthIn(max = 480.dp)
                        .fillMaxWidth()
                        .height(if (isWide) 46.dp else 56.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    // 1. Elongated Main Pill with 3 Tabs & Sliding Indicator
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .height(if (isWide) 46.dp else 56.dp)
                            .border(
                                width = 1.dp,
                                brush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.25f), Color.White.copy(alpha = 0.05f))),
                                shape = RoundedCornerShape(50)
                            )
                            .liquidGlass(isDark, borderRadius = 26.dp, alpha = 0.90f)
                            .padding(horizontal = 6.dp)
                    ) {
                        val contentWidth = maxWidth
                        val itemWidth = contentWidth / mainNavItems.size
                        var dragOffset by remember { mutableStateOf<Float?>(null) }
                        val itemWidthPx = with(androidx.compose.ui.platform.LocalDensity.current) { itemWidth.toPx() }

                        val indicatorOffset by animateDpAsState(
                            targetValue = if (dragOffset != null) with(androidx.compose.ui.platform.LocalDensity.current) { (dragOffset!! - (itemWidthPx / 2)).toDp() } else itemWidth * selectedIndex,
                            animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMediumLow)
                        )

                        Box(
                            modifier = Modifier
                                .offset(x = indicatorOffset)
                                .width(itemWidth)
                                .fillMaxHeight()
                                .padding(vertical = 8.dp, horizontal = 6.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )

                        val layoutDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(layoutDirection) {
                                    val isRtl = layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl
                                    awaitPointerEventScope {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull()
                                            if (change != null) {
                                                if (change.pressed) {
                                                    val rawX = change.position.x
                                                    val directionalX = if (isRtl) size.width.toFloat() - rawX else rawX
                                                    dragOffset = directionalX.coerceIn(0f, size.width.toFloat())
                                                } else {
                                                    if (dragOffset != null) {
                                                        val idx = (dragOffset!! / itemWidthPx).toInt().coerceIn(0, mainNavItems.lastIndex)
                                                        mainNavItems[idx].third()
                                                        dragOffset = null
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                        ) {
                            mainNavItems.forEachIndexed { index, item ->
                                val isActive = isMainActive[index]
                                val tint by animateColorAsState(
                                    targetValue = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    animationSpec = tween(250)
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(20.dp)),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = item.second,
                                        contentDescription = item.first,
                                        tint = tint,
                                        modifier = Modifier.size(if (screenWidthDp < 320.dp) 20.dp else 24.dp)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = item.first,
                                        fontSize = if (screenWidthDp < 320.dp) 8.sp else 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = tint
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    // 2. Separate Squircle Menu Button ("القائمة")
                    val menuTint by animateColorAsState(
                        targetValue = if (isMenuButtonActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(250)
                    )
                    Box(
                        modifier = Modifier
                            .width(56.dp)
                            .height(if (isWide) 46.dp else 56.dp)
                            .border(
                                width = 1.dp,
                                brush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.25f), Color.White.copy(alpha = 0.05f))),
                                shape = CircleShape
                            )
                            .liquidGlass(isDark, borderRadius = 28.dp, alpha = 0.90f)
                            .clip(CircleShape)
                            .bounceClick {
                                isDrawerOpen = !isDrawerOpen
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isMenuButtonActive) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        Brush.radialGradient(
                                            listOf(
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "القائمة",
                                tint = menuTint,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "القائمة",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = menuTint
                            )
                        }
                    }
                }
            }
        }
        
        // --- Tablet/Wide Floating Side Navigation Capsule ---
        androidx.compose.animation.AnimatedVisibility(
            visible = !showOnboarding && (page in mainTabs && page != "pdf") && isWide,
            enter = slideInHorizontally(animationSpec = spring(dampingRatio = 0.76f, stiffness = 280f)) { -it } + fadeIn(tween(260)),
            exit = slideOutHorizontally(animationSpec = spring(dampingRatio = 0.76f, stiffness = 280f)) { -it } + fadeOut(tween(220)),
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().zIndex(200f).then(
                if (LocalSharedTransitionScope.current != null) {
                    with(LocalSharedTransitionScope.current!!) {
                        Modifier.renderInSharedTransitionScopeOverlay(zIndexInOverlay = 50f)
                    }
                } else Modifier
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .statusBarsPadding()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(end = 12.dp, top = 24.dp, bottom = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                val mainNavItems = listOf(
                    Triple("المكتبة", Icons.Default.Home) {
                        navigateTo("home")
                        SyncEngine.saveSelectedCategory(null)
                    },
                    Triple("الأخبار", Icons.Default.Newspaper) { navigateTo("news") },
                    Triple("المحفوظات", Icons.Default.Star) { navigateTo("bookmarks") }
                )

                val isMainActive = listOf(page == "home" || page == "list", page == "news", page == "bookmarks")
                var lastValidIndex by remember { mutableStateOf(0) }
                val currentIndex = isMainActive.indexOfFirst { it }.takeIf { it >= 0 }
                if (currentIndex != null) {
                    lastValidIndex = currentIndex
                }
                val selectedIndex = lastValidIndex
                val isMenuButtonActive = isDrawerOpen || page == "about" || page == "shortcuts"

                Column(
                    modifier = Modifier.fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // 1. Vertical 3-tab pill
                    BoxWithConstraints(
                        modifier = Modifier
                            .heightIn(max = 330.dp)
                            .weight(1f, fill = false)
                            .width(72.dp)
                            .shadow(
                                elevation = if (isDark) 12.dp else 10.dp,
                                shape = RoundedCornerShape(36.dp),
                                ambientColor = if (isDark) Color.Black.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.16f),
                                spotColor = if (isDark) Color.Black.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.18f)
                            )
                            .liquidGlass(isDark, borderRadius = 36.dp, alpha = 0.92f)
                            .border(
                                width = 1.dp,
                                brush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.06f))),
                                shape = RoundedCornerShape(36.dp)
                            )
                            .padding(vertical = 10.dp)
                    ) {
                        val contentHeight = maxHeight
                        val itemHeight = contentHeight / mainNavItems.size
                        var dragOffsetY by remember { mutableStateOf<Float?>(null) }
                        val itemHeightPx = with(androidx.compose.ui.platform.LocalDensity.current) { itemHeight.toPx() }

                        val indicatorOffset by animateDpAsState(
                            targetValue = if (dragOffsetY != null) with(androidx.compose.ui.platform.LocalDensity.current) { (dragOffsetY!! - (itemHeightPx / 2)).toDp() } else itemHeight * selectedIndex,
                            animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMediumLow)
                        )

                        Box(
                            modifier = Modifier
                                .offset(y = indicatorOffset)
                                .height(itemHeight)
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 8.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull()
                                            if (change != null) {
                                                if (change.pressed) {
                                                    val rawY = change.position.y
                                                    dragOffsetY = rawY.coerceIn(0f, size.height.toFloat())
                                                } else {
                                                    if (dragOffsetY != null) {
                                                        val idx = (dragOffsetY!! / itemHeightPx).toInt().coerceIn(0, mainNavItems.lastIndex)
                                                        mainNavItems[idx].third()
                                                        dragOffsetY = null
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                        ) {
                            mainNavItems.forEachIndexed { index, item ->
                                val isActive = isMainActive[index]
                                val tint by animateColorAsState(
                                    targetValue = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    animationSpec = tween(250)
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(20.dp)),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = item.second,
                                        contentDescription = item.first,
                                        tint = tint,
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = item.first,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = tint
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 2. Matching Oval Menu Button for Tablet ("القائمة")
                    val sideMenuTint by animateColorAsState(
                        targetValue = if (isMenuButtonActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(250)
                    )
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .shadow(
                                elevation = if (isDark) 12.dp else 10.dp,
                                shape = RoundedCornerShape(36.dp),
                                ambientColor = if (isDark) Color.Black.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.16f),
                                spotColor = if (isDark) Color.Black.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.18f)
                            )
                            .liquidGlass(isDark, borderRadius = 36.dp, alpha = 0.92f)
                            .border(
                                width = 1.dp,
                                brush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.06f))),
                                shape = RoundedCornerShape(36.dp)
                            )
                            .clip(RoundedCornerShape(36.dp))
                            .bounceClick {
                                isDrawerOpen = !isDrawerOpen
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isMenuButtonActive) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(
                                        Brush.radialGradient(
                                            listOf(
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "القائمة",
                                tint = sideMenuTint,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "القائمة",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = sideMenuTint
                            )
                        }
                    }
                }
            }
        }

        // --- Slide Drawer ---
        AnimatedVisibility(
            visible = isDrawerOpen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.zIndex(500f).then(
                if (LocalSharedTransitionScope.current != null) {
                    with(LocalSharedTransitionScope.current!!) {
                        Modifier.renderInSharedTransitionScopeOverlay(zIndexInOverlay = 500f)
                    }
                } else Modifier
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.4f))
                    .clickable { isDrawerOpen = false }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(280.dp)
                        .clickable(enabled = false) {}
                        .align(Alignment.TopStart)
                        .clip(RoundedCornerShape(topEnd = 32.dp, bottomEnd = 32.dp))
                        .liquidGlass(isDark, borderRadius = 0.dp, alpha = 0.98f)
                        .animateEnterExit(
                            enter = slideInHorizontally { it },
                            exit = slideOutHorizontally { it }
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .statusBarsPadding()
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                            .padding(top = 24.dp, bottom = 12.dp)
                    ) {
                        // Top Header (now scrollable)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(if (isDark) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f))
                                .border(
                                    width = 1.dp,
                                    color = if (isDark) Color.White.copy(alpha = 0.15f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(24.dp)
                                )
                                .padding(20.dp)
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .background(
                                            Brush.radialGradient(
                                                colors = listOf(
                                                    parseHexColor(appSettings.primaryColor).copy(alpha = 0.8f),
                                                    Color.Transparent
                                                )
                                            ),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(Res.drawable.app_icon),
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    "مكتبة الثالث متوسط",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    fontFamily = com.Nightjar.Th3GradeLibraryKMP.theme.KufiReemFontFamily
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Middle Content
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 8.dp)
                        ) {
                            DrawerItem("المكتبة", Icons.Default.Home, page == "home" || page == "list", {
                                navigateTo("home")
                                SyncEngine.saveSelectedCategory(null)
                                isDrawerOpen = false
                            })
                            DrawerItem("الأخبار", Icons.Default.Newspaper, page == "news", {
                                navigateTo("news")
                                isDrawerOpen = false
                            })
                            DrawerItem("المحفوظات", Icons.Default.Star, page == "bookmarks", {
                                navigateTo("bookmarks")
                                isDrawerOpen = false
                            })
                            DrawerItem("إضافة اختصار", Icons.Default.AddCard, page == "shortcuts", {
                                navigateTo("shortcuts")
                                isDrawerOpen = false
                            })
                            DrawerItem("حول التطبيق", Icons.Default.Info, page == "about", {
                                navigateTo("about")
                                isDrawerOpen = false
                            })
                        }

                        Spacer(modifier = Modifier.weight(1f, fill = false))

                        // Bottom Content
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 8.dp)
                        ) {
                            DrawerItem("الإعدادات المظهرية", Icons.Default.Palette, isAppSettingsOpen, {
                                isAppSettingsOpen = true
                                isDrawerOpen = false
                            })
                        }
                    }
                }
            }
        }

        // Modals
        com.Nightjar.Th3GradeLibraryKMP.ui.AppSettingsModal(
            isOpen = isAppSettingsOpen,
            onClose = { isAppSettingsOpen = false },
            settings = appSettings,
            onUpdateSettings = { newSettings ->
                SyncEngine.saveSettings(newSettings)
            }
        )

        com.Nightjar.Th3GradeLibraryKMP.ui.NewsSettingsModal(
            isOpen = isNewsSettingsOpen,
            onClose = { isNewsSettingsOpen = false },
            settings = appSettings,
            onUpdateSettings = { newSettings ->
                SyncEngine.saveSettings(newSettings)
            },
            onRequestClearCache = {
                isNewsSettingsOpen = false
                showClearCacheDialog = true
            }
        )

        // Clear Cache Dialog Overlay (Material 3 Expressive System Dialog)
        androidx.compose.animation.AnimatedVisibility(
            visible = showClearCacheDialog,
            enter = androidx.compose.animation.fadeIn(),
            exit = androidx.compose.animation.fadeOut(),
            modifier = Modifier.zIndex(600f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .windowInsetsPadding(WindowInsets.statusBars.add(WindowInsets.captionBar))
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    ) { showClearCacheDialog = false },
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.material3.Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    modifier = Modifier
                        .padding(32.dp)
                        .widthIn(max = 400.dp)
                        .clickable(enabled = false) {}
                        .animateEnterExit(
                            enter = androidx.compose.animation.scaleIn(
                                initialScale = 0.8f,
                                animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessLow)
                            ) + androidx.compose.animation.fadeIn(),
                            exit = androidx.compose.animation.scaleOut(
                                targetScale = 0.9f,
                                animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessLow)
                            ) + androidx.compose.animation.fadeOut()
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = null,
                            tint = Color(0xFFDC2626), // Material 3 Expressive Vivid Red
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            "تأكيد الحذف النهائي",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFDC2626),
                            fontSize = 20.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Justify
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "هل أنت متأكد من مسح جميع الأخبار المحفوظة؟ سيتم إفراغ الشاشة بالكامل.",
                            fontSize = 15.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Justify,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(28.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            com.Nightjar.Th3GradeLibraryKMP.theme.MorphingButton(
                                onClick = { showClearCacheDialog = false },
                                modifier = Modifier.weight(1f),
                                restRadius = 24.dp,
                                pressedRadius = 8.dp,
                                containerColor = Color.Transparent,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "إلغاء",
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Justify
                                )
                            }
                            com.Nightjar.Th3GradeLibraryKMP.theme.MorphingButton(
                                onClick = {
                                    showClearCacheDialog = false
                                    SyncEngine.clearNewsCache()
                                    platformActionHandler.clearDiskCache()
                                    platformActionHandler.showToast("تم مسح كاش التطبيق والملفات المؤقتة بنجاح ✓")
                                },
                                modifier = Modifier.weight(1f),
                                restRadius = 24.dp,
                                pressedRadius = 8.dp,
                                containerColor = Color(0xFFDC2626),
                                contentColor = Color.White
                            ) {
                                Text(
                                    text = "حذف الآن",
                                    fontWeight = FontWeight.Bold,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Justify
                                )
                            }
                        }
                    }
                }
            }
        }


        // --- Onboarding Screen ---
        androidx.compose.animation.AnimatedVisibility(
            visible = showOnboarding,
            enter = androidx.compose.animation.fadeIn(),
            exit = androidx.compose.animation.slideOutVertically(
                targetOffsetY = { it / 4 },
                animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow)
            ) + androidx.compose.animation.scaleOut(
                targetScale = 0.95f,
                animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow)
            ) + androidx.compose.animation.fadeOut(animationSpec = androidx.compose.animation.core.tween(500)),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(200f)
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null
                ) {}
        ) {
            com.Nightjar.Th3GradeLibraryKMP.ui.OnboardingScreen(
                platformActionHandler = platformActionHandler,
                onComplete = {
                    showOnboarding = false
                    SyncEngine.completeOnboarding()
                    // If they skip, ensure we still request notification permission (as requested by user)
                    platformActionHandler.requestNotificationPermission()
                }
            )
        }
        
        // Clear toast immediately on navigation to prevent lingering toasts from previous screens
        LaunchedEffect(page) {
            ToastManager.clearToast()
        }

        var lastNonNullToastMessage by remember { mutableStateOf<String?>(null) }
        if (toastMessage != null) {
            lastNonNullToastMessage = toastMessage
        }

        // Global Toast Notification (Fluid Dynamic Island below TopBar across ALL screens)
        val dynamicIslandTopPadding = WindowInsets.statusBars.add(WindowInsets.captionBar).asPaddingValues().calculateTopPadding() + (if (isWide) 56.dp else 64.dp)
        val toastVisibleState = remember { androidx.compose.animation.core.MutableTransitionState(false) }
        toastVisibleState.targetState = (toastMessage != null)
        // caliq5-style Fluid Liquid Dynamic Island drop-in/out (zero clipping, silky floating motion)
        androidx.compose.animation.AnimatedVisibility(
            visibleState = toastVisibleState,
            enter = androidx.compose.animation.slideInVertically(
                initialOffsetY = { -it - 800 },
                animationSpec = spring(dampingRatio = 0.65f, stiffness = 220f)
            ) + androidx.compose.animation.scaleIn(
                initialScale = 0.4f,
                animationSpec = spring(dampingRatio = 0.65f, stiffness = 220f)
            ) + androidx.compose.animation.fadeIn(
                animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()
            ),
            exit = androidx.compose.animation.slideOutVertically(
                targetOffsetY = { -it - 800 },
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f)
            ) + androidx.compose.animation.scaleOut(
                targetScale = 0.6f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f)
            ) + androidx.compose.animation.fadeOut(
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()
            ),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(top = dynamicIslandTopPadding)
                .zIndex(250f)
        ) {
            lastNonNullToastMessage?.let { msg ->
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.inverseSurface,
                    tonalElevation = 6.dp,
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .wrapContentWidth()
                        .padding(horizontal = 20.dp)
                        .animateContentSize(
                            animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                            alignment = Alignment.Center
                        )
                        .clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null
                        ) { com.Nightjar.Th3GradeLibraryKMP.ui.ToastManager.clearToast() }
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragStart = { com.Nightjar.Th3GradeLibraryKMP.ui.ToastManager.clearToast() }
                            ) { change, _ -> change.consume() }
                        }
                ) {
                    androidx.compose.animation.AnimatedContent(
                        targetState = msg,
                        transitionSpec = {
                            (slideInVertically(spring(dampingRatio = 0.68f, stiffness = 340f)) { it / 2 } + fadeIn(tween(140)))
                                .togetherWith(slideOutVertically(tween(120)) { -it / 2 } + fadeOut(tween(120)))
                        },
                        contentAlignment = Alignment.Center,
                        label = "toastTextContent"
                    ) { targetMsg ->
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.inversePrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = targetMsg,
                                color = MaterialTheme.colorScheme.inverseOnSurface,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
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
        }
    }
@Composable
fun RailNavItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val bg = if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent
    val tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .size(64.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = tint
        )
    }
}

@Composable
fun BottomNavItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                else Color.Transparent
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = tint
        )
    }
}

@Composable
fun DrawerItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val bg = if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent
    val tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = tint
        )
    }
}





