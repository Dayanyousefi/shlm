package com.example.engine

import com.example.domain.DEFAULT_RULES
import com.example.domain.ScoringRules
import com.example.domain.TeamId

data class ContractEvaluation(
  val success: Boolean,
  val declarerActualScore: Int,
  val opponentActualScore: Int,
)

/**
 * Evaluates whether the declaring team fulfilled its declared bid.
 *
 * - Yasa always fails the contract.
 * - Shelem requires capturing all points (165) when enabled.
 * - Standard success requires declarerActualScore >= bid.
 */
fun evaluateContract(
  declaringTeam: TeamId,
  bid: Int,
  actualScoreA: Int,
  actualScoreB: Int,
  isYasa: Boolean = false,
  isShelem: Boolean = false,
  rules: ScoringRules = DEFAULT_RULES,
): ContractEvaluation {
  val declarerActual = if (declaringTeam == TeamId.A) actualScoreA else actualScoreB
  val opponentActual = if (declaringTeam == TeamId.A) actualScoreB else actualScoreA

  val success =
    when {
      isYasa -> false
      isShelem -> declarerActual >= rules.totalPoints && declarerActual >= bid
      else -> declarerActual >= bid
    }

  return ContractEvaluation(
    success = success,
    declarerActualScore = declarerActual,
    opponentActualScore = opponentActual,
  )
}
