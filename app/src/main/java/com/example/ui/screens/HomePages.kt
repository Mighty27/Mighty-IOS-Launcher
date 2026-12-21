package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.engine.AppIconSquircleShape
import com.example.engine.LiquidGlassContainer
import com.example.engine.SquircleAppIcon
import com.example.engine.WidgetSquircleShape
import com.example.model.AppEntry
import com.example.model.AppFolder
import com.example.model.DeviceTelemetry
import com.example.model.GlassMaterialMode
import com.example.model.IconStyleMode
import com.example.ui.theme.AmberSun
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanRefraction
import com.example.ui.theme.MintCharge
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.TextSecondaryLight
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private sealed interface HomeGridItem {
    data class FolderItem(val folder: AppFolder) : HomeGridItem
    data class AppItem(val app: AppEntry) : HomeGridItem
}

@Composable
fun Home1Page(
    apps: List<AppEntry>,
    allInstalledApps: List<AppEntry>,
    folders: List<AppFolder>,
    telemetry: DeviceTelemetry,
    glassMode: GlassMaterialMode,
    iconStyleMode: IconStyleMode,
    iconTintColor: Color,
    isEditMode: Boolean,
    unlockRevealTrigger: Int,
    getAppIcon: (String, String) -> ImageBitmap?,
    onAppClick: (AppEntry) -> Unit,
    onFolderClick: (AppFolder) -> Unit,
    onLongPressIcon: () -> Unit,
    onTapEmptySpace: () -> Unit,
    onLongPressEmptySpace: () -> Unit,
    onPullDownSpotlight: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gridItems = remember(apps, folders) {
        val pageFolders = folders.filter { it.pageIndex == 1 }.map { HomeGridItem.FolderItem(it) }
        val loose = apps.map { HomeGridItem.AppItem(it) }
        (pageFolders + loose).take(16) // 4x4 grid locked on 1 screen
    }

    // Smart Stack glides down from top on unlock (~380ms)
    val widgetOffsetY = remember { Animatable(0f) }
    val widgetAlpha = remember { Animatable(1f) }
    LaunchedEffect(unlockRevealTrigger) {
        if (unlockRevealTrigger > 0) {
            widgetOffsetY.snapTo(-48f)
            widgetAlpha.snapTo(0.2f)
            widgetOffsetY.animateTo(
                0f,
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
            )
            widgetAlpha.animateTo(1f, animationSpec = tween(durationMillis = 280))
        }
    }

    LockedHomePageContainer(
        isEditMode = isEditMode,
        onTapEmptySpace = onTapEmptySpace,
        onLongPressEmptySpace = onLongPressEmptySpace,
        onPullDownSpotlight = onPullDownSpotlight,
        modifier = modifier.testTag("home_1_page")
    ) {
        // Smart Stack strictly locked to 128.dp + clipToBounds() so icons below NEVER jump
        SmartStackWidget(
            glassMode = glassMode,
            telemetry = telemetry,
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp)
                .clipToBounds()
                .graphicsLayer {
                    translationY = widgetOffsetY.value
                    alpha = widgetAlpha.value
                }
                .testTag("smart_stack_widget")
        )

        Spacer(modifier = Modifier.height(14.dp))

        LockedFourByFourGrid(
            items = gridItems,
            allInstalledApps = allInstalledApps,
            glassMode = glassMode,
            iconStyleMode = iconStyleMode,
            iconTintColor = iconTintColor,
            isEditMode = isEditMode,
            unlockRevealTrigger = unlockRevealTrigger,
            getAppIcon = getAppIcon,
            onAppClick = onAppClick,
            onFolderClick = onFolderClick,
            onLongPressIcon = onLongPressIcon
        )
    }
}

@Composable
fun Home2Page(
    apps: List<AppEntry>,
    allInstalledApps: List<AppEntry>,
    telemetry: DeviceTelemetry,
    glassMode: GlassMaterialMode,
    iconStyleMode: IconStyleMode,
    iconTintColor: Color,
    isEditMode: Boolean,
    unlockRevealTrigger: Int,
    getAppIcon: (String, String) -> ImageBitmap?,
    onAppClick: (AppEntry) -> Unit,
    onLongPressIcon: () -> Unit,
    onTapEmptySpace: () -> Unit,
    onLongPressEmptySpace: () -> Unit,
    onPullDownSpotlight: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gridItems = remember(apps) {
        apps.take(16).map { HomeGridItem.AppItem(it) } // 4x4 grid locked on 1 screen
    }

    LockedHomePageContainer(
        isEditMode = isEditMode,
        onTapEmptySpace = onTapEmptySpace,
        onLongPressEmptySpace = onLongPressEmptySpace,
        onPullDownSpotlight = onPullDownSpotlight,
        modifier = modifier.testTag("home_2_page")
    ) {
        Gt50CompactTelemetryWidget(
            glassMode = glassMode,
            telemetry = telemetry,
            onBadgeClick = onOpenSettings,
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp)
                .clipToBounds()
        )

        Spacer(modifier = Modifier.height(14.dp))

        LockedFourByFourGrid(
            items = gridItems,
            allInstalledApps = allInstalledApps,
            glassMode = glassMode,
            iconStyleMode = iconStyleMode,
            iconTintColor = iconTintColor,
            isEditMode = isEditMode,
            unlockRevealTrigger = unlockRevealTrigger,
            getAppIcon = getAppIcon,
            onAppClick = onAppClick,
            onFolderClick = {},
            onLongPressIcon = onLongPressIcon
        )
    }
}

@Composable
private fun LockedHomePageContainer(
    isEditMode: Boolean,
    onTapEmptySpace: () -> Unit,
    onLongPressEmptySpace: () -> Unit,
    onPullDownSpotlight: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 176.dp)
            .pointerInput(isEditMode) {
                detectTapGestures(
                    onTap = { if (isEditMode) onTapEmptySpace() },
                    onLongPress = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongPressEmptySpace()
                    }
                )
            }
            .pointerInput(Unit) {
                var accumulatedPull = 0f
                detectVerticalDragGestures(
                    onDragStart = { accumulatedPull = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        if (dragAmount > 0f) {
                            accumulatedPull += dragAmount
                            if (accumulatedPull > 72f) {
                                accumulatedPull = -1000f
                                onPullDownSpotlight()
                            }
                        }
                    }
                )
            }
    ) {
        content()
    }
}

@Composable
private fun SmartStackWidget(
    glassMode: GlassMaterialMode,
    telemetry: DeviceTelemetry,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val stackPagerState = rememberPagerState(pageCount = { 4 })
    val stackFling = PagerDefaults.flingBehavior(
        state = stackPagerState,
        snapAnimationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    )

    LiquidGlassContainer(
        glassMode = glassMode,
        shape = WidgetSquircleShape,
        modifier = modifier.clickable {
            scope.launch {
                val next = (stackPagerState.currentPage + 1) % 4
                stackPagerState.animateScrollToPage(
                    next,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            VerticalPager(
                state = stackPagerState,
                flingBehavior = stackFling,
                beyondViewportPageCount = 1,
                modifier = Modifier.fillMaxSize()
            ) { cardIndex ->
                when (cardIndex) {
                    0 -> SmartStackWeatherCard()
                    1 -> SmartStackGtBatteryCard(telemetry)
                    2 -> SmartStackCalendarCard()
                    else -> SmartStackScreenTimeCard()
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                repeat(4) { idx ->
                    val active = stackPagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .size(width = 5.dp, height = if (active) 12.dp else 5.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) Color.White else Color.White.copy(alpha = 0.35f)
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun SmartStackWeatherCard() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "JAKARTA SELATAN • CUACA",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            color = CyanRefraction
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = "29°",
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Light,
                fontSize = 38.sp,
                lineHeight = 38.sp,
                color = Color.White
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Cerah Berawan",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.82f),
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "T: 32° • R: 24° • Geser atas/bawah",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.65f)
        )
    }
}

@Composable
private fun SmartStackGtBatteryCard(telemetry: DeviceTelemetry) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 18.dp, end = 28.dp, top = 14.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "GT 50 PRO • BATERAI",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            color = MintCharge
        )
        Spacer(modifier = Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = "${telemetry.batteryPercent}%",
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Light,
                fontSize = 32.sp,
                lineHeight = 32.sp,
                color = Color.White
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Siap ${telemetry.refreshRateHz}Hz",
                style = MaterialTheme.typography.labelMedium,
                color = MintCharge,
                modifier = Modifier.padding(bottom = 3.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.16f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((telemetry.batteryPercent / 100f).coerceIn(0.05f, 1f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(MintCharge)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "${telemetry.batteryCapacityMah}mAh • ${telemetry.chargingWattageLabel}",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.65f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SmartStackCalendarCard() {
    val today = remember { LocalDate.now() }
    val dayMonthHeader = remember(today) {
        val day = today.format(DateTimeFormatter.ofPattern("EEEE", Locale.forLanguageTag("id-ID")))
        val month = today.format(DateTimeFormatter.ofPattern("MMMM", Locale.forLanguageTag("id-ID")))
        "${day.uppercase()} • ${month.uppercase()}"
    }
    val dayNumber = remember(today) { today.dayOfMonth.toString() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = dayMonthHeader,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            color = CoralAlert
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = dayNumber,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Light,
                fontSize = 38.sp,
                lineHeight = 38.sp,
                color = Color.White
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "2 Agenda Hari Ini",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "• Launcher GlassHome GT 50 Pro siap",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.75f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SmartStackScreenTimeCard() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "DURASI LAYAR • iOS STYLE",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            color = Color(0xFFA5B4FC)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = "4j 18m",
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Light,
                fontSize = 32.sp,
                lineHeight = 32.sp,
                color = Color.White
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "↓ 12% vs kemarin",
                style = MaterialTheme.typography.labelSmall,
                color = MintCharge,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Game 1j 50m • Sosial 1j 25m",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.70f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun Gt50CompactTelemetryWidget(
    glassMode: GlassMaterialMode,
    telemetry: DeviceTelemetry,
    onBadgeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Sibling background layer inside LiquidGlassContainer ensures zero blurry/double Text
    LiquidGlassContainer(
        glassMode = glassMode,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "INFINIX GT 50 PRO",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = CyanRefraction
                    )
                    Text(
                        text = "Status Sistem & Baterai",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(AmberSun.copy(alpha = 0.25f))
                        .border(1.dp, AmberSun.copy(alpha = 0.45f), CircleShape)
                        .clickable(onClick = onBadgeClick)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .testTag("home2_lab_badge")
                ) {
                    Text(
                        text = "${telemetry.refreshRateHz}Hz • Lab",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFDBA74)
                    )
                }
            }

            val usedRam = (telemetry.totalRamGb - telemetry.availableRamGb).coerceAtLeast(1.2f)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TelemetrySubTile(
                    label = "Baterai",
                    value = "${telemetry.batteryPercent}%",
                    sub = "${telemetry.batteryCapacityMah}mAh",
                    valueColor = MintCharge,
                    modifier = Modifier.weight(1f)
                )
                TelemetrySubTile(
                    label = "RAM",
                    value = "${"%.1f".format(usedRam)} GB",
                    sub = "/ ${telemetry.totalRamGb.toInt()}GB",
                    valueColor = CyanRefraction,
                    modifier = Modifier.weight(1f)
                )
                TelemetrySubTile(
                    label = "Cooling",
                    value = "144Hz",
                    sub = "HydroFlow",
                    valueColor = AmberSun,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun TelemetrySubTile(
    label: String,
    value: String,
    sub: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x1CFFFFFF))
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.70f)
        )
        Text(
            text = value,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = valueColor
        )
        Text(
            text = sub,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.52f),
            maxLines = 1
        )
    }
}

@Composable
private fun LockedFourByFourGrid(
    items: List<HomeGridItem>,
    allInstalledApps: List<AppEntry>,
    glassMode: GlassMaterialMode,
    iconStyleMode: IconStyleMode,
    iconTintColor: Color,
    isEditMode: Boolean,
    unlockRevealTrigger: Int,
    getAppIcon: (String, String) -> ImageBitmap?,
    onAppClick: (AppEntry) -> Unit,
    onFolderClick: (AppFolder) -> Unit,
    onLongPressIcon: () -> Unit
) {
    val rows = remember(items) { items.chunked(4) }
    val infiniteJiggle = rememberInfiniteTransition(label = "jiggleTransition")
    val jiggleAngle by infiniteJiggle.animateFloat(
        initialValue = -1.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 130, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "jiggleAngle"
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        rows.forEachIndexed { rowIdx, rowItems ->
            // Staggered cascade entrance per row (~30ms/row) on unlock
            val rowScale = remember { Animatable(1f) }
            val rowAlpha = remember { Animatable(1f) }
            val rowOffsetY = remember { Animatable(0f) }

            LaunchedEffect(unlockRevealTrigger) {
                if (unlockRevealTrigger > 0) {
                    rowScale.snapTo(0.84f)
                    rowAlpha.snapTo(0f)
                    rowOffsetY.snapTo(26f)
                    delay(rowIdx * 30L)
                    rowScale.animateTo(1f, tween(300, easing = FastOutSlowInEasing))
                    rowAlpha.animateTo(1f, tween(260))
                    rowOffsetY.animateTo(0f, tween(300, easing = FastOutSlowInEasing))
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = rowScale.value
                        scaleY = rowScale.value
                        alpha = rowAlpha.value
                        translationY = rowOffsetY.value
                    },
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                for (col in 0 until 4) {
                    val item = rowItems.getOrNull(col)
                    if (item != null) {
                        val phaseOffset = if ((col % 2) == 0) 1f else -1f
                        val tileModifier = Modifier
                            .weight(1f)
                            .graphicsLayer {
                                rotationZ = if (isEditMode) jiggleAngle * phaseOffset else 0f
                            }

                        when (item) {
                            is HomeGridItem.FolderItem -> {
                                FolderGridTile(
                                    folder = item.folder,
                                    allApps = allInstalledApps,
                                    glassMode = glassMode,
                                    iconStyleMode = iconStyleMode,
                                    iconTintColor = iconTintColor,
                                    getAppIcon = getAppIcon,
                                    onClick = { onFolderClick(item.folder) },
                                    onLongPress = onLongPressIcon,
                                    modifier = tileModifier
                                )
                            }
                            is HomeGridItem.AppItem -> {
                                AppGridTile(
                                    app = item.app,
                                    glassMode = glassMode,
                                    iconStyleMode = iconStyleMode,
                                    iconTintColor = iconTintColor,
                                    iconBitmap = getAppIcon(item.app.packageName, item.app.activityName),
                                    isEditMode = isEditMode,
                                    onClick = { onAppClick(item.app) },
                                    onLongPress = onLongPressIcon,
                                    modifier = tileModifier
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppGridTile(
    app: AppEntry,
    glassMode: GlassMaterialMode,
    iconStyleMode: IconStyleMode,
    iconTintColor: Color,
    iconBitmap: ImageBitmap?,
    isEditMode: Boolean = false,
    iconSize: Dp = 60.dp,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongPress()
                }
            )
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.TopStart) {
            SquircleAppIcon(
                iconBitmap = iconBitmap,
                label = app.label,
                iconStyleMode = iconStyleMode,
                tintColor = iconTintColor,
                glassMaterialMode = glassMode,
                size = iconSize
            )
            if (isEditMode) {
                Box(
                    modifier = Modifier
                        .offset(x = (-4).dp, y = (-4).dp)
                        .size(20.dp)
                        .zIndex(10f)
                        .clip(CircleShape)
                        .background(Color(0xFFE2E8F0))
                        .border(1.dp, Color(0x330F172A), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Mode Edit ${app.label}",
                        tint = Color(0xFF0F172A),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = app.label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderGridTile(
    folder: AppFolder,
    allApps: List<AppEntry>,
    glassMode: GlassMaterialMode,
    iconStyleMode: IconStyleMode,
    iconTintColor: Color,
    getAppIcon: (String, String) -> ImageBitmap?,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val previewApps = remember(folder.packageNames, allApps) {
        folder.packageNames.mapNotNull { pkg -> allApps.firstOrNull { it.packageName == pkg } }.take(4)
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongPress()
                }
            )
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(AppIconSquircleShape)
                .background(
                    if (glassMode == GlassMaterialMode.CLEAR) Color(0x36FFFFFF) else Color(0x52121A2E)
                )
                .border(1.dp, Color(0x55FFFFFF), AppIconSquircleShape)
                .padding(5.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                for (r in 0..1) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) {
                        for (c in 0..1) {
                            val app = previewApps.getOrNull(r * 2 + c)
                            if (app != null) {
                                SquircleAppIcon(
                                    iconBitmap = getAppIcon(app.packageName, app.activityName),
                                    label = app.label,
                                    iconStyleMode = iconStyleMode,
                                    tintColor = iconTintColor,
                                    glassMaterialMode = glassMode,
                                    size = 22.dp
                                )
                            } else {
                                Spacer(modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = folder.title,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
