package com.example.engine

import com.example.domain.DEFAULT_RULES
import com.example.domain.ScoringCard
import com.example.domain.ScoringRules

data class KittyPointsResult(
  val cardPoints: Int,
  val trickPoints: Int,
  val totalPoints: Int,
  val isValid: Boolean,
  val errorMessage: String? = null,
)

/**
 * Calculates the point contribution of the four-card kitty (زمین).
 *
 * Under standard Shelem rules:
 * - Exactly 4 cards belong to the kitty.
 * - Kitty card points are awarded once to the declaring team (when enabled).
 * - The kitty counts as 1 scoring trick worth 5 points (when enabled).
 */
fun calculateKittyPoints(
  kittyScoringCards: List<ScoringCard>,
  kittyTotalCardCount: Int = DEFAULT_RULES.kittyCardsCount,
  rules: ScoringRules = DEFAULT_RULES,
): KittyPointsResult {
  if (kittyTotalCardCount != rules.kittyCardsCount) {
    return KittyPointsResult(
      cardPoints = 0,
      trickPoints = 0,
      totalPoints = 0,
      isValid = false,
      errorMessage = "تعداد کارت‌های زمین باید دقیقاً ${rules.kittyCardsCount} کارت باشد.",
    )
  }
  if (kittyScoringCards.size > kittyTotalCardCount) {
    return KittyPointsResult(
      cardPoints = 0,
      trickPoints = 0,
      totalPoints = 0,
      isValid = false,
      errorMessage = "تعداد کارت‌های امتیازی زمین نمی‌تواند بیشتر از ${kittyTotalCardCount} باشد.",
    )
  }
  if (!hasValidScoringDeckCounts(kittyScoringCards)) {
    return KittyPointsResult(
      cardPoints = 0,
      trickPoints = 0,
      totalPoints = 0,
      isValid = false,
      errorMessage = "کارت تکراری در زمین مجاز نیست.",
    )
  }

  val cardPoints =
    if (rules.kittyCardPointsAwardedToDeclarer) {
      calculateCardPoints(kittyScoringCards, rules)
    } else {
      0
    }

  val trickPoints =
    if (rules.kittyCountsAsOneTrick) {
      rules.pointsPerTrick
    } else {
      0
    }

  return KittyPointsResult(
    cardPoints = cardPoints,
    trickPoints = trickPoints,
    totalPoints = cardPoints + trickPoints,
    isValid = true,
  )
}
