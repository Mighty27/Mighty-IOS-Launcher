package com.example.engine

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.GlassMaterialMode
import com.example.model.IconStyleMode
import com.example.ui.theme.GlassBorderHighlight
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassDarkTint
import com.example.ui.theme.GlassWhiteClear
import com.example.ui.theme.GlassWhiteTinted

/**
 * Crisp rounded-square geometry matching iOS 26 icon & widget outlines (22.5% corner radius).
 */
val AppIconSquircleShape: Shape = RoundedCornerShape(
    object : CornerSize {
        override fun toPx(shapeSize: Size, density: Density): Float =
            shapeSize.minDimension * 0.225f
    }
)
val WidgetSquircleShape: Shape = RoundedCornerShape(24.dp)

/**
 * Lightweight GPU RenderEffect blur (12-18dp range recommended for 144Hz LTPS AMOLED).
 */
fun Modifier.lightweightGlassBlur(blurDp: Dp): Modifier = this.graphicsLayer {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurDp > 0.dp) {
        val px = blurDp.toPx().coerceIn(1f, 48f)
        renderEffect = RenderEffect.createBlurEffect(px, px, Shader.TileMode.CLAMP)
            .asComposeRenderEffect()
    }
}

@Composable
fun LiquidGlassContainer(
    glassMode: GlassMaterialMode,
    modifier: Modifier = Modifier,
    shape: Shape = WidgetSquircleShape,
    accentTint: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val backgroundBrush = remember(glassMode, accentTint) {
        when (glassMode) {
            GlassMaterialMode.CLEAR -> Brush.linearGradient(
                colors = listOf(
                    accentTint?.copy(alpha = 0.22f) ?: GlassWhiteClear,
                    Color(0x1CFFFFFF),
                    Color(0x120A1020)
                )
            )
            GlassMaterialMode.TINTED -> Brush.linearGradient(
                colors = listOf(
                    accentTint?.copy(alpha = 0.28f) ?: GlassWhiteTinted,
                    GlassDarkTint,
                    Color(0xC2090E1C)
                )
            )
        }
    }

    val borderBrush = remember(glassMode) {
        Brush.linearGradient(
            colors = listOf(
                if (glassMode == GlassMaterialMode.CLEAR) GlassBorderHighlight else Color(0x4AFFFFFF),
                GlassBorderSubtle,
                Color(0x14FFFFFF)
            )
        )
    }

    Box(
        modifier = modifier
            .clip(shape)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
    ) {
        // Sibling background layer: never wraps foreground Text with blur/shadow effects
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(backgroundBrush)
        )
        Box(
            content = content
        )
    }
}

@Composable
fun SquircleAppIcon(
    iconBitmap: ImageBitmap?,
    label: String,
    iconStyleMode: IconStyleMode,
    tintColor: Color,
    glassMaterialMode: GlassMaterialMode,
    size: Dp = 60.dp,
    modifier: Modifier = Modifier
) {
    val backdropBrush = remember(iconStyleMode, tintColor, glassMaterialMode) {
        when (iconStyleMode) {
            IconStyleMode.LIGHT -> Brush.linearGradient(
                listOf(Color(0xF5FFFFFF), Color(0xE8E2E8F0))
            )
            IconStyleMode.DARK -> Brush.linearGradient(
                listOf(Color(0xFF1E293B), Color(0xFF0B1120))
            )
            IconStyleMode.CLEAR -> Brush.linearGradient(
                listOf(
                    if (glassMaterialMode == GlassMaterialMode.CLEAR) Color(0x30FFFFFF) else Color(0x4D172036),
                    Color(0x1AFFFFFF)
                )
            )
            IconStyleMode.TINTED -> Brush.linearGradient(
                listOf(
                    Color(0xE00F172A),
                    Color(0xF5020617)
                )
            )
        }
    }

    val borderBrush = remember(iconStyleMode, tintColor) {
        when (iconStyleMode) {
            IconStyleMode.LIGHT -> Brush.linearGradient(listOf(Color(0x88FFFFFF), Color(0x28CBD5E1)))
            IconStyleMode.DARK -> Brush.linearGradient(listOf(Color(0x48FFFFFF), Color(0x18FFFFFF)))
            IconStyleMode.CLEAR -> Brush.linearGradient(listOf(Color(0x78FFFFFF), Color(0x28FFFFFF)))
            IconStyleMode.TINTED -> Brush.linearGradient(listOf(tintColor.copy(alpha = 0.62f), tintColor.copy(alpha = 0.18f)))
        }
    }

    val colorFilter = remember(iconStyleMode, tintColor) {
        when (iconStyleMode) {
            IconStyleMode.LIGHT -> null
            IconStyleMode.DARK -> ColorFilter.colorMatrix(
                ColorMatrix().apply { setToSaturation(1.08f) }
            )
            IconStyleMode.CLEAR -> ColorFilter.colorMatrix(
                ColorMatrix().apply { setToSaturation(0.18f) }
            )
            IconStyleMode.TINTED -> ColorFilter.tint(tintColor, BlendMode.SrcIn)
        }
    }

    val innerPadding = when (iconStyleMode) {
        IconStyleMode.LIGHT -> 0.dp
        IconStyleMode.DARK -> size * 0.04f
        IconStyleMode.CLEAR -> size * 0.06f
        IconStyleMode.TINTED -> size * 0.08f
    }
    val innerShape = remember(innerPadding) {
        if (innerPadding > 0.dp) RoundedCornerShape(percent = 20) else AppIconSquircleShape
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(AppIconSquircleShape)
            .background(backdropBrush)
            .border(width = 1.dp, brush = borderBrush, shape = AppIconSquircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap,
                contentDescription = label,
                contentScale = ContentScale.Crop,
                colorFilter = colorFilter,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .clip(innerShape)
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = label,
                tint = when (iconStyleMode) {
                    IconStyleMode.LIGHT -> Color(0xFF0F172A)
                    IconStyleMode.TINTED -> tintColor
                    else -> Color.White
                },
                modifier = Modifier.size(size * 0.50f)
            )
        }

        // Specular top sheen matching prototype inset highlight
        if (iconStyleMode == IconStyleMode.CLEAR || iconStyleMode == IconStyleMode.TINTED) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color(0x3BFFFFFF),
                            0.38f to Color(0x0AFFFFFF),
                            1.0f to Color.Transparent
                        )
                    )
            )
        }
    }
}
