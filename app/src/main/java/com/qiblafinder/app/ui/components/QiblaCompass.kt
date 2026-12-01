package com.qiblafinder.app.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qiblafinder.app.R
import com.qiblafinder.app.ui.theme.LocalQiblaColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QiblaCompass(
    compassDialRotation: Float,
    qiblaBearingTrueNorth: Float,
    qiblaRelativeToDevice: Double,
    hasLocation: Boolean,
    hasSensor: Boolean,
    isAligned: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalQiblaColors.current
    val alignedRingColor by animateColorAsState(
        targetValue = if (isAligned) colors.qiblaGreen else colors.glassBorder,
        animationSpec = tween(durationMillis = 250),
        label = "alignedRing"
    )

    val dirN = stringResource(R.string.dir_n)
    val dirNE = stringResource(R.string.dir_ne)
    val dirE = stringResource(R.string.dir_e)
    val dirSE = stringResource(R.string.dir_se)
    val dirS = stringResource(R.string.dir_s)
    val dirSW = stringResource(R.string.dir_sw)
    val dirW = stringResource(R.string.dir_w)
    val dirNW = stringResource(R.string.dir_nw)

    val labels = listOf(
        0f to dirN,
        45f to dirNE,
        90f to dirE,
        135f to dirSE,
        180f to dirS,
        225f to dirSW,
        270f to dirW,
        315f to dirNW
    )

    // If no compass sensor is present, keep True North fixed at top (0°)
    val effectiveDialRotation = if (hasSensor) compassDialRotation else 0f

    Box(
        modifier = modifier.aspectRatio(1f),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerRadius = size.minDimension / 2f

            // Subtle alignment halo
            if (isAligned) {
                drawCircle(
                    color = colors.qiblaGreen.copy(alpha = 0.14f),
                    radius = outerRadius,
                    center = center
                )
            }

            // Outer static ring
            drawCircle(
                color = alignedRingColor,
                radius = outerRadius - 2f,
                center = center,
                style = Stroke(width = if (isAligned) 5f else 2.5f)
            )

            // Subtle inner geometric ring
            drawCircle(
                color = colors.textSecondary.copy(alpha = 0.15f),
                radius = outerRadius * 0.62f,
                center = center,
                style = Stroke(width = 1.5f)
            )

            // Fixed top Lubber Line (Device heading reference at 12 o'clock)
            val lubberPath = Path().apply {
                moveTo(center.x, center.y - outerRadius - 4f)
                lineTo(center.x - 10f, center.y - outerRadius + 12f)
                lineTo(center.x + 10f, center.y - outerRadius + 12f)
                close()
            }
            drawPath(
                path = lubberPath,
                color = if (isAligned) colors.qiblaGreen else colors.textPrimary
            )

            // Rotating Compass Dial anchored to True North
            rotate(degrees = effectiveDialRotation, pivot = center) {
                // Degree ticks every 5 degrees
                for (deg in 0 until 360 step 5) {
                    val isCardinal = deg % 90 == 0
                    val isMajor = deg % 30 == 0
                    val isMedium = deg % 15 == 0
                    val tickLength = when {
                        isCardinal -> 18f
                        isMajor -> 14f
                        isMedium -> 9f
                        else -> 5f
                    }
                    val tickWidth = when {
                        isCardinal -> 3.5f
                        isMajor -> 2.2f
                        else -> 1.2f
                    }
                    val tickColor = when {
                        deg == 0 -> colors.northCrimson
                        isCardinal -> colors.textPrimary
                        isMajor -> colors.textSecondary.copy(alpha = 0.8f)
                        else -> colors.textSecondary.copy(alpha = 0.35f)
                    }
                    val rad = (deg - 90.0) * PI / 180.0
                    val rOuter = outerRadius - 14f
                    val rInner = rOuter - tickLength
                    drawLine(
                        color = tickColor,
                        start = Offset(
                            center.x + (rOuter * cos(rad)).toFloat(),
                            center.y + (rOuter * sin(rad)).toFloat()
                        ),
                        end = Offset(
                            center.x + (rInner * cos(rad)).toFloat(),
                            center.y + (rInner * sin(rad)).toFloat()
                        ),
                        strokeWidth = tickWidth,
                        cap = StrokeCap.Round
                    )
                }

                // Distinct North Pointer (Crimson Spear at 0° on the dial)
                val northTipY = center.y - outerRadius * 0.70f
                val northBaseY = center.y - outerRadius * 0.56f
                val northPointer = Path().apply {
                    moveTo(center.x, northTipY)
                    lineTo(center.x - 10f, northBaseY)
                    lineTo(center.x + 10f, northBaseY)
                    close()
                }
                drawPath(path = northPointer, color = colors.northCrimson)

                // Cardinal & Intercardinal Labels
                val labelRadius = outerRadius * 0.77f
                val paint = Paint().apply {
                    isAntiAlias = true
                    textAlign = Paint.Align.CENTER
                }
                labels.forEach { (deg, text) ->
                    val isCardinal = deg.toInt() % 90 == 0
                    val rad = (deg - 90.0) * PI / 180.0
                    val lx = center.x + (labelRadius * cos(rad)).toFloat()
                    val ly = center.y + (labelRadius * sin(rad)).toFloat()

                    paint.color = when {
                        deg == 0f -> colors.northCrimson.toArgb()
                        isCardinal -> colors.textPrimary.toArgb()
                        else -> colors.textSecondary.copy(alpha = 0.85f).toArgb()
                    }
                    paint.textSize = if (isCardinal) 36f else 25f
                    paint.typeface = if (isCardinal) Typeface.DEFAULT_BOLD else Typeface.DEFAULT

                    // Counter-rotate text so labels stay upright and easy to read
                    drawContext.canvas.nativeCanvas.save()
                    drawContext.canvas.nativeCanvas.rotate(-effectiveDialRotation, lx, ly)
                    val yOffset = (paint.descent() + paint.ascent()) / 2f
                    drawContext.canvas.nativeCanvas.drawText(text, lx, ly - yOffset, paint)
                    drawContext.canvas.nativeCanvas.restore()
                }

                // Qibla Needle (Green, distinct elongated arrow + Kaaba diamond)
                if (hasLocation) {
                    rotate(degrees = qiblaBearingTrueNorth, pivot = center) {
                        val needleTip = center.y - outerRadius * 0.86f
                        val needleShoulder = center.y - outerRadius * 0.62f
                        val needleTail = center.y + outerRadius * 0.28f

                        // Glow shaft
                        drawLine(
                            color = colors.qiblaGreen,
                            start = Offset(center.x, center.y),
                            end = Offset(center.x, needleTip + 14f),
                            strokeWidth = 7f,
                            cap = StrokeCap.Round
                        )

                        // Distinct Green Arrowhead
                        val qiblaHead = Path().apply {
                            moveTo(center.x, needleTip)
                            lineTo(center.x - 15f, needleShoulder)
                            lineTo(center.x, needleShoulder + 8f)
                            lineTo(center.x + 15f, needleShoulder)
                            close()
                        }
                        drawPath(path = qiblaHead, color = colors.qiblaGreen)

                        // Subtle counterweight tail
                        drawLine(
                            color = colors.qiblaGreen.copy(alpha = 0.35f),
                            start = Offset(center.x, center.y),
                            end = Offset(center.x, needleTail),
                            strokeWidth = 4f,
                            cap = StrokeCap.Round
                        )

                        // Kaaba geometric diamond on the needle
                        val diamondCenterY = center.y - outerRadius * 0.44f
                        val d = 11f
                        val diamond = Path().apply {
                            moveTo(center.x, diamondCenterY - d)
                            lineTo(center.x + d, diamondCenterY)
                            lineTo(center.x, diamondCenterY + d)
                            lineTo(center.x - d, diamondCenterY)
                            close()
                        }
                        drawPath(path = diamond, color = colors.kaabaGold)
                    }
                }
            }

            // Center pivot cap
            drawCircle(
                color = if (isAligned) colors.qiblaGreen else colors.textPrimary,
                radius = 7f,
                center = center
            )
        }

        // Center Turn Guidance Pill
        if (hasLocation && hasSensor) {
            val deltaRounded = qiblaRelativeToDevice.roundToInt()
            val guidanceText = when {
                isAligned -> stringResource(R.string.qibla_aligned)
                deltaRounded > 0 -> stringResource(R.string.turn_right_fmt, deltaRounded)
                else -> stringResource(R.string.turn_left_fmt, -deltaRounded)
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 86.dp)
            ) {
                Text(
                    text = guidanceText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    ),
                    color = if (isAligned) colors.qiblaGreen else colors.textPrimary
                )
            }
        }
    }
}
