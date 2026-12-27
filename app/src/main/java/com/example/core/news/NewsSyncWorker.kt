package com.example.core.news

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.SabttimeDatabase
import com.example.data.repository.SabttimeOfflineRepository
import java.util.concurrent.TimeUnit

class NewsSyncWorker(
  appContext: Context,
  workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {
  override suspend fun doWork(): Result {
    return try {
      val db = SabttimeDatabase.getInstance(applicationContext)
      val repo = SabttimeOfflineRepository(db)
      repo.ensureInitialDefaults()
      NewsRepository.refreshAllEnabled(repo)
      Result.success()
    } catch (_: Throwable) {
      Result.retry()
    }
  }
}

object NewsWorkScheduler {
  private const val UNIQUE_WORK_NAME = "sabttime_news_periodic_sync"

  fun syncSchedule(context: Context, enabled: Boolean, intervalMinutes: Int) {
    val wm = runCatching { WorkManager.getInstance(context.applicationContext) }.getOrNull() ?: return
    if (!enabled) {
      runCatching { wm.cancelUniqueWork(UNIQUE_WORK_NAME) }
      return
    }
    val safeInterval = intervalMinutes.toLong().coerceAtLeast(30L)
    val constraints =
      Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .setRequiresBatteryNotLow(true)
        .build()
    val request =
      PeriodicWorkRequestBuilder<NewsSyncWorker>(safeInterval, TimeUnit.MINUTES)
        .setConstraints(constraints)
        .build()
    runCatching {
      wm.enqueueUniquePeriodicWork(
        UNIQUE_WORK_NAME,
        ExistingPeriodicWorkPolicy.UPDATE,
        request,
      )
    }
  }
}
