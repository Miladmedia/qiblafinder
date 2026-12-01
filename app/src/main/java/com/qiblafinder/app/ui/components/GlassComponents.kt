package com.qiblafinder.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.qiblafinder.app.ui.theme.InfoTeal
import com.qiblafinder.app.ui.theme.LocalQiblaColors
import com.qiblafinder.app.ui.theme.WarningAmber

/**
 * Controlled glassmorphic surface with subtle translucent fill and crisp 1dp border.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    borderColor: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalQiblaColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        color = colors.glassSurface,
        border = BorderStroke(1.dp, borderColor ?: colors.glassBorder),
        tonalElevation = 0.dp,
        shadowElevation = if (colors.isDark) 0.dp else 4.dp
    ) {
        Box(content = content)
    }
}

/**
 * Subtle modern Persian-Islamic 12-pointed geometric rosette watermark.
 */
@Composable
fun PersianGeometricBackdrop(modifier: Modifier = Modifier) {
    val colors = LocalQiblaColors.current
    val strokeColor = if (colors.isDark) {
        Color(0xFF6EE7B7).copy(alpha = 0.055f)
    } else {
        Color(0xFF0E9F6E).copy(alpha = 0.065f)
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height * 0.34f)
        val radius = size.minDimension * 0.62f

        // 3 overlapping rotated squares forming a 12-pointed Shamseh
        for (i in 0 until 3) {
            rotate(degrees = i * 30f, pivot = center) {
                val half = radius * 0.707f
                val path = Path().apply {
                    moveTo(center.x - half, center.y - half)
                    lineTo(center.x + half, center.y - half)
                    lineTo(center.x + half, center.y + half)
                    lineTo(center.x - half, center.y + half)
                    close()
                }
                drawPath(path = path, color = strokeColor, style = Stroke(width = 1.5f))
            }
        }
        drawCircle(
            color = strokeColor,
            radius = radius * 0.92f,
            center = center,
            style = Stroke(width = 1.2f)
        )
    }
}

enum class BannerSeverity { WARNING, INFO, OFFLINE }

@Composable
fun StatusNoticeBanner(
    message: String,
    severity: BannerSeverity,
    modifier: Modifier = Modifier
) {
    val (tint, icon) = when (severity) {
        BannerSeverity.WARNING -> WarningAmber to Icons.Rounded.WarningAmber
        BannerSeverity.INFO -> InfoTeal to Icons.Rounded.Info
        BannerSeverity.OFFLINE -> InfoTeal to Icons.Rounded.WifiOff
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.labelMedium,
                color = LocalQiblaColors.current.textPrimary
            )
        }
    }
}
