package com.solitaire.freecell

import com.solitaire.freecell.ui.components.CARD_ASPECT_RATIO
import com.solitaire.freecell.ui.game.TableauLayoutCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TableauLayoutCalculatorTest {

    @Test
    fun landscapeBoardShrinksAsMaxColumnGrowsAndFitsWithFullReadableStep() {
        val widthDp = 820f
        val heightDp = 330f
        val w7 = TableauLayoutCalculator.computeLandscapeCardWidthDp(
            maxWidthDp = widthDp,
            maxHeightDp = heightDp,
            maxColumnCards = 7,
            aspectRatio = CARD_ASPECT_RATIO,
        )
        val w11 = TableauLayoutCalculator.computeLandscapeCardWidthDp(
            maxWidthDp = widthDp,
            maxHeightDp = heightDp,
            maxColumnCards = 11,
            aspectRatio = CARD_ASPECT_RATIO,
        )
        val w14 = TableauLayoutCalculator.computeLandscapeCardWidthDp(
            maxWidthDp = widthDp,
            maxHeightDp = heightDp,
            maxColumnCards = 14,
            aspectRatio = CARD_ASPECT_RATIO,
        )

        assertTrue("11-card column should shrink board below 7-card column", w11 < w7)
        assertTrue("14-card column should shrink board below 11-card column", w14 < w11)

        for ((k, cardW) in listOf(7 to w7, 11 to w11, 14 to w14)) {
            val cardH = cardW / CARD_ASPECT_RATIO
            val availableTableauH = heightDp - cardH - 8f
            val step = TableauLayoutCalculator.computeTableauStepDp(
                columnSize = k,
                cardHeightDp = cardH,
                availableHeightDp = availableTableauH,
                isLandscape = true,
            )
            assertEquals(
                "Step for $k cards should keep full LANDSCAPE_OVERLAP_RATIO readability",
                cardH * TableauLayoutCalculator.LANDSCAPE_OVERLAP_RATIO,
                step,
                0.05f,
            )
            val columnBottom = cardH + (k - 1) * step
            assertTrue(
                "Total height for $k cards ($columnBottom) must fit inside availableTableauH ($availableTableauH)",
                columnBottom <= availableTableauH + 0.1f,
            )
        }
    }

    @Test
    fun landscapeBoardExpandsBackWhenColumnsBecomeShorter() {
        val widthDp = 820f
        val heightDp = 340f
        val w13 = TableauLayoutCalculator.computeLandscapeCardWidthDp(
            maxWidthDp = widthDp,
            maxHeightDp = heightDp,
            maxColumnCards = 13,
            aspectRatio = CARD_ASPECT_RATIO,
        )
        val w6 = TableauLayoutCalculator.computeLandscapeCardWidthDp(
            maxWidthDp = widthDp,
            maxHeightDp = heightDp,
            maxColumnCards = 6,
            aspectRatio = CARD_ASPECT_RATIO,
        )
        assertTrue("Board should enlarge again when max column drops from 13 to 6", w6 > w13)
    }
}
