package com.example.engine

import com.example.domain.DEFAULT_RULES
import com.example.domain.Game
import com.example.domain.InputMode
import com.example.domain.Round
import com.example.domain.ScoringRules
import com.example.domain.TeamId
import java.util.UUID

/**
 * Central façade exposing unified round settlement and match calculation helpers
 * for both Manual Calculator and Card Calculator flows.
 */
object ShelemEngine {

  fun createSettledRound(
    roundNumber: Int,
    declaringTeam: TeamId,
    bid: Int,
    actualScoreA: Int,
    actualScoreB: Int,
    inputMode: InputMode,
    isYasa: Boolean,
    isShelem: Boolean,
    rules: ScoringRules = DEFAULT_RULES,
    cardInput: CardCalculationInput? = null,
    existingId: String? = null,
    createdAt: Long = System.currentTimeMillis(),
  ): Result<Round> {
    val validation =
      validateRound(
        request =
          RoundValidationRequest(
            declaringTeam = declaringTeam,
            bid = bid,
            actualScoreA = actualScoreA,
            actualScoreB = actualScoreB,
            isYasa = isYasa,
            isShelem = isShelem,
            inputMode = inputMode,
            cardInput = cardInput,
          ),
        rules = rules,
      )
    if (!validation.isValid) {
      return Result.failure(IllegalArgumentException(validation.errors.first()))
    }

    val breakdown =
      if (inputMode == InputMode.CARDS && cardInput != null) {
        calculateActualScores(cardInput, rules).breakdown
      } else {
        null
      }

    val settlement =
      calculateRecordedScores(
        input =
          SettlementInput(
            declaringTeam = declaringTeam,
            bid = bid,
            actualScoreA = actualScoreA,
            actualScoreB = actualScoreB,
            isYasa = isYasa,
            isShelem = isShelem,
          ),
        rules = rules,
      )

    return Result.success(
      Round(
        id = existingId ?: UUID.randomUUID().toString(),
        roundNumber = roundNumber,
        declaringTeam = declaringTeam,
        bid = bid,
        actualScoreA = actualScoreA,
        actualScoreB = actualScoreB,
        recordedScoreA = settlement.recordedScoreA,
        recordedScoreB = settlement.recordedScoreB,
        inputMode = inputMode,
        isYasa = isYasa,
        isShelem = isShelem,
        cardBreakdown = breakdown,
        createdAt = createdAt,
      ),
    )
  }

  fun totals(game: Game): MatchTotals = calculateMatchTotals(game.rounds, game.targetScore)
}
