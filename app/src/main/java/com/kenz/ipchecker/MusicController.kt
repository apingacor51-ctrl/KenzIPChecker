package com.kenz.ipchecker

import android.content.Context
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Memutar res/raw/kenz_music.mp3 (lokal, offline). Auto-play 120 detik setelah dashboard terbuka. */
class MusicController(private val ctx: Context) {
    enum class Status { IDLE, WAITING, PLAYING, PAUSED, OFF }

    companion object { const val AUTO_DELAY_SECONDS = 120 }

    private val prefs = ctx.getSharedPreferences("kenz_prefs", Context.MODE_PRIVATE)
    private val handler = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var foreground = false
    private var dashboardShown = false

    var enabled by mutableStateOf(prefs.getBoolean("music_on", true)); private set
    var volume by mutableFloatStateOf(prefs.getFloat("volume", 0.7f)); private set
    var status by mutableStateOf(if (prefs.getBoolean("music_on", true)) Status.IDLE else Status.OFF); private set
    var countdown by mutableIntStateOf(-1); private set

    private val tick = object : Runnable {
        override fun run() {
            if (countdown > 1) {
                countdown--
                handler.postDelayed(this, 1000)
            } else {
                countdown = -1
                startPlayback()
            }
        }
    }

    private fun cancelTimer() { handler.removeCallbacks(tick); countdown = -1 }

    private fun scheduleAuto() {
        cancelTimer()
        if (!enabled || !foreground || !dashboardShown) return
        countdown = AUTO_DELAY_SECONDS
        status = Status.WAITING
        handler.postDelayed(tick, 1000)
    }

    private fun ensurePlayer(): MediaPlayer? {
        player?.let { return it }
        val p = MediaPlayer.create(ctx, R.raw.kenz_music) ?: return null
        p.isLooping = true
        p.setVolume(volume, volume)
        player = p
        return p
    }

    private fun releasePlayer() {
        player?.let { try { if (it.isPlaying) it.stop() } catch (_: Exception) { }; it.release() }
        player = null
    }

    private fun startPlayback() {
        cancelTimer()
        if (!enabled || !foreground) return
        val p = ensurePlayer() ?: return
        if (!p.isPlaying) p.start()   // tidak pernah memutar ganda
        status = Status.PLAYING
    }

    // ---- dipanggil Activity / UI ----
    fun onForeground() {
        foreground = true
        if (enabled) scheduleAuto() else status = Status.OFF
    }

    fun onBackground() {
        foreground = false
        cancelTimer()
        releasePlayer()
        status = if (enabled) Status.IDLE else Status.OFF
    }

    fun onDashboardShown() {
        if (dashboardShown) return
        dashboardShown = true
        if (foreground) scheduleAuto()
    }

    fun toggle(on: Boolean) {
        enabled = on
        prefs.edit().putBoolean("music_on", on).apply()
        if (on) startPlayback() else { cancelTimer(); releasePlayer(); status = Status.OFF }
    }

    fun play() { if (!enabled) toggle(true) else startPlayback() }

    fun pause() {
        cancelTimer()
        player?.let { if (it.isPlaying) it.pause() }
        if (enabled) status = Status.PAUSED
    }

    fun replay() {
        if (!enabled) { enabled = true; prefs.edit().putBoolean("music_on", true).apply() }
        cancelTimer()
        val p = ensurePlayer() ?: return
        p.seekTo(0)
        if (!p.isPlaying) p.start()
        status = Status.PLAYING
    }

    fun changeVolume(v: Float) {
        volume = v.coerceIn(0f, 1f)
        player?.setVolume(volume, volume)
        prefs.edit().putFloat("volume", volume).apply()
    }

    fun release() { cancelTimer(); releasePlayer() }
}
