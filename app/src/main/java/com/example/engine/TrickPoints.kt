package com.example.engine

import com.example.domain.DEFAULT_RULES
import com.example.domain.ScoringRules

/**
 * Calculates points earned from captured tricks.
 * Standard rules award 5 points per trick across 13 tricks (65 points total).
 */
fun calculateTrickPoints(
  trickCount: Int,
  rules: ScoringRules = DEFAULT_RULES,
): Int {
  require(trickCount >= 0) { "تعداد دست‌ها نمی‌تواند منفی باشد." }
  return trickCount * rules.pointsPerTrick
}
