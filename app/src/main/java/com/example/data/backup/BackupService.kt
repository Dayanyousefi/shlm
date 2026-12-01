package com.example.data.backup

import com.example.data.local.EntityMappers
import com.example.domain.AppSettings
import com.example.domain.Game
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class BackupPayload(
  val schemaVersion: Int = 1,
  val appName: String = "Shelem Score",
  val exportedAt: Long,
  val settings: AppSettings,
  val games: List<Game>,
)

data class BackupSummary(
  val schemaVersion: Int,
  val exportedAt: Long,
  val totalGames: Int,
  val activeGames: Int,
  val finishedGames: Int,
  val totalRounds: Int,
  val payload: BackupPayload,
)

/**
 * Handles JSON export, schema validation, and safe import preview summaries.
 */
object BackupService {
  private const val CURRENT_SCHEMA_VERSION = 1
  private val adapter = EntityMappers.moshi.adapter(BackupPayload::class.java)

  fun exportJson(
    games: List<Game>,
    settings: AppSettings,
    exportedAt: Long = System.currentTimeMillis(),
  ): String {
    val payload =
      BackupPayload(
        schemaVersion = CURRENT_SCHEMA_VERSION,
        exportedAt = exportedAt,
        settings = settings,
        games = games,
      )
    return adapter.indent("  ").toJson(payload)
  }

  fun parseAndValidate(json: String): Result<BackupSummary> {
    if (json.isBlank()) {
      return Result.failure(IllegalArgumentException("فایل پشتیبان خالی است."))
    }

    val parsed =
      runCatching { adapter.fromJson(json) }.getOrElse {
        return Result.failure(IllegalArgumentException("فرمت JSON فایل پشتیبان معتبر نیست."))
      }
        ?: return Result.failure(IllegalArgumentException("محتوای پشتیبان قابل خواندن نیست."))

    if (parsed.schemaVersion < 1 || parsed.schemaVersion > CURRENT_SCHEMA_VERSION) {
      return Result.failure(
        IllegalArgumentException("نسخه پشتیبان (${parsed.schemaVersion}) پشتیبانی نمی‌شود."),
      )
    }

    val seenGameIds = mutableSetOf<String>()
    val seenRoundIds = mutableSetOf<String>()

    for (game in parsed.games) {
      if (game.id.isBlank() || !seenGameIds.add(game.id)) {
        return Result.failure(IllegalArgumentException("شناسه مسابقه نامعتبر یا تکراری در فایل وجود دارد."))
      }
      if (game.teamA.name.isBlank() || game.teamB.name.isBlank()) {
        return Result.failure(IllegalArgumentException("نام تیم‌ها در فایل پشتیبان نمی‌تواند خالی باشد."))
      }
      if (game.teamA.players.size != 2 || game.teamB.players.size != 2) {
        return Result.failure(IllegalArgumentException("هر تیم باید دقیقاً دو بازیکن داشته باشد."))
      }
      if (game.targetScore <= 0) {
        return Result.failure(IllegalArgumentException("امتیاز هدف مسابقه نامعتبر است."))
      }
      for (round in game.rounds) {
        if (round.id.isBlank() || !seenRoundIds.add(round.id)) {
          return Result.failure(IllegalArgumentException("شناسه دور نامعتبر یا تکراری در فایل وجود دارد."))
        }
        if (round.actualScoreA < 0 || round.actualScoreB < 0) {
          return Result.failure(IllegalArgumentException("امتیاز واقعی منفی در داده‌های پشتیبان مجاز نیست."))
        }
        if (round.actualScoreA + round.actualScoreB != game.rulesSnapshot.totalPoints) {
          return Result.failure(
            IllegalArgumentException(
              "مجموع امتیاز واقعی دور ${round.roundNumber} با قوانین مسابقه هماهنگ نیست.",
            ),
          )
        }
      }
    }

    val activeCount = parsed.games.count { it.status == com.example.domain.GameStatus.ACTIVE }
    val finishedCount = parsed.games.count { it.status == com.example.domain.GameStatus.FINISHED }
    val totalRounds = parsed.games.sumOf { it.rounds.size }

    return Result.success(
      BackupSummary(
        schemaVersion = parsed.schemaVersion,
        exportedAt = parsed.exportedAt,
        totalGames = parsed.games.size,
        activeGames = activeCount,
        finishedGames = finishedCount,
        totalRounds = totalRounds,
        payload = parsed,
      ),
    )
  }
}
