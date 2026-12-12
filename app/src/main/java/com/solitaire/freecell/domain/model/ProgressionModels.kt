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
) {
    val winRatePercent: Int
        get() = if (gamesPlayed == 0) 0 else ((gamesWon * 100.0) / gamesPlayed).toInt()
}

@Serializable
data class PlayerProfile(
    val totalXp: Long = 0L,
    val globalCurrentStreak: Int = 0,
    val globalBestStreak: Int = 0,
    val totalGamesPlayed: Int = 0,
    val totalGamesWon: Int = 0,
    val statsByDifficulty: Map<Difficulty, DifficultyStats> = emptyMap(),
) {
    val overallWinRatePercent: Int
        get() = if (totalGamesPlayed == 0) 0 else ((totalGamesWon * 100.0) / totalGamesPlayed).toInt()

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
)
