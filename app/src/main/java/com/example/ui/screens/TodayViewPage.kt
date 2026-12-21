package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.LiquidGlassContainer
import com.example.engine.WidgetSquircleShape
import com.example.model.DeviceBatteryRing
import com.example.model.GlassMaterialMode
import com.example.model.ReminderItem
import com.example.model.TodayWidgetConfig
import com.example.ui.theme.AmberSun
import com.example.ui.theme.CyanRefraction
import com.example.ui.theme.MintCharge
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.TextSecondaryLight
import com.example.ui.theme.TextTertiaryLight
import com.example.ui.theme.VioletPrism
import kotlinx.coroutines.delay
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Composable
fun TodayViewPage(
    glassMode: GlassMaterialMode,
    widgetConfig: TodayWidgetConfig,
    ecosystemRings: List<DeviceBatteryRing>,
    reminders: List<ReminderItem>,
    weeklyScreenTimeHours: List<Pair<String, Float>>,
    onToggleReminder: (String) -> Unit,
    onAddReminder: (String) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onOpenWidgetLab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val anyVisible = widgetConfig.showBatteries ||
        widgetConfig.showReminders ||
        widgetConfig.showScreenTime ||
        widgetConfig.showWorldClock ||
        widgetConfig.showMemories

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .testTag("today_view_scroll"),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Prototype Header: uppercase TODAY VIEW + Scroll hint
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TODAY VIEW",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = Color.White.copy(alpha = 0.82f)
                )
                Text(
                    text = "Scroll vertikal khusus widget",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.56f)
                )
            }
        }

        if (!anyVisible) {
            item {
                LiquidGlassContainer(
                    glassMode = glassMode,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenWidgetLab)
                ) {
                    Text(
                        text = "Aktifkan widget iOS di tab Widget (Launcher Lab) →",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CyanRefraction,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        }

        // 1. Cincin Baterai Ekosistem (4 Ring matching prototype: HP, TWS, SW, CL)
        if (widgetConfig.showBatteries) {
            item {
                EcosystemBatteryRingsWidget(
                    glassMode = glassMode,
                    rings = ecosystemRings
                )
            }
        }

        // 2. Pengingat Interaktif
        if (widgetConfig.showReminders) {
            item {
                InteractiveRemindersWidget(
                    glassMode = glassMode,
                    reminders = reminders,
                    onToggleReminder = onToggleReminder,
                    onAddReminder = onAddReminder,
                    onDeleteReminder = onDeleteReminder
                )
            }
        }

        // 3. Durasi Layar (Grafik Batang Mingguan)
        if (widgetConfig.showScreenTime) {
            item {
                WeeklyScreenTimeWidget(
                    glassMode = glassMode,
                    weeklyData = weeklyScreenTimeHours
                )
            }
        }

        // 4. Jam Dunia (Jakarta, Tokyo, London)
        if (widgetConfig.showWorldClock) {
            item {
                WorldClockWidget(glassMode = glassMode)
            }
        }

        // 5. Kenangan / Foto Pilihan (Editorial Glass Card)
        if (widgetConfig.showMemories) {
            item {
                MemoriesPhotoWidget(glassMode = glassMode)
            }
        }
    }
}

@Composable
private fun EcosystemBatteryRingsWidget(
    glassMode: GlassMaterialMode,
    rings: List<DeviceBatteryRing>
) {
    LiquidGlassContainer(
        glassMode = glassMode,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "BATERAI EKOSISTEM",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = MintCharge
                )
                Text(
                    text = "iOS Batteries",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.56f)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                rings.forEach { ring ->
                    BatteryRingItem(ring = ring, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun BatteryRingItem(
    ring: DeviceBatteryRing,
    modifier: Modifier = Modifier
) {
    val ringColor = when (ring.id) {
        "phone" -> MintCharge
        "tws" -> CyanRefraction
        "watch" -> VioletPrism
        else -> AmberSun
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(54.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 4.5.dp.toPx()
                val arcSize = size.minDimension - strokeWidth
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                drawArc(
                    color = Color.White.copy(alpha = 0.14f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = Size(arcSize, arcSize),
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = (ring.percent / 100f) * 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = Size(arcSize, arcSize),
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
            Text(
                text = ring.code,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = "${ring.percent}%",
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            color = Color.White.copy(alpha = 0.9f)
        )
        Text(
            text = ring.label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.55f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun InteractiveRemindersWidget(
    glassMode: GlassMaterialMode,
    reminders: List<ReminderItem>,
    onToggleReminder: (String) -> Unit,
    onAddReminder: (String) -> Unit,
    onDeleteReminder: (String) -> Unit
) {
    var draftTitle by remember { mutableStateOf("") }

    LiquidGlassContainer(
        glassMode = glassMode,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PENGINGAT",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = CyanRefraction
                )
                val openCount = reminders.count { !it.isCompleted }
                Text(
                    text = "$openCount tersisa",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.82f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            if (reminders.isEmpty()) {
                Text(
                    text = "Belum ada pengingat. Tambahkan di bawah.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextTertiaryLight,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            } else {
                reminders.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onToggleReminder(item.id) }
                            .padding(start = 2.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (item.isCompleted) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.RadioButtonUnchecked
                            },
                            contentDescription = item.title,
                            tint = if (item.isCompleted) CyanRefraction else TextSecondaryLight,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = if (item.isCompleted) Color.White.copy(alpha = 0.48f) else Color.White.copy(alpha = 0.92f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { onDeleteReminder(item.id) },
                            modifier = Modifier.testTag("delete_reminder_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Hapus ${item.title}",
                                tint = TextTertiaryLight,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = draftTitle,
                    onValueChange = { draftTitle = it },
                    placeholder = {
                        Text(
                            "Tambah pengingat baru…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextTertiaryLight
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanRefraction.copy(alpha = 0.7f),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("today_reminder_input")
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (draftTitle.isNotBlank()) {
                            onAddReminder(draftTitle)
                            draftTitle = ""
                        }
                    },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(CyanRefraction.copy(alpha = 0.22f))
                        .testTag("today_reminder_add_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Tambah Pengingat",
                        tint = CyanRefraction,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WeeklyScreenTimeWidget(
    glassMode: GlassMaterialMode,
    weeklyData: List<Pair<String, Float>>
) {
    val maxHours = remember(weeklyData) {
        (weeklyData.maxOfOrNull { it.second } ?: 6f).coerceAtLeast(1f)
    }
    val barColors = remember {
        listOf(
            CyanRefraction,
            CyanRefraction,
            CyanRefraction,
            AmberSun,
            AmberSun,
            MintCharge,
            VioletPrism
        )
    }

    val summaryStats = remember(weeklyData) {
        val count = weeklyData.size.coerceAtLeast(1)
        val total = weeklyData.sumOf { it.second.toDouble() }.toFloat()
        val avg = total / count
        val avgHrs = avg.toInt()
        val avgMins = ((avg - avgHrs) * 60f).roundToInt().coerceIn(0, 59)
        val latest = weeklyData.lastOrNull()?.second ?: avg
        val deltaPct = if (avg > 0.05f) (((latest - avg) / avg) * 100f).roundToInt() else 0
        Triple("${avgHrs}j ${avgMins}m", total, deltaPct)
    }

    LiquidGlassContainer(
        glassMode = glassMode,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "DURASI LAYAR • RATA-RATA HARIAN",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = Color(0xFFA5B4FC)
                    )
                    Text(
                        text = summaryStats.first,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = Color.White
                    )
                }
                val deltaPct = summaryStats.third
                val deltaLabel = when {
                    deltaPct < 0 -> "↓ ${-deltaPct}% vs rata-rata"
                    deltaPct > 0 -> "↑ ${deltaPct}% vs rata-rata"
                    else -> "Stabil minggu ini"
                }
                Text(
                    text = "$deltaLabel • Total ${"%.1f".format(summaryStats.second)}j",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (deltaPct <= 0) MintCharge else AmberSun
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
            ) {
                val count = weeklyData.size.coerceAtLeast(1)
                val slotW = size.width / count
                val barW = slotW * 0.56f
                weeklyData.forEachIndexed { index, (_, hours) ->
                    val ratio = (hours / maxHours).coerceIn(0.14f, 1f)
                    val barH = size.height * ratio
                    val left = index * slotW + (slotW - barW) / 2f
                    val top = size.height - barH
                    val col = barColors.getOrElse(index) { CyanRefraction }
                    drawRoundRect(
                        color = col.copy(alpha = 0.9f),
                        topLeft = Offset(left, top),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                weeklyData.forEach { (day, _) ->
                    Text(
                        text = day,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.56f)
                    )
                }
            }
        }
    }
}

@Composable
private fun WorldClockWidget(glassMode: GlassMaterialMode) {
    var nowUtc by remember { mutableStateOf(ZonedDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            val current = ZonedDateTime.now()
            nowUtc = current
            val millisIntoMinute = current.second * 1000L + (current.nano / 1_000_000L)
            delay((60_000L - millisIntoMinute).coerceAtLeast(250L))
        }
    }

    val fmt = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val cities = remember(nowUtc) {
        val jktZone = ZoneId.of("Asia/Jakarta")
        val jktNow = nowUtc.withZoneSameInstant(jktZone)
        fun cityInfo(code: String, zoneId: String): Triple<String, String, String> {
            val targetNow = nowUtc.withZoneSameInstant(ZoneId.of(zoneId))
            val diffHours = (targetNow.offset.totalSeconds - jktNow.offset.totalSeconds) / 3600
            val offsetLabel = if (diffHours >= 0) "+${diffHours}j" else "${diffHours}j"
            return Triple(code, offsetLabel, targetNow.format(fmt))
        }
        listOf(
            cityInfo("JKT", "Asia/Jakarta"),
            cityInfo("TYO", "Asia/Tokyo"),
            cityInfo("LON", "Europe/London")
        )
    }

    LiquidGlassContainer(
        glassMode = glassMode,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "JAM DUNIA",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = AmberSun
                )
                Text(
                    text = "iOS World Clock",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.56f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                cities.forEach { (city, offset, time) ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0x4D000000))
                            .border(0.8.dp, Color(0x1CFFFFFF), RoundedCornerShape(16.dp))
                            .padding(vertical = 10.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = city,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.65f)
                            )
                            Text(
                                text = offset,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = AmberSun
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = time,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MemoriesPhotoWidget(glassMode: GlassMaterialMode) {
    LiquidGlassContainer(
        glassMode = glassMode,
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize().clip(WidgetSquircleShape)) {
            Image(
                painter = painterResource(id = R.drawable.img_memory_kyoto),
                contentDescription = "Kenangan Pilihan Kyoto",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.4f to Color(0x28050811),
                            1.0f to Color(0xB8050811)
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x660B1222))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoCamera,
                    contentDescription = "Kenangan",
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "KENANGAN PILIHAN",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(14.dp)
            ) {
                Text(
                    text = "Senja di Gion, Kyoto",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}
