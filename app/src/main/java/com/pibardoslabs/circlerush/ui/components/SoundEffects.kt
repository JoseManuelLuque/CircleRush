package com.pibardoslabs.circlerush.ui.components

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper

object SoundSettings {
    private const val PREFERENCES_NAME = "circlerush_settings"
    private const val KEY_SOUND_ENABLED = "sound_enabled"

    fun isEnabled(context: Context): Boolean {
        return context.applicationContext
            .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_SOUND_ENABLED, true)
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SOUND_ENABLED, enabled)
            .apply()
    }
}

enum class SoundCue {
    SUCCESS,
    NEW_BEST,
    ACHIEVEMENT,
    ERROR
}

fun playSound(context: Context, cue: SoundCue) {
    if (!SoundSettings.isEnabled(context)) return
    runCatching {
        val handler = Handler(Looper.getMainLooper())
        if (cue == SoundCue.ACHIEVEMENT) {
            // Short two-note "ta-da" for a newly unlocked achievement.
            val generator = ToneGenerator(AudioManager.STREAM_MUSIC, 65)
            generator.startTone(ToneGenerator.TONE_PROP_BEEP2, 110)
            handler.postDelayed(
                { runCatching { generator.startTone(ToneGenerator.TONE_PROP_ACK, 200) } },
                140L
            )
            handler.postDelayed(
                { runCatching { generator.release() } },
                520L
            )
            return@runCatching
        }
        val tone = when (cue) {
            SoundCue.SUCCESS -> ToneGenerator.TONE_PROP_BEEP
            SoundCue.NEW_BEST -> ToneGenerator.TONE_PROP_ACK
            SoundCue.ERROR -> ToneGenerator.TONE_PROP_NACK
            SoundCue.ACHIEVEMENT -> ToneGenerator.TONE_PROP_ACK
        }
        val generator = ToneGenerator(AudioManager.STREAM_MUSIC, 60)
        generator.startTone(tone, 150)
        handler.postDelayed(
            { runCatching { generator.release() } },
            350L
        )
    }
}
