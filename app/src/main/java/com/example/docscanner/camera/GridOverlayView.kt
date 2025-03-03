package com.example.docscanner.ui.camera

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View

/**
 * Накладываемый вид с сеткой для помощи при кадрировании документа
 */
class GridOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val paint = Paint().apply {
        color = Color.WHITE
        alpha = 120 // полупрозрачный
        strokeWidth = 1f
        style = Paint.Style.STROKE
        isAntiAlias = true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val width = width.toFloat()
        val height = height.toFloat()

        // Горизонтальные линии (делим на 3 части)
        canvas.drawLine(0f, height / 3, width, height / 3, paint)
        canvas.drawLine(0f, 2 * height / 3, width, 2 * height / 3, paint)

        // Вертикальные линии (делим на 3 части)
        canvas.drawLine(width / 3, 0f, width / 3, height, paint)
        canvas.drawLine(2 * width / 3, 0f, 2 * width / 3, height, paint)

        // Добавляем прямоугольник по центру (примерно по формату A4)
        val a4Ratio = 1.414f // соотношение сторон A4 (√2)

        // Определяем размеры прямоугольника в зависимости от ориентации
        val rectWidth: Float
        val rectHeight: Float

        if (width < height) {
            // Портретная ориентация
            rectWidth = width * 0.8f
            rectHeight = rectWidth * a4Ratio
        } else {
            // Ландшафтная ориентация
            rectHeight = height * 0.8f
            rectWidth = rectHeight * a4Ratio
        }

        // Если прямоугольник выходит за границы экрана, корректируем размеры
        val finalRectWidth = if (rectWidth > width * 0.9f) width * 0.9f else rectWidth
        val finalRectHeight = if (rectHeight > height * 0.9f) height * 0.9f else rectHeight

        // Вычисляем координаты для центрирования прямоугольника
        val left = (width - finalRectWidth) / 2
        val top = (height - finalRectHeight) / 2
        val right = left + finalRectWidth
        val bottom = top + finalRectHeight

        // Рисуем прямоугольник
        val rectPaint = Paint(paint).apply {
            color = Color.WHITE
            alpha = 180
            strokeWidth = 2f
        }
        canvas.drawRect(left, top, right, bottom, rectPaint)
    }
}