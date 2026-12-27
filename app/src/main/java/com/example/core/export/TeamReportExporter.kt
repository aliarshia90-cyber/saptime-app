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
import com.example.core.calendar.JalaliCalendar
import com.example.core.calendar.PersianDigits
import com.example.core.edition.EditionConfig
import com.example.core.payroll.PayrollCalculator
import com.example.feature.supervisor.MemberComputedStats
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import java.math.BigDecimal
import java.math.RoundingMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class TeamReportExportFormat(val titleFa: String, val extension: String) {
  TXT("متنی (TXT)", "txt"),
  CSV("اکسل (CSV)", "csv"),
  PDF("گزارش PDF", "pdf"),
  IMAGE("تصویر (PNG)", "png"),
}

data class TeamExportResult(
  val success: Boolean,
  val format: TeamReportExportFormat,
  val uri: Uri?,
  val displayLocation: String,
  val errorMessage: String? = null,
)

object TeamReportExporter {
  suspend fun export(
    context: Context,
    format: TeamReportExportFormat,
    supervisorName: String,
    jalaliYear: Int,
    jalaliMonth: Int,
    members: List<MemberComputedStats>,
    totalPayrollRial: BigDecimal,
  ): TeamExportResult =
    withContext(Dispatchers.IO) {
      try {
        val monthName = JalaliCalendar.monthName(jalaliMonth)
        val fileName =
          "Sabttime_Team_${jalaliYear}_${jalaliMonth.toString().padStart(2, '0')}.${format.extension}"
        val mimeType =
          when (format) {
            TeamReportExportFormat.TXT -> "text/plain"
            TeamReportExportFormat.CSV -> "text/csv"
            TeamReportExportFormat.PDF -> "application/pdf"
            TeamReportExportFormat.IMAGE -> "image/png"
          }
        val bytes =
          when (format) {
            TeamReportExportFormat.TXT ->
              buildTxtBytes(supervisorName, monthName, jalaliYear, members, totalPayrollRial)
            TeamReportExportFormat.CSV ->
              buildCsvBytes(supervisorName, monthName, jalaliYear, members, totalPayrollRial)
            TeamReportExportFormat.PDF ->
              buildPdfBytes(context, supervisorName, monthName, jalaliYear, members, totalPayrollRial)
            TeamReportExportFormat.IMAGE ->
              buildPngBytes(context, supervisorName, monthName, jalaliYear, members, totalPayrollRial)
          }
        val (uri, location) = saveBytes(context, fileName, mimeType, bytes, format)
        TeamExportResult(success = true, format = format, uri = uri, displayLocation = location)
      } catch (t: Throwable) {
        TeamExportResult(
          success = false,
          format = format,
          uri = null,
          displayLocation = "",
          errorMessage = t.localizedMessage ?: "خطا در خروجی گزارش سرپرست",
        )
      }
    }

  private fun saveBytes(
    context: Context,
    fileName: String,
    mimeType: String,
    bytes: ByteArray,
    format: TeamReportExportFormat,
  ): Pair<Uri, String> {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val isImage = format == TeamReportExportFormat.IMAGE
      val collection =
        if (isImage) MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        else MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
      val exportFolder = if (EditionConfig.isOwnerUnlocked) "SabttimeOwner" else "Sabttime"
      val relativePath =
        if (isImage) "${Environment.DIRECTORY_PICTURES}/$exportFolder"
        else "${Environment.DIRECTORY_DOWNLOADS}/$exportFolder"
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
          ?: throw IllegalStateException("خطا در ایجاد فایل خروجی")
      resolver.openOutputStream(uri)?.use { out: OutputStream -> out.write(bytes) }
      values.clear()
      values.put(MediaStore.MediaColumns.IS_PENDING, 0)
      resolver.update(uri, values, null, null)
      return uri to "$relativePath/$fileName"
    } else {
      val dir =
        File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir, "exports")
          .apply { mkdirs() }
      val file = File(dir, fileName)
      file.writeBytes(bytes)
      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
      return uri to file.absolutePath
    }
  }

  private fun buildTxtBytes(
    supervisorName: String,
    monthName: String,
    year: Int,
    members: List<MemberComputedStats>,
    totalPayrollRial: BigDecimal,
  ): ByteArray {
    val sb = StringBuilder()
    sb.appendLine("===================================================")
    sb.appendLine("     گزارش مدیریتی سرپرست - ثبتایم (SABTTIME)")
    sb.appendLine("===================================================")
    sb.appendLine("سرپرست: ${supervisorName.ifBlank { "ثبت‌نشده" }}")
    sb.appendLine("دوره: $monthName ${PersianDigits.formatInt(year)}")
    sb.appendLine("تعداد اعضای تیم: ${PersianDigits.formatInt(members.size)}")
    sb.appendLine("مجموع برآورد حقوق تیم: ${PayrollCalculator.formatRial(totalPayrollRial)}")
    sb.appendLine("---------------------------------------------------")
    members.forEachIndexed { idx, item ->
      val m = item.member
      sb.appendLine("${PersianDigits.formatInt(idx + 1)}. ${m.fullName} (${m.roleTitle.ifBlank { "عضو تیم" }})")
      sb.appendLine("   امتیاز: ${PersianDigits.formatInt(m.ratingPoints)} از ۱۰۰ | راندمان: ${PersianDigits.formatInt(item.efficiencyPercent)}٪")
      sb.appendLine("   کارکرد ماه: ${PersianDigits.formatMinutesAsHoursMinutes(item.workedMinutesMonth)} ساعت | غیبت: ${PersianDigits.formatInt(item.absentDaysMonth)} روز")
      sb.appendLine("   مرخصی: ${PersianDigits.convert(String.format("%.1f", item.leaveDaysTotal))} روز / ${PersianDigits.convert(String.format("%.1f", item.leaveHoursTotal))} ساعت")
      sb.appendLine("   جمع مزایا و پاداش: ${PayrollCalculator.formatRial(item.totalBenefitsRial)}")
      sb.appendLine("   مجموع دریافتی برآوردی: ${PayrollCalculator.formatRial(item.estimatedCompensationRial)}")
      sb.appendLine()
    }
    sb.appendLine("تولیدشده توسط ثبتایم • ${EditionConfig.CREATOR_NAME}")
    return sb.toString().toByteArray(Charsets.UTF_8)
  }

  private fun buildCsvBytes(
    supervisorName: String,
    monthName: String,
    year: Int,
    members: List<MemberComputedStats>,
    totalPayrollRial: BigDecimal,
  ): ByteArray {
    val sb = StringBuilder()
    // UTF-8 BOM for Persian Excel compatibility
    sb.append('\uFEFF')
    sb.appendLine("سرپرست,${escapeCsv(supervisorName.ifBlank { "ثبت‌نشده" })},دوره,$monthName $year")
    sb.appendLine("نام و نام خانوادگی,سمت,مدرک,سن,امتیاز (از ۱۰۰),ساعت کارکرد (دقیقه),غیبت (روز),مرخصی روزانه,مرخصی ساعتی,حقوق پایه (ریال),مزایا و پاداش (ریال),مجموع برآوردی (ریال)")
    members.forEach { item ->
      val m = item.member
      sb.appendLine(
        listOf(
          escapeCsv(m.fullName),
          escapeCsv(m.roleTitle),
          escapeCsv(m.degree),
          m.age.toString(),
          m.ratingPoints.toString(),
          item.workedMinutesMonth.toString(),
          item.absentDaysMonth.toString(),
          item.leaveDaysTotal.toString(),
          item.leaveHoursTotal.toString(),
          m.baseSalaryRial,
          item.totalBenefitsRial.setScale(0, RoundingMode.HALF_UP).toPlainString(),
          item.estimatedCompensationRial.setScale(0, RoundingMode.HALF_UP).toPlainString(),
        ).joinToString(",")
      )
    }
    sb.appendLine(",,,,,,,,,,,جمع کل تیم,${totalPayrollRial.setScale(0, RoundingMode.HALF_UP).toPlainString()}")
    return sb.toString().toByteArray(Charsets.UTF_8)
  }

  private fun escapeCsv(value: String): String =
    "\"${value.replace("\"", "\"\"")}\""

  private fun loadPersianTypeface(context: Context): Typeface =
    ResourcesCompat.getFont(context, R.font.vazirmatn) ?: Typeface.DEFAULT

  private fun buildPngBytes(
    context: Context,
    supervisorName: String,
    monthName: String,
    year: Int,
    members: List<MemberComputedStats>,
    totalPayrollRial: BigDecimal,
  ): ByteArray {
    val width = 1080
    val rowHeight = 96
    val height = 310 + (members.size.coerceAtLeast(1) * rowHeight) + 90
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(Color.parseColor("#F4F7F9"))

    val tf = loadPersianTypeface(context)
    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0A6C74") }
    canvas.drawRect(0f, 0f, width.toFloat(), 200f, headerPaint)

    val titlePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 42f
        typeface = Typeface.create(tf, Typeface.BOLD)
        textAlign = Paint.Align.RIGHT
      }
    val subPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#D4F4F2")
        textSize = 26f
        typeface = tf
        textAlign = Paint.Align.RIGHT
      }
    canvas.drawText("گزارش عملکرد و حقوق تیم (سرپرست)", width - 48f, 82f, titlePaint)
    canvas.drawText(
      "سرپرست: ${supervisorName.ifBlank { "ثبت‌نشده" }} • $monthName ${PersianDigits.formatInt(year)}",
      width - 48f,
      138f,
      subPaint,
    )

    val bodyPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#102228")
        textSize = 26f
        typeface = Typeface.create(tf, Typeface.BOLD)
        textAlign = Paint.Align.RIGHT
      }
    val metaPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#4A5D66")
        textSize = 22f
        typeface = tf
        textAlign = Paint.Align.RIGHT
      }
    val valPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0A6C74")
        textSize = 25f
        typeface = Typeface.create(tf, Typeface.BOLD)
        textAlign = Paint.Align.LEFT
      }
    val linePaint = Paint().apply { color = Color.parseColor("#D2DCE2"); strokeWidth = 2f }

    var y = 265f
    if (members.isEmpty()) {
      canvas.drawText("هنوز عضوی در تیم ثبت نشده است.", width - 48f, y, bodyPaint)
    } else {
      members.forEach { item ->
        val m = item.member
        canvas.drawText("${m.fullName} (${m.roleTitle.ifBlank { "عضو" }})", width - 48f, y, bodyPaint)
        canvas.drawText(
          "امتیاز: ${PersianDigits.formatInt(m.ratingPoints)} • کارکرد: ${PersianDigits.formatMinutesAsHoursMinutes(item.workedMinutesMonth)} • غیبت: ${PersianDigits.formatInt(item.absentDaysMonth)}",
          width - 48f,
          y + 34f,
          metaPaint,
        )
        canvas.drawText(PayrollCalculator.formatRial(item.estimatedCompensationRial), 48f, y + 14f, valPaint)
        canvas.drawLine(40f, y + 54f, width - 40f, y + 54f, linePaint)
        y += rowHeight
      }
    }

    canvas.drawText(
      "جمع کل حقوق برآوردی تیم: ${PayrollCalculator.formatRial(totalPayrollRial)}",
      width - 48f,
      height - 32f,
      bodyPaint,
    )

    val bos = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.PNG, 100, bos)
    bitmap.recycle()
    return bos.toByteArray()
  }

  private fun buildPdfBytes(
    context: Context,
    supervisorName: String,
    monthName: String,
    year: Int,
    members: List<MemberComputedStats>,
    totalPayrollRial: BigDecimal,
  ): ByteArray {
    val doc = PdfDocument()
    val tf = loadPersianTypeface(context)
    val itemsPerPage = 14
    val totalPages = if (members.isEmpty()) 1 else ((members.size + itemsPerPage - 1) / itemsPerPage)

    val headerPaint = Paint().apply { color = Color.parseColor("#0A6C74") }
    val titlePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 18f
        typeface = Typeface.create(tf, Typeface.BOLD)
        textAlign = Paint.Align.RIGHT
      }
    val subPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#D8F3F0")
        textSize = 11.5f
        typeface = tf
        textAlign = Paint.Align.RIGHT
      }
    val rowTitle =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0F2329")
        textSize = 11.5f
        typeface = Typeface.create(tf, Typeface.BOLD)
        textAlign = Paint.Align.RIGHT
      }
    val rowSub =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#4B5E66")
        textSize = 10f
        typeface = tf
        textAlign = Paint.Align.RIGHT
      }
    val valPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0A6C74")
        textSize = 11f
        typeface = Typeface.create(tf, Typeface.BOLD)
        textAlign = Paint.Align.LEFT
      }
    val linePaint = Paint().apply { color = Color.parseColor("#D8E2E6"); strokeWidth = 0.8f }

    for (pageIdx in 0 until totalPages) {
      val pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageIdx + 1).create()
      val page = doc.startPage(pageInfo)
      val canvas = page.canvas

      canvas.drawRect(0f, 0f, 595f, 92f, headerPaint)
      canvas.drawText("گزارش جامع سرپرست - ثبتایم (SABTTIME)", 560f, 40f, titlePaint)
      canvas.drawText(
        "سرپرست: ${supervisorName.ifBlank { "ثبت‌نشده" }} • $monthName ${PersianDigits.formatInt(year)} • صفحه ${PersianDigits.formatInt(pageIdx + 1)} از ${PersianDigits.formatInt(totalPages)}",
        560f,
        66f,
        subPaint,
      )

      var y = 128f
      if (members.isEmpty()) {
        canvas.drawText("عضوی ثبت نشده است.", 560f, y, rowTitle)
      } else {
        val from = pageIdx * itemsPerPage
        val to = minOf(from + itemsPerPage, members.size)
        for (i in from until to) {
          val item = members[i]
          val m = item.member
          canvas.drawText("${PersianDigits.formatInt(i + 1)}. ${m.fullName} — ${m.roleTitle.ifBlank { "عضو تیم" }}", 560f, y, rowTitle)
          canvas.drawText(
            "امتیاز: ${PersianDigits.formatInt(m.ratingPoints)} | کارکرد: ${PersianDigits.formatMinutesAsHoursMinutes(item.workedMinutesMonth)} | غیبت: ${PersianDigits.formatInt(item.absentDaysMonth)} | مرخصی: ${PersianDigits.convert(String.format("%.1f", item.leaveDaysTotal))} روز",
            560f,
            y + 15f,
            rowSub,
          )
          canvas.drawText(PayrollCalculator.formatRial(item.estimatedCompensationRial), 35f, y + 8f, valPaint)
          canvas.drawLine(35f, y + 24f, 560f, y + 24f, linePaint)
          y += 44f
        }
      }

      if (pageIdx == totalPages - 1) {
        canvas.drawText(
          "تعداد کل اعضا: ${PersianDigits.formatInt(members.size)} نفر • جمع کل حقوق برآوردی تیم: ${PayrollCalculator.formatRial(totalPayrollRial)}",
          560f,
          792f,
          rowTitle,
        )
      }
      canvas.drawText("تولیدشده توسط ثبتایم • ${EditionConfig.CREATOR_NAME}", 560f, 818f, rowSub)
      doc.finishPage(page)
    }

    val bos = ByteArrayOutputStream()
    doc.writeTo(bos)
    doc.close()
    return bos.toByteArray()
  }
}
