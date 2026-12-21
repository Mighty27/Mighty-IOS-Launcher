package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.example.R
import com.example.engine.LiquidGlassContainer
import com.example.engine.SquircleAppIcon
import com.example.model.AppEntry
import com.example.model.GlassMaterialMode
import com.example.model.IconStyleMode
import com.example.model.SpotlightContact
import com.example.model.SpotlightFile
import com.example.model.SpotlightFileType
import com.example.ui.theme.CyanRefraction
import com.example.ui.theme.MintCharge
import com.example.ui.theme.TextSecondaryLight
import com.example.ui.theme.TextTertiaryLight
import com.example.ui.theme.VioletPrism

@Composable
fun SpotlightSearchOverlay(
    query: String,
    apps: List<AppEntry>,
    contacts: List<SpotlightContact>,
    files: List<SpotlightFile>,
    hasContactsPermission: Boolean,
    hasMediaPermission: Boolean,
    glassMode: GlassMaterialMode,
    iconStyleMode: IconStyleMode,
    iconTintColor: Color,
    getAppIcon: (String, String) -> ImageBitmap?,
    onQueryChange: (String) -> Unit,
    onAppClick: (AppEntry) -> Unit,
    onContactClick: (SpotlightContact) -> Unit,
    onFileClick: (SpotlightFile) -> Unit,
    onPermissionsUpdated: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val inputFocusRequester = remember { FocusRequester() }
    var inputActivated by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val dismissThresholdPx = remember(density) { with(density) { 80.dp.toPx() } }
    val dragOffsetY = remember { Animatable(0f) }
    val listState = rememberLazyListState()
    var hasDismissed by remember { mutableStateOf(false) }

    val triggerDismiss = remember(onDismiss, focusManager, keyboardController) {
        {
            if (!hasDismissed) {
                hasDismissed = true
                focusManager.clearFocus(force = true)
                keyboardController?.hide()
                onDismiss()
            }
        }
    }

    // CRITICAL: Never auto-focus the search field and never auto-open keyboard when Spotlight opens.
    LaunchedEffect(Unit) {
        hasDismissed = false
        dragOffsetY.snapTo(0f)
        inputActivated = false
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    val swipeUpNestedScroll = remember(listState, dismissThresholdPx, triggerDismiss) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && dragOffsetY.value < 0f && available.y > 0f) {
                    val nextY = (dragOffsetY.value + available.y).coerceAtMost(0f)
                    val consumedY = nextY - dragOffsetY.value
                    scope.launch { dragOffsetY.snapTo(nextY) }
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && available.y < 0f) {
                    val nextY = (dragOffsetY.value + available.y).coerceAtMost(0f)
                    scope.launch { dragOffsetY.snapTo(nextY) }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                val shouldDismiss = dragOffsetY.value <= -dismissThresholdPx ||
                    (dragOffsetY.value < -16f && available.y <= -400f) ||
                    (!listState.canScrollForward && available.y <= -650f)
                if (shouldDismiss) {
                    triggerDismiss()
                    return available
                } else if (dragOffsetY.value < 0f) {
                    dragOffsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    val swipeUpGestureModifier = Modifier.pointerInput(dismissThresholdPx, triggerDismiss) {
        var lastDragDelta = 0f
        detectVerticalDragGestures(
            onDragStart = { lastDragDelta = 0f },
            onVerticalDrag = { _, dragAmount ->
                lastDragDelta = dragAmount
                if (dragAmount < 0f || dragOffsetY.value < 0f) {
                    val nextY = (dragOffsetY.value + dragAmount).coerceAtMost(0f)
                    scope.launch { dragOffsetY.snapTo(nextY) }
                }
            },
            onDragEnd = {
                scope.launch {
                    val shouldDismiss = dragOffsetY.value <= -dismissThresholdPx ||
                        (dragOffsetY.value < -20f && lastDragDelta < -14f)
                    if (shouldDismiss) {
                        triggerDismiss()
                    } else if (dragOffsetY.value < 0f) {
                        dragOffsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                    }
                }
            },
            onDragCancel = {
                scope.launch {
                    if (dragOffsetY.value < 0f) {
                        dragOffsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                    }
                }
            }
        )
    }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onPermissionsUpdated() }

    val mediaPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onPermissionsUpdated() }

    val dismissProgressAlpha = (1f + dragOffsetY.value / (dismissThresholdPx * 3.2f)).coerceIn(0.25f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF040812).copy(alpha = 0.72f * dismissProgressAlpha))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = triggerDismiss
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .navigationBarsPadding()
            .imePadding()
            .testTag("spotlight_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = dragOffsetY.value
                    alpha = dismissProgressAlpha
                }
                .nestedScroll(swipeUpNestedScroll)
                .then(swipeUpGestureModifier)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {} // absorb clicks inside overlay content
                )
        ) {
            // Search Bar (does NOT auto-focus; keyboard appears ONLY when user taps input)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(Color(0x36FFFFFF))
                        .border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(26.dp))
                        .clickable {
                            inputActivated = true
                            inputFocusRequester.requestFocus()
                            keyboardController?.show()
                        }
                        .padding(horizontal = 16.dp)
                        .testTag("spotlight_input_bar")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.search_pill_label),
                        tint = CyanRefraction,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                text = stringResource(R.string.spotlight_placeholder),
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextSecondaryLight,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (inputActivated) {
                            BasicTextField(
                                value = query,
                                onValueChange = onQueryChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
                                cursorBrush = SolidColor(CyanRefraction),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(inputFocusRequester)
                                    .testTag("spotlight_text_field")
                            )
                        }
                    }
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { onQueryChange("") },
                            modifier = Modifier.testTag("spotlight_clear_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Bersihkan pencarian",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("spotlight_cancel_btn")
                ) {
                    Text(
                        text = "Batal",
                        style = MaterialTheme.typography.titleMedium,
                        color = CyanRefraction
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Grouped 3-section results: Aplikasi, Kontak, File
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Aplikasi
                item {
                    SpotlightSectionHeader(
                        title = if (query.isBlank()) "Saran Aplikasi" else "Aplikasi",
                        count = apps.size
                    )
                }
                if (apps.isNotEmpty()) {
                    item {
                        LiquidGlassContainer(
                            glassMode = glassMode,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                val rows = apps.take(8).chunked(4)
                                rows.forEachIndexed { rIdx, rowApps ->
                                    if (rIdx > 0) Spacer(modifier = Modifier.height(12.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        for (col in 0 until 4) {
                                            val app = rowApps.getOrNull(col)
                                            if (app != null) {
                                                AppGridTile(
                                                    app = app,
                                                    glassMode = glassMode,
                                                    iconStyleMode = iconStyleMode,
                                                    iconTintColor = iconTintColor,
                                                    iconBitmap = getAppIcon(app.packageName, app.activityName),
                                                    iconSize = 56.dp,
                                                    onClick = { onAppClick(app) },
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
                } else {
                    item {
                        SpotlightEmptyHint("Tidak ada aplikasi cocok dengan \"$query\"")
                    }
                }

                // 2. Kontak
                item {
                    SpotlightSectionHeader(title = "Kontak", count = contacts.size)
                }
                if (!hasContactsPermission) {
                    item {
                        PermissionRequestCard(
                            title = "Akses Kontak Belum Aktif",
                            subtitle = "Ketuk untuk mencari nama & nomor langsung di Spotlight.",
                            buttonText = "Izinkan Kontak",
                            onClick = {
                                contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                            }
                        )
                    }
                } else if (query.isBlank()) {
                    item { SpotlightEmptyHint("Ketik nama kontak di kolom pencarian.") }
                } else if (contacts.isEmpty()) {
                    item { SpotlightEmptyHint("Tidak ada kontak ditemukan.") }
                } else {
                    items(contacts, key = { it.id }) { contact ->
                        LiquidGlassContainer(
                            glassMode = glassMode,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onContactClick(contact) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(MintCharge.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = contact.name,
                                        tint = MintCharge,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = contact.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = contact.phoneNumber,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondaryLight
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Call,
                                    contentDescription = "Telepon ${contact.name}",
                                    tint = MintCharge,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // 3. File (Gambar, PDF, Dokumen via MediaStore)
                item {
                    SpotlightSectionHeader(title = "File", count = files.size)
                }
                if (!hasMediaPermission) {
                    item {
                        PermissionRequestCard(
                            title = "Akses Media & File Belum Aktif",
                            subtitle = "Ketuk untuk mencari gambar, PDF, dan dokumen lokal.",
                            buttonText = "Izinkan Media",
                            onClick = {
                                val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    Manifest.permission.READ_MEDIA_IMAGES
                                } else {
                                    Manifest.permission.READ_EXTERNAL_STORAGE
                                }
                                mediaPermissionLauncher.launch(perm)
                            }
                        )
                    }
                } else if (query.isBlank()) {
                    item { SpotlightEmptyHint("Ketik nama gambar, PDF, atau dokumen.") }
                } else if (files.isEmpty()) {
                    item { SpotlightEmptyHint("Tidak ada file ditemukan.") }
                } else {
                    items(files, key = { it.id }) { file ->
                        val (icon, tint) = when (file.fileType) {
                            SpotlightFileType.IMAGE -> Icons.Rounded.Image to CyanRefraction
                            SpotlightFileType.PDF -> Icons.Rounded.PictureAsPdf to Color(0xFFFB7185)
                            SpotlightFileType.DOCUMENT -> Icons.Rounded.Description to VioletPrism
                        }
                        LiquidGlassContainer(
                            glassMode = glassMode,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onFileClick(file) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = file.fileType.label,
                                    tint = tint,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = file.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${file.fileType.label} • ${formatBytes(file.sizeBytes)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondaryLight
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom swipe-up grabber zone so users can always swipe bottom-to-top to dismiss
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("spotlight_swipe_up_handle"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 42.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.36f))
                )
            }
        }
    }
}

@Composable
private fun SpotlightSectionHeader(title: String, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
        )
        if (count > 0) {
            Text(
                text = "$count hasil",
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiaryLight
            )
        }
    }
}

@Composable
private fun SpotlightEmptyHint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = TextTertiaryLight,
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

@Composable
private fun PermissionRequestCard(
    title: String,
    subtitle: String,
    buttonText: String,
    onClick: () -> Unit
) {
    LiquidGlassContainer(
        glassMode = GlassMaterialMode.TINTED,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondaryLight)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(CyanRefraction.copy(alpha = 0.22f))
                    .border(1.dp, CyanRefraction.copy(alpha = 0.65f), CircleShape)
                    .clickable(onClick = onClick)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = buttonText,
                    style = MaterialTheme.typography.labelMedium,
                    color = CyanRefraction,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "Lokal"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return "${kb.toInt()} KB"
    return "${"%.1f".format(kb / 1024.0)} MB"
}
