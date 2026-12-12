package com.solitaire.freecell.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class CardColor {
    RED,
    BLACK,
}

@Serializable
enum class Suit(
    val color: CardColor,
    val symbol: String,
    val emoji: String,
) {
    SPADES(CardColor.BLACK, "♠", "♠\uFE0F"),
    HEARTS(CardColor.RED, "♥", "♥\uFE0F"),
    CLUBS(CardColor.BLACK, "♣", "♣\uFE0F"),
    DIAMONDS(CardColor.RED, "♦", "♦\uFE0F"),
}

@Serializable
enum class Rank(
    val value: Int,
    val label: String,
) {
    ACE(1, "A"),
    TWO(2, "2"),
    THREE(3, "3"),
    FOUR(4, "4"),
    FIVE(5, "5"),
    SIX(6, "6"),
    SEVEN(7, "7"),
    EIGHT(8, "8"),
    NINE(9, "9"),
    TEN(10, "10"),
    JACK(11, "J"),
    QUEEN(12, "Q"),
    KING(13, "K");

    companion object {
        fun fromValue(value: Int): Rank = entries.first { it.value == value }
    }
}

@Serializable
data class Card(
    val suit: Suit,
    val rank: Rank,
) {
    val id: Int
        get() = suit.ordinal * 13 + (rank.value - 1)

    val color: CardColor
        get() = suit.color

    fun canStackOnTableau(target: Card): Boolean =
        color != target.color && rank.value == target.rank.value - 1

    fun canStackOnFoundation(top: Card?): Boolean =
        if (top == null) {
            rank == Rank.ACE
        } else {
            suit == top.suit && rank.value == top.rank.value + 1
        }

    override fun toString(): String = "${rank.label}${suit.symbol}"

    companion object {
        fun fullDeck(): List<Card> =
            Suit.entries.flatMap { suit ->
                Rank.entries.map { rank -> Card(suit, rank) }
            }
    }
}
