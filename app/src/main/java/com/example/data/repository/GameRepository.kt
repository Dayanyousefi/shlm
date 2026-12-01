package com.example.data.repository

import com.example.data.backup.BackupSummary
import com.example.data.local.EntityMappers
import com.example.data.local.GameDao
import com.example.domain.DEFAULT_RULES
import com.example.domain.Game
import com.example.domain.GameStatus
import com.example.domain.InputMode
import com.example.domain.Round
import com.example.domain.ScoringRules
import com.example.domain.Team
import com.example.domain.TeamId
import com.example.engine.CardCalculationInput
import com.example.engine.ShelemEngine
import com.example.engine.calculateMatchTotals
import com.example.engine.recalculateMatch
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GameRepository(private val gameDao: GameDao) {

  val allGamesFlow: Flow<List<Game>> =
    gameDao.observeAllGamesWithRounds().map { list -> list.map(EntityMappers::toDomain) }

  fun observeGame(gameId: String): Flow<Game?> =
    gameDao.observeGameWithRounds(gameId).map { wrapper -> wrapper?.let(EntityMappers::toDomain) }

  suspend fun getGameOnce(gameId: String): Game? =
    gameDao.getGameWithRounds(gameId)?.let(EntityMappers::toDomain)

  suspend fun getAllGamesOnce(): List<Game> =
    gameDao.getAllGamesWithRoundsOnce().map(EntityMappers::toDomain)

  suspend fun createGame(
    teamAName: String,
    teamAPlayers: Pair<String, String>,
    teamBName: String,
    teamBPlayers: Pair<String, String>,
    targetScore: Int,
    rules: ScoringRules = DEFAULT_RULES,
    nowMillis: Long = System.currentTimeMillis(),
  ): Result<Game> {
    val cleanA1 = teamAPlayers.first.trim()
    val cleanA2 = teamAPlayers.second.trim()
    val cleanB1 = teamBPlayers.first.trim()
    val cleanB2 = teamBPlayers.second.trim()

    if (cleanA1.isEmpty() || cleanA2.isEmpty() || cleanB1.isEmpty() || cleanB2.isEmpty()) {
      return Result.failure(IllegalArgumentException("نام هر چهار بازیکن باید وارد شود."))
    }
    if (teamAName.isBlank() || teamBName.isBlank()) {
      return Result.failure(IllegalArgumentException("نام هر دو تیم باید مشخص باشد."))
    }
    if (targetScore < 100) {
      return Result.failure(IllegalArgumentException("امتیاز هدف مسابقه باید حداقل ۱۰۰ باشد."))
    }

    val game =
      Game(
        id = UUID.randomUUID().toString(),
        teamA = Team(id = TeamId.A, name = teamAName.trim(), players = listOf(cleanA1, cleanA2)),
        teamB = Team(id = TeamId.B, name = teamBName.trim(), players = listOf(cleanB1, cleanB2)),
        targetScore = targetScore,
        rulesSnapshot = rules,
        rounds = emptyList(),
        status = GameStatus.ACTIVE,
        winner = null,
        createdAt = nowMillis,
        updatedAt = nowMillis,
      )

    saveGameInternal(game)
    return Result.success(game)
  }

  suspend fun addRound(
    gameId: String,
    declaringTeam: TeamId,
    bid: Int,
    actualScoreA: Int,
    actualScoreB: Int,
    inputMode: InputMode,
    isYasa: Boolean,
    isShelem: Boolean,
    cardInput: CardCalculationInput? = null,
    roundId: String = UUID.randomUUID().toString(),
  ): Result<Game> {
    val existing =
      getGameOnce(gameId)
        ?: return Result.failure(IllegalStateException("مسابقه مورد نظر یافت نشد."))

    // Prevent duplicate round ID submissions.
    if (existing.rounds.any { it.id == roundId }) {
      return Result.success(existing)
    }

    val settledResult =
      ShelemEngine.createSettledRound(
        roundNumber = existing.rounds.size + 1,
        declaringTeam = declaringTeam,
        bid = bid,
        actualScoreA = actualScoreA,
        actualScoreB = actualScoreB,
        inputMode = inputMode,
        isYasa = isYasa,
        isShelem = isShelem,
        rules = existing.rulesSnapshot,
        cardInput = cardInput,
        existingId = roundId,
      )

    val newRound = settledResult.getOrElse { return Result.failure(it) }
    val updatedGame = recalculateMatch(existing.copy(rounds = existing.rounds + newRound))
    saveGameInternal(updatedGame)
    return Result.success(updatedGame)
  }

  suspend fun updateRound(
    gameId: String,
    roundId: String,
    declaringTeam: TeamId,
    bid: Int,
    actualScoreA: Int,
    actualScoreB: Int,
    inputMode: InputMode,
    isYasa: Boolean,
    isShelem: Boolean,
    cardInput: CardCalculationInput? = null,
  ): Result<Game> {
    val existing =
      getGameOnce(gameId)
        ?: return Result.failure(IllegalStateException("مسابقه مورد نظر یافت نشد."))

    val targetRound =
      existing.rounds.find { it.id == roundId }
        ?: return Result.failure(IllegalStateException("دور مورد نظر یافت نشد."))

    val updatedRound =
      ShelemEngine.createSettledRound(
        roundNumber = targetRound.roundNumber,
        declaringTeam = declaringTeam,
        bid = bid,
        actualScoreA = actualScoreA,
        actualScoreB = actualScoreB,
        inputMode = inputMode,
        isYasa = isYasa,
        isShelem = isShelem,
        rules = existing.rulesSnapshot,
        cardInput = cardInput,
        existingId = targetRound.id,
        createdAt = targetRound.createdAt,
      ).getOrElse { return Result.failure(it) }

    val updatedRounds =
      existing.rounds.map { if (it.id == roundId) updatedRound else it }
    val updatedGame = recalculateMatch(existing.copy(rounds = updatedRounds))
    saveGameInternal(updatedGame)
    return Result.success(updatedGame)
  }

  suspend fun deleteRound(gameId: String, roundId: String): Result<Game> {
    val existing =
      getGameOnce(gameId)
        ?: return Result.failure(IllegalStateException("مسابقه مورد نظر یافت نشد."))

    val updatedRounds = existing.rounds.filterNot { it.id == roundId }
    val updatedGame = recalculateMatch(existing.copy(rounds = updatedRounds))
    saveGameInternal(updatedGame)
    return Result.success(updatedGame)
  }

  suspend fun undoLatestRound(gameId: String): Result<Game> {
    val existing =
      getGameOnce(gameId)
        ?: return Result.failure(IllegalStateException("مسابقه مورد نظر یافت نشد."))

    if (existing.rounds.isEmpty()) {
      return Result.failure(IllegalStateException("هیچ دوری برای بازگشت وجود ندارد."))
    }

    val updatedRounds = existing.rounds.dropLast(1)
    val updatedGame = recalculateMatch(existing.copy(rounds = updatedRounds))
    saveGameInternal(updatedGame)
    return Result.success(updatedGame)
  }

  suspend fun updateGameSettings(
    gameId: String,
    teamAName: String,
    teamAPlayers: Pair<String, String>,
    teamBName: String,
    teamBPlayers: Pair<String, String>,
    targetScore: Int,
    newRules: ScoringRules,
    recalculateExistingRounds: Boolean,
  ): Result<Game> {
    val existing =
      getGameOnce(gameId)
        ?: return Result.failure(IllegalStateException("مسابقه مورد نظر یافت نشد."))

    val modified =
      existing.copy(
        teamA =
          existing.teamA.copy(
            name = teamAName.trim().ifBlank { existing.teamA.name },
            players =
              listOf(
                teamAPlayers.first.trim().ifBlank { existing.teamA.players[0] },
                teamAPlayers.second.trim().ifBlank { existing.teamA.players[1] },
              ),
          ),
        teamB =
          existing.teamB.copy(
            name = teamBName.trim().ifBlank { existing.teamB.name },
            players =
              listOf(
                teamBPlayers.first.trim().ifBlank { existing.teamB.players[0] },
                teamBPlayers.second.trim().ifBlank { existing.teamB.players[1] },
              ),
          ),
        targetScore = targetScore.coerceAtLeast(100),
        rulesSnapshot = newRules,
      )

    val updatedGame =
      recalculateMatch(
        game = modified,
        recalculateWithCurrentRules = recalculateExistingRounds,
        preserveManualFinish = true,
      )
    saveGameInternal(updatedGame)
    return Result.success(updatedGame)
  }

  suspend fun finishGame(gameId: String): Result<Game> {
    val existing =
      getGameOnce(gameId)
        ?: return Result.failure(IllegalStateException("مسابقه مورد نظر یافت نشد."))
    val totals = calculateMatchTotals(existing.rounds, existing.targetScore)
    val updated =
      existing.copy(
        status = GameStatus.FINISHED,
        winner = totals.winner ?: totals.leader,
        updatedAt = System.currentTimeMillis(),
      )
    saveGameInternal(updated)
    return Result.success(updated)
  }

  suspend fun resumeGame(gameId: String): Result<Game> {
    val existing =
      getGameOnce(gameId)
        ?: return Result.failure(IllegalStateException("مسابقه مورد نظر یافت نشد."))
    val totals = calculateMatchTotals(existing.rounds, existing.targetScore)
    val updated =
      existing.copy(
        status = GameStatus.ACTIVE,
        winner = totals.winner,
        updatedAt = System.currentTimeMillis(),
      )
    saveGameInternal(updated)
    return Result.success(updated)
  }

  suspend fun deleteGame(gameId: String) {
    gameDao.deleteGameById(gameId)
  }

  suspend fun clearAllGames() {
    gameDao.deleteAllGames()
  }

  suspend fun restoreFromBackup(summary: BackupSummary) {
    val entityPairs =
      summary.payload.games.map { game ->
        EntityMappers.toEntities(game)
      }
    gameDao.replaceAllGames(entityPairs)
  }

  private suspend fun saveGameInternal(game: Game) {
    val (gameEntity, roundEntities) = EntityMappers.toEntities(game)
    gameDao.saveFullGame(gameEntity, roundEntities)
  }
}
