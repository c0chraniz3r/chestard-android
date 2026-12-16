package com.chestard.game

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool

class ArcadeAudio(private val context: Context) {
    private val pool =
        SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build()
            )
            .build()
    private val sounds =
        listOf(
                R.raw.tap,
                R.raw.roll,
                R.raw.fall,
                R.raw.land,
                R.raw.line,
                R.raw.combo,
                R.raw.level,
                R.raw.award,
                R.raw.lost,
                R.raw.record,
            )
            .associateWith { pool.load(context, it, 1) }
    private var loop: MediaPlayer? = null
    private var track = 0
    private var volume = 0f

    fun update(settings: Options, level: Int, foreground: Boolean) {
        val enabled = foreground && !settings.muted
        volume = if (enabled) settings.effects else 0f
        if (!enabled) pool.autoPause() else pool.autoResume()
        val song =
            when (level) {
                1 -> R.raw.pulse1
                2 -> R.raw.pulse2
                else -> R.raw.pulse3
            }
        if (!enabled || settings.music == 0f) {
            loop?.pause()
            return
        }
        if (track != song) {
            loop?.release()
            loop = MediaPlayer.create(context, song)?.apply { isLooping = true }
            track = song
        }
        loop?.apply {
            setVolume(settings.music, settings.music)
            if (!isPlaying) start()
        }
    }

    fun play(id: Int) {
        if (volume > 0) pool.play(sounds.getValue(id), volume, volume, 1, 0, 1f)
    }

    fun close() {
        loop?.release()
        pool.release()
    }
}
