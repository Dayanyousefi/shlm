package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
  @Transaction
  @Query("SELECT * FROM games ORDER BY updatedAt DESC")
  fun observeAllGamesWithRounds(): Flow<List<GameWithRounds>>

  @Transaction
  @Query("SELECT * FROM games WHERE id = :gameId")
  fun observeGameWithRounds(gameId: String): Flow<GameWithRounds?>

  @Transaction
  @Query("SELECT * FROM games WHERE id = :gameId")
  suspend fun getGameWithRounds(gameId: String): GameWithRounds?

  @Transaction
  @Query("SELECT * FROM games ORDER BY updatedAt DESC")
  suspend fun getAllGamesWithRoundsOnce(): List<GameWithRounds>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertGame(game: GameEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRounds(rounds: List<RoundEntity>)

  @Query("DELETE FROM rounds WHERE gameId = :gameId")
  suspend fun deleteRoundsForGame(gameId: String)

  @Query("DELETE FROM games WHERE id = :gameId")
  suspend fun deleteGameById(gameId: String)

  @Query("DELETE FROM games")
  suspend fun deleteAllGames()

  @Transaction
  suspend fun saveFullGame(game: GameEntity, rounds: List<RoundEntity>) {
    upsertGame(game)
    deleteRoundsForGame(game.id)
    if (rounds.isNotEmpty()) {
      upsertRounds(rounds)
    }
  }

  @Transaction
  suspend fun replaceAllGames(items: List<Pair<GameEntity, List<RoundEntity>>>) {
    deleteAllGames()
    for ((game, rounds) in items) {
      upsertGame(game)
      if (rounds.isNotEmpty()) {
        upsertRounds(rounds)
      }
    }
  }
}
