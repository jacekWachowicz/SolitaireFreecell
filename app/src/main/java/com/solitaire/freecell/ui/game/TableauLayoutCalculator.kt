package com.solitaire.freecell.ui.game

import com.solitaire.freecell.domain.model.Card

data class TableauColumnLayout(
    val offsetsDp: List<Float>,
    val compressedIndices: Set<Int>,
)

object TableauLayoutCalculator {

    private const val MIN_COMPRESSED_STEP_DP = 5.5f

    fun idealStepDp(
        cardHeightDp: Float,
        isLandscape: Boolean,
    ): Float = if (isLandscape) {
        (cardHeightDp * 0.31f).coerceIn(18f, 26f)
    } else {
        (cardHeightDp * 0.30f).coerceIn(18f, 29f)
    }

    /**
     * Identifies card indices that lie strictly inside maximal descending alternating-color
     * tableau runs. Both the top anchor card of each sorted run and the bottom-most card of the run
     * remain outside this set so they stay readable when the column compresses.
     */
    fun findSortedRunInteriorIndices(cards: List<Card>): Set<Int> {
        if (cards.size < 3) return emptySet()
        val interior = mutableSetOf<Int>()
        var runStart = 0
        while (runStart < cards.lastIndex) {
            var runEnd = runStart
            while (runEnd < cards.lastIndex && cards[runEnd + 1].canStackOnTableau(cards[runEnd])) {
                runEnd++
            }
            if (runEnd - runStart >= 2) {
                for (idx in (runStart + 1) until runEnd) {
                    interior.add(idx)
                }
            }
            runStart = if (runEnd > runStart) runEnd else runStart + 1
        }
        return interior
    }

    fun computeColumnLayout(
        cards: List<Card>,
        cardHeightDp: Float,
        availableHeightDp: Float,
        isLandscape: Boolean,
        isExpanded: Boolean = false,
    ): TableauColumnLayout {
        if (cards.isEmpty()) return TableauColumnLayout(emptyList(), emptySet())
        if (cards.size == 1) return TableauColumnLayout(listOf(0f), emptySet())

        val idealStep = idealStepDp(cardHeightDp = cardHeightDp, isLandscape = isLandscape)
        val stepCount = cards.size - 1
        val availableStepSpace = (availableHeightDp - cardHeightDp - 4f)
            .coerceAtLeast(MIN_COMPRESSED_STEP_DP * stepCount)

        if (stepCount * idealStep <= availableStepSpace) {
            return TableauColumnLayout(
                offsetsDp = List(cards.size) { idx -> idx * idealStep },
                compressedIndices = emptySet(),
            )
        }

        val sortedInterior = findSortedRunInteriorIndices(cards)
        if (sortedInterior.isEmpty()) {
            val uniformStep = (availableStepSpace / stepCount).coerceAtLeast(MIN_COMPRESSED_STEP_DP)
            return TableauColumnLayout(
                offsetsDp = List(cards.size) { idx -> idx * uniformStep },
                compressedIndices = emptySet(),
            )
        }

        val allStepIndices = (0 until stepCount).toSet()
        val primaryIndices: Set<Int>
        val secondaryIndices: Set<Int>
        if (!isExpanded) {
            primaryIndices = allStepIndices - sortedInterior
            secondaryIndices = sortedInterior
        } else {
            primaryIndices = sortedInterior
            secondaryIndices = allStepIndices - sortedInterior
        }

        val pCount = primaryIndices.size
        val sCount = secondaryIndices.size
        val remainingForSecondary = availableStepSpace - pCount * idealStep

        val primaryStep: Float
        val secondaryStep: Float
        if (sCount == 0) {
            primaryStep = (availableStepSpace / pCount.coerceAtLeast(1)).coerceAtMost(idealStep)
            secondaryStep = idealStep
        } else if (remainingForSecondary >= sCount * MIN_COMPRESSED_STEP_DP) {
            primaryStep = idealStep
            secondaryStep = (remainingForSecondary / sCount).coerceAtMost(idealStep)
        } else {
            secondaryStep = MIN_COMPRESSED_STEP_DP
            primaryStep = ((availableStepSpace - sCount * MIN_COMPRESSED_STEP_DP) / pCount.coerceAtLeast(1))
                .coerceIn(MIN_COMPRESSED_STEP_DP, idealStep)
        }

        val offsets = FloatArray(cards.size)
        var y = 0f
        offsets[0] = 0f
        for (i in 0 until stepCount) {
            y += if (i in secondaryIndices) secondaryStep else primaryStep
            offsets[i + 1] = y
        }

        val actualCompressed = if (secondaryStep < idealStep - 1.5f) {
            secondaryIndices
        } else {
            emptySet()
        }

        return TableauColumnLayout(
            offsetsDp = offsets.toList(),
            compressedIndices = actualCompressed,
        )
    }
}
