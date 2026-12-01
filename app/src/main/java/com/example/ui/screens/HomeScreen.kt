package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.Game
import com.example.domain.GameStatus
import com.example.domain.TeamId
import com.example.engine.calculateMatchTotals
import com.example.ui.components.ShelemCard
import com.example.ui.theme.ShelemTheme
import com.example.util.formatNumber

@Composable
fun HomeScreen(
  games: List<Game>,
  latestActiveGame: Game?,
  onQuickStartGame: () -> Unit,
  onNewGame: () -> Unit,
  onContinueGame: (String) -> Unit,
  onQuickCalculator: () -> Unit,
  onHistory: () -> Unit,
  onStats: () -> Unit,
  onSettings: () -> Unit,
) {
  val numberFormat = ShelemTheme.numberFormat
  val colors = ShelemTheme.colors

  val completedCount = games.count { it.status == GameStatus.FINISHED }
  val activeCount = games.count { it.status == GameStatus.ACTIVE }
  val recentWinnerGame =
    games
      .filter { it.status == GameStatus.FINISHED && it.winner != null }
      .maxByOrNull { it.updatedAt }
  val recentWinnerName =
    recentWinnerGame?.let { g ->
      if (g.winner == TeamId.A) g.teamA.name else g.teamB.name
    }

  Box(
    modifier = Modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Compact Brand Header
      item {
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Image(
            painter = painterResource(id = R.drawable.shelem_app_icon_1796153826922),
            contentDescription = stringResource(id = R.string.app_title_fa),
            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)),
            contentScale = ContentScale.Crop,
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "شلم اسکور",
              style = MaterialTheme.typography.headlineMedium,
              fontWeight = FontWeight.ExtraBold,
            )
            Text(
              text =
                "${formatNumber(activeCount, numberFormat)} فعال • ${
                  formatNumber(completedCount, numberFormat)
                } تکمیل‌شده" +
                  (if (recentWinnerName != null) " • برنده اخیر: $recentWinnerName" else ""),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      // Continue Active Game Banner (Right at the top when active!)
      if (latestActiveGame != null) {
        item {
          val totals = calculateMatchTotals(latestActiveGame.rounds, latestActiveGame.targetScore)
          ShelemCard(
            modifier = Modifier.fillMaxWidth().testTag("continue_game_button"),
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
            onClick = { onContinueGame(latestActiveGame.id) },
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.primary,
                ) {
                  Icon(
                    imageVector = Icons.Outlined.PlayArrow,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(6.dp).size(20.dp),
                  )
                }
                Column {
                  Text(
                    text = "ادامه بازی فعال",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text =
                      "دور ${formatNumber(totals.roundCount, numberFormat)} • هدف ${
                        formatNumber(latestActiveGame.targetScore, numberFormat)
                      }",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Text(
                text = "ورود به تابلو",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
              )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = latestActiveGame.teamA.name,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = formatNumber(totals.totalScoreA, numberFormat),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              }
              Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = latestActiveGame.teamB.name,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = formatNumber(totals.totalScoreB, numberFormat),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.success,
                  )
                }
              }
            }
          }
        }
      }

      // One-Tap Quick Start + Custom New Game
      item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Button(
            onClick = onQuickStartGame,
            modifier =
              Modifier.fillMaxWidth().height(56.dp).testTag("quick_start_game_button"),
            shape = RoundedCornerShape(16.dp),
          ) {
            Icon(Icons.Outlined.Bolt, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "شروع فوری بازی (۱۰۰۰ امتیازی)",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }

          OutlinedButton(
            onClick = onNewGame,
            modifier =
              Modifier.fillMaxWidth().height(50.dp).testTag("new_game_button"),
            shape = RoundedCornerShape(14.dp),
          ) {
            Icon(Icons.Outlined.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("مسابقه جدید با نام بازیکنان و قوانین دلخواه")
          }
        }
      }

      // Quick Navigation Grid (Immediately visible above the fold!)
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            HomeMenuTile(
              title = "ماشین‌حساب سریع",
              subtitle = "حساب فوری یک دست",
              icon = Icons.Outlined.Calculate,
              onClick = onQuickCalculator,
              testTag = "quick_calculator_button",
              modifier = Modifier.weight(1f),
            )
            HomeMenuTile(
              title = "تاریخچه مسابقات",
              subtitle = "مرور و ادامه بازی‌ها",
              icon = Icons.Outlined.History,
              onClick = onHistory,
              testTag = "history_button",
              modifier = Modifier.weight(1f),
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            HomeMenuTile(
              title = "آمار و رکوردها",
              subtitle = "بردها و برترین‌ها",
              icon = Icons.Outlined.BarChart,
              onClick = onStats,
              testTag = "stats_button",
              modifier = Modifier.weight(1f),
            )
            HomeMenuTile(
              title = "تنظیمات",
              subtitle = "تم، ارقام و پشتیبان",
              icon = Icons.Outlined.Settings,
              onClick = onSettings,
              testTag = "settings_button",
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun HomeMenuTile(
  title: String,
  subtitle: String,
  icon: ImageVector,
  onClick: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  ShelemCard(
    modifier = modifier.height(112.dp).testTag(testTag),
    onClick = onClick,
  ) {
    Surface(
      shape = RoundedCornerShape(10.dp),
      color = MaterialTheme.colorScheme.primaryContainer,
      modifier = Modifier.size(34.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(7.dp),
      )
    }
    Spacer(modifier = Modifier.height(8.dp))
    Text(
      text = title,
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      text = subtitle,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
