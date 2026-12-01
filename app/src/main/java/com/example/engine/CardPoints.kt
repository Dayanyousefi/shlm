package com.example.engine

import com.example.domain.DEFAULT_RULES
import com.example.domain.ScoringCard
import com.example.domain.ScoringRank
import com.example.domain.ScoringRules
import com.example.domain.Suit

/**
 * All 12 scoring cards in a standard 52-card Shelem deck (4 Aces, 4 Tens, 4 Fives).
 */
val ALL_SCORING_CARDS: List<ScoringCard> =
  Suit.entries.flatMap { suit ->
    ScoringRank.entries.map { rank -> ScoringCard(suit = suit, rank = rank) }
  }

/**
 * Calculates total card points for a collection of scoring cards using the provided rules.
 *
 * Ensures duplicate cards are not double-counted when validating deck integrity separately.
 */
fun calculateCardPoints(
  cards: List<ScoringCard>,
  rules: ScoringRules = DEFAULT_RULES,
): Int {
  return cards.sumOf { card ->
    when (card.rank) {
      ScoringRank.ACE -> rules.cardPoints.ace
      ScoringRank.TEN -> rules.cardPoints.ten
      ScoringRank.FIVE -> rules.cardPoints.five
    }
  }
}

/**
 * Returns true if the combined list of cards contains no duplicates and respects
 * the standard deck limit of at most 4 Aces, 4 Tens, and 4 Fives.
 */
fun hasValidScoringDeckCounts(allAssignedCards: List<ScoringCard>): Boolean {
  val uniqueIds = allAssignedCards.map { it.id }.toSet()
  if (uniqueIds.size != allAssignedCards.size) return false

  val aces = allAssignedCards.count { it.rank == ScoringRank.ACE }
  val tens = allAssignedCards.count { it.rank == ScoringRank.TEN }
  val fives = allAssignedCards.count { it.rank == ScoringRank.FIVE }

  return aces <= 4 && tens <= 4 && fives <= 4
}
