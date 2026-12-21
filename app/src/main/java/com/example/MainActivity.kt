package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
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
import com.example.ui.screens.Home2Page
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

    // Default startup directly at Home 1 (index 1), NOT Today View (index 0)
    val pagerState = rememberPagerState(initialPage = 1, pageCount = { 4 })
    val pagerFling = PagerDefaults.flingBehavior(
        state = pagerState,
        snapAnimationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    )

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

    // Refresh telemetry & trigger unlock transition on ON_RESUME + ACTION_USER_PRESENT
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onScreenUnlockedOrResumed()
                viewModel.refreshInstalledAppsAndTelemetry()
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
                        onOpenWidgetLab = viewModel::openSettings
                    )
                    1 -> Home1Page(
                        apps = state.home1Apps,
                        allInstalledApps = state.installedApps,
                        folders = state.folders,
                        telemetry = state.telemetry,
                        glassMode = state.glassMaterialMode,
                        iconStyleMode = state.iconStyleMode,
                        iconTintColor = state.iconTintColor,
                        isEditMode = state.isEditMode,
                        unlockRevealTrigger = state.unlockRevealTrigger,
                        getAppIcon = viewModel::getAppIcon,
                        onAppClick = viewModel::launchApp,
                        onFolderClick = viewModel::openFolder,
                        onLongPressIcon = viewModel::enterEditMode,
                        onTapEmptySpace = viewModel::exitEditMode,
                        onLongPressEmptySpace = viewModel::openSettings,
                        onPullDownSpotlight = viewModel::openSpotlight
                    )
                    2 -> Home2Page(
                        apps = state.home2Apps,
                        allInstalledApps = state.installedApps,
                        telemetry = state.telemetry,
                        glassMode = state.glassMaterialMode,
                        iconStyleMode = state.iconStyleMode,
                        iconTintColor = state.iconTintColor,
                        isEditMode = state.isEditMode,
                        unlockRevealTrigger = state.unlockRevealTrigger,
                        getAppIcon = viewModel::getAppIcon,
                        onAppClick = viewModel::launchApp,
                        onLongPressIcon = viewModel::enterEditMode,
                        onTapEmptySpace = viewModel::exitEditMode,
                        onLongPressEmptySpace = viewModel::openSettings,
                        onPullDownSpotlight = viewModel::openSpotlight,
                        onOpenSettings = viewModel::openSettings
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

        // 3. Bottom Dock Footer (Visible ONLY on Home 1 [1] and Home 2 [2], ~200ms slide+fade)
        val isDockVisible = (pagerState.currentPage == 1 || pagerState.currentPage == 2) &&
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
                pageCount = 4,
                glassMode = state.glassMaterialMode,
                iconStyleMode = state.iconStyleMode,
                iconTintColor = state.iconTintColor,
                getAppIcon = viewModel::getAppIcon,
                onDockSlotClick = { slot ->
                    if (state.isEditMode) viewModel.exitEditMode() else viewModel.launchDockSlot(slot)
                },
                onSearchPillClick = viewModel::openSpotlight,
                onPageDotClick = { target ->
                    scope.launch {
                        pagerState.animateScrollToPage(
                            page = target,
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
                glassMaterialMode = state.glassMaterialMode,
                wallpaperConfig = state.wallpaperConfig,
                widgetConfig = state.widgetConfig,
                xosChecklist = state.xosChecklist,
                onSetIconStyleMode = viewModel::setIconStyleMode,
                onSetIconTintColor = viewModel::setIconTintColor,
                onSetGlassMaterialMode = viewModel::setGlassMaterialMode,
                onUpdateWidgetConfig = viewModel::updateWidgetConfig,
                onUpdateWallpaperConfig = viewModel::updateWallpaperConfig,
                onSetAtmoEffect = viewModel::setAtmoEffect,
                onSetBehaviorMode = viewModel::setWallpaperBehaviorMode,
                onSetLockClockStyle = viewModel::setLockClockStyle,
                onPickLocalPhoto = viewModel::addLocalWallpaperUri,
                onTogglePlaylistSource = viewModel::togglePlaylistSource,
                onEnterEditMode = {
                    viewModel.closeSettings()
                    if (pagerState.currentPage != 1 && pagerState.currentPage != 2) {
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
