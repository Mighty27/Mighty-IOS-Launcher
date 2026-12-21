package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.engine.AtmoLockClockPreview
import com.example.engine.AuroraMeshWallpaperCanvas
import com.example.engine.LiquidGlassContainer
import com.example.model.AtmoEffect
import com.example.model.AtmoWallpaperConfig
import com.example.model.BuiltInWallpapers
import com.example.model.GlassMaterialMode
import com.example.model.IconStyleMode
import com.example.model.LockClockStyle
import com.example.model.TodayWidgetConfig
import com.example.model.WallpaperBehaviorMode
import com.example.model.WallpaperSource
import com.example.model.XosSetupChecklist
import com.example.ui.theme.CyanRefraction
import com.example.ui.theme.IconTintPresets
import com.example.ui.theme.MintCharge
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TextSecondaryLight
import com.example.ui.theme.TextTertiaryLight
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun LauncherSettingsSheet(
    iconStyleMode: IconStyleMode,
    iconTintColor: Color,
    glassMaterialMode: GlassMaterialMode,
    wallpaperConfig: AtmoWallpaperConfig,
    widgetConfig: TodayWidgetConfig,
    xosChecklist: XosSetupChecklist,
    onSetIconStyleMode: (IconStyleMode) -> Unit,
    onSetIconTintColor: (Color) -> Unit,
    onSetGlassMaterialMode: (GlassMaterialMode) -> Unit,
    onUpdateWidgetConfig: (TodayWidgetConfig) -> Unit,
    onUpdateWallpaperConfig: (AtmoWallpaperConfig) -> Unit,
    onSetAtmoEffect: (AtmoEffect) -> Unit,
    onSetBehaviorMode: (WallpaperBehaviorMode) -> Unit,
    onSetLockClockStyle: (LockClockStyle) -> Unit,
    onPickLocalPhoto: (Uri) -> Unit,
    onTogglePlaylistSource: (WallpaperSource) -> Unit,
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

    var selectedTab by remember { mutableIntStateOf(0) }
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickLocalPhoto(uri)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(60f)
            .background(Color(0xE6050914))
            .windowInsetsPadding(WindowInsets.statusBars)
            .navigationBarsPadding()
            .testTag("launcher_settings_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Top bar matching GT 50 Pro Launcher Lab header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Home Launcher Ringan • iOS 26 Liquid Glass",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondaryLight
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(CyanRefraction.copy(alpha = 0.16f))
                        .border(1.dp, CyanRefraction.copy(alpha = 0.36f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "1208×2644",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = CyanRefraction
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("settings_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Tutup Pengaturan",
                        tint = Color.White
                    )
                }
            }

            // 4 Tabs matching prototype: Tampilan | Widget | Atmo | XOS 16
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0x99020617))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val tabs = listOf("Tampilan", "Widget", "Atmo", "XOS 16")
                tabs.forEachIndexed { idx, label ->
                    val selected = selectedTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) Color(0x28FFFFFF) else Color.Transparent)
                            .clickable { selectedTab = idx }
                            .testTag("settings_tab_$idx"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) Color.White else TextSecondaryLight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (selectedTab) {
                    0 -> StyleAndWallpaperTab(
                        glassMaterialMode = glassMaterialMode,
                        iconStyleMode = iconStyleMode,
                        iconTintColor = iconTintColor,
                        wallpaperConfig = wallpaperConfig,
                        onSetGlassMaterialMode = onSetGlassMaterialMode,
                        onSetIconStyleMode = onSetIconStyleMode,
                        onSetIconTintColor = onSetIconTintColor,
                        onSelectWallpaper = { src ->
                            onUpdateWallpaperConfig(wallpaperConfig.copy(activeSource = src))
                        },
                        onEnterEditMode = onEnterEditMode,
                        onOpenSpotlight = onOpenSpotlight,
                        onStartLockPreview = onStartLockPreview
                    )
                    1 -> WidgetManagerTab(
                        widgetConfig = widgetConfig,
                        onUpdateWidgetConfig = onUpdateWidgetConfig,
                        onJumpToTodayView = onJumpToTodayView
                    )
                    2 -> AtmoWallpaperTab(
                        config = wallpaperConfig,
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
                    else -> Xos16SetupTab(
                        checklist = xosChecklist,
                        onOpenDefaultHome = onOpenDefaultHome,
                        onOpenAutoStart = onOpenAutoStart,
                        onOpenBatterySettings = onOpenBatterySettings,
                        onOpenRefreshRateSettings = onOpenRefreshRateSettings,
                        onToggleFlag = onToggleXosFlag
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun StyleAndWallpaperTab(
    glassMaterialMode: GlassMaterialMode,
    iconStyleMode: IconStyleMode,
    iconTintColor: Color,
    wallpaperConfig: AtmoWallpaperConfig,
    onSetGlassMaterialMode: (GlassMaterialMode) -> Unit,
    onSetIconStyleMode: (IconStyleMode) -> Unit,
    onSetIconTintColor: (Color) -> Unit,
    onSelectWallpaper: (WallpaperSource) -> Unit,
    onEnterEditMode: () -> Unit,
    onOpenSpotlight: () -> Unit,
    onStartLockPreview: () -> Unit
) {
    // 1. Icon Engine
    LiquidGlassContainer(glassMode = GlassMaterialMode.TINTED, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Gaya Ikon (Icon Engine)", style = MaterialTheme.typography.titleMedium, color = Color.White)
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                IconStyleMode.entries.forEach { mode ->
                    val selected = iconStyleMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) CyanRefraction.copy(alpha = 0.25f) else Color(0x14FFFFFF))
                            .border(
                                1.dp,
                                if (selected) CyanRefraction.copy(alpha = 0.55f) else Color(0x1CFFFFFF),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { onSetIconStyleMode(mode) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) Color(0xFFBAE6FD) else Color.White
                        )
                    }
                }
            }

            if (iconStyleMode == IconStyleMode.TINTED) {
                Spacer(modifier = Modifier.height(14.dp))
                Text("Warna Tint:", style = MaterialTheme.typography.labelMedium, color = TextSecondaryLight)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconTintPresets.forEach { preset ->
                        val active = preset == iconTintColor
                        Box(
                            modifier = Modifier
                                .size(30.dp)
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
    }

    // 2. Mode Liquid Glass (iOS 26.1)
    LiquidGlassContainer(glassMode = GlassMaterialMode.TINTED, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Mode Liquid Glass (iOS 26.1)", style = MaterialTheme.typography.titleMedium, color = Color.White)
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                GlassMaterialMode.entries.forEach { mode ->
                    val selected = glassMaterialMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) CyanRefraction.copy(alpha = 0.25f) else Color(0x14FFFFFF))
                            .border(
                                1.dp,
                                if (selected) CyanRefraction.copy(alpha = 0.55f) else Color(0x1CFFFFFF),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { onSetGlassMaterialMode(mode) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (mode == GlassMaterialMode.CLEAR) "Clear (Transparan)" else "Tinted (Frosted)",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) Color(0xFFBAE6FD) else Color.White
                        )
                    }
                }
            }
        }
    }

    // 3. 4 Built-in Wallpaper Swatches matching prototype
    LiquidGlassContainer(glassMode = GlassMaterialMode.TINTED, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Wallpaper", style = MaterialTheme.typography.titleMedium, color = Color.White)
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                BuiltInWallpapers.all.forEach { src ->
                    val selected = wallpaperConfig.activeSource.id == src.id
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) CyanRefraction else Color(0x28FFFFFF),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { onSelectWallpaper(src) }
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
                                is WallpaperSource.LocalUri -> Unit
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = src.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) CyanRefraction else TextTertiaryLight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    // 4. Quick Launcher Actions
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(46.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0x1EFFFFFF))
                .clickable(onClick = onEnterEditMode),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Mode Edit (Jiggle)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .height(46.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0x1EFFFFFF))
                .clickable(onClick = onOpenSpotlight),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Spotlight Search",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(CyanRefraction.copy(alpha = 0.20f))
            .border(1.dp, CyanRefraction.copy(alpha = 0.40f), RoundedCornerShape(12.dp))
            .clickable(onClick = onStartLockPreview),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Uji Lock → Home",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFFBAE6FD)
        )
    }
}

@Composable
private fun WidgetManagerTab(
    widgetConfig: TodayWidgetConfig,
    onUpdateWidgetConfig: (TodayWidgetConfig) -> Unit,
    onJumpToTodayView: () -> Unit
) {
    LiquidGlassContainer(glassMode = GlassMaterialMode.TINTED, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column {
                Text(
                    text = "Widget Eksklusif ala iPhone",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Tidak tersedia di bawaan Infinix GT 50 Pro (XOS 16). Aktifkan untuk tampil di Today View (paling kiri).",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondaryLight
                )
            }

            WidgetToggleRow(
                title = "Cincin Baterai (4 Perangkat)",
                subtitle = "HP, TWS, Watch, & MagCharge Cooler",
                checked = widgetConfig.showBatteries,
                onCheckedChange = { onUpdateWidgetConfig(widgetConfig.copy(showBatteries = it)) }
            )
            WidgetToggleRow(
                title = "Pengingat Interaktif",
                subtitle = "Centang tugas langsung dari Today View",
                checked = widgetConfig.showReminders,
                onCheckedChange = { onUpdateWidgetConfig(widgetConfig.copy(showReminders = it)) }
            )
            WidgetToggleRow(
                title = "Durasi Layar (Bar Chart)",
                subtitle = "Breakdown waktu Gaming, Sosial, Produktif",
                checked = widgetConfig.showScreenTime,
                onCheckedChange = { onUpdateWidgetConfig(widgetConfig.copy(showScreenTime = it)) }
            )
            WidgetToggleRow(
                title = "Jam Dunia (Jakarta, Tokyo, London)",
                subtitle = "Sinkron zona waktu otomatis",
                checked = widgetConfig.showWorldClock,
                onCheckedChange = { onUpdateWidgetConfig(widgetConfig.copy(showWorldClock = it)) }
            )
            WidgetToggleRow(
                title = "Kenangan / Foto Pilihan",
                subtitle = "Kartu editorial glass ala iOS Photos",
                checked = widgetConfig.showMemories,
                onCheckedChange = { onUpdateWidgetConfig(widgetConfig.copy(showMemories = it)) }
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CyanRefraction.copy(alpha = 0.20f))
                    .border(1.dp, CyanRefraction.copy(alpha = 0.42f), RoundedCornerShape(12.dp))
                    .clickable(onClick = onJumpToTodayView),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "← Buka Today View (Widget)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFBAE6FD)
                )
            }
        }
    }
}

@Composable
private fun WidgetToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (checked) CyanRefraction.copy(alpha = 0.12f) else Color(0x12FFFFFF))
            .border(
                1.dp,
                if (checked) CyanRefraction.copy(alpha = 0.40f) else Color(0x1CFFFFFF),
                RoundedCornerShape(14.dp)
            )
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondaryLight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = CyanRefraction,
                uncheckedColor = TextSecondaryLight,
                checkmarkColor = ObsidianBlack
            )
        )
    }
}

@Composable
private fun AtmoWallpaperTab(
    config: AtmoWallpaperConfig,
    onUpdateConfig: (AtmoWallpaperConfig) -> Unit,
    onSetEffect: (AtmoEffect) -> Unit,
    onSetBehaviorMode: (WallpaperBehaviorMode) -> Unit,
    onSetLockClockStyle: (LockClockStyle) -> Unit,
    onPickPhotoClick: () -> Unit,
    onTogglePlaylistSource: (WallpaperSource) -> Unit,
    onStartLockPreview: () -> Unit
) {
    val context = LocalContext.current

    // Header & Test Unlock button matching prototype
    LiquidGlassContainer(glassMode = GlassMaterialMode.TINTED, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Efek Wallpaper (Live Engine)", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text("100% Offline • Nothing OS & Atmo Engine Style", style = MaterialTheme.typography.labelSmall, color = TextSecondaryLight)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(CyanRefraction)
                        .clickable(onClick = onStartLockPreview)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Uji Unlock",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = ObsidianBlack
                    )
                }
            }

            // 7 Effects 2-column Grid matching prototype
            val fxPairs = AtmoEffect.entries.dropLast(1).chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                fxPairs.forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { eff ->
                            AtmoEffectGridTile(
                                effect = eff,
                                selected = config.effect == eff,
                                onClick = { onSetEffect(eff) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                val vhs = AtmoEffect.VHS_TAPE
                AtmoEffectGridTile(
                    effect = vhs,
                    selected = config.effect == vhs,
                    labelOverride = "VHS Tape (Retro Scanlines)",
                    onClick = { onSetEffect(vhs) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    // Lock Clock Preview & Behavior Mode
    val nowTime = remember { LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")) }
    val nowDate = remember {
        LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.forLanguageTag("id-ID")))
            .replaceFirstChar { it.uppercase() }
    }

    LiquidGlassContainer(glassMode = GlassMaterialMode.TINTED, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Jam Wallpaper (Lock)", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text("Pratinjau Live", style = MaterialTheme.typography.labelSmall, color = MintCharge)
            }
            Spacer(modifier = Modifier.height(10.dp))
            AtmoLockClockPreview(
                clockStyle = config.lockClockStyle,
                timeString = nowTime,
                dateString = nowDate
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                LockClockStyle.entries.forEach { style ->
                    val selected = config.lockClockStyle == style
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) CyanRefraction else Color(0x1CFFFFFF))
                            .clickable { onSetLockClockStyle(style) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = style.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) ObsidianBlack else Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Perilaku Efek (Lock ↔ Home)",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondaryLight,
                modifier = Modifier.align(Alignment.Start)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                WallpaperBehaviorMode.entries.forEach { mode ->
                    val selected = config.behaviorMode == mode
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) CyanRefraction.copy(alpha = 0.24f) else Color(0x18FFFFFF))
                            .border(1.dp, if (selected) CyanRefraction else Color(0x28FFFFFF), RoundedCornerShape(12.dp))
                            .clickable { onSetBehaviorMode(mode) }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) Color(0xFFBAE6FD) else Color.White,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = mode.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) CyanRefraction.copy(alpha = 0.85f) else TextTertiaryLight,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    // Fine-Tuning Sliders
    LiquidGlassContainer(glassMode = GlassMaterialMode.TINTED, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Fine-Tuning Sliders", style = MaterialTheme.typography.titleMedium, color = Color.White)
            SliderRow(
                label = "Blur",
                valueLabel = "${config.blurDp.roundToInt()}dp",
                value = config.blurDp,
                range = 0f..18f,
                onValueChange = { onUpdateConfig(config.copy(blurDp = it)) }
            )
            SliderRow(
                label = "Dimness",
                valueLabel = "${(config.dimness * 100).roundToInt()}%",
                value = config.dimness,
                range = 0f..0.65f,
                onValueChange = { onUpdateConfig(config.copy(dimness = it)) }
            )
            SliderRow(
                label = "Grain",
                valueLabel = "${(config.grainAmount * 100).roundToInt()}%",
                value = config.grainAmount,
                range = 0f..0.40f,
                onValueChange = { onUpdateConfig(config.copy(grainAmount = it)) }
            )
            SliderRow(
                label = "Durasi",
                valueLabel = "${config.transitionDurationMs}ms",
                value = config.transitionDurationMs.toFloat(),
                range = 150f..1000f,
                onValueChange = { onUpdateConfig(config.copy(transitionDurationMs = it.roundToInt())) }
            )
        }
    }

    // Local Upload & 5s Auto-Rotate Playlist
    LiquidGlassContainer(glassMode = GlassMaterialMode.TINTED, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x1EFFFFFF))
                        .clickable(onClick = onPickPhotoClick)
                        .testTag("atmo_pick_photo_btn")
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Upload Foto Lokal", tint = CyanRefraction, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("+ Upload Foto Lokal", style = MaterialTheme.typography.labelMedium, color = Color.White)
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (config.autoRotatePlaylist) MintCharge.copy(alpha = 0.25f) else Color(0x14FFFFFF))
                        .border(
                            1.dp,
                            if (config.autoRotatePlaylist) MintCharge.copy(alpha = 0.55f) else Color(0x28FFFFFF),
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { onUpdateConfig(config.copy(autoRotatePlaylist = !config.autoRotatePlaylist)) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (config.autoRotatePlaylist) "Auto Playlist: ON (5s)" else "Auto Playlist: OFF",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (config.autoRotatePlaylist) Color(0xFFA7F3D0) else Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            val allSources = remember(config.playlist) {
                (BuiltInWallpapers.all + config.playlist).distinctBy { it.id }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                allSources.forEach { src ->
                    val isActive = config.activeSource.id == src.id
                    val inPlaylist = config.playlist.any { it.id == src.id }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(width = 68.dp, height = 102.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (isActive) 2.5.dp else 1.dp,
                                    color = if (isActive) CyanRefraction else Color(0x44FFFFFF),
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
                                    model = ImageRequest.Builder(context).data(Uri.parse(src.uriString)).build(),
                                    contentDescription = src.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Icon(
                                imageVector = if (inPlaylist) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = "Playlist ${src.title}",
                                tint = if (inPlaylist) MintCharge else Color.White.copy(alpha = 0.7f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(18.dp)
                                    .clickable { onTogglePlaylistSource(src) }
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = src.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isActive) CyanRefraction else TextSecondaryLight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(68.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Diproses 100% lokal di perangkat (offline-first). Saat memakai foto sendiri, semua efek dan transisi langsung diterapkan tanpa upload ke server.",
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiaryLight
            )
        }
    }
}

@Composable
private fun AtmoEffectGridTile(
    effect: AtmoEffect,
    selected: Boolean,
    labelOverride: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) CyanRefraction.copy(alpha = 0.25f) else Color(0x14FFFFFF))
            .border(
                1.dp,
                if (selected) CyanRefraction.copy(alpha = 0.55f) else Color(0x1CFFFFFF),
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp)
    ) {
        Text(
            text = labelOverride ?: effect.label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color(0xFFBAE6FD) else Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = TextSecondaryLight)
            Text(valueLabel, style = MaterialTheme.typography.labelMedium, color = CyanRefraction)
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
private fun Xos16SetupTab(
    checklist: XosSetupChecklist,
    onOpenDefaultHome: () -> Unit,
    onOpenAutoStart: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenRefreshRateSettings: () -> Unit,
    onToggleFlag: (Boolean?, Boolean?, Boolean?) -> Unit
) {
    // Hardware Calibration Card matching prototype
    LiquidGlassContainer(glassMode = GlassMaterialMode.TINTED, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Kalibrasi Hardware GT 50 Pro", style = MaterialTheme.typography.titleMedium, color = Color.White)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Layar", style = MaterialTheme.typography.labelMedium, color = TextSecondaryLight)
                Text("1208×2644 • 144Hz AMOLED", style = MaterialTheme.typography.labelMedium, color = CyanRefraction)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Control Center & Island", style = MaterialTheme.typography.labelMedium, color = TextSecondaryLight)
                Text("Bawaan XOS 16", style = MaterialTheme.typography.labelMedium, color = MintCharge)
            }
        }
    }

    val doneCount = listOf(
        checklist.isDefaultHome,
        checklist.autoStartConfirmed,
        checklist.batteryUnrestrictedConfirmed,
        checklist.refreshRate144Confirmed
    ).count { it }

    LiquidGlassContainer(glassMode = GlassMaterialMode.TINTED, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Checklist setup ringan di XOS 16 (tidak perlu izin overlay atau notification listener):",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondaryLight
            )

            XosChecklistRow(
                stepNumber = "1",
                title = "Set sebagai Default Home App (Launcher)",
                subtitle = if (checklist.isDefaultHome) "Terdeteksi aktif sebagai Launcher utama" else "Pilih GlassHome di Default Apps",
                checked = checklist.isDefaultHome,
                onCheckedChange = { onOpenDefaultHome() },
                onActionClick = onOpenDefaultHome
            )

            XosChecklistRow(
                stepNumber = "2",
                title = "Aktifkan Auto-Start di Phone Master XOS 16",
                subtitle = "Izinkan GlassHome berjalan otomatis saat boot",
                checked = checklist.autoStartConfirmed,
                onCheckedChange = { onToggleFlag(it, null, null) },
                onActionClick = onOpenAutoStart
            )

            XosChecklistRow(
                stepNumber = "3",
                title = "Set baterai ke Unrestricted agar tidak di-reload",
                subtitle = "Mencegah sistem XOS menutup launcher",
                checked = checklist.batteryUnrestrictedConfirmed,
                onCheckedChange = { onToggleFlag(null, it, null) },
                onActionClick = onOpenBatterySettings
            )

            XosChecklistRow(
                stepNumber = "4",
                title = "Kunci/aktifkan Refresh Rate 144Hz untuk launcher",
                subtitle = "Atur Layar > Refresh Rate ke 144Hz",
                checked = checklist.refreshRate144Confirmed,
                onCheckedChange = { onToggleFlag(null, null, it) },
                onActionClick = onOpenRefreshRateSettings
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CyanRefraction.copy(alpha = 0.12f))
                    .border(1.dp, CyanRefraction.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = "Progres kesiapan: $doneCount / 4 selesai.",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFE0F2FE)
                )
            }
        }
    }
}

@Composable
private fun XosChecklistRow(
    stepNumber: String,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onActionClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (checked) MintCharge.copy(alpha = 0.10f) else Color(0x14FFFFFF))
            .border(
                1.dp,
                if (checked) MintCharge.copy(alpha = 0.45f) else Color(0x20FFFFFF),
                RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = MintCharge,
                uncheckedColor = TextSecondaryLight,
                checkmarkColor = ObsidianBlack
            )
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "$stepNumber. $title",
                style = MaterialTheme.typography.bodyMedium.copy(
                    textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None
                ),
                fontWeight = FontWeight.SemiBold,
                color = if (checked) Color(0xFFA7F3D0) else Color.White
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondaryLight
            )
        }
        IconButton(onClick = onActionClick) {
            Icon(
                imageVector = Icons.Rounded.OpenInNew,
                contentDescription = "Buka Pengaturan $title",
                tint = CyanRefraction
            )
        }
    }
}
