package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.AppSettings
import com.example.domain.OpponentSettlementMode
import com.example.domain.ScoringRules
import com.example.ui.components.ShelemCard
import com.example.ui.theme.ShelemTheme
import com.example.util.formatNumber
import com.example.util.parseLocalizedInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewGameScreen(
  settings: AppSettings,
  onBack: () -> Unit,
  onStartGame: (
    teamAName: String,
    teamAPlayers: Pair<String, String>,
    teamBName: String,
    teamBPlayers: Pair<String, String>,
    targetScore: Int,
    rules: ScoringRules,
  ) -> Unit,
) {
  val numberFormat = ShelemTheme.numberFormat
  val colors = ShelemTheme.colors

  var teamAName by remember { mutableStateOf("تیم الف") }
  var teamBName by remember { mutableStateOf("تیم ب") }
  var playerA1 by remember { mutableStateOf("بازیکن ۱") }
  var playerA2 by remember { mutableStateOf("بازیکن ۲") }
  var playerB1 by remember { mutableStateOf("بازیکن ۳") }
  var playerB2 by remember { mutableStateOf("بازیکن ۴") }
  var targetScoreText by remember { mutableStateOf(settings.defaultTargetScore.toString()) }
  var rules by remember { mutableStateOf(settings.defaultRules) }
  var showAdvancedRules by remember { mutableStateOf(false) }
  var validationError by remember { mutableStateOf<String?>(null) }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("مسابقه جدید", fontWeight = FontWeight.Bold) },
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
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Teams & Players
        item {
          ShelemCard(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
              value = teamAName,
              onValueChange = { teamAName = it },
              label = { Text("نام تیم اول") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("team_a_name_input"),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedTextField(
                value = playerA1,
                onValueChange = { playerA1 = it },
                label = { Text("بازیکن ۱") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("player_a1_input"),
              )
              OutlinedTextField(
                value = playerA2,
                onValueChange = { playerA2 = it },
                label = { Text("بازیکن ۲") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("player_a2_input"),
              )
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
              onClick = {
                val tmp = playerA2
                playerA2 = playerB1
                playerB1 = tmp
              },
              modifier = Modifier.fillMaxWidth().testTag("swap_p2_p3_button"),
            ) {
              Icon(Icons.Outlined.SwapHoriz, contentDescription = null)
              Spacer(modifier = Modifier.width(6.dp))
              Text("جابجایی یارها (بازیکن ۲ و ۳)")
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
              value = teamBName,
              onValueChange = { teamBName = it },
              label = { Text("نام تیم دوم") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("team_b_name_input"),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedTextField(
                value = playerB1,
                onValueChange = { playerB1 = it },
                label = { Text("بازیکن ۳") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("player_b1_input"),
              )
              OutlinedTextField(
                value = playerB2,
                onValueChange = { playerB2 = it },
                label = { Text("بازیکن ۴") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("player_b2_input"),
              )
            }
          }
        }

        // Target Score
        item {
          ShelemCard(modifier = Modifier.fillMaxWidth()) {
            Text(
              text = "امتیاز هدف مسابقه",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(8.dp))
            val parsedTarget = parseLocalizedInt(targetScoreText)
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              listOf(500, 1000, 1500, 2000).forEach { t ->
                FilterChip(
                  selected = parsedTarget == t,
                  onClick = { targetScoreText = t.toString() },
                  label = { Text(formatNumber(t, numberFormat)) },
                )
              }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
              value = targetScoreText,
              onValueChange = { targetScoreText = it },
              label = { Text("هدف دلخواه") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              modifier = Modifier.fillMaxWidth().testTag("target_score_input"),
            )
          }
        }

        // Collapsible Advanced Game Rules (Simple by default!)
        item {
          ShelemCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = { showAdvancedRules = !showAdvancedRules },
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "قوانین پیشرفته بازی (اختیاری)",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = rules.opponentSettlementMode.labelFa,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Icon(
                imageVector =
                  if (showAdvancedRules) Icons.Outlined.ExpandLess
                  else Icons.Outlined.ExpandMore,
                contentDescription = null,
              )
            }

            AnimatedVisibility(visible = showAdvancedRules) {
              Column(modifier = Modifier.padding(top = 12.dp)) {
                OpponentSettlementMode.entries.forEach { mode ->
                  FilterChip(
                    selected = rules.opponentSettlementMode == mode,
                    onClick = { rules = rules.copy(opponentSettlementMode = mode) },
                    label = { Text(mode.labelFa) },
                    modifier = Modifier.fillMaxWidth(),
                  )
                }
                RuleSwitchRow(
                  title = "یاسا فعال باشد",
                  subtitle = "جریمه عادی −خوانده",
                  checked = rules.yasaEnabled,
                  onCheckedChange = { rules = rules.copy(yasaEnabled = it) },
                )
                RuleSwitchRow(
                  title = "شلم فعال باشد",
                  subtitle = "پشتیبانی از تعهد ۱۶۵",
                  checked = rules.shelemEnabled,
                  onCheckedChange = { rules = rules.copy(shelemEnabled = it) },
                )
                RuleSwitchRow(
                  title = "۴ کارت زمین یک دست محسوب شود",
                  subtitle = "جمع ۱۳ دست (۶۵ امتیاز)",
                  checked = rules.kittyCountsAsOneTrick,
                  onCheckedChange = { rules = rules.copy(kittyCountsAsOneTrick = it) },
                )
                RuleSwitchRow(
                  title = "امتیاز کارت‌های زمین به تیم حاکم برسد",
                  subtitle = "محاسبه خودکار ۱۶۵ امتیاز",
                  checked = rules.kittyCardPointsAwardedToDeclarer,
                  onCheckedChange = {
                    rules = rules.copy(kittyCardPointsAwardedToDeclarer = it)
                  },
                )
              }
            }
          }
        }

        if (validationError != null) {
          item {
            ShelemCard(
              containerColor = colors.dangerContainer,
              borderColor = colors.danger,
            ) {
              Text(
                text = validationError!!,
                color = colors.danger,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }

        item {
          Button(
            onClick = {
              val target = parseLocalizedInt(targetScoreText)
              val pA1 = playerA1.trim()
              val pA2 = playerA2.trim()
              val pB1 = playerB1.trim()
              val pB2 = playerB2.trim()

              val error =
                when {
                  teamAName.isBlank() || teamBName.isBlank() ->
                    "نام هر دو تیم را وارد کنید."
                  pA1.isEmpty() || pA2.isEmpty() || pB1.isEmpty() || pB2.isEmpty() ->
                    "نام هر چهار بازیکن الزامی است."
                  target == null || target < 100 ->
                    "امتیاز هدف باید عددی معتبر و حداقل ۱۰۰ باشد."
                  else -> null
                }

              if (error != null) {
                validationError = error
              } else {
                validationError = null
                onStartGame(
                  teamAName.trim(),
                  pA1 to pA2,
                  teamBName.trim(),
                  pB1 to pB2,
                  target!!,
                  rules,
                )
              }
            },
            modifier =
              Modifier.fillMaxWidth().height(54.dp).testTag("start_game_button"),
          ) {
            Text(
              "شروع مسابقه",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}

@Composable
fun RuleSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}
