package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupService
import com.example.data.local.AppDatabase
import com.example.data.repository.GameRepository
import com.example.domain.AppSettings
import com.example.domain.DEFAULT_RULES
import com.example.domain.InputMode
import com.example.domain.TeamId
import com.example.ui.ShelemApp
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StorageAndUiRobolectricTest {

  @get:Rule val composeTestRule = createComposeRule()

  private lateinit var db: AppDatabase
  private lateinit var repository: GameRepository

  @Before
  fun setUp() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    repository = GameRepository(db.gameDao())
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `storage - save game, save round, restore active match, export and import JSON backup`() =
    runBlocking {
      val created =
        repository
          .createGame(
            teamAName = "شیرها",
            teamAPlayers = "امیر" to "نیما",
            teamBName = "عقاب‌ها",
            teamBPlayers = "کیان" to "سهراب",
            targetScore = 1000,
            rules = DEFAULT_RULES,
          )
          .getOrThrow()

      repository
        .addRound(
          gameId = created.id,
          declaringTeam = TeamId.A,
          bid = 120,
          actualScoreA = 125,
          actualScoreB = 40,
          inputMode = InputMode.MANUAL,
          isYasa = false,
          isShelem = false,
        )
        .getOrThrow()

      val reloaded = repository.getGameOnce(created.id)
      assertNotNull(reloaded)
      assertEquals(1, reloaded!!.rounds.size)
      assertEquals(125, reloaded.rounds.first().recordedScoreA)

      val exportedJson = BackupService.exportJson(listOf(reloaded), AppSettings())
      val parsedSummary = BackupService.parseAndValidate(exportedJson)
      assertTrue(parsedSummary.isSuccess)
      assertEquals(1, parsedSummary.getOrThrow().totalGames)
      assertEquals(1, parsedSummary.getOrThrow().totalRounds)

      // Malformed JSON must fail and preserve existing DB
      val malformedResult = BackupService.parseAndValidate("{ invalid json !!")
      assertTrue(malformedResult.isFailure)
      assertEquals(1, repository.getAllGamesOnce().size)

      // Valid restore replaces DB cleanly
      repository.clearAllGames()
      assertEquals(0, repository.getAllGamesOnce().size)
      repository.restoreFromBackup(parsedSummary.getOrThrow())
      assertEquals(1, repository.getAllGamesOnce().size)
    }

  @Test
  fun `ui - launches home screen in Persian RTL and navigates to quick calculator`() {
    composeTestRule.setContent { ShelemApp() }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("شلم اسکور").assertIsDisplayed()
    composeTestRule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasTestTag("quick_calculator_button"))
    composeTestRule.onNodeWithTag("quick_calculator_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("ماشین‌حساب سریع").assertIsDisplayed()
    composeTestRule.onNodeWithTag("mode_cards_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasTestTag("reset_calculator_button"))
    composeTestRule.onNodeWithTag("reset_calculator_button").assertIsDisplayed()
  }
}
