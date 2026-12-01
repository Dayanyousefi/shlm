package com.example

import com.example.data.backup.BackupService
import com.example.data.local.EntityMappers
import com.example.domain.AppSettings
import com.example.domain.DEFAULT_RULES
import com.example.domain.Game
import com.example.domain.GameStatus
import com.example.domain.InputMode
import com.example.domain.NumberFormatPreference
import com.example.domain.Team
import com.example.domain.TeamId
import com.example.engine.ShelemEngine
import com.example.engine.calculateStatistics
import com.example.engine.recalculateMatch
import com.example.util.formatNumber
import com.example.util.formatPersianDate
import com.example.util.parseLocalizedInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupAndStatsUnitTest {

  @Test
  fun `backup export and validation roundtrip plus malformed rejection`() {
    val r1 =
      ShelemEngine.createSettledRound(
          roundNumber = 1,
          declaringTeam = TeamId.A,
          bid = 120,
          actualScoreA = 125,
          actualScoreB = 40,
          inputMode = InputMode.MANUAL,
          isYasa = false,
          isShelem = false,
        )
        .getOrThrow()

    val game =
      recalculateMatch(
        Game(
          id = "game-1",
          teamA = Team(TeamId.A, "تیم یک", listOf("آرش", "بهرام")),
          teamB = Team(TeamId.B, "تیم دو", listOf("پویا", "دارا")),
          targetScore = 1000,
          rulesSnapshot = DEFAULT_RULES,
          rounds = listOf(r1),
          status = GameStatus.ACTIVE,
          createdAt = 1000L,
          updatedAt = 2000L,
        ),
      )

    val json = BackupService.exportJson(listOf(game), AppSettings())
    val summaryRes = BackupService.parseAndValidate(json)
    assertTrue(summaryRes.isSuccess)
    val summary = summaryRes.getOrThrow()
    assertEquals(1, summary.totalGames)
    assertEquals(1, summary.activeGames)
    assertEquals(1, summary.totalRounds)

    // Entity mapper round-trip check
    val (entity, roundEntities) = EntityMappers.toEntities(game)
    assertEquals("game-1", entity.id)
    assertEquals(1, roundEntities.size)

    // Malformed / invalid backups rejected
    assertTrue(BackupService.parseAndValidate("").isFailure)
    assertTrue(BackupService.parseAndValidate("{broken").isFailure)
    assertTrue(BackupService.parseAndValidate("""{"schemaVersion":99,"appName":"x","exportedAt":1,"settings":{},"games":[]}""").isFailure)
  }

  @Test
  fun `statistics calculation from completed and active matches`() {
    val r1 =
      ShelemEngine.createSettledRound(
          roundNumber = 1,
          declaringTeam = TeamId.A,
          bid = 130,
          actualScoreA = 135,
          actualScoreB = 30,
          inputMode = InputMode.MANUAL,
          isYasa = false,
          isShelem = false,
        )
        .getOrThrow()

    val finishedGame =
      recalculateMatch(
        Game(
          id = "g-fin",
          teamA = Team(TeamId.A, "تیم الف", listOf("علی", "رضا")),
          teamB = Team(TeamId.B, "تیم ب", listOf("سارا", "مینا")),
          targetScore = 100,
          rulesSnapshot = DEFAULT_RULES,
          rounds = listOf(r1),
          status = GameStatus.ACTIVE,
          createdAt = 1000L,
          updatedAt = 2000L,
        ),
      )

    val stats = calculateStatistics(listOf(finishedGame))
    assertEquals(1, stats.totalMatches)
    assertEquals(1, stats.completedMatches)
    assertEquals(0, stats.activeMatches)
    assertEquals(130, stats.highestSuccessfulBid?.bid)
    assertNotNull(stats.mostSuccessfulPlayer)
    assertEquals(1, stats.mostSuccessfulPlayer?.wins)
  }

  @Test
  fun `persian number and date formatting utilities`() {
    assertEquals(125, parseLocalizedInt("۱۲۵"))
    assertEquals(165, parseLocalizedInt("165"))
    assertTrue(formatNumber(120, NumberFormatPreference.PERSIAN, showPlusSign = true).contains("۱۲۰"))
    assertTrue(formatPersianDate(1700000000000L, NumberFormatPreference.PERSIAN).isNotBlank())
  }
}
