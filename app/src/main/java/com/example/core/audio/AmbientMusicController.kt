package com.example.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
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

/**
 * Light ambient background music controller.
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

  fun initializeAndSync(muted: Boolean) {
    isMuted = muted
    scope.launch {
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
      runCatching {
        mediaPlayer?.stop()
        mediaPlayer?.release()
      }
      mediaPlayer = null
      isPrepared.set(false)
      isPreparing.set(false)
      _isPlaying.value = false
      scope.cancel()
    }
  }

  private fun ensurePlayerPrepared() {
    if (isPrepared.get() || !isPreparing.compareAndSet(false, true)) return
    try {
      val afd = appContext.resources.openRawResourceFd(R.raw.sabttime_ambient)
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
          setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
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
      afd.close()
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
