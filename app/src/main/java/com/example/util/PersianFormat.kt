package com.example.util

import com.example.domain.NumberFormatPreference
import java.util.Calendar
import java.util.TimeZone

private val PERSIAN_DIGITS = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
private val ARABIC_DIGITS = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

/**
 * Formats an integer according to user's digit preference (Persian or Latin).
 * Uses explicit RTL-safe sign handling.
 */
fun formatNumber(
  value: Int,
  preference: NumberFormatPreference = NumberFormatPreference.PERSIAN,
  showPlusSign: Boolean = false,
): String {
  val prefix =
    when {
      value < 0 -> "−"
      value > 0 && showPlusSign -> "+"
      else -> ""
    }
  val absStr = kotlin.math.abs(value).toString()
  val localized =
    if (preference == NumberFormatPreference.PERSIAN) {
      toPersianDigits(absStr)
    } else {
      absStr
    }
  return "\u200E$prefix$localized\u200E"
}

fun formatDecimal(
  value: Double,
  decimals: Int = 1,
  preference: NumberFormatPreference = NumberFormatPreference.PERSIAN,
): String {
  val formatted = String.format(java.util.Locale.US, "%.${decimals}f", value)
  return if (preference == NumberFormatPreference.PERSIAN) {
    toPersianDigits(formatted.replace('.', '٫'))
  } else {
    formatted
  }
}

fun toPersianDigits(input: String): String {
  val sb = StringBuilder(input.length)
  for (ch in input) {
    if (ch in '0'..'9') {
      sb.append(PERSIAN_DIGITS[ch - '0'])
    } else {
      sb.append(ch)
    }
  }
  return sb.toString()
}

/**
 * Normalizes Persian/Arabic numerals to ASCII digits for safe integer parsing.
 */
fun toAsciiDigits(input: String): String {
  val sb = StringBuilder(input.length)
  for (ch in input) {
    val pIdx = PERSIAN_DIGITS.indexOf(ch)
    val aIdx = ARABIC_DIGITS.indexOf(ch)
    when {
      pIdx >= 0 -> sb.append(('0'.code + pIdx).toChar())
      aIdx >= 0 -> sb.append(('0'.code + aIdx).toChar())
      else -> sb.append(ch)
    }
  }
  return sb.toString()
}

fun parseLocalizedInt(input: String): Int? {
  val normalized = toAsciiDigits(input).trim()
  if (normalized.isEmpty()) return null
  return normalized.toIntOrNull()
}

/**
 * Converts epoch millis to a Jalali (Persian Solar Hijri) date string (e.g. ۱۴۰۵/۰۹/۱۰).
 */
fun formatPersianDate(
  epochMillis: Long,
  preference: NumberFormatPreference = NumberFormatPreference.PERSIAN,
  includeTime: Boolean = false,
): String {
  val cal = Calendar.getInstance(TimeZone.getDefault()).apply { timeInMillis = epochMillis }
  val gy = cal.get(Calendar.YEAR)
  val gm = cal.get(Calendar.MONTH) + 1
  val gd = cal.get(Calendar.DAY_OF_MONTH)
  val (jy, jm, jd) = gregorianToJalali(gy, gm, gd)

  val datePart =
    String.format(
      java.util.Locale.US,
      "%04d/%02d/%02d",
      jy,
      jm,
      jd,
    )
  val full =
    if (includeTime) {
      val hh = cal.get(Calendar.HOUR_OF_DAY)
      val mm = cal.get(Calendar.MINUTE)
      String.format(java.util.Locale.US, "%s • %02d:%02d", datePart, hh, mm)
    } else {
      datePart
    }
  return if (preference == NumberFormatPreference.PERSIAN) toPersianDigits(full) else full
}

private fun gregorianToJalali(gy: Int, gm: Int, gd: Int): Triple<Int, Int, Int> {
  val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
  val gy2 = if (gm > 2) gy + 1 else gy
  var days =
    355666 +
      (365 * gy) +
      ((gy2 + 3) / 4) -
      ((gy2 + 99) / 100) +
      ((gy2 + 399) / 400) +
      gd +
      gdm[gm - 1]
  var jy = -1595 + (33 * (days / 12053))
  days %= 12053
  jy += 4 * (days / 1461)
  days %= 1461
  if (days > 365) {
    jy += (days - 1) / 365
    days = (days - 1) % 365
  }
  val jm: Int
  val jd: Int
  if (days < 186) {
    jm = 1 + (days / 31)
    jd = 1 + (days % 31)
  } else {
    jm = 7 + ((days - 186) / 30)
    jd = 1 + ((days - 186) % 30)
  }
  return Triple(jy, jm, jd)
}
