package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Rule
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.backup.BackupSummary
import com.example.domain.AppSettings
import com.example.domain.NumberFormatPreference
import com.example.domain.OpponentSettlementMode
import com.example.domain.ScoringRules
import com.example.domain.ThemePreference
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.KeyValueRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.ShelemCard
import com.example.ui.theme.ShelemTheme
import com.example.util.formatNumber
import com.example.util.formatPersianDate

@Composable
fun SettingsScreen(
  settings: AppSettings,
  pendingBackup: BackupSummary?,
  onSetDefaultTarget: (Int) -> Unit,
  onSetTheme: (ThemePreference) -> Unit,
  onSetNumberFormat: (NumberFormatPreference) -> Unit,
  onSetOpponentMode: (OpponentSettlementMode) -> Unit,
  onUpdateDefaultRules: (ScoringRules) -> Unit,
  onBuildBackupJson: () -> String,
  onInspectBackupJson: (String) -> Unit,
  onConfirmRestoreBackup: () -> Unit,
  onDismissPendingBackup: () -> Unit,
  onResetAllData: () -> Unit,
  onShowMessage: (String, Boolean) -> Unit,
) {
  val context = LocalContext.current
  val numberFormat = ShelemTheme.numberFormat
  val colors = ShelemTheme.colors
  var confirmReset by remember { mutableStateOf(false) }

  val exportLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
      if (uri != null) {
        runCatching {
          val json = onBuildBackupJson()
          context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(json.toByteArray(Charsets.UTF_8))
          } ?: error("خطا در باز کردن مسیر ذخیره‌سازی")
        }
          .onSuccess { onShowMessage("فایل پشتیبان با موفقیت ذخیره شد.", false) }
          .onFailure { onShowMessage("ذخیره فایل پشتیبان ناموفق بود.", true) }
      }
    }

  val importLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
      if (uri != null) {
        runCatching {
          context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
            it.readText()
          } ?: error("خطا در خواندن فایل")
        }
          .onSuccess { json -> onInspectBackupJson(json) }
          .onFailure { onShowMessage("امکان خواندن فایل انتخاب‌شده وجود ندارد.", true) }
      }
    }

  Box(
    modifier = Modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Text(
          text = "تنظیمات",
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.ExtraBold,
        )
      }

      // Appearance & Numbers
      item {
        SectionHeader(title = "ظاهر و نمایش ارقام", icon = Icons.Outlined.Palette)
        Spacer(modifier = Modifier.height(10.dp))
        ShelemCard(modifier = Modifier.fillMaxWidth()) {
          Text(
            text = "پوسته برنامه",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ThemePreference.entries.forEach { pref ->
              FilterChip(
                selected = settings.theme == pref,
                onClick = { onSetTheme(pref) },
                label = { Text(pref.labelFa) },
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))
          Text(
            text = "فرمت نمایش اعداد",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            NumberFormatPreference.entries.forEach { pref ->
              FilterChip(
                selected = settings.numberFormat == pref,
                onClick = { onSetNumberFormat(pref) },
                label = { Text(pref.labelFa) },
              )
            }
          }
        }
      }

      // Default Scoring Rules
      item {
        SectionHeader(title = "قوانین پیش‌فرض مسابقات جدید", icon = Icons.Outlined.Rule)
        Spacer(modifier = Modifier.height(10.dp))
        ShelemCard(modifier = Modifier.fillMaxWidth()) {
          Text(
            text = "امتیاز هدف پیش‌فرض",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf(500, 1000, 1500, 2000).forEach { target ->
              FilterChip(
                selected = settings.defaultTargetScore == target,
                onClick = { onSetDefaultTarget(target) },
                label = { Text(formatNumber(target, numberFormat)) },
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))
          Text(
            text = "سیاست تسویه تیم حریف",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.height(6.dp))
          OpponentSettlementMode.entries.forEach { mode ->
            FilterChip(
              selected = settings.defaultRules.opponentSettlementMode == mode,
              onClick = { onSetOpponentMode(mode) },
              label = { Text(mode.labelFa) },
              modifier = Modifier.fillMaxWidth(),
            )
            Text(
              text = mode.descriptionFa,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(bottom = 8.dp),
            )
          }

          RuleSwitchRow(
            title = "یاسا فعال باشد",
            subtitle = "جریمه یاسا برابر −خوانده (بدون جریمه دوبرابر)",
            checked = settings.defaultRules.yasaEnabled,
            onCheckedChange = {
              onUpdateDefaultRules(settings.defaultRules.copy(yasaEnabled = it))
            },
          )
          RuleSwitchRow(
            title = "شلم فعال باشد",
            subtitle = "پشتیبانی از تعهد کامل ۱۶۵",
            checked = settings.defaultRules.shelemEnabled,
            onCheckedChange = {
              onUpdateDefaultRules(settings.defaultRules.copy(shelemEnabled = it))
            },
          )
          RuleSwitchRow(
            title = "زمین یک دست محسوب شود",
            subtitle = "۱ دست زمین (۵ امتیاز) + ۱۲ دست بازی = ۶۵ امتیاز دست",
            checked = settings.defaultRules.kittyCountsAsOneTrick,
            onCheckedChange = {
              onUpdateDefaultRules(settings.defaultRules.copy(kittyCountsAsOneTrick = it))
            },
          )
          RuleSwitchRow(
            title = "امتیاز کارت‌های زمین به حاکم برسد",
            subtitle = "تضمین جمع کل ۱۶۵ امتیاز در هر دست",
            checked = settings.defaultRules.kittyCardPointsAwardedToDeclarer,
            onCheckedChange = {
              onUpdateDefaultRules(
                settings.defaultRules.copy(kittyCardPointsAwardedToDeclarer = it),
              )
            },
          )

          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "توجه: تغییر تنظیمات پیش‌فرض، قوانین مسابقات ثبت‌شده قبلی را تغییر نمی‌دهد.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Backup & Restore & Reset
      item {
        SectionHeader(title = "پشتیبان‌گیری و مدیریت داده‌ها", icon = Icons.Outlined.Backup)
        Spacer(modifier = Modifier.height(10.dp))
        ShelemCard(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Button(
              onClick = {
                val filename = "shelem-score-backup-${System.currentTimeMillis()}.json"
                exportLauncher.launch(filename)
              },
              modifier = Modifier.weight(1f).height(48.dp).testTag("export_backup_button"),
            ) {
              Icon(Icons.Outlined.Download, contentDescription = null)
              Spacer(modifier = Modifier.width(6.dp))
              Text("خروجی JSON")
            }
            OutlinedButton(
              onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
              modifier = Modifier.weight(1f).height(48.dp).testTag("import_backup_button"),
            ) {
              Icon(Icons.Outlined.UploadFile, contentDescription = null)
              Spacer(modifier = Modifier.width(6.dp))
              Text("بازیابی JSON")
            }
          }

          Spacer(modifier = Modifier.height(12.dp))
          OutlinedButton(
            onClick = { confirmReset = true },
            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.danger),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("reset_all_data_button"),
          ) {
            Icon(Icons.Outlined.DeleteForever, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("بازنشانی کامل اطلاعات برنامه")
          }
        }
      }
    }
  }

  if (confirmReset) {
    ConfirmActionDialog(
      title = "بازنشانی کل داده‌ها",
      message = "تمام مسابقات، دورها و تنظیمات ذخیره شده پاک خواهند شد. این عملیات غیرقابل بازگشت است.",
      confirmLabel = "پاک کردن همه",
      isDestructive = true,
      onConfirm = {
        confirmReset = false
        onResetAllData()
      },
      onDismiss = { confirmReset = false },
    )
  }

  if (pendingBackup != null) {
    AlertDialog(
      onDismissRequest = onDismissPendingBackup,
      title = { Text("خلاصه فایل پشتیبان", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "فایل پشتیبان معتبر است. با تایید بازیابی، داده‌های فعلی جایگزین می‌شوند:",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(4.dp))
          KeyValueRow(
            label = "تعداد کل مسابقات",
            value = formatNumber(pendingBackup.totalGames, numberFormat),
            boldValue = true,
          )
          KeyValueRow(
            label = "مسابقات فعال / تکمیل‌شده",
            value =
              "${formatNumber(pendingBackup.activeGames, numberFormat)} / ${
                formatNumber(pendingBackup.finishedGames, numberFormat)
              }",
          )
          KeyValueRow(
            label = "مجموع دورها",
            value = formatNumber(pendingBackup.totalRounds, numberFormat),
          )
          KeyValueRow(
            label = "تاریخ تهیه پشتیبان",
            value = formatPersianDate(pendingBackup.exportedAt, numberFormat, includeTime = true),
          )
        }
      },
      confirmButton = {
        Button(onClick = onConfirmRestoreBackup) {
          Text("جایگزینی و بازیابی")
        }
      },
      dismissButton = {
        OutlinedButton(onClick = onDismissPendingBackup) {
          Text("انصراف")
        }
      },
    )
  }
}
