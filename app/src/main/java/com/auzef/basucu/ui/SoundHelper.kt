package com.auzef.basucu.ui

import android.media.AudioManager
import android.media.ToneGenerator

object SoundHelper {
    private fun playTone(toneType: Int, durationMs: Int) {
        try {
            val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 70)
            tg.startTone(toneType, durationMs)
            Thread {
                try {
                    Thread.sleep((durationMs + 80).toLong())
                } catch (_: Exception) {}
                tg.release()
            }.start()
        } catch (_: Exception) {}
    }

    fun playCorrect(enabled: Boolean) {
        if (!enabled) return
        playTone(ToneGenerator.TONE_PROP_ACK, 160)
    }

    fun playWrong(enabled: Boolean) {
        if (!enabled) return
        playTone(ToneGenerator.TONE_PROP_NACK, 200)
    }

    fun playFinish(enabled: Boolean) {
        if (!enabled) return
        playTone(ToneGenerator.TONE_PROP_BEEP2, 320)
    }
}