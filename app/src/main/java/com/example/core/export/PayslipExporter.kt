package com.example.core.export

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.core.attendance.PeriodAttendanceSummary
import com.example.core.calendar.JalaliCalendar
import com.example.core.calendar.PersianDigits
import com.example.core.edition.EditionConfig
import com.example.core.payroll.PayrollBreakdown
import com.example.core.payroll.PayrollCalculator
import com.example.data.local.entity.CustomSalaryItemEntity
import com.example.data.local.entity.MonthlySalaryConfigEntity
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import java.math.RoundingMode
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class PayslipExportFormat(val titleFa: String, val extension: String, val isPro: Boolean) {
  TXT("متنی (TXT)", "txt", false),
  IMAGE("تصویر (PNG)", "png", true),
  PDF("فایل PDF", "pdf", true),
  EXCEL("اکسل (XLSX)", "xlsx", true),
}

data class ExportResult(
  val success: Boolean,
  val format: PayslipExportFormat,
  val uri: Uri?,
  val displayLocation: String,
  val errorMessage: String? = null,
)

object PayslipExporter {
  suspend fun export(
    context: Context,
    format: PayslipExportFormat,
    config: MonthlySalaryConfigEntity,
    customItems: List<CustomSalaryItemEntity>,
    breakdown: PayrollBreakdown,
    attendanceSummary: PeriodAttendanceSummary,
  ): ExportResult =
    withContext(Dispatchers.IO) {
      try {
        val monthName = JalaliCalendar.monthName(config.jalaliMonth)
        val baseName = "Sabttime_Payslip_${config.jalaliYear}_${config.jalaliMonth.toString().padStart(2, '0')}"
        val fileName = "$baseName.${format.extension}"
        val mimeType =
          when (format) {
            PayslipExportFormat.TXT -> "text/plain"
            PayslipExportFormat.IMAGE -> "image/png"
            PayslipExportFormat.PDF -> "application/pdf"
            PayslipExportFormat.EXCEL ->
              "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
          }

        val bytes =
          when (format) {
            PayslipExportFormat.TXT ->
              buildTxtBytes(config, customItems, breakdown, attendanceSummary, monthName)
            PayslipExportFormat.IMAGE ->
              buildPngBytes(context, config, customItems, breakdown, attendanceSummary, monthName)
            PayslipExportFormat.PDF ->
              buildPdfBytes(context, config, customItems, breakdown, attendanceSummary, monthName)
            PayslipExportFormat.EXCEL ->
              buildXlsxBytes(config, customItems, breakdown, attendanceSummary, monthName)
          }

        val (uri, location) = saveBytesToStorage(context, fileName, mimeType, bytes, format)
        ExportResult(success = true, format = format, uri = uri, displayLocation = location)
      } catch (t: Throwable) {
        ExportResult(
          success = false,
          format = format,
          uri = null,
          displayLocation = "",
          errorMessage = t.localizedMessage ?: "خطا در ذخیره فایل",
        )
      }
    }

  private fun saveBytesToStorage(
    context: Context,
    fileName: String,
    mimeType: String,
    bytes: ByteArray,
    format: PayslipExportFormat,
  ): Pair<Uri, String> {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val collection =
        if (format == PayslipExportFormat.IMAGE) {
          MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
          MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        }
      val exportFolder = if (EditionConfig.isOwnerUnlocked) "SabttimeOwner" else "Sabttime"
      val relativePath =
        if (format == PayslipExportFormat.IMAGE) {
          Environment.DIRECTORY_PICTURES + "/$exportFolder"
        } else {
          Environment.DIRECTORY_DOWNLOADS + "/$exportFolder"
        }
      val values =
        ContentValues().apply {
          put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
          put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
          put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
          put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
      val resolver = context.contentResolver
      val uri =
        resolver.insert(collection, values)
          ?: throw IllegalStateException("امکان ایجاد فایل در حافظه وجود ندارد")
      resolver.openOutputStream(uri)?.use { out: OutputStream -> out.write(bytes) }
      values.clear()
      values.put(MediaStore.MediaColumns.IS_PENDING, 0)
      resolver.update(uri, values, null, null)
      return uri to "$relativePath/$fileName"
    } else {
      val dir =
        File(
          context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir,
          "exports",
        )
      if (!dir.exists()) dir.mkdirs()
      val outFile = File(dir, fileName)
      outFile.writeBytes(bytes)
      val uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
      return uri to outFile.absolutePath
    }
  }

  private fun buildLines(
    config: MonthlySalaryConfigEntity,
    customItems: List<CustomSalaryItemEntity>,
    breakdown: PayrollBreakdown,
    attendanceSummary: PeriodAttendanceSummary,
    monthName: String,
  ): List<Pair<String, String>> {
    val today = JalaliCalendar.today()
    val lines = mutableListOf<Pair<String, String>>()
    lines += "اپلیکیشن" to "ثبتایم (SABTTIME) - ${EditionConfig.CREATOR_NAME}"
    lines += "تاریخ صدور" to "${PersianDigits.formatInt(today.day)} ${today.monthName} ${PersianDigits.formatInt(today.year)}"
    lines += "واحد پول" to com.example.core.currency.CurrencyManager.activeUnit.labelFa
    lines += "دوره فیش" to "$monthName ${PersianDigits.formatInt(config.jalaliYear)}"
    lines += "مجموع کارکرد" to "${PersianDigits.formatMinutesAsHoursMinutes(attendanceSummary.totalWorkedMinutes)} ساعت"
    lines += "روزهای حضور" to "${PersianDigits.formatInt(attendanceSummary.presentDays)} روز"
    lines += "مجموع اضافه‌کاری" to "${PersianDigits.formatMinutesAsHoursMinutes(attendanceSummary.totalOvertimeMinutes)} ساعت"
    if (attendanceSummary.totalHolidayMinutes > 0 || breakdown.holidayWorkPay > java.math.BigDecimal.ZERO) {
      lines += "مجموع تعطیل‌کاری" to "${PersianDigits.formatMinutesAsHoursMinutes(attendanceSummary.totalHolidayMinutes)} ساعت (${PayrollCalculator.formatRial(breakdown.holidayWorkPay)})"
    }
    if (attendanceSummary.missionDays > 0) {
      lines += "روزهای مأموریت" to "${PersianDigits.formatInt(attendanceSummary.missionDays)} روز"
    }
    lines += "نرخ ساعتی عادی" to PayrollCalculator.formatRial(breakdown.normalHourlyRate)
    lines += "نرخ ساعتی اضافه‌کاری" to PayrollCalculator.formatRial(breakdown.overtimeHourlyRate)
    lines += "حقوق پایه" to PayrollCalculator.formatRial(breakdown.baseSalary)
    lines += "مبلغ اضافه‌کاری" to PayrollCalculator.formatRial(breakdown.effectiveOvertimePay)
    lines += "حق مسکن" to PayrollCalculator.formatRial(breakdown.housingAllowance)
    lines += "بن خواربار" to PayrollCalculator.formatRial(breakdown.foodAllowance)
    lines += "حق اولاد" to PayrollCalculator.formatRial(breakdown.childAllowance)
    lines += "حق تأهل" to PayrollCalculator.formatRial(breakdown.maritalAllowance)
    lines += "کمک‌هزینه‌ها" to PayrollCalculator.formatRial(breakdown.subsidies)
    lines += "حق شیفت" to PayrollCalculator.formatRial(breakdown.shiftAllowance)
    lines += "پاداش / عیدی / سنوات" to PayrollCalculator.formatRial(breakdown.bonus + breakdown.eidBonus + breakdown.severancePay)
    lines += "مأموریت و سایر مزایا" to PayrollCalculator.formatRial(breakdown.missionAllowance + breakdown.otherBenefits)
    customItems.filter { it.isBenefit }.forEach {
      lines += "مزیت: ${it.title}" to if (it.isPercentage) "${PersianDigits.convert(it.valueStr)}٪" else com.example.core.currency.CurrencyManager.formatRialString(it.valueStr)
    }
    lines += "جمع ناخالص و مزایا" to PayrollCalculator.formatRial(breakdown.grossPay)
    lines += "بیمه تأمین اجتماعی" to PayrollCalculator.formatRial(breakdown.socialSecurityDeduction)
    lines += "بیمه تکمیلی و صندوق" to PayrollCalculator.formatRial(breakdown.supplementaryInsuranceDeduction + breakdown.companyFundDeduction)
    lines += "کسر غیبت و تأخیر" to PayrollCalculator.formatRial(breakdown.absenceDeduction + breakdown.latenessDeduction)
    lines += "مساعده، وام و سایر کسورات" to PayrollCalculator.formatRial(breakdown.advanceSalaryDeduction + breakdown.loanInstallmentDeduction + breakdown.otherDeductions)
    customItems.filter { !it.isBenefit }.forEach {
      lines += "کسر: ${it.title}" to if (it.isPercentage) "${PersianDigits.convert(it.valueStr)}٪" else com.example.core.currency.CurrencyManager.formatRialString(it.valueStr)
    }
    lines += "جمع کسورات" to PayrollCalculator.formatRial(breakdown.totalDeductions)
    lines += "خالص دریافتی" to PayrollCalculator.formatRial(breakdown.netPay)
    lines += "میانگین درآمد روزانه" to PayrollCalculator.formatRial(breakdown.averageDailyIncome)
    return lines
  }

  private fun buildTxtBytes(
    config: MonthlySalaryConfigEntity,
    customItems: List<CustomSalaryItemEntity>,
    breakdown: PayrollBreakdown,
    attendanceSummary: PeriodAttendanceSummary,
    monthName: String,
  ): ByteArray {
    val sb = StringBuilder()
    sb.appendLine("============================================")
    sb.appendLine("        فیش حقوقی ماهانه ثبتایم (SABTTIME)")
    sb.appendLine("============================================")
    buildLines(config, customItems, breakdown, attendanceSummary, monthName).forEach { (k, v) ->
      sb.appendLine("$k: $v")
    }
    sb.appendLine("============================================")
    return sb.toString().toByteArray(Charsets.UTF_8)
  }

  private fun loadPersianTypeface(context: Context): Typeface {
    return ResourcesCompat.getFont(context, R.font.vazirmatn) ?: Typeface.DEFAULT
  }

  private fun buildPngBytes(
    context: Context,
    config: MonthlySalaryConfigEntity,
    customItems: List<CustomSalaryItemEntity>,
    breakdown: PayrollBreakdown,
    attendanceSummary: PeriodAttendanceSummary,
    monthName: String,
  ): ByteArray {
    val lines = buildLines(config, customItems, breakdown, attendanceSummary, monthName)
    val width = 1080
    val rowHeight = 58
    val height = 280 + (lines.size * rowHeight) + 80
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(Color.parseColor("#F5F9F8"))

    val typeface = loadPersianTypeface(context)
    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0E5E63") }
    canvas.drawRect(0f, 0f, width.toFloat(), 190f, headerPaint)

    val titlePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 44f
        this.typeface = Typeface.create(typeface, Typeface.BOLD)
        textAlign = Paint.Align.RIGHT
      }
    val subPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#D8F3F0")
        textSize = 28f
        this.typeface = typeface
        textAlign = Paint.Align.RIGHT
      }
    canvas.drawText("فیش حقوقی ماهانه ثبتایم", width - 56f, 88f, titlePaint)
    canvas.drawText(
      "$monthName ${PersianDigits.formatInt(config.jalaliYear)} • ${EditionConfig.CREATOR_NAME}",
      width - 56f,
      142f,
      subPaint,
    )

    val labelPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#2B4042")
        textSize = 27f
        this.typeface = typeface
        textAlign = Paint.Align.RIGHT
      }
    val valPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0D2729")
        textSize = 27f
        this.typeface = Typeface.create(typeface, Typeface.BOLD)
        textAlign = Paint.Align.LEFT
      }
    val dividerPaint =
      Paint().apply {
        color = Color.parseColor("#D7E3E2")
        strokeWidth = 2f
      }

    var y = 250f
    lines.forEachIndexed { idx, (label, value) ->
      if (idx == lines.lastIndex - 1) {
        val highlight = Paint().apply { color = Color.parseColor("#BCECEB") }
        canvas.drawRect(36f, y - 40f, width - 36f, y + 16f, highlight)
      }
      canvas.drawText(label, width - 56f, y, labelPaint)
      canvas.drawText(value, 56f, y, valPaint)
      canvas.drawLine(48f, y + 18f, width - 48f, y + 18f, dividerPaint)
      y += rowHeight
    }

    val bos = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.PNG, 100, bos)
    bitmap.recycle()
    return bos.toByteArray()
  }

  private fun buildPdfBytes(
    context: Context,
    config: MonthlySalaryConfigEntity,
    customItems: List<CustomSalaryItemEntity>,
    breakdown: PayrollBreakdown,
    attendanceSummary: PeriodAttendanceSummary,
    monthName: String,
  ): ByteArray {
    val lines = buildLines(config, customItems, breakdown, attendanceSummary, monthName)
    val doc = PdfDocument()
    val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
    val page = doc.startPage(pageInfo)
    val canvas = page.canvas
    val typeface = loadPersianTypeface(context)

    val headerPaint = Paint().apply { color = Color.parseColor("#0E5E63") }
    canvas.drawRect(0f, 0f, 595f, 95f, headerPaint)

    val titlePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 20f
        this.typeface = Typeface.create(typeface, Typeface.BOLD)
        textAlign = Paint.Align.RIGHT
      }
    val subPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#D8F3F0")
        textSize = 12f
        this.typeface = typeface
        textAlign = Paint.Align.RIGHT
      }
    canvas.drawText("فیش حقوقی ماهانه ثبتایم (SABTTIME)", 560f, 42f, titlePaint)
    canvas.drawText(
      "$monthName ${PersianDigits.formatInt(config.jalaliYear)} — ${EditionConfig.CREATOR_NAME}",
      560f,
      68f,
      subPaint,
    )

    val labelPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#213537")
        textSize = 11.5f
        this.typeface = typeface
        textAlign = Paint.Align.RIGHT
      }
    val valuePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0B2022")
        textSize = 11.5f
        this.typeface = Typeface.create(typeface, Typeface.BOLD)
        textAlign = Paint.Align.LEFT
      }
    val linePaint =
      Paint().apply {
        color = Color.parseColor("#DCE7E6")
        strokeWidth = 1f
      }

    var y = 130f
    lines.forEach { (label, value) ->
      canvas.drawText(label, 560f, y, labelPaint)
      canvas.drawText(value, 35f, y, valuePaint)
      canvas.drawLine(35f, y + 7f, 560f, y + 7f, linePaint)
      y += 26f
    }

    doc.finishPage(page)
    val bos = ByteArrayOutputStream()
    doc.writeTo(bos)
    doc.close()
    return bos.toByteArray()
  }

  private fun escapeXml(text: String): String =
    text
      .replace("&", "&amp;")
      .replace("<", "&lt;")
      .replace(">", "&gt;")
      .replace("\"", "&quot;")

  private fun buildXlsxBytes(
    config: MonthlySalaryConfigEntity,
    customItems: List<CustomSalaryItemEntity>,
    breakdown: PayrollBreakdown,
    attendanceSummary: PeriodAttendanceSummary,
    monthName: String,
  ): ByteArray {
    val rows = mutableListOf<Pair<String, String>>()
    rows += "عنوان ردیف" to "مقدار / مبلغ (ریال)"
    rows += "دوره" to "$monthName ${config.jalaliYear}"
    rows += "مجموع کارکرد (دقیقه)" to attendanceSummary.totalWorkedMinutes.toString()
    rows += "نرخ ساعتی عادی" to breakdown.normalHourlyRate.setScale(2, RoundingMode.HALF_UP).toPlainString()
    rows += "نرخ اضافه‌کاری ساعتی" to breakdown.overtimeHourlyRate.setScale(2, RoundingMode.HALF_UP).toPlainString()
    rows += "حقوق پایه" to breakdown.baseSalary.setScale(0, RoundingMode.HALF_UP).toPlainString()
    rows += "مبلغ اضافه‌کاری" to breakdown.effectiveOvertimePay.setScale(0, RoundingMode.HALF_UP).toPlainString()
    rows += "حق مسکن" to breakdown.housingAllowance.setScale(0, RoundingMode.HALF_UP).toPlainString()
    rows += "بن خواربار" to breakdown.foodAllowance.setScale(0, RoundingMode.HALF_UP).toPlainString()
    rows += "حق اولاد" to breakdown.childAllowance.setScale(0, RoundingMode.HALF_UP).toPlainString()
    rows += "کمک‌هزینه‌ها" to breakdown.subsidies.setScale(0, RoundingMode.HALF_UP).toPlainString()
    rows += "حق شیفت" to breakdown.shiftAllowance.setScale(0, RoundingMode.HALF_UP).toPlainString()
    rows += "پاداش" to breakdown.bonus.setScale(0, RoundingMode.HALF_UP).toPlainString()
    rows += "عیدی" to breakdown.eidBonus.setScale(0, RoundingMode.HALF_UP).toPlainString()
    rows += "سنوات" to breakdown.severancePay.setScale(0, RoundingMode.HALF_UP).toPlainString()
    rows += "مأموریت" to breakdown.missionAllowance.setScale(0, RoundingMode.HALF_UP).toPlainString()
    rows += "سایر مزایا" to breakdown.otherBenefits.setScale(0, RoundingMode.HALF_UP).toPlainString()
    customItems.filter { it.isBenefit }.forEach {
      rows += "مزیت: ${it.title}" to it.valueStr
    }
    rows += "جمع ناخالص" to breakdown.grossPay.setScale(0, RoundingMode.HALF_UP).toPlainString()
    rows += "تأمین اجتماعی" to breakdown.socialSecurityDeduction.setScale(0, RoundingMode.HALF_UP).toPlainString()
    rows += "بیمه تکمیلی" to breakdown.supplementaryInsuranceDeduction.setScale(0, RoundingMode.HALF_UP).toPlainString()
    rows += "صندوق شرکت" to breakdown.companyFundDeduction.setScale(0, RoundingMode.HALF_UP).toPlainString()
    rows += "کسر غیبت" to breakdown.absenceDeduction.setScale(0, RoundingMode.HALF_UP).toPlainString()
    rows += "کسر تأخیر" to breakdown.latenessDeduction.setScale(0, RoundingMode.HALF_UP).toPlainString()
    rows += "مساعده" to breakdown.advanceSalaryDeduction.setScale(0, RoundingMode.HALF_UP).toPlainString()
    rows += "وام و اقساط" to breakdown.loanInstallmentDeduction.setScale(0, RoundingMode.HALF_UP).toPlainString()
    rows += "سایر کسورات" to breakdown.otherDeductions.setScale(0, RoundingMode.HALF_UP).toPlainString()
    customItems.filter { !it.isBenefit }.forEach {
      rows += "کسر: ${it.title}" to it.valueStr
    }
    rows += "جمع کسورات" to breakdown.totalDeductions.setScale(0, RoundingMode.HALF_UP).toPlainString()
    rows += "خالص دریافتی" to breakdown.netPay.setScale(0, RoundingMode.HALF_UP).toPlainString()

    val sheetRowsXml = StringBuilder()
    rows.forEachIndexed { index, (colA, colB) ->
      val r = index + 1
      val isNumeric = index > 1 && colB.toDoubleOrNull() != null
      val cellB =
        if (isNumeric) {
          """<c r="B$r"><v>${escapeXml(colB)}</v></c>"""
        } else {
          """<c r="B$r" t="inlineStr"><is><t>${escapeXml(colB)}</t></is></c>"""
        }
      sheetRowsXml.append(
        """<row r="$r"><c r="A$r" t="inlineStr"><is><t>${escapeXml(colA)}</t></is></c>$cellB</row>"""
      )
    }

    val sheetXml =
      """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <sheetViews>
    <sheetView workbookViewId="0" rightToLeft="1"/>
  </sheetViews>
  <cols>
    <col min="1" max="1" width="32" customWidth="1"/>
    <col min="2" max="2" width="24" customWidth="1"/>
  </cols>
  <sheetData>$sheetRowsXml</sheetData>
</worksheet>"""

    val contentTypes =
      """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>"""

    val rels =
      """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    val workbook =
      """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="فیش حقوقی" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""

    val workbookRels =
      """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
</Relationships>"""

    val bos = ByteArrayOutputStream()
    ZipOutputStream(bos).use { zos ->
      fun put(path: String, xml: String) {
        zos.putNextEntry(ZipEntry(path))
        zos.write(xml.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
      }
      put("[Content_Types].xml", contentTypes)
      put("_rels/.rels", rels)
      put("xl/workbook.xml", workbook)
      put("xl/_rels/workbook.xml.rels", workbookRels)
      put("xl/worksheets/sheet1.xml", sheetXml)
    }
    return bos.toByteArray()
  }
}
