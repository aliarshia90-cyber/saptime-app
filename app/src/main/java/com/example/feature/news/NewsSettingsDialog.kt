package com.example.feature.news

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.calendar.PersianDigits
import com.example.core.news.NewsCategory
import com.example.core.news.NewsRepository
import com.example.data.local.entity.NewsSourceEntity

@Composable
fun NewsSourcesSettingsDialog(
  sources: List<NewsSourceEntity>,
  autoRefreshEnabled: Boolean,
  refreshIntervalMinutes: Int,
  onAddSource: (String, String, NewsCategory) -> Unit,
  onToggleSource: (NewsSourceEntity) -> Unit,
  onDeleteSource: (NewsSourceEntity) -> Unit,
  onRestoreBuiltInSources: () -> Unit = {},
  onImportRemoteManifest: (String) -> Unit = {},
  onClearCache: () -> Unit,
  onSaveAutoRefresh: (Boolean, Int) -> Unit,
  onDismiss: () -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var feedUrl by remember { mutableStateOf("") }
  var remoteConfigUrl by remember { mutableStateOf("") }
  var category by remember { mutableStateOf(NewsCategory.LABOR_LAW) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("مدیریت منابع RSS / Atom", fontWeight = FontWeight.Bold) },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "افزودن منبع جدید (فقط نشانی‌های واقعی https/http پشتیبانی می‌شوند):",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
        )
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("عنوان منبع") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("news_source_title_input"),
        )
        OutlinedTextField(
          value = feedUrl,
          onValueChange = { feedUrl = it },
          label = { Text("نشانی فید (https://.../rss)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("news_source_url_input"),
        )
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          NewsCategory.entries.filter { it != NewsCategory.ALL }.forEach { cat ->
            FilterChip(
              selected = category == cat,
              onClick = { category = cat },
              label = { Text(cat.titleFa) },
            )
          }
        }
        Button(
          onClick = {
            val isValidInput =
              title.trim().isNotBlank() && NewsRepository.validatePublicFeedUrl(feedUrl).isSuccess
            onAddSource(title, feedUrl, category)
            if (isValidInput) {
              title = ""
              feedUrl = ""
            }
          },
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("news_add_source_confirm"),
        ) {
          Text("افزودن و تست دریافت فید")
        }

        HorizontalDivider()
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("به‌روزرسانی خودکار", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Text(
              "بازه فعلی: هر ${PersianDigits.formatInt(refreshIntervalMinutes)} دقیقه",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = autoRefreshEnabled,
            onCheckedChange = { onSaveAutoRefresh(it, refreshIntervalMinutes) },
          )
        }
        if (autoRefreshEnabled) {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            listOf(60, 180, 360, 720).forEach { mins ->
              FilterChip(
                selected = refreshIntervalMinutes == mins,
                onClick = { onSaveAutoRefresh(true, mins) },
                label = { Text("${PersianDigits.formatInt(mins / 60)} ساعت") },
              )
            }
          }
        }

        HorizontalDivider()
        Text(
          "منابع ثبت‌شده (${PersianDigits.formatInt(sources.size)}):",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
        )
        if (sources.isEmpty()) {
          Text(
            "هیچ منبعی ثبت نشده است.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          sources.forEach { src ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Switch(
                checked = src.isEnabled,
                onCheckedChange = { onToggleSource(src) },
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(src.title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(src.lastStatusMessage.ifBlank { src.feedUrl }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
              IconButton(onClick = { onDeleteSource(src) }) {
                Icon(Icons.Rounded.Delete, contentDescription = "حذف منبع", tint = MaterialTheme.colorScheme.error)
              }
            }
          }
        }

        OutlinedButton(
          onClick = onRestoreBuiltInSources,
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("news_restore_defaults_button"),
        ) {
          Text("بازگردانی منابع خبری پیش‌فرض معتبر")
        }

        HorizontalDivider()
        Text(
          "به‌روزرسانی فهرست منابع از راه دور (اختیاری):",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
        )
        OutlinedTextField(
          value = remoteConfigUrl,
          onValueChange = { remoteConfigUrl = it },
          label = { Text("نشانی JSON فهرست فیدها (https://...)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("news_remote_config_input"),
        )
        OutlinedButton(
          onClick = {
            if (remoteConfigUrl.isNotBlank()) onImportRemoteManifest(remoteConfigUrl.trim())
          },
          modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
          Text("دریافت و افزودن منابع از نشانی JSON")
        }

        OutlinedButton(onClick = onClearCache, modifier = Modifier.fillMaxWidth().height(48.dp)) {
          Text("پاک‌سازی کش اخبار غیرنشان‌شده")
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("بستن") }
    },
  )
}
