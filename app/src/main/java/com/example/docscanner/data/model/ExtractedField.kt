package com.example.docscanner.data.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/**
 * Модель для хранения извлеченных из документа структурированных полей
 */
@Parcelize
data class ExtractedField(
    val name: String,               // Имя поля (например, "date", "number", "amount")
    val value: String,              // Значение поля
    val confidence: Float = 0f,     // Уверенность в правильности извлечения (0.0 - 1.0)
    val boundingBox: List<Float>? = null, // Координаты поля на изображении [x1, y1, x2, y2]
    val metadata: Map<String, String>? = null // Дополнительные метаданные
) : Parcelable {

    /**
     * Получает форматированное представление поля
     */
    fun getDisplayName(): String {
        return when (name) {
            "number" -> "Номер"
            "date" -> "Дата"
            "amount" -> "Сумма"
            "vendor" -> "Поставщик"
            "customer" -> "Клиент"
            "due_date" -> "Срок оплаты"
            "tax_amount" -> "НДС"
            "payment_terms" -> "Условия оплаты"
            "inn" -> "ИНН"
            "kpp" -> "КПП"
            "organization" -> "Организация"
            "subject" -> "Предмет"
            "term" -> "Срок действия"
            "value" -> "Стоимость"
            "description" -> "Описание"
            "performer" -> "Исполнитель"
            "sender" -> "Отправитель"
            "recipient" -> "Получатель"
            "quantity" -> "Количество"
            "weight" -> "Вес"
            "applicant" -> "Заявитель"
            "approval" -> "Одобрено"
            "issued_to" -> "Выдан"
            "purpose" -> "Назначение"
            "validity" -> "Срок действия"
            "authority" -> "Выдавший орган"
            "effective_date" -> "Дата вступления в силу"
            "title" -> "Заголовок"
            "content" -> "Содержание"
            else -> name.replaceFirstChar { it.uppercase() }
        }
    }

    /**
     * Получает форматированное значение поля
     */
    fun getFormattedValue(): String {
        return when (name) {
            "amount", "value", "tax_amount" -> formatCurrency(value)
            "date", "due_date" -> formatDate(value)
            else -> value
        }
    }

    /**
     * Форматирует значение как валюту
     */
    private fun formatCurrency(value: String): String {
        return try {
            // Попытка отформатировать строку как число с разделителями
            val number = value.replace(" ", "").replace(",", ".")
            val amount = number.toDoubleOrNull() ?: return value

            String.format("%,.2f ₽", amount)
        } catch (e: Exception) {
            value
        }
    }

    /**
     * Форматирует значение как дату
     */
    private fun formatDate(value: String): String {
        // Определяем формат даты и форматируем
        return try {
            val dateParts = value.split(Regex("[./-]"))
            if (dateParts.size == 3) {
                val day = dateParts[0].padStart(2, '0')
                val month = dateParts[1].padStart(2, '0')
                val year = if (dateParts[2].length <= 2) "20${dateParts[2]}" else dateParts[2]

                "$day.$month.$year"
            } else {
                value
            }
        } catch (e: Exception) {
            value
        }
    }
}