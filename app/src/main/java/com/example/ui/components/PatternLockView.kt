package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.example.core.calendar.PersianDigits
import com.example.core.designsystem.LocalSabttimeTheme
import com.example.core.preferences.UserPreferencesRepository
import com.example.core.security.BiometricHelper
import kotlin.math.hypot

@Composable
fun PatternLockGrid(
  onPatternCompleted: (List<Int>) -> Unit,
  isError: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val selectedNodes = remember { mutableStateListOf<Int>() }
  var currentDragPoint by remember { mutableStateOf<Offset?>(null) }

  val activeColor =
    if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
  val idleDotColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
  val dotBgColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)

  Canvas(
    modifier =
      modifier
        .size(252.dp)
        .testTag("pattern_lock_canvas")
        .pointerInput(Unit) {
          detectDragGestures(
            onDragStart = { startOffset ->
              selectedNodes.clear()
              currentDragPoint = startOffset
              findHitNode(startOffset, size.width.toFloat(), size.height.toFloat())?.let { idx ->
                selectedNodes.add(idx)
              }
            },
            onDrag = { change, _ ->
              change.consume()
              val pt = change.position
              currentDragPoint = pt
              findHitNode(pt, size.width.toFloat(), size.height.toFloat())?.let { idx ->
                if (idx !in selectedNodes) {
                  selectedNodes.add(idx)
                }
              }
            },
            onDragEnd = {
              currentDragPoint = null
              if (selectedNodes.isNotEmpty()) {
                onPatternCompleted(selectedNodes.toList())
              }
              selectedNodes.clear()
            },
            onDragCancel = {
              currentDragPoint = null
              selectedNodes.clear()
            },
          )
        }
  ) {
    val centers = nodeCenters(size.width, size.height)

    // Draw connecting lines
    if (selectedNodes.isNotEmpty()) {
      for (i in 0 until selectedNodes.lastIndex) {
        val a = centers[selectedNodes[i]]
        val b = centers[selectedNodes[i + 1]]
        drawLine(
          color = activeColor.copy(alpha = 0.85f),
          start = a,
          end = b,
          strokeWidth = 6.dp.toPx(),
          cap = StrokeCap.Round,
        )
      }
      currentDragPoint?.let { drag ->
        drawLine(
          color = activeColor.copy(alpha = 0.45f),
          start = centers[selectedNodes.last()],
          end = drag,
          strokeWidth = 4.dp.toPx(),
          cap = StrokeCap.Round,
        )
      }
    }

    // Draw 9 dots
    centers.forEachIndexed { index, center ->
      val isSelected = index in selectedNodes
      if (isSelected) {
        drawCircle(
          color = if (isError) activeColor.copy(alpha = 0.22f) else dotBgColor,
          radius = 22.dp.toPx(),
          center = center,
        )
      }
      drawCircle(
        color = if (isSelected) activeColor else idleDotColor,
        radius = if (isSelected) 10.dp.toPx() else 7.dp.toPx(),
        center = center,
      )
    }
  }
}

@Composable
fun PatternLockGateScreen(
  storedHash: String,
  biometricEnabled: Boolean = false,
  onUnlocked: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val theme = LocalSabttimeTheme.current
  val context = LocalContext.current
  val activity = context as? FragmentActivity
  val canUseBiometric = remember(context, biometricEnabled) {
    biometricEnabled && activity != null && BiometricHelper.isAvailable(context)
  }
  var isError by remember { mutableStateOf(false) }
  var statusText by remember { mutableStateOf("برای ورود به ثبتایم الگوی خود را رسم کنید") }

  val triggerBiometric: () -> Unit = {
    if (activity != null && canUseBiometric) {
      BiometricHelper.promptAuthenticate(
        activity = activity,
        onSuccess = {
          isError = false
          onUnlocked()
        },
        onError = { msg ->
          isError = true
          statusText = msg
        },
      )
    }
  }

  LaunchedEffect(canUseBiometric) {
    if (canUseBiometric) {
      triggerBiometric()
    }
  }

  SabttimeThemedBackdrop(theme = theme, modifier = modifier.fillMaxSize()) {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .widthIn(max = 460.dp)
          .align(Alignment.Center)
          .padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.size(64.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = "قفل الگویی",
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(30.dp),
          )
        }
      }
      Spacer(modifier = Modifier.height(14.dp))
      Text(
        text = "قفل امنیتی ثبتایم",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = statusText,
        style = MaterialTheme.typography.bodyMedium,
        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(24.dp))
      if (storedHash.isNotBlank()) {
        PatternLockGrid(
          isError = isError,
          onPatternCompleted = { nodes ->
            if (nodes.size < 4) {
              isError = true
              statusText = "الگو باید حداقل شامل ${PersianDigits.formatInt(4)} نقطه باشد"
            } else if (UserPreferencesRepository.verifyPattern(nodes, storedHash)) {
              isError = false
              onUnlocked()
            } else {
              isError = true
              statusText = "الگو نادرست است؛ لطفاً دوباره تلاش کنید"
            }
          },
        )
      }
      if (canUseBiometric) {
        Spacer(modifier = Modifier.height(18.dp))
        OutlinedButton(
          onClick = triggerBiometric,
          modifier = Modifier.height(48.dp).testTag("biometric_unlock_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Fingerprint,
            contentDescription = "ورود بیومتریک",
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.size(8.dp))
          Text("ورود با اثر انگشت / چهره")
        }
      }
    }
  }
}

private fun nodeCenters(width: Float, height: Float): List<Offset> {
  val padX = width * 0.18f
  val padY = height * 0.18f
  val stepX = (width - padX * 2) / 2f
  val stepY = (height - padY * 2) / 2f
  val list = ArrayList<Offset>(9)
  for (row in 0..2) {
    for (col in 0..2) {
      list.add(Offset(padX + col * stepX, padY + row * stepY))
    }
  }
  return list
}

private fun findHitNode(point: Offset, width: Float, height: Float): Int? {
  val centers = nodeCenters(width, height)
  val hitRadius = minOf(width, height) * 0.135f
  centers.forEachIndexed { index, center ->
    if (hypot(point.x - center.x, point.y - center.y) <= hitRadius) {
      return index
    }
  }
  return null
}
