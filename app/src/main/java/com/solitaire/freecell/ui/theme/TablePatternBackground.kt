package com.solitaire.freecell.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
fun TablePatternBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalSolitaireCardPalette.current
    val isDark = LocalIsDarkTheme.current

    Box(
        modifier = modifier.background(palette.tableBrush()),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val tint = if (isDark) Color.White else Color.Black

            when (palette.themeId) {
                ThemeRegistry.THEME_CLASSIC_EMERALD -> {
                    // Fine organic diamond lattice (siatka rombów)
                    val step = 28.dp.toPx()
                    val half = step / 2f
                    val lineAlpha = if (isDark) 0.055f else 0.045f
                    val dotAlpha = if (isDark) 0.08f else 0.06f
                    val strokeW = 0.75.dp.toPx()

                    var y = -step
                    while (y < h + step) {
                        var x = -step
                        while (x < w + step) {
                            val path = Path().apply {
                                moveTo(x + half, y)
                                lineTo(x + step, y + half)
                                lineTo(x + half, y + step)
                                lineTo(x, y + half)
                                close()
                            }
                            drawPath(
                                path = path,
                                color = tint.copy(alpha = lineAlpha),
                                style = Stroke(width = strokeW),
                            )
                            drawCircle(
                                color = tint.copy(alpha = dotAlpha),
                                radius = 1.1.dp.toPx(),
                                center = Offset(x + half, y),
                            )
                            x += step
                        }
                        y += step
                    }
                }

                ThemeRegistry.THEME_MIDNIGHT_OCEAN -> {
                    // Subtle overlapping wave arcs
                    val stepX = 36.dp.toPx()
                    val stepY = 20.dp.toPx()
                    val arcAlpha = if (isDark) 0.055f else 0.045f
                    val strokeW = 0.8.dp.toPx()

                    var row = 0
                    var y = -stepY
                    while (y < h + stepY * 2) {
                        val offsetX = if (row % 2 == 0) 0f else stepX / 2f
                        var x = -stepX + offsetX
                        while (x < w + stepX) {
                            drawArc(
                                color = tint.copy(alpha = arcAlpha),
                                startAngle = 200f,
                                sweepAngle = 140f,
                                useCenter = false,
                                topLeft = Offset(x, y),
                                size = Size(stepX, stepY * 1.4f),
                                style = Stroke(width = strokeW),
                            )
                            x += stepX
                        }
                        row++
                        y += stepY
                    }
                }

                ThemeRegistry.THEME_WARM_SAND -> {
                    // Delicate woven linen / herringbone cross-hatch
                    val step = 18.dp.toPx()
                    val strokeW = 0.65.dp.toPx()
                    val alpha = if (isDark) 0.045f else 0.04f

                    var x = -h
                    while (x < w + h) {
                        drawLine(
                            color = tint.copy(alpha = alpha),
                            start = Offset(x, 0f),
                            end = Offset(x + h * 0.6f, h),
                            strokeWidth = strokeW,
                        )
                        drawLine(
                            color = tint.copy(alpha = alpha * 0.8f),
                            start = Offset(x + h * 0.6f, 0f),
                            end = Offset(x, h),
                            strokeWidth = strokeW,
                        )
                        x += step
                    }
                }

                ThemeRegistry.THEME_AMOLED_MINIMAL -> {
                    // Precision micro-dot grid
                    val step = 22.dp.toPx()
                    val dotAlpha = if (isDark) 0.065f else 0.05f
                    val radius = 0.9.dp.toPx()

                    var y = step / 2f
                    while (y < h) {
                        var x = step / 2f
                        while (x < w) {
                            drawCircle(
                                color = tint.copy(alpha = dotAlpha),
                                radius = radius,
                                center = Offset(x, y),
                            )
                            x += step
                        }
                        y += step
                    }
                }

                else -> {
                    // Material You: soft staggered organic micro-dots
                    val step = 24.dp.toPx()
                    val dotAlpha = if (isDark) 0.085f else 0.075f
                    val radius = 1.25.dp.toPx()
                    var row = 0
                    var y = step / 2f
                    while (y < h) {
                        var x = if (row % 2 == 0) step / 2f else step
                        while (x < w) {
                            drawCircle(
                                color = tint.copy(alpha = dotAlpha),
                                radius = radius,
                                center = Offset(x, y),
                            )
                            x += step
                        }
                        row++
                        y += step
                    }
                }
            }
        }
        content()
    }
}
