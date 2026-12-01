package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.AppStatistics
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.KeyValueRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.ShelemCard
import com.example.ui.theme.ShelemTheme
import com.example.util.formatDecimal
import com.example.util.formatNumber

@Composable
fun StatisticsScreen(
  statistics: AppStatistics,
  onNewGame: () -> Unit,
) {
  val numberFormat = ShelemTheme.numberFormat
  val colors = ShelemTheme.colors

  Box(
    modifier = Modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Text(
          text = "آمار و رکوردها",
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.ExtraBold,
        )
      }

      if (statistics.totalMatches == 0) {
        item {
          EmptyStateBox(
            icon = Icons.Outlined.BarChart,
            title = "آماری برای نمایش وجود ندارد",
            subtitle = "تمامی آمارها به‌صورت واقعی از روی مسابقات ذخیره‌شده شما محاسبه می‌شوند.",
            actionLabel = "شروع اولین مسابقه",
            onAction = onNewGame,
          )
        }
      } else {
        // Overview Grid
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            StatMetricCard(
              title = "کل مسابقات",
              value = formatNumber(statistics.totalMatches, numberFormat),
              subtitle = "${formatNumber(statistics.completedMatches, numberFormat)} تکمیل‌شده",
              modifier = Modifier.weight(1f),
            )
            StatMetricCard(
              title = "میانگین امتیاز",
              value = formatDecimal(statistics.averageScore, 0, numberFormat),
              subtitle = "در هر تیم",
              modifier = Modifier.weight(1f),
            )
          }
        }

        // Highlights: Best Match, Highest Bid, Most Successful Player
        item {
          SectionHeader(title = "رکوردهای برتر", icon = Icons.Outlined.EmojiEvents)
          Spacer(modifier = Modifier.height(10.dp))
          ShelemCard(modifier = Modifier.fillMaxWidth()) {
            statistics.bestMatch?.let { best ->
              KeyValueRow(
                label = "بهترین مسابقه",
                value =
                  "${best.teamAName} (${formatNumber(best.scoreA, numberFormat)}) - ${best.teamBName} (${
                    formatNumber(best.scoreB, numberFormat)
                  })",
                boldValue = true,
              )
              Spacer(modifier = Modifier.height(8.dp))
            }

            statistics.highestSuccessfulBid?.let { bidInfo ->
              KeyValueRow(
                label = "بالاترین تعهد موفق",
                value =
                  "${formatNumber(bidInfo.bid, numberFormat)} توسط ${bidInfo.teamName} (کسب ${
                    formatNumber(bidInfo.actualScore, numberFormat)
                  })",
                valueColor = colors.success,
                boldValue = true,
              )
              Spacer(modifier = Modifier.height(8.dp))
            }

            statistics.mostSuccessfulPlayer?.let { topPlayer ->
              KeyValueRow(
                label = "موفق‌ترین بازیکن",
                value =
                  "${topPlayer.playerName} (${formatNumber(topPlayer.wins, numberFormat)} برد • ${
                    formatDecimal(topPlayer.winPercentage, 0, numberFormat)
                  }٪)",
                valueColor = MaterialTheme.colorScheme.primary,
                boldValue = true,
              )
            }

            if (
              statistics.bestMatch == null &&
                statistics.highestSuccessfulBid == null &&
                statistics.mostSuccessfulPlayer == null
            ) {
              Text(
                text = "با ثبت دورها و تکمیل مسابقات، رکوردهای برتر نمایش داده می‌شوند.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        // Team Wins Breakdown
        if (statistics.teamWinsMap.isNotEmpty()) {
          item {
            SectionHeader(title = "بردهای تیم‌ها", icon = Icons.Outlined.Groups)
            Spacer(modifier = Modifier.height(10.dp))
            ShelemCard(modifier = Modifier.fillMaxWidth()) {
              statistics.teamWinsMap.entries
                .sortedByDescending { it.value }
                .forEachIndexed { idx, (teamName, wins) ->
                  if (idx > 0) {
                    HorizontalDivider(
                      color = colors.border,
                      modifier = Modifier.padding(vertical = 8.dp),
                    )
                  }
                  KeyValueRow(
                    label = teamName,
                    value = "${formatNumber(wins, numberFormat)} برد",
                    boldValue = true,
                  )
                }
            }
          }
        }

        // Player Stats Table
        if (statistics.playerStats.isNotEmpty()) {
          item {
            SectionHeader(title = "عملکرد بازیکنان", icon = Icons.Outlined.StarOutline)
          }
          items(statistics.playerStats, key = { it.playerName }) { player ->
            ShelemCard(modifier = Modifier.fillMaxWidth()) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = player.playerName,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "درصد برد: ${formatDecimal(player.winPercentage, 0, numberFormat)}٪",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.Bold,
                )
              }
              Spacer(modifier = Modifier.height(8.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "مسابقات تکمیل‌شده: ${formatNumber(player.matchesPlayed, numberFormat)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = "برد: ${formatNumber(player.wins, numberFormat)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = colors.success,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text = "میانگین: ${formatDecimal(player.averageTeamScore, 0, numberFormat)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StatMetricCard(
  title: String,
  value: String,
  subtitle: String,
  modifier: Modifier = Modifier,
) {
  ShelemCard(modifier = modifier) {
    Text(
      text = title,
      style = MaterialTheme.typography.labelLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.headlineLarge,
      fontWeight = FontWeight.ExtraBold,
      color = MaterialTheme.colorScheme.primary,
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = subtitle,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
