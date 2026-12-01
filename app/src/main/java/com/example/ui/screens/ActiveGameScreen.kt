package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.Game
import com.example.domain.GameStatus
import com.example.domain.OpponentSettlementMode
import com.example.domain.Round
import com.example.domain.ScoringRules
import com.example.domain.Team
import com.example.domain.TeamId
import com.example.engine.calculateMatchTotals
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.KeyValueRow
import com.example.ui.components.ScoreBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.ShelemCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.ShelemTheme
import com.example.util.formatNumber
import com.example.util.parseLocalizedInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveGameScreen(
  game: Game?,
  onBack: () -> Unit,
  onAddRound: (String) -> Unit,
  onEditRound: (String, String) -> Unit,
  onDeleteRound: (String, String) -> Unit,
  onUndoLatestRound: (String) -> Unit,
  onFinishGame: (String) -> Unit,
  onResumeGame: (String) -> Unit,
  onUpdateGameSettings: (
    gameId: String,
    teamAName: String,
    teamAPlayers: Pair<String, String>,
    teamBName: String,
    teamBPlayers: Pair<String, String>,
    targetScore: Int,
    rules: ScoringRules,
    recalculateExistingRounds: Boolean,
  ) -> Unit,
) {
  val numberFormat = ShelemTheme.numberFormat
  val colors = ShelemTheme.colors

  var showRoundsList by remember { mutableStateOf(true) }
  var confirmUndo by remember { mutableStateOf(false) }
  var roundPendingDelete by remember { mutableStateOf<Round?>(null) }
  var confirmFinish by remember { mutableStateOf(false) }
  var showEditSettings by remember { mutableStateOf(false) }

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = "تابلوی امتیاز",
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
          icon = Icons.Outlined.EmojiEvents,
          title = "مسابقه یافت نشد",
          subtitle = "ممکن است این مسابقه حذف شده باشد.",
          actionLabel = "بازگشت",
          onAction = onBack,
        )
      }
      return@Scaffold
    }

    val totals = calculateMatchTotals(game.rounds, game.targetScore)
    val latestRound = game.rounds.lastOrNull()

    Box(
      modifier = Modifier.fillMaxSize().padding(padding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Winner / Finished Banner
        if (game.status == GameStatus.FINISHED) {
          item {
            val winnerName =
              when (game.winner) {
                TeamId.A -> game.teamA.name
                TeamId.B -> game.teamB.name
                null -> "مساوی"
              }
            ShelemCard(
              containerColor = colors.successContainer,
              borderColor = colors.success,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Outlined.EmojiEvents,
                  contentDescription = null,
                  tint = colors.success,
                  modifier = Modifier.size(30.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "مسابقه به پایان رسید!",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.success,
                  )
                  Text(
                    text = "برنده: $winnerName",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
          }
        }

        // Two Large Team Score Cards
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            TeamScoreCard(
              team = game.teamA,
              score = totals.totalScoreA,
              isLeading = totals.leader == TeamId.A,
              isTied = totals.leader == null,
              isWinner = game.winner == TeamId.A,
              modifier = Modifier.weight(1f).testTag("team_a_score_card"),
            )
            TeamScoreCard(
              team = game.teamB,
              score = totals.totalScoreB,
              isLeading = totals.leader == TeamId.B,
              isTied = totals.leader == null,
              isWinner = game.winner == TeamId.B,
              modifier = Modifier.weight(1f).testTag("team_b_score_card"),
            )
          }
        }

        // Primary CTA: ثبت دور جدید (Directly under scores for 1-tap access!)
        item {
          Button(
            onClick = { onAddRound(game.id) },
            modifier =
              Modifier.fillMaxWidth().height(56.dp).testTag("add_round_button"),
            shape = RoundedCornerShape(16.dp),
          ) {
            Icon(Icons.Outlined.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "ثبت دور جدید",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }
        }

        // Match Telemetry & Progress Card
        item {
          ShelemCard(modifier = Modifier.fillMaxWidth()) {
            val leaderLabel =
              when (totals.leader) {
                TeamId.A -> "${game.teamA.name} (+${formatNumber(totals.leadMargin, numberFormat)})"
                TeamId.B -> "${game.teamB.name} (+${formatNumber(totals.leadMargin, numberFormat)})"
                null -> "مساوی"
              }
            KeyValueRow(
              label = "دور فعلی",
              value =
                if (game.rounds.isEmpty()) "شروع نشده"
                else "دور ${formatNumber(game.rounds.size, numberFormat)}",
              boldValue = true,
            )
            Spacer(modifier = Modifier.height(6.dp))
            KeyValueRow(label = "تیم پیشرو", value = leaderLabel, boldValue = true)
            Spacer(modifier = Modifier.height(6.dp))
            KeyValueRow(
              label = "هدف مسابقه",
              value = "${formatNumber(game.targetScore, numberFormat)} امتیاز",
            )
            Spacer(modifier = Modifier.height(6.dp))
            KeyValueRow(
              label = "سیاست حریف",
              value = game.rulesSnapshot.opponentSettlementMode.labelFa,
            )

            Spacer(modifier = Modifier.height(12.dp))
            val progressA =
              (totals.totalScoreA.toFloat() / game.targetScore.toFloat()).coerceIn(0f, 1f)
            val progressB =
              (totals.totalScoreB.toFloat() / game.targetScore.toFloat()).coerceIn(0f, 1f)

            Text(
              text = "پیشرفت به سمت هدف",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = game.teamA.name,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.width(68.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              LinearProgressIndicator(
                progress = { progressA },
                modifier = Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)),
              )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = game.teamB.name,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.width(68.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              LinearProgressIndicator(
                progress = { progressB },
                color = colors.success,
                modifier = Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)),
              )
            }

            if (latestRound != null) {
              Spacer(modifier = Modifier.height(12.dp))
              HorizontalDivider(color = colors.border)
              Spacer(modifier = Modifier.height(10.dp))
              val declarerName =
                if (latestRound.declaringTeam == TeamId.A) game.teamA.name else game.teamB.name
              Text(
                text =
                  "آخرین دور (#${formatNumber(latestRound.roundNumber, numberFormat)}): حاکم $declarerName • خوانده ${
                    formatNumber(latestRound.bid, numberFormat)
                  } • ثبت‌شده (${formatNumber(latestRound.recordedScoreA, numberFormat, true)} / ${
                    formatNumber(latestRound.recordedScoreB, numberFormat, true)
                  })",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        // Secondary Actions
        item {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = { showRoundsList = !showRoundsList },
                modifier =
                  Modifier.weight(1f).height(48.dp).testTag("view_rounds_button"),
              ) {
                Icon(Icons.Outlined.ListAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (showRoundsList) "بستن دورها" else "مشاهده دورها")
              }
              OutlinedButton(
                onClick = { confirmUndo = true },
                enabled = game.rounds.isNotEmpty(),
                modifier =
                  Modifier.weight(1f).height(48.dp).testTag("undo_round_button"),
              ) {
                Icon(
                  Icons.AutoMirrored.Outlined.Undo,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("بازگشت آخرین دور")
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = { showEditSettings = true },
                modifier =
                  Modifier.weight(1f).height(48.dp).testTag("edit_game_settings_button"),
              ) {
                Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("تنظیمات بازی")
              }
              if (game.status == GameStatus.ACTIVE) {
                OutlinedButton(
                  onClick = { confirmFinish = true },
                  modifier =
                    Modifier.weight(1f).height(48.dp).testTag("finish_match_button"),
                ) {
                  Icon(Icons.Outlined.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("پایان مسابقه")
                }
              } else {
                OutlinedButton(
                  onClick = { onResumeGame(game.id) },
                  modifier =
                    Modifier.weight(1f).height(48.dp).testTag("resume_match_button"),
                ) {
                  Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("ادامه مسابقه")
                }
              }
            }
          }
        }

        // Rounds History List
        item {
          AnimatedVisibility(visible = showRoundsList) {
            SectionHeader(
              title = "دورهای ثبت‌شده (${formatNumber(game.rounds.size, numberFormat)})",
              icon = Icons.Outlined.ListAlt,
            )
          }
        }

        if (showRoundsList) {
          if (game.rounds.isEmpty()) {
            item {
              EmptyStateBox(
                icon = Icons.Outlined.ListAlt,
                title = "هنوز دوری ثبت نشده است",
                subtitle = "برای شروع امتیازشماری، دکمه «ثبت دور جدید» را لمس کنید.",
              )
            }
          } else {
            items(game.rounds.asReversed(), key = { it.id }) { round ->
              RoundHistoryRowCard(
                round = round,
                teamAName = game.teamA.name,
                teamBName = game.teamB.name,
                onEdit = { onEditRound(game.id, round.id) },
                onDelete = { roundPendingDelete = round },
              )
            }
          }
        }
      }
    }
  }

  if (confirmUndo && game != null) {
    ConfirmActionDialog(
      title = "بازگشت آخرین دور",
      message = "آخرین دور ثبت‌شده حذف و امتیاز کل مسابقه بازمحاسبه می‌شود. ادامه می‌دهید؟",
      confirmLabel = "حذف آخرین دور",
      isDestructive = true,
      onConfirm = {
        confirmUndo = false
        onUndoLatestRound(game.id)
      },
      onDismiss = { confirmUndo = false },
    )
  }

  if (roundPendingDelete != null && game != null) {
    val target = roundPendingDelete!!
    ConfirmActionDialog(
      title = "حذف دور ${formatNumber(target.roundNumber, numberFormat)}",
      message = "با حذف این دور، تمام امتیازهای تجمعی و برنده مسابقه مجدداً محاسبه می‌شوند.",
      confirmLabel = "حذف دور",
      isDestructive = true,
      onConfirm = {
        roundPendingDelete = null
        onDeleteRound(game.id, target.id)
      },
      onDismiss = { roundPendingDelete = null },
    )
  }

  if (confirmFinish && game != null) {
    ConfirmActionDialog(
      title = "پایان مسابقه",
      message = "آیا مطمئن هستید که می‌خواهید این مسابقه را به عنوان پایان‌یافته ثبت کنید؟",
      confirmLabel = "پایان مسابقه",
      onConfirm = {
        confirmFinish = false
        onFinishGame(game.id)
      },
      onDismiss = { confirmFinish = false },
    )
  }

  if (showEditSettings && game != null) {
    EditGameSettingsDialog(
      game = game,
      onDismiss = { showEditSettings = false },
      onSave = { aName, aPlayers, bName, bPlayers, target, newRules, recalc ->
        showEditSettings = false
        onUpdateGameSettings(
          game.id,
          aName,
          aPlayers,
          bName,
          bPlayers,
          target,
          newRules,
          recalc,
        )
      },
    )
  }
}

@Composable
private fun TeamScoreCard(
  team: Team,
  score: Int,
  isLeading: Boolean,
  isTied: Boolean,
  isWinner: Boolean,
  modifier: Modifier = Modifier,
) {
  val numberFormat = ShelemTheme.numberFormat
  val colors = ShelemTheme.colors

  val scoreColor =
    when {
      score > 0 -> colors.success
      score < 0 -> colors.danger
      else -> MaterialTheme.colorScheme.onSurface
    }

  val positionText =
    when {
      isWinner -> "برنده"
      isTied -> "مساوی"
      isLeading -> "پیشرو"
      else -> "تعقیب‌کننده"
    }

  val borderColor =
    when {
      isWinner -> colors.success
      isLeading -> MaterialTheme.colorScheme.primary
      else -> colors.border
    }

  ShelemCard(
    modifier = modifier,
    borderColor = borderColor,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = team.name,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      StatusPill(
        text = positionText,
        containerColor =
          when {
            isWinner -> colors.successContainer
            isLeading -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceVariant
          },
        contentColor =
          when {
            isWinner -> colors.success
            isLeading -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.onSurfaceVariant
          },
      )
    }

    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = "${team.players[0]} • ${team.players[1]}",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )

    Spacer(modifier = Modifier.height(14.dp))
    Text(
      text = formatNumber(score, numberFormat, showPlusSign = score < 0),
      style = MaterialTheme.typography.displayMedium,
      fontWeight = FontWeight.ExtraBold,
      color = scoreColor,
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text =
        when {
          score > 0 -> "وضعیت مثبت"
          score < 0 -> "وضعیت منفی"
          else -> "بدون امتیاز"
        },
      style = MaterialTheme.typography.labelSmall,
      color = scoreColor,
    )
  }
}

@Composable
private fun RoundHistoryRowCard(
  round: Round,
  teamAName: String,
  teamBName: String,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val numberFormat = ShelemTheme.numberFormat
  val colors = ShelemTheme.colors
  val declarerName = if (round.declaringTeam == TeamId.A) teamAName else teamBName
  val declarerRecorded =
    if (round.declaringTeam == TeamId.A) round.recordedScoreA else round.recordedScoreB
  val succeeded = declarerRecorded > 0 && !round.isYasa

  ShelemCard(modifier = Modifier.fillMaxWidth().testTag("round_item_${round.roundNumber}")) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "دور ${formatNumber(round.roundNumber, numberFormat)}",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        StatusPill(
          text =
            when {
              round.isYasa -> "یاسا"
              round.isShelem && succeeded -> "شلم موفق"
              succeeded -> "موفق"
              else -> "شکست"
            },
          containerColor = if (succeeded) colors.successContainer else colors.dangerContainer,
          contentColor = if (succeeded) colors.success else colors.danger,
        )
        StatusPill(
          text = round.inputMode.labelFa,
          containerColor = MaterialTheme.colorScheme.surfaceVariant,
          contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Row {
        IconButton(
          onClick = onEdit,
          modifier = Modifier.size(48.dp).testTag("edit_round_${round.roundNumber}"),
        ) {
          Icon(Icons.Outlined.Edit, contentDescription = "ویرایش دور")
        }
        IconButton(
          onClick = onDelete,
          modifier = Modifier.size(48.dp).testTag("delete_round_${round.roundNumber}"),
        ) {
          Icon(
            Icons.Outlined.Delete,
            contentDescription = "حذف دور",
            tint = colors.danger,
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text =
        "حاکم: $declarerName • تعهد: ${formatNumber(round.bid, numberFormat)} • واقعی: (${
          formatNumber(round.actualScoreA, numberFormat)
        } / ${formatNumber(round.actualScoreB, numberFormat)})",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Spacer(modifier = Modifier.height(10.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(teamAName, style = MaterialTheme.typography.labelMedium)
        ScoreBadge(score = round.recordedScoreA)
      }
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(teamBName, style = MaterialTheme.typography.labelMedium)
        ScoreBadge(score = round.recordedScoreB)
      }
    }
  }
}

@Composable
private fun EditGameSettingsDialog(
  game: Game,
  onDismiss: () -> Unit,
  onSave: (
    teamAName: String,
    teamAPlayers: Pair<String, String>,
    teamBName: String,
    teamBPlayers: Pair<String, String>,
    targetScore: Int,
    rules: ScoringRules,
    recalculateExistingRounds: Boolean,
  ) -> Unit,
) {
  val colors = ShelemTheme.colors
  var teamAName by remember { mutableStateOf(game.teamA.name) }
  var teamBName by remember { mutableStateOf(game.teamB.name) }
  var pA1 by remember { mutableStateOf(game.teamA.players[0]) }
  var pA2 by remember { mutableStateOf(game.teamA.players[1]) }
  var pB1 by remember { mutableStateOf(game.teamB.players[0]) }
  var pB2 by remember { mutableStateOf(game.teamB.players[1]) }
  var targetText by remember { mutableStateOf(game.targetScore.toString()) }
  var rules by remember { mutableStateOf(game.rulesSnapshot) }
  var recalculateExisting by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("تنظیمات مسابقه", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = teamAName,
          onValueChange = { teamAName = it },
          label = { Text("نام تیم اول") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          OutlinedTextField(
            value = pA1,
            onValueChange = { pA1 = it },
            label = { Text("بازیکن ۱") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = pA2,
            onValueChange = { pA2 = it },
            label = { Text("بازیکن ۲") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
        OutlinedTextField(
          value = teamBName,
          onValueChange = { teamBName = it },
          label = { Text("نام تیم دوم") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          OutlinedTextField(
            value = pB1,
            onValueChange = { pB1 = it },
            label = { Text("بازیکن ۳") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = pB2,
            onValueChange = { pB2 = it },
            label = { Text("بازیکن ۴") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
        OutlinedTextField(
          value = targetText,
          onValueChange = { targetText = it },
          label = { Text("امتیاز هدف") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.fillMaxWidth(),
        )

        Text(
          text = "سیاست حریف",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          OpponentSettlementMode.entries.forEach { mode ->
            FilterChip(
              selected = rules.opponentSettlementMode == mode,
              onClick = { rules = rules.copy(opponentSettlementMode = mode) },
              label = { Text(if (mode == OpponentSettlementMode.ACTUAL) "واقعی" else "باقیمانده") },
            )
          }
        }

        if (game.rounds.isNotEmpty()) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = colors.warningContainer,
          ) {
            Column(modifier = Modifier.padding(10.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  Icons.Outlined.WarningAmber,
                  contentDescription = null,
                  tint = colors.warning,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text =
                    "تغییر قوانین به‌طور خودکار امتیاز دورهای قبلی را تغییر نمی‌دهد.",
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.SemiBold,
                )
              }
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 4.dp),
              ) {
                Checkbox(
                  checked = recalculateExisting,
                  onCheckedChange = { recalculateExisting = it },
                )
                Text(
                  text = "بازمحاسبه آگاهانه دورهای قبلی با قوانین جدید",
                  style = MaterialTheme.typography.bodySmall,
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val parsedTarget = parseLocalizedInt(targetText) ?: game.targetScore
          onSave(
            teamAName,
            pA1 to pA2,
            teamBName,
            pB1 to pB2,
            parsedTarget.coerceAtLeast(100),
            rules,
            recalculateExisting,
          )
        },
      ) {
        Text("ذخیره")
      }
    },
    dismissButton = {
      OutlinedButton(onClick = onDismiss) { Text("انصراف") }
    },
  )
}
