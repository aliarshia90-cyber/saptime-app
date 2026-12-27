package com.example.feature.news

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.request.ImageRequest
import com.example.core.calendar.JalaliCalendar
import com.example.core.calendar.PersianDigits
import com.example.core.designsystem.LocalSabttimeTheme
import com.example.core.news.NewsCategory
import com.example.core.news.NewsSortOrder
import com.example.core.news.RssAtomParser
import com.example.data.local.entity.NewsArticleEntity
import com.example.ui.components.SabttimeThemedBackdrop
import com.example.ui.components.SabttimeThemedCard
import java.util.Calendar

@Composable
fun NewsScreen(
  autoRefreshEnabled: Boolean,
  refreshIntervalMinutes: Int,
  onSaveAutoRefresh: (Boolean, Int) -> Unit,
  onShowMessage: (String) -> Unit,
  viewModel: NewsViewModel = viewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val theme = LocalSabttimeTheme.current
  val context = LocalContext.current

  var showSourcesDialog by remember { mutableStateOf(false) }
  var selectedArticle by remember { mutableStateOf<NewsArticleEntity?>(null) }

  LaunchedEffect(Unit) {
    viewModel.bootstrapIfNeeded()
  }

  LaunchedEffect(uiState.statusMessage) {
    uiState.statusMessage?.let { msg ->
      onShowMessage(msg)
      viewModel.clearStatus()
    }
  }

  if (showSourcesDialog) {
    NewsSourcesSettingsDialog(
      sources = uiState.sources,
      autoRefreshEnabled = autoRefreshEnabled,
      refreshIntervalMinutes = refreshIntervalMinutes,
      onAddSource = viewModel::addSource,
      onToggleSource = viewModel::toggleSourceEnabled,
      onDeleteSource = viewModel::deleteSource,
      onRestoreBuiltInSources = viewModel::restoreBuiltInSources,
      onImportRemoteManifest = viewModel::importRemoteFeedManifest,
      onClearCache = viewModel::clearCache,
      onSaveAutoRefresh = onSaveAutoRefresh,
      onDismiss = { showSourcesDialog = false },
    )
  }

  selectedArticle?.let { article ->
    NewsArticleDetailDialog(
      article = article,
      onToggleBookmark = {
        viewModel.toggleBookmark(article)
        selectedArticle = article.copy(isBookmarked = !article.isBookmarked)
      },
      onOpenLink = {
        val safeUrl = RssAtomParser.sanitizeSafeWebUrl(article.linkUrl)
        if (safeUrl.isNotBlank()) {
          runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
          }.onFailure { onShowMessage("امکان باز کردن لینک منبع وجود ندارد.") }
        } else {
          onShowMessage("نشانی معتبری برای این خبر ثبت نشده است.")
        }
      },
      onShare = {
        val safeUrl = RssAtomParser.sanitizeSafeWebUrl(article.linkUrl)
        val shareText =
          buildString {
            append(article.title.ifBlank { "خبر" })
            if (article.sourceTitle.isNotBlank()) append("\n").append(article.sourceTitle)
            if (safeUrl.isNotBlank()) append("\n").append(safeUrl)
          }
        val intent =
          Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
          }
        runCatching { context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری خبر")) }
          .onFailure { onShowMessage("امکان اشتراک‌گذاری خبر وجود ندارد.") }
      },
      onDismiss = { selectedArticle = null },
    )
  }

  SabttimeThemedBackdrop(theme = theme, modifier = Modifier.fillMaxSize()) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).align(Alignment.TopCenter),
      contentPadding = PaddingValues(14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        SabttimeThemedCard(theme = theme, headerBandTitle = "اخبار کار، حقوق و دستمزد (رایگان)") {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Rounded.Newspaper, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Column {
                Text("خبرخوان هوشمند RSS / Atom", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                val updatedLabel =
                  if (uiState.lastUpdatedMillis > 0L) " • آخرین دریافت: ${formatTimestampJalali(uiState.lastUpdatedMillis)}"
                  else ""
                Text(
                  text = "${PersianDigits.formatInt(uiState.sources.count { it.isEnabled })} منبع فعال • ${PersianDigits.formatInt(uiState.articles.size)} خبر$updatedLabel",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Row {
              IconButton(
                onClick = { viewModel.refreshAll() },
                enabled = !uiState.isRefreshing,
                modifier = Modifier.testTag("news_refresh_button"),
              ) {
                if (uiState.isRefreshing) {
                  CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                  Icon(Icons.Rounded.Refresh, contentDescription = "به‌روزرسانی اخبار", tint = MaterialTheme.colorScheme.primary)
                }
              }
              IconButton(
                onClick = { showSourcesDialog = true },
                modifier = Modifier.testTag("news_sources_button"),
              ) {
                Icon(Icons.Rounded.Settings, contentDescription = "مدیریت منابع خبری", tint = MaterialTheme.colorScheme.primary)
              }
            }
          }

          OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = viewModel::setSearchQuery,
            placeholder = { Text("جستجو در عنوان، خلاصه یا منبع خبر...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("news_search_input"),
          )

          // Use horizontalScroll Row instead of LazyRow because SabttimeThemedCard uses IntrinsicSize.Min.
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            FilterChip(
              selected = uiState.bookmarkedOnly,
              onClick = viewModel::toggleBookmarkedOnly,
              leadingIcon = {
                Icon(
                  imageVector = if (uiState.bookmarkedOnly) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              },
              label = { Text("نشان‌شده‌ها") },
              modifier = Modifier.testTag("news_bookmark_filter"),
            )
            NewsSortOrder.entries.forEach { order ->
              FilterChip(
                selected = uiState.sortOrder == order,
                onClick = { viewModel.setSortOrder(order) },
                label = { Text(order.titleFa) },
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            NewsCategory.entries.forEach { cat ->
              FilterChip(
                selected = uiState.selectedCategory == cat,
                onClick = { viewModel.setCategory(cat) },
                label = { Text(cat.titleFa) },
              )
            }
          }
        }
      }

      uiState.lastErrorMessage?.let { errorMsg ->
        item {
          Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().testTag("news_error_banner"),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.ErrorOutline,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onErrorContainer,
                )
                Text(
                  text = errorMsg,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                  modifier = Modifier.weight(1f),
                )
                IconButton(onClick = viewModel::clearError) {
                  Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "بستن پیام خطا",
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                  )
                }
              }
              OutlinedButton(
                onClick = { viewModel.refreshAll() },
                enabled = !uiState.isRefreshing,
                modifier = Modifier.height(48.dp).testTag("news_retry_button"),
              ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("تلاش مجدد")
              }
            }
          }
        }
      }

      if (uiState.articles.isEmpty()) {
        item {
          SabttimeThemedCard(theme = theme) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.RssFeed,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp),
              )
              Text(
                text = if (uiState.sources.isEmpty()) "هنوز منبع خبری ثبت نشده است" else "خبری با این فیلتر یافت نشد",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text =
                  if (uiState.sources.isEmpty())
                    "منابع خبری معتبر کار، حقوق و اقتصاد به‌صورت خودکار قابل بارگذاری هستند. روی دکمه «مدیریت منابع» بزنید یا منابع پیش‌فرض را بازگردانی کنید."
                  else
                    "در حال دریافت یا بدون نتیجه برای این فیلتر. در صورت اتصال به اینترنت روی «به‌روزرسانی» یا «تلاش مجدد» بزنید.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                  onClick = { showSourcesDialog = true },
                  modifier = Modifier.height(48.dp).testTag("news_empty_add_source_button"),
                ) {
                  Icon(Icons.Rounded.RssFeed, contentDescription = null)
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("مدیریت و افزودن منبع RSS")
                }
                if (uiState.sources.isNotEmpty()) {
                  OutlinedButton(
                    onClick = { viewModel.refreshAll() },
                    enabled = !uiState.isRefreshing,
                    modifier = Modifier.height(48.dp).testTag("news_empty_retry_button"),
                  ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("تلاش مجدد")
                  }
                }
              }
            }
          }
        }
      } else {
        items(uiState.articles, key = { it.id }) { article ->
          NewsArticleCard(
            article = article,
            cornerRadiusDp = theme.cornerRadiusDp,
            onClick = {
              viewModel.markRead(article)
              selectedArticle = article
            },
            onToggleBookmark = { viewModel.toggleBookmark(article) },
          )
        }
      }
    }
  }
}

@Composable
private fun SafeNewsImage(
  imageUrl: String,
  contentDescription: String,
  height: Dp,
  modifier: Modifier = Modifier,
) {
  val safeUrl = remember(imageUrl) { RssAtomParser.sanitizeSafeWebUrl(imageUrl) }
  if (safeUrl.isBlank()) return

  val context = LocalContext.current
  var imageState by remember(safeUrl) { mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Empty) }
  val request =
    remember(context, safeUrl) {
      ImageRequest.Builder(context)
        .data(safeUrl)
        .crossfade(true)
        .allowHardware(false)
        .build()
    }

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .height(height)
        .clip(RoundedCornerShape(12.dp))
        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
    contentAlignment = Alignment.Center,
  ) {
    AsyncImage(
      model = request,
      contentDescription = contentDescription,
      contentScale = ContentScale.Crop,
      onState = { imageState = it },
      modifier = Modifier.fillMaxSize(),
    )
    when (imageState) {
      is AsyncImagePainter.State.Loading -> {
        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
      }
      is AsyncImagePainter.State.Error -> {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.BrokenImage,
            contentDescription = "تصویر در دسترس نیست",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(28.dp),
          )
          Text(
            text = "تصویر در دسترس نیست",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      else -> Unit
    }
  }
}

@Composable
private fun NewsArticleCard(
  article: NewsArticleEntity,
  cornerRadiusDp: Int,
  onClick: () -> Unit,
  onToggleBookmark: () -> Unit,
) {
  val theme = LocalSabttimeTheme.current
  val jalaliDate = remember(article.publishedAt) { formatTimestampJalali(article.publishedAt) }
  val catLabel = remember(article.categoryId) { NewsCategory.fromId(article.categoryId).titleFa }
  val safeSource = article.sourceTitle.ifBlank { "منبع خبری" }
  val safeTitle = article.title.ifBlank { "خبر بدون عنوان" }

  Surface(
    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(cornerRadiusDp.dp)).clickable(onClick = onClick),
    shape = RoundedCornerShape(cornerRadiusDp.dp),
    color =
      if (theme.family == com.example.core.designsystem.ThemeFamily.GLASS)
        MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
      else MaterialTheme.colorScheme.surface,
    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      SafeNewsImage(
        imageUrl = article.imageUrl,
        contentDescription = safeTitle,
        height = 160.dp,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "$safeSource • $catLabel",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Text(
          text = jalaliDate,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Text(
        text = safeTitle,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = if (article.isRead) FontWeight.Medium else FontWeight.Bold,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      if (article.summary.isNotBlank()) {
        Text(
          text = article.summary,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 3,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onToggleBookmark) {
          Icon(
            imageVector = if (article.isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
            contentDescription = if (article.isBookmarked) "حذف نشانه‌گذاری" else "نشانه‌گذاری خبر",
            tint = if (article.isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun NewsArticleDetailDialog(
  article: NewsArticleEntity,
  onToggleBookmark: () -> Unit,
  onOpenLink: () -> Unit,
  onShare: () -> Unit,
  onDismiss: () -> Unit,
) {
  val safeTitle = article.title.ifBlank { "خبر بدون عنوان" }
  val safeSource = article.sourceTitle.ifBlank { "منبع خبری" }
  val safeBody = article.contentText.ifBlank { article.summary }.ifBlank { "متن کامل برای این خبر ثبت نشده است." }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(safeTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        SafeNewsImage(
          imageUrl = article.imageUrl,
          contentDescription = safeTitle,
          height = 170.dp,
        )
        Text(
          text = "$safeSource • ${formatTimestampJalali(article.publishedAt)}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = safeBody,
          style = MaterialTheme.typography.bodyMedium,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(onClick = onToggleBookmark, modifier = Modifier.weight(1f).height(48.dp)) {
            Icon(
              if (article.isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
              contentDescription = null,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(if (article.isBookmarked) "نشان‌شده" else "نشان")
          }
          OutlinedButton(onClick = onShare, modifier = Modifier.weight(1f).height(48.dp)) {
            Icon(Icons.Rounded.Share, contentDescription = null)
            Spacer(modifier = Modifier.width(4.dp))
            Text("اشتراک")
          }
        }
        if (RssAtomParser.sanitizeSafeWebUrl(article.linkUrl).isNotBlank()) {
          Button(onClick = onOpenLink, modifier = Modifier.fillMaxWidth().height(48.dp)) {
            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("باز کردن منبع اصلی")
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("بستن") }
    },
  )
}

private fun formatTimestampJalali(millis: Long): String {
  if (millis <= 0L) return "نامشخص"
  return runCatching {
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    val jd = JalaliCalendar.today(cal)
    "${PersianDigits.formatInt(jd.day)} ${jd.monthName} ${PersianDigits.formatInt(jd.year)}"
  }.getOrDefault("نامشخص")
}
