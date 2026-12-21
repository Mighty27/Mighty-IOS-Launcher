package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.AtmoLockScreenOverlay
import com.example.engine.AtmoWallpaperBackground
import com.example.ui.screens.AppLibraryPage
import com.example.ui.screens.EditModeTopBar
import com.example.ui.screens.GlassFolderModal
import com.example.ui.screens.Home1Page
import com.example.ui.screens.HomeExtraGridPage
import com.example.ui.screens.LauncherSettingsSheet
import com.example.ui.screens.LiquidGlassDock
import com.example.ui.screens.SpotlightSearchOverlay
import com.example.ui.screens.TodayViewPage
import com.example.ui.theme.GlassHomeTheme
import com.example.ui.viewmodel.LauncherViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()
    private val homeIntentEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            GlassHomeTheme {
                GlassLauncherRoot(
                    viewModel = viewModel,
                    homeIntentEvents = homeIntentEvents
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            if (viewModel.uiState.value.isLockScreenPreview) {
                viewModel.unlockFromPreview()
            }
            viewModel.exitEditMode()
            viewModel.closeFolder()
            viewModel.closeAppLibraryCategory()
            viewModel.closeSpotlight()
            viewModel.closeSettings()
            homeIntentEvents.tryEmit(Unit)
        }
    }
}

@Composable
private fun GlassLauncherRoot(
    viewModel: LauncherViewModel,
    homeIntentEvents: MutableSharedFlow<Unit>
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val homePages = state.homePages.ifEmpty { listOf(emptyList()) }
    val totalPages = 1 + homePages.size + 1

    // Default startup directly at Home 1 (index 1), NOT Today View (index 0)
    val pagerState = rememberPagerState(initialPage = 1, pageCount = { totalPages })
    val pagerFling = PagerDefaults.flingBehavior(
        state = pagerState,
        snapAnimationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    )

    // Keep currentPage valid when dynamic Home pages are added/removed
    LaunchedEffect(totalPages) {
        if (pagerState.currentPage >= totalPages) {
            pagerState.scrollToPage((totalPages - 1).coerceAtLeast(1))
        }
    }

    // Navigate smoothly when triggered (e.g. Simulasi Install App target page)
    LaunchedEffect(viewModel) {
        viewModel.navigateToPageEvents.collect { targetPage ->
            val safeTarget = targetPage.coerceIn(0, (totalPages - 1).coerceAtLeast(1))
            pagerState.animateScrollToPage(
                page = safeTarget,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    // Return to Home 1 when hardware/gesture Home action triggers onNewIntent
    LaunchedEffect(homeIntentEvents) {
        homeIntentEvents.collect {
            if (pagerState.currentPage != 1) {
                pagerState.animateScrollToPage(
                    page = 1,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        }
    }

    // Refresh telemetry, gate background playlist ticker, & trigger unlock transition
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.setAppForegroundActive(true)
                Lifecycle.Event.ON_STOP -> viewModel.setAppForegroundActive(false)
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.onScreenUnlockedOrResumed()
                    viewModel.refreshInstalledAppsAndTelemetry()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        val unlockReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_USER_PRESENT) {
                    viewModel.onScreenUnlockedOrResumed()
                }
            }
        }
        val filter = IntentFilter(Intent.ACTION_USER_PRESENT)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(unlockReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(unlockReceiver, filter)
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { context.unregisterReceiver(unlockReceiver) }
        }
    }

    val transitionDuration = state.wallpaperConfig.transitionDurationMs.coerceIn(150, 1000)

    val hasBlockingOverlay = state.isSettingsOpen ||
        state.openFolder != null ||
        state.openAppLibraryCategory != null ||
        state.isSpotlightOpen ||
        state.isEditMode ||
        state.isLockScreenPreview

    BackHandler(enabled = hasBlockingOverlay) {
        when {
            state.isSettingsOpen -> viewModel.closeSettings()
            state.openFolder != null -> viewModel.closeFolder()
            state.openAppLibraryCategory != null -> viewModel.closeAppLibraryCategory()
            state.isSpotlightOpen -> viewModel.closeSpotlight()
            state.isEditMode -> viewModel.exitEditMode()
            state.isLockScreenPreview -> viewModel.unlockFromPreview()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Offline Atmo Wallpaper Engine Layer (with 3 Apply Modes + 1.12f->1.0f Unlock Zoom + Flash)
        AtmoWallpaperBackground(
            config = state.wallpaperConfig,
            isLocked = state.isLockScreenPreview,
            unlockRevealTrigger = state.unlockRevealTrigger,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Main 4-Page HorizontalPager (0: Today View, 1: Home 1 [Default], 2: Home 2, 3: App Library)
        val allowHorizontalSwipe =
            !state.isSpotlightOpen &&
                state.openFolder == null &&
                state.openAppLibraryCategory == null &&
                !state.isSettingsOpen &&
                !state.isLockScreenPreview

        AnimatedVisibility(
            visible = !state.isLockScreenPreview,
            enter = fadeIn(tween((transitionDuration * 0.8f).toInt())) +
                scaleIn(
                    initialScale = 0.92f,
                    animationSpec = tween(transitionDuration, easing = FastOutSlowInEasing)
                ),
            exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.92f, animationSpec = tween(220))
        ) {
            HorizontalPager(
                state = pagerState,
                flingBehavior = pagerFling,
                beyondViewportPageCount = 1,
                userScrollEnabled = allowHorizontalSwipe,
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = if (state.isEditMode) 56.dp else 4.dp)
            ) { page ->
                when (page) {
                    0 -> TodayViewPage(
                        glassMode = state.glassMaterialMode,
                        widgetConfig = state.widgetConfig,
                        ecosystemRings = state.ecosystemRings,
                        reminders = state.reminders,
                        weeklyScreenTimeHours = state.weeklyScreenTimeHours,
                        onToggleReminder = viewModel::toggleReminder,
                        onAddReminder = viewModel::addReminder,
                        onDeleteReminder = viewModel::deleteReminder,
                        onOpenWidgetLab = viewModel::openSettings
                    )
                    1 -> Home1Page(
                        items = homePages[0],
                        allInstalledApps = state.installedApps,
                        telemetry = state.telemetry,
                        weeklyScreenTimeHours = state.weeklyScreenTimeHours,
                        glassMode = state.glassMaterialMode,
                        iconStyleMode = state.iconStyleMode,
                        iconTintColor = state.iconTintColor,
                        iconScale = state.iconScale,
                        isEditMode = state.isEditMode,
                        unlockRevealTrigger = state.unlockRevealTrigger,
                        getAppIcon = viewModel::getAppIcon,
                        onAppClick = viewModel::launchApp,
                        onFolderClick = viewModel::openFolder,
                        onRemoveAppFromHome = viewModel::hideAppFromHome,
                        onRemoveFolder = { folder -> viewModel.dissolveFolder(folder.id) },
                        onLongPressIcon = viewModel::enterEditMode,
                        onTapEmptySpace = viewModel::exitEditMode,
                        onLongPressEmptySpace = viewModel::openSettings,
                        onPullDownSpotlight = viewModel::openSpotlight
                    )
                    in 2..homePages.size -> HomeExtraGridPage(
                        pageNumber = page,
                        items = homePages[page - 1],
                        allInstalledApps = state.installedApps,
                        glassMode = state.glassMaterialMode,
                        iconStyleMode = state.iconStyleMode,
                        iconTintColor = state.iconTintColor,
                        iconScale = state.iconScale,
                        isEditMode = state.isEditMode,
                        unlockRevealTrigger = state.unlockRevealTrigger,
                        getAppIcon = viewModel::getAppIcon,
                        onAppClick = viewModel::launchApp,
                        onFolderClick = viewModel::openFolder,
                        onRemoveAppFromHome = viewModel::hideAppFromHome,
                        onRemoveFolder = { folder -> viewModel.dissolveFolder(folder.id) },
                        onLongPressIcon = viewModel::enterEditMode,
                        onTapEmptySpace = viewModel::exitEditMode,
                        onLongPressEmptySpace = viewModel::openSettings,
                        onPullDownSpotlight = viewModel::openSpotlight
                    )
                    else -> AppLibraryPage(
                        installedApps = state.installedApps,
                        glassMode = state.glassMaterialMode,
                        iconStyleMode = state.iconStyleMode,
                        iconTintColor = state.iconTintColor,
                        getAppIcon = viewModel::getAppIcon,
                        onAppClick = viewModel::launchApp,
                        onCategoryExpandClick = viewModel::openAppLibraryCategory,
                        onSearchBarClick = viewModel::openSpotlight
                    )
                }
            }
        }

        // 3. Bottom Dock Footer (Visible ONLY on Home pages 1..N with no modals open, without "Cari" pill)
        val isDockVisible = pagerState.currentPage in 1..homePages.size &&
            state.openFolder == null &&
            state.openAppLibraryCategory == null &&
            !state.isSpotlightOpen &&
            !state.isSettingsOpen &&
            !state.isLockScreenPreview

        AnimatedVisibility(
            visible = isDockVisible,
            enter = fadeIn(tween(200)) + slideInVertically(tween(200)) { it / 2 },
            exit = fadeOut(tween(200)) + slideOutVertically(tween(200)) { it / 2 },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            LiquidGlassDock(
                dockSlots = state.dockSlots,
                installedApps = state.installedApps,
                currentPage = pagerState.currentPage,
                pageCount = totalPages,
                glassMode = state.glassMaterialMode,
                iconStyleMode = state.iconStyleMode,
                iconTintColor = state.iconTintColor,
                iconScale = state.iconScale,
                getAppIcon = viewModel::getAppIcon,
                onDockSlotClick = { slot ->
                    if (state.isEditMode) viewModel.exitEditMode() else viewModel.launchDockSlot(slot)
                },
                onPageDotClick = { target ->
                    scope.launch {
                        pagerState.animateScrollToPage(
                            page = target.coerceIn(0, totalPages - 1),
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                    }
                }
            )
        }

        // 4. Edit / Jiggle Mode Top Bar (High-contrast "Sesuaikan" & "Selesai" on top zIndex 100f+)
        AnimatedVisibility(
            visible = state.isEditMode && !state.isLockScreenPreview,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            EditModeTopBar(
                onOpenSettings = viewModel::openSettings,
                onDoneClick = viewModel::exitEditMode
            )
        }

        // 5. Folder Modal (Glass)
        val activeFolder = state.openFolder
        AnimatedVisibility(
            visible = activeFolder != null,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut() + scaleOut(targetScale = 0.92f)
        ) {
            if (activeFolder != null) {
                val folderApps = remember(activeFolder.packageNames, state.installedApps) {
                    activeFolder.packageNames.mapNotNull { pkg ->
                        state.installedApps.firstOrNull { it.packageName == pkg }
                    }
                }
                GlassFolderModal(
                    title = activeFolder.title,
                    apps = folderApps,
                    glassMode = state.glassMaterialMode,
                    iconStyleMode = state.iconStyleMode,
                    iconTintColor = state.iconTintColor,
                    getAppIcon = viewModel::getAppIcon,
                    onAppClick = viewModel::launchApp,
                    onDismiss = viewModel::closeFolder
                )
            }
        }

        // 6. App Library Expanded Category Modal
        val activeLibCategory = state.openAppLibraryCategory
        AnimatedVisibility(
            visible = activeLibCategory != null,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut() + scaleOut(targetScale = 0.92f)
        ) {
            if (activeLibCategory != null) {
                GlassFolderModal(
                    title = activeLibCategory.first.displayTitle,
                    apps = activeLibCategory.second,
                    glassMode = state.glassMaterialMode,
                    iconStyleMode = state.iconStyleMode,
                    iconTintColor = state.iconTintColor,
                    getAppIcon = viewModel::getAppIcon,
                    onAppClick = viewModel::launchApp,
                    onDismiss = viewModel::closeAppLibraryCategory
                )
            }
        }

        // 7. Quick Search / Spotlight Overlay (No auto-focus, no auto-keyboard)
        AnimatedVisibility(
            visible = state.isSpotlightOpen,
            enter = fadeIn() + slideInVertically { -it / 6 },
            exit = fadeOut() + slideOutVertically { -it / 6 }
        ) {
            SpotlightSearchOverlay(
                query = state.spotlightQuery,
                apps = state.spotlightApps,
                contacts = state.spotlightContacts,
                files = state.spotlightFiles,
                hasContactsPermission = state.hasContactsPermission,
                hasMediaPermission = state.hasMediaPermission,
                glassMode = state.glassMaterialMode,
                iconStyleMode = state.iconStyleMode,
                iconTintColor = state.iconTintColor,
                getAppIcon = viewModel::getAppIcon,
                onQueryChange = viewModel::onSpotlightQueryChange,
                onAppClick = { app ->
                    viewModel.closeSpotlight()
                    viewModel.launchApp(app)
                },
                onContactClick = { contact -> viewModel.dialContact(contact.phoneNumber) },
                onFileClick = viewModel::openFile,
                onPermissionsUpdated = viewModel::onPermissionsUpdated,
                onDismiss = viewModel::closeSpotlight
            )
        }

        // 8. GT 50 Pro Launcher Lab (Tampilan, Widget, Atmo, XOS 16)
        AnimatedVisibility(
            visible = state.isSettingsOpen,
            enter = fadeIn() + slideInVertically { it / 4 },
            exit = fadeOut() + slideOutVertically { it / 4 }
        ) {
            LauncherSettingsSheet(
                iconStyleMode = state.iconStyleMode,
                iconTintColor = state.iconTintColor,
                iconScale = state.iconScale,
                glassMaterialMode = state.glassMaterialMode,
                wallpaperConfig = state.wallpaperConfig,
                widgetConfig = state.widgetConfig,
                xosChecklist = state.xosChecklist,
                telemetry = state.telemetry,
                hiddenHomeAppsCount = state.hiddenHomePackages.size,
                onSetIconStyleMode = viewModel::setIconStyleMode,
                onSetIconTintColor = viewModel::setIconTintColor,
                onSetIconScale = viewModel::setIconScale,
                onSetGlassMaterialMode = viewModel::setGlassMaterialMode,
                onUpdateWidgetConfig = viewModel::updateWidgetConfig,
                onUpdateWallpaperConfig = viewModel::updateWallpaperConfig,
                onSetAtmoEffect = viewModel::setAtmoEffect,
                onSetBehaviorMode = viewModel::setWallpaperBehaviorMode,
                onSetLockClockStyle = viewModel::setLockClockStyle,
                onPickLocalPhoto = viewModel::addLocalWallpaperUri,
                onTogglePlaylistSource = viewModel::togglePlaylistSource,
                onRestoreHiddenHomeApps = viewModel::restoreHiddenHomeApps,
                onSimulateAppInstall = viewModel::simulateAppInstall,
                onEnterEditMode = {
                    viewModel.closeSettings()
                    if (pagerState.currentPage !in 1..homePages.size) {
                        scope.launch {
                            pagerState.animateScrollToPage(1)
                            viewModel.enterEditMode()
                        }
                    } else {
                        viewModel.enterEditMode()
                    }
                },
                onOpenSpotlight = viewModel::openSpotlight,
                onJumpToTodayView = {
                    viewModel.closeSettings()
                    scope.launch {
                        pagerState.animateScrollToPage(
                            page = 0,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                    }
                },
                onStartLockPreview = viewModel::startLockScreenPreview,
                onOpenDefaultHome = viewModel::openDefaultHomeSetup,
                onOpenAutoStart = viewModel::openAutoStartSetup,
                onOpenBatterySettings = viewModel::openBatterySetup,
                onOpenRefreshRateSettings = viewModel::openRefreshRateSetup,
                onToggleXosFlag = viewModel::toggleXosChecklistFlag,
                onDismiss = viewModel::closeSettings
            )
        }

        // 9. Lock Screen Preview Overlay (Clock lifts upward & fades out on Unlock)
        AnimatedVisibility(
            visible = state.isLockScreenPreview,
            enter = fadeIn(tween(240)),
            exit = fadeOut(tween((transitionDuration * 0.85f).toInt())) +
                slideOutVertically(tween(transitionDuration, easing = FastOutSlowInEasing)) { -it / 5 }
        ) {
            AtmoLockScreenOverlay(
                clockStyle = state.wallpaperConfig.lockClockStyle,
                effect = state.wallpaperConfig.effect,
                behaviorMode = state.wallpaperConfig.behaviorMode,
                onUnlock = viewModel::unlockFromPreview
            )
        }
    }
}
