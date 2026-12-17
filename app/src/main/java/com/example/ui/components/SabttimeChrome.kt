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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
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
import com.example.core.edition.AppEdition
import com.example.core.edition.EditionConfig
import com.example.ui.navigation.SabttimeDestination

@Composable
fun SabttimeTopBar(
  currentDestination: SabttimeDestination,
  edition: AppEdition,
  isMusicMuted: Boolean,
  onToggleMusicMute: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp,
    shadowElevation = 1.dp,
  ) {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .windowInsetsPadding(WindowInsets.statusBars)
          .padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      // App brand + current section
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Image(
          painter = painterResource(id = R.drawable.ic_sabttime_foreground),
          contentDescription = "لوگوی ثبتایم",
          contentScale = ContentScale.Crop,
          modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)),
        )
        Column {
          Text(
            text = "ثبتایم",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = currentDestination.labelFa,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }

      // Corner micro version + small creator name underneath + music mute toggle
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
          shape = RoundedCornerShape(10.dp),
          border =
            BorderStroke(
              0.8.dp,
              MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
            ),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.End,
          ) {
            Text(
              text =
                "نسخه ${PersianDigits.convert(EditionConfig.versionName)} • ${edition.badgeLabel}",
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              softWrap = false,
            )
            Text(
              text = EditionConfig.CREATOR_NAME,
              style =
                MaterialTheme.typography.labelSmall.copy(
                  fontSize = 10.sp,
                  fontWeight = FontWeight.SemiBold,
                ),
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              softWrap = false,
            )
          }
        }

        IconButton(
          onClick = onToggleMusicMute,
          modifier = Modifier.testTag("top_music_toggle_button"),
          colors =
            IconButtonDefaults.iconButtonColors(
              containerColor =
                if (isMusicMuted) {
                  MaterialTheme.colorScheme.surfaceVariant
                } else {
                  MaterialTheme.colorScheme.primaryContainer
                },
              contentColor =
                if (isMusicMuted) {
                  MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                  MaterialTheme.colorScheme.onPrimaryContainer
                },
            ),
        ) {
          Icon(
            imageVector =
              if (isMusicMuted) {
                Icons.AutoMirrored.Rounded.VolumeOff
              } else {
                Icons.AutoMirrored.Rounded.VolumeUp
              },
            contentDescription =
              if (isMusicMuted) {
                stringResource(R.string.music_unmute)
              } else {
                stringResource(R.string.music_mute)
              },
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}

@Composable
fun SabttimeBottomBar(
  currentDestination: SabttimeDestination,
  onNavigate: (SabttimeDestination) -> Unit,
  modifier: Modifier = Modifier,
) {
  NavigationBar(
    modifier = modifier,
    containerColor = MaterialTheme.colorScheme.surface,
    tonalElevation = 4.dp,
    windowInsets = WindowInsets.navigationBars,
  ) {
    SabttimeDestination.entries.forEach { destination ->
      val selected = currentDestination == destination
      NavigationBarItem(
        selected = selected,
        onClick = { onNavigate(destination) },
        modifier = Modifier.testTag("nav_${destination.route}"),
        icon = {
          Box(contentAlignment = Alignment.TopEnd) {
            Icon(
              imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
              contentDescription = destination.labelFa,
              modifier = Modifier.size(21.dp),
            )
          }
        },
        label = {
          Text(
            text = destination.labelFa,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
          )
        },
        alwaysShowLabel = true,
        colors =
          NavigationBarItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedTextColor = MaterialTheme.colorScheme.primary,
            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
          ),
      )
    }
  }
}

@Composable
fun SabttimeNavigationRail(
  currentDestination: SabttimeDestination,
  onNavigate: (SabttimeDestination) -> Unit,
  modifier: Modifier = Modifier,
) {
  NavigationRail(
    modifier = modifier.background(MaterialTheme.colorScheme.surface),
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Spacer(modifier = Modifier.size(12.dp))
    SabttimeDestination.entries.forEach { destination ->
      val selected = currentDestination == destination
      NavigationRailItem(
        selected = selected,
        onClick = { onNavigate(destination) },
        modifier = Modifier.testTag("rail_${destination.route}").padding(vertical = 2.dp),
        icon = {
          Icon(
            imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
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
