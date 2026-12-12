package com.solitaire.freecell

import com.solitaire.freecell.domain.engine.XpCalculator
import com.solitaire.freecell.domain.model.Difficulty
import com.solitaire.freecell.domain.model.PlayerProfile
import com.solitaire.freecell.domain.model.PlayerTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class XpCalculatorTest {

    @Test
    fun harderDifficultiesAwardMoreBaseXp() {
        assertTrue(Difficulty.EASY.baseXp < Difficulty.MEDIUM.baseXp)
        assertTrue(Difficulty.MEDIUM.baseXp < Difficulty.HARD.baseXp)
        assertTrue(Difficulty.HARD.baseXp < Difficulty.EXPERT.baseXp)
        assertEquals(50, Difficulty.EASY.baseXp)
        assertEquals(100, Difficulty.MEDIUM.baseXp)
        assertEquals(175, Difficulty.HARD.baseXp)
        assertEquals(300, Difficulty.EXPERT.baseXp)
    }

    @Test
    fun streakMultiplierScalesAndCapsAt3x() {
        assertEquals(1.0, XpCalculator.streakMultiplier(0), 0.001)
        assertEquals(1.0, XpCalculator.streakMultiplier(1), 0.001)
        assertEquals(1.25, XpCalculator.streakMultiplier(2), 0.001)
        assertEquals(1.50, XpCalculator.streakMultiplier(3), 0.001)
        assertEquals(1.75, XpCalculator.streakMultiplier(4), 0.001)
        assertEquals(2.00, XpCalculator.streakMultiplier(5), 0.001)
        assertEquals(2.10, XpCalculator.streakMultiplier(6), 0.001)
        assertEquals(3.00, XpCalculator.streakMultiplier(15), 0.001)
        assertEquals(3.00, XpCalculator.streakMultiplier(50), 0.001)
    }

    @Test
    fun levelUpAndTiersProgressCorrectlyIncludingMultiLevelJumps() {
        val lvl1 = XpCalculator.calculateLevelProgress(0L)
        assertEquals(1, lvl1.level)
        assertEquals(PlayerTier.BRONZE, lvl1.tier)
        assertEquals(100L, lvl1.xpRequiredForNextLevel)

        // Level 1 needs 100, Level 2 needs 150, Level 3 needs 200 -> 250 XP is exact start of Level 3
        val lvl3 = XpCalculator.calculateLevelProgress(250L)
        assertEquals(3, lvl3.level)
        assertEquals(0L, lvl3.currentLevelXp)
        assertEquals(200L, lvl3.xpRequiredForNextLevel)

        // Win on Expert with streak 0 -> 300 XP -> jumps from Level 1 straight to Level 3!
        val (p1, award1) = XpCalculator.recordWin(
            profile = PlayerProfile(),
            difficulty = Difficulty.EXPERT,
            elapsedSeconds = 180L,
            moves = 110,
            score = 520,
        )
        assertEquals(1, award1.previousLevel)
        assertEquals(3, award1.newLevel)
        assertTrue(award1.leveledUp)
        assertEquals(2, award1.levelsGained)
        assertEquals(300, award1.totalXpEarned)
        assertEquals(1, p1.globalCurrentStreak)

        // Second win on Expert -> streak 2 -> 1.25x -> 375 XP -> total 675 XP (Level 4: 100+150+200=450, remaining 225/250)
        val (p2, award2) = XpCalculator.recordWin(
            profile = p1,
            difficulty = Difficulty.EXPERT,
            elapsedSeconds = 150L,
            moves = 95,
            score = 520,
        )
        assertEquals(2, award2.newStreak)
        assertEquals(1.25, award2.streakMultiplier, 0.001)
        assertEquals(375, award2.totalXpEarned)
        assertEquals(4, award2.newLevel)
        assertEquals(675L, p2.totalXp)
        assertEquals(150L, p2.statsFor(Difficulty.EXPERT).bestTimeSeconds)
        assertEquals(95, p2.statsFor(Difficulty.EXPERT).fewestMoves)

        // Abandoning/losing resets current streaks while keeping bestStreak and XP
        val p3 = XpCalculator.recordLossOrAbandon(p2, Difficulty.MEDIUM)
        assertEquals(0, p3.globalCurrentStreak)
        assertEquals(2, p3.globalBestStreak)
        assertEquals(675L, p3.totalXp)
        assertEquals(3, p3.totalGamesPlayed)
        assertEquals(2, p3.totalGamesWon)
        assertEquals(0, p3.statsFor(Difficulty.MEDIUM).currentStreak)
        assertFalse(XpCalculator.tierForLevel(10) == PlayerTier.SILVER)
        assertEquals(PlayerTier.GOLD, XpCalculator.tierForLevel(10))
        assertEquals(PlayerTier.LEGEND, XpCalculator.tierForLevel(50))
    }
}
