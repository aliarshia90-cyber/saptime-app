package com.example.core.currency

import com.example.core.calendar.PersianDigits
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class CurrencyUnit(val id: String, val labelFa: String, val shortLabelFa: String) {
  RIAL("RIAL", "ریال", "ریال"),
  TOMAN("TOMAN", "تومان", "تومان");

  companion object {
    fun fromId(raw: String?): CurrencyUnit =
      entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: RIAL
  }
}

/**
 * Centralized exact BigDecimal currency engine.
 *
 * Storage invariant: ALL monetary values in Room and backup JSON are stored in **Rial**.
 * Conversion happens strictly at the display / input boundary so toggling Rial <-> Toman
 * never mutates persisted records or causes double-conversion.
 */
object CurrencyManager {
  private val TEN = BigDecimal("10")
  private val MC = MathContext.DECIMAL128

  private val _activeUnit = MutableStateFlow(CurrencyUnit.RIAL)
  val activeUnitFlow: StateFlow<CurrencyUnit> = _activeUnit.asStateFlow()

  val activeUnit: CurrencyUnit
    get() = _activeUnit.value

  fun setUnit(unit: CurrencyUnit) {
    _activeUnit.value = unit
  }

  fun setUnitById(raw: String?) {
    _activeUnit.value = CurrencyUnit.fromId(raw)
  }

  fun toDisplayAmount(rialAmount: BigDecimal, unit: CurrencyUnit = activeUnit): BigDecimal =
    when (unit) {
      CurrencyUnit.RIAL -> rialAmount
      CurrencyUnit.TOMAN -> rialAmount.divide(TEN, MC)
    }

  fun fromInputToRial(inputAmount: BigDecimal, unit: CurrencyUnit = activeUnit): BigDecimal =
    when (unit) {
      CurrencyUnit.RIAL -> inputAmount
      CurrencyUnit.TOMAN -> inputAmount.multiply(TEN, MC)
    }

  fun fromInputStringToRialString(
    rawInput: String,
    unit: CurrencyUnit = activeUnit,
    fallbackRial: String = "0",
  ): String {
    val normalized = normalizeNumericInput(rawInput)
    if (normalized.isEmpty()) return fallbackRial
    val parsed = runCatching { BigDecimal(normalized) }.getOrNull() ?: return fallbackRial
    val rial = fromInputToRial(parsed, unit).setScale(0, RoundingMode.HALF_UP)
    return rial.toPlainString()
  }

  fun toInputStringFromRialString(
    rialRaw: String,
    unit: CurrencyUnit = activeUnit,
  ): String {
    val normalized = normalizeNumericInput(rialRaw)
    if (normalized.isEmpty()) return ""
    val parsed = runCatching { BigDecimal(normalized) }.getOrNull() ?: return ""
    val display = toDisplayAmount(parsed, unit).stripTrailingZeros()
    return display.toPlainString()
  }

  fun format(
    rialAmount: BigDecimal,
    unit: CurrencyUnit = activeUnit,
    withUnit: Boolean = true,
  ): String {
    val converted = toDisplayAmount(rialAmount, unit)
    val rounded = converted.setScale(0, RoundingMode.HALF_UP)
    val symbols = DecimalFormatSymbols(Locale.US).apply { groupingSeparator = '٬' }
    val formatter = DecimalFormat("#,##0", symbols)
    val num = PersianDigits.convert(formatter.format(rounded))
    return if (withUnit) "$num ${unit.labelFa}" else num
  }

  fun formatRialString(
    rialRaw: String,
    unit: CurrencyUnit = activeUnit,
    withUnit: Boolean = true,
  ): String {
    val normalized = normalizeNumericInput(rialRaw)
    val bd = runCatching { BigDecimal(normalized.ifEmpty { "0" }) }.getOrDefault(BigDecimal.ZERO)
    return format(bd, unit, withUnit)
  }

  fun formatInputLabel(baseLabel: String, unit: CurrencyUnit = activeUnit): String =
    "$baseLabel (${unit.labelFa})"

  fun normalizeNumericInput(raw: String): String {
    val western = StringBuilder(raw.length)
    for (ch in raw.trim()) {
      when (ch) {
        in '۰'..'۹' -> western.append('0' + (ch - '۰'))
        in '٠'..'٩' -> western.append('0' + (ch - '٠'))
        '٫', '.' -> western.append('.')
        ',', '٬', ' ' -> Unit
        '-', '+' -> western.append(ch)
        in '0'..'9' -> western.append(ch)
      }
    }
    return western.toString()
  }

  fun parseRial(raw: String, fallback: BigDecimal = BigDecimal.ZERO): BigDecimal {
    val cleaned = normalizeNumericInput(raw)
    if (cleaned.isEmpty()) return fallback
    return runCatching { BigDecimal(cleaned) }.getOrDefault(fallback)
  }
}
