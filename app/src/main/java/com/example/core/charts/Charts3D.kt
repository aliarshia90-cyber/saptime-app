package com.example.core.charts

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.calendar.PersianDigits
import com.example.core.designsystem.SabttimeThemeSpec
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

enum class Chart3DStyle(
  val id: String,
  val titleFa: String,
  val subtitleFa: String,
  val isPro: Boolean,
) {
  FREE_LINE_CHART(
    id = "line_chart",
    titleFa = "نمودار خطی",
    subtitleFa = "روند خطی کارکرد و درآمد روزانه",
    isPro = false,
  ),
  ISOMETRIC_BARS(
    id = "isometric_bars",
    titleFa = "نمودار میله‌ای سه‌بعدی",
    subtitleFa = "ستون‌های سه‌بعدی کارکرد در بازه انتخابی",
    isPro = false,
  ),
  TILTED_PIE_BREAKDOWN(
    id = "tilted_pie",
    titleFa = "نمودار گرد سه‌بعدی",
    subtitleFa = "سهم حقوق پایه، اضافه‌کاری، مزایا و کسورات",
    isPro = false,
  ),
  MULTI_MONTH_PILLARS(
    id = "multi_month_pillars",
    titleFa = "مقایسه سه‌بعدی چندماهه",
    subtitleFa = "ناخالص، خالص دریافتی و کسورات ماهانه",
    isPro = true,
  ),
  PRISM_TREND_RIBBON(
    id = "prism_trend_ribbon",
    titleFa = "روبان حجمی روند درآمد",
    subtitleFa = "تغییرات سه‌بعدی درآمد روزانه",
    isPro = true,
  ),
  STACKED_OVERTIME(
    id = "stacked_overtime",
    titleFa = "ستون انباشته عادی و اضافه‌کاری",
    subtitleFa = "تفکیک سه‌بعدی ساعات موظف و اضافه‌کاری",
    isPro = true,
  ),
}

data class Chart3DEntry(
  val label: String,
  val primaryValue: Float,
  val secondaryValue: Float = 0f,
  val tertiaryValue: Float = 0f,
  val detailTitle: String,
  val detailLines: List<String>,
)

@Composable
fun InteractiveChart3D(
  style: Chart3DStyle,
  entries: List<Chart3DEntry>,
  theme: SabttimeThemeSpec,
  emptyMessage: String,
  modifier: Modifier = Modifier,
) {
  var selectedIndex by remember(style, entries) {
    mutableIntStateOf(if (entries.isNotEmpty()) entries.lastIndex else -1)
  }

  if (entries.isEmpty()) {
    Surface(
      modifier = modifier.fillMaxWidth(),
      shape = RoundedCornerShape((theme.cornerRadiusDp * 0.7f).dp),
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
      border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
    ) {
      Box(
        modifier = Modifier.fillMaxWidth().padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = emptyMessage,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    return
  }

  val primary = theme.colorScheme.primary
  val secondary = theme.colorScheme.secondary
  val tertiary = theme.colorScheme.tertiary
  val gridColor = theme.colorScheme.outline.copy(alpha = 0.35f)
  val floorColor = theme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
  val highlight = MaterialTheme.colorScheme.onSurface

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(232.dp)
          .clip(RoundedCornerShape((theme.cornerRadiusDp * 0.75f).dp))
          .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
    ) {
      Canvas(
        modifier =
          Modifier.fillMaxWidth()
            .height(232.dp)
            .pointerInput(style, entries) {
              detectTapGestures { offset ->
                when (style) {
                  Chart3DStyle.TILTED_PIE_BREAKDOWN -> {
                    val idx = hitTestTiltedPie(offset, size.width.toFloat(), size.height.toFloat(), entries)
                    if (idx >= 0) selectedIndex = idx
                  }
                  else -> {
                    val count = entries.size
                    val horizontalPad = 18.dp.toPx()
                    val usableW = (size.width - horizontalPad * 2).coerceAtLeast(1f)
                    val slotW = usableW / count
                    val rawIndex = ((offset.x - horizontalPad) / slotW).toInt()
                    selectedIndex = rawIndex.coerceIn(0, count - 1)
                  }
                }
              }
            }
      ) {
        when (style) {
          Chart3DStyle.FREE_LINE_CHART ->
            drawInteractiveLineChart(
              entries = entries,
              selectedIndex = selectedIndex,
              lineColor = primary,
              accentColor = secondary,
              gridColor = gridColor,
              highlightColor = highlight,
            )
          Chart3DStyle.ISOMETRIC_BARS ->
            drawIsometricBars(
              entries = entries,
              selectedIndex = selectedIndex,
              baseColor = primary,
              selectedColor = secondary,
              gridColor = gridColor,
              floorColor = floorColor,
            )
          Chart3DStyle.MULTI_MONTH_PILLARS ->
            drawGroupedPillars(
              entries = entries,
              selectedIndex = selectedIndex,
              colorA = primary,
              colorB = tertiary,
              colorC = secondary,
              gridColor = gridColor,
              floorColor = floorColor,
            )
          Chart3DStyle.PRISM_TREND_RIBBON ->
            drawPrismTrendRibbon(
              entries = entries,
              selectedIndex = selectedIndex,
              ribbonColor = primary,
              accentColor = secondary,
              gridColor = gridColor,
              floorColor = floorColor,
            )
          Chart3DStyle.STACKED_OVERTIME ->
            drawStackedOvertime3D(
              entries = entries,
              selectedIndex = selectedIndex,
              regularColor = primary,
              overtimeColor = secondary,
              gridColor = gridColor,
              floorColor = floorColor,
              highlightColor = highlight,
            )
          Chart3DStyle.TILTED_PIE_BREAKDOWN ->
            drawTiltedPie3D(
              entries = entries,
              selectedIndex = selectedIndex,
              palette = listOf(primary, secondary, tertiary, Color(0xFFD14B4B)),
            )
        }
      }
    }

    // Compact X-axis labels row for bar/ribbon styles or legend for pie
    if (style == Chart3DStyle.TILTED_PIE_BREAKDOWN) {
      val palette = listOf(primary, secondary, tertiary, Color(0xFFD14B4B))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        entries.take(4).forEachIndexed { idx, entry ->
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.weight(1f),
          ) {
            Box(
              modifier = Modifier.size(10.dp).clip(CircleShape).background(palette[idx % palette.size])
            )
            Text(
              text = entry.label,
              style = MaterialTheme.typography.labelSmall,
              maxLines = 1,
            )
          }
        }
      }
    } else {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        val visibleLabels =
          if (entries.size <= 7) entries
          else listOf(entries.first(), entries[entries.size / 2], entries.last())
        visibleLabels.forEach { item ->
          Text(
            text = PersianDigits.convert(item.label),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    val selected = entries.getOrNull(selectedIndex)
    AnimatedVisibility(visible = selected != null) {
      selected?.let { entry ->
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape((theme.cornerRadiusDp * 0.65f).dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Text(
              text = "جزئیات لمس‌شده: ${PersianDigits.convert(entry.detailTitle)}",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
            entry.detailLines.forEach { line ->
              Text(
                text = PersianDigits.convert(line),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }
    }
  }
}

private fun DrawScope.draw3DBackdropPlane(
  padLeft: Float,
  padRight: Float,
  topY: Float,
  bottomY: Float,
  depthX: Float,
  depthY: Float,
  gridColor: Color,
  floorColor: Color,
) {
  val floorPath =
    Path().apply {
      moveTo(padLeft, bottomY)
      lineTo(size.width - padRight, bottomY)
      lineTo(size.width - padRight + depthX, bottomY - depthY)
      lineTo(padLeft + depthX, bottomY - depthY)
      close()
    }
  drawPath(floorPath, color = floorColor)

  for (step in 0..3) {
    val y = bottomY - (bottomY - topY) * (step / 3f)
    drawLine(
      color = gridColor,
      start = Offset(padLeft + depthX, y - depthY),
      end = Offset(size.width - padRight + depthX, y - depthY),
      strokeWidth = 1f,
    )
    drawLine(
      color = gridColor.copy(alpha = 0.25f),
      start = Offset(padLeft, y),
      end = Offset(padLeft + depthX, y - depthY),
      strokeWidth = 1f,
    )
  }
}

private fun DrawScope.draw3DPrism(
  x: Float,
  bottomY: Float,
  width: Float,
  height: Float,
  depthX: Float,
  depthY: Float,
  frontColor: Color,
  isSelected: Boolean,
) {
  if (height <= 1f) return
  val topY = bottomY - height
  val topFaceColor = lerp(frontColor, Color.White, if (isSelected) 0.42f else 0.28f)
  val sideFaceColor = lerp(frontColor, Color.Black, if (isSelected) 0.16f else 0.30f)

  // Shadow
  drawRect(
    color = Color.Black.copy(alpha = 0.12f),
    topLeft = Offset(x + 3f, bottomY - 2f),
    size = Size(width + depthX * 0.6f, 4f),
  )

  // Front face
  drawRect(
    brush = Brush.verticalGradient(listOf(topFaceColor.copy(alpha = 0.92f), frontColor)),
    topLeft = Offset(x, topY),
    size = Size(width, height),
  )

  // Right extruded side face
  val sidePath =
    Path().apply {
      moveTo(x + width, topY)
      lineTo(x + width + depthX, topY - depthY)
      lineTo(x + width + depthX, bottomY - depthY)
      lineTo(x + width, bottomY)
      close()
    }
  drawPath(sidePath, color = sideFaceColor)

  // Top isometric face
  val topPath =
    Path().apply {
      moveTo(x, topY)
      lineTo(x + depthX, topY - depthY)
      lineTo(x + width + depthX, topY - depthY)
      lineTo(x + width, topY)
      close()
    }
  drawPath(topPath, color = topFaceColor)

  if (isSelected) {
    drawRect(
      color = Color.White.copy(alpha = 0.7f),
      topLeft = Offset(x, topY),
      size = Size(width, height),
      style = Stroke(width = 2.2f),
    )
  }
}

private fun DrawScope.drawInteractiveLineChart(
  entries: List<Chart3DEntry>,
  selectedIndex: Int,
  lineColor: Color,
  accentColor: Color,
  gridColor: Color,
  highlightColor: Color,
) {
  val padH = 22.dp.toPx()
  val topY = 24.dp.toPx()
  val bottomY = size.height - 20.dp.toPx()
  val usableW = (size.width - padH * 2).coerceAtLeast(10f)

  for (step in 0..3) {
    val y = bottomY - (bottomY - topY) * (step / 3f)
    drawLine(
      color = gridColor.copy(alpha = if (step == 0) 0.55f else 0.25f),
      start = Offset(padH, y),
      end = Offset(size.width - padH, y),
      strokeWidth = 1f,
    )
  }

  val maxVal = max(1f, entries.maxOf { it.primaryValue })
  val stepX = if (entries.size <= 1) 0f else usableW / (entries.size - 1)
  val pts =
    entries.mapIndexed { idx, e ->
      val x = if (entries.size == 1) padH + usableW / 2f else padH + idx * stepX
      val y = bottomY - (bottomY - topY) * (e.primaryValue / maxVal).coerceIn(0f, 1f)
      Offset(x, y)
    }

  if (pts.size >= 2) {
    val areaPath =
      Path().apply {
        moveTo(pts.first().x, bottomY)
        pts.forEach { lineTo(it.x, it.y) }
        lineTo(pts.last().x, bottomY)
        close()
      }
    drawPath(
      path = areaPath,
      brush = Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.02f))),
    )
    for (i in 0 until pts.lastIndex) {
      drawLine(
        color = lineColor,
        start = pts[i],
        end = pts[i + 1],
        strokeWidth = 3.dp.toPx(),
      )
    }
  }

  pts.forEachIndexed { idx, pt ->
    val isSelected = idx == selectedIndex
    if (isSelected) {
      drawLine(
        color = accentColor.copy(alpha = 0.35f),
        start = Offset(pt.x, topY),
        end = Offset(pt.x, bottomY),
        strokeWidth = 1.5.dp.toPx(),
      )
      drawCircle(color = accentColor.copy(alpha = 0.25f), radius = 11.dp.toPx(), center = pt)
    }
    drawCircle(
      color = if (isSelected) accentColor else lineColor,
      radius = if (isSelected) 6.dp.toPx() else 4.dp.toPx(),
      center = pt,
    )
    drawCircle(
      color = if (isSelected) Color.White else highlightColor.copy(alpha = 0.15f),
      radius = if (isSelected) 2.5.dp.toPx() else 1.5.dp.toPx(),
      center = pt,
    )
  }
}

private fun DrawScope.drawIsometricBars(
  entries: List<Chart3DEntry>,
  selectedIndex: Int,
  baseColor: Color,
  selectedColor: Color,
  gridColor: Color,
  floorColor: Color,
) {
  val padH = 18.dp.toPx()
  val topY = 26.dp.toPx()
  val bottomY = size.height - 20.dp.toPx()
  val depthX = 11.dp.toPx()
  val depthY = 8.dp.toPx()

  draw3DBackdropPlane(padH, padH + depthX, topY, bottomY, depthX, depthY, gridColor, floorColor)

  val maxVal = max(1f, entries.maxOf { it.primaryValue })
  val usableW = (size.width - padH * 2 - depthX).coerceAtLeast(10f)
  val slotW = usableW / entries.size
  val barW = min(28.dp.toPx(), slotW * 0.58f)

  entries.forEachIndexed { idx, entry ->
    val ratio = (entry.primaryValue / maxVal).coerceIn(0f, 1f)
    val h = (bottomY - topY) * ratio
    val x = padH + idx * slotW + (slotW - barW) / 2f
    draw3DPrism(
      x = x,
      bottomY = bottomY,
      width = barW,
      height = max(4f, h),
      depthX = depthX,
      depthY = depthY,
      frontColor = if (idx == selectedIndex) selectedColor else baseColor,
      isSelected = idx == selectedIndex,
    )
  }
}

private fun DrawScope.drawGroupedPillars(
  entries: List<Chart3DEntry>,
  selectedIndex: Int,
  colorA: Color,
  colorB: Color,
  colorC: Color,
  gridColor: Color,
  floorColor: Color,
) {
  val padH = 18.dp.toPx()
  val topY = 26.dp.toPx()
  val bottomY = size.height - 20.dp.toPx()
  val depthX = 8.dp.toPx()
  val depthY = 6.dp.toPx()

  draw3DBackdropPlane(padH, padH + depthX, topY, bottomY, depthX, depthY, gridColor, floorColor)

  val maxVal =
    max(1f, entries.maxOf { max(it.primaryValue, max(it.secondaryValue, it.tertiaryValue)) })
  val usableW = (size.width - padH * 2 - depthX).coerceAtLeast(10f)
  val slotW = usableW / entries.size
  val pillarW = min(13.dp.toPx(), slotW * 0.24f)
  val gap = 2.5.dp.toPx()

  entries.forEachIndexed { idx, entry ->
    val groupCenter = padH + idx * slotW + slotW / 2f
    val totalGroupW = pillarW * 3 + gap * 2
    val startX = groupCenter - totalGroupW / 2f
    val selected = idx == selectedIndex

    val values = listOf(entry.primaryValue to colorA, entry.secondaryValue to colorB, entry.tertiaryValue to colorC)
    values.forEachIndexed { pIdx, (v, c) ->
      val h = ((bottomY - topY) * (v / maxVal).coerceIn(0f, 1f)).coerceAtLeast(if (v > 0f) 4f else 0f)
      draw3DPrism(
        x = startX + pIdx * (pillarW + gap),
        bottomY = bottomY,
        width = pillarW,
        height = h,
        depthX = depthX,
        depthY = depthY,
        frontColor = c,
        isSelected = selected,
      )
    }
  }
}

private fun DrawScope.drawPrismTrendRibbon(
  entries: List<Chart3DEntry>,
  selectedIndex: Int,
  ribbonColor: Color,
  accentColor: Color,
  gridColor: Color,
  floorColor: Color,
) {
  val padH = 18.dp.toPx()
  val topY = 28.dp.toPx()
  val bottomY = size.height - 20.dp.toPx()
  val depthX = 14.dp.toPx()
  val depthY = 10.dp.toPx()

  draw3DBackdropPlane(padH, padH + depthX, topY, bottomY, depthX, depthY, gridColor, floorColor)

  val maxVal = max(1f, entries.maxOf { it.primaryValue })
  val usableW = (size.width - padH * 2 - depthX).coerceAtLeast(10f)
  val stepX = if (entries.size <= 1) 0f else usableW / (entries.size - 1)

  val pts =
    entries.mapIndexed { idx, e ->
      val x = if (entries.size == 1) padH + usableW / 2f else padH + idx * stepX
      val y = bottomY - (bottomY - topY) * (e.primaryValue / maxVal).coerceIn(0f, 1f)
      Offset(x, y)
    }

  if (pts.size >= 2) {
    // Translucent vertical front area under ribbon
    val areaPath =
      Path().apply {
        moveTo(pts.first().x, bottomY)
        pts.forEach { lineTo(it.x, it.y) }
        lineTo(pts.last().x, bottomY)
        close()
      }
    drawPath(
      path = areaPath,
      brush =
        Brush.verticalGradient(
          colors = listOf(ribbonColor.copy(alpha = 0.45f), ribbonColor.copy(alpha = 0.06f))
        ),
    )

    // 3D Extruded Top Ribbon Face
    for (i in 0 until pts.lastIndex) {
      val a = pts[i]
      val b = pts[i + 1]
      val topRibbon =
        Path().apply {
          moveTo(a.x, a.y)
          lineTo(b.x, b.y)
          lineTo(b.x + depthX, b.y - depthY)
          lineTo(a.x + depthX, a.y - depthY)
          close()
        }
      drawPath(topRibbon, color = lerp(ribbonColor, Color.White, 0.3f).copy(alpha = 0.9f))
      drawLine(
        color = ribbonColor,
        start = a,
        end = b,
        strokeWidth = 3.dp.toPx(),
      )
    }
  }

  pts.forEachIndexed { idx, pt ->
    val isSelected = idx == selectedIndex
    drawCircle(
      color = if (isSelected) accentColor else ribbonColor,
      radius = if (isSelected) 7.dp.toPx() else 4.5.dp.toPx(),
      center = pt,
    )
    if (isSelected) {
      drawCircle(
        color = Color.White,
        radius = 3.dp.toPx(),
        center = pt,
      )
    }
  }
}

private fun DrawScope.drawStackedOvertime3D(
  entries: List<Chart3DEntry>,
  selectedIndex: Int,
  regularColor: Color,
  overtimeColor: Color,
  gridColor: Color,
  floorColor: Color,
  highlightColor: Color,
) {
  val padH = 18.dp.toPx()
  val topY = 26.dp.toPx()
  val bottomY = size.height - 20.dp.toPx()
  val depthX = 11.dp.toPx()
  val depthY = 8.dp.toPx()

  draw3DBackdropPlane(padH, padH + depthX, topY, bottomY, depthX, depthY, gridColor, floorColor)

  val maxVal = max(1f, entries.maxOf { it.primaryValue + it.secondaryValue })
  val usableW = (size.width - padH * 2 - depthX).coerceAtLeast(10f)
  val slotW = usableW / entries.size
  val barW = min(26.dp.toPx(), slotW * 0.56f)

  entries.forEachIndexed { idx, entry ->
    val x = padH + idx * slotW + (slotW - barW) / 2f
    val selected = idx == selectedIndex
    val hReg = (bottomY - topY) * (entry.primaryValue / maxVal).coerceIn(0f, 1f)
    val hOt = (bottomY - topY) * (entry.secondaryValue / maxVal).coerceIn(0f, 1f)

    if (hReg > 0f) {
      draw3DPrism(
        x = x,
        bottomY = bottomY,
        width = barW,
        height = max(3f, hReg),
        depthX = depthX,
        depthY = depthY,
        frontColor = regularColor,
        isSelected = selected,
      )
    }
    if (hOt > 0f) {
      draw3DPrism(
        x = x,
        bottomY = bottomY - hReg,
        width = barW,
        height = max(3f, hOt),
        depthX = depthX,
        depthY = depthY,
        frontColor = overtimeColor,
        isSelected = selected,
      )
    }
    if (selected) {
      drawCircle(color = highlightColor, radius = 3.dp.toPx(), center = Offset(x + barW / 2f, bottomY + 8.dp.toPx()))
    }
  }
}

private fun DrawScope.drawTiltedPie3D(
  entries: List<Chart3DEntry>,
  selectedIndex: Int,
  palette: List<Color>,
) {
  val total = entries.sumOf { it.primaryValue.toDouble() }.toFloat()
  if (total <= 0f) return

  val rx = min(size.width * 0.34f, 118.dp.toPx())
  val ry = rx * 0.54f
  val centerX = size.width / 2f
  val centerY = size.height * 0.45f
  val depthPx = 22.dp.toPx()

  // Extruded bottom skirt layers (bottom-to-top painter algorithm)
  val steps = 14
  for (layer in steps downTo 1) {
    val offsetY = depthPx * (layer / steps.toFloat())
    var startAngle = -90f
    entries.forEachIndexed { idx, entry ->
      val sweep = 360f * (entry.primaryValue / total)
      val baseCol = palette[idx % palette.size]
      val darkCol = lerp(baseCol, Color.Black, 0.35f)
      val pull = if (idx == selectedIndex) 8.dp.toPx() else 0f
      val midRad = Math.toRadians((startAngle + sweep / 2f).toDouble())
      val dx = (cos(midRad) * pull).toFloat()
      val dy = (sin(midRad) * pull * 0.54f).toFloat()

      drawArc(
        color = darkCol,
        startAngle = startAngle,
        sweepAngle = sweep,
        useCenter = true,
        topLeft = Offset(centerX - rx + dx, centerY - ry + dy + offsetY),
        size = Size(rx * 2f, ry * 2f),
      )
      startAngle += sweep
    }
  }

  // Top surface slices
  var startAngle = -90f
  entries.forEachIndexed { idx, entry ->
    val sweep = 360f * (entry.primaryValue / total)
    val baseCol = palette[idx % palette.size]
    val pull = if (idx == selectedIndex) 8.dp.toPx() else 0f
    val midRad = Math.toRadians((startAngle + sweep / 2f).toDouble())
    val dx = (cos(midRad) * pull).toFloat()
    val dy = (sin(midRad) * pull * 0.54f).toFloat()

    val rect = Rect(centerX - rx + dx, centerY - ry + dy, centerX + rx + dx, centerY + ry + dy)
    drawArc(
      color = if (idx == selectedIndex) lerp(baseCol, Color.White, 0.14f) else baseCol,
      startAngle = startAngle,
      sweepAngle = sweep,
      useCenter = true,
      topLeft = rect.topLeft,
      size = rect.size,
    )
    drawArc(
      color = Color.White.copy(alpha = 0.55f),
      startAngle = startAngle,
      sweepAngle = sweep,
      useCenter = true,
      topLeft = rect.topLeft,
      size = rect.size,
      style = Stroke(width = if (idx == selectedIndex) 2.2f else 1f),
    )
    startAngle += sweep
  }
}

private fun hitTestTiltedPie(
  tap: Offset,
  width: Float,
  height: Float,
  entries: List<Chart3DEntry>,
): Int {
  val total = entries.sumOf { it.primaryValue.toDouble() }.toFloat()
  if (total <= 0f) return -1
  val centerX = width / 2f
  val centerY = height * 0.45f
  val nx = tap.x - centerX
  val ny = (tap.y - centerY) / 0.54f
  if (hypot(nx, ny) > min(width * 0.42f, 150f)) return -1

  var angle = Math.toDegrees(atan2(ny.toDouble(), nx.toDouble())).toFloat()
  angle = (angle + 90f + 360f) % 360f
  var acc = 0f
  entries.forEachIndexed { idx, entry ->
    val sweep = 360f * (entry.primaryValue / total)
    if (angle in acc..(acc + sweep)) return idx
    acc += sweep
  }
  return entries.lastIndex
}
