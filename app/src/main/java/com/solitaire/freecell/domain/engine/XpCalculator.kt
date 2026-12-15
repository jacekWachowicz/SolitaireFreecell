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

    fun totalXpForLevel(level: Int): Long {
        if (level <= 1) return 0L
        val n = (level - 1).toLong()
        return n * (200L + (n - 1L) * 50L) / 2L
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

    fun singleRecordBonusXp(difficulty: Difficulty): Int = when (difficulty) {
        Difficulty.EASY -> 10
        Difficulty.MEDIUM -> 15
        Difficulty.HARD -> 25
        Difficulty.EXPERT -> 45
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
        val cleanElapsed = elapsedSeconds.coerceAtLeast(0L)
        val previousProgress = calculateLevelProgress(profile.totalXp)

        val currentDiffStats = profile.statsFor(difficulty)
        val nextDiffStreak = currentDiffStats.currentStreak + 1
        val multiplier = streakMultiplier(nextDiffStreak)

        val prevAvgTime = currentDiffStats.averageTimeSeconds
        val isBelowAvgTime = prevAvgTime != null && cleanElapsed < prevAvgTime
        val isNewBestTime = currentDiffStats.bestTimeSeconds != null && cleanElapsed < currentDiffStats.bestTimeSeconds
        val isNewFewestMoves = currentDiffStats.fewestMoves != null && moves < currentDiffStats.fewestMoves
        val brokenRecordsCount = (if (isNewBestTime) 1 else 0) + (if (isNewFewestMoves) 1 else 0)
        val recordBonus = brokenRecordsCount * singleRecordBonusXp(difficulty)

        val xpEarned = (difficulty.baseXp * multiplier).roundToInt() + recordBonus
        val newTotalXp = profile.totalXp + xpEarned
        val newProgress = calculateLevelProgress(newTotalXp)

        val updatedDiffStats = DifficultyStats(
            gamesPlayed = currentDiffStats.gamesPlayed + 1,
            gamesWon = currentDiffStats.gamesWon + 1,
            currentStreak = nextDiffStreak,
            bestStreak = maxOf(currentDiffStats.bestStreak, nextDiffStreak),
            bestTimeSeconds = currentDiffStats.bestTimeSeconds?.let { minOf(it, cleanElapsed) }
                ?: cleanElapsed,
            fewestMoves = currentDiffStats.fewestMoves?.let { minOf(it, moves) } ?: moves,
            highestScore = maxOf(currentDiffStats.highestScore, score),
            totalTimeSeconds = currentDiffStats.trackedTotalTimeSeconds + cleanElapsed,
            timedGamesCount = currentDiffStats.timedGamesCount + 1,
        )

        val updatedMap = profile.statsByDifficulty.toMutableMap().apply {
            put(difficulty, updatedDiffStats)
        }

        val maxCurrentStreak = updatedMap.values.maxOfOrNull { it.currentStreak } ?: 0
        val maxBestStreak = maxOf(profile.globalBestStreak, updatedDiffStats.bestStreak)

        val updatedProfile = profile.copy(
            totalXp = newTotalXp,
            globalCurrentStreak = maxCurrentStreak,
            globalBestStreak = maxBestStreak,
            totalGamesPlayed = profile.totalGamesPlayed + 1,
            totalGamesWon = profile.totalGamesWon + 1,
            totalTimeSeconds = updatedMap.values.sumOf { it.trackedTotalTimeSeconds },
            timedGamesCount = updatedMap.values.sumOf { it.timedGamesCount },
            statsByDifficulty = updatedMap,
        )

        val award = XpAward(
            difficulty = difficulty,
            baseXp = difficulty.baseXp,
            newStreak = nextDiffStreak,
            streakMultiplier = multiplier,
            totalXpEarned = xpEarned,
            previousLevel = previousProgress.level,
            newLevel = newProgress.level,
            leveledUp = newProgress.level > previousProgress.level,
            levelsGained = (newProgress.level - previousProgress.level).coerceAtLeast(0),
            recordBonusXp = recordBonus,
            beatBestTime = isNewBestTime,
            beatFewestMoves = isNewFewestMoves,
            belowAverageTime = isBelowAvgTime,
            previousAverageTimeSeconds = prevAvgTime,
        )
        return updatedProfile to award
    }

    fun recordLossOrAbandon(
        profile: PlayerProfile,
        difficulty: Difficulty,
        elapsedSeconds: Long = 0L,
    ): PlayerProfile {
        val cleanElapsed = elapsedSeconds.coerceAtLeast(0L)
        val currentDiffStats = profile.statsFor(difficulty)
        val timedDelta = if (cleanElapsed > 0L) 1 else 0
        val updatedDiffStats = currentDiffStats.copy(
            gamesPlayed = currentDiffStats.gamesPlayed + 1,
            currentStreak = 0,
            totalTimeSeconds = currentDiffStats.trackedTotalTimeSeconds + cleanElapsed,
            timedGamesCount = currentDiffStats.timedGamesCount + timedDelta,
        )
        val updatedMap = profile.statsByDifficulty.toMutableMap().apply {
            put(difficulty, updatedDiffStats)
        }
        val remainingMaxStreak = updatedMap.values.maxOfOrNull { it.currentStreak } ?: 0
        return profile.copy(
            globalCurrentStreak = remainingMaxStreak,
            totalGamesPlayed = profile.totalGamesPlayed + 1,
            totalTimeSeconds = updatedMap.values.sumOf { it.trackedTotalTimeSeconds },
            timedGamesCount = updatedMap.values.sumOf { it.timedGamesCount },
            statsByDifficulty = updatedMap,
        )
    }

    /**
     * Resets ONLY the current win streak for [difficulty] without counting a game played/won.
     * Used when the user solves an already-started deal with the debug solver.
     */
    fun resetDifficultyStreakOnly(
        profile: PlayerProfile,
        difficulty: Difficulty,
    ): PlayerProfile {
        val currentDiffStats = profile.statsFor(difficulty)
        if (currentDiffStats.currentStreak == 0) return profile
        val updatedMap = profile.statsByDifficulty.toMutableMap().apply {
            put(difficulty, currentDiffStats.copy(currentStreak = 0))
        }
        val remainingMaxStreak = updatedMap.values.maxOfOrNull { it.currentStreak } ?: 0
        return profile.copy(
            globalCurrentStreak = remainingMaxStreak,
            statsByDifficulty = updatedMap,
        )
    }

    fun recordAdditionalPlayTime(
        profile: PlayerProfile,
        difficulty: Difficulty,
        elapsedSeconds: Long,
    ): PlayerProfile {
        val cleanElapsed = elapsedSeconds.coerceAtLeast(0L)
        if (cleanElapsed == 0L) return profile
        val currentDiffStats = profile.statsFor(difficulty)
        val updatedDiffStats = currentDiffStats.copy(
            totalTimeSeconds = currentDiffStats.trackedTotalTimeSeconds + cleanElapsed,
            timedGamesCount = currentDiffStats.timedGamesCount.coerceAtLeast(1),
        )
        val updatedMap = profile.statsByDifficulty.toMutableMap().apply {
            put(difficulty, updatedDiffStats)
        }
        return profile.copy(
            totalTimeSeconds = updatedMap.values.sumOf { it.trackedTotalTimeSeconds },
            timedGamesCount = updatedMap.values.sumOf { it.timedGamesCount },
            statsByDifficulty = updatedMap,
        )
    }
}
