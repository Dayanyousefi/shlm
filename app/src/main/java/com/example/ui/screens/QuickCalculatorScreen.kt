package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.domain.AppSettings
import com.example.domain.Game
import com.example.domain.GameStatus
import com.example.domain.InputMode
import com.example.domain.TeamId
import com.example.engine.CardCalculationInput
import com.example.ui.components.RoundCalculatorDraft
import com.example.ui.components.RoundCalculatorPanel
import com.example.ui.components.ShelemCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickCalculatorScreen(
  settings: AppSettings,
  activeGames: List<Game>,
  onBack: () -> Unit,
  onSaveRoundToGame: (
    gameId: String,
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
  var pendingDraftToSave by remember { mutableStateOf<RoundCalculatorDraft?>(null) }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("ماشین‌حساب سریع", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("back_button")) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "بازگشت")
          }
        },
      )
    },
  ) { padding ->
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
          ShelemCard(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
          ) {
            Text(
              text = "محاسبه مستقل بدون ذخیره خودکار",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text =
                "این محاسبه‌گر برای بررسی سریع نتیجه دور طراحی شده و هیچ داده‌ای را ذخیره نمی‌کند مگر اینکه خودتان گزینه «ذخیره در مسابقه فعال» را انتخاب کنید.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        item {
          RoundCalculatorPanel(
            teamAName = "تیم الف",
            teamBName = "تیم ب",
            rules = settings.defaultRules,
            submitLabel = "ذخیره در مسابقه فعال",
            onSubmit =
              if (activeGames.any { it.status == GameStatus.ACTIVE }) {
                { draft -> pendingDraftToSave = draft }
              } else {
                null
              },
          )
        }
      }
    }
  }

  if (pendingDraftToSave != null) {
    val draft = pendingDraftToSave!!
    val activeList = activeGames.filter { it.status == GameStatus.ACTIVE }
    AlertDialog(
      onDismissRequest = { pendingDraftToSave = null },
      title = { Text("انتخاب مسابقه فعال", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "این دور در کدام مسابقه فعال ثبت شود؟",
            style = MaterialTheme.typography.bodyMedium,
          )
          activeList.forEach { g ->
            OutlinedButton(
              onClick = {
                pendingDraftToSave = null
                onSaveRoundToGame(
                  g.id,
                  draft.declaringTeam,
                  draft.bid,
                  draft.actualScoreA,
                  draft.actualScoreB,
                  draft.inputMode,
                  draft.isYasa,
                  draft.isShelem,
                  draft.cardInput,
                )
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("${g.teamA.name} در برابر ${g.teamB.name}")
            }
          }
        }
      },
      confirmButton = {},
      dismissButton = {
        OutlinedButton(onClick = { pendingDraftToSave = null }) { Text("انصراف") }
      },
    )
  }
}
