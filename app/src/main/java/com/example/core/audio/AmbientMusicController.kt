package com.example.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.net.Uri
import android.util.Log
import com.example.R
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class BuiltInMusicTrack(
  val id: String,
  val titleFa: String,
  val subtitleFa: String,
  val rawResId: Int,
)

object MusicTracks {
  val builtIn: List<BuiltInMusicTrack> =
    listOf(
      BuiltInMusicTrack(
        id = "music_morning",
        titleFa = "آرامش صبحگاهی",
        subtitleFa = "نوای گرم و ملایم برای تمرکز و شروع روز",
        rawResId = R.raw.sabttime_ambient,
      ),
      BuiltInMusicTrack(
        id = "music_breeze",
        titleFa = "نسیم عصرگاهی",
        subtitleFa = "آکوردهای آرام پنتاتونیک بدون خستگی گوش",
        rawResId = R.raw.sabttime_music_breeze,
      ),
      BuiltInMusicTrack(
        id = "music_focus",
        titleFa = "تمرکز عمیق",
        subtitleFa = "ریتم نرم کاری مناسب بررسی گزارش و حقوق",
        rawResId = R.raw.sabttime_music_focus,
      ),
    )

  fun findById(id: String): BuiltInMusicTrack = builtIn.firstOrNull { it.id == id } ?: builtIn.first()
}

/**
 * Light ambient background music controller supporting multiple built-in tracks and PRO custom device audio.
 * All initialization, resource loading, and playback transitions run off the Main Thread.
 */
class AmbientMusicController(private val appContext: Context) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private val _isPlaying = MutableStateFlow(false)
  val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

  private var mediaPlayer: MediaPlayer? = null
  private val isPrepared = AtomicBoolean(false)
  private val isPreparing = AtomicBoolean(false)
  private var isMuted: Boolean = false
  private var isForeground: Boolean = true
  private var currentTrackId: String = MusicTracks.builtIn.first().id
  private var currentCustomUri: String = ""

  private val soundPool: SoundPool by lazy {
    SoundPool.Builder()
      .setMaxStreams(2)
      .setAudioAttributes(
        AudioAttributes.Builder()
          .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
          .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
          .build()
      )
      .build()
  }
  private var builtInClickSoundId: Int = 0
  private var clickLoaded = false

  fun initializeAndSync(
    muted: Boolean,
    trackId: String = currentTrackId,
    customUri: String = currentCustomUri,
  ) {
    isMuted = muted
    val sourceChanged = trackId != currentTrackId || customUri != currentCustomUri
    currentTrackId = trackId
    currentCustomUri = customUri
    scope.launch {
      if (sourceChanged) {
        releasePlayerInternal()
      }
      ensurePlayerPrepared()
      applyPlaybackState()
    }
  }

  fun updateSource(trackId: String, customUri: String) {
    if (trackId == currentTrackId && customUri == currentCustomUri) return
    currentTrackId = trackId
    currentCustomUri = customUri
    scope.launch {
      releasePlayerInternal()
      ensurePlayerPrepared()
      applyPlaybackState()
    }
  }

  fun setMuted(muted: Boolean) {
    isMuted = muted
    scope.launch {
      if (!muted) {
        ensurePlayerPrepared()
      }
      applyPlaybackState()
    }
  }

  fun playClickFeedback(enabled: Boolean, customClickUri: String) {
    if (!enabled) return
    scope.launch {
      if (customClickUri.isNotBlank()) {
        runCatching {
          val mp =
            MediaPlayer().apply {
              setAudioAttributes(
                AudioAttributes.Builder()
                  .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                  .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                  .build()
              )
              setDataSource(appContext, Uri.parse(customClickUri))
              setVolume(0.45f, 0.45f)
              setOnCompletionListener { runCatching { release() } }
              setOnPreparedListener { start() }
              prepareAsync()
            }
          mp
        }
      } else {
        if (!clickLoaded) {
          builtInClickSoundId = soundPool.load(appContext, R.raw.tone_click_soft, 1)
          clickLoaded = true
        }
        if (builtInClickSoundId != 0) {
          soundPool.play(builtInClickSoundId, 0.4f, 0.4f, 1, 0, 1f)
        }
      }
    }
  }

  fun onAppForeground() {
    isForeground = true
    scope.launch {
      if (!isMuted) {
        ensurePlayerPrepared()
      }
      applyPlaybackState()
    }
  }

  fun onAppBackground() {
    isForeground = false
    scope.launch { applyPlaybackState() }
  }

  fun release() {
    scope.launch {
      releasePlayerInternal()
      runCatching { soundPool.release() }
      scope.cancel()
    }
  }

  private fun releasePlayerInternal() {
    runCatching {
      mediaPlayer?.stop()
      mediaPlayer?.release()
    }
    mediaPlayer = null
    isPrepared.set(false)
    isPreparing.set(false)
    _isPlaying.value = false
  }

  private fun ensurePlayerPrepared() {
    if (isPrepared.get() || !isPreparing.compareAndSet(false, true)) return
    try {
      val player =
        MediaPlayer().apply {
          setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_MEDIA)
              .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
              .build()
          )
          isLooping = true
          setVolume(0.28f, 0.28f)
          if (currentCustomUri.isNotBlank()) {
            setDataSource(appContext, Uri.parse(currentCustomUri))
          } else {
            val track = MusicTracks.findById(currentTrackId)
            val afd = appContext.resources.openRawResourceFd(track.rawResId)
            setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
          }
          setOnPreparedListener {
            isPrepared.set(true)
            isPreparing.set(false)
            scope.launch { applyPlaybackState() }
          }
          setOnErrorListener { _, what, extra ->
            Log.w(TAG, "Ambient player error: what=$what extra=$extra")
            isPrepared.set(false)
            isPreparing.set(false)
            _isPlaying.value = false
            true
          }
          prepareAsync()
        }
      mediaPlayer = player
    } catch (t: Throwable) {
      Log.w(TAG, "Failed to prepare ambient music", t)
      isPreparing.set(false)
      isPrepared.set(false)
    }
  }

  private fun applyPlaybackState() {
    val player = mediaPlayer ?: return
    if (!isPrepared.get()) return
    try {
      val shouldPlay = !isMuted && isForeground
      if (shouldPlay) {
        player.setVolume(0.28f, 0.28f)
        if (!player.isPlaying) {
          player.start()
        }
        _isPlaying.value = true
      } else {
        if (player.isPlaying) {
          player.pause()
        }
        _isPlaying.value = false
      }
    } catch (t: Throwable) {
      Log.w(TAG, "Failed to update playback state", t)
    }
  }

  companion object {
    private const val TAG = "AmbientMusicController"
  }
}
