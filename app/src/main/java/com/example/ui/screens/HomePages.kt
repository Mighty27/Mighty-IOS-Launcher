package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.model.AppInstallState
import com.example.model.DeviceTelemetry
import com.example.model.GlassMaterialMode
import com.example.model.HomePageItem
import com.example.model.IconStyleMode
import com.example.model.PendingAppInstall
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CyanRefraction
import com.example.ui.theme.MintCharge
import com.example.ui.theme.OutfitFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun Home1Page(
    items: List<HomePageItem>,
    allInstalledApps: List<AppEntry>,
    telemetry: DeviceTelemetry,
    weeklyScreenTimeHours: List<Pair<String, Float>>,
    glassMode: GlassMaterialMode,
    iconStyleMode: IconStyleMode,
    iconTintColor: Color,
    iconScale: Float,
    isEditMode: Boolean,
    unlockRevealTrigger: Int,
    getAppIcon: (String, String) -> ImageBitmap?,
    onAppClick: (AppEntry) -> Unit,
    onFolderClick: (AppFolder) -> Unit,
    onRemoveAppFromHome: (AppEntry) -> Unit,
    onRemoveFolder: (AppFolder) -> Unit,
    onLongPressIcon: () -> Unit,
    onTapEmptySpace: () -> Unit,
    onLongPressEmptySpace: () -> Unit,
    onPullDownSpotlight: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Smart Stack slides down from top on unlock (~360ms)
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
        // Smart Stack strictly locked to 128.dp + clipToBounds() (equivalent to top 2 rows / 8 slots)
        SmartStackWidget(
            glassMode = glassMode,
            telemetry = telemetry,
            weeklyScreenTimeHours = weeklyScreenTimeHours,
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

        // Remaining 16 slots (4x4 grid) below Smart Stack, locked 1 screen
        LockedIosAppGrid(
            items = items.take(16),
            rowCount = 4,
            allInstalledApps = allInstalledApps,
            glassMode = glassMode,
            iconStyleMode = iconStyleMode,
            iconTintColor = iconTintColor,
            iconScale = iconScale,
            isEditMode = isEditMode,
            unlockRevealTrigger = unlockRevealTrigger,
            getAppIcon = getAppIcon,
            onAppClick = onAppClick,
            onFolderClick = onFolderClick,
            onRemoveAppFromHome = onRemoveAppFromHome,
            onRemoveFolder = onRemoveFolder,
            onLongPressIcon = onLongPressIcon,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )
    }
}

@Composable
fun HomeExtraGridPage(
    pageNumber: Int,
    items: List<HomePageItem>,
    allInstalledApps: List<AppEntry>,
    glassMode: GlassMaterialMode,
    iconStyleMode: IconStyleMode,
    iconTintColor: Color,
    iconScale: Float,
    isEditMode: Boolean,
    unlockRevealTrigger: Int,
    getAppIcon: (String, String) -> ImageBitmap?,
    onAppClick: (AppEntry) -> Unit,
    onFolderClick: (AppFolder) -> Unit,
    onRemoveAppFromHome: (AppEntry) -> Unit,
    onRemoveFolder: (AppFolder) -> Unit,
    onLongPressIcon: () -> Unit,
    onTapEmptySpace: () -> Unit,
    onLongPressEmptySpace: () -> Unit,
    onPullDownSpotlight: () -> Unit,
    modifier: Modifier = Modifier
) {
    LockedHomePageContainer(
        isEditMode = isEditMode,
        onTapEmptySpace = onTapEmptySpace,
        onLongPressEmptySpace = onLongPressEmptySpace,
        onPullDownSpotlight = onPullDownSpotlight,
        modifier = modifier.testTag("home_${pageNumber}_page")
    ) {
        // Full 4x6 grid (24 slots) without widgets consuming rows
        LockedIosAppGrid(
            items = items.take(24),
            rowCount = 6,
            allInstalledApps = allInstalledApps,
            glassMode = glassMode,
            iconStyleMode = iconStyleMode,
            iconTintColor = iconTintColor,
            iconScale = iconScale,
            isEditMode = isEditMode,
            unlockRevealTrigger = unlockRevealTrigger,
            getAppIcon = getAppIcon,
            onAppClick = onAppClick,
            onFolderClick = onFolderClick,
            onRemoveAppFromHome = onRemoveAppFromHome,
            onRemoveFolder = onRemoveFolder,
            onLongPressIcon = onLongPressIcon,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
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
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 136.dp)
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
            },
        content = content
    )
}

@Composable
private fun SmartStackWidget(
    glassMode: GlassMaterialMode,
    telemetry: DeviceTelemetry,
    weeklyScreenTimeHours: List<Pair<String, Float>>,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val stackPagerState = rememberPagerState(pageCount = { 4 })
    val stackFling = androidx.compose.foundation.pager.PagerDefaults.flingBehavior(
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
                    else -> SmartStackScreenTimeCard(weeklyScreenTimeHours)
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
            text = "CUACA LOKAL • RINGKASAN",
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
private fun SmartStackScreenTimeCard(weeklyScreenTimeHours: List<Pair<String, Float>>) {
    val avgHours = remember(weeklyScreenTimeHours) {
        val sum = weeklyScreenTimeHours.sumOf { it.second.toDouble() }.toFloat()
        sum / weeklyScreenTimeHours.size.coerceAtLeast(1)
    }
    val hrs = avgHours.toInt()
    val mins = ((avgHours - hrs) * 60f).toInt().coerceIn(0, 59)
    val totalHrs = remember(weeklyScreenTimeHours) {
        weeklyScreenTimeHours.sumOf { it.second.toDouble() }.toFloat()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "DURASI LAYAR • ESTIMASI MINGGUAN",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            color = Color(0xFFA5B4FC)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = "${hrs}j ${mins}m",
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Light,
                fontSize = 32.sp,
                lineHeight = 32.sp,
                color = Color.White
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "rata-rata / hari",
                style = MaterialTheme.typography.labelSmall,
                color = MintCharge,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Total 7 hari: ${"%.1f".format(totalHrs)} jam • Ketuk kartu untuk ganti",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.70f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LockedIosAppGrid(
    items: List<HomePageItem>,
    rowCount: Int,
    allInstalledApps: List<AppEntry>,
    glassMode: GlassMaterialMode,
    iconStyleMode: IconStyleMode,
    iconTintColor: Color,
    iconScale: Float,
    isEditMode: Boolean,
    unlockRevealTrigger: Int,
    getAppIcon: (String, String) -> ImageBitmap?,
    onAppClick: (AppEntry) -> Unit,
    onFolderClick: (AppFolder) -> Unit,
    onRemoveAppFromHome: (AppEntry) -> Unit,
    onRemoveFolder: (AppFolder) -> Unit,
    onLongPressIcon: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rows = remember(items, rowCount) { items.chunked(4).take(rowCount) }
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

    BoxWithConstraints(modifier = modifier) {
        val horizontalSpacing = 12.dp
        val colWidth = ((maxWidth - horizontalSpacing * 3) / 4f).coerceAtLeast(52.dp)
        val verticalSpacing = if (rowCount >= 6) 8.dp else 12.dp
        val rowHeight = ((maxHeight - verticalSpacing * (rowCount - 1).coerceAtLeast(1)) / rowCount.coerceAtLeast(1))
            .coerceAtLeast(70.dp)

        // Clamp scaled icon cleanly so 4x6 grid never collides or clips 1-line labels
        val maxIconByWidth = (colWidth - 8.dp).coerceAtLeast(44.dp)
        val maxIconByHeight = (rowHeight - 24.dp).coerceAtLeast(44.dp)
        val clampedCap = minOf(maxIconByWidth, maxIconByHeight)
        val safeIconSize = (60.dp * iconScale.coerceIn(0.80f, 1.20f)).coerceIn(44.dp, clampedCap)

        Column(
            verticalArrangement = Arrangement.spacedBy(verticalSpacing),
            modifier = Modifier.fillMaxSize()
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
                        .height(rowHeight)
                        .graphicsLayer {
                            scaleX = rowScale.value
                            scaleY = rowScale.value
                            alpha = rowAlpha.value
                            translationY = rowOffsetY.value
                        },
                    horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
                    verticalAlignment = Alignment.Top
                ) {
                    for (col in 0 until 4) {
                        val item = rowItems.getOrNull(col)
                        if (item != null) {
                            val phaseOffset = if ((col % 2) == 0) 1f else -1f
                            val tileModifier = Modifier
                                .weight(1f)
                                .graphicsLayer {
                                    rotationZ = if (isEditMode && item !is HomePageItem.InstallingItem) {
                                        jiggleAngle * phaseOffset
                                    } else {
                                        0f
                                    }
                                }

                            when (item) {
                                is HomePageItem.FolderItem -> {
                                    FolderGridTile(
                                        folder = item.folder,
                                        allApps = allInstalledApps,
                                        glassMode = glassMode,
                                        iconStyleMode = iconStyleMode,
                                        iconTintColor = iconTintColor,
                                        iconSize = safeIconSize,
                                        isEditMode = isEditMode,
                                        getAppIcon = getAppIcon,
                                        onClick = { onFolderClick(item.folder) },
                                        onLongPress = onLongPressIcon,
                                        onRemoveClick = { onRemoveFolder(item.folder) },
                                        modifier = tileModifier
                                    )
                                }
                                is HomePageItem.AppItem -> {
                                    AppGridTile(
                                        app = item.app,
                                        glassMode = glassMode,
                                        iconStyleMode = iconStyleMode,
                                        iconTintColor = iconTintColor,
                                        iconBitmap = getAppIcon(item.app.packageName, item.app.activityName),
                                        isEditMode = isEditMode,
                                        iconSize = safeIconSize,
                                        onClick = { onAppClick(item.app) },
                                        onLongPress = onLongPressIcon,
                                        onRemoveClick = { onRemoveAppFromHome(item.app) },
                                        modifier = tileModifier
                                    )
                                }
                                is HomePageItem.InstallingItem -> {
                                    InstallingAppPlaceholderTile(
                                        pending = item.pending,
                                        iconSize = safeIconSize,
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
}

@Composable
fun InstallingAppPlaceholderTile(
    pending: PendingAppInstall,
    iconSize: Dp = 60.dp,
    modifier: Modifier = Modifier
) {
    val waitingSpin = rememberInfiniteTransition(label = "waitingInstallSpin")
    val spinAngle by waitingSpin.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "waitingAngle"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = pending.progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "installPieProgress"
    )

    val statusText = when (pending.state) {
        AppInstallState.WAITING -> "Menunggu..."
        AppInstallState.DOWNLOADING -> "Mengunduh..."
        AppInstallState.INSTALLING -> "Memasang..."
    }

    Column(
        modifier = modifier
            .padding(vertical = 2.dp)
            .testTag("installing_tile_${pending.sessionId}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(iconSize)
                .clip(AppIconSquircleShape)
                .background(Color(0xB8091020))
                .border(1.dp, Color(0x3DFFFFFF), AppIconSquircleShape),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(iconSize * 0.56f)) {
                val diameter = size.minDimension
                val ringStroke = 1.6.dp.toPx()

                // Outer App Store style ring
                drawCircle(
                    color = Color.White.copy(alpha = 0.28f),
                    radius = (diameter - ringStroke) / 2f,
                    style = Stroke(width = ringStroke)
                )

                if (pending.state == AppInstallState.WAITING || pending.progress <= 0.01f) {
                    val arcInset = ringStroke * 1.4f
                    drawArc(
                        color = Color.White.copy(alpha = 0.85f),
                        startAngle = spinAngle,
                        sweepAngle = 95f,
                        useCenter = false,
                        topLeft = Offset(arcInset, arcInset),
                        size = Size(diameter - arcInset * 2f, diameter - arcInset * 2f),
                        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                    )
                } else {
                    val pieInset = ringStroke * 2.1f
                    val pieDia = (diameter - pieInset * 2f).coerceAtLeast(4f)
                    drawArc(
                        color = Color.White.copy(alpha = 0.88f),
                        startAngle = -90f,
                        sweepAngle = (animatedProgress * 360f).coerceIn(4f, 360f),
                        useCenter = true,
                        topLeft = Offset(pieInset, pieInset),
                        size = Size(pieDia, pieDia)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = statusText,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.90f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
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
    onRemoveClick: () -> Unit = {},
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
                        .offset(x = (-6).dp, y = (-6).dp)
                        .size(24.dp)
                        .zIndex(10f)
                        .clip(CircleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onRemoveClick()
                        }
                        .testTag("remove_home_app_${app.packageName}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE2E8F0))
                            .border(1.dp, Color(0x330F172A), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Sembunyikan ${app.label} dari Home",
                            tint = Color(0xFF0F172A),
                            modifier = Modifier.size(14.dp)
                        )
                    }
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
    iconSize: Dp,
    isEditMode: Boolean,
    getAppIcon: (String, String) -> ImageBitmap?,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    onRemoveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val previewApps = remember(folder.packageNames, allApps) {
        folder.packageNames.mapNotNull { pkg -> allApps.firstOrNull { it.packageName == pkg } }.take(4)
    }
    val miniIconSize = (iconSize * 0.36f).coerceAtLeast(16.dp)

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
            Box(
                modifier = Modifier
                    .size(iconSize)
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
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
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
                                        size = miniIconSize
                                    )
                                } else {
                                    Spacer(modifier = Modifier.size(miniIconSize))
                                }
                            }
                        }
                    }
                }
            }
            if (isEditMode) {
                Box(
                    modifier = Modifier
                        .offset(x = (-6).dp, y = (-6).dp)
                        .size(24.dp)
                        .zIndex(10f)
                        .clip(CircleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onRemoveClick()
                        }
                        .testTag("remove_home_folder_${folder.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE2E8F0))
                            .border(1.dp, Color(0x330F172A), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Bubarkan folder ${folder.title}",
                            tint = Color(0xFF0F172A),
                            modifier = Modifier.size(14.dp)
                        )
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
