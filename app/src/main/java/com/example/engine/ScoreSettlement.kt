package com.example.engine

import com.example.domain.CardBreakdown
import com.example.domain.DEFAULT_RULES
import com.example.domain.OpponentSettlementMode
import com.example.domain.ScoringCard
import com.example.domain.ScoringRules
import com.example.domain.TeamId

data class CardCalculationInput(
  val declaringTeam: TeamId,
  val teamACards: List<ScoringCard>,
  val teamBCards: List<ScoringCard>,
  val kittyScoringCards: List<ScoringCard>,
  val kittyTotalCardCount: Int = DEFAULT_RULES.kittyCardsCount,
  val teamATricks: Int,
  val teamBTricks: Int,
)

data class ActualScoresResult(
  val actualScoreA: Int,
  val actualScoreB: Int,
  val breakdown: CardBreakdown,
  val kittyResult: KittyPointsResult,
  val totalPoints: Int,
)

data class SettlementInput(
  val declaringTeam: TeamId,
  val bid: Int,
  val actualScoreA: Int,
  val actualScoreB: Int,
  val isYasa: Boolean = false,
  val isShelem: Boolean = false,
)

data class RecordedScoresResult(
  val success: Boolean,
  val declarerScore: Int,
  val opponentScore: Int,
  val recordedScoreA: Int,
  val recordedScoreB: Int,
)

/**
 * Computes actual captured scores for Team A and Team B from cards, tricks, and kitty.
 * Ensures kitty card points and the kitty trick are awarded strictly once to the declaring team
 * (when configured) without double-counting.
 */
fun calculateActualScores(
  input: CardCalculationInput,
  rules: ScoringRules = DEFAULT_RULES,
): ActualScoresResult {
  val teamACardPoints = calculateCardPoints(input.teamACards, rules)
  val teamBCardPoints = calculateCardPoints(input.teamBCards, rules)
  val teamATrickPoints = calculateTrickPoints(input.teamATricks.coerceAtLeast(0), rules)
  val teamBTrickPoints = calculateTrickPoints(input.teamBTricks.coerceAtLeast(0), rules)
  val kittyResult =
    calculateKittyPoints(
      kittyScoringCards = input.kittyScoringCards,
      kittyTotalCardCount = input.kittyTotalCardCount,
      rules = rules,
    )

  val kittyBonusA = if (input.declaringTeam == TeamId.A) kittyResult.totalPoints else 0
  val kittyBonusB = if (input.declaringTeam == TeamId.B) kittyResult.totalPoints else 0

  val actualScoreA = teamACardPoints + teamATrickPoints + kittyBonusA
  val actualScoreB = teamBCardPoints + teamBTrickPoints + kittyBonusB

  val breakdown =
    CardBreakdown(
      teamACards = input.teamACards,
      teamBCards = input.teamBCards,
      kittyScoringCards = input.kittyScoringCards,
      kittyTotalCardCount = input.kittyTotalCardCount,
      teamATricks = input.teamATricks,
      teamBTricks = input.teamBTricks,
      teamACardPoints = teamACardPoints,
      teamBCardPoints = teamBCardPoints,
      teamATrickPoints = teamATrickPoints,
      teamBTrickPoints = teamBTrickPoints,
      kittyCardPoints = kittyResult.cardPoints,
      kittyTrickPoints = kittyResult.trickPoints,
    )

  return ActualScoresResult(
    actualScoreA = actualScoreA,
    actualScoreB = actualScoreB,
    breakdown = breakdown,
    kittyResult = kittyResult,
    totalPoints = actualScoreA + actualScoreB,
  )
}

/**
 * Calculates opponent score under REMAINDER mode:
 * remaining points from totalPoints (165) after subtracting declarer's actual captured points.
 */
fun calculateConfiguredRemainder(
  declarerActualScore: Int,
  rules: ScoringRules = DEFAULT_RULES,
): Int {
  return (rules.totalPoints - declarerActualScore).coerceAtLeast(0)
}

/**
 * Settles a round into final recorded scores for Team A and Team B.
 *
 * Finalized default policies:
 * - Successful contract: declaring team records its ACTUAL captured score (not just the bid).
 * - Failed contract: declaring team records -bid.
 * - Yasa: follows normal failure settlement (-bid), never double penalty.
 * - Opponent settlement: ACTUAL records opponentActualScore; REMAINDER records totalPoints - declarerActualScore.
 */
fun calculateRecordedScores(
  input: SettlementInput,
  rules: ScoringRules = DEFAULT_RULES,
): RecordedScoresResult {
  val evaluation =
    evaluateContract(
      declaringTeam = input.declaringTeam,
      bid = input.bid,
      actualScoreA = input.actualScoreA,
      actualScoreB = input.actualScoreB,
      isYasa = input.isYasa,
      isShelem = input.isShelem,
      rules = rules,
    )

  val declarerScore =
    if (evaluation.success) {
      evaluation.declarerActualScore
    } else {
      -input.bid
    }

  val opponentScore =
    when (rules.opponentSettlementMode) {
      OpponentSettlementMode.ACTUAL -> evaluation.opponentActualScore
      OpponentSettlementMode.REMAINDER ->
        calculateConfiguredRemainder(
          declarerActualScore = evaluation.declarerActualScore,
          rules = rules,
        )
    }

  val recordedScoreA =
    if (input.declaringTeam == TeamId.A) declarerScore else opponentScore
  val recordedScoreB =
    if (input.declaringTeam == TeamId.B) declarerScore else opponentScore

  return RecordedScoresResult(
    success = evaluation.success,
    declarerScore = declarerScore,
    opponentScore = opponentScore,
    recordedScoreA = recordedScoreA,
    recordedScoreB = recordedScoreB,
  )
}
