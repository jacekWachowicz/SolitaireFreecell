package com.solitaire.freecell.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class PlayerTier(val minLevel: Int) {
    BRONZE(1),
    SILVER(5),
    GOLD(10),
    PLATINUM(20),
    DIAMOND(35),
    LEGEND(50),
}

@Serializable
data class DifficultyStats(
    val gamesPlayed: Int = 0,
    val gamesWon: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val bestTimeSeconds: Long? = null,
    val fewestMoves: Int? = null,
    val highestScore: Int = 0,
    val totalTimeSeconds: Long = 0L,
) {
    val winRatePercent: Int
        get() = if (gamesPlayed == 0) 0 else ((gamesWon * 100.0) / gamesPlayed).toInt()

    val effectiveTotalTimeSeconds: Long
        get() = if (totalTimeSeconds > 0L) totalTimeSeconds else (bestTimeSeconds ?: 0L)

    val averageTimeSeconds: Long?
        get() = if (gamesPlayed > 0 && effectiveTotalTimeSeconds > 0L) {
            effectiveTotalTimeSeconds / gamesPlayed
        } else {
            null
        }
}

@Serializable
data class PlayerProfile(
    val totalXp: Long = 0L,
    val globalCurrentStreak: Int = 0,
    val globalBestStreak: Int = 0,
    val totalGamesPlayed: Int = 0,
    val totalGamesWon: Int = 0,
    val totalTimeSeconds: Long = 0L,
    val statsByDifficulty: Map<Difficulty, DifficultyStats> = emptyMap(),
) {
    val overallWinRatePercent: Int
        get() = if (totalGamesPlayed == 0) 0 else ((totalGamesWon * 100.0) / totalGamesPlayed).toInt()

    val overallTotalTimeSeconds: Long
        get() {
            val summed = Difficulty.entries.sumOf { statsFor(it).effectiveTotalTimeSeconds }
            return maxOf(totalTimeSeconds, summed)
        }

    val overallAverageTimeSeconds: Long?
        get() = if (totalGamesPlayed > 0 && overallTotalTimeSeconds > 0L) {
            overallTotalTimeSeconds / totalGamesPlayed
        } else {
            null
        }

    fun statsFor(difficulty: Difficulty): DifficultyStats =
        statsByDifficulty[difficulty] ?: DifficultyStats()
}

data class LevelProgress(
    val level: Int,
    val tier: PlayerTier,
    val currentLevelXp: Long,
    val xpRequiredForNextLevel: Long,
    val totalXp: Long,
) {
    val progressFraction: Float
        get() = if (xpRequiredForNextLevel <= 0L) {
            1f
        } else {
            (currentLevelXp.toFloat() / xpRequiredForNextLevel.toFloat()).coerceIn(0f, 1f)
        }
}

data class XpAward(
    val difficulty: Difficulty,
    val baseXp: Int,
    val newStreak: Int,
    val streakMultiplier: Double,
    val totalXpEarned: Int,
    val previousLevel: Int,
    val newLevel: Int,
    val leveledUp: Boolean,
    val levelsGained: Int,
    val recordBonusXp: Int = 0,
    val beatBestTime: Boolean = false,
    val beatFewestMoves: Boolean = false,
    val belowAverageTime: Boolean = false,
    val previousAverageTimeSeconds: Long? = null,
)
