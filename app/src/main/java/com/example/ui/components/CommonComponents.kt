package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ShelemTheme
import com.example.util.formatNumber

@Composable
fun ShelemCard(
  modifier: Modifier = Modifier,
  containerColor: Color = MaterialTheme.colorScheme.surface,
  borderColor: Color = ShelemTheme.colors.border,
  onClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  if (onClick != null) {
    Surface(
      onClick = onClick,
      modifier = modifier,
      shape = RoundedCornerShape(18.dp),
      color = containerColor,
      border = BorderStroke(1.dp, borderColor),
      tonalElevation = 0.dp,
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        content = content,
      )
    }
  } else {
    Surface(
      modifier = modifier,
      shape = RoundedCornerShape(18.dp),
      color = containerColor,
      border = BorderStroke(1.dp, borderColor),
      tonalElevation = 0.dp,
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        content = content,
      )
    }
  }
}

@Composable
fun SectionHeader(
  title: String,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  trailing: (@Composable () -> Unit)? = null,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        fontWeight = FontWeight.Bold,
      )
    }
    if (trailing != null) {
      trailing()
    }
  }
}

@Composable
fun ScoreBadge(
  score: Int,
  modifier: Modifier = Modifier,
  showPlusSign: Boolean = true,
) {
  val colors = ShelemTheme.colors
  val numberFormat = ShelemTheme.numberFormat
  val (bgColor, textColor) =
    when {
      score > 0 -> colors.successContainer to colors.success
      score < 0 -> colors.dangerContainer to colors.danger
      else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(10.dp),
    color = bgColor,
  ) {
    Text(
      text = formatNumber(score, numberFormat, showPlusSign = showPlusSign),
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.Bold,
      color = textColor,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun StatusPill(
  text: String,
  containerColor: Color,
  contentColor: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(999.dp),
    color = containerColor,
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.SemiBold,
      color = contentColor,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun EmptyStateBox(
  icon: ImageVector,
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier,
  actionLabel: String? = null,
  actionTestTag: String? = null,
  onAction: (() -> Unit)? = null,
) {
  ShelemCard(modifier = modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.size(56.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.padding(14.dp),
        )
      }
      Spacer(modifier = Modifier.height(14.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      if (actionLabel != null && onAction != null) {
        Spacer(modifier = Modifier.height(16.dp))
        Button(
          onClick = onAction,
          modifier =
            if (actionTestTag != null) Modifier.testTag(actionTestTag) else Modifier,
        ) {
          Text(actionLabel)
        }
      }
    }
  }
}

@Composable
fun ConfirmActionDialog(
  title: String,
  message: String,
  confirmLabel: String,
  dismissLabel: String = "انصراف",
  isDestructive: Boolean = false,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors =
          if (isDestructive) {
            ButtonDefaults.buttonColors(
              containerColor = ShelemTheme.colors.danger,
              contentColor = ShelemTheme.colors.onDanger,
            )
          } else {
            ButtonDefaults.buttonColors()
          },
        modifier = Modifier.testTag("dialog_confirm_button"),
      ) {
        Text(confirmLabel)
      }
    },
    dismissButton = {
      OutlinedButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("dialog_dismiss_button"),
      ) {
        Text(dismissLabel)
      }
    },
  )
}

@Composable
fun PrimarySecondaryActionRow(
  primaryLabel: String,
  onPrimaryClick: () -> Unit,
  primaryTestTag: String,
  primaryEnabled: Boolean = true,
  secondaryLabel: String? = null,
  onSecondaryClick: (() -> Unit)? = null,
  secondaryTestTag: String? = null,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    if (secondaryLabel != null && onSecondaryClick != null) {
      OutlinedButton(
        onClick = onSecondaryClick,
        modifier =
          Modifier.weight(1f)
            .height(50.dp)
            .let { if (secondaryTestTag != null) it.testTag(secondaryTestTag) else it },
      ) {
        Text(secondaryLabel)
      }
    }
    Button(
      onClick = onPrimaryClick,
      enabled = primaryEnabled,
      modifier = Modifier.weight(1.4f).height(50.dp).testTag(primaryTestTag),
    ) {
      Text(primaryLabel, fontWeight = FontWeight.Bold)
    }
  }
}

@Composable
fun KeyValueRow(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
  valueColor: Color = MaterialTheme.colorScheme.onSurface,
  boldValue: Boolean = false,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium,
      color = valueColor,
      fontWeight = if (boldValue) FontWeight.Bold else FontWeight.Medium,
    )
  }
}
