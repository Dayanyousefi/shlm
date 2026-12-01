package com.example.ui.navigation

object Routes {
  const val HOME = "home"
  const val HISTORY = "history"
  const val STATS = "stats"
  const val SETTINGS = "settings"
  const val NEW_GAME = "new_game"
  const val QUICK_CALCULATOR = "quick_calculator"
  const val ACTIVE_GAME = "active_game/{gameId}"
  const val ROUND_ENTRY = "round_entry/{gameId}"
  const val ROUND_EDIT = "round_edit/{gameId}/{roundId}"

  fun activeGame(gameId: String): String = "active_game/$gameId"

  fun roundEntry(gameId: String): String = "round_entry/$gameId"

  fun roundEdit(gameId: String, roundId: String): String = "round_edit/$gameId/$roundId"
}
