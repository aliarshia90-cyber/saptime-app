package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SupervisorAccount
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SupervisorAccount
import androidx.compose.material.icons.sharp.Analytics
import androidx.compose.material.icons.sharp.CalendarMonth
import androidx.compose.material.icons.sharp.Home
import androidx.compose.material.icons.sharp.Newspaper
import androidx.compose.material.icons.sharp.Payments
import androidx.compose.material.icons.sharp.Schedule
import androidx.compose.material.icons.sharp.Settings
import androidx.compose.material.icons.sharp.SupervisorAccount
import androidx.compose.material.icons.twotone.Analytics
import androidx.compose.material.icons.twotone.CalendarMonth
import androidx.compose.material.icons.twotone.Home
import androidx.compose.material.icons.twotone.Newspaper
import androidx.compose.material.icons.twotone.Payments
import androidx.compose.material.icons.twotone.Schedule
import androidx.compose.material.icons.twotone.Settings
import androidx.compose.material.icons.twotone.SupervisorAccount
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.core.designsystem.ThemeIconStyle

enum class SabttimeDestination(
  val route: String,
  val labelFa: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val sharpIcon: ImageVector,
  val twoToneIcon: ImageVector,
  val isCompletedModule: Boolean,
) {
  HOME(
    route = "home",
    labelFa = "خانه",
    selectedIcon = Icons.Rounded.Home,
    unselectedIcon = Icons.Outlined.Home,
    sharpIcon = Icons.Sharp.Home,
    twoToneIcon = Icons.TwoTone.Home,
    isCompletedModule = true,
  ),
  WORKLOG(
    route = "worklog",
    labelFa = "کارکرد",
    selectedIcon = Icons.Rounded.Schedule,
    unselectedIcon = Icons.Outlined.Schedule,
    sharpIcon = Icons.Sharp.Schedule,
    twoToneIcon = Icons.TwoTone.Schedule,
    isCompletedModule = true,
  ),
  SALARY(
    route = "salary",
    labelFa = "حقوق",
    selectedIcon = Icons.Rounded.Payments,
    unselectedIcon = Icons.Outlined.Payments,
    sharpIcon = Icons.Sharp.Payments,
    twoToneIcon = Icons.TwoTone.Payments,
    isCompletedModule = true,
  ),
  CALENDAR(
    route = "calendar",
    labelFa = "تقویم",
    selectedIcon = Icons.Rounded.CalendarMonth,
    unselectedIcon = Icons.Outlined.CalendarMonth,
    sharpIcon = Icons.Sharp.CalendarMonth,
    twoToneIcon = Icons.TwoTone.CalendarMonth,
    isCompletedModule = true,
  ),
  REPORTS(
    route = "reports",
    labelFa = "گزارش‌ها",
    selectedIcon = Icons.Rounded.Analytics,
    unselectedIcon = Icons.Outlined.Analytics,
    sharpIcon = Icons.Sharp.Analytics,
    twoToneIcon = Icons.TwoTone.Analytics,
    isCompletedModule = true,
  ),
  SUPERVISOR(
    route = "supervisor",
    labelFa = "سرپرست",
    selectedIcon = Icons.Rounded.SupervisorAccount,
    unselectedIcon = Icons.Outlined.SupervisorAccount,
    sharpIcon = Icons.Sharp.SupervisorAccount,
    twoToneIcon = Icons.TwoTone.SupervisorAccount,
    isCompletedModule = true,
  ),
  NEWS(
    route = "news",
    labelFa = "اخبار کار",
    selectedIcon = Icons.Rounded.Newspaper,
    unselectedIcon = Icons.Outlined.Newspaper,
    sharpIcon = Icons.Sharp.Newspaper,
    twoToneIcon = Icons.TwoTone.Newspaper,
    isCompletedModule = true,
  ),
  SETTINGS(
    route = "settings",
    labelFa = "تنظیمات",
    selectedIcon = Icons.Rounded.Settings,
    unselectedIcon = Icons.Outlined.Settings,
    sharpIcon = Icons.Sharp.Settings,
    twoToneIcon = Icons.TwoTone.Settings,
    isCompletedModule = true,
  );

  fun iconFor(selected: Boolean, iconStyle: ThemeIconStyle): ImageVector =
    when (iconStyle) {
      ThemeIconStyle.LEDGER_OUTLINED_SQUARE,
      ThemeIconStyle.HEADER_TAG_SHARP -> unselectedIcon
      ThemeIconStyle.SIDE_BAR_PILL,
      ThemeIconStyle.INDUSTRIAL_SHARP_GRID -> if (selected) sharpIcon else unselectedIcon
      ThemeIconStyle.NEON_RING_CIRCLE,
      ThemeIconStyle.PASTEL_BUBBLE_FILLED -> if (selected) twoToneIcon else unselectedIcon
      else -> if (selected) selectedIcon else unselectedIcon
    }

  companion object {
    fun fromRoute(route: String?): SabttimeDestination =
      entries.firstOrNull { it.route == route } ?: HOME
  }
}
