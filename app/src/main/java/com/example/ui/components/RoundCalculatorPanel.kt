package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.CardBreakdown
import com.example.domain.CardOwner
import com.example.domain.DEFAULT_RULES
import com.example.domain.InputMode
import com.example.domain.ScoringCard
import com.example.domain.ScoringRank
import com.example.domain.ScoringRules
import com.example.domain.Suit
import com.example.domain.TeamId
import com.example.engine.ALL_SCORING_CARDS
import com.example.engine.CardCalculationInput
import com.example.engine.RoundValidationRequest
import com.example.engine.SettlementInput
import com.example.engine.calculateActualScores
import com.example.engine.calculateRecordedScores
import com.example.engine.validateRound
import com.example.ui.theme.ShelemTheme
import com.example.util.formatNumber
import com.example.util.parseLocalizedInt

data class RoundCalculatorDraft(
  val declaringTeam: TeamId,
  val bid: Int,
  val actualScoreA: Int,
  val actualScoreB: Int,
  val inputMode: InputMode,
  val isYasa: Boolean,
  val isShelem: Boolean,
  val cardInput: CardCalculationInput?,
  val isValid: Boolean,
  val errors: List<String>,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoundCalculatorPanel(
  teamAName: String,
  teamBName: String,
  rules: ScoringRules = DEFAULT_RULES,
  initialDeclaringTeam: TeamId = TeamId.A,
  initialBid: Int = 115,
  initialActualScoreA: Int = 115,
  initialActualScoreB: Int = 50,
  initialInputMode: InputMode = InputMode.MANUAL,
  initialIsYasa: Boolean = false,
  initialIsShelem: Boolean = false,
  initialBreakdown: CardBreakdown? = null,
  currentTotalA: Int? = null,
  currentTotalB: Int? = null,
  submitLabel: String,
  onResetExtra: (() -> Unit)? = null,
  onSubmit: ((RoundCalculatorDraft) -> Unit)? = null,
) {
  val numberFormat = ShelemTheme.numberFormat
  val colors = ShelemTheme.colors

  var declaringTeam by remember { mutableStateOf(initialDeclaringTeam) }
  var bid by remember { mutableIntStateOf(initialBid) }
  var bidText by remember { mutableStateOf(initialBid.toString()) }
  var inputMode by remember { mutableStateOf(initialInputMode) }
  var isYasa by remember { mutableStateOf(initialIsYasa) }
  var isShelem by remember { mutableStateOf(initialIsShelem) }

  // Simplified Manual Mode: count either Declarer's points or Defender's points; the other is automatic (165 - X).
  var countDefenderInManual by remember { mutableStateOf(false) }
  val initialManualDisplayed =
    if (initialDeclaringTeam == TeamId.A) initialActualScoreA else initialActualScoreB
  var manualFocusedScoreText by remember { mutableStateOf(initialManualDisplayed.toString()) }

  // Simplified Card Calculator: tap cards for one side (default Defender since fewer cards!) and remaining auto-assigns to Declarer.
  var countDefenderCards by remember { mutableStateOf(true) }
  var showAdvancedKittyAssign by remember { mutableStateOf(false) }

  val cardAssignments = remember {
    mutableStateMapOf<String, CardOwner>().apply {
      ALL_SCORING_CARDS.forEach { put(it.id, CardOwner.NONE) }
      if (initialBreakdown != null) {
        initialBreakdown.teamACards.forEach { put(it.id, CardOwner.TEAM_A) }
        initialBreakdown.teamBCards.forEach { put(it.id, CardOwner.TEAM_B) }
        initialBreakdown.kittyScoringCards.forEach { put(it.id, CardOwner.KITTY) }
      }
    }
  }

  // In simple card mode, unselected cards belong to the other team; track explicitly selected cards when !showAdvancedKittyAssign
  var focusedTeamTricks by remember {
    mutableIntStateOf(
      if (initialBreakdown != null) {
        if (initialDeclaringTeam == TeamId.A) initialBreakdown.teamBTricks
        else initialBreakdown.teamATricks
      } else {
        4
      },
    )
  }

  val expectedPlayedTricks =
    if (rules.kittyCountsAsOneTrick) rules.trickCount - 1 else rules.trickCount

  // Sync simple manual input when switching declaring team or counting side
  fun currentManualScores(): Pair<Int, Int> {
    val entered = parseLocalizedInt(manualFocusedScoreText) ?: -1
    if (entered !in 0..rules.totalPoints) return -1 to -1
    val other = rules.totalPoints - entered
    val declarerScore = if (countDefenderInManual) other else entered
    val defenderScore = if (countDefenderInManual) entered else other
    return if (declaringTeam == TeamId.A) declarerScore to defenderScore
    else defenderScore to declarerScore
  }

  fun resetCalculator() {
    declaringTeam = TeamId.A
    bid = 115
    bidText = "115"
    isYasa = false
    isShelem = false
    countDefenderInManual = false
    manualFocusedScoreText = "115"
    countDefenderCards = true
    showAdvancedKittyAssign = false
    ALL_SCORING_CARDS.forEach { cardAssignments[it.id] = CardOwner.NONE }
    focusedTeamTricks = 4
    onResetExtra?.invoke()
  }

  // Build CardCalculationInput cleanly from either Simple Card Mode or Advanced Kitty Mode
  val defenderTeam = declaringTeam.opposite()
  val countedTeam = if (countDefenderCards) defenderTeam else declaringTeam

  val cardCalcInput =
    if (!showAdvancedKittyAssign) {
      val countedOwner =
        if (countedTeam == TeamId.A) CardOwner.TEAM_A else CardOwner.TEAM_B
      val selectedCards = ALL_SCORING_CARDS.filter { cardAssignments[it.id] == countedOwner }
      val remainingCards = ALL_SCORING_CARDS.filterNot { it in selectedCards }

      val teamACards = if (countedTeam == TeamId.A) selectedCards else remainingCards
      val teamBCards = if (countedTeam == TeamId.B) selectedCards else remainingCards

      val clampedTricks = focusedTeamTricks.coerceIn(0, expectedPlayedTricks)
      val otherTricks = expectedPlayedTricks - clampedTricks
      val teamATricks = if (countedTeam == TeamId.A) clampedTricks else otherTricks
      val teamBTricks = if (countedTeam == TeamId.B) clampedTricks else otherTricks

      CardCalculationInput(
        declaringTeam = declaringTeam,
        teamACards = teamACards,
        teamBCards = teamBCards,
        kittyScoringCards = emptyList(),
        kittyTotalCardCount = rules.kittyCardsCount,
        teamATricks = teamATricks,
        teamBTricks = teamBTricks,
      )
    } else {
      val teamACards = ALL_SCORING_CARDS.filter { cardAssignments[it.id] == CardOwner.TEAM_A }
      val teamBCards = ALL_SCORING_CARDS.filter { cardAssignments[it.id] == CardOwner.TEAM_B }
      val kittyCards = ALL_SCORING_CARDS.filter { cardAssignments[it.id] == CardOwner.KITTY }
      val clampedTricks = focusedTeamTricks.coerceIn(0, expectedPlayedTricks)
      val otherTricks = expectedPlayedTricks - clampedTricks
      val teamATricks = if (countedTeam == TeamId.A) clampedTricks else otherTricks
      val teamBTricks = if (countedTeam == TeamId.B) clampedTricks else otherTricks

      CardCalculationInput(
        declaringTeam = declaringTeam,
        teamACards = teamACards,
        teamBCards = teamBCards,
        kittyScoringCards = kittyCards,
        kittyTotalCardCount = rules.kittyCardsCount,
        teamATricks = teamATricks,
        teamBTricks = teamBTricks,
      )
    }

  val cardActualResult = calculateActualScores(cardCalcInput, rules)
  val (manualA, manualB) = currentManualScores()

  val activeActualA = if (inputMode == InputMode.CARDS) cardActualResult.actualScoreA else manualA
  val activeActualB = if (inputMode == InputMode.CARDS) cardActualResult.actualScoreB else manualB

  val validation =
    validateRound(
      request =
        RoundValidationRequest(
          declaringTeam = declaringTeam,
          bid = bid,
          actualScoreA = activeActualA,
          actualScoreB = activeActualB,
          isYasa = isYasa,
          isShelem = isShelem,
          inputMode = inputMode,
          cardInput = if (inputMode == InputMode.CARDS) cardCalcInput else null,
        ),
      rules = rules,
    )

  val settlement =
    calculateRecordedScores(
      input =
        SettlementInput(
          declaringTeam = declaringTeam,
          bid = bid,
          actualScoreA = activeActualA.coerceAtLeast(0),
          actualScoreB = activeActualB.coerceAtLeast(0),
          isYasa = isYasa,
          isShelem = isShelem,
        ),
      rules = rules,
    )

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    // 1. Declaring Team + Bid (Compact & Clear)
    ShelemCard(modifier = Modifier.fillMaxWidth()) {
      Text(
        text = "۱. کدام تیم خوانده است؟",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )
      Spacer(modifier = Modifier.height(8.dp))
      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
          selected = declaringTeam == TeamId.A,
          onClick = { declaringTeam = TeamId.A },
          shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
          modifier = Modifier.testTag("declarer_team_a_button"),
        ) {
          Text(teamAName, fontWeight = FontWeight.Bold)
        }
        SegmentedButton(
          selected = declaringTeam == TeamId.B,
          onClick = { declaringTeam = TeamId.B },
          shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
          modifier = Modifier.testTag("declarer_team_b_button"),
        ) {
          Text(teamBName, fontWeight = FontWeight.Bold)
        }
      }

      Spacer(modifier = Modifier.height(14.dp))
      Text(
        text = "۲. مبلغ تعهد (خوانده)",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )
      Spacer(modifier = Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
          IconButton(
            onClick = {
              val next = (bid - rules.bidStep).coerceAtLeast(rules.minBid)
              bid = next
              bidText = next.toString()
              if (next < rules.totalPoints) isShelem = false
            },
            modifier = Modifier.size(48.dp).testTag("bid_minus_button"),
          ) {
            Icon(Icons.Outlined.Remove, contentDescription = "کاهش خوانده")
          }
        }

        OutlinedTextField(
          value = bidText,
          onValueChange = { raw ->
            bidText = raw
            parseLocalizedInt(raw)?.let { parsed ->
              bid = parsed
              isShelem = parsed == rules.totalPoints && rules.shelemEnabled
            }
          },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          textStyle =
            MaterialTheme.typography.titleLarge.copy(
              textAlign = TextAlign.Center,
              fontWeight = FontWeight.ExtraBold,
            ),
          modifier = Modifier.weight(1f).testTag("bid_input"),
        )

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
          IconButton(
            onClick = {
              val next = (bid + rules.bidStep).coerceAtMost(rules.maxBid)
              bid = next
              bidText = next.toString()
              if (next == rules.totalPoints && rules.shelemEnabled) isShelem = true
            },
            modifier = Modifier.size(48.dp).testTag("bid_plus_button"),
          ) {
            Icon(Icons.Outlined.Add, contentDescription = "افزایش خوانده")
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        listOf(100, 105, 110, 115, 120, 125, 130, 140, 165).forEach { preset ->
          FilterChip(
            selected = bid == preset,
            onClick = {
              bid = preset
              bidText = preset.toString()
              isShelem = preset == rules.totalPoints && rules.shelemEnabled
            },
            label = { Text(formatNumber(preset, numberFormat)) },
          )
        }
      }

      if (rules.yasaEnabled || rules.shelemEnabled) {
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          if (rules.yasaEnabled) {
            FilterChip(
              selected = isYasa,
              onClick = {
                isYasa = !isYasa
                if (isYasa) isShelem = false
              },
              label = { Text("یاسا") },
              modifier = Modifier.testTag("yasa_toggle_chip"),
            )
          }
          if (rules.shelemEnabled) {
            FilterChip(
              selected = isShelem,
              onClick = {
                isShelem = !isShelem
                if (isShelem) {
                  isYasa = false
                  bid = rules.totalPoints
                  bidText = rules.totalPoints.toString()
                }
              },
              label = { Text("شلم (${formatNumber(rules.totalPoints, numberFormat)})") },
              modifier = Modifier.testTag("shelem_toggle_chip"),
            )
          }
        }
      }
    }

    // 2. Simple Score Entry vs Simple Card Counter
    ShelemCard(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "۳. امتیاز دست",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
      }
      Spacer(modifier = Modifier.height(8.dp))

      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
          selected = inputMode == InputMode.MANUAL,
          onClick = { inputMode = InputMode.MANUAL },
          shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
          modifier = Modifier.testTag("mode_manual_button"),
        ) {
          Text("ورود سریع عدد")
        }
        SegmentedButton(
          selected = inputMode == InputMode.CARDS,
          onClick = { inputMode = InputMode.CARDS },
          shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
          modifier = Modifier.testTag("mode_cards_button"),
        ) {
          Text("شمارش کارت‌ها")
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      if (inputMode == InputMode.MANUAL) {
        val declarerName = if (declaringTeam == TeamId.A) teamAName else teamBName
        val defenderName = if (declaringTeam == TeamId.A) teamBName else teamAName
        val targetLabelName = if (countDefenderInManual) defenderName else declarerName
        val otherLabelName = if (countDefenderInManual) declarerName else defenderName

        // Let user enter EITHER declarer score OR defender score (counting the smaller pile is super easy!)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = !countDefenderInManual,
            onClick = {
              if (countDefenderInManual) {
                val cur = parseLocalizedInt(manualFocusedScoreText)
                if (cur != null && cur in 0..rules.totalPoints) {
                  manualFocusedScoreText = (rules.totalPoints - cur).toString()
                }
                countDefenderInManual = false
              }
            },
            label = { Text("امتیاز $declarerName (حاکم)") },
            modifier = Modifier.weight(1f),
          )
          FilterChip(
            selected = countDefenderInManual,
            onClick = {
              if (!countDefenderInManual) {
                val cur = parseLocalizedInt(manualFocusedScoreText)
                if (cur != null && cur in 0..rules.totalPoints) {
                  manualFocusedScoreText = (rules.totalPoints - cur).toString()
                }
                countDefenderInManual = true
              }
            },
            label = { Text("امتیاز $defenderName (حریف)") },
            modifier = Modifier.weight(1f),
          )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
          ) {
            IconButton(
              onClick = {
                val cur = parseLocalizedInt(manualFocusedScoreText) ?: 0
                manualFocusedScoreText = (cur - 5).coerceAtLeast(0).toString()
              },
              modifier = Modifier.size(48.dp),
            ) {
              Icon(Icons.Outlined.Remove, contentDescription = "کاهش ۵ امتیاز")
            }
          }

          OutlinedTextField(
            value = manualFocusedScoreText,
            onValueChange = { manualFocusedScoreText = it },
            label = { Text("امتیاز واقعی $targetLabelName") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle =
              MaterialTheme.typography.titleLarge.copy(
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold,
              ),
            modifier = Modifier.weight(1f).testTag("manual_score_a_input"),
          )

          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
          ) {
            IconButton(
              onClick = {
                val cur = parseLocalizedInt(manualFocusedScoreText) ?: 0
                manualFocusedScoreText = (cur + 5).coerceAtMost(rules.totalPoints).toString()
              },
              modifier = Modifier.size(48.dp),
            ) {
              Icon(Icons.Outlined.Add, contentDescription = "افزایش ۵ امتیاز")
            }
          }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Quick preset score pills depending on which pile is being entered
        val quickScores =
          if (countDefenderInManual) listOf(0, 15, 25, 35, 45, 50, 65, 80)
          else listOf(85, 100, 115, 120, 130, 140, 150, 165)

        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          quickScores.forEach { pts ->
            val currentParsed = parseLocalizedInt(manualFocusedScoreText)
            FilterChip(
              selected = currentParsed == pts,
              onClick = { manualFocusedScoreText = pts.toString() },
              label = { Text(formatNumber(pts, numberFormat)) },
            )
          }
        }

        val parsedVal = parseLocalizedInt(manualFocusedScoreText)
        if (parsedVal != null && parsedVal in 0..rules.totalPoints) {
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text =
              "امتیاز خودکار $otherLabelName: ${
                formatNumber(rules.totalPoints - parsedVal, numberFormat)
              } از ${formatNumber(rules.totalPoints, numberFormat)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        // Simple Card Counter Mode!
        val declarerName = if (declaringTeam == TeamId.A) teamAName else teamBName
        val defenderName = if (declaringTeam == TeamId.A) teamBName else teamAName
        val countedName = if (countDefenderCards) defenderName else declarerName

        Text(
          text = "کافیست کارت‌ها و دست‌های یک تیم را بزنید؛ بقیه امتیاز از ۱۶۵ خودکار محاسبه می‌شود:",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = countDefenderCards,
            onClick = {
              countDefenderCards = true
              showAdvancedKittyAssign = false
            },
            label = { Text("شمارش $defenderName (حریف)") },
            modifier = Modifier.weight(1f),
          )
          FilterChip(
            selected = !countDefenderCards,
            onClick = {
              countDefenderCards = false
              showAdvancedKittyAssign = false
            },
            label = { Text("شمارش $declarerName (حاکم)") },
            modifier = Modifier.weight(1f),
          )
        }

        Spacer(modifier = Modifier.height(10.dp))

        val countedOwner =
          if (countedTeam == TeamId.A) CardOwner.TEAM_A else CardOwner.TEAM_B

        // 3 Ranks x 4 Suits grid — 1 tap toggles!
        ScoringRank.entries.forEach { rank ->
          Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Suit.entries.forEach { suit ->
              val card = ScoringCard(suit = suit, rank = rank)
              val owner = cardAssignments[card.id] ?: CardOwner.NONE
              val isSelected =
                if (!showAdvancedKittyAssign) owner == countedOwner
                else owner != CardOwner.NONE

              val (bgColor, borderColor) =
                when {
                  !showAdvancedKittyAssign && isSelected ->
                    MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
                  showAdvancedKittyAssign && owner == CardOwner.TEAM_A ->
                    MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
                  showAdvancedKittyAssign && owner == CardOwner.TEAM_B ->
                    colors.successContainer to colors.success
                  showAdvancedKittyAssign && owner == CardOwner.KITTY ->
                    colors.warningContainer to colors.warning
                  else ->
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f) to colors.border
                }

              Surface(
                onClick = {
                  if (!showAdvancedKittyAssign) {
                    cardAssignments[card.id] =
                      if (owner == countedOwner) CardOwner.NONE else countedOwner
                  } else {
                    val kittyCount =
                      ALL_SCORING_CARDS.count { cardAssignments[it.id] == CardOwner.KITTY }
                    cardAssignments[card.id] =
                      when (owner) {
                        CardOwner.NONE -> CardOwner.TEAM_A
                        CardOwner.TEAM_A -> CardOwner.TEAM_B
                        CardOwner.TEAM_B ->
                          if (kittyCount < rules.kittyCardsCount) CardOwner.KITTY
                          else CardOwner.NONE
                        CardOwner.KITTY -> CardOwner.NONE
                      }
                  }
                },
                shape = RoundedCornerShape(12.dp),
                color = bgColor,
                border = BorderStroke(1.5.dp, borderColor),
                modifier =
                  Modifier.weight(1f).height(58.dp).testTag("card_${suit.name}_${rank.name}"),
              ) {
                Column(
                  modifier = Modifier.padding(4.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.Center,
                ) {
                  Text(
                    text = "${rank.shortLabel} ${suit.symbol}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (suit.isRed) colors.cardSuitRed else colors.cardSuitDark,
                  )
                  if (showAdvancedKittyAssign) {
                    val tag =
                      when (owner) {
                        CardOwner.TEAM_A -> "الف"
                        CardOwner.TEAM_B -> "ب"
                        CardOwner.KITTY -> "زمین"
                        CardOwner.NONE -> "—"
                      }
                    Text(
                      text = tag,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  } else if (isSelected) {
                    Text(
                      text = "+${formatNumber(rank.points, numberFormat)}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.primary,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(4.dp))
        // Simple Tricks Stepper for the counted team
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "دست‌های $countedName",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text =
                "تیم مقابل: ${
                  formatNumber(expectedPlayedTricks - focusedTeamTricks, numberFormat)
                } دست (+ ۱ زمین)",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
              IconButton(
                onClick = { if (focusedTeamTricks > 0) focusedTeamTricks-- },
                enabled = focusedTeamTricks > 0,
                modifier = Modifier.size(48.dp).testTag("tricks_minus"),
              ) {
                Icon(Icons.Outlined.Remove, contentDescription = "کاهش دست")
              }
            }
            Text(
              text = formatNumber(focusedTeamTricks, numberFormat),
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.ExtraBold,
              modifier = Modifier.width(36.dp),
              textAlign = TextAlign.Center,
            )
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
              IconButton(
                onClick = { if (focusedTeamTricks < expectedPlayedTricks) focusedTeamTricks++ },
                enabled = focusedTeamTricks < expectedPlayedTricks,
                modifier = Modifier.size(48.dp).testTag("tricks_plus"),
              ) {
                Icon(Icons.Outlined.Add, contentDescription = "افزایش دست")
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text =
              "$teamAName: ${formatNumber(cardActualResult.actualScoreA, numberFormat)} | $teamBName: ${
                formatNumber(cardActualResult.actualScoreB, numberFormat)
              }",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
          TextButton(
            onClick = { showAdvancedKittyAssign = !showAdvancedKittyAssign },
          ) {
            Text(if (showAdvancedKittyAssign) "حالت ساده" else "تفکیک زمین")
          }
        }

        AnimatedVisibility(visible = showAdvancedKittyAssign) {
          Text(
            text = "با زدن هر کارت بین تیم الف ← تیم ب ← زمین ← خالی جابجا می‌شود.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    // 3. Crystal-Clear Final Settlement Banner
    ShelemCard(
      modifier = Modifier.fillMaxWidth(),
      containerColor =
        if (validation.isValid) {
          if (settlement.success) colors.successContainer.copy(alpha = 0.5f)
          else colors.dangerContainer.copy(alpha = 0.5f)
        } else {
          MaterialTheme.colorScheme.surface
        },
    ) {
      if (!validation.isValid) {
        validation.errors.forEach { err ->
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(vertical = 2.dp),
          ) {
            Icon(
              Icons.Outlined.ErrorOutline,
              contentDescription = null,
              tint = colors.danger,
              modifier = Modifier.size(18.dp),
            )
            Text(text = err, style = MaterialTheme.typography.bodySmall, color = colors.danger)
          }
        }
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "امتیاز نهایی این دور",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          StatusPill(
            text =
              when {
                isYasa -> "یاسا (باخت تعهد)"
                settlement.success -> "تعهد موفق"
                else -> "شکست تعهد"
              },
            containerColor = if (settlement.success) colors.success else colors.danger,
            contentColor = if (settlement.success) colors.onSuccess else colors.onDanger,
          )
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = colors.border.copy(alpha = 0.5f))
        Spacer(modifier = Modifier.height(10.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(teamAName, style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(4.dp))
            ScoreBadge(score = settlement.recordedScoreA)
            if (currentTotalA != null) {
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "جمع: ${formatNumber(currentTotalA + settlement.recordedScoreA, numberFormat)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(teamBName, style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(4.dp))
            ScoreBadge(score = settlement.recordedScoreB)
            if (currentTotalB != null) {
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "جمع: ${formatNumber(currentTotalB + settlement.recordedScoreB, numberFormat)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }

    // 4. Bottom Action Row
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      OutlinedButton(
        onClick = { resetCalculator() },
        modifier =
          Modifier.weight(1f).height(52.dp).testTag("reset_calculator_button"),
      ) {
        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("پاک کردن")
      }

      if (onSubmit != null) {
        Button(
          onClick = {
            onSubmit(
              RoundCalculatorDraft(
                declaringTeam = declaringTeam,
                bid = bid,
                actualScoreA = activeActualA,
                actualScoreB = activeActualB,
                inputMode = inputMode,
                isYasa = isYasa,
                isShelem = isShelem,
                cardInput = if (inputMode == InputMode.CARDS) cardCalcInput else null,
                isValid = validation.isValid,
                errors = validation.errors,
              ),
            )
          },
          enabled = validation.isValid,
          modifier = Modifier.weight(1.6f).height(52.dp).testTag("submit_round_button"),
        ) {
          Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(submitLabel, fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}
