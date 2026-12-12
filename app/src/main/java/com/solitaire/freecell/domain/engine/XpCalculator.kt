package com.solitaire.freecell.domain.engine

import com.solitaire.freecell.domain.model.Difficulty
import com.solitaire.freecell.domain.model.DifficultyStats
import com.solitaire.freecell.domain.model.LevelProgress
import com.solitaire.freecell.domain.model.PlayerProfile
import com.solitaire.freecell.domain.model.PlayerTier
import com.solitaire.freecell.domain.model.XpAward
import kotlin.math.roundToInt

object XpCalculator {

    private const val MAX_STREAK_MULTIPLIER = 3.0

    fun streakMultiplier(streak: Int): Double = when {
        streak <= 1 -> 1.0
        streak <= 5 -> 1.0 + (streak - 1) * 0.25
        else -> (2.0 + (streak - 5) * 0.10).coerceAtMost(MAX_STREAK_MULTIPLIER)
    }

    fun xpRequiredForNextLevel(level: Int): Long {
        val clamped = level.coerceAtLeast(1)
        return 100L + (clamped - 1) * 50L
    }

    fun tierForLevel(level: Int): PlayerTier =
        PlayerTier.entries.lastOrNull { level >= it.minLevel } ?: PlayerTier.BRONZE

    fun calculateLevelProgress(totalXp: Long): LevelProgress {
        var remaining = totalXp.coerceAtLeast(0L)
        var level = 1
        while (true) {
            val needed = xpRequiredForNextLevel(level)
            if (remaining < needed) {
                return LevelProgress(
                    level = level,
                    tier = tierForLevel(level),
                    currentLevelXp = remaining,
                    xpRequiredForNextLevel = needed,
                    totalXp = totalXp.coerceAtLeast(0L),
                )
            }
            remaining -= needed
            level++
        }
    }

    fun calculateXpEarned(difficulty: Difficulty, streak: Int): Int {
        val multiplier = streakMultiplier(streak)
        return (difficulty.baseXp * multiplier).roundToInt()
    }

    fun recordWin(
        profile: PlayerProfile,
        difficulty: Difficulty,
        elapsedSeconds: Long,
        moves: Int,
        score: Int,
    ): Pair<PlayerProfile, XpAward> {
        val previousProgress = calculateLevelProgress(profile.totalXp)
        val newGlobalStreak = profile.globalCurrentStreak + 1
        val newGlobalBestStreak = maxOf(profile.globalBestStreak, newGlobalStreak)
        val multiplier = streakMultiplier(newGlobalStreak)
        val xpEarned = (difficulty.baseXp * multiplier).roundToInt()
        val newTotalXp = profile.totalXp + xpEarned
        val newProgress = calculateLevelProgress(newTotalXp)

        val currentDiffStats = profile.statsFor(difficulty)
        val nextDiffStreak = currentDiffStats.currentStreak + 1
        val updatedDiffStats = DifficultyStats(
            gamesPlayed = currentDiffStats.gamesPlayed + 1,
            gamesWon = currentDiffStats.gamesWon + 1,
            currentStreak = nextDiffStreak,
            bestStreak = maxOf(currentDiffStats.bestStreak, nextDiffStreak),
            bestTimeSeconds = currentDiffStats.bestTimeSeconds?.let { minOf(it, elapsedSeconds) }
                ?: elapsedSeconds,
            fewestMoves = currentDiffStats.fewestMoves?.let { minOf(it, moves) } ?: moves,
            highestScore = maxOf(currentDiffStats.highestScore, score),
        )

        val updatedMap = profile.statsByDifficulty.toMutableMap().apply {
            put(difficulty, updatedDiffStats)
        }

        val updatedProfile = profile.copy(
            totalXp = newTotalXp,
            globalCurrentStreak = newGlobalStreak,
            globalBestStreak = newGlobalBestStreak,
            totalGamesPlayed = profile.totalGamesPlayed + 1,
            totalGamesWon = profile.totalGamesWon + 1,
            statsByDifficulty = updatedMap,
        )

        val award = XpAward(
            difficulty = difficulty,
            baseXp = difficulty.baseXp,
            newStreak = newGlobalStreak,
            streakMultiplier = multiplier,
            totalXpEarned = xpEarned,
            previousLevel = previousProgress.level,
            newLevel = newProgress.level,
            leveledUp = newProgress.level > previousProgress.level,
            levelsGained = (newProgress.level - previousProgress.level).coerceAtLeast(0),
        )
        return updatedProfile to award
    }

    fun recordLossOrAbandon(
        profile: PlayerProfile,
        difficulty: Difficulty,
    ): PlayerProfile {
        val currentDiffStats = profile.statsFor(difficulty)
        val updatedDiffStats = currentDiffStats.copy(
            gamesPlayed = currentDiffStats.gamesPlayed + 1,
            currentStreak = 0,
        )
        val updatedMap = profile.statsByDifficulty.toMutableMap().apply {
            put(difficulty, updatedDiffStats)
        }
        return profile.copy(
            globalCurrentStreak = 0,
            totalGamesPlayed = profile.totalGamesPlayed + 1,
            statsByDifficulty = updatedMap,
        )
    }
}
