package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.AppIconSquircleShape
import com.example.engine.LiquidGlassContainer
import com.example.engine.SquircleAppIcon
import com.example.model.AppEntry
import com.example.model.DockRole
import com.example.model.DockSlot
import com.example.model.GlassMaterialMode
import com.example.model.IconStyleMode
import com.example.ui.theme.CyanRefraction
import com.example.ui.theme.MintCharge

@Composable
fun LiquidGlassDock(
    dockSlots: List<DockSlot>,
    installedApps: List<AppEntry>,
    currentPage: Int,
    pageCount: Int,
    glassMode: GlassMaterialMode,
    iconStyleMode: IconStyleMode,
    iconTintColor: Color,
    getAppIcon: (String, String) -> ImageBitmap?,
    onDockSlotClick: (DockSlot) -> Unit,
    onSearchPillClick: () -> Unit,
    onPageDotClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    // Strictly stacked vertically per spec:
    // 1. Top: "Cari" pill -> 2. Middle (10.dp): 4 page dots -> 3. Bottom (10.dp): Liquid Glass Dock
    Column(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Top: Liquid Glass pill button "Cari"
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .height(34.dp)
                .clip(CircleShape)
                .background(
                    if (glassMode == GlassMaterialMode.CLEAR) Color(0x3AFFFFFF) else Color(0x7010182B)
                )
                .border(1.dp, Color(0x52FFFFFF), CircleShape)
                .clickable(onClick = onSearchPillClick)
                .padding(horizontal = 16.dp)
                .testTag("spotlight_pill_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = stringResource(R.string.search_pill_label),
                tint = Color.White,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.search_pill_label),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 2. Middle: 4 page indicator dots (active 16.dp white, inactive 6.dp white/40)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(CircleShape)
                .background(Color(0x2E0B1222))
                .border(0.8.dp, Color(0x33FFFFFF), CircleShape)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            repeat(pageCount) { index ->
                val isSelected = currentPage == index
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onPageDotClick(index) }
                        .padding(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = if (isSelected) 16.dp else 6.dp, height = 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) Color.White else Color.White.copy(alpha = 0.40f)
                            )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 3. Bottom: Liquid Glass Dock with 4 rounded-square icons
        LiquidGlassContainer(
            glassMode = glassMode,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("liquid_glass_dock")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                dockSlots.forEach { slot ->
                    val matchedApp = remember(slot.packageName, installedApps) {
                        slot.packageName?.let { pkg -> installedApps.firstOrNull { it.packageName == pkg } }
                    }
                    val bitmap = matchedApp?.let { getAppIcon(it.packageName, it.activityName) }

                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(AppIconSquircleShape)
                            .clickable { onDockSlotClick(slot) }
                            .testTag("dock_slot_${slot.role.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (bitmap != null) {
                            SquircleAppIcon(
                                iconBitmap = bitmap,
                                label = slot.role.fallbackLabel,
                                iconStyleMode = iconStyleMode,
                                tintColor = iconTintColor,
                                glassMaterialMode = glassMode,
                                size = 60.dp
                            )
                        } else {
                            DockFallbackSquircle(
                                role = slot.role,
                                iconStyleMode = iconStyleMode,
                                tintColor = iconTintColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DockFallbackSquircle(
    role: DockRole,
    iconStyleMode: IconStyleMode,
    tintColor: Color
) {
    val (icon, baseColor) = when (role) {
        DockRole.PHONE -> Icons.Rounded.Phone to MintCharge
        DockRole.BROWSER -> Icons.Rounded.Public to CyanRefraction
        DockRole.MESSAGES -> Icons.Rounded.ChatBubble to Color(0xFF4ADE80)
        DockRole.CAMERA -> Icons.Rounded.CameraAlt to Color(0xFF94A3B8)
    }

    val effectiveTint = if (iconStyleMode == IconStyleMode.TINTED) tintColor else Color.White
    val bgBrush = when (iconStyleMode) {
        IconStyleMode.LIGHT -> Brush.linearGradient(listOf(Color.White, Color(0xFFE2E8F0)))
        IconStyleMode.DARK -> Brush.linearGradient(listOf(Color(0xFF1E293B), Color(0xFF0F172A)))
        IconStyleMode.CLEAR -> Brush.linearGradient(listOf(Color(0x44FFFFFF), Color(0x18FFFFFF)))
        IconStyleMode.TINTED -> Brush.linearGradient(listOf(tintColor.copy(alpha = 0.25f), Color(0xDD0B1120)))
    }

    Box(
        modifier = Modifier
            .size(60.dp)
            .clip(AppIconSquircleShape)
            .background(bgBrush)
            .border(1.dp, Color(0x55FFFFFF), AppIconSquircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = role.fallbackLabel,
            tint = if (iconStyleMode == IconStyleMode.LIGHT) baseColor else effectiveTint,
            modifier = Modifier.size(30.dp)
        )
    }
}
