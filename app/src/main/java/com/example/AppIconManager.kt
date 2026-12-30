package com.example

import android.content.Context
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Shader
import com.example.ui.theme.AccentColorVariant

/**
 * Provides Vela's always-black, high-contrast app icon assets independent of theme color changes.
 */
object AppIconManager {

    private const val BLACK_ICON_BG = "#000000"

    /**
     * Kept as a no-op so changing appearance themes never swaps or disables the launcher icon.
     */
    @Suppress("UNUSED_PARAMETER")
    fun syncLauncherIcon(context: Context, variant: AccentColorVariant) {
        // Icon is permanently black across all color themes.
    }

    @Suppress("UNUSED_PARAMETER")
    fun getLauncherIconRes(variant: AccentColorVariant): Int = R.mipmap.ic_launcher

    @Suppress("UNUSED_PARAMETER")
    fun getLaunchWindowColor(variant: AccentColorVariant): Int = Color.parseColor(BLACK_ICON_BG)

    /**
     * Renders Vela's permanent high-contrast black sailboat icon matching HomeScreen's
     * VelaSailboatIcon for Android Recents / TaskDescription and internal previews.
     */
    @Suppress("UNUSED_PARAMETER")
    fun buildTaskIconBitmap(variant: AccentColorVariant, sizePx: Int = 192): android.graphics.Bitmap {
        val bmp = android.graphics.Bitmap.createBitmap(sizePx, sizePx, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        val s = sizePx.toFloat()
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)

        // Pure black rounded square background
        paint.color = Color.parseColor(BLACK_ICON_BG)
        val corner = s * 0.24f
        canvas.drawRoundRect(0f, 0f, s, s, corner, corner, paint)

        // Subtle rim border so the black icon stands out cleanly on dark backgrounds
        paint.style = android.graphics.Paint.Style.STROKE
        paint.strokeWidth = s * 0.016f
        paint.color = Color.parseColor("#2A2C32")
        val inset = s * 0.008f
        canvas.drawRoundRect(inset, inset, s - inset, s - inset, corner, corner, paint)
        paint.style = android.graphics.Paint.Style.FILL

        // Exact VelaSailboatIcon coordinates centered with scale 0.64, offset 0.18
        fun px(v: Float) = s * (0.18f + v * 0.64f)

        // Soft silver-gray left sail
        paint.color = Color.parseColor("#C9D0DA")
        val leftSail = android.graphics.Path().apply {
            moveTo(px(0.46f), px(0.16f))
            lineTo(px(0.46f), px(0.62f))
            lineTo(px(0.25f), px(0.62f))
            quadTo(px(0.30f), px(0.36f), px(0.46f), px(0.16f))
            close()
        }
        canvas.drawPath(leftSail, paint)

        // Crisp pure white right sail
        paint.color = Color.WHITE
        val rightSail = android.graphics.Path().apply {
            moveTo(px(0.51f), px(0.10f))
            lineTo(px(0.51f), px(0.62f))
            lineTo(px(0.76f), px(0.62f))
            quadTo(px(0.72f), px(0.32f), px(0.51f), px(0.10f))
            close()
        }
        canvas.drawPath(rightSail, paint)

        // Crisp white hull
        paint.color = Color.WHITE
        val hull = android.graphics.Path().apply {
            moveTo(px(0.18f), px(0.68f))
            lineTo(px(0.82f), px(0.68f))
            quadTo(px(0.72f), px(0.82f), px(0.50f), px(0.82f))
            quadTo(px(0.28f), px(0.82f), px(0.18f), px(0.68f))
            close()
        }
        canvas.drawPath(hull, paint)

        // Smooth silver-white wave underneath
        paint.style = android.graphics.Paint.Style.STROKE
        paint.strokeWidth = s * 0.064f * 0.55f
        paint.strokeCap = android.graphics.Paint.Cap.ROUND
        paint.color = Color.parseColor("#DDE3EC")
        val wave = android.graphics.Path().apply {
            moveTo(px(0.12f), px(0.89f))
            cubicTo(
                px(0.30f), px(0.81f),
                px(0.45f), px(0.96f),
                px(0.64f), px(0.90f)
            )
            quadTo(px(0.77f), px(0.86f), px(0.88f), px(0.89f))
        }
        canvas.drawPath(wave, paint)

        return bmp
    }
}
