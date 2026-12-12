package com.solitaire.freecell.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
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
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val tint = if (isDark) Color.White else Color.Black

                    when (palette.themeId) {
                        ThemeRegistry.THEME_CLASSIC_EMERALD -> {
                            val step = 28.dp.toPx()
                            val half = step / 2f
                            val dotR = 1.1.dp.toPx()
                            val strokeW = 0.75.dp.toPx()
                            val lineColor = tint.copy(alpha = if (isDark) 0.055f else 0.045f)
                            val dotColor = tint.copy(alpha = if (isDark) 0.08f else 0.06f)

                            val latticePath = Path()
                            val dotsPath = Path()
                            var y = -step
                            while (y < h + step) {
                                var x = -step
                                while (x < w + step) {
                                    latticePath.moveTo(x + half, y)
                                    latticePath.lineTo(x + step, y + half)
                                    latticePath.lineTo(x + half, y + step)
                                    latticePath.lineTo(x, y + half)
                                    latticePath.close()
                                    dotsPath.addOval(Rect(center = Offset(x + half, y), radius = dotR))
                                    x += step
                                }
                                y += step
                            }
                            onDrawBehind {
                                drawPath(path = latticePath, color = lineColor, style = Stroke(width = strokeW))
                                drawPath(path = dotsPath, color = dotColor)
                            }
                        }

                        ThemeRegistry.THEME_MIDNIGHT_OCEAN -> {
                            val stepX = 36.dp.toPx()
                            val stepY = 20.dp.toPx()
                            val arcH = stepY * 1.4f
                            val strokeW = 0.8.dp.toPx()
                            val arcColor = tint.copy(alpha = if (isDark) 0.055f else 0.045f)

                            val wavePath = Path()
                            var row = 0
                            var y = -stepY
                            while (y < h + stepY * 2) {
                                val offsetX = if (row % 2 == 0) 0f else stepX / 2f
                                var x = -stepX + offsetX
                                while (x < w + stepX) {
                                    wavePath.addArc(
                                        oval = Rect(x, y, x + stepX, y + arcH),
                                        startAngleDegrees = 200f,
                                        sweepAngleDegrees = 140f,
                                    )
                                    x += stepX
                                }
                                row++
                                y += stepY
                            }
                            onDrawBehind {
                                drawPath(path = wavePath, color = arcColor, style = Stroke(width = strokeW))
                            }
                        }

                        ThemeRegistry.THEME_WARM_SAND -> {
                            val step = 18.dp.toPx()
                            val strokeW = 0.65.dp.toPx()
                            val alpha = if (isDark) 0.045f else 0.04f
                            val colorA = tint.copy(alpha = alpha)
                            val colorB = tint.copy(alpha = alpha * 0.8f)

                            val pathA = Path()
                            val pathB = Path()
                            var x = -h
                            while (x < w + h) {
                                pathA.moveTo(x, 0f)
                                pathA.lineTo(x + h * 0.6f, h)
                                pathB.moveTo(x + h * 0.6f, 0f)
                                pathB.lineTo(x, h)
                                x += step
                            }
                            onDrawBehind {
                                drawPath(path = pathA, color = colorA, style = Stroke(width = strokeW))
                                drawPath(path = pathB, color = colorB, style = Stroke(width = strokeW))
                            }
                        }

                        ThemeRegistry.THEME_AMOLED_MINIMAL -> {
                            val step = 22.dp.toPx()
                            val radius = 0.9.dp.toPx()
                            val dotColor = tint.copy(alpha = if (isDark) 0.065f else 0.05f)
                            val dotsPath = Path()

                            var y = step / 2f
                            while (y < h) {
                                var x = step / 2f
                                while (x < w) {
                                    dotsPath.addOval(Rect(center = Offset(x, y), radius = radius))
                                    x += step
                                }
                                y += step
                            }
                            onDrawBehind {
                                drawPath(path = dotsPath, color = dotColor)
                            }
                        }

                        else -> {
                            val step = 24.dp.toPx()
                            val radius = 1.25.dp.toPx()
                            val dotColor = tint.copy(alpha = if (isDark) 0.085f else 0.075f)
                            val dotsPath = Path()

                            var row = 0
                            var y = step / 2f
                            while (y < h) {
                                var x = if (row % 2 == 0) step / 2f else step
                                while (x < w) {
                                    dotsPath.addOval(Rect(center = Offset(x, y), radius = radius))
                                    x += step
                                }
                                row++
                                y += step
                            }
                            onDrawBehind {
                                drawPath(path = dotsPath, color = dotColor)
                            }
                        }
                    }
                },
        )
        content()
    }
}
