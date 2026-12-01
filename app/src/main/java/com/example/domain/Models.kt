package com.example.domain

import com.squareup.moshi.JsonClass

enum class TeamId(val defaultNameFa: String) {
  A("تیم الف"),
  B("تیم ب");

  fun opposite(): TeamId = if (this == A) B else A
}

enum class Suit(val labelFa: String, val symbol: String, val isRed: Boolean) {
  SPADES("پیک", "♠", false),
  HEARTS("دل", "♥", true),
  DIAMONDS("خشت", "♦", true),
  CLUBS("گشنیز", "♣", false),
}

enum class ScoringRank(val points: Int, val labelFa: String, val shortLabel: String) {
  ACE(10, "تک", "A"),
  TEN(10, "ده", "۱۰"),
  FIVE(5, "پنج", "۵"),
}

@JsonClass(generateAdapter = true)
data class ScoringCard(
  val suit: Suit,
  val rank: ScoringRank,
) {
  val id: String
    get() = "${suit.name}_${rank.name}"
}

enum class CardOwner(val labelFa: String) {
  NONE("توزیع‌نشده"),
  TEAM_A("تیم الف"),
  TEAM_B("تیم ب"),
  KITTY("زمین"),
}

enum class OpponentSettlementMode(val labelFa: String, val descriptionFa: String) {
  ACTUAL(
    labelFa = "امتیاز واقعی حریف",
    descriptionFa = "تیم مدافع دقیقاً امتیازهای گرفته‌شده خود را دریافت می‌کند.",
  ),
  REMAINDER(
    labelFa = "باقیمانده از کل امتیاز",
    descriptionFa = "امتیاز تیم مدافع برابر تفاضل کل امتیاز (۱۶۵) منهای امتیاز واقعی تیم حاکم است.",
  ),
}

enum class ContractSuccessMode {
  ACTUAL,
}

enum class ContractFailureMode {
  BID,
}

enum class YasaMode {
  NORMAL,
}

enum class GameStatus(val labelFa: String) {
  ACTIVE("در حال انجام"),
  FINISHED("پایان‌یافته"),
}

enum class InputMode(val labelFa: String) {
  MANUAL("دستی"),
  CARDS("کارت‌شمار"),
}

enum class ThemePreference(val labelFa: String) {
  SYSTEM("پیروی از سیستم"),
  LIGHT("روشن"),
  DARK("تیره"),
}

enum class NumberFormatPreference(val labelFa: String) {
  PERSIAN("ارقام فارسی (۱۲۳)"),
  LATIN("ارقام لاتین (123)"),
}

@JsonClass(generateAdapter = true)
data class CardPointsConfig(
  val ace: Int = 10,
  val ten: Int = 10,
  val five: Int = 5,
  val other: Int = 0,
)

@JsonClass(generateAdapter = true)
data class ScoringRules(
  val totalPoints: Int = 165,
  val deckSize: Int = 52,
  val jokersEnabled: Boolean = false,
  val cardPoints: CardPointsConfig = CardPointsConfig(),
  val trickCount: Int = 13,
  val pointsPerTrick: Int = 5,
  val contractSuccessMode: ContractSuccessMode = ContractSuccessMode.ACTUAL,
  val contractFailureMode: ContractFailureMode = ContractFailureMode.BID,
  val yasaMode: YasaMode = YasaMode.NORMAL,
  val opponentSettlementMode: OpponentSettlementMode = OpponentSettlementMode.ACTUAL,
  val kittyCardsCount: Int = 4,
  val kittyCountsAsOneTrick: Boolean = true,
  val kittyCardPointsAwardedToDeclarer: Boolean = true,
  val yasaEnabled: Boolean = true,
  val shelemEnabled: Boolean = true,
  val minBid: Int = 85,
  val maxBid: Int = 165,
  val bidStep: Int = 5,
)

val DEFAULT_RULES = ScoringRules()

@JsonClass(generateAdapter = true)
data class Team(
  val id: TeamId,
  val name: String,
  val players: List<String>,
) {
  init {
    require(players.size == 2) { "هر تیم باید دقیقاً دو بازیکن داشته باشد." }
  }
}

@JsonClass(generateAdapter = true)
data class CardBreakdown(
  val teamACards: List<ScoringCard>,
  val teamBCards: List<ScoringCard>,
  val kittyScoringCards: List<ScoringCard>,
  val kittyTotalCardCount: Int = 4,
  val teamATricks: Int,
  val teamBTricks: Int,
  val teamACardPoints: Int,
  val teamBCardPoints: Int,
  val teamATrickPoints: Int,
  val teamBTrickPoints: Int,
  val kittyCardPoints: Int,
  val kittyTrickPoints: Int,
)

@JsonClass(generateAdapter = true)
data class Round(
  val id: String,
  val roundNumber: Int,
  val declaringTeam: TeamId,
  val bid: Int,
  val actualScoreA: Int,
  val actualScoreB: Int,
  val recordedScoreA: Int,
  val recordedScoreB: Int,
  val inputMode: InputMode,
  val isYasa: Boolean = false,
  val isShelem: Boolean = false,
  val cardBreakdown: CardBreakdown? = null,
  val createdAt: Long,
)

@JsonClass(generateAdapter = true)
data class Game(
  val id: String,
  val teamA: Team,
  val teamB: Team,
  val targetScore: Int,
  val rulesSnapshot: ScoringRules,
  val rounds: List<Round>,
  val status: GameStatus,
  val winner: TeamId? = null,
  val createdAt: Long,
  val updatedAt: Long,
)

@JsonClass(generateAdapter = true)
data class AppSettings(
  val defaultTargetScore: Int = 1000,
  val defaultRules: ScoringRules = DEFAULT_RULES,
  val theme: ThemePreference = ThemePreference.SYSTEM,
  val numberFormat: NumberFormatPreference = NumberFormatPreference.PERSIAN,
)
