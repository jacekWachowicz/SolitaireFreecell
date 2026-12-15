package com.solitaire.freecell.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.solitaire.freecell.R
import com.solitaire.freecell.domain.model.LevelProgress
import com.solitaire.freecell.domain.model.PlayerTier
import com.solitaire.freecell.ui.i18n.appString
import com.solitaire.freecell.ui.theme.LocalSolitaireCardPalette
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun PlayerTier.color(): Color = when (this) {
    PlayerTier.BRONZE -> Color(0xFFCD7F32)
    PlayerTier.SILVER -> Color(0xFF9AA5B4)
    PlayerTier.GOLD -> Color(0xFFE5A91A)
    PlayerTier.PLATINUM -> Color(0xFF2EA3D0)
    PlayerTier.DIAMOND -> Color(0xFF8C62E6)
    PlayerTier.LEGEND -> Color(0xFF17A572)
}

@Composable
fun tierLabel(tier: PlayerTier): String = when (tier) {
    PlayerTier.BRONZE -> appString(R.string.tier_bronze)
    PlayerTier.SILVER -> appString(R.string.tier_silver)
    PlayerTier.GOLD -> appString(R.string.tier_gold)
    PlayerTier.PLATINUM -> appString(R.string.tier_platinum)
    PlayerTier.DIAMOND -> appString(R.string.tier_diamond)
    PlayerTier.LEGEND -> appString(R.string.tier_legend)
}

fun formatMultiplier(multiplier: Double): String {
    val clean = if (multiplier % 1.0 == 0.0) {
        String.format(Locale.US, "%.1f", multiplier)
    } else {
        String.format(Locale.US, "%.2f", multiplier).trimEnd('0').trimEnd('.')
    }
    return "x$clean"
}

private fun tierCoreGradient(tier: PlayerTier): List<Color> = when (tier) {
    PlayerTier.BRONZE -> listOf(Color(0xFFD68C45), Color(0xFF9E571B))
    PlayerTier.SILVER -> listOf(Color(0xFFAEB9C7), Color(0xFF6B7787))
    PlayerTier.GOLD -> listOf(Color(0xFFF3BF3B), Color(0xFFB87D0A))
    PlayerTier.PLATINUM -> listOf(Color(0xFF42B5E2), Color(0xFF1C6F99))
    PlayerTier.DIAMOND -> listOf(Color(0xFFA074F7), Color(0xFF5634AE))
    PlayerTier.LEGEND -> listOf(Color(0xFF1DB981), Color(0xFF0B6B49))
}

private fun tierCompactBorderBrush(tier: PlayerTier): Brush = when (tier) {
    PlayerTier.BRONZE -> Brush.linearGradient(listOf(Color(0xFFE39E5A), Color(0xFF9A5518)))
    PlayerTier.SILVER -> Brush.linearGradient(listOf(Color(0xFFEAF0F7), Color(0xFF7D8A9B)))
    PlayerTier.GOLD -> Brush.linearGradient(listOf(Color(0xFFFFE57F), Color(0xFFD4920A)))
    PlayerTier.PLATINUM -> Brush.linearGradient(listOf(Color(0xFFD9F7FF), Color(0xFF2EA3D0)))
    PlayerTier.DIAMOND -> Brush.linearGradient(listOf(Color(0xFFD4B5FF), Color(0xFF47D7FF), Color(0xFF8C62E6)))
    PlayerTier.LEGEND -> Brush.linearGradient(listOf(Color(0xFFFFD84D), Color(0xFF23D695), Color(0xFFFFB300)))
}

@Composable
private fun rememberLegendShimmerAngle(active: Boolean): Float {
    if (!active) return 35f
    val infiniteTransition = rememberInfiniteTransition(label = "legendTierShimmer")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "legendShimmerAngle",
    )
    return angle
}

private fun DrawScope.drawDiamondMarker(
    center: Offset,
    rx: Float,
    ry: Float,
    fillColor: Color,
    strokeColor: Color? = null,
    strokeWidthPx: Float = 0f,
) {
    val path = Path().apply {
        moveTo(center.x, center.y - ry)
        lineTo(center.x + rx, center.y)
        lineTo(center.x, center.y + ry)
        lineTo(center.x - rx, center.y)
        close()
    }
    drawPath(path = path, color = fillColor)
    if (strokeColor != null && strokeWidthPx > 0f) {
        drawPath(
            path = path,
            color = strokeColor,
            style = Stroke(width = strokeWidthPx, join = StrokeJoin.Round),
        )
    }
}

private fun DrawScope.drawStarburstPolygonPath(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    points: Int,
    rotationOffsetRad: Float = -PI.toFloat() / 2f,
): Path {
    val totalVertices = points * 2
    val path = Path()
    for (i in 0 until totalVertices) {
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val theta = rotationOffsetRad + (2f * PI.toFloat() * i / totalVertices)
        val x = center.x + r * cos(theta)
        val y = center.y + r * sin(theta)
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

private fun DrawScope.drawRegularPolygonPath(
    center: Offset,
    radius: Float,
    sides: Int,
    rotationOffsetRad: Float = -PI.toFloat() / 2f,
): Path {
    val path = Path()
    for (i in 0 until sides) {
        val theta = rotationOffsetRad + (2f * PI.toFloat() * i / sides)
        val x = center.x + radius * cos(theta)
        val y = center.y + radius * sin(theta)
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

internal fun DrawScope.drawRankTierFrame(
    tier: PlayerTier,
    shimmerAngleDeg: Float = 35f,
    alphaScale: Float = 1f,
) {
    val minDim = size.minDimension
    val center = Offset(size.width * 0.5f, size.height * 0.5f)
    val baseRadius = minDim * 0.44f

    when (tier) {
        PlayerTier.BRONZE -> {
            // Simple copper-bronze beveled ring with subtle specular highlight
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFE7A96D).copy(alpha = alphaScale),
                        Color(0xFFCD7F32).copy(alpha = alphaScale),
                        Color(0xFF7D4111).copy(alpha = alphaScale),
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height),
                ),
                radius = baseRadius * 0.96f,
                center = center,
                style = Stroke(width = minDim * 0.065f),
            )
            drawCircle(
                color = Color(0xFFFFD6A8).copy(alpha = 0.45f * alphaScale),
                radius = baseRadius * 0.90f,
                center = center,
                style = Stroke(width = minDim * 0.018f),
            )
        }

        PlayerTier.SILVER -> {
            // Double brushed-silver ring with dark groove and bright specular arc
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFF2F6FA).copy(alpha = alphaScale),
                        Color(0xFF9AA5B4).copy(alpha = alphaScale),
                        Color(0xFF566170).copy(alpha = alphaScale),
                        Color(0xFFD6DEE8).copy(alpha = alphaScale),
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height),
                ),
                radius = baseRadius * 1.00f,
                center = center,
                style = Stroke(width = minDim * 0.048f),
            )
            drawCircle(
                color = Color(0xFF3E4754).copy(alpha = 0.55f * alphaScale),
                radius = baseRadius * 0.93f,
                center = center,
                style = Stroke(width = minDim * 0.016f),
            )
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFE4ECF4).copy(alpha = alphaScale),
                        Color(0xFF7B8797).copy(alpha = alphaScale),
                    ),
                ),
                radius = baseRadius * 0.87f,
                center = center,
                style = Stroke(width = minDim * 0.028f),
            )
            val arcRadius = baseRadius * 1.00f
            drawArc(
                color = Color.White.copy(alpha = 0.72f * alphaScale),
                startAngle = -145f,
                sweepAngle = 70f,
                useCenter = false,
                topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                size = Size(arcRadius * 2f, arcRadius * 2f),
                style = Stroke(width = minDim * 0.024f, cap = StrokeCap.Round),
            )
        }

        PlayerTier.GOLD -> {
            // 24k gold double ring with 12 embossed beads and top glint
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFD54F).copy(alpha = 0.28f * alphaScale),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = minDim * 0.50f,
                ),
                radius = minDim * 0.50f,
                center = center,
            )
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFFF099).copy(alpha = alphaScale),
                        Color(0xFFE5A91A).copy(alpha = alphaScale),
                        Color(0xFF9B6800).copy(alpha = alphaScale),
                        Color(0xFFFFDA66).copy(alpha = alphaScale),
                    ),
                ),
                radius = baseRadius * 1.02f,
                center = center,
                style = Stroke(width = minDim * 0.056f),
            )
            drawCircle(
                color = Color(0xFFFFF4B8).copy(alpha = 0.75f * alphaScale),
                radius = baseRadius * 0.90f,
                center = center,
                style = Stroke(width = minDim * 0.022f),
            )
            val beadRingRadius = baseRadius * 1.03f
            val beadR = minDim * 0.026f
            for (i in 0 until 12) {
                val theta = (-PI / 2.0 + 2.0 * PI * i / 12.0).toFloat()
                val bx = center.x + beadRingRadius * cos(theta)
                val by = center.y + beadRingRadius * sin(theta)
                if (i == 0) {
                    drawDiamondMarker(
                        center = Offset(bx, by),
                        rx = beadR * 1.65f,
                        ry = beadR * 1.85f,
                        fillColor = Color(0xFFFFF8D6).copy(alpha = alphaScale),
                        strokeColor = Color(0xFFB37700).copy(alpha = alphaScale),
                        strokeWidthPx = minDim * 0.012f,
                    )
                } else {
                    drawCircle(
                        color = Color(0xFF8C5A00).copy(alpha = 0.55f * alphaScale),
                        radius = beadR * 1.15f,
                        center = Offset(bx, by),
                    )
                    drawCircle(
                        color = Color(0xFFFFEAA0).copy(alpha = alphaScale),
                        radius = beadR * 0.85f,
                        center = Offset(bx, by),
                    )
                }
            }
        }

        PlayerTier.PLATINUM -> {
            // Faceted octagonal platinum frame with crisp metallic chamfers & cardinal gems
            val octOuter = drawRegularPolygonPath(
                center = center,
                radius = baseRadius * 1.11f,
                sides = 8,
                rotationOffsetRad = (PI / 8.0).toFloat(),
            )
            val octInner = drawRegularPolygonPath(
                center = center,
                radius = baseRadius * 0.96f,
                sides = 8,
                rotationOffsetRad = (PI / 8.0).toFloat(),
            )
            drawPath(
                path = octOuter,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFE8FAFF).copy(alpha = alphaScale),
                        Color(0xFF42B8E6).copy(alpha = alphaScale),
                        Color(0xFF176C94).copy(alpha = alphaScale),
                        Color(0xFFC5F2FF).copy(alpha = alphaScale),
                    ),
                ),
                style = Stroke(width = minDim * 0.056f, join = StrokeJoin.Miter),
            )
            drawPath(
                path = octInner,
                color = Color(0xFFE0F8FF).copy(alpha = 0.80f * alphaScale),
                style = Stroke(width = minDim * 0.020f, join = StrokeJoin.Miter),
            )
            val gemDist = baseRadius * 1.07f
            for (i in 0 until 4) {
                val theta = (-PI / 2.0 + i * PI / 2.0).toFloat()
                val gx = center.x + gemDist * cos(theta)
                val gy = center.y + gemDist * sin(theta)
                drawDiamondMarker(
                    center = Offset(gx, gy),
                    rx = minDim * 0.045f,
                    ry = minDim * 0.045f,
                    fillColor = Color(0xFFD6F7FF).copy(alpha = alphaScale),
                    strokeColor = Color(0xFF1A769E).copy(alpha = alphaScale),
                    strokeWidthPx = minDim * 0.015f,
                )
            }
        }

        PlayerTier.DIAMOND -> {
            // Ornate prism frame with soft violet-cyan halo, 8 starburst points & cut-diamond gems
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF9F75FF).copy(alpha = 0.34f * alphaScale),
                        Color(0xFF3FD5FF).copy(alpha = 0.14f * alphaScale),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = minDim * 0.52f,
                ),
                radius = minDim * 0.52f,
                center = center,
            )
            val starburst = drawStarburstPolygonPath(
                center = center,
                outerRadius = baseRadius * 1.15f,
                innerRadius = baseRadius * 0.94f,
                points = 8,
            )
            drawPath(
                path = starburst,
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color(0xFFE5CCFF).copy(alpha = alphaScale),
                        Color(0xFF47D7FF).copy(alpha = alphaScale),
                        Color(0xFF8C62E6).copy(alpha = alphaScale),
                        Color(0xFFF3B3FF).copy(alpha = alphaScale),
                        Color(0xFF47D7FF).copy(alpha = alphaScale),
                        Color(0xFFE5CCFF).copy(alpha = alphaScale),
                    ),
                    center = center,
                ),
                style = Stroke(width = minDim * 0.048f, join = StrokeJoin.Round),
            )
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFFFFFF).copy(alpha = 0.92f * alphaScale),
                        Color(0xFF7BDFFF).copy(alpha = alphaScale),
                        Color(0xFF7B4FE0).copy(alpha = alphaScale),
                    ),
                ),
                radius = baseRadius * 0.93f,
                center = center,
                style = Stroke(width = minDim * 0.032f),
            )
            val cardinalR = baseRadius * 1.07f
            for (i in 0 until 4) {
                val theta = (-PI / 2.0 + i * PI / 2.0).toFloat()
                val gx = center.x + cardinalR * cos(theta)
                val gy = center.y + cardinalR * sin(theta)
                drawDiamondMarker(
                    center = Offset(gx, gy),
                    rx = minDim * 0.052f,
                    ry = minDim * 0.052f,
                    fillColor = Color(0xFFBDF4FF).copy(alpha = alphaScale),
                    strokeColor = Color(0xFF5D34BD).copy(alpha = alphaScale),
                    strokeWidthPx = minDim * 0.015f,
                )
                drawDiamondMarker(
                    center = Offset(gx, gy),
                    rx = minDim * 0.022f,
                    ry = minDim * 0.022f,
                    fillColor = Color.White.copy(alpha = 0.95f * alphaScale),
                )
            }
        }

        PlayerTier.LEGEND -> {
            // Regal celestial emerald & gold frame with crown crest and rotating shimmer
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFD54F).copy(alpha = 0.36f * alphaScale),
                        Color(0xFF17A572).copy(alpha = 0.20f * alphaScale),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = minDim * 0.54f,
                ),
                radius = minDim * 0.54f,
                center = center,
            )
            val sunCrown = drawStarburstPolygonPath(
                center = center,
                outerRadius = baseRadius * 1.15f,
                innerRadius = baseRadius * 0.94f,
                points = 12,
            )
            drawPath(
                path = sunCrown,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFFF2A6).copy(alpha = alphaScale),
                        Color(0xFFFFC107).copy(alpha = alphaScale),
                        Color(0xFF19B57D).copy(alpha = alphaScale),
                        Color(0xFFFFD84D).copy(alpha = alphaScale),
                    ),
                ),
                style = Stroke(width = minDim * 0.048f, join = StrokeJoin.Round),
            )
            // Outer rotating golden shimmer arc
            drawCircle(
                brush = Brush.sweepGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFFFFE57F).copy(alpha = 0.15f * alphaScale),
                        0.22f to Color(0xFFFFF9D6).copy(alpha = 0.95f * alphaScale),
                        0.45f to Color(0xFF2CE3A0).copy(alpha = 0.85f * alphaScale),
                        0.72f to Color(0xFFFFB300).copy(alpha = 0.70f * alphaScale),
                        1.00f to Color(0xFFFFE57F).copy(alpha = 0.15f * alphaScale),
                    ),
                    center = center,
                ),
                radius = baseRadius * 0.96f,
                center = center,
                style = Stroke(width = minDim * 0.036f),
            )
            // Moving glint dot along the shimmer angle
            val shimmerRad = (shimmerAngleDeg * PI / 180.0).toFloat()
            val glintPos = Offset(
                x = center.x + (baseRadius * 0.96f) * cos(shimmerRad),
                y = center.y + (baseRadius * 0.96f) * sin(shimmerRad),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.95f * alphaScale),
                        Color(0xFFFFE57F).copy(alpha = 0.45f * alphaScale),
                        Color.Transparent,
                    ),
                    center = glintPos,
                    radius = minDim * 0.09f,
                ),
                radius = minDim * 0.09f,
                center = glintPos,
            )
            // Miniature 3-point crown crest at 12 o'clock
            val crownY = center.y - baseRadius * 1.03f
            val crownW = minDim * 0.15f
            val crownH = minDim * 0.085f
            val crownPath = Path().apply {
                moveTo(center.x - crownW * 0.5f, crownY + crownH * 0.35f)
                lineTo(center.x - crownW * 0.58f, crownY - crownH * 0.45f)
                lineTo(center.x - crownW * 0.22f, crownY - crownH * 0.02f)
                lineTo(center.x, crownY - crownH * 0.72f)
                lineTo(center.x + crownW * 0.22f, crownY - crownH * 0.02f)
                lineTo(center.x + crownW * 0.58f, crownY - crownH * 0.45f)
                lineTo(center.x + crownW * 0.5f, crownY + crownH * 0.35f)
                close()
            }
            drawPath(path = crownPath, color = Color(0xFFFFE066).copy(alpha = alphaScale))
            drawPath(
                path = crownPath,
                color = Color(0xFF996500).copy(alpha = alphaScale),
                style = Stroke(width = minDim * 0.015f, join = StrokeJoin.Round),
            )
            // Emerald jewel at base of crown + 3 lower cardinal emerald-gold studs
            drawCircle(
                color = Color(0xFF17D491).copy(alpha = alphaScale),
                radius = minDim * 0.022f,
                center = Offset(center.x, crownY + crownH * 0.08f),
            )
            for (i in 1..3) {
                val theta = (-PI / 2.0 + i * PI / 2.0).toFloat()
                val gx = center.x + (baseRadius * 1.04f) * cos(theta)
                val gy = center.y + (baseRadius * 1.04f) * sin(theta)
                drawDiamondMarker(
                    center = Offset(gx, gy),
                    rx = minDim * 0.044f,
                    ry = minDim * 0.044f,
                    fillColor = Color(0xFF28E09E).copy(alpha = alphaScale),
                    strokeColor = Color(0xFFFFE57F).copy(alpha = alphaScale),
                    strokeWidthPx = minDim * 0.015f,
                )
            }
        }
    }
}

@Composable
fun Modifier.rankPillFrame(
    tier: PlayerTier,
    cornerRadius: Dp = 24.dp,
    unlocked: Boolean = true,
    emphasized: Boolean = false,
): Modifier {
    val isPowerSave = rememberIsPowerSaveMode()
    val shimmerAngle = rememberLegendShimmerAngle(
        active = tier == PlayerTier.LEGEND && unlocked && !isPowerSave,
    )
    val alphaScale = if (unlocked) 1f else 0.40f
    val extraStrokeScale = if (emphasized) 1.15f else 1f

    return this
        .drawBehind {
            drawRankPillAura(
                tier = tier,
                cornerPx = cornerRadius.toPx().coerceAtMost(size.minDimension * 0.5f),
                alphaScale = alphaScale,
            )
        }
        .drawWithContent {
            drawContent()
            drawRankPillBorder(
                tier = tier,
                cornerPx = cornerRadius.toPx().coerceAtMost(size.minDimension * 0.5f),
                shimmerAngleDeg = shimmerAngle,
                alphaScale = alphaScale,
                strokeScale = extraStrokeScale,
            )
        }
}

private fun DrawScope.drawRankPillAura(
    tier: PlayerTier,
    cornerPx: Float,
    alphaScale: Float,
) {
    val auraColor = when (tier) {
        PlayerTier.BRONZE -> return
        PlayerTier.SILVER -> Color(0xFF9AA5B4).copy(alpha = 0.08f * alphaScale)
        PlayerTier.GOLD -> Color(0xFFFFCA28).copy(alpha = 0.14f * alphaScale)
        PlayerTier.PLATINUM -> Color(0xFF2EA3D0).copy(alpha = 0.16f * alphaScale)
        PlayerTier.DIAMOND -> Color(0xFF8C62E6).copy(alpha = 0.20f * alphaScale)
        PlayerTier.LEGEND -> Color(0xFF17A572).copy(alpha = 0.22f * alphaScale)
    }
    val expandPx = when (tier) {
        PlayerTier.LEGEND, PlayerTier.DIAMOND -> 3.5.dp.toPx()
        else -> 2.5.dp.toPx()
    }
    drawRoundRect(
        color = auraColor,
        topLeft = Offset(-expandPx, -expandPx),
        size = Size(size.width + expandPx * 2f, size.height + expandPx * 2f),
        cornerRadius = CornerRadius(cornerPx + expandPx),
        style = Stroke(width = expandPx * 2f),
    )
}

private fun DrawScope.drawRankPillBorder(
    tier: PlayerTier,
    cornerPx: Float,
    shimmerAngleDeg: Float,
    alphaScale: Float,
    strokeScale: Float,
) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return

    val outerStrokePx = when (tier) {
        PlayerTier.BRONZE -> 1.8.dp.toPx()
        PlayerTier.SILVER -> 2.1.dp.toPx()
        PlayerTier.GOLD -> 2.3.dp.toPx()
        PlayerTier.PLATINUM -> 2.5.dp.toPx()
        PlayerTier.DIAMOND -> 2.7.dp.toPx()
        PlayerTier.LEGEND -> 2.9.dp.toPx()
    } * strokeScale
    val half = outerStrokePx * 0.5f

    val outerBrush = when (tier) {
        PlayerTier.BRONZE -> Brush.linearGradient(
            colors = listOf(
                Color(0xFFE7A96D).copy(alpha = alphaScale),
                Color(0xFFCD7F32).copy(alpha = alphaScale),
                Color(0xFF8A4814).copy(alpha = alphaScale),
                Color(0xFFD68D45).copy(alpha = alphaScale),
            ),
            start = Offset.Zero,
            end = Offset(w, h),
        )
        PlayerTier.SILVER -> Brush.linearGradient(
            colors = listOf(
                Color(0xFFF3F6FA).copy(alpha = alphaScale),
                Color(0xFF9AA5B4).copy(alpha = alphaScale),
                Color(0xFF5D6878).copy(alpha = alphaScale),
                Color(0xFFE0E7F0).copy(alpha = alphaScale),
            ),
            start = Offset.Zero,
            end = Offset(w, h),
        )
        PlayerTier.GOLD -> Brush.linearGradient(
            colors = listOf(
                Color(0xFFFFF2A6).copy(alpha = alphaScale),
                Color(0xFFE5A91A).copy(alpha = alphaScale),
                Color(0xFF9B6800).copy(alpha = alphaScale),
                Color(0xFFFFDC68).copy(alpha = alphaScale),
            ),
            start = Offset.Zero,
            end = Offset(w, h),
        )
        PlayerTier.PLATINUM -> Brush.linearGradient(
            colors = listOf(
                Color(0xFFEAFAFF).copy(alpha = alphaScale),
                Color(0xFF4CC0EC).copy(alpha = alphaScale),
                Color(0xFF1A729C).copy(alpha = alphaScale),
                Color(0xFFC9F3FF).copy(alpha = alphaScale),
            ),
            start = Offset.Zero,
            end = Offset(w, h),
        )
        PlayerTier.DIAMOND -> Brush.sweepGradient(
            colors = listOf(
                Color(0xFFE8D2FF).copy(alpha = alphaScale),
                Color(0xFF47D7FF).copy(alpha = alphaScale),
                Color(0xFF8C62E6).copy(alpha = alphaScale),
                Color(0xFFF3B3FF).copy(alpha = alphaScale),
                Color(0xFF47D7FF).copy(alpha = alphaScale),
                Color(0xFFE8D2FF).copy(alpha = alphaScale),
            ),
            center = Offset(w * 0.5f, h * 0.5f),
        )
        PlayerTier.LEGEND -> Brush.linearGradient(
            colors = listOf(
                Color(0xFFFFF2A6).copy(alpha = alphaScale),
                Color(0xFFFFC107).copy(alpha = alphaScale),
                Color(0xFF19B57D).copy(alpha = alphaScale),
                Color(0xFFFFE066).copy(alpha = alphaScale),
                Color(0xFF19B57D).copy(alpha = alphaScale),
            ),
            start = Offset.Zero,
            end = Offset(w, h),
        )
    }

    // Outer frame stroke aligned flush with Surface bounds
    drawRoundRect(
        brush = outerBrush,
        topLeft = Offset(half, half),
        size = Size((w - outerStrokePx).coerceAtLeast(0f), (h - outerStrokePx).coerceAtLeast(0f)),
        cornerRadius = CornerRadius((cornerPx - half).coerceAtLeast(0f)),
        style = Stroke(width = outerStrokePx),
    )

    // Tier-specific inner trim & edge accents
    when (tier) {
        PlayerTier.BRONZE -> {
            val inset = outerStrokePx + 1.1.dp.toPx()
            drawRoundRect(
                color = Color(0xFFFFD6A8).copy(alpha = 0.34f * alphaScale),
                topLeft = Offset(inset, inset),
                size = Size((w - inset * 2f).coerceAtLeast(0f), (h - inset * 2f).coerceAtLeast(0f)),
                cornerRadius = CornerRadius((cornerPx - inset).coerceAtLeast(0f)),
                style = Stroke(width = 0.7.dp.toPx()),
            )
        }

        PlayerTier.SILVER -> {
            val grooveInset = outerStrokePx + 0.7.dp.toPx()
            drawRoundRect(
                color = Color(0xFF3E4754).copy(alpha = 0.38f * alphaScale),
                topLeft = Offset(grooveInset, grooveInset),
                size = Size((w - grooveInset * 2f).coerceAtLeast(0f), (h - grooveInset * 2f).coerceAtLeast(0f)),
                cornerRadius = CornerRadius((cornerPx - grooveInset).coerceAtLeast(0f)),
                style = Stroke(width = 0.8.dp.toPx()),
            )
            val innerInset = grooveInset + 1.1.dp.toPx()
            drawRoundRect(
                color = Color(0xFFEAF1F8).copy(alpha = 0.65f * alphaScale),
                topLeft = Offset(innerInset, innerInset),
                size = Size((w - innerInset * 2f).coerceAtLeast(0f), (h - innerInset * 2f).coerceAtLeast(0f)),
                cornerRadius = CornerRadius((cornerPx - innerInset).coerceAtLeast(0f)),
                style = Stroke(width = 0.85.dp.toPx()),
            )
        }

        PlayerTier.GOLD -> {
            val innerInset = outerStrokePx + 1.5.dp.toPx()
            drawRoundRect(
                color = Color(0xFFFFF4B8).copy(alpha = 0.65f * alphaScale),
                topLeft = Offset(innerInset, innerInset),
                size = Size((w - innerInset * 2f).coerceAtLeast(0f), (h - innerInset * 2f).coerceAtLeast(0f)),
                cornerRadius = CornerRadius((cornerPx - innerInset).coerceAtLeast(0f)),
                style = Stroke(width = 0.9.dp.toPx()),
            )
            // 4 embossed gold corner beads + top center diamond glint
            val r = (cornerPx - half).coerceAtLeast(0f)
            val d = r * 0.7071f
            val corners = listOf(
                Offset(cornerPx - d, cornerPx - d),
                Offset(w - cornerPx + d, cornerPx - d),
                Offset(cornerPx - d, h - cornerPx + d),
                Offset(w - cornerPx + d, h - cornerPx + d),
            )
            val beadR = 2.0.dp.toPx()
            corners.forEach { pos ->
                drawCircle(color = Color(0xFF8C5A00).copy(alpha = 0.65f * alphaScale), radius = beadR * 1.25f, center = pos)
                drawCircle(color = Color(0xFFFFEAA0).copy(alpha = alphaScale), radius = beadR * 0.85f, center = pos)
            }
            drawDiamondMarker(
                center = Offset(w * 0.5f, half),
                rx = 3.2.dp.toPx(),
                ry = 2.8.dp.toPx(),
                fillColor = Color(0xFFFFF8D6).copy(alpha = alphaScale),
                strokeColor = Color(0xFFB37700).copy(alpha = alphaScale),
                strokeWidthPx = 0.9.dp.toPx(),
            )
        }

        PlayerTier.PLATINUM -> {
            val innerInset = outerStrokePx + 1.5.dp.toPx()
            drawRoundRect(
                color = Color(0xFFE0F8FF).copy(alpha = 0.72f * alphaScale),
                topLeft = Offset(innerInset, innerInset),
                size = Size((w - innerInset * 2f).coerceAtLeast(0f), (h - innerInset * 2f).coerceAtLeast(0f)),
                cornerRadius = CornerRadius((cornerPx - innerInset).coerceAtLeast(0f)),
                style = Stroke(width = 0.9.dp.toPx()),
            )
            // 4 cardinal platinum facets along the edges
            val edges = listOf(
                Offset(w * 0.5f, half),
                Offset(w * 0.5f, h - half),
                Offset(half, h * 0.5f),
                Offset(w - half, h * 0.5f),
            )
            edges.forEach { pos ->
                drawDiamondMarker(
                    center = pos,
                    rx = 3.2.dp.toPx(),
                    ry = 3.2.dp.toPx(),
                    fillColor = Color(0xFFD6F7FF).copy(alpha = alphaScale),
                    strokeColor = Color(0xFF1A769E).copy(alpha = alphaScale),
                    strokeWidthPx = 1.0.dp.toPx(),
                )
            }
        }

        PlayerTier.DIAMOND -> {
            val innerInset = outerStrokePx + 1.6.dp.toPx()
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.82f * alphaScale),
                        Color(0xFF7BDFFF).copy(alpha = 0.75f * alphaScale),
                        Color(0xFFB799FF).copy(alpha = 0.75f * alphaScale),
                    ),
                ),
                topLeft = Offset(innerInset, innerInset),
                size = Size((w - innerInset * 2f).coerceAtLeast(0f), (h - innerInset * 2f).coerceAtLeast(0f)),
                cornerRadius = CornerRadius((cornerPx - innerInset).coerceAtLeast(0f)),
                style = Stroke(width = 0.95.dp.toPx()),
            )
            // Cut-diamond gems on top, bottom, left, right edges + corner sparkles
            val cardinals = listOf(
                Offset(w * 0.5f, half),
                Offset(w * 0.5f, h - half),
                Offset(half, h * 0.5f),
                Offset(w - half, h * 0.5f),
            )
            cardinals.forEach { pos ->
                drawDiamondMarker(
                    center = pos,
                    rx = 3.8.dp.toPx(),
                    ry = 3.8.dp.toPx(),
                    fillColor = Color(0xFFBDF4FF).copy(alpha = alphaScale),
                    strokeColor = Color(0xFF5D34BD).copy(alpha = alphaScale),
                    strokeWidthPx = 1.0.dp.toPx(),
                )
                drawDiamondMarker(
                    center = pos,
                    rx = 1.6.dp.toPx(),
                    ry = 1.6.dp.toPx(),
                    fillColor = Color.White.copy(alpha = 0.95f * alphaScale),
                )
            }
            val r = (cornerPx - half).coerceAtLeast(0f)
            val d = r * 0.7071f
            listOf(
                Offset(cornerPx - d, cornerPx - d),
                Offset(w - cornerPx + d, cornerPx - d),
                Offset(cornerPx - d, h - cornerPx + d),
                Offset(w - cornerPx + d, h - cornerPx + d),
            ).forEach { pos ->
                drawDiamondMarker(
                    center = pos,
                    rx = 2.3.dp.toPx(),
                    ry = 2.3.dp.toPx(),
                    fillColor = Color(0xFFE5CCFF).copy(alpha = alphaScale),
                    strokeColor = Color(0xFF5D34BD).copy(alpha = 0.8f * alphaScale),
                    strokeWidthPx = 0.8.dp.toPx(),
                )
            }
        }

        PlayerTier.LEGEND -> {
            // Animated moving highlight sweep over the frame
            val thetaRad = (shimmerAngleDeg * PI / 180.0).toFloat()
            val glintCenter = Offset(
                x = w * 0.5f + w * 0.46f * cos(thetaRad),
                y = h * 0.5f + h * 0.46f * sin(thetaRad),
            )
            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFFBE0).copy(alpha = 0.92f * alphaScale),
                        Color(0xFFFFE066).copy(alpha = 0.45f * alphaScale),
                        Color.Transparent,
                    ),
                    center = glintCenter,
                    radius = w * 0.34f,
                ),
                topLeft = Offset(half, half),
                size = Size((w - outerStrokePx).coerceAtLeast(0f), (h - outerStrokePx).coerceAtLeast(0f)),
                cornerRadius = CornerRadius((cornerPx - half).coerceAtLeast(0f)),
                style = Stroke(width = outerStrokePx),
            )
            val innerInset = outerStrokePx + 1.6.dp.toPx()
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFFE57F).copy(alpha = 0.85f * alphaScale),
                        Color(0xFF28E09E).copy(alpha = 0.78f * alphaScale),
                        Color(0xFFFFD54F).copy(alpha = 0.85f * alphaScale),
                    ),
                ),
                topLeft = Offset(innerInset, innerInset),
                size = Size((w - innerInset * 2f).coerceAtLeast(0f), (h - innerInset * 2f).coerceAtLeast(0f)),
                cornerRadius = CornerRadius((cornerPx - innerInset).coerceAtLeast(0f)),
                style = Stroke(width = 1.0.dp.toPx()),
            )
            // Miniature 3-point royal crown crest centered on top edge
            val crownY = half
            val crownW = 12.dp.toPx()
            val crownH = 5.5.dp.toPx()
            val crownPath = Path().apply {
                moveTo(w * 0.5f - crownW * 0.5f, crownY + crownH * 0.30f)
                lineTo(w * 0.5f - crownW * 0.58f, crownY - crownH * 0.50f)
                lineTo(w * 0.5f - crownW * 0.22f, crownY - crownH * 0.05f)
                lineTo(w * 0.5f, crownY - crownH * 0.78f)
                lineTo(w * 0.5f + crownW * 0.22f, crownY - crownH * 0.05f)
                lineTo(w * 0.5f + crownW * 0.58f, crownY - crownH * 0.50f)
                lineTo(w * 0.5f + crownW * 0.5f, crownY + crownH * 0.30f)
                close()
            }
            drawPath(path = crownPath, color = Color(0xFFFFE066).copy(alpha = alphaScale))
            drawPath(
                path = crownPath,
                color = Color(0xFF996500).copy(alpha = alphaScale),
                style = Stroke(width = 0.9.dp.toPx(), join = StrokeJoin.Round),
            )
            drawCircle(
                color = Color(0xFF17D491).copy(alpha = alphaScale),
                radius = 1.5.dp.toPx(),
                center = Offset(w * 0.5f, crownY + crownH * 0.04f),
            )
            // Emerald-gold cut gems on left, right, bottom edges
            listOf(
                Offset(w * 0.5f, h - half),
                Offset(half, h * 0.5f),
                Offset(w - half, h * 0.5f),
            ).forEach { pos ->
                drawDiamondMarker(
                    center = pos,
                    rx = 3.4.dp.toPx(),
                    ry = 3.4.dp.toPx(),
                    fillColor = Color(0xFF28E09E).copy(alpha = alphaScale),
                    strokeColor = Color(0xFFFFE57F).copy(alpha = alphaScale),
                    strokeWidthPx = 1.0.dp.toPx(),
                )
            }
        }
    }
}

@Composable
fun LevelBadge(
    level: Int,
    tier: PlayerTier,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val tierColor = tier.color()
    if (compact) {
        val borderWidth = when (tier) {
            PlayerTier.BRONZE -> 1.25.dp
            PlayerTier.SILVER -> 1.4.dp
            PlayerTier.GOLD -> 1.5.dp
            PlayerTier.PLATINUM -> 1.65.dp
            PlayerTier.DIAMOND -> 1.8.dp
            PlayerTier.LEGEND -> 2.0.dp
        }
        Surface(
            modifier = modifier,
            shape = CircleShape,
            color = lerp(MaterialTheme.colorScheme.secondaryContainer, tierColor, 0.14f),
            border = BorderStroke(borderWidth, tierCompactBorderBrush(tier)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = tierColor,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = appString(R.string.level_short, level),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    } else {
        val isPowerSave = rememberIsPowerSaveMode()
        val shimmerAngle = rememberLegendShimmerAngle(active = tier == PlayerTier.LEGEND && !isPowerSave)
        val coreGradient = tierCoreGradient(tier)
        val levelFontSize = if (level >= 100) 15.sp else 18.sp

        Box(
            modifier = modifier
                .size(58.dp)
                .drawBehind {
                    drawRankTierFrame(tier = tier, shimmerAngleDeg = shimmerAngle)
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(colors = coreGradient)),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = level.toString(),
                        color = Color.White,
                        fontSize = levelFontSize,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = levelFontSize,
                    )
                    Text(
                        text = "LVL",
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 9.sp,
                    )
                }
            }
        }
    }
}

@Composable
fun RankTierBadgeIcon(
    tier: PlayerTier,
    unlocked: Boolean,
    isCurrent: Boolean,
    modifier: Modifier = Modifier,
) {
    val isPowerSave = rememberIsPowerSaveMode()
    val shimmerAngle = rememberLegendShimmerAngle(
        active = tier == PlayerTier.LEGEND && unlocked && !isPowerSave,
    )
    val alphaScale = if (unlocked) 1f else 0.38f
    val coreGradient = tierCoreGradient(tier).map { it.copy(alpha = alphaScale) }

    Box(
        modifier = modifier
            .size(40.dp)
            .drawBehind {
                drawRankTierFrame(
                    tier = tier,
                    shimmerAngleDeg = shimmerAngle,
                    alphaScale = alphaScale,
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(colors = coreGradient)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (unlocked && !isCurrent) Icons.Rounded.Check else Icons.Rounded.Star,
                contentDescription = null,
                tint = Color.White.copy(alpha = if (unlocked) 1f else 0.85f),
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

@Composable
fun XpProgressBar(
    progress: LevelProgress,
    modifier: Modifier = Modifier,
    animatedFraction: Float = progress.progressFraction,
) {
    val colors = MaterialTheme.colorScheme
    val smoothFraction by animateFloatAsState(
        targetValue = animatedFraction.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 360f),
        label = "xpBarFraction",
    )
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "${appString(R.string.level_label, progress.level)} · ${tierLabel(progress.tier)}",
            color = colors.onSurface,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(9.dp)
                .clip(RoundedCornerShape(50))
                .background(colors.surfaceContainerHighest),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(smoothFraction)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(colors.primary),
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            Text(
                text = appString(
                    R.string.xp_progress_label,
                    progress.currentLevelXp,
                    progress.xpRequiredForNextLevel,
                ),
                color = colors.primary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
fun StreakPill(
    streak: Int,
    multiplier: Double,
    modifier: Modifier = Modifier,
) {
    val active = streak > 0
    val colors = MaterialTheme.colorScheme
    val palette = LocalSolitaireCardPalette.current
    val bgColor by animateColorAsState(
        targetValue = if (active) colors.tertiaryContainer else colors.surfaceContainerHigh,
        animationSpec = tween(durationMillis = 200),
        label = "streakBg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (active) colors.onTertiaryContainer else colors.onSurfaceVariant,
        animationSpec = tween(durationMillis = 200),
        label = "streakContent",
    )

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = bgColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.LocalFireDepartment,
                contentDescription = null,
                tint = if (active) palette.xpGold else colors.onSurfaceVariant,
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = streak.toString(),
                color = contentColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
            if (multiplier > 1.0) {
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "· ${formatMultiplier(multiplier)} XP",
                    color = contentColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
