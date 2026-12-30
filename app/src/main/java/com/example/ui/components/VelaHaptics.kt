package com.example.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import java.lang.ref.WeakReference

/**
 * Reliable, cross-OEM tactile feedback controller scaled by the user's configured
 * intensity (0% = disabled, 100% = strongest crisp click).
 *
 * Uses VibrationAttributes.USAGE_TOUCH (API 33+) / AudioAttributes (API 21–32),
 * native predefined effects when amplitude control is absent (API 29+), ERM-safe
 * spin-up durations on older motors, and a View.performHapticFeedback fallback.
 */
object VelaHaptics {
    @Volatile
    var strengthPercent: Int = 50
        set(value) {
            field = value.coerceIn(0, 100)
        }

    @Volatile
    private var appContextRef: WeakReference<Context>? = null

    @Volatile
    private var hostViewRef: WeakReference<View>? = null

    @Volatile
    private var cachedVibrator: Vibrator? = null

    fun init(context: Context) {
        val appContext = context.applicationContext
        appContextRef = WeakReference(appContext)
        resolveVibrator(appContext)
    }

    fun attachView(view: View) {
        hostViewRef = WeakReference(view)
        if (!view.isHapticFeedbackEnabled) {
            runCatching { view.isHapticFeedbackEnabled = true }
        }
        if (appContextRef?.get() == null) {
            init(view.context)
        }
    }

    fun isSupported(): Boolean {
        val v = resolveVibrator(appContextRef?.get())
        return runCatching { v?.hasVibrator() == true }.getOrDefault(false)
    }

    private fun resolveVibrator(context: Context?): Vibrator? {
        cachedVibrator?.let { return it }
        val ctx = context ?: return null
        val found = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ctx.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }.getOrNull()
        if (found != null) {
            cachedVibrator = found
        }
        return found
    }

    /** Crisp tactile click played on button, row, pill, and icon taps across the app. */
    fun click(overridePercent: Int? = null) {
        val percent = (overridePercent ?: strengthPercent).coerceIn(0, 100)
        if (percent == 0) return
        val fired = vibrateEffect(percent = percent, isTick = false)
        if (!fired) {
            val constant = if (percent >= 65) {
                HapticFeedbackConstants.LONG_PRESS
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                HapticFeedbackConstants.KEYBOARD_PRESS
            } else {
                HapticFeedbackConstants.VIRTUAL_KEY
            }
            performViewFallback(constant)
        }
    }

    /** Lighter tactile tick for sliding dock slots, pull thresholds, and swipe-back edges. */
    fun tick(overridePercent: Int? = null) {
        val percent = (overridePercent ?: strengthPercent).coerceIn(0, 100)
        if (percent == 0) return
        val fired = vibrateEffect(percent = percent, isTick = true)
        if (!fired) {
            val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                HapticFeedbackConstants.TEXT_HANDLE_MOVE
            } else {
                HapticFeedbackConstants.CLOCK_TICK
            }
            performViewFallback(constant)
        }
    }

    private fun vibrateEffect(percent: Int, isTick: Boolean): Boolean {
        val v = resolveVibrator(appContextRef?.get()) ?: return false
        return runCatching {
            if (!v.hasVibrator()) return false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = if (v.hasAmplitudeControl()) {
                    val durationMs = if (isTick) {
                        (8L + (percent * 12L) / 100L).coerceIn(8L, 20L)
                    } else {
                        (12L + (percent * 18L) / 100L).coerceIn(12L, 30L)
                    }
                    val amplitude = if (isTick) {
                        (42 + (percent * 170) / 100).coerceIn(1, 255)
                    } else {
                        (60 + (percent * 195) / 100).coerceIn(1, 255)
                    }
                    VibrationEffect.createOneShot(durationMs, amplitude)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val effectId = when {
                        isTick -> VibrationEffect.EFFECT_TICK
                        percent >= 70 -> VibrationEffect.EFFECT_HEAVY_CLICK
                        percent >= 30 -> VibrationEffect.EFFECT_CLICK
                        else -> VibrationEffect.EFFECT_TICK
                    }
                    VibrationEffect.createPredefined(effectId)
                } else {
                    // Older ERM motors need longer pulse duration to physically spin up
                    val ermDurationMs = if (isTick) {
                        (16L + (percent * 20L) / 100L).coerceIn(16L, 36L)
                    } else {
                        (22L + (percent * 33L) / 100L).coerceIn(22L, 55L)
                    }
                    VibrationEffect.createOneShot(ermDurationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val attrs = VibrationAttributes.Builder()
                        .setUsage(VibrationAttributes.USAGE_TOUCH)
                        .build()
                    v.vibrate(effect, attrs)
                } else {
                    @Suppress("DEPRECATION")
                    val audioAttrs = AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .build()
                    @Suppress("DEPRECATION")
                    v.vibrate(effect, audioAttrs)
                }
            } else {
                val legacyMs = if (isTick) {
                    (16L + (percent * 18L) / 100L).coerceIn(16L, 34L)
                } else {
                    (22L + (percent * 30L) / 100L).coerceIn(22L, 52L)
                }
                @Suppress("DEPRECATION")
                val audioAttrs = AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .build()
                @Suppress("DEPRECATION")
                v.vibrate(legacyMs, audioAttrs)
            }
            true
        }.getOrDefault(false)
    }

    private fun performViewFallback(constant: Int) {
        val view = hostViewRef?.get() ?: return
        runCatching {
            view.post {
                runCatching {
                    view.performHapticFeedback(
                        constant,
                        HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING
                    )
                }
            }
        }
    }
}
