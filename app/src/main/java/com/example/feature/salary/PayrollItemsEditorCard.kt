package com.example.feature.salary

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.calendar.PersianDigits
import com.example.core.currency.CurrencyManager
import com.example.core.designsystem.LocalSabttimeTheme
import com.example.core.payroll.PayrollProEngine
import com.example.data.local.SabttimeDatabase
import com.example.data.local.entity.PayrollItemEntity
import com.example.data.repository.SabttimeOfflineRepository
import com.example.ui.components.SabttimeThemedCard
import java.math.BigDecimal
import kotlinx.coroutines.launch

/**
 * Full Karban-level earnings (13 default) & deductions (8 default) manager
 * with enable/disable toggles, safe formula expressions, insurable/taxable flags,
 * calculation details drill-down, revision history, and custom item creation.
 */
@Composable
fun PayrollItemsEditorCard(
  monthKey: String,
  baseSalaryRial: BigDecimal,
  actorRoleName: String = "ADMIN",
  onShowMessage: (String) -> Unit,
) {
  val context = LocalContext.current
  val theme = LocalSabttimeTheme.current
  val scope = rememberCoroutineScope()
  val repo = remember(context) { SabttimeOfflineRepository(SabttimeDatabase.getInstance(context)) }
  val unit by CurrencyManager.activeUnitFlow.collectAsStateWithLifecycle()

  LaunchedEffect(monthKey) {
    if (repo.countPayrollItemsForMonth(monthKey) == 0) {
      repo.insertPayrollItemsIgnore(PayrollProEngine.defaultItemsForMonth(monthKey))
    }
  }

  val items by remember(monthKey) { repo.observePayrollItemsForMonth(monthKey) }
    .collectAsStateWithLifecycle(initialValue = emptyList())

  var expanded by remember { mutableStateOf(false) }
  var showEarnings by remember { mutableStateOf(true) }
  var editingItem by remember { mutableStateOf<PayrollItemEntity?>(null) }
  var detailItem by remember { mutableStateOf<PayrollItemEntity?>(null) }
  var showCreateDialog by remember { mutableStateOf(false) }

  val totals = remember(items, baseSalaryRial) {
    PayrollProEngine.summarizeItems(items, baseSalaryRial)
  }
  val filtered = items.filter { it.isEarning == showEarnings }

  editingItem?.let { item ->
    PayrollItemEditDialog(
      item = item,
      baseSalaryRial = baseSalaryRial,
      unitLabel = unit.labelFa,
      onSave = { updated ->
        scope.launch {
          repo.savePayrollItem(updated)
          repo.logAudit(
            action = "PAYROLL_ITEM_UPDATED",
            actorRole = actorRoleName,
            targetType = if (updated.isEarning) "EARNING" else "DEDUCTION",
            targetId = updated.itemKey,
            summary = "ویرایش «${updated.titleFa}» (${CurrencyManager.formatRialString(updated.amountRial)})",
          )
          onShowMessage("آیتم «${updated.titleFa}» ذخیره شد.")
        }
        editingItem = null
      },
      onDelete =
        if (!item.isAutoCalculated) {
          {
            scope.launch {
              repo.deletePayrollItem(item.id)
              onShowMessage("آیتم «${item.titleFa}» حذف شد.")
            }
            editingItem = null
          }
        } else null,
      onDismiss = { editingItem = null },
    )
  }

  detailItem?.let { item ->
    val resolved = PayrollProEngine.resolveItemAmountRial(item, baseSalaryRial)
    AlertDialog(
      onDismissRequest = { detailItem = null },
      title = { Text("جزئیات محاسبه: ${item.titleFa}", fontWeight = FontWeight.Bold) },
      text = {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text("مبلغ نهایی: ${CurrencyManager.format(resolved, unit)}")
          Text("نوع: ${if (item.isEarning) "دریافتی" else "کسورات"} • دوره: ${item.periodLabel}")
          Text("مشمول بیمه: ${if (item.isInsurable) "بله" else "خیر"} • مشمول مالیات: ${if (item.isTaxable) "بله" else "خیر"}")
          if (item.formulaExpr.isNotBlank()) Text("فرمول: ${item.formulaExpr}")
          if (item.calcDetail.isNotBlank()) Text("توضیح محاسبه: ${item.calcDetail}")
          if (item.note.isNotBlank()) Text("یادداشت: ${item.note}")
        }
      },
      confirmButton = { TextButton(onClick = { detailItem = null }) { Text("بستن") } },
    )
  }

  if (showCreateDialog) {
    PayrollItemCreateDialog(
      monthKey = monthKey,
      isEarning = showEarnings,
      unitLabel = unit.labelFa,
      onCreate = { created ->
        scope.launch {
          repo.savePayrollItem(created)
          repo.logAudit(
            action = "PAYROLL_ITEM_CREATED",
            actorRole = actorRoleName,
            targetType = if (created.isEarning) "EARNING" else "DEDUCTION",
            targetId = created.itemKey,
            summary = "ایجاد آیتم دلخواه «${created.titleFa}»",
          )
          onShowMessage("آیتم «${created.titleFa}» اضافه شد.")
        }
        showCreateDialog = false
      },
      onDismiss = { showCreateDialog = false },
    )
  }

  SabttimeThemedCard(theme = theme, headerBandTitle = "مدیریت جامع دریافتی‌ها (۱۳) و کسورات (۸)") {
    Row(
      modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          "آیتم‌های پیشرفته حقوقی و فرمول‌محور",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text =
            "دریافتی فعال: ${CurrencyManager.format(totals.totalEarningsRial, unit)} • کسورات فعال: ${CurrencyManager.format(totals.totalDeductionsRial, unit)}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Icon(
        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
        contentDescription = if (expanded) "بستن" else "باز کردن",
      )
    }

    if (expanded) {
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = showEarnings,
          onClick = { showEarnings = true },
          label = { Text("دریافتی‌ها (${PersianDigits.formatInt(items.count { it.isEarning })})") },
          modifier = Modifier.testTag("payroll_items_tab_earnings"),
        )
        FilterChip(
          selected = !showEarnings,
          onClick = { showEarnings = false },
          label = { Text("کسورات (${PersianDigits.formatInt(items.count { !it.isEarning })})") },
          modifier = Modifier.testTag("payroll_items_tab_deductions"),
        )
      }

      Text(
        text =
          "مشمول بیمه: ${CurrencyManager.format(totals.insurableBaseRial, unit)} • مشمول مالیات: ${CurrencyManager.format(totals.taxableBaseRial, unit)}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
      )

      filtered.forEach { item ->
        val resolved = PayrollProEngine.resolveItemAmountRial(item, baseSalaryRial)
        Surface(
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Switch(
              checked = item.isEnabled,
              onCheckedChange = { enabled ->
                scope.launch { repo.savePayrollItem(item.copy(isEnabled = enabled, updatedAt = System.currentTimeMillis())) }
              },
            )
            Column(modifier = Modifier.weight(1f).padding(horizontal = 6.dp)) {
              Text(item.titleFa, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
              Text(
                text =
                  if (!item.isEnabled) "غیرفعال"
                  else "${CurrencyManager.format(resolved, unit)}${if (item.formulaExpr.isNotBlank()) " • فرمول" else ""}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(onClick = { detailItem = item }) {
              Icon(Icons.Rounded.Info, contentDescription = "جزئیات محاسبه", modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = { editingItem = item }) {
              Icon(Icons.Rounded.Edit, contentDescription = "ویرایش آیتم", modifier = Modifier.size(20.dp))
            }
          }
        }
      }

      Button(
        onClick = { showCreateDialog = true },
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("payroll_items_add_custom"),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = null)
        Spacer(modifier = Modifier.width(6.dp))
        Text(if (showEarnings) "افزودن دریافتی دلخواه" else "افزودن کسر دلخواه")
      }
    }
  }
}

@Composable
private fun PayrollItemEditDialog(
  item: PayrollItemEntity,
  baseSalaryRial: BigDecimal,
  unitLabel: String,
  onSave: (PayrollItemEntity) -> Unit,
  onDelete: (() -> Unit)?,
  onDismiss: () -> Unit,
) {
  var amountInput by remember { mutableStateOf(CurrencyManager.toInputStringFromRialString(item.amountRial)) }
  var formula by remember { mutableStateOf(item.formulaExpr) }
  var note by remember { mutableStateOf(item.note) }
  var periodLabel by remember { mutableStateOf(item.periodLabel) }
  var isInsurable by remember { mutableStateOf(item.isInsurable) }
  var isTaxable by remember { mutableStateOf(item.isTaxable) }
  var formulaError by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("ویرایش ${item.titleFa}", fontWeight = FontWeight.Bold) },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = amountInput,
          onValueChange = { amountInput = it },
          label = { Text("مبلغ ثابت ($unitLabel)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = formula,
          onValueChange = {
            formula = it
            formulaError = null
          },
          label = { Text("فرمول اختیاری (مثال: BASE * 0.07)") },
          singleLine = true,
          isError = formulaError != null,
          supportingText = formulaError?.let { { Text(it) } },
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = periodLabel,
          onValueChange = { periodLabel = it },
          label = { Text("دوره اعمال (ماهانه / موردی / فصلی)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text("توضیح / دلیل اصلاح دستی") },
          modifier = Modifier.fillMaxWidth(),
        )
        if (item.isEarning) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = isInsurable, onCheckedChange = { isInsurable = it })
            Text("مشمول بیمه")
            Spacer(modifier = Modifier.width(12.dp))
            Checkbox(checked = isTaxable, onCheckedChange = { isTaxable = it })
            Text("مشمول مالیات")
          }
        }
        onDelete?.let { del ->
          OutlinedButton(onClick = del, modifier = Modifier.fillMaxWidth().height(48.dp)) {
            Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            Spacer(modifier = Modifier.width(6.dp))
            Text("حذف این آیتم", color = MaterialTheme.colorScheme.error)
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (formula.isNotBlank()) {
            val check = PayrollProEngine.evaluateFormula(formula, baseSalaryRial)
            if (check.isFailure) {
              formulaError = check.exceptionOrNull()?.message ?: "فرمول نامعتبر است."
              return@Button
            }
          }
          val rialStr = CurrencyManager.fromInputStringToRialString(amountInput)
          val updatedHist =
            PayrollProEngine.appendRevisionHistory(item.revisionHistoryJson, "USER", note, rialStr)
          onSave(
            item.copy(
              amountRial = rialStr,
              formulaExpr = formula.trim(),
              periodLabel = periodLabel.ifBlank { "ماهانه" },
              note = note.trim(),
              isInsurable = isInsurable,
              isTaxable = isTaxable,
              revisionHistoryJson = updatedHist,
              updatedAt = System.currentTimeMillis(),
            )
          )
        }
      ) { Text("ذخیره") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
  )
}

@Composable
private fun PayrollItemCreateDialog(
  monthKey: String,
  isEarning: Boolean,
  unitLabel: String,
  onCreate: (PayrollItemEntity) -> Unit,
  onDismiss: () -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var amountInput by remember { mutableStateOf("") }
  var formula by remember { mutableStateOf("") }
  var isInsurable by remember { mutableStateOf(false) }
  var isTaxable by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (isEarning) "افزودن دریافتی دلخواه" else "افزودن کسر دلخواه", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("عنوان آیتم") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = amountInput,
          onValueChange = { amountInput = it },
          label = { Text("مبلغ ($unitLabel)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = formula,
          onValueChange = { formula = it },
          label = { Text("فرمول اختیاری (مثال: BASE * 0.1)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        if (isEarning) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = isInsurable, onCheckedChange = { isInsurable = it })
            Text("مشمول بیمه")
            Spacer(modifier = Modifier.width(12.dp))
            Checkbox(checked = isTaxable, onCheckedChange = { isTaxable = it })
            Text("مشمول مالیات")
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (title.isBlank()) return@Button
          val key = "custom_${System.currentTimeMillis()}"
          onCreate(
            PayrollItemEntity(
              monthKey = monthKey,
              isEarning = isEarning,
              itemKey = key,
              titleFa = title.trim(),
              isEnabled = true,
              amountRial = CurrencyManager.fromInputStringToRialString(amountInput),
              formulaExpr = formula.trim(),
              isInsurable = isInsurable,
              isTaxable = isTaxable,
            )
          )
        }
      ) { Text("ثبت") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
  )
}
