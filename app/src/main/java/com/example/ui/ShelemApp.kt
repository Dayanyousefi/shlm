package com.example.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.navigation.Routes
import com.example.ui.screens.ActiveGameScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NewGameScreen
import com.example.ui.screens.QuickCalculatorScreen
import com.example.ui.screens.RoundEntryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatisticsScreen
import com.example.ui.theme.ShelemScoreTheme
import com.example.ui.theme.ShelemTheme

private data class TopLevelTab(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

private val TOP_LEVEL_TABS =
  listOf(
    TopLevelTab(
      route = Routes.HOME,
      label = "خانه",
      selectedIcon = Icons.Filled.Home,
      unselectedIcon = Icons.Outlined.Home,
    ),
    TopLevelTab(
      route = Routes.HISTORY,
      label = "تاریخچه",
      selectedIcon = Icons.Filled.History,
      unselectedIcon = Icons.Outlined.History,
    ),
    TopLevelTab(
      route = Routes.STATS,
      label = "آمار",
      selectedIcon = Icons.Filled.BarChart,
      unselectedIcon = Icons.Outlined.BarChart,
    ),
    TopLevelTab(
      route = Routes.SETTINGS,
      label = "تنظیمات",
      selectedIcon = Icons.Filled.Settings,
      unselectedIcon = Icons.Outlined.Settings,
    ),
  )

@Composable
fun ShelemApp(appViewModel: AppViewModel = viewModel()) {
  val settings by appViewModel.settings.collectAsStateWithLifecycle()
  val games by appViewModel.games.collectAsStateWithLifecycle()
  val statistics by appViewModel.statistics.collectAsStateWithLifecycle()
  val latestActiveGame by appViewModel.latestActiveGame.collectAsStateWithLifecycle()
  val feedback by appViewModel.feedback.collectAsStateWithLifecycle()
  val pendingBackup by appViewModel.pendingBackupImport.collectAsStateWithLifecycle()

  ShelemScoreTheme(
    themePreference = settings.theme,
    numberFormatPreference = settings.numberFormat,
  ) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showTopLevelNav = currentRoute in TOP_LEVEL_TABS.map { it.route }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(feedback) {
      val item = feedback ?: return@LaunchedEffect
      snackbarHostState.showSnackbar(item.message)
      appViewModel.clearFeedback()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useRail = maxWidth >= 600.dp

      Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
          SnackbarHost(hostState = snackbarHostState) { data ->
            Snackbar(
              snackbarData = data,
              containerColor =
                if (feedback?.isError == true) ShelemTheme.colors.danger
                else androidx.compose.material3.MaterialTheme.colorScheme.inverseSurface,
            )
          }
        },
        bottomBar = {
          if (showTopLevelNav && !useRail) {
            NavigationBar {
              TOP_LEVEL_TABS.forEach { tab ->
                val selected = currentRoute == tab.route
                NavigationBarItem(
                  selected = selected,
                  onClick = {
                    if (!selected) {
                      navController.navigate(tab.route) {
                        popUpTo(Routes.HOME) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                      }
                    }
                  },
                  icon = {
                    Icon(
                      imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                      contentDescription = tab.label,
                    )
                  },
                  label = { Text(tab.label) },
                )
              }
            }
          }
        },
      ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          if (showTopLevelNav && useRail) {
            NavigationRail {
              TOP_LEVEL_TABS.forEach { tab ->
                val selected = currentRoute == tab.route
                NavigationRailItem(
                  selected = selected,
                  onClick = {
                    if (!selected) {
                      navController.navigate(tab.route) {
                        popUpTo(Routes.HOME) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                      }
                    }
                  },
                  icon = {
                    Icon(
                      imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                      contentDescription = tab.label,
                    )
                  },
                  label = { Text(tab.label) },
                )
              }
            }
          }

          NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.weight(1f).fillMaxSize(),
          ) {
            composable(Routes.HOME) {
              HomeScreen(
                games = games,
                latestActiveGame = latestActiveGame,
                onQuickStartGame = {
                  appViewModel.createGame(
                    teamAName = "تیم ما",
                    teamAPlayers = "بازیکن ۱" to "بازیکن ۲",
                    teamBName = "تیم حریف",
                    teamBPlayers = "بازیکن ۳" to "بازیکن ۴",
                    targetScore = settings.defaultTargetScore,
                    rules = settings.defaultRules,
                  ) { created ->
                    navController.navigate(Routes.activeGame(created.id))
                  }
                },
                onNewGame = { navController.navigate(Routes.NEW_GAME) },
                onContinueGame = { id -> navController.navigate(Routes.activeGame(id)) },
                onQuickCalculator = { navController.navigate(Routes.QUICK_CALCULATOR) },
                onHistory = {
                  navController.navigate(Routes.HISTORY) {
                    popUpTo(Routes.HOME) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                  }
                },
                onStats = {
                  navController.navigate(Routes.STATS) {
                    popUpTo(Routes.HOME) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                  }
                },
                onSettings = {
                  navController.navigate(Routes.SETTINGS) {
                    popUpTo(Routes.HOME) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                  }
                },
              )
            }

            composable(Routes.NEW_GAME) {
              NewGameScreen(
                settings = settings,
                onBack = { navController.popBackStack() },
                onStartGame = { teamAName, teamAPlayers, teamBName, teamBPlayers, target, rules ->
                  appViewModel.createGame(
                    teamAName = teamAName,
                    teamAPlayers = teamAPlayers,
                    teamBName = teamBName,
                    teamBPlayers = teamBPlayers,
                    targetScore = target,
                    rules = rules,
                  ) { created ->
                    navController.navigate(Routes.activeGame(created.id)) {
                      popUpTo(Routes.NEW_GAME) { inclusive = true }
                    }
                  }
                },
              )
            }

            composable(
              route = Routes.ACTIVE_GAME,
              arguments = listOf(navArgument("gameId") { type = NavType.StringType }),
            ) { entry ->
              val gameId = entry.arguments?.getString("gameId") ?: ""
              val game = games.find { it.id == gameId }
              ActiveGameScreen(
                game = game,
                onBack = { navController.popBackStack() },
                onAddRound = { id -> navController.navigate(Routes.roundEntry(id)) },
                onEditRound = { gId, rId -> navController.navigate(Routes.roundEdit(gId, rId)) },
                onDeleteRound = { gId, rId -> appViewModel.deleteRound(gId, rId) },
                onUndoLatestRound = { gId -> appViewModel.undoLatestRound(gId) },
                onFinishGame = { gId -> appViewModel.finishGame(gId) },
                onResumeGame = { gId -> appViewModel.resumeGame(gId) },
                onUpdateGameSettings = { gId, aN, aP, bN, bP, t, r, recalc ->
                  appViewModel.updateGameSettings(gId, aN, aP, bN, bP, t, r, recalc)
                },
              )
            }

            composable(
              route = Routes.ROUND_ENTRY,
              arguments = listOf(navArgument("gameId") { type = NavType.StringType }),
            ) { entry ->
              val gameId = entry.arguments?.getString("gameId") ?: ""
              val game = games.find { it.id == gameId }
              RoundEntryScreen(
                game = game,
                editingRoundId = null,
                onBack = { navController.popBackStack() },
                onSaveNewRound = { gId, dec, bid, actA, actB, mode, yasa, shelem, cards, rId ->
                  appViewModel.addRound(
                    gameId = gId,
                    declaringTeam = dec,
                    bid = bid,
                    actualScoreA = actA,
                    actualScoreB = actB,
                    inputMode = mode,
                    isYasa = yasa,
                    isShelem = shelem,
                    cardInput = cards,
                    roundId = rId,
                  ) {
                    navController.popBackStack()
                  }
                },
                onSaveEditedRound = { _, _, _, _, _, _, _, _, _, _ -> },
              )
            }

            composable(
              route = Routes.ROUND_EDIT,
              arguments =
                listOf(
                  navArgument("gameId") { type = NavType.StringType },
                  navArgument("roundId") { type = NavType.StringType },
                ),
            ) { entry ->
              val gameId = entry.arguments?.getString("gameId") ?: ""
              val roundId = entry.arguments?.getString("roundId") ?: ""
              val game = games.find { it.id == gameId }
              RoundEntryScreen(
                game = game,
                editingRoundId = roundId,
                onBack = { navController.popBackStack() },
                onSaveNewRound = { _, _, _, _, _, _, _, _, _, _ -> },
                onSaveEditedRound = { gId, rId, dec, bid, actA, actB, mode, yasa, shelem, cards ->
                  appViewModel.updateRound(
                    gameId = gId,
                    roundId = rId,
                    declaringTeam = dec,
                    bid = bid,
                    actualScoreA = actA,
                    actualScoreB = actB,
                    inputMode = mode,
                    isYasa = yasa,
                    isShelem = shelem,
                    cardInput = cards,
                  ) {
                    navController.popBackStack()
                  }
                },
              )
            }

            composable(Routes.QUICK_CALCULATOR) {
              QuickCalculatorScreen(
                settings = settings,
                activeGames = games,
                onBack = { navController.popBackStack() },
                onSaveRoundToGame = { gId, dec, bid, actA, actB, mode, yasa, shelem, cards ->
                  appViewModel.addRound(
                    gameId = gId,
                    declaringTeam = dec,
                    bid = bid,
                    actualScoreA = actA,
                    actualScoreB = actB,
                    inputMode = mode,
                    isYasa = yasa,
                    isShelem = shelem,
                    cardInput = cards,
                  ) {
                    navController.navigate(Routes.activeGame(gId)) {
                      popUpTo(Routes.QUICK_CALCULATOR) { inclusive = true }
                    }
                  }
                },
              )
            }

            composable(Routes.HISTORY) {
              HistoryScreen(
                games = games,
                onOpenGame = { id -> navController.navigate(Routes.activeGame(id)) },
                onDeleteGame = { id -> appViewModel.deleteGame(id) },
                onNewGame = { navController.navigate(Routes.NEW_GAME) },
              )
            }

            composable(Routes.STATS) {
              StatisticsScreen(
                statistics = statistics,
                onNewGame = { navController.navigate(Routes.NEW_GAME) },
              )
            }

            composable(Routes.SETTINGS) {
              SettingsScreen(
                settings = settings,
                pendingBackup = pendingBackup,
                onSetDefaultTarget = appViewModel::setDefaultTargetScore,
                onSetTheme = appViewModel::setTheme,
                onSetNumberFormat = appViewModel::setNumberFormat,
                onSetOpponentMode = appViewModel::setOpponentSettlementMode,
                onUpdateDefaultRules = appViewModel::updateDefaultRules,
                onBuildBackupJson = appViewModel::buildBackupJson,
                onInspectBackupJson = appViewModel::inspectBackupJson,
                onConfirmRestoreBackup = appViewModel::confirmRestoreBackup,
                onDismissPendingBackup = appViewModel::dismissPendingBackup,
                onResetAllData = appViewModel::resetAllData,
                onShowMessage = appViewModel::showMessage,
              )
            }
          }
        }
      }
    }
  }
}
