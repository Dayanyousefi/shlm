package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupService
import com.example.data.backup.BackupSummary
import com.example.data.local.AppDatabase
import com.example.data.preferences.SettingsRepository
import com.example.data.repository.GameRepository
import com.example.domain.AppSettings
import com.example.domain.Game
import com.example.domain.GameStatus
import com.example.domain.InputMode
import com.example.domain.NumberFormatPreference
import com.example.domain.OpponentSettlementMode
import com.example.domain.ScoringRules
import com.example.domain.TeamId
import com.example.domain.ThemePreference
import com.example.engine.AppStatistics
import com.example.engine.CardCalculationInput
import com.example.engine.calculateStatistics
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class UiFeedback(
  val message: String,
  val isError: Boolean = false,
)

class AppViewModel(application: Application) : AndroidViewModel(application) {
  private val database = AppDatabase.getInstance(application)
  val gameRepository = GameRepository(database.gameDao())
  val settingsRepository = SettingsRepository(application)

  val games: StateFlow<List<Game>> =
    gameRepository.allGamesFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = emptyList(),
    )

  val settings: StateFlow<AppSettings> =
    settingsRepository.settingsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = AppSettings(),
    )

  val statistics: StateFlow<AppStatistics> =
    games
      .map { calculateStatistics(it) }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = calculateStatistics(emptyList()),
      )

  val latestActiveGame: StateFlow<Game?> =
    games
      .map { list -> list.firstOrNull { it.status == GameStatus.ACTIVE } }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null,
      )

  private val _feedback = MutableStateFlow<UiFeedback?>(null)
  val feedback: StateFlow<UiFeedback?> = _feedback.asStateFlow()

  private val _pendingBackupImport = MutableStateFlow<BackupSummary?>(null)
  val pendingBackupImport: StateFlow<BackupSummary?> = _pendingBackupImport.asStateFlow()

  fun clearFeedback() {
    _feedback.value = null
  }

  fun showMessage(message: String, isError: Boolean = false) {
    _feedback.value = UiFeedback(message = message, isError = isError)
  }

  fun createGame(
    teamAName: String,
    teamAPlayers: Pair<String, String>,
    teamBName: String,
    teamBPlayers: Pair<String, String>,
    targetScore: Int,
    rules: ScoringRules,
    onSuccess: (Game) -> Unit,
  ) {
    viewModelScope.launch {
      val result =
        gameRepository.createGame(
          teamAName = teamAName,
          teamAPlayers = teamAPlayers,
          teamBName = teamBName,
          teamBPlayers = teamBPlayers,
          targetScore = targetScore,
          rules = rules,
        )
      result
        .onSuccess { created -> onSuccess(created) }
        .onFailure { err -> showMessage(err.message ?: "خطا در ایجاد مسابقه", isError = true) }
    }
  }

  fun addRound(
    gameId: String,
    declaringTeam: TeamId,
    bid: Int,
    actualScoreA: Int,
    actualScoreB: Int,
    inputMode: InputMode,
    isYasa: Boolean,
    isShelem: Boolean,
    cardInput: CardCalculationInput?,
    roundId: String = UUID.randomUUID().toString(),
    onSuccess: () -> Unit,
  ) {
    viewModelScope.launch {
      gameRepository
        .addRound(
          gameId = gameId,
          declaringTeam = declaringTeam,
          bid = bid,
          actualScoreA = actualScoreA,
          actualScoreB = actualScoreB,
          inputMode = inputMode,
          isYasa = isYasa,
          isShelem = isShelem,
          cardInput = cardInput,
          roundId = roundId,
        )
        .onSuccess {
          showMessage("دور جدید با موفقیت ثبت شد.")
          onSuccess()
        }
        .onFailure { err -> showMessage(err.message ?: "خطا در ثبت دور", isError = true) }
    }
  }

  fun updateRound(
    gameId: String,
    roundId: String,
    declaringTeam: TeamId,
    bid: Int,
    actualScoreA: Int,
    actualScoreB: Int,
    inputMode: InputMode,
    isYasa: Boolean,
    isShelem: Boolean,
    cardInput: CardCalculationInput?,
    onSuccess: () -> Unit,
  ) {
    viewModelScope.launch {
      gameRepository
        .updateRound(
          gameId = gameId,
          roundId = roundId,
          declaringTeam = declaringTeam,
          bid = bid,
          actualScoreA = actualScoreA,
          actualScoreB = actualScoreB,
          inputMode = inputMode,
          isYasa = isYasa,
          isShelem = isShelem,
          cardInput = cardInput,
        )
        .onSuccess {
          showMessage("دور ویرایش و امتیاز کل به‌روزرسانی شد.")
          onSuccess()
        }
        .onFailure { err -> showMessage(err.message ?: "خطا در ویرایش دور", isError = true) }
    }
  }

  fun deleteRound(gameId: String, roundId: String) {
    viewModelScope.launch {
      gameRepository
        .deleteRound(gameId, roundId)
        .onSuccess { showMessage("دور حذف شد و امتیازها بازمحاسبه شدند.") }
        .onFailure { err -> showMessage(err.message ?: "خطا در حذف دور", isError = true) }
    }
  }

  fun undoLatestRound(gameId: String) {
    viewModelScope.launch {
      gameRepository
        .undoLatestRound(gameId)
        .onSuccess { showMessage("آخرین دور بازگردانی شد.") }
        .onFailure { err -> showMessage(err.message ?: "خطا در بازگردانی دور", isError = true) }
    }
  }

  fun updateGameSettings(
    gameId: String,
    teamAName: String,
    teamAPlayers: Pair<String, String>,
    teamBName: String,
    teamBPlayers: Pair<String, String>,
    targetScore: Int,
    rules: ScoringRules,
    recalculateExistingRounds: Boolean,
  ) {
    viewModelScope.launch {
      gameRepository
        .updateGameSettings(
          gameId = gameId,
          teamAName = teamAName,
          teamAPlayers = teamAPlayers,
          teamBName = teamBName,
          teamBPlayers = teamBPlayers,
          targetScore = targetScore,
          newRules = rules,
          recalculateExistingRounds = recalculateExistingRounds,
        )
        .onSuccess { showMessage("تنظیمات مسابقه ذخیره شد.") }
        .onFailure { err -> showMessage(err.message ?: "خطا در ذخیره تنظیمات", isError = true) }
    }
  }

  fun finishGame(gameId: String) {
    viewModelScope.launch {
      gameRepository
        .finishGame(gameId)
        .onSuccess { showMessage("مسابقه به پایان رسید.") }
        .onFailure { err -> showMessage(err.message ?: "خطا در پایان مسابقه", isError = true) }
    }
  }

  fun resumeGame(gameId: String) {
    viewModelScope.launch {
      gameRepository
        .resumeGame(gameId)
        .onSuccess { showMessage("مسابقه دوباره فعال شد.") }
        .onFailure { err -> showMessage(err.message ?: "خطا در ازسرگیری مسابقه", isError = true) }
    }
  }

  fun deleteGame(gameId: String) {
    viewModelScope.launch {
      gameRepository.deleteGame(gameId)
      showMessage("مسابقه با موفقیت حذف شد.")
    }
  }

  fun setDefaultTargetScore(targetScore: Int) {
    viewModelScope.launch { settingsRepository.setDefaultTargetScore(targetScore) }
  }

  fun setTheme(theme: ThemePreference) {
    viewModelScope.launch { settingsRepository.setTheme(theme) }
  }

  fun setNumberFormat(format: NumberFormatPreference) {
    viewModelScope.launch { settingsRepository.setNumberFormat(format) }
  }

  fun setOpponentSettlementMode(mode: OpponentSettlementMode) {
    viewModelScope.launch { settingsRepository.setOpponentSettlementMode(mode) }
  }

  fun updateDefaultRules(rules: ScoringRules) {
    viewModelScope.launch { settingsRepository.updateDefaultRules(rules) }
  }

  fun buildBackupJson(): String {
    return BackupService.exportJson(games = games.value, settings = settings.value)
  }

  fun inspectBackupJson(json: String) {
    BackupService.parseAndValidate(json)
      .onSuccess { summary -> _pendingBackupImport.value = summary }
      .onFailure { err ->
        _pendingBackupImport.value = null
        showMessage(err.message ?: "فایل پشتیبان نامعتبر است.", isError = true)
      }
  }

  fun dismissPendingBackup() {
    _pendingBackupImport.value = null
  }

  fun confirmRestoreBackup() {
    val summary = _pendingBackupImport.value ?: return
    viewModelScope.launch {
      runCatching {
        gameRepository.restoreFromBackup(summary)
        settingsRepository.saveSettings(summary.payload.settings)
      }
        .onSuccess {
          _pendingBackupImport.value = null
          showMessage("اطلاعات پشتیبان با موفقیت بازیابی شد.")
        }
        .onFailure { err ->
          _pendingBackupImport.value = null
          showMessage("بازیابی پشتیبان ناموفق بود: ${err.message}", isError = true)
        }
    }
  }

  fun resetAllData() {
    viewModelScope.launch {
      gameRepository.clearAllGames()
      settingsRepository.resetSettings()
      showMessage("تمام اطلاعات برنامه بازنشانی شد.")
    }
  }
}
