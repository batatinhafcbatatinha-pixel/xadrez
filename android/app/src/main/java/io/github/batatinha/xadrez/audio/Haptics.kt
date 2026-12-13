package io.github.batatinha.xadrez.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class Haptics(context: Context) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= 31) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Vibrator::class.java)
    }

    fun play(h: Haptic) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        val effect = if (Build.VERSION.SDK_INT >= 29) {
            VibrationEffect.createPredefined(
                when (h) {
                    Haptic.LIGHT -> VibrationEffect.EFFECT_TICK
                    Haptic.MEDIUM -> VibrationEffect.EFFECT_CLICK
                    Haptic.HEAVY -> VibrationEffect.EFFECT_HEAVY_CLICK
                },
            )
        } else {
            VibrationEffect.createOneShot(
                when (h) { Haptic.LIGHT -> 8L; Haptic.MEDIUM -> 15L; Haptic.HEAVY -> 30L },
                VibrationEffect.DEFAULT_AMPLITUDE,
            )
        }
        v.vibrate(effect)
    }
}
