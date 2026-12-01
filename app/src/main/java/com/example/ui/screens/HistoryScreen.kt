package com.example.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.Game
import com.example.domain.GameStatus
import com.example.domain.TeamId
import com.example.engine.calculateMatchTotals
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateBox
import com.example.ui.components.ShelemCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.ShelemTheme
import com.example.util.formatNumber
import com.example.util.formatPersianDate
import java.util.concurrent.TimeUnit

private enum class StatusFilter(val labelFa: String) {
  ALL("همه"),
  ACTIVE("فعال"),
  FINISHED("پایان‌یافته"),
}

private enum class DateFilter(val labelFa: String, val days: Long?) {
  ALL("همه زمان‌ها", null),
  TODAY("امروز", 1L),
  WEEK("۷ روز اخیر", 7L),
  MONTH("۳۰ روز اخیر", 30L),
}

@Composable
fun HistoryScreen(
  games: List<Game>,
  onOpenGame: (String) -> Unit,
  onDeleteGame: (String) -> Unit,
  onNewGame: () -> Unit,
) {
  val numberFormat = ShelemTheme.numberFormat
  val colors = ShelemTheme.colors

  var searchQuery by remember { mutableStateOf("") }
  var statusFilter by remember { mutableStateOf(StatusFilter.ALL) }
  var dateFilter by remember { mutableStateOf(DateFilter.ALL) }
  var gamePendingDelete by remember { mutableStateOf<Game?>(null) }

  val now = remember(games) { System.currentTimeMillis() }

  val filteredGames =
    remember(games, searchQuery, statusFilter, dateFilter) {
      val q = searchQuery.trim().lowercase()
      games
        .filter { game ->
          when (statusFilter) {
            StatusFilter.ALL -> true
            StatusFilter.ACTIVE -> game.status == GameStatus.ACTIVE
            StatusFilter.FINISHED -> game.status == GameStatus.FINISHED
          }
        }
        .filter { game ->
          val days = dateFilter.days
          if (days == null) true
          else (now - game.updatedAt) <= TimeUnit.DAYS.toMillis(days)
        }
        .filter { game ->
          if (q.isEmpty()) true
          else {
            game.teamA.name.lowercase().contains(q) ||
              game.teamB.name.lowercase().contains(q) ||
              game.teamA.players.any { it.lowercase().contains(q) } ||
              game.teamB.players.any { it.lowercase().contains(q) }
          }
        }
        .sortedByDescending { it.updatedAt }
    }

  Box(
    modifier = Modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Text(
          text = "تاریخچه مسابقات",
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.ExtraBold,
        )
      }

      // Search & Filters
      item {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = { Text("جستجو بر اساس نام تیم یا بازیکن...") },
          leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(onClick = { searchQuery = "" }) {
                Icon(Icons.Outlined.Close, contentDescription = "پاک کردن جستجو")
              }
            }
          },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("history_search_input"),
        )

        Spacer(modifier = Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          StatusFilter.entries.forEach { sf ->
            FilterChip(
              selected = statusFilter == sf,
              onClick = { statusFilter = sf },
              label = { Text(sf.labelFa) },
            )
          }
          DateFilter.entries.forEach { df ->
            FilterChip(
              selected = dateFilter == df,
              onClick = { dateFilter = df },
              label = { Text(df.labelFa) },
            )
          }
        }
      }

      if (filteredGames.isEmpty()) {
        item {
          EmptyStateBox(
            icon = Icons.Outlined.History,
            title = if (games.isEmpty()) "هنوز مسابقه‌ای ثبت نشده است" else "مسابقه‌ای یافت نشد",
            subtitle =
              if (games.isEmpty()) "با شروع اولین مسابقه، تاریخچه بازی‌های شما اینجا نمایش داده می‌شود."
              else "فیلترهای جستجو یا تاریخ را تغییر دهید.",
            actionLabel = if (games.isEmpty()) "شروع مسابقه جدید" else null,
            onAction = if (games.isEmpty()) onNewGame else null,
          )
        }
      } else {
        items(filteredGames, key = { it.id }) { game ->
          val totals = calculateMatchTotals(game.rounds, game.targetScore)
          val isActive = game.status == GameStatus.ACTIVE

          ShelemCard(
            modifier = Modifier.fillMaxWidth().testTag("history_game_${game.id}"),
            onClick = { onOpenGame(game.id) },
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              StatusPill(
                text = game.status.labelFa,
                containerColor =
                  if (isActive) MaterialTheme.colorScheme.primaryContainer
                  else colors.successContainer,
                contentColor =
                  if (isActive) MaterialTheme.colorScheme.primary else colors.success,
              )
              Text(
                text = formatPersianDate(game.updatedAt, numberFormat, includeTime = true),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = game.teamA.name,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "${game.teamA.players[0]} • ${game.teamA.players[1]}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Text(
                text = formatNumber(totals.totalScoreA, numberFormat),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color =
                  if (game.winner == TeamId.A) colors.success
                  else MaterialTheme.colorScheme.onSurface,
              )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = game.teamB.name,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "${game.teamB.players[0]} • ${game.teamB.players[1]}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Text(
                text = formatNumber(totals.totalScoreB, numberFormat),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color =
                  if (game.winner == TeamId.B) colors.success
                  else MaterialTheme.colorScheme.onSurface,
              )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text =
                  "${formatNumber(game.rounds.size, numberFormat)} دور • هدف ${
                    formatNumber(game.targetScore, numberFormat)
                  }",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                  onClick = { gamePendingDelete = game },
                  modifier = Modifier.size(48.dp).testTag("delete_game_${game.id}"),
                ) {
                  Icon(
                    Icons.Outlined.Delete,
                    contentDescription = "حذف مسابقه",
                    tint = colors.danger,
                  )
                }
                OutlinedButton(
                  onClick = { onOpenGame(game.id) },
                  modifier = Modifier.height(48.dp),
                ) {
                  Icon(
                    imageVector =
                      if (isActive) Icons.Outlined.PlayArrow else Icons.Outlined.Visibility,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(if (isActive) "ادامه" else "جزئیات")
                }
              }
            }
          }
        }
      }
    }
  }

  if (gamePendingDelete != null) {
    val g = gamePendingDelete!!
    ConfirmActionDialog(
      title = "حذف مسابقه",
      message =
        "آیا از حذف مسابقه «${g.teamA.name} در برابر ${g.teamB.name}» اطمینان دارید؟ این عمل غیرقابل بازگشت است.",
      confirmLabel = "حذف مسابقه",
      isDestructive = true,
      onConfirm = {
        gamePendingDelete = null
        onDeleteGame(g.id)
      },
      onDismiss = { gamePendingDelete = null },
    )
  }
}
