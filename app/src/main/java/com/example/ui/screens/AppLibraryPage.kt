package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.AppIconSquircleShape
import com.example.engine.LiquidGlassContainer
import com.example.engine.SquircleAppIcon
import com.example.engine.WidgetSquircleShape
import com.example.model.AppCategory
import com.example.model.AppEntry
import com.example.model.GlassMaterialMode
import com.example.model.IconStyleMode
import com.example.ui.theme.CyanRefraction
import com.example.ui.theme.TextSecondaryLight
import com.example.ui.theme.TextTertiaryLight

@Composable
fun AppLibraryPage(
    installedApps: List<AppEntry>,
    glassMode: GlassMaterialMode,
    iconStyleMode: IconStyleMode,
    iconTintColor: Color,
    getAppIcon: (String, String) -> ImageBitmap?,
    onAppClick: (AppEntry) -> Unit,
    onCategoryExpandClick: (AppCategory, List<AppEntry>) -> Unit,
    onSearchBarClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAlphabeticalList by remember { mutableStateOf(false) }

    val grouped = remember(installedApps) {
        AppCategory.entries.mapNotNull { cat ->
            val list = installedApps.filter { it.category == cat }
            if (list.isEmpty()) null else cat to list
        }
    }
    val rows = remember(grouped) { grouped.chunked(2) }
    val alphabeticalSections = remember(installedApps) {
        installedApps
            .sortedBy { it.label.lowercase() }
            .groupBy { entry ->
                val ch = entry.label.trim().firstOrNull()?.uppercaseChar()
                if (ch != null && ch in 'A'..'Z') ch.toString() else "#"
            }
            .toList()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 14.dp)
            .testTag("app_library_page")
    ) {
        // Frosted Top Search Bar ("Perpustakaan Aplikasi") + A-Z Toggle — NO big title above it
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (glassMode == GlassMaterialMode.CLEAR) Color(0x28FFFFFF) else Color(0x660F172A)
                    )
                    .border(1.dp, Color(0x48FFFFFF), RoundedCornerShape(18.dp))
                    .clickable(onClick = onSearchBarClick)
                    .padding(horizontal = 16.dp)
                    .testTag("app_library_search_bar")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Perpustakaan Aplikasi",
                    tint = Color.White.copy(alpha = 0.78f),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Perpustakaan Aplikasi",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondaryLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (showAlphabeticalList) CyanRefraction.copy(alpha = 0.25f)
                        else if (glassMode == GlassMaterialMode.CLEAR) Color(0x28FFFFFF)
                        else Color(0x660F172A)
                    )
                    .border(
                        1.dp,
                        if (showAlphabeticalList) CyanRefraction.copy(alpha = 0.55f) else Color(0x48FFFFFF),
                        RoundedCornerShape(18.dp)
                    )
                    .clickable { showAlphabeticalList = !showAlphabeticalList }
                    .padding(horizontal = 12.dp)
                    .testTag("app_library_az_toggle")
            ) {
                Icon(
                    imageVector = if (showAlphabeticalList) Icons.Rounded.Apps else Icons.Rounded.SortByAlpha,
                    contentDescription = if (showAlphabeticalList) "Tampilan Kategori" else "Daftar A-Z",
                    tint = if (showAlphabeticalList) CyanRefraction else Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (showAlphabeticalList) "Grid" else "A–Z",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (showAlphabeticalList) Color(0xFFBAE6FD) else Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (showAlphabeticalList) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("app_library_az_list"),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                alphabeticalSections.forEach { (letter, appsInSection) ->
                    item(key = "header_$letter") {
                        Text(
                            text = letter,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = CyanRefraction,
                            modifier = Modifier.padding(start = 6.dp, top = 6.dp, bottom = 2.dp)
                        )
                    }
                    items(appsInSection, key = { "${it.packageName}/${it.activityName}" }) { app ->
                        LiquidGlassContainer(
                            glassMode = glassMode,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onAppClick(app) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SquircleAppIcon(
                                    iconBitmap = getAppIcon(app.packageName, app.activityName),
                                    label = app.label,
                                    iconStyleMode = iconStyleMode,
                                    tintColor = iconTintColor,
                                    glassMaterialMode = glassMode,
                                    size = 44.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = app.category.displayTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextTertiaryLight
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // App Library category folder grid with verticalScroll safety for shorter screens
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        for (idx in 0..1) {
                            val entry = pair.getOrNull(idx)
                            if (entry != null) {
                                AppLibraryCategoryCard(
                                    category = entry.first,
                                    apps = entry.second,
                                    glassMode = glassMode,
                                    iconStyleMode = iconStyleMode,
                                    iconTintColor = iconTintColor,
                                    getAppIcon = getAppIcon,
                                    onAppClick = onAppClick,
                                    onExpandClick = { onCategoryExpandClick(entry.first, entry.second) },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun AppLibraryCategoryCard(
    category: AppCategory,
    apps: List<AppEntry>,
    glassMode: GlassMaterialMode,
    iconStyleMode: IconStyleMode,
    iconTintColor: Color,
    getAppIcon: (String, String) -> ImageBitmap?,
    onAppClick: (AppEntry) -> Unit,
    onExpandClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val top3 = remember(apps) { apps.take(3) }
    val cluster = remember(apps) { apps.drop(3).take(4) }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LiquidGlassContainer(
            glassMode = glassMode,
            shape = WidgetSquircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LibrarySlotOrEmpty(
                        app = top3.getOrNull(0),
                        glassMode = glassMode,
                        iconStyleMode = iconStyleMode,
                        iconTintColor = iconTintColor,
                        getAppIcon = getAppIcon,
                        onAppClick = onAppClick,
                        modifier = Modifier.weight(1f)
                    )
                    LibrarySlotOrEmpty(
                        app = top3.getOrNull(1),
                        glassMode = glassMode,
                        iconStyleMode = iconStyleMode,
                        iconTintColor = iconTintColor,
                        getAppIcon = getAppIcon,
                        onAppClick = onAppClick,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LibrarySlotOrEmpty(
                        app = top3.getOrNull(2),
                        glassMode = glassMode,
                        iconStyleMode = iconStyleMode,
                        iconTintColor = iconTintColor,
                        getAppIcon = getAppIcon,
                        onAppClick = onAppClick,
                        modifier = Modifier.weight(1f)
                    )

                    // 4th mini-cluster rendered ONLY when category has >3 apps (no empty placeholder boxes)
                    if (cluster.isNotEmpty()) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(AppIconSquircleShape)
                                .clickable(onClick = onExpandClick),
                            contentAlignment = Alignment.Center
                        ) {
                            val clusterSize = (maxWidth * 0.90f).coerceIn(48.dp, 62.dp)
                            val subSize = (clusterSize - 4.dp) / 2f
                            Box(modifier = Modifier.size(clusterSize)) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    for (r in 0..1) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth()
                                        ) {
                                            for (c in 0..1) {
                                                val sub = cluster.getOrNull(r * 2 + c)
                                                if (sub != null) {
                                                    SquircleAppIcon(
                                                        iconBitmap = getAppIcon(sub.packageName, sub.activityName),
                                                        label = sub.label,
                                                        iconStyleMode = iconStyleMode,
                                                        tintColor = iconTintColor,
                                                        glassMaterialMode = glassMode,
                                                        size = subSize
                                                    )
                                                } else {
                                                    Spacer(modifier = Modifier.size(subSize))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = category.displayTitle,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = Color.White.copy(alpha = 0.90f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onExpandClick)
                .padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun LibrarySlotOrEmpty(
    app: AppEntry?,
    glassMode: GlassMaterialMode,
    iconStyleMode: IconStyleMode,
    iconTintColor: Color,
    getAppIcon: (String, String) -> ImageBitmap?,
    onAppClick: (AppEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    if (app != null) {
        BoxWithConstraints(
            modifier = modifier
                .aspectRatio(1f)
                .clip(AppIconSquircleShape)
                .clickable { onAppClick(app) },
            contentAlignment = Alignment.Center
        ) {
            val slotIconSize = (maxWidth * 0.90f).coerceIn(48.dp, 62.dp)
            SquircleAppIcon(
                iconBitmap = getAppIcon(app.packageName, app.activityName),
                label = app.label,
                iconStyleMode = iconStyleMode,
                tintColor = iconTintColor,
                glassMaterialMode = glassMode,
                size = slotIconSize
            )
        }
    } else {
        Spacer(modifier = modifier)
    }
}
