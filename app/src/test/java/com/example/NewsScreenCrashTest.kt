package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.core.designsystem.SabttimeFonts
import com.example.core.designsystem.SabttimeThemes
import com.example.core.news.NewsRepository
import com.example.core.news.RssAtomParser
import com.example.data.local.SabttimeDatabase
import com.example.data.local.entity.NewsArticleEntity
import com.example.data.local.entity.NewsSourceEntity
import com.example.data.repository.SabttimeOfflineRepository
import com.example.feature.news.NewsScreen
import com.example.ui.theme.SabttimeTheme
import java.io.ByteArrayInputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NewsScreenCrashTest {

  @get:Rule val composeRule = createComposeRule()

  @Test
  fun openNewsTab_acrossAllThemesAndRepeatedNavigation_doesNotCrash() {
    var themeIndex by mutableIntStateOf(0)
    var showNews by mutableStateOf(true)
    val allThemes = SabttimeThemes.all

    composeRule.setContent {
      SabttimeTheme(themeSpec = allThemes[themeIndex], fontSpec = SabttimeFonts.all.first()) {
        if (showNews) {
          NewsScreen(
            autoRefreshEnabled = false,
            refreshIntervalMinutes = 360,
            onSaveAutoRefresh = { _, _ -> },
            onShowMessage = {},
          )
        } else {
          Box { Text("Other tab") }
        }
      }
    }
    composeRule.waitForIdle()

    // Switch through every theme (including SIDE_STRIPE_ACCENT and Glass)
    for (i in allThemes.indices) {
      composeRule.runOnIdle { themeIndex = i }
      composeRule.waitForIdle()
    }

    // Enter and exit News tab multiple times
    repeat(4) {
      composeRule.runOnIdle { showNews = false }
      composeRule.waitForIdle()
      composeRule.runOnIdle { showNews = true }
      composeRule.waitForIdle()
    }
  }

  @Test
  fun newsScreen_withIncompleteArticlesAndInvalidImagesAndDialog_doesNotCrash() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = SabttimeDatabase.getInstance(context)
    val repo = SabttimeOfflineRepository(db)

    runBlocking {
      repo.insertNewsArticleIgnore(
        NewsArticleEntity(
          dedupKey = "incomplete-1",
          sourceId = 1L,
          sourceTitle = "",
          title = "خبر تست با اطلاعات ناقص",
          summary = "",
          contentText = "",
          linkUrl = "javascript:alert(1)",
          imageUrl = "not-a-valid-image-url",
          categoryId = "unknown_cat",
          publishedAt = -5L,
        )
      )
      repo.insertNewsArticleIgnore(
        NewsArticleEntity(
          dedupKey = "broken-img-2",
          sourceId = 1L,
          sourceTitle = "منبع تست",
          title = "خبر با تصویر نامعتبر",
          summary = "خلاصه تست",
          contentText = "متن کامل",
          linkUrl = "https://example.org/news/1",
          imageUrl = "https://invalid.example.invalid/missing.jpg",
          categoryId = "labor_law",
          publishedAt = System.currentTimeMillis(),
        )
      )
    }

    composeRule.setContent {
      SabttimeTheme(themeSpec = SabttimeThemes.all.first(), fontSpec = SabttimeFonts.all.first()) {
        NewsScreen(
          autoRefreshEnabled = false,
          refreshIntervalMinutes = 360,
          onSaveAutoRefresh = { _, _ -> },
          onShowMessage = {},
        )
      }
    }
    composeRule.waitForIdle()

    // Trigger refresh and open sources settings dialog
    composeRule.onNodeWithTag("news_refresh_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("news_sources_button").performClick()
    composeRule.waitForIdle()
  }

  @Test
  fun rssParser_handlesEmptyTruncatedAndIncompleteItemsSafely() {
    val empty = runCatching {
      RssAtomParser.parse(ByteArrayInputStream(ByteArray(0)))
    }
    assertTrue(empty.isSuccess || empty.exceptionOrNull() is IllegalArgumentException)

    val truncated = runCatching {
      RssAtomParser.parse(
        ByteArrayInputStream("<rss><channel><item><title>تست".toByteArray(Charsets.UTF_8))
      )
    }
    assertTrue(truncated.isSuccess || truncated.exceptionOrNull() is IllegalArgumentException)

    val incompleteXml =
      """
      <rss version="2.0">
        <channel>
          <item><description>بدون عنوان</description></item>
          <item>
            <title>عنوان معتبر بدون لینک و تاریخ</title>
            <enclosure url="javascript:bad" type="image/jpeg" />
          </item>
        </channel>
      </rss>
      """.trimIndent()
    val parsed = RssAtomParser.parse(ByteArrayInputStream(incompleteXml.toByteArray(Charsets.UTF_8)))
    assertTrue(parsed.size == 1)
    assertTrue(parsed[0].imageUrl.isEmpty())
    assertTrue(parsed[0].linkUrl.isEmpty())
    assertTrue(parsed[0].publishedAtMillis > 0L)
  }

  @Test
  fun newsRepository_handlesOfflineUnreachableAndUnsafeUrlsGracefully() {
    assertTrue(NewsRepository.validatePublicFeedUrl("").isFailure)
    assertTrue(NewsRepository.validatePublicFeedUrl("not a url").isFailure)
    assertTrue(NewsRepository.validatePublicFeedUrl("ftp://example.org/rss").isFailure)
    assertTrue(NewsRepository.validatePublicFeedUrl("http://127.0.0.1/rss").isFailure)

    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = SabttimeOfflineRepository(SabttimeDatabase.getInstance(context))
    val result = runBlocking {
      NewsRepository.refreshSource(
        repo = repo,
        source =
          NewsSourceEntity(
            id = 999L,
            title = "منبع قطع",
            feedUrl = "https://nonexistent-host-for-sabttime-test.invalid/rss.xml",
            categoryId = "labor_law",
          ),
      )
    }
    assertTrue(result.isFailure)
    assertTrue(!result.exceptionOrNull()?.message.isNullOrBlank())
  }
}
