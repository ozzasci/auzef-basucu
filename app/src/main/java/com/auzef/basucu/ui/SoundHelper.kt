package com.auzef.basucu.ui

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

object SoundHelper {
    private fun playTone(toneType: Int, durationMs: Int) {
        try {
            val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 70)
            tg.startTone(toneType, durationMs)
            Thread {
                try { Thread.sleep((durationMs + 80).toLong()) } catch (_: Exception) {}
                tg.release()
            }.start()
        } catch (_: Exception) {}
    }

    private fun vibrate(context: Context, enabled: Boolean, pattern: LongArray) {
        if (!enabled) return
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(pattern, -1)
            }
        } catch (_: Exception) {}
    }

    fun playCorrect(context: Context, soundEnabled: Boolean, hapticEnabled: Boolean) {
        if (soundEnabled) playTone(ToneGenerator.TONE_PROP_ACK, 160)
        vibrate(context, hapticEnabled, longArrayOf(0, 45))
    }

    fun playWrong(context: Context, soundEnabled: Boolean, hapticEnabled: Boolean) {
        if (soundEnabled) playTone(ToneGenerator.TONE_PROP_NACK, 200)
        vibrate(context, hapticEnabled, longArrayOf(0, 60, 70, 60))
    }

    fun playFinish(context: Context, soundEnabled: Boolean, hapticEnabled: Boolean) {
        if (soundEnabled) playTone(ToneGenerator.TONE_PROP_BEEP2, 320)
        vibrate(context, hapticEnabled, longArrayOf(0, 80, 60, 120))
    }
}