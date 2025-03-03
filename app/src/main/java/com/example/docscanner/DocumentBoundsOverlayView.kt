package com.example.docscanner.ui.camera

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

/**
 * Представление для отображения распознанных границ документа
 */
class DocumentBoundsOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val paint = Paint().apply {
        color = Color.GREEN
        alpha = 180
        strokeWidth = 4f
        style = Paint.Style.STROKE
        isAntiAlias = true
    }

    private val pointPaint = Paint().apply {
        color = Color.GREEN
        alpha = 200
        strokeWidth = 2f
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    private var bounds: List<PointF>? = null
    private val path = Path()

    /**
     * Устанавливает границы документа для отображения
     */
    fun setBounds(newBounds: List<PointF>?) {
        bounds = newBounds
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val currentBounds = bounds ?: return

        if (currentBounds.size < 4) return

        // Очищаем путь
        path.reset()

        // Создаем замкнутый путь через точки
        path.moveTo(currentBounds[0].x, currentBounds[0].y)
        for (i in 1 until currentBounds.size) {
            path.lineTo(currentBounds[i].x, currentBounds[i].y)
        }
        path.close()

        // Рисуем путь
        canvas.drawPath(path, paint)

        // Рисуем точки в углах
        val pointRadius = 15f
        for (point in currentBounds) {
            canvas.drawCircle(point.x, point.y, pointRadius, pointPaint)
        }
    }
}