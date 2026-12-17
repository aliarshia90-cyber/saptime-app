package com.example.feature.salary

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.calendar.PersianDigits
import com.example.core.designsystem.SabttimeThemeSpec
import com.example.data.local.entity.CustomSalaryItemEntity
import com.example.data.local.entity.MonthlySalaryConfigEntity
import com.example.ui.components.SabttimeThemedCard

@Composable
fun SalaryRow(label: String, value: String, highlight: Boolean = false) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(
      text = label,
      style = if (highlight) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
      fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal,
    )
    Text(
      text = value,
      style = if (highlight) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.Bold,
      color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
fun BaseFormulaCard(
  config: MonthlySalaryConfigEntity,
  theme: SabttimeThemeSpec,
  onSave: (MonthlySalaryConfigEntity) -> Unit,
) {
  var baseSalary by remember(config.monthKey, config.baseSalaryRial) { mutableStateOf(config.baseSalaryRial) }
  var stdHours by remember(config.monthKey, config.standardMonthlyHours) { mutableStateOf(config.standardMonthlyHours) }
  var otMult by remember(config.monthKey, config.overtimeMultiplier) { mutableStateOf(config.overtimeMultiplier) }
  var holidayMult by remember(config.monthKey, config.holidayMultiplier) { mutableStateOf(config.holidayMultiplier) }
  var shiftMult by remember(config.monthKey, config.shiftMultiplier) { mutableStateOf(config.shiftMultiplier) }
  var useCustomRate by remember(config.monthKey, config.useCustomHourlyRate) { mutableStateOf(config.useCustomHourlyRate) }
  var customRate by remember(config.monthKey, config.customHourlyRateRial) { mutableStateOf(config.customHourlyRateRial) }
  var useCustomOvertimeRate by remember(config.monthKey, config.useCustomOvertimeRate) { mutableStateOf(config.useCustomOvertimeRate) }
  var customOvertimeRate by remember(config.monthKey, config.customOvertimeRateRial) { mutableStateOf(config.customOvertimeRateRial) }
  var workingDays by remember(config.monthKey, config.workingDaysInMonth) { mutableStateOf(config.workingDaysInMonth.toString()) }

  SabttimeThemedCard(theme = theme, headerBandTitle = "۱. حقوق پایه و نرخ اضافه‌کاری") {
    Text(
      text = "اطلاعات پایه و نرخ اضافه‌کاری",
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
    )
    Text(
      text = "فرمول پیش‌فرض: نرخ عادی = حقوق پایه ÷ ۲۲۰ | اضافه‌کاری = نرخ عادی × ۱٫۴ (یا وارد کردن مستقیم نرخ هر ساعت اضافه‌کاری).",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    DecimalField("حقوق پایه ماهانه (ریال)", baseSalary) { baseSalary = it }
    DecimalField("ساعات استاندارد ماه (پیش‌فرض ۲۲۰)", stdHours) { stdHours = it }
    DecimalField("تعداد روزهای کاری ماه", workingDays) { workingDays = it.filter(Char::isDigit) }
    DecimalField("ضریب اضافه‌کاری (پیش‌فرض ۱.۴)", otMult) { otMult = it }
    DecimalField("ضریب تعطیل‌کاری", holidayMult) { holidayMult = it }
    DecimalField("ضریب حق شیفت", shiftMult) { shiftMult = it }

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text("وارد کردن دستی نرخ عادی هر ساعت", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
      Switch(checked = useCustomRate, onCheckedChange = { useCustomRate = it })
    }
    if (useCustomRate) {
      DecimalField("نرخ عادی ساعتی دستی (ریال)", customRate) { customRate = it }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text("وارد کردن مستقیم نرخ هر ساعت اضافه‌کاری", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
      Switch(
        checked = useCustomOvertimeRate,
        onCheckedChange = { useCustomOvertimeRate = it },
        modifier = Modifier.testTag("switch_custom_overtime_rate"),
      )
    }
    if (useCustomOvertimeRate) {
      DecimalField("نرخ هر ساعت اضافه‌کاری (ریال)", customOvertimeRate) { customOvertimeRate = it }
    }

    Button(
      onClick = {
        onSave(
          config.copy(
            baseSalaryRial = baseSalary.ifBlank { "0" },
            standardMonthlyHours = stdHours.ifBlank { "220" },
            overtimeMultiplier = otMult.ifBlank { "1.4" },
            holidayMultiplier = holidayMult.ifBlank { "1.4" },
            shiftMultiplier = shiftMult.ifBlank { "1.1" },
            useCustomHourlyRate = useCustomRate,
            customHourlyRateRial = customRate.ifBlank { "0" },
            useCustomOvertimeRate = useCustomOvertimeRate,
            customOvertimeRateRial = customOvertimeRate.ifBlank { "0" },
            workingDaysInMonth = (workingDays.toIntOrNull() ?: 26).coerceIn(1, 31),
          )
        )
      },
      modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_salary_base"),
    ) {
      Text("ذخیره اطلاعات پایه")
    }
  }
}

@Composable
fun BenefitsEditorCard(
  config: MonthlySalaryConfigEntity,
  theme: SabttimeThemeSpec,
  onSave: (MonthlySalaryConfigEntity) -> Unit,
) {
  var overtimeOverride by remember(config.monthKey, config.manualOvertimeOverrideRial) { mutableStateOf(config.manualOvertimeOverrideRial) }
  var housing by remember(config.monthKey, config.housingAllowance) { mutableStateOf(config.housingAllowance) }
  var food by remember(config.monthKey, config.foodAllowance) { mutableStateOf(config.foodAllowance) }
  var marital by remember(config.monthKey, config.maritalAllowance) { mutableStateOf(config.maritalAllowance) }
  var child by remember(config.monthKey, config.childAllowance) { mutableStateOf(config.childAllowance) }
  var subsidies by remember(config.monthKey, config.subsidies) { mutableStateOf(config.subsidies) }
  var shiftAllow by remember(config.monthKey, config.shiftAllowance) { mutableStateOf(config.shiftAllowance) }
  var bonus by remember(config.monthKey, config.bonus) { mutableStateOf(config.bonus) }
  var eid by remember(config.monthKey, config.eidBonus) { mutableStateOf(config.eidBonus) }
  var severance by remember(config.monthKey, config.severancePay) { mutableStateOf(config.severancePay) }
  var mission by remember(config.monthKey, config.missionAllowance) { mutableStateOf(config.missionAllowance) }
  var other by remember(config.monthKey, config.otherBenefits) { mutableStateOf(config.otherBenefits) }

  SabttimeThemedCard(theme = theme, headerBandTitle = "۲. مزایا، حق تأهل، بن و مسکن (ریال)") {
    Text("مزایا و فوق‌العاده‌ها (ریال)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    DecimalField("حق مسکن", housing) { housing = it }
    DecimalField("بن خواربار", food) { food = it }
    DecimalField("حق تأهل", marital) { marital = it }
    DecimalField("حق اولاد", child) { child = it }
    DecimalField("کمک‌هزینه‌ها", subsidies) { subsidies = it }
    DecimalField("حق شیفت", shiftAllow) { shiftAllow = it }
    DecimalField("اضافه‌کاری دستی (خالی = محاسبه خودکار از کارکرد)", overtimeOverride) { overtimeOverride = it }
    DecimalField("پاداش", bonus) { bonus = it }
    DecimalField("عیدی", eid) { eid = it }
    DecimalField("سنوات", severance) { severance = it }
    DecimalField("مأموریت", mission) { mission = it }
    DecimalField("سایر مزایا", other) { other = it }

    Button(
      onClick = {
        onSave(
          config.copy(
            manualOvertimeOverrideRial = overtimeOverride.trim(),
            housingAllowance = housing.ifBlank { "0" },
            foodAllowance = food.ifBlank { "0" },
            maritalAllowance = marital.ifBlank { "0" },
            childAllowance = child.ifBlank { "0" },
            subsidies = subsidies.ifBlank { "0" },
            shiftAllowance = shiftAllow.ifBlank { "0" },
            bonus = bonus.ifBlank { "0" },
            eidBonus = eid.ifBlank { "0" },
            severancePay = severance.ifBlank { "0" },
            missionAllowance = mission.ifBlank { "0" },
            otherBenefits = other.ifBlank { "0" },
          )
        )
      },
      modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_salary_benefits"),
    ) {
      Text("ذخیره مزایا")
    }
  }
}

@Composable
fun DeductionsEditorCard(
  config: MonthlySalaryConfigEntity,
  theme: SabttimeThemeSpec,
  onSave: (MonthlySalaryConfigEntity) -> Unit,
) {
  var ssVal by remember(config.monthKey, config.socialSecurityValue) { mutableStateOf(config.socialSecurityValue) }
  var ssPct by remember(config.monthKey, config.socialSecurityIsPercent) { mutableStateOf(config.socialSecurityIsPercent) }
  var supVal by remember(config.monthKey, config.supplementaryInsuranceValue) { mutableStateOf(config.supplementaryInsuranceValue) }
  var supPct by remember(config.monthKey, config.supplementaryInsuranceIsPercent) { mutableStateOf(config.supplementaryInsuranceIsPercent) }
  var fundVal by remember(config.monthKey, config.companyFundValue) { mutableStateOf(config.companyFundValue) }
  var fundPct by remember(config.monthKey, config.companyFundIsPercent) { mutableStateOf(config.companyFundIsPercent) }
  var absVal by remember(config.monthKey, config.absenceDeductionValue) { mutableStateOf(config.absenceDeductionValue) }
  var absPct by remember(config.monthKey, config.absenceDeductionIsPercent) { mutableStateOf(config.absenceDeductionIsPercent) }
  var lateVal by remember(config.monthKey, config.latenessDeductionValue) { mutableStateOf(config.latenessDeductionValue) }
  var latePct by remember(config.monthKey, config.latenessDeductionIsPercent) { mutableStateOf(config.latenessDeductionIsPercent) }
  var advVal by remember(config.monthKey, config.advanceSalaryValue) { mutableStateOf(config.advanceSalaryValue) }
  var advPct by remember(config.monthKey, config.advanceSalaryIsPercent) { mutableStateOf(config.advanceSalaryIsPercent) }
  var loanVal by remember(config.monthKey, config.loanInstallmentValue) { mutableStateOf(config.loanInstallmentValue) }
  var loanPct by remember(config.monthKey, config.loanInstallmentIsPercent) { mutableStateOf(config.loanInstallmentIsPercent) }
  var othVal by remember(config.monthKey, config.otherDeductionsValue) { mutableStateOf(config.otherDeductionsValue) }
  var othPct by remember(config.monthKey, config.otherDeductionsIsPercent) { mutableStateOf(config.otherDeductionsIsPercent) }

  SabttimeThemedCard(theme = theme, headerBandTitle = "۳. بیمه و کسورات (مبلغ یا درصد)") {
    Text("کسورات (تعیین دستی مبلغ یا درصد از پایه)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    DeductionInputRow("بیمه تأمین اجتماعی", ssVal, ssPct, { ssVal = it }, { ssPct = it })
    DeductionInputRow("بیمه تکمیلی", supVal, supPct, { supVal = it }, { supPct = it })
    DeductionInputRow("صندوق شرکت", fundVal, fundPct, { fundVal = it }, { fundPct = it })
    DeductionInputRow("کسر غیبت", absVal, absPct, { absVal = it }, { absPct = it })
    DeductionInputRow("کسر تأخیر", lateVal, latePct, { lateVal = it }, { latePct = it })
    DeductionInputRow("مساعده", advVal, advPct, { advVal = it }, { advPct = it })
    DeductionInputRow("وام و اقساط", loanVal, loanPct, { loanVal = it }, { loanPct = it })
    DeductionInputRow("سایر کسورات", othVal, othPct, { othVal = it }, { othPct = it })

    Button(
      onClick = {
        onSave(
          config.copy(
            socialSecurityValue = ssVal.ifBlank { "0" },
            socialSecurityIsPercent = ssPct,
            supplementaryInsuranceValue = supVal.ifBlank { "0" },
            supplementaryInsuranceIsPercent = supPct,
            companyFundValue = fundVal.ifBlank { "0" },
            companyFundIsPercent = fundPct,
            absenceDeductionValue = absVal.ifBlank { "0" },
            absenceDeductionIsPercent = absPct,
            latenessDeductionValue = lateVal.ifBlank { "0" },
            latenessDeductionIsPercent = latePct,
            advanceSalaryValue = advVal.ifBlank { "0" },
            advanceSalaryIsPercent = advPct,
            loanInstallmentValue = loanVal.ifBlank { "0" },
            loanInstallmentIsPercent = loanPct,
            otherDeductionsValue = othVal.ifBlank { "0" },
            otherDeductionsIsPercent = othPct,
          )
        )
      },
      modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_salary_deductions"),
    ) {
      Text("ذخیره کسورات")
    }
  }
}

@Composable
private fun DeductionInputRow(
  label: String,
  value: String,
  isPercent: Boolean,
  onValueChange: (String) -> Unit,
  onTogglePercent: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    DecimalField(label, value, Modifier.weight(1f), onValueChange)
    FilterChip(
      selected = isPercent,
      onClick = { onTogglePercent(!isPercent) },
      modifier = Modifier.height(48.dp),
      label = { Text(if (isPercent) "درصد ٪" else "ریال") },
    )
  }
}

@Composable
fun CustomItemsListCard(
  title: String,
  items: List<CustomSalaryItemEntity>,
  theme: SabttimeThemeSpec,
  onDelete: (Long) -> Unit,
) {
  SabttimeThemedCard(theme = theme) {
    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    items.forEach { item ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column {
          Text(item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
          Text(
            text =
              if (item.isPercentage) "${PersianDigits.convert(item.valueStr)}٪ از حقوق پایه"
              else "${PersianDigits.convert(item.valueStr)} ریال",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        IconButton(onClick = { onDelete(item.id) }) {
          Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
        }
      }
    }
  }
}

@Composable
fun DecimalField(
  label: String,
  value: String,
  modifier: Modifier = Modifier.fillMaxWidth(),
  onValueChange: (String) -> Unit,
) {
  OutlinedTextField(
    value = value,
    onValueChange = { raw ->
      onValueChange(raw.filter { it.isDigit() || it == '.' })
    },
    label = { Text(label) },
    singleLine = true,
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    modifier = modifier,
  )
}

@Composable
fun AddCustomSalaryItemDialog(
  isBenefit: Boolean,
  onAdd: (String, String, Boolean) -> Unit,
  onDismiss: () -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var value by remember { mutableStateOf("") }
  var isPercent by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (isBenefit) "افزودن مزیت جدید" else "افزودن کسر جدید") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان") })
        DecimalField(if (isPercent) "درصد از حقوق پایه" else "مبلغ (ریال)", value) { value = it }
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text("محاسبه درصدی از حقوق پایه")
          Switch(checked = isPercent, onCheckedChange = { isPercent = it })
        }
      }
    },
    confirmButton = {
      Button(onClick = { onAdd(title, value, isPercent) }) { Text("افزودن") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
  )
}
