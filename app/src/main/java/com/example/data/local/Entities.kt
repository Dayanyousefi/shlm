package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "games")
data class GameEntity(
  @PrimaryKey val id: String,
  val teamAName: String,
  val teamAPlayer1: String,
  val teamAPlayer2: String,
  val teamBName: String,
  val teamBPlayer1: String,
  val teamBPlayer2: String,
  val targetScore: Int,
  val rulesJson: String,
  val status: String,
  val winner: String?,
  val createdAt: Long,
  val updatedAt: Long,
)

@Entity(
  tableName = "rounds",
  foreignKeys =
    [
      ForeignKey(
        entity = GameEntity::class,
        parentColumns = ["id"],
        childColumns = ["gameId"],
        onDelete = ForeignKey.CASCADE,
      ),
    ],
  indices = [Index(value = ["gameId"])],
)
data class RoundEntity(
  @PrimaryKey val id: String,
  val gameId: String,
  val roundNumber: Int,
  val declaringTeam: String,
  val bid: Int,
  val actualScoreA: Int,
  val actualScoreB: Int,
  val recordedScoreA: Int,
  val recordedScoreB: Int,
  val inputMode: String,
  val isYasa: Boolean,
  val isShelem: Boolean,
  val cardBreakdownJson: String?,
  val createdAt: Long,
)

data class GameWithRounds(
  @Embedded val game: GameEntity,
  @Relation(parentColumn = "id", entityColumn = "gameId")
  val rounds: List<RoundEntity>,
)
