package com.example.engine

import com.example.domain.Game
import com.example.domain.GameStatus
import com.example.domain.Round
import com.example.domain.TeamId

data class MatchTotals(
  val totalScoreA: Int,
  val totalScoreB: Int,
  val leader: TeamId?,
  val leadMargin: Int,
  val roundCount: Int,
  val winner: TeamId?,
)

data class PlayerStat(
  val playerName: String,
  val matchesPlayed: Int,
  val wins: Int,
  val winPercentage: Double,
  val averageTeamScore: Double,
)

data class BestMatchInfo(
  val gameId: String,
  val teamAName: String,
  val teamBName: String,
  val scoreA: Int,
  val scoreB: Int,
  val winningScore: Int,
)

data class HighestBidInfo(
  val bid: Int,
  val teamName: String,
  val actualScore: Int,
)

data class AppStatistics(
  val totalMatches: Int,
  val activeMatches: Int,
  val completedMatches: Int,
  val teamWinsMap: Map<String, Int>,
  val averageScore: Double,
  val bestMatch: BestMatchInfo?,
  val highestSuccessfulBid: HighestBidInfo?,
  val mostSuccessfulPlayer: PlayerStat?,
  val playerStats: List<PlayerStat>,
)

/**
 * Derives cumulative match totals, leader, and winner purely from saved rounds.
 * Winner requires reaching targetScore and holding a strict lead over the opponent.
 */
fun calculateMatchTotals(
  rounds: List<Round>,
  targetScore: Int,
): MatchTotals {
  var sumA = 0
  var sumB = 0
  for (round in rounds) {
    sumA += round.recordedScoreA
    sumB += round.recordedScoreB
  }

  val leader =
    when {
      sumA > sumB -> TeamId.A
      sumB > sumA -> TeamId.B
      else -> null
    }

  val leadMargin = kotlin.math.abs(sumA - sumB)

  val winner =
    when {
      sumA >= targetScore && sumA > sumB -> TeamId.A
      sumB >= targetScore && sumB > sumA -> TeamId.B
      else -> null
    }

  return MatchTotals(
    totalScoreA = sumA,
    totalScoreB = sumB,
    leader = leader,
    leadMargin = leadMargin,
    roundCount = rounds.size,
    winner = winner,
  )
}

/**
 * Normalizes round numbers sequentially and updates winner/status from derived round totals.
 * Preserves existing round recorded scores unless recalculateWithCurrentRules is explicitly requested.
 */
fun recalculateMatch(
  game: Game,
  nowMillis: Long = System.currentTimeMillis(),
  recalculateWithCurrentRules: Boolean = false,
  preserveManualFinish: Boolean = false,
): Game {
  val updatedRounds =
    game.rounds.mapIndexed { index, round ->
      val normalized = round.copy(roundNumber = index + 1)
      if (!recalculateWithCurrentRules) {
        normalized
      } else {
        val resettled =
          calculateRecordedScores(
            SettlementInput(
              declaringTeam = normalized.declaringTeam,
              bid = normalized.bid,
              actualScoreA = normalized.actualScoreA,
              actualScoreB = normalized.actualScoreB,
              isYasa = normalized.isYasa,
              isShelem = normalized.isShelem,
            ),
            rules = game.rulesSnapshot,
          )
        normalized.copy(
          recordedScoreA = resettled.recordedScoreA,
          recordedScoreB = resettled.recordedScoreB,
        )
      }
    }

  val totals = calculateMatchTotals(updatedRounds, game.targetScore)
  val newWinner =
    totals.winner
      ?: if (preserveManualFinish && game.status == GameStatus.FINISHED) {
        totals.leader
      } else {
        null
      }
  val newStatus =
    if (totals.winner != null || (preserveManualFinish && game.status == GameStatus.FINISHED)) {
      GameStatus.FINISHED
    } else {
      GameStatus.ACTIVE
    }

  return game.copy(
    rounds = updatedRounds,
    status = newStatus,
    winner = newWinner,
    updatedAt = nowMillis,
  )
}

/**
 * Computes comprehensive real-time statistics from all stored games.
 */
fun calculateStatistics(games: List<Game>): AppStatistics {
  val totalMatches = games.size
  val completedGames = games.filter { it.status == GameStatus.FINISHED }
  val activeMatches = games.count { it.status == GameStatus.ACTIVE }

  val teamWinsMap = mutableMapOf<String, Int>()
  var totalTeamScoreSum = 0L
  var totalTeamEntries = 0

  var bestMatch: BestMatchInfo? = null
  var highestBid: HighestBidInfo? = null

  data class MutablePlayerAcc(
    var matches: Int = 0,
    var wins: Int = 0,
    var scoreSum: Long = 0L,
  )

  val playerMap = mutableMapOf<String, MutablePlayerAcc>()

  for (game in games) {
    val totals = calculateMatchTotals(game.rounds, game.targetScore)

    totalTeamScoreSum += totals.totalScoreA + totals.totalScoreB
    totalTeamEntries += 2

    val topScoreInGame = maxOf(totals.totalScoreA, totals.totalScoreB)
    if (game.rounds.isNotEmpty() && (bestMatch == null || topScoreInGame > bestMatch.winningScore)) {
      bestMatch =
        BestMatchInfo(
          gameId = game.id,
          teamAName = game.teamA.name,
          teamBName = game.teamB.name,
          scoreA = totals.totalScoreA,
          scoreB = totals.totalScoreB,
          winningScore = topScoreInGame,
        )
    }

    for (round in game.rounds) {
      val eval =
        evaluateContract(
          declaringTeam = round.declaringTeam,
          bid = round.bid,
          actualScoreA = round.actualScoreA,
          actualScoreB = round.actualScoreB,
          isYasa = round.isYasa,
          isShelem = round.isShelem,
          rules = game.rulesSnapshot,
        )
      if (eval.success && (highestBid == null || round.bid > highestBid.bid)) {
        val teamName =
          if (round.declaringTeam == TeamId.A) game.teamA.name else game.teamB.name
        highestBid =
          HighestBidInfo(
            bid = round.bid,
            teamName = teamName,
            actualScore = eval.declarerActualScore,
          )
      }
    }

    if (game.status == GameStatus.FINISHED && game.winner != null) {
      val winningTeamName =
        if (game.winner == TeamId.A) game.teamA.name else game.teamB.name
      teamWinsMap[winningTeamName] = (teamWinsMap[winningTeamName] ?: 0) + 1
    }

    // Track per-player statistics across completed games (or all games for matchesPlayed)
    val aWon = game.status == GameStatus.FINISHED && game.winner == TeamId.A
    val bWon = game.status == GameStatus.FINISHED && game.winner == TeamId.B

    for (player in game.teamA.players) {
      val clean = player.trim()
      if (clean.isNotEmpty()) {
        val acc = playerMap.getOrPut(clean) { MutablePlayerAcc() }
        if (game.status == GameStatus.FINISHED) {
          acc.matches += 1
          if (aWon) acc.wins += 1
          acc.scoreSum += totals.totalScoreA
        }
      }
    }
    for (player in game.teamB.players) {
      val clean = player.trim()
      if (clean.isNotEmpty()) {
        val acc = playerMap.getOrPut(clean) { MutablePlayerAcc() }
        if (game.status == GameStatus.FINISHED) {
          acc.matches += 1
          if (bWon) acc.wins += 1
          acc.scoreSum += totals.totalScoreB
        }
      }
    }
  }

  val playerStats =
    playerMap.entries
      .map { (name, acc) ->
        val winPct = if (acc.matches > 0) (acc.wins.toDouble() * 100.0) / acc.matches else 0.0
        val avg = if (acc.matches > 0) acc.scoreSum.toDouble() / acc.matches else 0.0
        PlayerStat(
          playerName = name,
          matchesPlayed = acc.matches,
          wins = acc.wins,
          winPercentage = winPct,
          averageTeamScore = avg,
        )
      }
      .sortedWith(
        compareByDescending<PlayerStat> { it.wins }
          .thenByDescending { it.winPercentage }
          .thenByDescending { it.averageTeamScore },
      )

  val avgScore =
    if (totalTeamEntries > 0) totalTeamScoreSum.toDouble() / totalTeamEntries else 0.0

  return AppStatistics(
    totalMatches = totalMatches,
    activeMatches = activeMatches,
    completedMatches = completedGames.size,
    teamWinsMap = teamWinsMap,
    averageScore = avgScore,
    bestMatch = bestMatch,
    highestSuccessfulBid = highestBid,
    mostSuccessfulPlayer = playerStats.firstOrNull { it.matchesPlayed > 0 },
    playerStats = playerStats,
  )
}
