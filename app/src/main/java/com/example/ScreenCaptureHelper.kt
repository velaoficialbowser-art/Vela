package com.example

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.View
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Captures an exact, downscaled snapshot of the live app window (Compose UI + WebView + overlays)
 * so every tab card in TabsScreen displays the exact frame where it was minimized.
 */
object ScreenCaptureHelper {
    private const val MAX_WIDTH_PX = 480

    fun captureExactWindow(
        activity: Activity?,
        onCaptured: (Bitmap?) -> Unit
    ) {
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            onCaptured(null)
            return
        }
        val window = activity.window ?: run {
            onCaptured(null)
            return
        }
        val rootView: View = window.decorView.findViewById(android.R.id.content)
            ?: window.decorView
        val width = rootView.width
        val height = rootView.height
        if (width <= 0 || height <= 0) {
            onCaptured(null)
            return
        }

        val scale = (MAX_WIDTH_PX.toFloat() / width.toFloat()).coerceAtMost(0.45f)
        val outW = (width * scale).toInt().coerceAtLeast(120)
        val outH = (height * scale).toInt().coerceAtLeast(180)
        val handler = Handler(Looper.getMainLooper())
        val delivered = AtomicBoolean(false)
        val timeoutRunnable = Runnable {
            if (delivered.compareAndSet(false, true)) {
                onCaptured(null)
            }
        }

        fun deliver(bitmap: Bitmap?) {
            handler.removeCallbacks(timeoutRunnable)
            if (delivered.compareAndSet(false, true)) {
                onCaptured(bitmap)
            } else {
                bitmap?.recycle()
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val loc = IntArray(2)
                rootView.getLocationInWindow(loc)
                val srcRect = Rect(loc[0], loc[1], loc[0] + width, loc[1] + height)
                val destBitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.RGB_565)

                // Safety timeout so background snapshot capture never lingers
                handler.postDelayed(timeoutRunnable, 120L)

                PixelCopy.request(
                    window,
                    srcRect,
                    destBitmap,
                    { copyResult ->
                        if (copyResult == PixelCopy.SUCCESS) {
                            deliver(destBitmap)
                        } else {
                            destBitmap.recycle()
                            deliver(captureViaCanvas(rootView, outW, outH))
                        }
                    },
                    handler
                )
                return
            } catch (_: Throwable) {
                handler.removeCallbacks(timeoutRunnable)
                // Fall back to software Canvas capture below
            }
        }

        deliver(captureViaCanvas(rootView, outW, outH))
    }

    private fun captureViaCanvas(view: View, outW: Int, outH: Int): Bitmap? {
        return try {
            val bitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.RGB_565)
            val canvas = Canvas(bitmap)
            val sx = outW.toFloat() / view.width.coerceAtLeast(1).toFloat()
            val sy = outH.toFloat() / view.height.coerceAtLeast(1).toFloat()
            canvas.scale(sx, sy)
            view.draw(canvas)
            bitmap
        } catch (_: Throwable) {
            null
        }
    }
}
