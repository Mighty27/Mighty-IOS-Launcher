package com.example.engine

import android.graphics.RenderEffect
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.model.AtmoEffect
import com.example.model.AtmoWallpaperConfig
import com.example.model.LockClockStyle
import com.example.model.WallpaperBehaviorMode
import com.example.model.WallpaperSource
import com.example.ui.theme.CyanRefraction
import com.example.ui.theme.OutfitFontFamily
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun AtmoWallpaperBackground(
    config: AtmoWallpaperConfig,
    isLocked: Boolean,
    unlockRevealTrigger: Int,
    modifier: Modifier = Modifier
) {
    val durationMs = config.transitionDurationMs.coerceIn(150, 1000)

    // 3 Apply Modes: Always, Normal (Blur at Lock -> Sharp at Home), Reverse (Sharp at Lock -> Blur at Home)
    val targetIntensity = when (config.behaviorMode) {
        WallpaperBehaviorMode.ALWAYS -> 1f
        WallpaperBehaviorMode.NORMAL -> if (isLocked) 1f else 0f
        WallpaperBehaviorMode.REVERSE -> if (isLocked) 0f else 1f
    }

    val effectIntensity by animateFloatAsState(
        targetValue = targetIntensity,
        animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
        label = "atmoEffectIntensity"
    )

    // Lock <-> Unlock Wallpaper zoom-ease: 1.12f (Lock) -> 1.0f (Home)
    val targetScale = if (isLocked) 1.12f else 1.0f
    val wallpaperScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
        label = "atmoWallpaperScale"
    )

    // Subtle radial light flash fade-out (420ms) on unlock completion matching prototype
    val unlockFlashAlpha = remember { Animatable(0f) }
    LaunchedEffect(unlockRevealTrigger) {
        if (unlockRevealTrigger > 0) {
            unlockFlashAlpha.snapTo(0.24f)
            unlockFlashAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
        }
    }

    val effectiveBlurDp = remember(config.effect, config.blurDp, effectIntensity) {
        val clampedBlur = config.blurDp.coerceIn(0f, 32f)
        val base = when (config.effect) {
            AtmoEffect.ORIGINAL -> 0f
            AtmoEffect.FROSTED_BLUR -> clampedBlur
            AtmoEffect.ATMOSPHERE -> clampedBlur
            AtmoEffect.REEDED_GLASS -> clampedBlur.coerceAtMost(24f)
            AtmoEffect.HALFTONE_PRINT -> (clampedBlur * 0.4f).coerceAtMost(16f)
            AtmoEffect.COLOR_FILL_BW -> (clampedBlur * 0.35f).coerceAtMost(16f)
            AtmoEffect.VHS_TAPE -> 0f
        }
        base * effectIntensity
    }

    // Android 10-11 (API 29-30) lack RenderEffect.createBlurEffect; provide smooth scrim + saturation fallback
    val legacyBlurFallback = remember(effectiveBlurDp) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && effectiveBlurDp > 0.4f) {
            (effectiveBlurDp / 32f).coerceIn(0f, 1f)
        } else {
            0f
        }
    }

    val colorFilter = remember(config.effect, effectIntensity, legacyBlurFallback) {
        when {
            effectIntensity < 0.05f -> null
            config.effect == AtmoEffect.COLOR_FILL_BW -> ColorFilter.colorMatrix(
                ColorMatrix().apply {
                    setToSaturation(1f - effectIntensity)
                    val contrast = 1f + 0.18f * effectIntensity
                    val translate = (-0.5f * contrast + 0.5f) * 255f
                    timesAssign(
                        ColorMatrix(
                            floatArrayOf(
                                contrast, 0f, 0f, 0f, translate,
                                0f, contrast, 0f, 0f, translate,
                                0f, 0f, contrast, 0f, translate,
                                0f, 0f, 0f, 1f, 0f
                            )
                        )
                    )
                }
            )
            config.effect == AtmoEffect.ATMOSPHERE -> ColorFilter.colorMatrix(
                ColorMatrix().apply {
                    setToSaturation((1f + 0.28f * effectIntensity) - 0.16f * legacyBlurFallback)
                }
            )
            config.effect == AtmoEffect.VHS_TAPE -> ColorFilter.colorMatrix(
                ColorMatrix().apply { setToSaturation(1f + 0.15f * effectIntensity) }
            )
            legacyBlurFallback > 0.01f -> ColorFilter.colorMatrix(
                ColorMatrix().apply { setToSaturation(1f - 0.20f * legacyBlurFallback) }
            )
            else -> null
        }
    }

    Box(modifier = modifier.fillMaxSize().background(Color(0xFF020617))) {
        Crossfade(
            targetState = config.activeSource,
            animationSpec = tween(durationMillis = durationMs.coerceIn(150, 800)),
            label = "wallpaperCrossfade"
        ) { source ->
            val blurModifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && effectiveBlurDp > 0.4f) {
                        val px = effectiveBlurDp.dp.toPx().coerceIn(1f, 96f)
                        renderEffect = RenderEffect.createBlurEffect(px, px, Shader.TileMode.CLAMP)
                            .asComposeRenderEffect()
                    }
                    scaleX = wallpaperScale
                    scaleY = wallpaperScale
                }

            when (source) {
                is WallpaperSource.Preset -> {
                    Image(
                        painter = painterResource(id = source.drawableRes),
                        contentDescription = source.title,
                        contentScale = ContentScale.Crop,
                        colorFilter = colorFilter,
                        modifier = blurModifier
                    )
                }
                is WallpaperSource.GradientPreset -> {
                    AuroraMeshWallpaperCanvas(
                        colorFilter = colorFilter,
                        modifier = blurModifier
                    )
                }
                is WallpaperSource.LocalUri -> {
                    val context = LocalContext.current
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(Uri.parse(source.uriString))
                            .crossfade(true)
                            .build(),
                        contentDescription = source.title,
                        contentScale = ContentScale.Crop,
                        colorFilter = colorFilter,
                        modifier = blurModifier
                    )
                }
            }
        }

        // Procedural Effect Overlay + Grain + Dim + Legacy Blur Scrim + Unlock Flash (100% Offline)
        AtmoProceduralOverlay(
            effect = config.effect,
            intensity = effectIntensity,
            dimness = config.dimness * effectIntensity,
            grainAmount = config.grainAmount * effectIntensity,
            legacyBlurScrim = legacyBlurFallback,
            flashAlpha = unlockFlashAlpha.value
        )
    }
}

@Composable
fun AuroraMeshWallpaperCanvas(
    modifier: Modifier = Modifier,
    colorFilter: ColorFilter? = null
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (colorFilter != null) {
            val paint = Paint().apply { this.colorFilter = colorFilter }
            drawContext.canvas.saveLayer(Rect(0f, 0f, w, h), paint)
        }
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF020617), Color(0xFF0F172A), Color(0xFF06141F)),
                start = Offset.Zero,
                end = Offset(w, h)
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xD938BDF8), Color.Transparent),
                center = Offset(w * 0.18f, h * 0.18f),
                radius = maxOf(w, h) * 0.55f
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xCCA855F7), Color.Transparent),
                center = Offset(w * 0.82f, h * 0.28f),
                radius = maxOf(w, h) * 0.58f
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xA610B981), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.82f),
                radius = maxOf(w, h) * 0.62f
            )
        )
        if (colorFilter != null) {
            drawContext.canvas.restore()
        }
    }
}

@Composable
private fun AtmoProceduralOverlay(
    effect: AtmoEffect,
    intensity: Float,
    dimness: Float,
    grainAmount: Float,
    legacyBlurScrim: Float,
    flashAlpha: Float
) {
    val stippleCoords = remember {
        List(280) { idx ->
            val x = ((idx * 73 + 19) % 257) / 257f
            val y = ((idx * 137 + 41) % 263) / 263f
            val alpha = if (idx % 2 == 0) 1f else 0.55f
            Triple(x, y, alpha)
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Subtle readability vignette matching prototype
        drawRect(
            brush = Brush.verticalGradient(
                0.0f to Color(0x47000000),
                0.25f to Color(0x05000000),
                0.72f to Color(0x0F000000),
                1.0f to Color(0x57000000)
            )
        )

        if (intensity > 0.01f) {
            when (effect) {
                AtmoEffect.ORIGINAL -> Unit

                AtmoEffect.ATMOSPHERE -> {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.12f * intensity),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.30f, h * 0.25f),
                            radius = maxOf(w, h) * 0.6f
                        )
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF38BDF8).copy(alpha = 0.14f * intensity),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.75f, h * 0.70f),
                            radius = maxOf(w, h) * 0.65f
                        )
                    )
                }

                AtmoEffect.REEDED_GLASS -> {
                    val slatWidth = 11.dp.toPx().coerceAtLeast(16f)
                    var left = 0f
                    while (left < w) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                0.0f to Color.White.copy(alpha = 0.14f * intensity),
                                0.36f to Color(0x05FFFFFF),
                                0.72f to Color.Black.copy(alpha = 0.18f * intensity),
                                1.0f to Color.White.copy(alpha = 0.04f * intensity),
                                startX = left,
                                endX = left + slatWidth
                            ),
                            topLeft = Offset(left, 0f),
                            size = Size(slatWidth, h)
                        )
                        left += slatWidth
                    }
                }

                AtmoEffect.FROSTED_BLUR -> {
                    drawRect(color = Color.White.copy(alpha = 0.08f * intensity))
                }

                AtmoEffect.HALFTONE_PRINT -> {
                    val spacing = 6.dp.toPx().coerceAtLeast(12f)
                    val cols = (w / spacing).toInt()
                    val rows = (h / spacing).toInt()
                    val dotColor = Color.White.copy(alpha = 0.22f * intensity)
                    val radius = 1.2.dp.toPx()
                    for (r in 0..rows) {
                        val cy = r * spacing
                        for (c in 0..cols) {
                            drawCircle(
                                color = dotColor,
                                radius = radius,
                                center = Offset(c * spacing, cy)
                            )
                        }
                    }
                }

                AtmoEffect.COLOR_FILL_BW -> {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.08f * intensity),
                                Color.Black.copy(alpha = 0.26f * intensity)
                            )
                        )
                    )
                }

                AtmoEffect.VHS_TAPE -> {
                    // Left red + right cyan chromatic fringe
                    drawRect(
                        brush = Brush.horizontalGradient(
                            0.0f to Color(0xFFFF0050).copy(alpha = 0.18f * intensity),
                            0.04f to Color.Transparent,
                            0.96f to Color.Transparent,
                            1.0f to Color(0xFF00DCFF).copy(alpha = 0.18f * intensity)
                        )
                    )
                    // 3px retro scanlines
                    val pitch = 3.dp.toPx().coerceAtLeast(5f)
                    var y = 0f
                    val lineColor = Color.Black.copy(alpha = 0.24f * intensity)
                    while (y < h) {
                        drawLine(
                            color = lineColor,
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.dp.toPx()
                        )
                        y += pitch
                    }
                }
            }
        }

        if (legacyBlurScrim > 0.01f) {
            drawRect(color = Color(0xFF0F172A).copy(alpha = 0.26f * legacyBlurScrim))
            drawRect(color = Color.White.copy(alpha = 0.10f * legacyBlurScrim))
        }

        if (dimness > 0.005f) {
            drawRect(color = Color(0xFF020617).copy(alpha = dimness.coerceIn(0f, 0.85f)))
        }

        if (grainAmount > 0.01f) {
            val baseAlpha = (grainAmount * 0.26f).coerceIn(0f, 0.3f)
            for ((nx, ny, mult) in stippleCoords) {
                drawCircle(
                    color = Color.White.copy(alpha = baseAlpha * mult),
                    radius = 1.6f,
                    center = Offset(nx * w, ny * h)
                )
            }
        }

        // Subtle radial light flash fade-out (420ms) on unlock completion
        if (flashAlpha > 0.005f) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = flashAlpha),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.42f),
                    radius = maxOf(w, h) * 0.72f
                )
            )
        }
    }
}

@Composable
fun AtmoLockScreenOverlay(
    clockStyle: LockClockStyle,
    effect: AtmoEffect,
    behaviorMode: WallpaperBehaviorMode,
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier
) {
    var currentZoned by remember { mutableStateOf(ZonedDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            val now = ZonedDateTime.now()
            currentZoned = now
            val millisIntoMin = now.second * 1000L + (now.nano / 1_000_000L)
            delay((60_000L - millisIntoMin).coerceAtLeast(250L))
        }
    }

    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.forLanguageTag("id-ID")) }
    val nowTime = currentZoned.format(timeFormatter)
    val nowDate = currentZoned.format(dateFormatter).replaceFirstChar { it.uppercase() }

    val badgeText = when (behaviorMode) {
        WallpaperBehaviorMode.ALWAYS -> "Atmo Always • ${effect.label}"
        WallpaperBehaviorMode.NORMAL -> "Atmo Normal • ${effect.label} di Lock"
        WallpaperBehaviorMode.REVERSE -> "Atmo Reverse • Tajam di Lock"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(90f)
            .windowInsetsPadding(WindowInsets.statusBars)
            .navigationBarsPadding()
            .pointerInput(Unit) {
                var dragUp = 0f
                detectVerticalDragGestures(
                    onDragStart = { dragUp = 0f },
                    onVerticalDrag = { _, delta ->
                        if (delta < 0f) {
                            dragUp += -delta
                            if (dragUp > 60f) {
                                dragUp = -1000f
                                onUnlock()
                            }
                        }
                    }
                )
            }
            .padding(horizontal = 24.dp, vertical = 32.dp)
    ) {
        Column(
            modifier = Modifier.align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(34.dp))
            Text(
                text = nowDate,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.85f)
            )
            Spacer(modifier = Modifier.height(4.dp))
            AtmoStyledClockText(
                clockStyle = clockStyle,
                timeString = nowTime,
                fontSize = 76.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0x28FFFFFF))
                    .border(0.8.dp, Color(0x40FFFFFF), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.92f)
                )
            }
        }

        Column(
            modifier = Modifier.align(Alignment.BottomCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0x2EFFFFFF))
                    .border(1.dp, Color(0x52FFFFFF), CircleShape)
                    .clickable(onClick = onUnlock)
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LockOpen,
                    contentDescription = "Unlock ke Home",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Unlock ke Home (Uji Transisi)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .width(124.dp)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.80f))
            )
        }
    }
}

@Composable
fun AtmoLockClockPreview(
    clockStyle: LockClockStyle,
    timeString: String,
    dateString: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0x260F172A))
            .border(1.dp, Color(0x38FFFFFF), RoundedCornerShape(24.dp))
            .padding(horizontal = 28.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = dateString,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.85f)
        )
        Spacer(modifier = Modifier.height(2.dp))
        AtmoStyledClockText(
            clockStyle = clockStyle,
            timeString = timeString,
            fontSize = 54.sp
        )
    }
}

@Composable
internal fun AtmoStyledClockText(
    clockStyle: LockClockStyle,
    timeString: String,
    fontSize: TextUnit
) {
    when (clockStyle) {
        LockClockStyle.GLASS -> {
            Box(contentAlignment = Alignment.Center) {
                // Hollow glass stroke matching prototype -webkit-text-stroke: 2px rgba(255,255,255,0.78)
                Text(
                    text = timeString,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = fontSize,
                    color = Color.White.copy(alpha = 0.10f)
                )
                Text(
                    text = timeString,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = fontSize,
                    style = TextStyle(
                        color = Color.White.copy(alpha = 0.82f),
                        drawStyle = Stroke(width = 4.5f)
                    )
                )
            }
        }
        LockClockStyle.TRANSLUCENT -> {
            Text(
                text = timeString,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize,
                style = TextStyle(
                    color = Color.White.copy(alpha = 0.48f),
                    shadow = Shadow(
                        color = Color(0x55000000),
                        offset = Offset(0f, 8f),
                        blurRadius = 24f
                    )
                )
            )
        }
        LockClockStyle.ADAPTIVE -> {
            Text(
                text = timeString,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize,
                letterSpacing = (-2).sp,
                style = TextStyle(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.96f),
                            CyanRefraction.copy(alpha = 0.78f)
                        )
                    )
                )
            )
        }
    }
}
