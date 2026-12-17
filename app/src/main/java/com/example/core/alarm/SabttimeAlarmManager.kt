package com.example.core.alarm

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.core.calendar.JalaliCalendar
import com.example.core.prayer.PrayerTimesCalculator
import com.example.data.local.entity.PrayerSettingsEntity
import java.util.Calendar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

data class BuiltInAlarmTone(
  val id: String,
  val titleFa: String,
  val rawResId: Int,
)

object AlarmTones {
  val builtIn: List<BuiltInAlarmTone> =
    listOf(
      BuiltInAlarmTone("tone_azan_soft", "نوای اذان ملایم", R.raw.tone_azan_soft),
      BuiltInAlarmTone("tone_fajr_chime", "زنگ سحرگاهی آرام", R.raw.tone_fajr_chime),
      BuiltInAlarmTone("tone_wakeup_gentle", "آلارم بیدارباش طلوع", R.raw.tone_wakeup_gentle),
      BuiltInAlarmTone("tone_alarm_crystal", "زنگ هشدار کریستالی", R.raw.tone_alarm_crystal),
    )

  fun findById(id: String): BuiltInAlarmTone = builtIn.firstOrNull { it.id == id } ?: builtIn.first()
}

class SabttimeAlarmReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val title = intent.getStringExtra(EXTRA_TITLE) ?: "یادآور ثبتایم"
    val body = intent.getStringExtra(EXTRA_BODY) ?: "زمان اعلام‌شده فرا رسید."
    val toneId = intent.getStringExtra(EXTRA_TONE_ID) ?: "tone_azan_soft"
    val customUri = intent.getStringExtra(EXTRA_CUSTOM_URI) ?: ""
    val notificationId = intent.getIntExtra(EXTRA_NOTIF_ID, 1001)

    SabttimeAlarmScheduler.ensureChannel(context)

    val launchIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val contentPendingIntent =
      PendingIntent.getActivity(
        context,
        notificationId,
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notification =
      NotificationCompat.Builder(context, SabttimeAlarmScheduler.CHANNEL_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(title)
        .setContentText(body)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setContentIntent(contentPendingIntent)
        .build()

    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    nm.notify(notificationId, notification)

    AlarmAudioPreviewPlayer.playOneShot(context.applicationContext, toneId, customUri)
  }

  companion object {
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_TONE_ID = "extra_tone_id"
    const val EXTRA_CUSTOM_URI = "extra_custom_uri"
    const val EXTRA_NOTIF_ID = "extra_notif_id"
  }
}

object AlarmAudioPreviewPlayer {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private var player: MediaPlayer? = null

  fun playOneShot(context: Context, toneId: String, customUriStr: String = "") {
    scope.launch {
      stopInternal()
      try {
        val mp =
          MediaPlayer().apply {
            setAudioAttributes(
              AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            )
            if (customUriStr.isNotBlank()) {
              setDataSource(context, Uri.parse(customUriStr))
            } else {
              val tone = AlarmTones.findById(toneId)
              val afd = context.resources.openRawResourceFd(tone.rawResId)
              setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
              afd.close()
            }
            setOnCompletionListener { stopInternal() }
            setOnPreparedListener { start() }
            prepareAsync()
          }
        player = mp
      } catch (t: Throwable) {
        Log.w("AlarmAudioPreview", "Error playing alarm tone", t)
      }
    }
  }

  fun stop() {
    scope.launch { stopInternal() }
  }

  private fun stopInternal() {
    runCatching {
      player?.stop()
      player?.release()
    }
    player = null
  }
}

object SabttimeAlarmScheduler {
  const val CHANNEL_ID = "sabttime_prayer_wakeup_channel"

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      if (nm.getNotificationChannel(CHANNEL_ID) == null) {
        val channel =
          NotificationChannel(
            CHANNEL_ID,
            "اعلان اوقات شرعی و بیدارباش ثبتایم",
            NotificationManager.IMPORTANCE_HIGH,
          ).apply {
            description = "اعلان‌های اذان صبح، ظهر، مغرب و آلارم بیدارباش"
            enableVibration(true)
          }
        nm.createNotificationChannel(channel)
      }
    }
  }

  fun syncAllAlarms(context: Context, settings: PrayerSettingsEntity) {
    ensureChannel(context)
    val today = JalaliCalendar.today()
    val prayerTimes = PrayerTimesCalculator.calculate(today, settings)

    scheduleOrCancelDaily(
      context = context,
      requestCode = 2001,
      enabled = settings.notifyFajr,
      minuteOfDay = prayerTimes.fajrMinutes,
      title = "اذان صبح (${prayerTimes.cityNameFa})",
      body = "وقت اذان صبح به افق ${prayerTimes.cityNameFa} فرا رسید.",
      toneId = settings.azanSoundId,
      customUri = settings.customAzanUri,
    )
    scheduleOrCancelDaily(
      context = context,
      requestCode = 2002,
      enabled = settings.notifyDhuhr,
      minuteOfDay = prayerTimes.dhuhrMinutes,
      title = "اذان ظهر (${prayerTimes.cityNameFa})",
      body = "وقت اذان ظهر به افق ${prayerTimes.cityNameFa} فرا رسید.",
      toneId = settings.azanSoundId,
      customUri = settings.customAzanUri,
    )
    scheduleOrCancelDaily(
      context = context,
      requestCode = 2003,
      enabled = settings.notifyMaghrib,
      minuteOfDay = prayerTimes.maghribMinutes,
      title = "اذان مغرب (${prayerTimes.cityNameFa})",
      body = "وقت اذان مغرب به افق ${prayerTimes.cityNameFa} فرا رسید.",
      toneId = settings.azanSoundId,
      customUri = settings.customAzanUri,
    )
    scheduleOrCancelDaily(
      context = context,
      requestCode = 2004,
      enabled = settings.wakeupEnabled,
      minuteOfDay = settings.wakeupHour * 60 + settings.wakeupMinute,
      title = "آلارم بیدارباش ثبتایم",
      body = "زمان بیدارباش تنظیم‌شده فرا رسید.",
      toneId = settings.wakeupToneId,
      customUri = settings.customWakeupAudioUri,
    )
  }

  private fun scheduleOrCancelDaily(
    context: Context,
    requestCode: Int,
    enabled: Boolean,
    minuteOfDay: Int,
    title: String,
    body: String,
    toneId: String,
    customUri: String,
  ) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val intent =
      Intent(context, SabttimeAlarmReceiver::class.java).apply {
        putExtra(SabttimeAlarmReceiver.EXTRA_TITLE, title)
        putExtra(SabttimeAlarmReceiver.EXTRA_BODY, body)
        putExtra(SabttimeAlarmReceiver.EXTRA_TONE_ID, toneId)
        putExtra(SabttimeAlarmReceiver.EXTRA_CUSTOM_URI, customUri)
        putExtra(SabttimeAlarmReceiver.EXTRA_NOTIF_ID, requestCode)
      }
    val pendingIntent =
      PendingIntent.getBroadcast(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    if (!enabled) {
      alarmManager.cancel(pendingIntent)
      return
    }

    val targetCal =
      Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, minuteOfDay / 60)
        set(Calendar.MINUTE, minuteOfDay % 60)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        if (timeInMillis <= System.currentTimeMillis()) {
          add(Calendar.DAY_OF_MONTH, 1)
        }
      }

    alarmManager.setAndAllowWhileIdle(
      AlarmManager.RTC_WAKEUP,
      targetCal.timeInMillis,
      pendingIntent,
    )
  }
}
