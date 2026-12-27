package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.CardVisualStyle
import com.example.core.designsystem.SabttimeThemeSpec
import com.example.core.designsystem.ThemeBackgroundStyle

@Composable
fun SabttimeThemedBackdrop(
  theme: SabttimeThemeSpec,
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  val bgColor = theme.colorScheme.background
  val primary = theme.colorScheme.primary
  val secondary = theme.colorScheme.secondary
  val outline = theme.colorScheme.outline

  Box(modifier = modifier.fillMaxSize().background(bgColor)) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      when (theme.backgroundStyle) {
        ThemeBackgroundStyle.SOFT_SILK -> {
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.08f), Color.Transparent),
                center = Offset(w * 0.9f, h * 0.08f),
                radius = w * 0.7f,
              ),
            radius = w * 0.7f,
            center = Offset(w * 0.9f, h * 0.08f),
          )
        }
        ThemeBackgroundStyle.RADIAL_GLOW -> {
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(w * 0.15f, h * 0.18f),
                radius = w * 0.75f,
              ),
            radius = w * 0.75f,
            center = Offset(w * 0.15f, h * 0.18f),
          )
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(secondary.copy(alpha = 0.14f), Color.Transparent),
                center = Offset(w * 0.88f, h * 0.78f),
                radius = w * 0.65f,
              ),
            radius = w * 0.65f,
            center = Offset(w * 0.88f, h * 0.78f),
          )
        }
        ThemeBackgroundStyle.WARM_PAPER_LINES -> {
          val step = 34.dp.toPx()
          var y = step
          while (y < h) {
            drawLine(
              color = outline.copy(alpha = 0.22f),
              start = Offset(0f, y),
              end = Offset(w, y),
              strokeWidth = 1f,
            )
            y += step
          }
          drawLine(
            color = primary.copy(alpha = 0.2f),
            start = Offset(w - 22.dp.toPx(), 0f),
            end = Offset(w - 22.dp.toPx(), h),
            strokeWidth = 1.5f,
          )
        }
        ThemeBackgroundStyle.ROYAL_ORNATE -> {
          drawCircle(
            color = secondary.copy(alpha = 0.08f),
            radius = w * 0.55f,
            center = Offset(w * 0.5f, h * 0.12f),
            style = Stroke(width = 1.6f),
          )
          drawCircle(
            color = primary.copy(alpha = 0.14f),
            radius = w * 0.36f,
            center = Offset(w * 0.5f, h * 0.12f),
            style = Stroke(width = 1.2f),
          )
        }
        ThemeBackgroundStyle.MARBLE_STRIPE -> {
          drawRect(
            brush =
              Brush.linearGradient(
                colors = listOf(primary.copy(alpha = 0.07f), Color.Transparent),
                start = Offset(w, 0f),
                end = Offset(0f, h * 0.5f),
              )
          )
        }
        ThemeBackgroundStyle.AURORA_MESH -> {
          drawRect(
            brush =
              Brush.verticalGradient(
                colors =
                  listOf(
                    primary.copy(alpha = 0.14f),
                    Color.Transparent,
                    secondary.copy(alpha = 0.09f),
                  )
              )
          )
        }
        ThemeBackgroundStyle.PASTEL_BUBBLES -> {
          drawCircle(
            color = primary.copy(alpha = 0.08f),
            radius = w * 0.32f,
            center = Offset(w * 0.1f, h * 0.22f),
          )
          drawCircle(
            color = secondary.copy(alpha = 0.08f),
            radius = w * 0.26f,
            center = Offset(w * 0.92f, h * 0.65f),
          )
        }
        ThemeBackgroundStyle.NOCTURNAL_GRADIENT -> {
          drawRect(
            brush =
              Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.16f), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.2f),
                radius = w * 0.9f,
              )
          )
        }
        ThemeBackgroundStyle.BLUEPRINT_GRID -> {
          val cell = 28.dp.toPx()
          var x = 0f
          while (x < w) {
            drawLine(
              color = outline.copy(alpha = 0.2f),
              start = Offset(x, 0f),
              end = Offset(x, h),
              strokeWidth = 0.8f,
            )
            x += cell
          }
          var y = 0f
          while (y < h) {
            drawLine(
              color = outline.copy(alpha = 0.2f),
              start = Offset(0f, y),
              end = Offset(w, y),
              strokeWidth = 0.8f,
            )
            y += cell
          }
        }
      }
    }
    content()
  }
}

@Composable
fun SabttimeThemedCard(
  theme: SabttimeThemeSpec,
  modifier: Modifier = Modifier,
  headerBandTitle: String? = null,
  onClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val shape = RoundedCornerShape(theme.cornerRadiusDp.dp)
  val isGlassFamily = theme.family == com.example.core.designsystem.ThemeFamily.GLASS
  val border =
    when {
      theme.cardVisualStyle == CardVisualStyle.BRUTALIST_BORDER ->
        BorderStroke(2.dp, MaterialTheme.colorScheme.outline)
      theme.cardVisualStyle == CardVisualStyle.DOUBLE_GOLD_BORDER ->
        BorderStroke(1.6.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.72f))
      theme.cardVisualStyle == CardVisualStyle.HAIRLINE_LEDGER ->
        BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline)
      isGlassFamily || theme.cardVisualStyle == CardVisualStyle.TRANSLUCENT_GLASS ->
        BorderStroke(
          width = 1.dp,
          brush =
            Brush.linearGradient(
              colors =
                listOf(
                  Color.White.copy(alpha = if (theme.isDark) 0.28f else 0.75f),
                  MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                )
            ),
        )
      else ->
        BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    }

  val containerColor =
    when {
      isGlassFamily ||
        theme.cardVisualStyle == CardVisualStyle.TRANSLUCENT_GLASS ||
        theme.cardVisualStyle == CardVisualStyle.OVERLAP_LAYERED ->
        MaterialTheme.colorScheme.surface.copy(alpha = if (theme.isDark) 0.72f else 0.78f)
      theme.cardVisualStyle == CardVisualStyle.PILL_SOFT_DUOTONE ->
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f)
      else -> MaterialTheme.colorScheme.surface
    }

  val cardContent: @Composable ColumnScope.() -> Unit = {
    if (headerBandTitle != null && theme.cardVisualStyle == CardVisualStyle.TOP_COLOR_BAND) {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(horizontal = 16.dp, vertical = 7.dp)
      ) {
        Text(
          text = headerBandTitle,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
      }
    }

    val innerModifier =
      if (theme.cardVisualStyle == CardVisualStyle.DOUBLE_GOLD_BORDER) {
        Modifier.fillMaxWidth()
          .padding(3.dp)
          .border(
            0.7.dp,
            MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f),
            RoundedCornerShape((theme.cornerRadiusDp - 3).coerceAtLeast(2).dp),
          )
      } else {
        Modifier.fillMaxWidth()
      }

    Row(modifier = innerModifier.height(IntrinsicSize.Min)) {
      if (theme.cardVisualStyle == CardVisualStyle.SIDE_STRIPE_ACCENT) {
        Box(
          modifier =
            Modifier.width(6.dp)
              .fillMaxHeight()
              .background(MaterialTheme.colorScheme.primary)
        )
      }
      Column(
        modifier = Modifier.fillMaxWidth().padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
      )
    }
  }

  if (onClick != null) {
    Card(
      onClick = onClick,
      modifier = modifier.fillMaxWidth(),
      shape = shape,
      border = border,
      elevation = CardDefaults.cardElevation(defaultElevation = theme.cardElevationDp.dp),
      colors = CardDefaults.cardColors(containerColor = containerColor),
      content = cardContent,
    )
  } else {
    Card(
      modifier = modifier.fillMaxWidth(),
      shape = shape,
      border = border,
      elevation = CardDefaults.cardElevation(defaultElevation = theme.cardElevationDp.dp),
      colors = CardDefaults.cardColors(containerColor = containerColor),
      content = cardContent,
    )
  }
}

fun resolveThemeIconShape(iconStyle: com.example.core.designsystem.ThemeIconStyle): androidx.compose.ui.graphics.Shape =
  when (iconStyle) {
    com.example.core.designsystem.ThemeIconStyle.SOFT_SQUIRCLE_FILLED -> RoundedCornerShape(12.dp)
    com.example.core.designsystem.ThemeIconStyle.NEON_RING_CIRCLE -> androidx.compose.foundation.shape.CircleShape
    com.example.core.designsystem.ThemeIconStyle.LEDGER_OUTLINED_SQUARE -> RoundedCornerShape(6.dp)
    com.example.core.designsystem.ThemeIconStyle.ROYAL_DIAMOND_DOUBLE ->
      RoundedCornerShape(topStart = 14.dp, topEnd = 4.dp, bottomEnd = 14.dp, bottomStart = 4.dp)
    com.example.core.designsystem.ThemeIconStyle.SIDE_BAR_PILL -> RoundedCornerShape(8.dp)
    com.example.core.designsystem.ThemeIconStyle.AURORA_FLOATING_CAPSULE -> RoundedCornerShape(18.dp)
    com.example.core.designsystem.ThemeIconStyle.PASTEL_BUBBLE_FILLED -> androidx.compose.foundation.shape.CircleShape
    com.example.core.designsystem.ThemeIconStyle.HEADER_TAG_SHARP ->
      RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomEnd = 2.dp, bottomStart = 2.dp)
    com.example.core.designsystem.ThemeIconStyle.INDUSTRIAL_SHARP_GRID -> RoundedCornerShape(2.dp)
  }

@Composable
fun SabttimeThemedIconBadge(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  contentDescription: String?,
  theme: SabttimeThemeSpec,
  modifier: Modifier = Modifier,
  tint: Color = MaterialTheme.colorScheme.primary,
  badgeSize: androidx.compose.ui.unit.Dp = 38.dp,
  iconSize: androidx.compose.ui.unit.Dp = 20.dp,
) {
  val shape = resolveThemeIconShape(theme.iconStyle)
  val bg =
    when (theme.iconStyle) {
      com.example.core.designsystem.ThemeIconStyle.LEDGER_OUTLINED_SQUARE ->
        MaterialTheme.colorScheme.surface
      com.example.core.designsystem.ThemeIconStyle.NEON_RING_CIRCLE,
      com.example.core.designsystem.ThemeIconStyle.AURORA_FLOATING_CAPSULE ->
        tint.copy(alpha = 0.16f)
      com.example.core.designsystem.ThemeIconStyle.INDUSTRIAL_SHARP_GRID ->
        MaterialTheme.colorScheme.surfaceVariant
      com.example.core.designsystem.ThemeIconStyle.PASTEL_BUBBLE_FILLED ->
        tint.copy(alpha = 0.22f)
      else -> tint.copy(alpha = 0.14f)
    }
  val border =
    when (theme.iconStyle) {
      com.example.core.designsystem.ThemeIconStyle.NEON_RING_CIRCLE ->
        BorderStroke(1.5.dp, tint.copy(alpha = 0.72f))
      com.example.core.designsystem.ThemeIconStyle.LEDGER_OUTLINED_SQUARE ->
        BorderStroke(1.1.dp, tint.copy(alpha = 0.55f))
      com.example.core.designsystem.ThemeIconStyle.ROYAL_DIAMOND_DOUBLE ->
        BorderStroke(1.4.dp, tint.copy(alpha = 0.85f))
      com.example.core.designsystem.ThemeIconStyle.AURORA_FLOATING_CAPSULE ->
        BorderStroke(0.9.dp, tint.copy(alpha = 0.45f))
      com.example.core.designsystem.ThemeIconStyle.INDUSTRIAL_SHARP_GRID ->
        BorderStroke(1.8.dp, MaterialTheme.colorScheme.outline)
      com.example.core.designsystem.ThemeIconStyle.HEADER_TAG_SHARP ->
        BorderStroke(1.dp, tint.copy(alpha = 0.4f))
      else -> null
    }

  androidx.compose.material3.Surface(
    shape = shape,
    color = bg,
    border = border,
    modifier = modifier.width(badgeSize).height(badgeSize),
  ) {
    Box(contentAlignment = androidx.compose.ui.Alignment.Center) {
      if (theme.iconStyle == com.example.core.designsystem.ThemeIconStyle.SIDE_BAR_PILL) {
        Box(
          modifier =
            Modifier.align(androidx.compose.ui.Alignment.CenterStart)
              .width(3.5.dp)
              .fillMaxHeight()
              .background(tint)
        )
      }
      if (theme.iconStyle == com.example.core.designsystem.ThemeIconStyle.HEADER_TAG_SHARP) {
        Box(
          modifier =
            Modifier.align(androidx.compose.ui.Alignment.TopCenter)
              .fillMaxWidth()
              .height(3.dp)
              .background(tint)
        )
      }
      if (theme.iconStyle == com.example.core.designsystem.ThemeIconStyle.ROYAL_DIAMOND_DOUBLE) {
        Box(
          modifier =
            Modifier.fillMaxSize()
              .padding(3.dp)
              .border(0.6.dp, tint.copy(alpha = 0.45f), shape)
        )
      }
      androidx.compose.material3.Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = tint,
        modifier = Modifier.width(iconSize).height(iconSize),
      )
    }
  }
}

