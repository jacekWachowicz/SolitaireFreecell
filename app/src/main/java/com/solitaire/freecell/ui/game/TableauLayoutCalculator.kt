package com.solitaire.freecell.ui.game

object TableauLayoutCalculator {

    const val LANDSCAPE_OVERLAP_RATIO = 0.34f

    /**
     * Computes the largest card width (dp) in landscape mode that fits the top row
     * (FreeCells / Foundations), divider, and the tallest tableau column with full
     * readable overlap so no card is obscured.
     */
    fun computeLandscapeCardWidthDp(
        maxWidthDp: Float,
        maxHeightDp: Float,
        maxColumnCards: Int,
        aspectRatio: Float,
        topDividerSpaceDp: Float = 9f,
        overlapRatio: Float = LANDSCAPE_OVERLAP_RATIO,
    ): Float {
        val k = maxColumnCards.coerceAtLeast(1)
        val usableHeight = (maxHeightDp - topDividerSpaceDp - 4f).coerceAtLeast(48f)
        val heightFactor = 2f + (k - 1) * overlapRatio
        val maxCardHByHeight = usableHeight / heightFactor
        // 8 cards + 6 * (0.10 * w) + 1 * (0.20 * w) = 8.8 * w
        val maxCardWByWidth = (maxWidthDp / 8.8f).coerceAtLeast(22f)
        val maxCardHByWidth = maxCardWByWidth / aspectRatio
        val capCardH = (maxHeightDp * 0.34f).coerceIn(56f, 110f)
        val targetCardH = minOf(maxCardHByHeight, maxCardHByWidth, capCardH).coerceIn(28f, 110f)
        return targetCardH * aspectRatio
    }

    fun computeTableauStepDp(
        columnSize: Int,
        cardHeightDp: Float,
        availableHeightDp: Float,
        isLandscape: Boolean,
    ): Float {
        val idealStep = if (isLandscape) {
            cardHeightDp * LANDSCAPE_OVERLAP_RATIO
        } else {
            (cardHeightDp * 0.30f).coerceIn(18f, 29f)
        }
        if (columnSize <= 1) return idealStep
        val minStep = if (isLandscape) (cardHeightDp * 0.24f).coerceAtLeast(6f) else 8f
        val maxStep = ((availableHeightDp - cardHeightDp - 4f) / (columnSize - 1))
            .coerceAtLeast(minStep)
        return minOf(idealStep, maxStep)
    }
}
