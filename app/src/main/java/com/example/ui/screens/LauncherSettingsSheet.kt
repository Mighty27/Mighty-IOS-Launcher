package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.engine.AtmoStyledClockText
import com.example.engine.AtmoWallpaperBackground
import com.example.engine.AuroraMeshWallpaperCanvas
import com.example.engine.LiquidGlassContainer
import com.example.model.AtmoEffect
import com.example.model.AtmoWallpaperConfig
import com.example.model.BuiltInWallpapers
import com.example.model.DeviceTelemetry
import com.example.model.GlassMaterialMode
import com.example.model.IconStyleMode
import com.example.model.LockClockStyle
import com.example.model.TodayWidgetConfig
import com.example.model.WallpaperBehaviorMode
import com.example.model.WallpaperSource
import com.example.model.XosSetupChecklist
import com.example.ui.theme.AmberSun
import com.example.ui.theme.CobaltGlow
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanRefraction
import com.example.ui.theme.IconTintPresets
import com.example.ui.theme.MintCharge
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextSecondaryLight
import com.example.ui.theme.TextTertiaryLight
import com.example.ui.theme.VioletPrism
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val IosGroupShape = RoundedCornerShape(22.dp)
private val IosDividerColor = Color(0x18FFFFFF)

@Composable
fun LauncherSettingsSheet(
    iconStyleMode: IconStyleMode,
    iconTintColor: Color,
    iconScale: Float,
    glassMaterialMode: GlassMaterialMode,
    wallpaperConfig: AtmoWallpaperConfig,
    widgetConfig: TodayWidgetConfig,
    xosChecklist: XosSetupChecklist,
    telemetry: DeviceTelemetry,
    hiddenHomeAppsCount: Int,
    onSetIconStyleMode: (IconStyleMode) -> Unit,
    onSetIconTintColor: (Color) -> Unit,
    onSetIconScale: (Float) -> Unit,
    onSetGlassMaterialMode: (GlassMaterialMode) -> Unit,
    onUpdateWidgetConfig: (TodayWidgetConfig) -> Unit,
    onUpdateWallpaperConfig: (AtmoWallpaperConfig) -> Unit,
    onSetAtmoEffect: (AtmoEffect) -> Unit,
    onSetBehaviorMode: (WallpaperBehaviorMode) -> Unit,
    onSetLockClockStyle: (LockClockStyle) -> Unit,
    onPickLocalPhoto: (Uri) -> Unit,
    onTogglePlaylistSource: (WallpaperSource) -> Unit,
    onRestoreHiddenHomeApps: () -> Unit,
    onSimulateAppInstall: () -> Unit,
    onEnterEditMode: () -> Unit,
    onOpenSpotlight: () -> Unit,
    onJumpToTodayView: () -> Unit,
    onStartLockPreview: () -> Unit,
    onOpenDefaultHome: () -> Unit,
    onOpenAutoStart: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenRefreshRateSettings: () -> Unit,
    onToggleXosFlag: (Boolean?, Boolean?, Boolean?) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickLocalPhoto(uri)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(60f)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xEB070C1A),
                        Color(0xF2040813),
                        Color(0xF502050D)
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .navigationBarsPadding()
            .testTag("launcher_settings_sheet")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Minimalist iOS Sheet Header (Drag Handle + Title + Done Pill)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color(0x48FFFFFF))
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Pengaturan",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .defaultMinSize(minWidth = 76.dp, minHeight = 36.dp)
                            .clip(CircleShape)
                            .background(CyanRefraction.copy(alpha = 0.20f))
                            .border(1.dp, CyanRefraction.copy(alpha = 0.44f), CircleShape)
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .testTag("settings_close_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Selesai",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFE0F2FE),
                            maxLines = 1
                        )
                    }
                }
            }

            // Single Clean Scrollable iOS Settings Column with 3 Main Grouped Cards
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Spacer(modifier = Modifier.height(2.dp))

                // GRUP 1: TAMPILAN & IKON
                AppearanceAndIconsGroup(
                    iconStyleMode = iconStyleMode,
                    iconTintColor = iconTintColor,
                    iconScale = iconScale,
                    glassMaterialMode = glassMaterialMode,
                    onSetIconStyleMode = onSetIconStyleMode,
                    onSetIconTintColor = onSetIconTintColor,
                    onSetIconScale = onSetIconScale,
                    onSetGlassMaterialMode = onSetGlassMaterialMode
                )

                // GRUP 2: WALLPAPER & ATMO ENGINE
                WallpaperAndAtmoGroup(
                    config = wallpaperConfig,
                    telemetry = telemetry,
                    onUpdateConfig = onUpdateWallpaperConfig,
                    onSetEffect = onSetAtmoEffect,
                    onSetBehaviorMode = onSetBehaviorMode,
                    onSetLockClockStyle = onSetLockClockStyle,
                    onPickPhotoClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onTogglePlaylistSource = onTogglePlaylistSource,
                    onStartLockPreview = onStartLockPreview
                )

                // GRUP 3: TODAY VIEW & SISTEM
                TodayViewAndSystemGroup(
                    widgetConfig = widgetConfig,
                    xosChecklist = xosChecklist,
                    telemetry = telemetry,
                    hiddenHomeAppsCount = hiddenHomeAppsCount,
                    onUpdateWidgetConfig = onUpdateWidgetConfig,
                    onRestoreHiddenHomeApps = onRestoreHiddenHomeApps,
                    onSimulateAppInstall = onSimulateAppInstall,
                    onOpenDefaultHome = onOpenDefaultHome,
                    onOpenAutoStart = onOpenAutoStart,
                    onOpenBatterySettings = onOpenBatterySettings,
                    onOpenRefreshRateSettings = onOpenRefreshRateSettings,
                    onToggleXosFlag = onToggleXosFlag
                )

                // Subtle Dynamic Device Footer
                Text(
                    text = "${telemetry.deviceName} • ${telemetry.androidVersionLabel} • ${telemetry.screenWidthPx}×${telemetry.screenHeightPx} • ${telemetry.refreshRateHz}Hz",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiaryLight,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun IosGroupSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            color = TextTertiaryLight,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        LiquidGlassContainer(
            glassMode = GlassMaterialMode.TINTED,
            shape = IosGroupShape,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                content = content
            )
        }
    }
}

@Composable
private fun IosIconBadge(
    icon: ImageVector,
    tint: Color
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(tint.copy(alpha = 0.22f))
            .border(0.8.dp, tint.copy(alpha = 0.42f), RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(17.dp)
        )
    }
}

@Composable
private fun IosInsetDivider() {
    HorizontalDivider(
        color = IosDividerColor,
        thickness = 0.8.dp,
        modifier = Modifier.padding(start = 54.dp, end = 12.dp)
    )
}

@Composable
private fun IosFullDivider() {
    HorizontalDivider(
        color = IosDividerColor,
        thickness = 0.8.dp,
        modifier = Modifier.padding(horizontal = 12.dp)
    )
}

@Composable
private fun AppearanceAndIconsGroup(
    iconStyleMode: IconStyleMode,
    iconTintColor: Color,
    iconScale: Float,
    glassMaterialMode: GlassMaterialMode,
    onSetIconStyleMode: (IconStyleMode) -> Unit,
    onSetIconTintColor: (Color) -> Unit,
    onSetIconScale: (Float) -> Unit,
    onSetGlassMaterialMode: (GlassMaterialMode) -> Unit
) {
    IosGroupSection(title = "Tampilan & Ikon") {
        // Row 1: Gaya Ikon segmented pill + animated tint swatches
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IosIconBadge(icon = Icons.Rounded.Apps, tint = CobaltGlow)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Gaya Ikon",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1
                    )
                    Text(
                        text = "Sesuaikan tampilan ikon Home & Dock",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondaryLight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x66020617))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconStyleMode.entries.forEach { mode ->
                    val selected = iconStyleMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) Color(0x36FFFFFF) else Color.Transparent)
                            .border(
                                width = if (selected) 0.8.dp else 0.dp,
                                color = if (selected) Color(0x48FFFFFF) else Color.Transparent,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { onSetIconStyleMode(mode) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color.White else TextSecondaryLight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = iconStyleMode == IconStyleMode.TINTED,
                enter = fadeIn(tween(200)) + expandVertically(tween(220)),
                exit = fadeOut(tween(160)) + shrinkVertically(tween(180))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconTintPresets.forEach { preset ->
                        val active = preset == iconTintColor
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(preset)
                                .border(
                                    width = if (active) 2.5.dp else 1.dp,
                                    color = if (active) Color.White else Color(0x55FFFFFF),
                                    shape = CircleShape
                                )
                                .clickable { onSetIconTintColor(preset) }
                        )
                    }
                }
            }
        }

        IosInsetDivider()

        // Row 2: Custom Ukuran Ikon (real-time slider + presets + Reset 100%)
        val scalePercent = (iconScale * 100f).roundToInt()
        val approxDp = (60f * iconScale).roundToInt()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IosIconBadge(icon = Icons.Rounded.PhotoSizeSelectLarge, tint = MintCharge)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ukuran Ikon",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1
                    )
                    Text(
                        text = "$scalePercent% (${approxDp}dp)",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanRefraction,
                        maxLines = 1
                    )
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(Color(0x1CFFFFFF))
                        .border(0.8.dp, Color(0x36FFFFFF), CircleShape)
                        .clickable { onSetIconScale(1.0f) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("icon_scale_reset_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Reset",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }

            Slider(
                value = iconScale.coerceIn(0.80f, 1.20f),
                onValueChange = onSetIconScale,
                valueRange = 0.80f..1.20f,
                colors = SliderDefaults.colors(
                    thumbColor = CyanRefraction,
                    activeTrackColor = CyanRefraction,
                    inactiveTrackColor = Color(0x33FFFFFF)
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val presets = listOf(
                    "Kecil" to 0.85f,
                    "Normal" to 1.00f,
                    "Besar" to 1.15f
                )
                presets.forEach { (label, presetScale) ->
                    val active = kotlin.math.abs(iconScale - presetScale) < 0.03f
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) CyanRefraction.copy(alpha = 0.24f) else Color(0x14FFFFFF))
                            .border(
                                1.dp,
                                if (active) CyanRefraction.copy(alpha = 0.55f) else Color(0x1EFFFFFF),
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { onSetIconScale(presetScale) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) Color(0xFFE0F2FE) else Color.White,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        IosInsetDivider()

        // Row 3: Material Liquid Glass segmented toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IosIconBadge(icon = Icons.Rounded.BlurOn, tint = CyanRefraction)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Liquid Glass",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1
                )
                Text(
                    text = if (glassMaterialMode == GlassMaterialMode.CLEAR) "Transparan" else "Frosted",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondaryLight,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Row(
                modifier = Modifier
                    .width(152.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x66020617))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                GlassMaterialMode.entries.forEach { mode ->
                    val selected = glassMaterialMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) CyanRefraction.copy(alpha = 0.28f) else Color.Transparent)
                            .clickable { onSetGlassMaterialMode(mode) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color(0xFFE0F2FE) else TextSecondaryLight,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WallpaperAndAtmoGroup(
    config: AtmoWallpaperConfig,
    telemetry: DeviceTelemetry,
    onUpdateConfig: (AtmoWallpaperConfig) -> Unit,
    onSetEffect: (AtmoEffect) -> Unit,
    onSetBehaviorMode: (WallpaperBehaviorMode) -> Unit,
    onSetLockClockStyle: (LockClockStyle) -> Unit,
    onPickPhotoClick: () -> Unit,
    onTogglePlaylistSource: (WallpaperSource) -> Unit,
    onStartLockPreview: () -> Unit
) {
    val context = LocalContext.current
    var isAdvancedExpanded by remember { mutableStateOf(false) }
    var behaviorMenuExpanded by remember { mutableStateOf(false) }

    val nowTime = remember { LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")) }
    val nowDate = remember {
        LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.forLanguageTag("id-ID")))
            .replaceFirstChar { it.uppercase() }
    }

    val screenRatio = remember(telemetry.screenWidthPx, telemetry.screenHeightPx) {
        if (telemetry.screenHeightPx > 0) {
            (telemetry.screenWidthPx.toFloat() / telemetry.screenHeightPx.toFloat()).coerceIn(0.42f, 0.62f)
        } else {
            1208f / 2644f
        }
    }

    IosGroupSection(title = "Wallpaper & Atmo Engine") {
        // 1. Pratinjau Mini Live
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(152.dp)
                    .aspectRatio(screenRatio)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.5.dp, Color(0x4DFFFFFF), RoundedCornerShape(24.dp))
            ) {
                // Render live wallpaper (Preset, GradientPreset, & LocalUri) + active Atmo effect
                AtmoWallpaperBackground(
                    config = config,
                    isLocked = (config.behaviorMode == WallpaperBehaviorMode.NORMAL),
                    unlockRevealTrigger = 0,
                    modifier = Modifier.fillMaxSize()
                )

                // Live Lock Clock Style overlay
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 24.dp, start = 8.dp, end = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = nowDate,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 1
                    )
                    AtmoStyledClockText(
                        clockStyle = config.lockClockStyle,
                        timeString = nowTime,
                        fontSize = 36.sp
                    )
                }

                // Active effect pill at top-left? Keep clean, only compact Uji Unlock at bottom-right
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(Color(0xB8020617))
                        .border(1.dp, CyanRefraction.copy(alpha = 0.55f), CircleShape)
                        .clickable(onClick = onStartLockPreview)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LockOpen,
                        contentDescription = "Uji Unlock",
                        tint = CyanRefraction,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Uji Unlock",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }
        }

        IosFullDivider()

        // 2. Sumber Wallpaper (Horizontal thumbnail strip + "+ Galeri" + Auto Playlist switch)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IosIconBadge(icon = Icons.Rounded.Wallpaper, tint = CyanRefraction)
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Sumber Wallpaper",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                    maxLines = 1
                )
                Text(
                    text = config.activeSource.title,
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanRefraction,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val allSources = remember(config.playlist, config.activeSource) {
                (BuiltInWallpapers.all + config.playlist + config.activeSource).distinctBy { it.id }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                // "+ Galeri" tile
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(64.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(90.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0x1C38BDF8))
                            .border(1.dp, CyanRefraction.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .clickable(onClick = onPickPhotoClick)
                            .testTag("atmo_pick_photo_btn"),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = "Tambah Foto Galeri",
                            tint = CyanRefraction,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "+ Galeri",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFBAE6FD),
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Foto Lokal",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiaryLight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                allSources.forEach { src ->
                    val isActive = config.activeSource.id == src.id
                    val inPlaylist = config.playlist.any { it.id == src.id }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(64.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(90.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (isActive) 2.dp else 1.dp,
                                    color = if (isActive) CyanRefraction else Color(0x36FFFFFF),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { onUpdateConfig(config.copy(activeSource = src)) }
                        ) {
                            when (src) {
                                is WallpaperSource.Preset -> Image(
                                    painter = painterResource(src.drawableRes),
                                    contentDescription = src.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                is WallpaperSource.GradientPreset -> AuroraMeshWallpaperCanvas(
                                    modifier = Modifier.fillMaxSize()
                                )
                                is WallpaperSource.LocalUri -> AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(Uri.parse(src.uriString))
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = src.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            if (config.autoRotatePlaylist) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .minimumInteractiveComponentSize()
                                        .padding(4.dp)
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x88020617))
                                        .clickable { onTogglePlaylistSource(src) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (inPlaylist) {
                                            Icons.Rounded.CheckCircle
                                        } else {
                                            Icons.Rounded.RadioButtonUnchecked
                                        },
                                        contentDescription = "Playlist ${src.title}",
                                        tint = if (inPlaylist) MintCharge else Color.White.copy(alpha = 0.78f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = src.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isActive) CyanRefraction else TextSecondaryLight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        IosInsetDivider()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    onUpdateConfig(config.copy(autoRotatePlaylist = !config.autoRotatePlaylist))
                }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IosIconBadge(icon = Icons.Rounded.AutoAwesome, tint = MintCharge)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Auto Playlist",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1
                )
                Text(
                    text = "Rotasi wallpaper tiap 5 detik",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondaryLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Switch(
                checked = config.autoRotatePlaylist,
                onCheckedChange = { onUpdateConfig(config.copy(autoRotatePlaylist = it)) },
                colors = iosSwitchColors()
            )
        }

        IosFullDivider()

        // 3. Efek Atmo (2-row minimalist chips)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Efek Atmo",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1
                )
                Text(
                    text = config.effect.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondaryLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val row1 = listOf(
                AtmoEffect.ORIGINAL to "Original",
                AtmoEffect.ATMOSPHERE to "Atmosphere",
                AtmoEffect.REEDED_GLASS to "Reeded",
                AtmoEffect.FROSTED_BLUR to "Frosted"
            )
            val row2 = listOf(
                AtmoEffect.HALFTONE_PRINT to "Halftone",
                AtmoEffect.COLOR_FILL_BW to "B&W",
                AtmoEffect.VHS_TAPE to "VHS"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row1.forEach { (effect, shortLabel) ->
                    AtmoMinimalChip(
                        label = shortLabel,
                        selected = config.effect == effect,
                        onClick = { onSetEffect(effect) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row2.forEach { (effect, shortLabel) ->
                    AtmoMinimalChip(
                        label = shortLabel,
                        selected = config.effect == effect,
                        onClick = { onSetEffect(effect) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
            }
        }

        IosFullDivider()

        // 4a. Mode Transisi (Picker)
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { behaviorMenuExpanded = true }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IosIconBadge(icon = Icons.Rounded.Animation, tint = VioletPrism)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Mode Transisi",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1
                    )
                    Text(
                        text = config.behaviorMode.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondaryLight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x1EFFFFFF))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = behaviorDisplayLabel(config.behaviorMode),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = CyanRefraction,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.UnfoldMore,
                        contentDescription = "Pilih Mode Transisi",
                        tint = CyanRefraction,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            DropdownMenu(
                expanded = behaviorMenuExpanded,
                onDismissRequest = { behaviorMenuExpanded = false },
                containerColor = Color(0xF50F172A)
            ) {
                WallpaperBehaviorMode.entries.forEach { mode ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = behaviorDisplayLabel(mode),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (config.behaviorMode == mode) FontWeight.Bold else FontWeight.Normal,
                                color = if (config.behaviorMode == mode) CyanRefraction else Color.White
                            )
                        },
                        onClick = {
                            behaviorMenuExpanded = false
                            onSetBehaviorMode(mode)
                        }
                    )
                }
            }
        }

        IosInsetDivider()

        // 4b. Jam Layar Kunci (Segmented Pill)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IosIconBadge(icon = Icons.Rounded.Schedule, tint = AmberSun)
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Jam Layar Kunci",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x66020617))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LockClockStyle.entries.forEach { style ->
                    val selected = config.lockClockStyle == style
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) Color(0x36FFFFFF) else Color.Transparent)
                            .clickable { onSetLockClockStyle(style) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = style.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color.White else TextSecondaryLight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        IosFullDivider()

        // 5. Fine-Tuning (Collapsible Accordion - default collapsed)
        val chevronRotation by animateFloatAsState(
            targetValue = if (isAdvancedExpanded) 180f else 0f,
            animationSpec = tween(220),
            label = "advancedChevron"
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { isAdvancedExpanded = !isAdvancedExpanded }
                .padding(12.dp)
                .testTag("atmo_advanced_accordion"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IosIconBadge(icon = Icons.Rounded.Tune, tint = Color(0xFFE2E8F0))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Penyesuaian Lanjutan",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1
                )
                Text(
                    text = "Blur ${config.blurDp.roundToInt()}dp • Dim ${(config.dimness * 100).roundToInt()}% • Grain ${(config.grainAmount * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondaryLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = if (isAdvancedExpanded) "Tutup Penyesuaian Lanjutan" else "Buka Penyesuaian Lanjutan",
                tint = TextSecondaryLight,
                modifier = Modifier
                    .size(22.dp)
                    .rotate(chevronRotation)
            )
        }

        AnimatedVisibility(
            visible = isAdvancedExpanded,
            enter = fadeIn(tween(200)) + expandVertically(tween(240)),
            exit = fadeOut(tween(150)) + shrinkVertically(tween(200))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HorizontalDivider(color = IosDividerColor, thickness = 0.8.dp)
                Spacer(modifier = Modifier.height(2.dp))
                CompactSliderRow(
                    label = "Blur",
                    valueLabel = "${config.blurDp.roundToInt()}dp",
                    value = config.blurDp,
                    range = 0f..32f,
                    onValueChange = { onUpdateConfig(config.copy(blurDp = it)) }
                )
                CompactSliderRow(
                    label = "Dimness",
                    valueLabel = "${(config.dimness * 100).roundToInt()}%",
                    value = config.dimness,
                    range = 0f..0.65f,
                    onValueChange = { onUpdateConfig(config.copy(dimness = it)) }
                )
                CompactSliderRow(
                    label = "Grain",
                    valueLabel = "${(config.grainAmount * 100).roundToInt()}%",
                    value = config.grainAmount,
                    range = 0f..0.40f,
                    onValueChange = { onUpdateConfig(config.copy(grainAmount = it)) }
                )
                CompactSliderRow(
                    label = "Durasi",
                    valueLabel = "${config.transitionDurationMs}ms",
                    value = config.transitionDurationMs.toFloat(),
                    range = 150f..1000f,
                    onValueChange = { onUpdateConfig(config.copy(transitionDurationMs = it.roundToInt())) }
                )
            }
        }
    }
}

@Composable
private fun TodayViewAndSystemGroup(
    widgetConfig: TodayWidgetConfig,
    xosChecklist: XosSetupChecklist,
    telemetry: DeviceTelemetry,
    hiddenHomeAppsCount: Int,
    onUpdateWidgetConfig: (TodayWidgetConfig) -> Unit,
    onRestoreHiddenHomeApps: () -> Unit,
    onSimulateAppInstall: () -> Unit,
    onOpenDefaultHome: () -> Unit,
    onOpenAutoStart: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenRefreshRateSettings: () -> Unit,
    onToggleXosFlag: (Boolean?, Boolean?, Boolean?) -> Unit
) {
    val context = LocalContext.current

    IosGroupSection(title = "Today View & Sistem") {
        // 1. 5 Widget Eksklusif Today View
        WidgetSwitchRow(
            icon = Icons.Rounded.BatteryChargingFull,
            iconTint = MintCharge,
            title = "Cincin Baterai",
            checked = widgetConfig.showBatteries,
            onCheckedChange = { onUpdateWidgetConfig(widgetConfig.copy(showBatteries = it)) }
        )
        IosInsetDivider()
        WidgetSwitchRow(
            icon = Icons.Rounded.CheckCircleOutline,
            iconTint = AmberSun,
            title = "Pengingat",
            checked = widgetConfig.showReminders,
            onCheckedChange = { onUpdateWidgetConfig(widgetConfig.copy(showReminders = it)) }
        )
        IosInsetDivider()
        WidgetSwitchRow(
            icon = Icons.Rounded.BarChart,
            iconTint = VioletPrism,
            title = "Durasi Layar",
            checked = widgetConfig.showScreenTime,
            onCheckedChange = { onUpdateWidgetConfig(widgetConfig.copy(showScreenTime = it)) }
        )
        IosInsetDivider()
        WidgetSwitchRow(
            icon = Icons.Rounded.Public,
            iconTint = CyanRefraction,
            title = "Jam Dunia",
            checked = widgetConfig.showWorldClock,
            onCheckedChange = { onUpdateWidgetConfig(widgetConfig.copy(showWorldClock = it)) }
        )
        IosInsetDivider()
        WidgetSwitchRow(
            icon = Icons.Rounded.PhotoLibrary,
            iconTint = CoralAlert,
            title = "Kenangan Pilihan",
            checked = widgetConfig.showMemories,
            onCheckedChange = { onUpdateWidgetConfig(widgetConfig.copy(showMemories = it)) }
        )

        IosFullDivider()

        // 2. Setup & Izin Sistem (live status + direct system settings tap)
        SystemSetupRow(
            icon = Icons.Rounded.Home,
            iconTint = CobaltGlow,
            title = "Default Home App",
            statusActive = xosChecklist.isDefaultHome,
            statusLabel = if (xosChecklist.isDefaultHome) "Aktif" else "Perlu Diatur",
            onClick = {
                Toast.makeText(context, "Membuka pengaturan Default Home App…", Toast.LENGTH_SHORT).show()
                onOpenDefaultHome()
            }
        )
        IosInsetDivider()
        SystemSetupRow(
            icon = Icons.Rounded.Memory,
            iconTint = CyanRefraction,
            title = "Auto-Start",
            statusActive = xosChecklist.autoStartConfirmed,
            statusLabel = if (xosChecklist.autoStartConfirmed) "Aktif" else "Perlu Diatur",
            onClick = {
                onToggleXosFlag(true, null, null)
                Toast.makeText(context, "Membuka pengaturan Auto-Start…", Toast.LENGTH_SHORT).show()
                onOpenAutoStart()
            }
        )
        IosInsetDivider()
        SystemSetupRow(
            icon = Icons.Rounded.BatteryChargingFull,
            iconTint = MintCharge,
            title = "Baterai Unrestricted",
            statusActive = xosChecklist.batteryUnrestrictedConfirmed,
            statusLabel = if (xosChecklist.batteryUnrestrictedConfirmed) "Aktif" else "Perlu Diatur",
            onClick = {
                onToggleXosFlag(null, true, null)
                Toast.makeText(context, "Membuka pengaturan Baterai Unrestricted…", Toast.LENGTH_SHORT).show()
                onOpenBatterySettings()
            }
        )
        IosInsetDivider()
        val refreshActive = telemetry.refreshRateHz >= 120 || xosChecklist.refreshRate144Confirmed
        SystemSetupRow(
            icon = Icons.Rounded.Speed,
            iconTint = AmberSun,
            title = "Refresh Rate",
            statusActive = refreshActive,
            statusLabel = if (refreshActive) "Aktif (${telemetry.refreshRateHz}Hz)" else "Perlu Diatur (${telemetry.refreshRateHz}Hz)",
            onClick = {
                Toast.makeText(context, "Membuka pengaturan Layar & Refresh Rate…", Toast.LENGTH_SHORT).show()
                onOpenRefreshRateSettings()
            }
        )

        IosInsetDivider()

        // 3. Simulasi Install App (Uji animasi App Store pie progress di Home)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clickable(onClick = onSimulateAppInstall)
                .padding(12.dp)
                .testTag("simulate_install_btn"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IosIconBadge(icon = Icons.Rounded.SystemUpdate, tint = CyanRefraction)
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Simulasi Install App",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "Uji Progress",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = CyanRefraction,
                maxLines = 1
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Jalankan Simulasi Install App",
                tint = TextTertiaryLight,
                modifier = Modifier.size(18.dp)
            )
        }

        if (hiddenHomeAppsCount > 0) {
            IosFullDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onRestoreHiddenHomeApps()
                        Toast.makeText(
                            context,
                            "$hiddenHomeAppsCount ikon dikembalikan ke Home",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IosIconBadge(icon = Icons.Rounded.RestartAlt, tint = AmberSun)
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Pulihkan $hiddenHomeAppsCount Ikon Tersembunyi",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = AmberSun,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Pulihkan",
                    tint = AmberSun,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun AtmoMinimalChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(40.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) CyanRefraction.copy(alpha = 0.24f) else Color(0x16FFFFFF))
            .border(
                width = 1.dp,
                color = if (selected) CyanRefraction.copy(alpha = 0.60f) else Color(0x1EFFFFFF),
                shape = RoundedCornerShape(11.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color(0xFFE0F2FE) else Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CompactSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondaryLight
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = CyanRefraction
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = CyanRefraction,
                activeTrackColor = CyanRefraction,
                inactiveTrackColor = Color(0x33FFFFFF)
            )
        )
    }
}

@Composable
private fun WidgetSwitchRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IosIconBadge(icon = icon, tint = iconTint)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = iosSwitchColors()
        )
    }
}

@Composable
private fun SystemSetupRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    statusActive: Boolean,
    statusLabel: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IosIconBadge(icon = icon, tint = iconTint)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = statusLabel,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (statusActive) MintCharge else AmberSun,
            maxLines = 1
        )
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = "Buka $title",
            tint = TextTertiaryLight,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun iosSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = Color.White,
    checkedTrackColor = MintCharge,
    uncheckedThumbColor = Color(0xFFE2E8F0),
    uncheckedTrackColor = Color(0x33FFFFFF),
    uncheckedBorderColor = Color(0x28FFFFFF)
)

private fun behaviorDisplayLabel(mode: WallpaperBehaviorMode): String = when (mode) {
    WallpaperBehaviorMode.ALWAYS -> "Always"
    WallpaperBehaviorMode.NORMAL -> "Normal (Blur → Tajam)"
    WallpaperBehaviorMode.REVERSE -> "Reverse (Tajam → Blur)"
}
