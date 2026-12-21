package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LauncherPreferencesRepository
import com.example.data.SystemBridgeRepository
import com.example.model.AppCategory
import com.example.model.AppEntry
import com.example.model.AppFolder
import com.example.model.AtmoEffect
import com.example.model.AtmoWallpaperConfig
import com.example.model.DeviceBatteryRing
import com.example.model.DockSlot
import com.example.model.GlassMaterialMode
import com.example.model.IconStyleMode
import com.example.model.LauncherUiState
import com.example.model.LockClockStyle
import com.example.model.ReminderItem
import com.example.model.SpotlightFile
import com.example.model.TodayWidgetConfig
import com.example.model.WallpaperBehaviorMode
import com.example.model.WallpaperSource
import com.example.model.XosSetupChecklist
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = LauncherPreferencesRepository(application)
    private val systemBridge = SystemBridgeRepository(application)

    private val _uiState = MutableStateFlow(LauncherUiState())
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    private var spotlightSearchJob: Job? = null

    init {
        observePreferences()
        refreshInstalledAppsAndTelemetry()
        startAutoRotateTicker()
    }

    private fun observePreferences() {
        viewModelScope.launch {
            prefsRepo.settingsFlow.collect { saved ->
                _uiState.update { current ->
                    val updatedFolders = saved.customFolders ?: current.folders
                    current.copy(
                        iconStyleMode = saved.iconStyleMode,
                        iconTintColor = saved.iconTintColor,
                        glassMaterialMode = saved.glassMaterialMode,
                        wallpaperConfig = saved.wallpaperConfig,
                        widgetConfig = saved.widgetConfig,
                        reminders = saved.reminders,
                        folders = updatedFolders,
                        xosChecklist = XosSetupChecklist(
                            isDefaultHome = systemBridge.isDefaultHomeApp(),
                            autoStartConfirmed = saved.autoStartConfirmed,
                            batteryUnrestrictedConfirmed = saved.batteryUnrestrictedConfirmed,
                            refreshRate144Confirmed = saved.refreshRate144Confirmed
                        )
                    )
                }
            }
        }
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
            val folderPackages = activeFolders.flatMap { it.packageNames }.toSet()
            val looseApps = gridCandidates.filterNot { it.packageName in folderPackages }

            // Home 1 has 16 icon slots (4x4 below Smart Stack), Home 2 has 16 icon slots (4x4)
            val home1SlotCount = (16 - activeFolders.count { it.pageIndex == 1 }).coerceAtLeast(8)
            val home1Apps = looseApps.take(home1SlotCount)
            val home2Apps = looseApps.drop(home1SlotCount).take(16)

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
                    home1Apps = home1Apps,
                    home2Apps = home2Apps,
                    folders = activeFolders,
                    dockSlots = dockSlots,
                    telemetry = telemetry,
                    ecosystemRings = rings,
                    hasContactsPermission = contactsGranted,
                    hasMediaPermission = mediaGranted,
                    xosChecklist = it.xosChecklist.copy(
                        isDefaultHome = systemBridge.isDefaultHomeApp()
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

    private fun startAutoRotateTicker() {
        viewModelScope.launch {
            while (isActive) {
                delay(5_000L)
                val cfg = _uiState.value.wallpaperConfig
                if (cfg.autoRotatePlaylist && cfg.playlist.size > 1) {
                    val idx = cfg.playlist.indexOfFirst { it.id == cfg.activeSource.id }
                    val next = cfg.playlist[(idx + 1) % cfg.playlist.size]
                    updateWallpaperConfig(cfg.copy(activeSource = next))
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
                xosChecklist = it.xosChecklist.copy(isDefaultHome = systemBridge.isDefaultHomeApp())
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
        _uiState.update { it.copy(isEditMode = true, openFolder = null) }
    }

    fun exitEditMode() {
        _uiState.update { it.copy(isEditMode = false) }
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
                xosChecklist = it.xosChecklist.copy(isDefaultHome = systemBridge.isDefaultHomeApp())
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
