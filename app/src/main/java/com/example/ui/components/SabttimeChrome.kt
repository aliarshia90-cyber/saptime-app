package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.calendar.PersianDigits
import com.example.core.designsystem.LocalSabttimeTheme
import com.example.core.designsystem.ThemeChromeStyle
import com.example.core.edition.AppEdition
import com.example.core.edition.EditionConfig
import com.example.ui.navigation.SabttimeDestination

@Composable
fun SabttimeTopBar(
  currentDestination: SabttimeDestination,
  edition: AppEdition,
  isProUnlocked: Boolean,
  isMusicMuted: Boolean,
  onToggleMusicMute: () -> Unit,
  isNightMode: Boolean,
  onToggleDayNight: () -> Unit,
  onRequestExit: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val theme = LocalSabttimeTheme.current
  val isFloating =
    theme.chromeStyle == ThemeChromeStyle.FLOATING_CAPSULE ||
      theme.chromeStyle == ThemeChromeStyle.GLASS_AURORA
  val isBrutalist = theme.chromeStyle == ThemeChromeStyle.BLUEPRINT_TERMINAL
  val isRoyal = theme.chromeStyle == ThemeChromeStyle.ROYAL_DOUBLE_FRAME
  val isHeaderBand = theme.chromeStyle == ThemeChromeStyle.HEADER_BAND_SYSTEM

  val containerColor =
    when {
      isHeaderBand -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
      isFloating -> MaterialTheme.colorScheme.surface.copy(alpha = 0.86f)
      else -> MaterialTheme.colorScheme.surface
    }

  val shape =
    when {
      isFloating -> RoundedCornerShape(22.dp)
      isBrutalist -> RoundedCornerShape(4.dp)
      else -> RoundedCornerShape(0.dp)
    }

  val border =
    when {
      isBrutalist -> BorderStroke(1.8.dp, MaterialTheme.colorScheme.outline)
      isRoyal -> BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
      isFloating -> BorderStroke(0.9.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
      else -> null
    }

          val editionShortLabel =
            if (edition == AppEdition.OWNER_UNLOCKED) {
              "شخصی"
            } else if (isProUnlocked) {
              "PRO"
            } else {
              edition.badgeLabel
            }

          Box(
            modifier =
              modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = if (isFloating || isBrutalist) 10.dp else 0.dp, vertical = if (isFloating) 6.dp else 0.dp)
          ) {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              color = containerColor,
              shape = shape,
              border = border,
              tonalElevation = if (isBrutalist) 0.dp else 2.dp,
              shadowElevation = if (isFloating) 6.dp else 1.dp,
            ) {
              Column {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                      Image(
                        painter = painterResource(id = R.drawable.ic_sabttime_foreground),
                        contentDescription = "لوگوی ${EditionConfig.appDisplayName}",
                        contentScale = ContentScale.Crop,
                        modifier =
                          Modifier.size(34.dp)
                            .clip(resolveThemeIconShape(theme.iconStyle)),
                      )
                      if (edition == AppEdition.OWNER_UNLOCKED) {
                        Surface(
                          shape = RoundedCornerShape(50),
                          color = Color(0xFFE2B95B),
                          border = BorderStroke(1.dp, Color(0xFF0F2B2F)),
                          modifier = Modifier.size(14.dp),
                        ) {
                          Box(contentAlignment = Alignment.Center) {
                            Icon(
                              imageVector = Icons.Rounded.WorkspacePremium,
                              contentDescription = "نشان نسخه شخصی مالک",
                              tint = Color(0xFF0F2B2F),
                              modifier = Modifier.size(9.dp),
                            )
                          }
                        }
                      }
                    }
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                      Text(
                        text = EditionConfig.appDisplayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                      )
                      Text(
                        text = "${currentDestination.labelFa} • ${theme.nameFa}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            // Corner micro version + small creator name جابروجدانی directly below
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
              shape = RoundedCornerShape(if (isBrutalist) 4.dp else 10.dp),
              border =
                BorderStroke(
                  0.8.dp,
                  MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                ),
            ) {
              Column(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.End,
              ) {
                Text(
                  text =
                    "ن${PersianDigits.convert(EditionConfig.versionName)} • $editionShortLabel",
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  softWrap = false,
                )
                Text(
                  text = EditionConfig.CREATOR_NAME,
                  style =
                    MaterialTheme.typography.labelSmall.copy(
                      fontSize = 9.5.sp,
                      fontWeight = FontWeight.SemiBold,
                    ),
                  color = MaterialTheme.colorScheme.primary,
                  maxLines = 1,
                  softWrap = false,
                )
              }
            }

            IconButton(
              onClick = onToggleDayNight,
              modifier = Modifier.testTag("top_day_night_toggle_button"),
              colors =
                IconButtonDefaults.iconButtonColors(
                  containerColor =
                    if (isNightMode) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant,
                  contentColor =
                    if (isNightMode) MaterialTheme.colorScheme.onSecondaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            ) {
              Icon(
                imageVector = if (isNightMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                contentDescription = if (isNightMode) "تغییر به حالت روز" else "تغییر به حالت شب",
                modifier = Modifier.size(19.dp),
              )
            }

            IconButton(
              onClick = onToggleMusicMute,
              modifier = Modifier.testTag("top_music_toggle_button"),
              colors =
                IconButtonDefaults.iconButtonColors(
                  containerColor =
                    if (isMusicMuted) MaterialTheme.colorScheme.surfaceVariant
                    else MaterialTheme.colorScheme.primaryContainer,
                  contentColor =
                    if (isMusicMuted) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            ) {
              Icon(
                imageVector =
                  if (isMusicMuted) Icons.AutoMirrored.Rounded.VolumeOff
                  else Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription =
                  if (isMusicMuted) stringResource(R.string.music_unmute)
                  else stringResource(R.string.music_mute),
                modifier = Modifier.size(19.dp),
              )
            }

            IconButton(
              onClick = onRequestExit,
              modifier = Modifier.testTag("top_exit_button"),
              colors =
                IconButtonDefaults.iconButtonColors(
                  containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.78f),
                  contentColor = MaterialTheme.colorScheme.onErrorContainer,
                ),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                contentDescription = "خروج از برنامه",
                modifier = Modifier.size(19.dp),
              )
            }
          }
        }
        if (theme.chromeStyle == ThemeChromeStyle.PAPER_LEDGER) {
          HorizontalDivider(thickness = 1.2.dp, color = MaterialTheme.colorScheme.outline)
        }
      }
    }
  }
}

@Composable
fun SabttimeBottomBar(
  currentDestination: SabttimeDestination,
  isProUnlocked: Boolean,
  onNavigate: (SabttimeDestination) -> Unit,
  modifier: Modifier = Modifier,
) {
  val theme = LocalSabttimeTheme.current
  val isGlass =
    theme.family == com.example.core.designsystem.ThemeFamily.GLASS ||
      theme.chromeStyle == ThemeChromeStyle.FLOATING_CAPSULE ||
      theme.chromeStyle == ThemeChromeStyle.GLASS_AURORA
  val isBrutalist = theme.chromeStyle == ThemeChromeStyle.BLUEPRINT_TERMINAL
  val listState = rememberLazyListState()
  val activeIndex = SabttimeDestination.entries.indexOf(currentDestination).coerceAtLeast(0)

  LaunchedEffect(activeIndex) {
    listState.animateScrollToItem(activeIndex)
  }

  val barShape =
    when {
      isGlass -> RoundedCornerShape(26.dp)
      isBrutalist -> RoundedCornerShape(4.dp)
      else -> RoundedCornerShape(0.dp)
    }

  val outerMod =
    if (isGlass) {
      modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 8.dp, vertical = 6.dp)
    } else {
      modifier.fillMaxWidth()
    }

  Box(modifier = outerMod) {
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = barShape,
      color =
        if (isGlass) MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
        else MaterialTheme.colorScheme.surface,
      border =
        when {
          isBrutalist -> BorderStroke(1.8.dp, MaterialTheme.colorScheme.outline)
          isGlass -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f))
          else -> BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        },
      tonalElevation = if (isBrutalist) 0.dp else 4.dp,
      shadowElevation = if (isGlass) 8.dp else 2.dp,
    ) {
      val innerPaddingMod =
        if (isGlass) Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp)
        else Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars).padding(horizontal = 6.dp, vertical = 6.dp)

      LazyRow(
        state = listState,
        modifier = innerPaddingMod,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        itemsIndexed(SabttimeDestination.entries) { _, destination ->
          val selected = currentDestination == destination
          val showProLock = destination == SabttimeDestination.SUPERVISOR && !isProUnlocked
          Surface(
            modifier =
              Modifier
                .widthIn(min = 66.dp)
                .clip(RoundedCornerShape(if (isBrutalist) 4.dp else 18.dp))
                .clickable { onNavigate(destination) }
                .testTag("nav_${destination.route}"),
            shape = RoundedCornerShape(if (isBrutalist) 4.dp else 18.dp),
            color =
              if (selected) MaterialTheme.colorScheme.primaryContainer
              else Color.Transparent,
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Box(contentAlignment = Alignment.TopStart) {
                Icon(
                  imageVector = destination.iconFor(selected, theme.iconStyle),
                  contentDescription = destination.labelFa,
                  tint =
                    if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(21.dp),
                )
                if (showProLock) {
                  Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "نیازمند نسخه PRO",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(10.dp),
                  )
                }
              }
              Text(
                text = destination.labelFa,
                style =
                  MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  ),
                color =
                  if (selected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun SabttimeNavigationRail(
  currentDestination: SabttimeDestination,
  onNavigate: (SabttimeDestination) -> Unit,
  modifier: Modifier = Modifier,
) {
  val theme = LocalSabttimeTheme.current
  NavigationRail(
    modifier = modifier.background(MaterialTheme.colorScheme.surface),
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier.verticalScroll(rememberScrollState()),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Spacer(modifier = Modifier.size(8.dp))
      SabttimeDestination.entries.forEach { destination ->
        val selected = currentDestination == destination
        NavigationRailItem(
          selected = selected,
          onClick = { onNavigate(destination) },
          modifier = Modifier.testTag("rail_${destination.route}").padding(vertical = 2.dp),
          icon = {
            Icon(
              imageVector = destination.iconFor(selected, theme.iconStyle),
              contentDescription = destination.labelFa,
            )
          },
          label = {
            Text(
              text = destination.labelFa,
              style = MaterialTheme.typography.labelSmall,
              maxLines = 1,
              softWrap = false,
            )
          },
        )
      }
    }
  }
}
