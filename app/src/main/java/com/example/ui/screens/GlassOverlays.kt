package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.engine.LiquidGlassContainer
import com.example.engine.WidgetSquircleShape
import com.example.model.AppEntry
import com.example.model.GlassMaterialMode
import com.example.model.IconStyleMode
import com.example.ui.theme.ObsidianBlack

@Composable
fun EditModeTopBar(
    onOpenSettings: () -> Unit,
    onDoneClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDoneClick)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(100f)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Sesuaikan (Icon Engine, Liquid Glass, Atmo Wallpaper, XOS 16)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .height(48.dp)
                .clip(CircleShape)
                .background(Color(0xD8111827))
                .border(1.dp, Color(0x88FFFFFF), CircleShape)
                .clickable(onClick = onOpenSettings)
                .padding(horizontal = 16.dp)
                .testTag("edit_customize_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = "Sesuaikan Launcher",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Sesuaikan",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }

        // Right: Selesai (High-contrast white pill with dark text at top zIndex)
        Button(
            onClick = onDoneClick,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White,
                contentColor = ObsidianBlack
            ),
            modifier = Modifier
                .height(48.dp)
                .zIndex(101f)
                .testTag("edit_done_button")
        ) {
            Text(
                text = stringResource(R.string.done_label),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun GlassFolderModal(
    title: String,
    apps: List<AppEntry>,
    glassMode: GlassMaterialMode,
    iconStyleMode: IconStyleMode,
    iconTintColor: Color,
    getAppIcon: (String, String) -> ImageBitmap?,
    onAppClick: (AppEntry) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(40f)
            .background(Color(0x99040711))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(16.dp))
            LiquidGlassContainer(
                glassMode = glassMode,
                shape = WidgetSquircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("glass_folder_modal")
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val rows = apps.take(12).chunked(3)
                    rows.forEach { rowApps ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            for (c in 0 until 3) {
                                val app = rowApps.getOrNull(c)
                                if (app != null) {
                                    AppGridTile(
                                        app = app,
                                        glassMode = glassMode,
                                        iconStyleMode = iconStyleMode,
                                        iconTintColor = iconTintColor,
                                        iconBitmap = getAppIcon(app.packageName, app.activityName),
                                        onClick = {
                                            onDismiss()
                                            onAppClick(app)
                                        },
                                        onLongPress = {},
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
