package com.solitaire.freecell.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class Difficulty(
    val baseXp: Int,
    val stars: Int,
) {
    EASY(baseXp = 50, stars = 1),
    MEDIUM(baseXp = 100, stars = 2),
    HARD(baseXp = 175, stars = 3),
    EXPERT(baseXp = 300, stars = 4),
}
