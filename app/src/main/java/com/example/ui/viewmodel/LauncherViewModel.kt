package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LauncherPreferencesRepository
import com.example.data.PackageInstallSessionListener
import com.example.data.SystemBridgeRepository
import com.example.model.AppCategory
import com.example.model.AppEntry
import com.example.model.AppFolder
import com.example.model.AppInstallState
import com.example.model.AtmoEffect
import com.example.model.AtmoWallpaperConfig
import com.example.model.DeviceBatteryRing
import com.example.model.DockSlot
import com.example.model.GlassMaterialMode
import com.example.model.HomePageItem
import com.example.model.IconStyleMode
import com.example.model.LauncherUiState
import com.example.model.LockClockStyle
import com.example.model.PendingAppInstall
import com.example.model.ReminderItem
import com.example.model.SpotlightFile
import com.example.model.TodayWidgetConfig
import com.example.model.WallpaperBehaviorMode
import com.example.model.WallpaperSource
import com.example.model.XosSetupChecklist
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = LauncherPreferencesRepository(application)
    private val systemBridge = SystemBridgeRepository(application)

    private val _uiState = MutableStateFlow(LauncherUiState())
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    private val _navigateToPageEvents = MutableSharedFlow<Int>(extraBufferCapacity = 2)
    val navigateToPageEvents: SharedFlow<Int> = _navigateToPageEvents.asSharedFlow()

    private var spotlightSearchJob: Job? = null
    private var autoRotateJob: Job? = null
    private var simulatedInstallJob: Job? = null
    private var isAppInForeground: Boolean = true

    private val packageInstallListener = object : PackageInstallSessionListener {
        override fun onSessionCreatedOrUpdated(install: PendingAppInstall) {
            upsertPendingInstall(install)
        }

        override fun onSessionProgressChanged(sessionId: Int, progress: Float) {
            updatePendingInstallProgress(sessionId, progress)
        }

        override fun onSessionFinished(sessionId: Int, success: Boolean) {
            removePendingInstall(sessionId)
            if (success) {
                refreshInstalledAppsAndTelemetry()
            }
        }
    }

    init {
        observePreferences()
        refreshInstalledAppsAndTelemetry()
        syncAutoRotateTicker()
    }

    override fun onCleared() {
        super.onCleared()
        systemBridge.stopPackageInstallListener()
        simulatedInstallJob?.cancel()
    }

    private fun observePreferences() {
        viewModelScope.launch {
            prefsRepo.settingsFlow.collect { saved ->
                _uiState.update { current ->
                    val updatedFolders = saved.customFolders ?: current.folders
                    val updatedPages = computeHomePages(
                        apps = current.installedApps,
                        dockSlots = current.dockSlots,
                        folders = updatedFolders,
                        hiddenPackages = saved.hiddenHomePackages,
                        pendingInstalls = current.pendingInstalls
                    )
                    current.copy(
                        iconStyleMode = saved.iconStyleMode,
                        iconTintColor = saved.iconTintColor,
                        iconScale = saved.iconScale,
                        glassMaterialMode = saved.glassMaterialMode,
                        wallpaperConfig = saved.wallpaperConfig,
                        widgetConfig = saved.widgetConfig,
                        reminders = saved.reminders,
                        folders = updatedFolders,
                        hiddenHomePackages = saved.hiddenHomePackages,
                        homePages = if (current.installedApps.isNotEmpty() || current.pendingInstalls.isNotEmpty()) {
                            updatedPages
                        } else {
                            current.homePages
                        },
                        xosChecklist = XosSetupChecklist(
                            isDefaultHome = systemBridge.isDefaultHomeApp(),
                            autoStartConfirmed = saved.autoStartConfirmed,
                            batteryUnrestrictedConfirmed = saved.batteryUnrestrictedConfirmed ||
                                systemBridge.isBatteryOptimizationIgnored(),
                            refreshRate144Confirmed = saved.refreshRate144Confirmed ||
                                current.telemetry.refreshRateHz >= 120
                        )
                    )
                }
                syncAutoRotateTicker()
            }
        }
    }

    private fun computeHomePages(
        apps: List<AppEntry>,
        dockSlots: List<DockSlot>,
        folders: List<AppFolder>,
        hiddenPackages: Set<String>,
        pendingInstalls: List<PendingAppInstall>
    ): List<List<HomePageItem>> {
        val dockPackages = dockSlots.mapNotNull { it.packageName }.toSet()
        val folderPackages = folders.flatMap { it.packageNames }.toSet()
        val looseApps = apps.filterNot {
            it.packageName in dockPackages ||
                it.packageName in folderPackages ||
                it.packageName in hiddenPackages
        }

        // Page 1 (index 0): Smart Stack + 16 slots (4x4)
        val page1Folders = folders.filter { it.pageIndex == 1 }.take(16).map { HomePageItem.FolderItem(it) }
        val page1AppCapacity = (16 - page1Folders.size).coerceAtLeast(0)
        val page1Apps = looseApps.take(page1AppCapacity).map { HomePageItem.AppItem(it) }
        val page1 = (page1Folders + page1Apps).toMutableList()

        // Pages 2..N (indices 1..): full 4x6 = 24 slots per page
        val extraFolders = folders.filter { it.pageIndex >= 2 }.map { HomePageItem.FolderItem(it) }
        val remainingApps = looseApps.drop(page1Apps.size).map { HomePageItem.AppItem(it) }
        val extraPages = (extraFolders + remainingApps).chunked(24).map { it.toMutableList() }

        val pages = mutableListOf(page1).apply { addAll(extraPages) }

        // Place active installing placeholders into the last Home page with free slot, or create a new Home page
        pendingInstalls.forEach { pending ->
            val lastPage = pages.last()
            val lastCapacity = if (pages.size == 1) 16 else 24
            if (lastPage.size < lastCapacity) {
                lastPage.add(HomePageItem.InstallingItem(pending))
            } else {
                pages.add(mutableListOf(HomePageItem.InstallingItem(pending)))
            }
        }

        return pages.map { it.toList() }
    }

    fun refreshInstalledAppsAndTelemetry() {
        viewModelScope.launch {
            val apps = systemBridge.loadInstalledApps()
            val dockSlots = systemBridge.resolveDockSlots(apps)
            val telemetry = systemBridge.readDeviceTelemetry()
            val contactsGranted = systemBridge.hasContactsPermission()
            val mediaGranted = systemBridge.hasMediaPermission()

            val dockPackages = dockSlots.mapNotNull { it.packageName }.toSet()
            val gridCandidates = apps.filterNot { it.packageName in dockPackages }

            val defaultFolders = buildDefaultFolders(gridCandidates)
            val activeFolders = _uiState.value.folders.ifEmpty { defaultFolders }
            val computedPages = computeHomePages(
                apps = apps,
                dockSlots = dockSlots,
                folders = activeFolders,
                hiddenPackages = _uiState.value.hiddenHomePackages,
                pendingInstalls = _uiState.value.pendingInstalls
            )

            val rings = listOf(
                DeviceBatteryRing("phone", "HP", "GT50", telemetry.batteryPercent, telemetry.isCharging),
                DeviceBatteryRing("tws", "TWS", "Buds", 68, false),
                DeviceBatteryRing("watch", "SW", "Watch", 52, false),
                DeviceBatteryRing("cooler", "CL", "Cooler", 95, false)
            )

            _uiState.update {
                it.copy(
                    isLoading = false,
                    installedApps = apps,
                    homePages = computedPages,
                    folders = activeFolders,
                    dockSlots = dockSlots,
                    telemetry = telemetry,
                    ecosystemRings = rings,
                    hasContactsPermission = contactsGranted,
                    hasMediaPermission = mediaGranted,
                    xosChecklist = it.xosChecklist.copy(
                        isDefaultHome = systemBridge.isDefaultHomeApp(),
                        batteryUnrestrictedConfirmed = it.xosChecklist.batteryUnrestrictedConfirmed ||
                            systemBridge.isBatteryOptimizationIgnored(),
                        refreshRate144Confirmed = it.xosChecklist.refreshRate144Confirmed ||
                            telemetry.refreshRateHz >= 120
                    )
                )
            }
        }
    }

    private fun buildDefaultFolders(apps: List<AppEntry>): List<AppFolder> {
        val socialPkgs = apps.filter { it.category == AppCategory.SOCIAL }.take(6).map { it.packageName }
        return buildList {
            if (socialPkgs.size >= 2) {
                add(AppFolder("folder_social", "Sosial", socialPkgs, pageIndex = 1))
            }
        }
    }

    fun setAppForegroundActive(active: Boolean) {
        if (active) {
            systemBridge.startPackageInstallListener(packageInstallListener)
        } else {
            systemBridge.stopPackageInstallListener()
        }
        if (isAppInForeground == active) return
        isAppInForeground = active
        syncAutoRotateTicker()
    }

    private fun syncAutoRotateTicker() {
        val cfg = _uiState.value.wallpaperConfig
        val shouldRun = isAppInForeground && cfg.autoRotatePlaylist && cfg.playlist.size > 1
        if (!shouldRun) {
            autoRotateJob?.cancel()
            autoRotateJob = null
            return
        }
        if (autoRotateJob?.isActive == true) return
        autoRotateJob = viewModelScope.launch {
            while (isActive) {
                delay(5_000L)
                if (!isAppInForeground) break
                val currentCfg = _uiState.value.wallpaperConfig
                if (!currentCfg.autoRotatePlaylist || currentCfg.playlist.size <= 1) break
                val idx = currentCfg.playlist.indexOfFirst { it.id == currentCfg.activeSource.id }
                val next = currentCfg.playlist[(idx + 1) % currentCfg.playlist.size]
                // Update active playlist source in memory to avoid writing DataStore every 5s
                _uiState.update {
                    it.copy(wallpaperConfig = it.wallpaperConfig.copy(activeSource = next))
                }
            }
        }
    }

    fun onScreenUnlockedOrResumed() {
        val telemetry = systemBridge.readDeviceTelemetry()
        _uiState.update {
            it.copy(
                unlockRevealTrigger = it.unlockRevealTrigger + 1,
                telemetry = telemetry,
                hasContactsPermission = systemBridge.hasContactsPermission(),
                hasMediaPermission = systemBridge.hasMediaPermission(),
                xosChecklist = it.xosChecklist.copy(
                    isDefaultHome = systemBridge.isDefaultHomeApp(),
                    batteryUnrestrictedConfirmed = it.xosChecklist.batteryUnrestrictedConfirmed ||
                        systemBridge.isBatteryOptimizationIgnored(),
                    refreshRate144Confirmed = it.xosChecklist.refreshRate144Confirmed ||
                        telemetry.refreshRateHz >= 120
                )
            )
        }
    }

    fun getAppIcon(packageName: String, activityName: String): ImageBitmap? =
        systemBridge.getAppIcon(packageName, activityName)

    fun launchApp(app: AppEntry) {
        if (_uiState.value.isEditMode) return
        systemBridge.launchApp(app)
    }

    fun launchDockSlot(slot: DockSlot) {
        if (_uiState.value.isEditMode) return
        systemBridge.launchDockSlot(slot, _uiState.value.installedApps)
    }

    fun enterEditMode() {
        _uiState.update {
            it.copy(
                isEditMode = true,
                openFolder = null,
                openAppLibraryCategory = null
            )
        }
    }

    fun exitEditMode() {
        _uiState.update { it.copy(isEditMode = false) }
    }

    fun hideAppFromHome(app: AppEntry) {
        val updatedHidden = _uiState.value.hiddenHomePackages + app.packageName
        val state = _uiState.value
        val updatedPages = computeHomePages(
            apps = state.installedApps,
            dockSlots = state.dockSlots,
            folders = state.folders,
            hiddenPackages = updatedHidden,
            pendingInstalls = state.pendingInstalls
        )
        _uiState.update {
            it.copy(
                hiddenHomePackages = updatedHidden,
                homePages = updatedPages
            )
        }
        viewModelScope.launch { prefsRepo.saveHiddenHomePackages(updatedHidden) }
    }

    fun restoreHiddenHomeApps() {
        val state = _uiState.value
        val updatedPages = computeHomePages(
            apps = state.installedApps,
            dockSlots = state.dockSlots,
            folders = state.folders,
            hiddenPackages = emptySet(),
            pendingInstalls = state.pendingInstalls
        )
        _uiState.update {
            it.copy(
                hiddenHomePackages = emptySet(),
                homePages = updatedPages
            )
        }
        viewModelScope.launch { prefsRepo.saveHiddenHomePackages(emptySet()) }
    }

    fun dissolveFolder(folderId: String) {
        val state = _uiState.value
        val updatedFolders = state.folders.filterNot { it.id == folderId }
        val updatedPages = computeHomePages(
            apps = state.installedApps,
            dockSlots = state.dockSlots,
            folders = updatedFolders,
            hiddenPackages = state.hiddenHomePackages,
            pendingInstalls = state.pendingInstalls
        )
        _uiState.update {
            it.copy(
                folders = updatedFolders,
                openFolder = if (it.openFolder?.id == folderId) null else it.openFolder,
                homePages = updatedPages
            )
        }
        viewModelScope.launch { prefsRepo.saveFolders(updatedFolders) }
    }

    private fun upsertPendingInstall(install: PendingAppInstall) {
        _uiState.update { state ->
            val exists = state.pendingInstalls.any { it.sessionId == install.sessionId }
            val updatedPending = if (exists) {
                state.pendingInstalls.map { if (it.sessionId == install.sessionId) install else it }
            } else {
                state.pendingInstalls + install
            }
            val updatedPages = computeHomePages(
                apps = state.installedApps,
                dockSlots = state.dockSlots,
                folders = state.folders,
                hiddenPackages = state.hiddenHomePackages,
                pendingInstalls = updatedPending
            )
            state.copy(pendingInstalls = updatedPending, homePages = updatedPages)
        }
    }

    private fun updatePendingInstallProgress(sessionId: Int, progress: Float) {
        val clamped = progress.coerceIn(0f, 1f)
        val nextState = when {
            clamped >= 0.90f -> AppInstallState.INSTALLING
            clamped > 0.01f -> AppInstallState.DOWNLOADING
            else -> AppInstallState.WAITING
        }
        _uiState.update { state ->
            val existing = state.pendingInstalls.firstOrNull { it.sessionId == sessionId }
                ?: PendingAppInstall(
                    sessionId = sessionId,
                    packageName = "session.$sessionId",
                    appLabel = "Aplikasi Baru",
                    progress = clamped,
                    state = nextState
                )
            val updatedItem = existing.copy(progress = clamped, state = nextState)
            val updatedPending = if (state.pendingInstalls.any { it.sessionId == sessionId }) {
                state.pendingInstalls.map { if (it.sessionId == sessionId) updatedItem else it }
            } else {
                state.pendingInstalls + updatedItem
            }
            val updatedPages = computeHomePages(
                apps = state.installedApps,
                dockSlots = state.dockSlots,
                folders = state.folders,
                hiddenPackages = state.hiddenHomePackages,
                pendingInstalls = updatedPending
            )
            state.copy(pendingInstalls = updatedPending, homePages = updatedPages)
        }
    }

    private fun removePendingInstall(sessionId: Int) {
        _uiState.update { state ->
            val updatedPending = state.pendingInstalls.filterNot { it.sessionId == sessionId }
            val updatedPages = computeHomePages(
                apps = state.installedApps,
                dockSlots = state.dockSlots,
                folders = state.folders,
                hiddenPackages = state.hiddenHomePackages,
                pendingInstalls = updatedPending
            )
            state.copy(pendingInstalls = updatedPending, homePages = updatedPages)
        }
    }

    fun simulateAppInstall() {
        val simSessionId = -999
        simulatedInstallJob?.cancel()
        val initialInstall = PendingAppInstall(
            sessionId = simSessionId,
            packageName = "com.glasshome.demo.liquidnotes",
            appLabel = "Liquid Notes",
            progress = 0f,
            state = AppInstallState.WAITING
        )
        _uiState.update { state ->
            val withoutOld = state.pendingInstalls.filterNot { it.sessionId == simSessionId }
            val updatedPending = withoutOld + initialInstall
            val updatedPages = computeHomePages(
                apps = state.installedApps,
                dockSlots = state.dockSlots,
                folders = state.folders,
                hiddenPackages = state.hiddenHomePackages,
                pendingInstalls = updatedPending
            )
            state.copy(
                isSettingsOpen = false,
                isEditMode = false,
                pendingInstalls = updatedPending,
                homePages = updatedPages
            )
        }

        val targetHomeIndex = _uiState.value.homePages.indexOfLast { page ->
            page.any { it is HomePageItem.InstallingItem && it.pending.sessionId == simSessionId }
        }.coerceAtLeast(0)
        _navigateToPageEvents.tryEmit(1 + targetHomeIndex)

        simulatedInstallJob = viewModelScope.launch {
            delay(950L)
            var progress = 0.04f
            while (progress < 0.89f && isActive) {
                updatePendingInstallProgress(simSessionId, progress)
                delay(75L)
                progress += 0.03f
            }
            updatePendingInstallProgress(simSessionId, 0.94f)
            delay(450L)
            updatePendingInstallProgress(simSessionId, 1.0f)
            delay(500L)
            removePendingInstall(simSessionId)
        }
    }

    fun openFolder(folder: AppFolder) {
        if (_uiState.value.isEditMode) return
        _uiState.update { it.copy(openFolder = folder) }
    }

    fun closeFolder() {
        _uiState.update { it.copy(openFolder = null) }
    }

    fun openAppLibraryCategory(category: AppCategory, apps: List<AppEntry>) {
        _uiState.update { it.copy(openAppLibraryCategory = category to apps) }
    }

    fun closeAppLibraryCategory() {
        _uiState.update { it.copy(openAppLibraryCategory = null) }
    }

    fun openSpotlight() {
        _uiState.update {
            it.copy(
                isSpotlightOpen = true,
                isEditMode = false,
                isSettingsOpen = false,
                openFolder = null,
                openAppLibraryCategory = null,
                hasContactsPermission = systemBridge.hasContactsPermission(),
                hasMediaPermission = systemBridge.hasMediaPermission()
            )
        }
        onSpotlightQueryChange(_uiState.value.spotlightQuery)
    }

    fun closeSpotlight() {
        spotlightSearchJob?.cancel()
        _uiState.update {
            it.copy(
                isSpotlightOpen = false,
                spotlightQuery = "",
                spotlightApps = emptyList(),
                spotlightContacts = emptyList(),
                spotlightFiles = emptyList()
            )
        }
    }

    fun onSpotlightQueryChange(query: String) {
        _uiState.update { it.copy(spotlightQuery = query) }
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            spotlightSearchJob?.cancel()
            _uiState.update {
                it.copy(
                    spotlightApps = _uiState.value.installedApps.take(8),
                    spotlightContacts = emptyList(),
                    spotlightFiles = emptyList()
                )
            }
            return
        }

        val matchingApps = _uiState.value.installedApps
            .filter {
                it.label.contains(trimmed, ignoreCase = true) ||
                    it.packageName.contains(trimmed, ignoreCase = true)
            }
            .take(8)
        _uiState.update { it.copy(spotlightApps = matchingApps) }

        spotlightSearchJob?.cancel()
        spotlightSearchJob = viewModelScope.launch {
            delay(80L)
            val contactsDeferred = async { systemBridge.searchContacts(trimmed) }
            val filesDeferred = async { systemBridge.searchFiles(trimmed) }
            _uiState.update {
                it.copy(
                    spotlightContacts = contactsDeferred.await(),
                    spotlightFiles = filesDeferred.await()
                )
            }
        }
    }

    fun onPermissionsUpdated() {
        _uiState.update {
            it.copy(
                hasContactsPermission = systemBridge.hasContactsPermission(),
                hasMediaPermission = systemBridge.hasMediaPermission()
            )
        }
        if (_uiState.value.isSpotlightOpen) {
            onSpotlightQueryChange(_uiState.value.spotlightQuery)
        }
    }

    fun dialContact(phoneNumber: String) {
        systemBridge.dialContact(phoneNumber)
    }

    fun openFile(file: SpotlightFile) {
        systemBridge.openFile(file)
    }

    fun openSettings() {
        _uiState.update {
            it.copy(
                isSettingsOpen = true,
                isEditMode = false,
                openFolder = null,
                openAppLibraryCategory = null,
                xosChecklist = it.xosChecklist.copy(
                    isDefaultHome = systemBridge.isDefaultHomeApp(),
                    batteryUnrestrictedConfirmed = it.xosChecklist.batteryUnrestrictedConfirmed ||
                        systemBridge.isBatteryOptimizationIgnored(),
                    refreshRate144Confirmed = it.xosChecklist.refreshRate144Confirmed ||
                        it.telemetry.refreshRateHz >= 120
                )
            )
        }
    }

    fun closeSettings() {
        _uiState.update { it.copy(isSettingsOpen = false) }
    }

    fun setIconStyleMode(mode: IconStyleMode) {
        _uiState.update { it.copy(iconStyleMode = mode) }
        viewModelScope.launch { prefsRepo.setIconStyleMode(mode) }
    }

    fun setIconTintColor(color: Color) {
        _uiState.update { it.copy(iconTintColor = color) }
        viewModelScope.launch { prefsRepo.setIconTintColor(color) }
    }

    fun setIconScale(scale: Float) {
        val clamped = scale.coerceIn(0.80f, 1.20f)
        _uiState.update { it.copy(iconScale = clamped) }
        viewModelScope.launch { prefsRepo.setIconScale(clamped) }
    }

    fun setGlassMaterialMode(mode: GlassMaterialMode) {
        _uiState.update { it.copy(glassMaterialMode = mode) }
        viewModelScope.launch { prefsRepo.setGlassMaterialMode(mode) }
    }

    fun updateWidgetConfig(config: TodayWidgetConfig) {
        _uiState.update { it.copy(widgetConfig = config) }
        viewModelScope.launch { prefsRepo.saveWidgetConfig(config) }
    }

    fun updateWallpaperConfig(config: AtmoWallpaperConfig) {
        _uiState.update { it.copy(wallpaperConfig = config) }
        syncAutoRotateTicker()
        viewModelScope.launch { prefsRepo.saveWallpaperConfig(config) }
    }

    fun setAtmoEffect(effect: AtmoEffect) {
        updateWallpaperConfig(_uiState.value.wallpaperConfig.copy(effect = effect))
    }

    fun setWallpaperBehaviorMode(mode: WallpaperBehaviorMode) {
        updateWallpaperConfig(_uiState.value.wallpaperConfig.copy(behaviorMode = mode))
        if (mode != WallpaperBehaviorMode.ALWAYS) {
            triggerUnlockPreview()
        }
    }

    fun setLockClockStyle(style: LockClockStyle) {
        updateWallpaperConfig(_uiState.value.wallpaperConfig.copy(lockClockStyle = style))
    }

    fun startLockScreenPreview() {
        _uiState.update {
            it.copy(
                isSettingsOpen = false,
                isSpotlightOpen = false,
                openFolder = null,
                openAppLibraryCategory = null,
                isEditMode = false,
                isLockScreenPreview = true
            )
        }
    }

    fun unlockFromPreview() {
        _uiState.update {
            it.copy(
                isLockScreenPreview = false,
                unlockRevealTrigger = it.unlockRevealTrigger + 1
            )
        }
    }

    fun addLocalWallpaperUri(uri: Uri) {
        runCatching {
            getApplication<Application>().contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val title = "Galeri (${uri.lastPathSegment?.takeLast(10) ?: "Foto"})"
        val newSource = WallpaperSource.LocalUri(
            id = "local_${uri.toString().hashCode()}",
            title = title,
            uriString = uri.toString()
        )
        val current = _uiState.value.wallpaperConfig
        val updatedPlaylist = (current.playlist + newSource).distinctBy { it.id }
        updateWallpaperConfig(
            current.copy(
                activeSource = newSource,
                playlist = updatedPlaylist
            )
        )
    }

    fun togglePlaylistSource(source: WallpaperSource) {
        val current = _uiState.value.wallpaperConfig
        val exists = current.playlist.any { it.id == source.id }
        val updated = if (exists && current.playlist.size > 1) {
            current.playlist.filterNot { it.id == source.id }
        } else if (!exists) {
            current.playlist + source
        } else {
            current.playlist
        }
        updateWallpaperConfig(current.copy(playlist = updated))
    }

    fun triggerUnlockPreview() {
        _uiState.update { it.copy(unlockRevealTrigger = it.unlockRevealTrigger + 1) }
    }

    fun toggleReminder(id: String) {
        val updated = _uiState.value.reminders.map { item ->
            if (item.id == id) item.copy(isCompleted = !item.isCompleted) else item
        }
        _uiState.update { it.copy(reminders = updated) }
        viewModelScope.launch { prefsRepo.saveReminders(updated) }
    }

    fun addReminder(title: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        val newItem = ReminderItem(
            id = "rem_${System.currentTimeMillis()}",
            title = clean,
            dueLabel = "Hari ini",
            isCompleted = false
        )
        val updated = listOf(newItem) + _uiState.value.reminders
        _uiState.update { it.copy(reminders = updated) }
        viewModelScope.launch { prefsRepo.saveReminders(updated) }
    }

    fun deleteReminder(id: String) {
        val updated = _uiState.value.reminders.filterNot { it.id == id }
        _uiState.update { it.copy(reminders = updated) }
        viewModelScope.launch { prefsRepo.saveReminders(updated) }
    }

    fun openDefaultHomeSetup() = systemBridge.openDefaultHomeSettings()
    fun openAutoStartSetup() = systemBridge.openXosAutoStartSettings()
    fun openBatterySetup() = systemBridge.openBatteryUnrestrictedSettings()
    fun openRefreshRateSetup() = systemBridge.openDisplayRefreshRateSettings()

    fun toggleXosChecklistFlag(
        autoStart: Boolean? = null,
        battery: Boolean? = null,
        refresh144: Boolean? = null
    ) {
        val cur = _uiState.value.xosChecklist
        val updated = cur.copy(
            isDefaultHome = systemBridge.isDefaultHomeApp(),
            autoStartConfirmed = autoStart ?: cur.autoStartConfirmed,
            batteryUnrestrictedConfirmed = battery ?: cur.batteryUnrestrictedConfirmed,
            refreshRate144Confirmed = refresh144 ?: cur.refreshRate144Confirmed
        )
        _uiState.update { it.copy(xosChecklist = updated) }
        viewModelScope.launch { prefsRepo.updateXosChecklist(updated) }
    }
}
