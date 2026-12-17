package com.example.feature.intro

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.calendar.JalaliDate
import com.example.core.calendar.PersianDigits
import com.example.core.edition.AppEdition
import com.example.core.edition.EditionConfig
import kotlinx.coroutines.delay

@Composable
fun IntroScreen(
  todayJalali: JalaliDate,
  edition: AppEdition,
  onEnterApp: () -> Unit,
) {
  val logoScale = remember { Animatable(0.72f) }
  var showTitle by remember { mutableStateOf(false) }
  var showCreator by remember { mutableStateOf(false) }
  var showAction by remember { mutableStateOf(false) }

  val infiniteTransition = rememberInfiniteTransition(label = "intro_pulse")
  val haloScale by
    infiniteTransition.animateFloat(
      initialValue = 0.96f,
      targetValue = 1.06f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "halo_scale",
    )

  LaunchedEffect(Unit) {
    logoScale.animateTo(
      targetValue = 1f,
      animationSpec =
        spring(
          dampingRatio = Spring.DampingRatioMediumBouncy,
          stiffness = Spring.StiffnessLow,
        ),
    )
    showTitle = true
    delay(220)
    showCreator = true
    delay(220)
    showAction = true
    delay(2200)
    onEnterApp()
  }

  val bgDark = Color(0xFF0A1B1E)
  val bgMid = Color(0xFF0F2B2F)
  val goldAccent = Color(0xFFE2B95B)
  val tealGlow = Color(0xFF2DD4BF)

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(
          Brush.verticalGradient(colors = listOf(bgDark, bgMid, Color(0xFF081417)))
        )
        .safeDrawingPadding()
        .padding(horizontal = 24.dp, vertical = 20.dp),
    contentAlignment = Alignment.Center,
  ) {
    // Subtle decorative background artwork
    Image(
      painter = painterResource(id = R.drawable.img_intro_timekeeper),
      contentDescription = null,
      contentScale = ContentScale.Crop,
      modifier = Modifier.size(340.dp).scale(haloScale).alpha(0.24f).clip(CircleShape),
    )

    Column(
      modifier = Modifier.fillMaxSize().widthIn(max = 520.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Top version & edition chip
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          color = Color.White.copy(alpha = 0.08f),
          shape = RoundedCornerShape(50),
          border = androidx.compose.foundation.BorderStroke(1.dp, tealGlow.copy(alpha = 0.35f)),
        ) {
          Text(
            text = "نسخه ${PersianDigits.convert(EditionConfig.versionName)} • ${edition.badgeLabel}",
            style = MaterialTheme.typography.labelMedium,
            color = Color(0xFFCFFAF5),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }

        Text(
          text = todayJalali.formattedNumeric,
          style = MaterialTheme.typography.labelLarge,
          color = goldAccent,
        )
      }

      // Center emblem, title, and creator signature
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Box(
          modifier =
            Modifier.size(136.dp)
              .scale(logoScale.value)
              .clip(RoundedCornerShape(34.dp))
              .border(2.dp, goldAccent.copy(alpha = 0.65f), RoundedCornerShape(34.dp))
              .background(Color(0xFF0F2B2F)),
          contentAlignment = Alignment.Center,
        ) {
          Image(
            painter = painterResource(id = R.drawable.ic_sabttime_foreground),
            contentDescription = "آیکون اختصاصی ${EditionConfig.appDisplayName}",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
          if (edition == AppEdition.OWNER_UNLOCKED) {
            Surface(
              shape = CircleShape,
              color = goldAccent,
              border = androidx.compose.foundation.BorderStroke(1.5.dp, bgDark),
              modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp).size(30.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Rounded.WorkspacePremium,
                  contentDescription = "نشان نسخه شخصی مالک",
                  tint = bgDark,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }

        AnimatedVisibility(
          visible = showTitle,
          enter = fadeIn(tween(420)) + slideInVertically(tween(420)) { it / 3 },
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = EditionConfig.appDisplayName,
              style =
                MaterialTheme.typography.displayLarge.copy(
                  fontSize = 40.sp,
                  fontWeight = FontWeight.ExtraBold,
                ),
              color = Color.White,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "SABTTIME • مدیریت زمان، کارکرد و تقویم شمسی",
              style = MaterialTheme.typography.bodyMedium,
              color = Color(0xFFB3D9D6),
              textAlign = TextAlign.Center,
            )
          }
        }

        AnimatedVisibility(
          visible = showCreator,
          enter = fadeIn(tween(420)) + slideInVertically(tween(420)) { it / 3 },
        ) {
          Surface(
            color = goldAccent.copy(alpha = 0.14f),
            shape = RoundedCornerShape(16.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, goldAccent.copy(alpha = 0.45f)),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(
                text = "طراحی و ساخت: ${EditionConfig.CREATOR_NAME}",
                style = MaterialTheme.typography.titleSmall,
                color = goldAccent,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = todayJalali.formattedLong,
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFFD7ECEA),
              )
            }
          }
        }
      }

      // Bottom enter action
      AnimatedVisibility(visible = showAction, enter = fadeIn(tween(380))) {
        Button(
          onClick = onEnterApp,
          modifier =
            Modifier.fillMaxWidth()
              .height(54.dp)
              .testTag("intro_enter_button"),
          shape = RoundedCornerShape(18.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = goldAccent,
              contentColor = Color(0xFF1F1703),
            ),
        ) {
          Text(
            text = "ورود به ثبتایم",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.size(8.dp))
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
          )
        }
      }
    }
  }
}
