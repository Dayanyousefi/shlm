package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.Game
import com.example.domain.InputMode
import com.example.domain.TeamId
import com.example.engine.CardCalculationInput
import com.example.engine.calculateMatchTotals
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.RoundCalculatorPanel
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoundEntryScreen(
  game: Game?,
  editingRoundId: String?,
  onBack: () -> Unit,
  onSaveNewRound: (
    gameId: String,
    declaringTeam: TeamId,
    bid: Int,
    actualScoreA: Int,
    actualScoreB: Int,
    inputMode: InputMode,
    isYasa: Boolean,
    isShelem: Boolean,
    cardInput: CardCalculationInput?,
    roundId: String,
  ) -> Unit,
  onSaveEditedRound: (
    gameId: String,
    roundId: String,
    declaringTeam: TeamId,
    bid: Int,
    actualScoreA: Int,
    actualScoreB: Int,
    inputMode: InputMode,
    isYasa: Boolean,
    isShelem: Boolean,
    cardInput: CardCalculationInput?,
  ) -> Unit,
) {
  val existingRound =
    if (game != null && editingRoundId != null) {
      game.rounds.find { it.id == editingRoundId }
    } else {
      null
    }
  val isEditing = existingRound != null
  val sessionRoundId = remember(editingRoundId) { editingRoundId ?: UUID.randomUUID().toString() }
  var hasSubmitted by remember { mutableStateOf(false) }

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = if (isEditing) "ویرایش دور" else "ثبت دور جدید",
            fontWeight = FontWeight.Bold,
          )
        },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("back_button")) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "بازگشت")
          }
        },
      )
    },
  ) { padding ->
    if (game == null) {
      Box(
        modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
        contentAlignment = Alignment.Center,
      ) {
        EmptyStateBox(
          icon = Icons.Outlined.ErrorOutline,
          title = "مسابقه یافت نشد",
          subtitle = "امکان ثبت دور بدون انتخاب مسابقه وجود ندارد.",
          actionLabel = "بازگشت",
          onAction = onBack,
        )
      }
      return@Scaffold
    }

    val totals =
      calculateMatchTotals(
        rounds =
          if (isEditing) game.rounds.filterNot { it.id == existingRound!!.id } else game.rounds,
        targetScore = game.targetScore,
      )

    Box(
      modifier = Modifier.fillMaxSize().padding(padding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        item {
          RoundCalculatorPanel(
            teamAName = game.teamA.name,
            teamBName = game.teamB.name,
            rules = game.rulesSnapshot,
            initialDeclaringTeam = existingRound?.declaringTeam ?: TeamId.A,
            initialBid = existingRound?.bid ?: 115,
            initialActualScoreA = existingRound?.actualScoreA ?: 115,
            initialActualScoreB = existingRound?.actualScoreB ?: 50,
            initialInputMode = existingRound?.inputMode ?: InputMode.MANUAL,
            initialIsYasa = existingRound?.isYasa ?: false,
            initialIsShelem = existingRound?.isShelem ?: false,
            initialBreakdown = existingRound?.cardBreakdown,
            currentTotalA = totals.totalScoreA,
            currentTotalB = totals.totalScoreB,
            submitLabel = if (isEditing) "ذخیره تغییرات دور" else "ثبت دور در مسابقه",
            onSubmit = { draft ->
              if (hasSubmitted || !draft.isValid) return@RoundCalculatorPanel
              hasSubmitted = true
              if (isEditing) {
                onSaveEditedRound(
                  game.id,
                  existingRound!!.id,
                  draft.declaringTeam,
                  draft.bid,
                  draft.actualScoreA,
                  draft.actualScoreB,
                  draft.inputMode,
                  draft.isYasa,
                  draft.isShelem,
                  draft.cardInput,
                )
              } else {
                onSaveNewRound(
                  game.id,
                  draft.declaringTeam,
                  draft.bid,
                  draft.actualScoreA,
                  draft.actualScoreB,
                  draft.inputMode,
                  draft.isYasa,
                  draft.isShelem,
                  draft.cardInput,
                  sessionRoundId,
                )
              }
            },
          )
        }
      }
    }
  }
}
