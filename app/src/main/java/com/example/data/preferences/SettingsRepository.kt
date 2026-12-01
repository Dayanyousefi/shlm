package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.EntityMappers
import com.example.domain.AppSettings
import com.example.domain.DEFAULT_RULES
import com.example.domain.NumberFormatPreference
import com.example.domain.OpponentSettlementMode
import com.example.domain.ScoringRules
import com.example.domain.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "shelem_settings")

class SettingsRepository(private val context: Context) {
  private val adapter = EntityMappers.moshi.adapter(AppSettings::class.java)

  companion object {
    private val KEY_SETTINGS_JSON = stringPreferencesKey("app_settings_json")
  }

  val settingsFlow: Flow<AppSettings> =
    context.settingsDataStore.data
      .catch { emit(androidx.datastore.preferences.core.emptyPreferences()) }
      .map { prefs ->
        val json = prefs[KEY_SETTINGS_JSON]
        if (json.isNullOrBlank()) {
          AppSettings()
        } else {
          runCatching { adapter.fromJson(json) }.getOrNull() ?: AppSettings()
        }
      }

  suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
    context.settingsDataStore.edit { prefs ->
      val current =
        prefs[KEY_SETTINGS_JSON]?.let { runCatching { adapter.fromJson(it) }.getOrNull() }
          ?: AppSettings()
      val updated = transform(current)
      prefs[KEY_SETTINGS_JSON] = adapter.toJson(updated)
    }
  }

  suspend fun saveSettings(settings: AppSettings) {
    context.settingsDataStore.edit { prefs ->
      prefs[KEY_SETTINGS_JSON] = adapter.toJson(settings)
    }
  }

  suspend fun setDefaultTargetScore(targetScore: Int) {
    updateSettings { it.copy(defaultTargetScore = targetScore.coerceIn(200, 10000)) }
  }

  suspend fun setTheme(theme: ThemePreference) {
    updateSettings { it.copy(theme = theme) }
  }

  suspend fun setNumberFormat(format: NumberFormatPreference) {
    updateSettings { it.copy(numberFormat = format) }
  }

  suspend fun setOpponentSettlementMode(mode: OpponentSettlementMode) {
    updateSettings { it.copy(defaultRules = it.defaultRules.copy(opponentSettlementMode = mode)) }
  }

  suspend fun updateDefaultRules(rules: ScoringRules) {
    updateSettings { it.copy(defaultRules = rules) }
  }

  suspend fun resetSettings() {
    saveSettings(AppSettings(defaultTargetScore = 1000, defaultRules = DEFAULT_RULES))
  }
}
