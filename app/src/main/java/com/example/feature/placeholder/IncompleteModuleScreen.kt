package com.example.feature.placeholder

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.calendar.JalaliDate
import com.example.core.designsystem.LocalSabttimeTheme
import com.example.ui.navigation.SabttimeDestination

@Composable
fun IncompleteModuleScreen(
  destination: SabttimeDestination,
  todayJalali: JalaliDate,
  onBackToHome: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val theme = LocalSabttimeTheme.current
  val plannedScope =
    when (destination) {
      SabttimeDestination.WORKLOG ->
        "این بخش جایگاه ماژول ثبت ساعات ورود، خروج، اضافه‌کاری و شیفت‌هاست و هنوز پیاده‌سازی نشده است."
      SabttimeDestination.SALARY ->
        "این بخش جایگاه ماژول محاسبه حقوق، نرخ ساعتی، کسورات و مزایاست و هنوز پیاده‌سازی نشده است."
      SabttimeDestination.CALENDAR ->
        "این بخش جایگاه تقویم کامل شمسی ماهانه با نمایش تعطیلات و اتصال به رکوردهای کارکرد است و هنوز تکمیل نشده است."
      SabttimeDestination.REPORTS ->
        "این بخش جایگاه نمودارها و خروجی گزارش‌های ماهانه است و هنوز پیاده‌سازی نشده است."
      else -> "این ماژول هنوز تکمیل نشده است."
    }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .verticalScroll(rememberScrollState())
        .padding(20.dp),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
      shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Surface(
          modifier = Modifier.size(72.dp),
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primaryContainer,
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = destination.selectedIcon,
              contentDescription = destination.labelFa,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.size(34.dp),
            )
          }
        }

        Text(
          text = "ماژول ${destination.labelFa}",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          textAlign = TextAlign.Center,
        )

        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer,
          shape = RoundedCornerShape(50),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = "وضعیت: تکمیل‌نشده (جایگاه ماژول)",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
        }

        Text(
          text = plannedScope,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )

        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Construction,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = "تاریخ امروز سیستم: ${todayJalali.formattedLong}",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurface,
              textAlign = TextAlign.Center,
            )
            Text(
              text = "هیچ داده ساختگی یا دکمه بی‌عمل در این صفحه قرار داده نشده است.",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Button(
          onClick = onBackToHome,
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("placeholder_back_home"),
          shape = RoundedCornerShape((theme.cornerRadiusDp * 0.65f).dp),
        ) {
          Text(
            text = "بازگشت به خانه",
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }
    }
  }
}
