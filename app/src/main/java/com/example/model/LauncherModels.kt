package com.example.model

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.R

enum class AppCategory(val displayTitle: String) {
    PRODUCTIVITY("Produktivitas"),
    SOCIAL("Sosial"),
    GAMES_ENTERTAINMENT("Gaming & Hiburan"),
    CREATIVITY("Foto & Kreativitas"),
    UTILITIES("Utilitas"),
    OTHER("Lainnya")
}

@Immutable
data class AppEntry(
    val packageName: String,
    val activityName: String,
    val label: String,
    val category: AppCategory,
    val isSystemApp: Boolean = false
)

@Immutable
data class AppFolder(
    val id: String,
    val title: String,
    val packageNames: List<String>,
    val pageIndex: Int = 1
)

enum class DockRole(val fallbackLabel: String) {
    PHONE("Telepon"),
    BROWSER("Browser"),
    MESSAGES("Pesan"),
    CAMERA("Kamera")
}

@Immutable
data class DockSlot(
    val slotIndex: Int,
    val role: DockRole,
    val packageName: String? = null
)

enum class IconStyleMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    CLEAR("Clear"),
    TINTED("Tinted")
}

enum class GlassMaterialMode(val label: String) {
    CLEAR("Clear"),
    TINTED("Tinted")
}

enum class AtmoEffect(val label: String, val subtitle: String) {
    ORIGINAL("Original (Tajam)", "Tanpa filter tambahan"),
    ATMOSPHERE("Atmosphere", "Gradien atmosferik lembut"),
    REEDED_GLASS("Reeded Glass", "Garis refraksi kaca vertikal"),
    FROSTED_BLUR("Frosted Blur", "Difusi embun lembut"),
    HALFTONE_PRINT("Halftone Print", "Tekstur titik cetak retro"),
    COLOR_FILL_BW("Color Fill (B&W)", "Monokrom kontras tinggi"),
    VHS_TAPE("VHS Tape", "Scanline retro & aberasi")
}

enum class WallpaperBehaviorMode(val label: String, val subtitle: String) {
    ALWAYS("Always", "Selalu aktif di Home"),
    NORMAL("Normal", "Blur di Lock → Tajam di Home"),
    REVERSE("Reverse", "Tajam di Lock → Blur di Home")
}

enum class LockClockStyle(val label: String) {
    GLASS("Glass"),
    TRANSLUCENT("Translucent"),
    ADAPTIVE("Adaptive")
}

@Immutable
sealed interface WallpaperSource {
    val id: String
    val title: String

    @Immutable
    data class Preset(
        override val id: String,
        override val title: String,
        @param:DrawableRes val drawableRes: Int
    ) : WallpaperSource

    @Immutable
    data class GradientPreset(
        override val id: String,
        override val title: String
    ) : WallpaperSource

    @Immutable
    data class LocalUri(
        override val id: String,
        override val title: String,
        val uriString: String
    ) : WallpaperSource
}

object BuiltInWallpapers {
    val LiquidGlass = WallpaperSource.Preset("wp_liquid", "Liquid Glass", R.drawable.img_wallpaper_aurora)
    val AuroraCyan = WallpaperSource.GradientPreset("wp_aurora", "Aurora Cyan")
    val SunsetTitanium = WallpaperSource.Preset("wp_sunset", "Sunset Titanium", R.drawable.img_wallpaper_dune)
    val Obsidian = WallpaperSource.Preset("wp_obsidian", "Obsidian", R.drawable.img_wallpaper_obsidian)
    val all: List<WallpaperSource> = listOf(LiquidGlass, AuroraCyan, SunsetTitanium, Obsidian)
}

@Immutable
data class AtmoWallpaperConfig(
    val activeSource: WallpaperSource = BuiltInWallpapers.LiquidGlass,
    val effect: AtmoEffect = AtmoEffect.ATMOSPHERE,
    val blurDp: Float = 14f,
    val dimness: Float = 0.12f,
    val grainAmount: Float = 0.08f,
    val transitionDurationMs: Int = 380,
    val behaviorMode: WallpaperBehaviorMode = WallpaperBehaviorMode.ALWAYS,
    val lockClockStyle: LockClockStyle = LockClockStyle.GLASS,
    val autoRotatePlaylist: Boolean = false,
    val playlist: List<WallpaperSource> = BuiltInWallpapers.all
)

@Immutable
data class TodayWidgetConfig(
    val showBatteries: Boolean = true,
    val showReminders: Boolean = true,
    val showScreenTime: Boolean = true,
    val showWorldClock: Boolean = true,
    val showMemories: Boolean = false
)

@Immutable
data class ReminderItem(
    val id: String,
    val title: String,
    val dueLabel: String,
    val isCompleted: Boolean
)

@Immutable
data class DeviceBatteryRing(
    val id: String,
    val code: String,
    val label: String,
    val percent: Int,
    val isCharging: Boolean = false
)

@Immutable
data class DeviceTelemetry(
    val deviceName: String = "Infinix GT 50 Pro",
    val chipName: String = "Dimensity 8400 Ultimate",
    val androidVersionLabel: String = "Android 16",
    val screenWidthPx: Int = 1208,
    val screenHeightPx: Int = 2644,
    val batteryCapacityMah: Int = 6500,
    val batteryPercent: Int = 84,
    val isCharging: Boolean = false,
    val chargingWattageLabel: String = "45W Kabel / 30W Wireless",
    val refreshRateHz: Int = 144,
    val totalRamGb: Float = 12f,
    val availableRamGb: Float = 6.8f
)

@Immutable
data class SpotlightContact(
    val id: String,
    val name: String,
    val phoneNumber: String
)

enum class SpotlightFileType(val label: String) {
    IMAGE("Gambar"),
    PDF("PDF"),
    DOCUMENT("Dokumen")
}

@Immutable
data class SpotlightFile(
    val id: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val contentUri: String,
    val fileType: SpotlightFileType
)

@Immutable
data class XosSetupChecklist(
    val isDefaultHome: Boolean = false,
    val autoStartConfirmed: Boolean = false,
    val batteryUnrestrictedConfirmed: Boolean = false,
    val refreshRate144Confirmed: Boolean = false
)

enum class AppInstallState {
    WAITING,
    DOWNLOADING,
    INSTALLING
}

@Immutable
data class PendingAppInstall(
    val sessionId: Int,
    val packageName: String,
    val appLabel: String,
    val progress: Float = 0f,
    val state: AppInstallState = AppInstallState.WAITING
)

@Immutable
sealed interface HomePageItem {
    val stableKey: String

    @Immutable
    data class FolderItem(val folder: AppFolder) : HomePageItem {
        override val stableKey: String = "folder_${folder.id}"
    }

    @Immutable
    data class AppItem(val app: AppEntry) : HomePageItem {
        override val stableKey: String = "app_${app.packageName}_${app.activityName}"
    }

    @Immutable
    data class InstallingItem(val pending: PendingAppInstall) : HomePageItem {
        override val stableKey: String = "install_${pending.sessionId}"
    }
}

@Immutable
data class LauncherUiState(
    val isLoading: Boolean = true,
    val installedApps: List<AppEntry> = emptyList(),
    val homePages: List<List<HomePageItem>> = listOf(emptyList()),
    val pendingInstalls: List<PendingAppInstall> = emptyList(),
    val folders: List<AppFolder> = emptyList(),
    val hiddenHomePackages: Set<String> = emptySet(),
    val dockSlots: List<DockSlot> = emptyList(),
    val iconStyleMode: IconStyleMode = IconStyleMode.LIGHT,
    val iconTintColor: Color = Color(0xFF38BDF8),
    val iconScale: Float = 1.0f,
    val glassMaterialMode: GlassMaterialMode = GlassMaterialMode.CLEAR,
    val wallpaperConfig: AtmoWallpaperConfig = AtmoWallpaperConfig(),
    val widgetConfig: TodayWidgetConfig = TodayWidgetConfig(),
    val unlockRevealTrigger: Int = 0,
    val isLockScreenPreview: Boolean = false,
    val telemetry: DeviceTelemetry = DeviceTelemetry(),
    val ecosystemRings: List<DeviceBatteryRing> = emptyList(),
    val reminders: List<ReminderItem> = emptyList(),
    val weeklyScreenTimeHours: List<Pair<String, Float>> = listOf(
        "S" to 3.9f,
        "S" to 4.8f,
        "R" to 3.1f,
        "K" to 4.4f,
        "J" to 5.4f,
        "S" to 2.9f,
        "M" to 3.6f
    ),
    val isEditMode: Boolean = false,
    val openFolder: AppFolder? = null,
    val openAppLibraryCategory: Pair<AppCategory, List<AppEntry>>? = null,
    val isSpotlightOpen: Boolean = false,
    val spotlightQuery: String = "",
    val spotlightApps: List<AppEntry> = emptyList(),
    val spotlightContacts: List<SpotlightContact> = emptyList(),
    val spotlightFiles: List<SpotlightFile> = emptyList(),
    val hasContactsPermission: Boolean = false,
    val hasMediaPermission: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val xosChecklist: XosSetupChecklist = XosSetupChecklist()
)
