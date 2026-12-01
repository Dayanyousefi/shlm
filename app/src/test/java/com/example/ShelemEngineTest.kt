package com.example

import com.example.domain.DEFAULT_RULES
import com.example.domain.Game
import com.example.domain.GameStatus
import com.example.domain.InputMode
import com.example.domain.OpponentSettlementMode
import com.example.domain.ScoringCard
import com.example.domain.ScoringRank
import com.example.domain.Suit
import com.example.domain.Team
import com.example.domain.TeamId
import com.example.engine.ALL_SCORING_CARDS
import com.example.engine.CardCalculationInput
import com.example.engine.RoundValidationRequest
import com.example.engine.SettlementInput
import com.example.engine.ShelemEngine
import com.example.engine.calculateActualScores
import com.example.engine.calculateCardPoints
import com.example.engine.calculateKittyPoints
import com.example.engine.calculateMatchTotals
import com.example.engine.calculateRecordedScores
import com.example.engine.calculateTrickPoints
import com.example.engine.recalculateMatch
import com.example.engine.validateRound
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShelemEngineTest {

  @Test
  fun `card points - four aces equal 40, four tens equal 40, four fives equal 20, total 100`() {
    val aces = Suit.entries.map { ScoringCard(it, ScoringRank.ACE) }
    val tens = Suit.entries.map { ScoringCard(it, ScoringRank.TEN) }
    val fives = Suit.entries.map { ScoringCard(it, ScoringRank.FIVE) }

    assertEquals(40, calculateCardPoints(aces))
    assertEquals(40, calculateCardPoints(tens))
    assertEquals(20, calculateCardPoints(fives))
    assertEquals(0, DEFAULT_RULES.cardPoints.other)
    assertEquals(100, calculateCardPoints(ALL_SCORING_CARDS))
  }

  @Test
  fun `trick points - one trick equals 5, thirteen tricks equal 65, total round equals 165`() {
    assertEquals(5, calculateTrickPoints(1))
    assertEquals(65, calculateTrickPoints(13))
    assertEquals(165, calculateCardPoints(ALL_SCORING_CARDS) + calculateTrickPoints(13))
  }

  @Test
  fun `kitty - enforces 4 cards, awards card points once and 1 trick worth 5 once`() {
    val kittyCards =
      listOf(
        ScoringCard(Suit.SPADES, ScoringRank.ACE),
        ScoringCard(Suit.HEARTS, ScoringRank.FIVE),
      )
    val kittyResult = calculateKittyPoints(kittyCards, kittyTotalCardCount = 4)
    assertTrue(kittyResult.isValid)
    assertEquals(15, kittyResult.cardPoints)
    assertEquals(5, kittyResult.trickPoints)
    assertEquals(20, kittyResult.totalPoints)

    val invalidCountResult = calculateKittyPoints(kittyCards, kittyTotalCardCount = 3)
    assertFalse(invalidCountResult.isValid)

    val duplicateKittyCards =
      listOf(
        ScoringCard(Suit.SPADES, ScoringRank.ACE),
        ScoringCard(Suit.SPADES, ScoringRank.ACE),
      )
    val duplicateResult = calculateKittyPoints(duplicateKittyCards, kittyTotalCardCount = 4)
    assertFalse(duplicateResult.isValid)
  }

  @Test
  fun `card calculator - total equals 165 with no duplicate card or trick points`() {
    val teamACards =
      listOf(
        ScoringCard(Suit.SPADES, ScoringRank.ACE),
        ScoringCard(Suit.HEARTS, ScoringRank.ACE),
        ScoringCard(Suit.SPADES, ScoringRank.TEN),
        ScoringCard(Suit.HEARTS, ScoringRank.TEN),
        ScoringCard(Suit.CLUBS, ScoringRank.TEN),
        ScoringCard(Suit.SPADES, ScoringRank.FIVE),
      ) // 20 + 30 + 5 = 55
    val kittyCards =
      listOf(
        ScoringCard(Suit.DIAMONDS, ScoringRank.ACE),
        ScoringCard(Suit.DIAMONDS, ScoringRank.FIVE),
      ) // 15 + 5 trick = 20
    val teamBCards =
      ALL_SCORING_CARDS.filterNot { it in teamACards || it in kittyCards } // 30

    val cardInput =
      CardCalculationInput(
        declaringTeam = TeamId.A,
        teamACards = teamACards,
        teamBCards = teamBCards,
        kittyScoringCards = kittyCards,
        kittyTotalCardCount = 4,
        teamATricks = 8, // 40
        teamBTricks = 4, // 20 (plus 1 kitty trick = 13 total tricks)
      )

    val actual = calculateActualScores(cardInput)
    assertEquals(165, actual.totalPoints)
    assertEquals(55 + 40 + 20, actual.actualScoreA) // 115
    assertEquals(30 + 20, actual.actualScoreB) // 50

    val validation =
      validateRound(
        RoundValidationRequest(
          declaringTeam = TeamId.A,
          bid = 115,
          actualScoreA = actual.actualScoreA,
          actualScoreB = actual.actualScoreB,
          inputMode = InputMode.CARDS,
          cardInput = cardInput,
        ),
      )
    assertTrue(validation.isValid)
  }

  @Test
  fun `contract settlement - verifies all finalized default scoring policies`() {
    // 1. Bid 115, actual 120 -> +120 (never replaces actual with bid)
    val c1 =
      calculateRecordedScores(
        SettlementInput(TeamId.A, bid = 115, actualScoreA = 120, actualScoreB = 45),
      )
    assertTrue(c1.success)
    assertEquals(120, c1.recordedScoreA)
    assertEquals(45, c1.recordedScoreB)

    // 2. Bid 120, actual 120 -> +120
    val c2 =
      calculateRecordedScores(
        SettlementInput(TeamId.A, bid = 120, actualScoreA = 120, actualScoreB = 45),
      )
    assertTrue(c2.success)
    assertEquals(120, c2.recordedScoreA)

    // 3. Bid 120, actual 100 -> -120
    val c3 =
      calculateRecordedScores(
        SettlementInput(TeamId.A, bid = 120, actualScoreA = 100, actualScoreB = 65),
      )
    assertFalse(c3.success)
    assertEquals(-120, c3.recordedScoreA)
    assertEquals(65, c3.recordedScoreB)

    // 4. Bid 90, actual 85 -> -90
    val c4 =
      calculateRecordedScores(
        SettlementInput(TeamId.B, bid = 90, actualScoreA = 80, actualScoreB = 85),
      )
    assertFalse(c4.success)
    assertEquals(-90, c4.recordedScoreB)
    assertEquals(80, c4.recordedScoreA)

    // 5 & 6. Yasa with bid 120 -> -120 (never -240)
    val yasa =
      calculateRecordedScores(
        SettlementInput(
          TeamId.A,
          bid = 120,
          actualScoreA = 120,
          actualScoreB = 45,
          isYasa = true,
        ),
      )
    assertFalse(yasa.success)
    assertEquals(-120, yasa.recordedScoreA)
    assertNotEquals(-240, yasa.recordedScoreA)

    // 7. Opponent settlement in REMAINDER mode
    val remainderRules =
      DEFAULT_RULES.copy(opponentSettlementMode = OpponentSettlementMode.REMAINDER)
    val rem =
      calculateRecordedScores(
        SettlementInput(TeamId.A, bid = 120, actualScoreA = 130, actualScoreB = 35),
        rules = remainderRules,
      )
    assertEquals(130, rem.recordedScoreA)
    assertEquals(35, rem.recordedScoreB)
  }

  @Test
  fun `match - multiple rounds, negative scores, edit, delete, undo, and target winner`() {
    val r1 =
      ShelemEngine.createSettledRound(
          roundNumber = 1,
          declaringTeam = TeamId.A,
          bid = 120,
          actualScoreA = 100,
          actualScoreB = 65,
          inputMode = InputMode.MANUAL,
          isYasa = false,
          isShelem = false,
        )
        .getOrThrow() // A: -120, B: +65

    val r2 =
      ShelemEngine.createSettledRound(
          roundNumber = 2,
          declaringTeam = TeamId.B,
          bid = 115,
          actualScoreA = 30,
          actualScoreB = 135,
          inputMode = InputMode.MANUAL,
          isYasa = false,
          isShelem = false,
        )
        .getOrThrow() // A: +30, B: +135

    var game =
      Game(
        id = "g1",
        teamA = Team(TeamId.A, "الف", listOf("علی", "رضا")),
        teamB = Team(TeamId.B, "ب", listOf("سارا", "مریم")),
        targetScore = 200,
        rulesSnapshot = DEFAULT_RULES,
        rounds = listOf(r1, r2),
        status = GameStatus.ACTIVE,
        createdAt = 1000L,
        updatedAt = 1000L,
      )

    game = recalculateMatch(game)
    val totals1 = calculateMatchTotals(game.rounds, game.targetScore)
    assertEquals(-90, totals1.totalScoreA)
    assertEquals(200, totals1.totalScoreB)
    assertEquals(TeamId.B, totals1.winner)
    assertEquals(GameStatus.FINISHED, game.status)

    // Edit r1 so A wins it -> recalculates totals & clears B win
    val r1Edited =
      ShelemEngine.createSettledRound(
          roundNumber = 1,
          declaringTeam = TeamId.A,
          bid = 120,
          actualScoreA = 130,
          actualScoreB = 35,
          inputMode = InputMode.MANUAL,
          isYasa = false,
          isShelem = false,
          existingId = r1.id,
        )
        .getOrThrow()

    game = recalculateMatch(game.copy(rounds = listOf(r1Edited, r2)))
    val totals2 = calculateMatchTotals(game.rounds, game.targetScore)
    assertEquals(160, totals2.totalScoreA)
    assertEquals(170, totals2.totalScoreB)
    assertNull(totals2.winner)
    assertEquals(GameStatus.ACTIVE, game.status)

    // Undo / delete last round
    game = recalculateMatch(game.copy(rounds = game.rounds.dropLast(1)))
    val totals3 = calculateMatchTotals(game.rounds, game.targetScore)
    assertEquals(130, totals3.totalScoreA)
    assertEquals(35, totals3.totalScoreB)
    assertEquals(1, totals3.roundCount)
  }
}
