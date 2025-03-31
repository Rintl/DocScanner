package com.example.docscanner.util

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.renderscript.Allocation
import android.renderscript.Element
import android.renderscript.RenderScript
import android.renderscript.ScriptIntrinsicBlur
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Класс для обработки изображений
 */
@Singleton
class ImageProcessor @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val renderScript by lazy {
        RenderScript.create(context)
    }

    /**
     * Улучшает изображение для OCR
     */
    fun enhanceImageForOcr(bitmap: Bitmap): Bitmap {
        // Копируем битмап, чтобы не изменять оригинал
        val enhancedBitmap = bitmap.copy(bitmap.config, true)

        // Улучшаем контраст и насыщенность
        enhanceContrast(enhancedBitmap)

        // Бинаризация для текста
        val binarizedBitmap = binarizeForText(enhancedBitmap)

        // Освобождаем ресурсы
        if (enhancedBitmap != bitmap) {
            enhancedBitmap.recycle()
        }

        return binarizedBitmap
    }

    /**
     * Улучшает контраст и насыщенность изображения
     */
    private fun enhanceContrast(bitmap: Bitmap) {
        // Создаем Canvas для рисования на битмапе
        val canvas = Canvas(bitmap)

        // Настраиваем матрицу цветов для улучшения контраста
        val colorMatrix = ColorMatrix().apply {
            // Увеличиваем контраст примерно на 30%
            setSaturation(1.3f)

            // Матрица контраста
            val contrast = 1.3f // От -1 до +x, где 1 - это нормальный контраст
            val scale = contrast + 1f
            val translate = (-.5f * scale + .5f) * 255f

            val contrastMatrix = floatArrayOf(
                scale, 0f, 0f, 0f, translate,
                0f, scale, 0f, 0f, translate,
                0f, 0f, scale, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )

            postConcat(ColorMatrix(contrastMatrix))
        }

        // Применяем фильтр к краске
        val paint = Paint().apply {
            colorFilter = ColorMatrixColorFilter(colorMatrix)
        }

        // Рисуем изображение с улучшенным контрастом
        canvas.drawBitmap(bitmap, 0f, 0f, paint)
    }

    /**
     * Бинаризует изображение - преобразует в черно-белое для лучшего распознавания текста
     */
    private fun binarizeForText(source: Bitmap): Bitmap {
        val width = source.width
        val height = source.height

        // Создаем новый битмап для результата
        val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

        // Сначала применяем фильтр для уменьшения шума
        val smoothed = smoothImage(source)

        // Затем выполняем адаптивную бинаризацию
        val pixels = IntArray(width * height)
        smoothed.getPixels(pixels, 0, width, 0, 0, width, height)

        // Адаптивная бинаризация с окном 15x15
        val windowSize = 15
        val threshold = 15

        // Новые пиксели для результата
        val outputPixels = IntArray(width * height)

        for (y in 0 until height) {
            for (x in 0 until width) {
                val index = y * width + x

                // Вычисляем среднее значение в окне
                var sum = 0
                var count = 0

                val startX = max(0, x - windowSize / 2)
                val endX = min(width - 1, x + windowSize / 2)
                val startY = max(0, y - windowSize / 2)
                val endY = min(height - 1, y + windowSize / 2)

                for (wy in startY..endY) {
                    for (wx in startX..endX) {
                        val windowIndex = wy * width + wx
                        val pixel = pixels[windowIndex]
                        val gray = Color.red(pixel) // Используем красный канал, т.к. у нас уже серое изображение
                        sum += gray
                        count++
                    }
                }

                // Вычисляем среднее и применяем порог
                val average = sum / count
                val currentPixel = Color.red(pixels[index])

                // Если яркость пикселя меньше среднего минус порог, то это текст (черный),
                // иначе это фон (белый)
                outputPixels[index] = if (currentPixel < average - threshold) {
                    Color.BLACK
                } else {
                    Color.WHITE
                }
            }
        }

        // Сохраняем результат в битмап
        result.setPixels(outputPixels, 0, width, 0, 0, width, height)

        // Освобождаем ресурсы
        if (smoothed != source) {
            smoothed.recycle()
        }

        return result
    }

    /**
     * Сглаживает изображение для уменьшения шума
     */
    private fun smoothImage(bitmap: Bitmap): Bitmap {
        // Конвертируем в оттенки серого
        val grayBitmap = toGrayscale(bitmap)

        try {
            // Создаем выходной битмап
            val output = Bitmap.createBitmap(grayBitmap.width, grayBitmap.height, grayBitmap.config)

            // Создаем входное и выходное распределения для RenderScript
            val inputAllocation = Allocation.createFromBitmap(renderScript, grayBitmap)
            val outputAllocation = Allocation.createFromBitmap(renderScript, output)

            // Создаем скрипт для размытия
            val blurScript = ScriptIntrinsicBlur.create(renderScript, Element.U8_4(renderScript))

            // Настраиваем размытие (значения от 0 до 25, где 25 - максимальное размытие)
            blurScript.setRadius(1.5f)
            blurScript.setInput(inputAllocation)
            blurScript.forEach(outputAllocation)

            // Копируем результат обратно в битмап
            outputAllocation.copyTo(output)

            // Освобождаем ресурсы
            inputAllocation.destroy()
            outputAllocation.destroy()
            blurScript.destroy()

            // Освобождаем промежуточный битмап
            if (grayBitmap != bitmap) {
                grayBitmap.recycle()
            }

            return output
        } catch (e: Exception) {
            Timber.e(e, "Ошибка при сглаживании изображения")
            return grayBitmap
        }
    }

    /**
     * Преобразует изображение в оттенки серого
     */
    private fun toGrayscale(source: Bitmap): Bitmap {
        val width = source.width
        val height = source.height
        val result = Bitmap.createBitmap(width, height, source.config)

        val canvas = Canvas(result)
        val paint = Paint()
        val colorMatrix = ColorMatrix()
        colorMatrix.setSaturation(0f) // 0 = черно-белое
        paint.colorFilter = ColorMatrixColorFilter(colorMatrix)
        canvas.drawBitmap(source, 0f, 0f, paint)

        return result
    }

    /**
     * Создает эскиз изображения
     */
    suspend fun createThumbnail(uri: Uri, maxSize: Int = 300): Bitmap = withContext(Dispatchers.IO) {
        val contentResolver = context.contentResolver

        // Определяем размеры изображения
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(uri)?.use { inputStream ->
            BitmapFactory.decodeStream(inputStream, null, options)
        }

        // Вычисляем коэффициент масштабирования
        val width = options.outWidth
        val height = options.outHeight
        val maxDimension = max(width, height)
        val scale = if (maxDimension > maxSize) maxDimension / maxSize else 1

        // Загружаем изображение с масштабированием
        options.apply {
            inJustDecodeBounds = false
            inSampleSize = scale
        }

        val bitmap = contentResolver.openInputStream(uri)?.use { inputStream ->
            BitmapFactory.decodeStream(inputStream, null, options)
        } ?: throw IllegalArgumentException("Не удалось загрузить изображение")

        // Если размер изображения все еще больше нужного, масштабируем вручную
        val thumbnailWidth: Int
        val thumbnailHeight: Int

        if (bitmap.width > maxSize || bitmap.height > maxSize) {
            val aspectRatio = bitmap.width.toFloat() / bitmap.height.toFloat()
            if (bitmap.width > bitmap.height) {
                thumbnailWidth = maxSize
                thumbnailHeight = (maxSize / aspectRatio).roundToInt()
            } else {
                thumbnailHeight = maxSize
                thumbnailWidth = (maxSize * aspectRatio).roundToInt()
            }

            val scaledBitmap = Bitmap.createScaledBitmap(bitmap, thumbnailWidth, thumbnailHeight, true)
            bitmap.recycle()
            return@withContext scaledBitmap
        } else {
            return@withContext bitmap
        }
    }

    /**
     * Сохраняет изображение в файл JPEG с указанным качеством
     */
    suspend fun saveImageAsJpeg(bitmap: Bitmap, file: File, quality: Int = 85): Boolean = withContext(Dispatchers.IO) {
        try {
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            }
            return@withContext true
        } catch (e: Exception) {
            Timber.e(e, "Ошибка при сохранении изображения")
            return@withContext false
        }
    }

    /**
     * Поворачивает изображение на указанные градусы
     */
    fun rotateImage(bitmap: Bitmap, degrees: Float): Bitmap {
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    /**
     * Обрезает изображение до указанного прямоугольника
     */
    fun cropImage(bitmap: Bitmap, left: Int, top: Int, right: Int, bottom: Int): Bitmap {
        // Проверяем допустимость координат
        val validLeft = max(0, min(left, bitmap.width - 1))
        val validTop = max(0, min(top, bitmap.height - 1))
        val validRight = max(validLeft + 1, min(right, bitmap.width))
        val validBottom = max(validTop + 1, min(bottom, bitmap.height))

        // Вычисляем размеры
        val width = validRight - validLeft
        val height = validBottom - validTop

        // Обрезаем изображение
        return Bitmap.createBitmap(bitmap, validLeft, validTop, width, height)
    }

    /**
     * Сжимает изображение для отправки (уменьшает размер файла)
     */
    suspend fun compressForSharing(bitmap: Bitmap, maxSizeKb: Int = 1024): ByteArray = withContext(Dispatchers.IO) {
        val baos = ByteArrayOutputStream()
        var quality = 90

        // Сначала пробуем с хорошим качеством
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos)

        // Если размер все еще больше максимального, уменьшаем качество
        while (baos.size() > maxSizeKb * 1024 && quality > 10) {
            baos.reset()
            quality -= 10
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        }

        return@withContext baos.toByteArray()
    }
}