package com.example.engine

import com.example.domain.DEFAULT_RULES
import com.example.domain.InputMode
import com.example.domain.ScoringRules
import com.example.domain.TeamId

data class RoundValidationResult(
  val isValid: Boolean,
  val errors: List<String> = emptyList(),
)

data class RoundValidationRequest(
  val declaringTeam: TeamId,
  val bid: Int,
  val actualScoreA: Int,
  val actualScoreB: Int,
  val isYasa: Boolean = false,
  val isShelem: Boolean = false,
  val inputMode: InputMode = InputMode.MANUAL,
  val cardInput: CardCalculationInput? = null,
)

/**
 * Validates round inputs before settlement and persistence.
 * Enforces valid bid ranges, non-negative multiples of 5 (when bidStep == 5),
 * total points equal to rules.totalPoints (165), and card/trick constraints in card mode.
 */
fun validateRound(
  request: RoundValidationRequest,
  rules: ScoringRules = DEFAULT_RULES,
): RoundValidationResult {
  val errors = mutableListOf<String>()

  if (request.bid < rules.minBid || request.bid > rules.maxBid) {
    errors.add("مبلغ تعهد (خوانده) باید بین ${rules.minBid} تا ${rules.maxBid} باشد.")
  } else if (rules.bidStep > 1 && request.bid % rules.bidStep != 0) {
    errors.add("مبلغ تعهد باید مضربی از ${rules.bidStep} باشد.")
  }

  if (request.isYasa && !rules.yasaEnabled) {
    errors.add("قانون یاسا در تنظیمات این مسابقه غیرفعال است.")
  }

  if (request.isShelem && !rules.shelemEnabled) {
    errors.add("قانون شلم در تنظیمات این مسابقه غیرفعال است.")
  }

  if (request.actualScoreA < 0 || request.actualScoreB < 0) {
    errors.add("امتیاز واقعی تیم‌ها نمی‌تواند منفی باشد.")
  }

  if (request.actualScoreA % 5 != 0 || request.actualScoreB % 5 != 0) {
    errors.add("در بازی شلم، امتیاز واقعی تیم‌ها باید مضربی از ۵ باشد.")
  }

  if (request.actualScoreA + request.actualScoreB != rules.totalPoints) {
    errors.add(
      "مجموع امتیاز واقعی دو تیم (${request.actualScoreA + request.actualScoreB}) باید برابر ${rules.totalPoints} باشد.",
    )
  }

  if (request.inputMode == InputMode.CARDS) {
    val cardInput = request.cardInput
    if (cardInput == null) {
      errors.add("اطلاعات کارت‌های محاسبه‌گر ناقص است.")
    } else {
      val allAssigned =
        cardInput.teamACards + cardInput.teamBCards + cardInput.kittyScoringCards
      if (!hasValidScoringDeckCounts(allAssigned)) {
        errors.add("کارت تکراری یا تعداد بیش از حد مجاز (حداکثر ۴ تک، ۴ ده، ۴ پنج) ثبت شده است.")
      }

      if (allAssigned.size != ALL_SCORING_CARDS.size) {
        errors.add("همه ۱۲ کارت امتیازی (۴ تک، ۴ ده، ۴ پنج) باید بین دو تیم و زمین توزیع شوند.")
      }

      val kittyResult =
        calculateKittyPoints(
          kittyScoringCards = cardInput.kittyScoringCards,
          kittyTotalCardCount = cardInput.kittyTotalCardCount,
          rules = rules,
        )
      if (!kittyResult.isValid && kittyResult.errorMessage != null) {
        errors.add(kittyResult.errorMessage)
      }

      if (cardInput.teamATricks < 0 || cardInput.teamBTricks < 0) {
        errors.add("تعداد دست‌های هیچ تیمی نمی‌تواند منفی باشد.")
      }

      val expectedPlayedTricks =
        if (rules.kittyCountsAsOneTrick) rules.trickCount - 1 else rules.trickCount
      if (cardInput.teamATricks + cardInput.teamBTricks != expectedPlayedTricks) {
        errors.add(
          "مجموع دست‌های بازی‌شده باید دقیقاً $expectedPlayedTricks دست باشد (به همراه ۱ دست زمین = ${rules.trickCount} دست).",
        )
      }

      val actualScores = calculateActualScores(cardInput, rules)
      if (actualScores.totalPoints != rules.totalPoints) {
        errors.add("مجموع امتیاز کارت‌ها و دست‌ها باید دقیقاً ${rules.totalPoints} شود.")
      }
    }
  }

  return RoundValidationResult(isValid = errors.isEmpty(), errors = errors)
}
