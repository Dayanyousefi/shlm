package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Brand & Light Palette
val BrandPrimary = Color(0xFF1769E0)
val BrandPrimaryDark = Color(0xFF124AA0)
val BrandPrimaryContainerLight = Color(0xFFE5EFFD)
val BrandOnPrimaryContainerLight = Color(0xFF0B3577)

val LightBackground = Color(0xFFF5F7FB)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFEDF1F8)
val LightTextPrimary = Color(0xFF172033)
val LightTextSecondary = Color(0xFF64748B)
val LightBorder = Color(0xFFE4E9F1)

// Dark Navy Palette
val DarkPrimary = Color(0xFF4C94FF)
val DarkPrimaryContainer = Color(0xFF163566)
val DarkOnPrimaryContainer = Color(0xFFD9E8FF)

val DarkBackground = Color(0xFF0A111E)
val DarkSurface = Color(0xFF121C2E)
val DarkSurfaceVariant = Color(0xFF1B2840)
val DarkTextPrimary = Color(0xFFF1F5F9)
val DarkTextSecondary = Color(0xFF94A3B8)
val DarkBorder = Color(0xFF263652)

// Semantic Colors
val SuccessLight = Color(0xFF16A36A)
val SuccessContainerLight = Color(0xFFE3F7EE)
val SuccessDark = Color(0xFF34D399)
val SuccessContainerDark = Color(0xFF103728)

val DangerLight = Color(0xFFDC4545)
val DangerContainerLight = Color(0xFFFDECEC)
val DangerDark = Color(0xFFF87171)
val DangerContainerDark = Color(0xFF3E1920)

val WarningLight = Color(0xFFD97706)
val WarningContainerLight = Color(0xFFFEF3C7)
val WarningDark = Color(0xFFFBBF24)
val WarningContainerDark = Color(0xFF3A290D)

@Immutable
data class ShelemSemanticColors(
  val success: Color,
  val onSuccess: Color,
  val successContainer: Color,
  val danger: Color,
  val onDanger: Color,
  val dangerContainer: Color,
  val warning: Color,
  val warningContainer: Color,
  val border: Color,
  val cardSuitRed: Color,
  val cardSuitDark: Color,
)

val LightShelemColors =
  ShelemSemanticColors(
    success = SuccessLight,
    onSuccess = Color.White,
    successContainer = SuccessContainerLight,
    danger = DangerLight,
    onDanger = Color.White,
    dangerContainer = DangerContainerLight,
    warning = WarningLight,
    warningContainer = WarningContainerLight,
    border = LightBorder,
    cardSuitRed = Color(0xFFD92D20),
    cardSuitDark = Color(0xFF172033),
  )

val DarkShelemColors =
  ShelemSemanticColors(
    success = SuccessDark,
    onSuccess = Color(0xFF06281A),
    successContainer = SuccessContainerDark,
    danger = DangerDark,
    onDanger = Color(0xFF3B090C),
    dangerContainer = DangerContainerDark,
    warning = WarningDark,
    warningContainer = WarningContainerDark,
    border = DarkBorder,
    cardSuitRed = Color(0xFFFB7185),
    cardSuitDark = Color(0xFFF1F5F9),
  )

val LocalShelemColors = staticCompositionLocalOf { LightShelemColors }
