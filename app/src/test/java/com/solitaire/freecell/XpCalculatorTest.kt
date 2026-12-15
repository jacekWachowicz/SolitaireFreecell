package com.solitaire.freecell

import com.solitaire.freecell.domain.engine.XpCalculator
import com.solitaire.freecell.domain.model.Difficulty
import com.solitaire.freecell.domain.model.DifficultyStats
import com.solitaire.freecell.domain.model.PlayerProfile
import com.solitaire.freecell.domain.model.PlayerTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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

        // Second win on Expert -> streak 2 -> 1.25x (375 XP) + 2 broken records (2 * 45 = 90 XP) = 465 XP
        // Total = 300 + 465 = 765 XP -> Level 5 (100+150+200+250=700, remaining 65/300)
        val (p2, award2) = XpCalculator.recordWin(
            profile = p1,
            difficulty = Difficulty.EXPERT,
            elapsedSeconds = 150L,
            moves = 95,
            score = 520,
        )
        assertEquals(2, award2.newStreak)
        assertEquals(1.25, award2.streakMultiplier, 0.001)
        assertTrue(award2.beatBestTime)
        assertTrue(award2.beatFewestMoves)
        assertTrue(award2.belowAverageTime)
        assertEquals(90, award2.recordBonusXp)
        assertEquals(465, award2.totalXpEarned)
        assertEquals(5, award2.newLevel)
        assertEquals(765L, p2.totalXp)
        assertEquals(150L, p2.statsFor(Difficulty.EXPERT).bestTimeSeconds)
        assertEquals(95, p2.statsFor(Difficulty.EXPERT).fewestMoves)

        // Abandoning/losing on MEDIUM resets ONLY MEDIUM streak while keeping EXPERT streak & XP intact
        val p3 = XpCalculator.recordLossOrAbandon(p2, Difficulty.MEDIUM, elapsedSeconds = 60L)
        assertEquals(2, p3.statsFor(Difficulty.EXPERT).currentStreak)
        assertEquals(2, p3.globalBestStreak)
        assertEquals(765L, p3.totalXp)
        assertEquals(3, p3.totalGamesPlayed)
        assertEquals(2, p3.totalGamesWon)
        assertEquals(390L, p3.overallTotalTimeSeconds)
        assertEquals(130L, p3.overallAverageTimeSeconds)
        assertEquals(0, p3.statsFor(Difficulty.MEDIUM).currentStreak)
        assertEquals(PlayerTier.BRONZE, XpCalculator.tierForLevel(9))
        assertEquals(PlayerTier.SILVER, XpCalculator.tierForLevel(10))
        assertEquals(PlayerTier.GOLD, XpCalculator.tierForLevel(25))
        assertEquals(PlayerTier.PLATINUM, XpCalculator.tierForLevel(45))
        assertEquals(PlayerTier.DIAMOND, XpCalculator.tierForLevel(70))
        assertEquals(PlayerTier.LEGEND, XpCalculator.tierForLevel(100))
    }

    @Test
    fun belowAverageTimeShowsWithoutBonusAndTotalTimeTracksAcrossGames() {
        val (p1, firstAward) = XpCalculator.recordWin(
            profile = PlayerProfile(),
            difficulty = Difficulty.MEDIUM,
            elapsedSeconds = 100L,
            moves = 70,
            score = 520,
        )
        assertFalse(firstAward.beatBestTime)
        assertFalse(firstAward.beatFewestMoves)
        assertFalse(firstAward.belowAverageTime)
        assertEquals(0, firstAward.recordBonusXp)

        // Record a slow abandoned game (500s) so average becomes (100+500)/2 = 300s while best remains 100s
        val p2 = XpCalculator.recordLossOrAbandon(p1, Difficulty.MEDIUM, elapsedSeconds = 500L)
        assertEquals(600L, p2.statsFor(Difficulty.MEDIUM).totalTimeSeconds)
        assertEquals(300L, p2.statsFor(Difficulty.MEDIUM).averageTimeSeconds)

        // Win in 200s (> 100s best time, < 300s average) with 90 moves (> 70 fewest moves) -> below average, 0 record bonus
        val (p3, award3) = XpCalculator.recordWin(
            profile = p2,
            difficulty = Difficulty.MEDIUM,
            elapsedSeconds = 200L,
            moves = 90,
            score = 520,
        )
        assertFalse(award3.beatBestTime)
        assertFalse(award3.beatFewestMoves)
        assertTrue(award3.belowAverageTime)
        assertEquals(300L, award3.previousAverageTimeSeconds)
        assertEquals(0, award3.recordBonusXp)
        assertEquals(Difficulty.MEDIUM.baseXp, award3.totalXpEarned)
        assertEquals(800L, p3.overallTotalTimeSeconds)
    }

    @Test
    fun legacyUntimedGamesAndBestTimeDoNotSkewTotalOrAverageTime() {
        val legacyProfile = PlayerProfile(
            totalGamesPlayed = 25,
            totalGamesWon = 18,
            totalTimeSeconds = 420L,
            timedGamesCount = 0,
            statsByDifficulty = mapOf(
                Difficulty.MEDIUM to DifficultyStats(
                    gamesPlayed = 20,
                    gamesWon = 15,
                    bestTimeSeconds = 180L,
                    fewestMoves = 63,
                    totalTimeSeconds = 180L,
                    timedGamesCount = 0,
                ),
                Difficulty.HARD to DifficultyStats(
                    gamesPlayed = 5,
                    gamesWon = 3,
                    bestTimeSeconds = 240L,
                    timedGamesCount = 0,
                ),
            ),
        )

        assertEquals(0L, legacyProfile.overallTotalTimeSeconds)
        assertNull(legacyProfile.overallAverageTimeSeconds)
        assertNull(legacyProfile.statsFor(Difficulty.MEDIUM).averageTimeSeconds)
        assertNull(legacyProfile.statsFor(Difficulty.HARD).averageTimeSeconds)

        val (afterWin1, award1) = XpCalculator.recordWin(
            profile = legacyProfile,
            difficulty = Difficulty.MEDIUM,
            elapsedSeconds = 400L,
            moves = 80,
            score = 1200,
        )
        assertEquals(1, afterWin1.statsFor(Difficulty.MEDIUM).timedGamesCount)
        assertEquals(400L, afterWin1.statsFor(Difficulty.MEDIUM).averageTimeSeconds)
        assertEquals(400L, afterWin1.overallTotalTimeSeconds)
        assertEquals(400L, afterWin1.overallAverageTimeSeconds)
        assertFalse(award1.belowAverageTime)
        assertNull(award1.previousAverageTimeSeconds)

        val (afterWin2, award2) = XpCalculator.recordWin(
            profile = afterWin1,
            difficulty = Difficulty.MEDIUM,
            elapsedSeconds = 200L,
            moves = 70,
            score = 1300,
        )
        assertEquals(2, afterWin2.statsFor(Difficulty.MEDIUM).timedGamesCount)
        assertEquals(300L, afterWin2.statsFor(Difficulty.MEDIUM).averageTimeSeconds)
        assertEquals(600L, afterWin2.overallTotalTimeSeconds)
        assertEquals(300L, afterWin2.overallAverageTimeSeconds)
        assertTrue(award2.belowAverageTime)
        assertEquals(400L, award2.previousAverageTimeSeconds)
    }

    @Test
    fun totalXpForLevelMatchesCalculateLevelProgressBoundariesAndInfiniteScaling() {
        for (lvl in listOf(1, 2, 10, 25, 45, 70, 100, 150, 250)) {
            val thresholdXp = XpCalculator.totalXpForLevel(lvl)
            val atThreshold = XpCalculator.calculateLevelProgress(thresholdXp)
            assertEquals("Level at $thresholdXp XP", lvl, atThreshold.level)
            assertEquals("Current level XP at $thresholdXp", 0L, atThreshold.currentLevelXp)
            if (lvl > 1) {
                val belowThreshold = XpCalculator.calculateLevelProgress(thresholdXp - 1)
                assertEquals("Level just below level $lvl", lvl - 1, belowThreshold.level)
                assertTrue(
                    "Each level must take strictly more XP than previous",
                    XpCalculator.xpRequiredForNextLevel(lvl) > XpCalculator.xpRequiredForNextLevel(lvl - 1),
                )
            }
        }
    }

    @Test
    fun winStreaksAndMultipliersAreIsolatedPerDifficulty() {
        var profile = PlayerProfile()
        // Win 3 Easy games in a row -> Easy streak = 3 (1.5x)
        repeat(3) { idx ->
            val (next, award) = XpCalculator.recordWin(
                profile = profile,
                difficulty = Difficulty.EASY,
                elapsedSeconds = 90L,
                moves = 60,
                score = 500,
            )
            profile = next
            assertEquals(idx + 1, award.newStreak)
        }
        assertEquals(3, profile.statsFor(Difficulty.EASY).currentStreak)
        assertEquals(0, profile.statsFor(Difficulty.EXPERT).currentStreak)

        // Switching to Expert must NOT inherit Easy's streak -> streak starts at 1 (1.0x = 300 XP)
        val (afterExpertWin, expertAward) = XpCalculator.recordWin(
            profile = profile,
            difficulty = Difficulty.EXPERT,
            elapsedSeconds = 200L,
            moves = 110,
            score = 600,
        )
        assertEquals(1, expertAward.newStreak)
        assertEquals(1.0, expertAward.streakMultiplier, 0.001)
        assertEquals(300, expertAward.totalXpEarned)
        assertEquals(3, afterExpertWin.statsFor(Difficulty.EASY).currentStreak)
        assertEquals(1, afterExpertWin.statsFor(Difficulty.EXPERT).currentStreak)

        // Losing on Easy resets Easy's streak without affecting Expert's streak
        val afterEasyLoss = XpCalculator.recordLossOrAbandon(afterExpertWin, Difficulty.EASY, 45L)
        assertEquals(0, afterEasyLoss.statsFor(Difficulty.EASY).currentStreak)
        assertEquals(1, afterEasyLoss.statsFor(Difficulty.EXPERT).currentStreak)
    }

    @Test
    fun resetDifficultyStreakOnlyDoesNotAlterGamesCountOrOtherStreaks() {
        var profile = PlayerProfile()
        val (p1, _) = XpCalculator.recordWin(profile, Difficulty.EASY, 50L, 40, 500)
        val (p2, _) = XpCalculator.recordWin(p1, Difficulty.EASY, 55L, 42, 500)
        val (p3, _) = XpCalculator.recordWin(p2, Difficulty.HARD, 120L, 80, 600)

        val reset = XpCalculator.resetDifficultyStreakOnly(p3, Difficulty.EASY)
        assertEquals(0, reset.statsFor(Difficulty.EASY).currentStreak)
        assertEquals(2, reset.statsFor(Difficulty.EASY).bestStreak)
        assertEquals(2, reset.statsFor(Difficulty.EASY).gamesPlayed)
        assertEquals(2, reset.statsFor(Difficulty.EASY).gamesWon)
        assertEquals(1, reset.statsFor(Difficulty.HARD).currentStreak)
        assertEquals(p3.totalXp, reset.totalXp)
        assertEquals(p3.totalGamesPlayed, reset.totalGamesPlayed)
        assertEquals(p3.totalGamesWon, reset.totalGamesWon)
    }
}
