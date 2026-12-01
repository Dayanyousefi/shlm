package com.example.data.local

import com.example.domain.CardBreakdown
import com.example.domain.DEFAULT_RULES
import com.example.domain.Game
import com.example.domain.GameStatus
import com.example.domain.InputMode
import com.example.domain.Round
import com.example.domain.ScoringRules
import com.example.domain.Team
import com.example.domain.TeamId
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

object EntityMappers {
  val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
  private val rulesAdapter = moshi.adapter(ScoringRules::class.java)
  private val breakdownAdapter = moshi.adapter(CardBreakdown::class.java)

  fun toDomain(wrapper: GameWithRounds): Game {
    val g = wrapper.game
    val rules =
      runCatching { rulesAdapter.fromJson(g.rulesJson) }.getOrNull() ?: DEFAULT_RULES
    val rounds =
      wrapper.rounds
        .sortedBy { it.roundNumber }
        .map { r ->
          val breakdown =
            r.cardBreakdownJson?.let { json ->
              runCatching { breakdownAdapter.fromJson(json) }.getOrNull()
            }
          Round(
            id = r.id,
            roundNumber = r.roundNumber,
            declaringTeam = runCatching { TeamId.valueOf(r.declaringTeam) }.getOrDefault(TeamId.A),
            bid = r.bid,
            actualScoreA = r.actualScoreA,
            actualScoreB = r.actualScoreB,
            recordedScoreA = r.recordedScoreA,
            recordedScoreB = r.recordedScoreB,
            inputMode = runCatching { InputMode.valueOf(r.inputMode) }.getOrDefault(InputMode.MANUAL),
            isYasa = r.isYasa,
            isShelem = r.isShelem,
            cardBreakdown = breakdown,
            createdAt = r.createdAt,
          )
        }

    return Game(
      id = g.id,
      teamA = Team(id = TeamId.A, name = g.teamAName, players = listOf(g.teamAPlayer1, g.teamAPlayer2)),
      teamB = Team(id = TeamId.B, name = g.teamBName, players = listOf(g.teamBPlayer1, g.teamBPlayer2)),
      targetScore = g.targetScore,
      rulesSnapshot = rules,
      rounds = rounds,
      status = runCatching { GameStatus.valueOf(g.status) }.getOrDefault(GameStatus.ACTIVE),
      winner = g.winner?.let { runCatching { TeamId.valueOf(it) }.getOrNull() },
      createdAt = g.createdAt,
      updatedAt = g.updatedAt,
    )
  }

  fun toEntities(game: Game): Pair<GameEntity, List<RoundEntity>> {
    val gameEntity =
      GameEntity(
        id = game.id,
        teamAName = game.teamA.name,
        teamAPlayer1 = game.teamA.players[0],
        teamAPlayer2 = game.teamA.players[1],
        teamBName = game.teamB.name,
        teamBPlayer1 = game.teamB.players[0],
        teamBPlayer2 = game.teamB.players[1],
        targetScore = game.targetScore,
        rulesJson = rulesAdapter.toJson(game.rulesSnapshot),
        status = game.status.name,
        winner = game.winner?.name,
        createdAt = game.createdAt,
        updatedAt = game.updatedAt,
      )

    val roundEntities =
      game.rounds.map { r ->
        RoundEntity(
          id = r.id,
          gameId = game.id,
          roundNumber = r.roundNumber,
          declaringTeam = r.declaringTeam.name,
          bid = r.bid,
          actualScoreA = r.actualScoreA,
          actualScoreB = r.actualScoreB,
          recordedScoreA = r.recordedScoreA,
          recordedScoreB = r.recordedScoreB,
          inputMode = r.inputMode.name,
          isYasa = r.isYasa,
          isShelem = r.isShelem,
          cardBreakdownJson = r.cardBreakdown?.let { breakdownAdapter.toJson(it) },
          createdAt = r.createdAt,
        )
      }

    return gameEntity to roundEntities
  }
}
