package com.nexus.visionos.xr

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import com.nexus.visionos.R
import com.nexus.xr.HeadsetFit
import com.nexus.xr.LensChoice

/** A small drawing of the phone's screen showing where the two lens pictures sit. */
internal class LensPreview(
    context: Context, private val fit: () -> HeadsetFit, private val chosen: () -> LensChoice
) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var shown: Pair<HeadsetFit, LensChoice>? = null
    /** The screen in landscape, as the headset view uses it. */
    private val screenWidth = maxOf(resources.displayMetrics.widthPixels, resources.displayMetrics.heightPixels)
    private val screenHeight = minOf(resources.displayMetrics.widthPixels, resources.displayMetrics.heightPixels)

    /** Draws again only if something changed. */
    fun update() {
        val now = fit() to chosen()
        if (now == shown) return
        shown = now
        contentDescription = context.getString(R.string.lens_preview)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val density = resources.displayMetrics.density
        // The screen is drawn with a margin, so pictures pushed past its edge are still visible.
        val scale = minOf(width * 0.84f / screenWidth, height * 0.84f / screenHeight)
        val left = (width - screenWidth * scale) / 2
        val top = (height - screenHeight * scale) / 2
        val screen = RectF(left, top, left + screenWidth * scale, top + screenHeight * scale)
        paint.style = Paint.Style.FILL
        paint.color = 0xFF000000.toInt()
        canvas.drawRoundRect(screen, 10 * density, 10 * density, paint)
        val now = fit()
        for (side in 0..1) {
            val eye = now.eye(side, screenWidth, screenHeight)
            val picture = RectF(
                left + eye.x * scale, screen.bottom - (eye.y + eye.height) * scale,
                left + (eye.x + eye.width) * scale, screen.bottom - eye.y * scale
            )
            val picked = chosen() == LensChoice.BOTH || chosen().ordinal == side * 2
            paint.style = Paint.Style.FILL
            paint.color = if (picked) 0x667AA2FF else 0x33FFFFFF
            canvas.drawRoundRect(picture, 8 * density, 8 * density, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = (if (picked) 2.5f else 1.2f) * density
            paint.color = if (picked) 0xFF9DBBFF.toInt() else 0xAAFFFFFF.toInt()
            canvas.drawRoundRect(picture, 8 * density, 8 * density, paint)
            // The middle of the picture is what has to sit behind the lens.
            canvas.drawCircle(picture.centerX(), picture.centerY(), 5 * density, paint)
            paint.style = Paint.Style.FILL
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = 13 * density
            canvas.drawText(
                context.getString(if (side == 0) R.string.lens_left else R.string.lens_right),
                picture.centerX(), picture.centerY() - 11 * density, paint
            )
        }
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = density
        paint.color = 0x88FFFFFF.toInt()
        canvas.drawRoundRect(screen, 10 * density, 10 * density, paint)
        canvas.drawLine(screen.centerX(), screen.top, screen.centerX(), screen.bottom, paint)
    }
}
