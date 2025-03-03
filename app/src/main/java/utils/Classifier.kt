package com.example.docscanner.utils

import java.util.*

object Classifier {
    // Категории документов
    private val categories = mapOf(
        "Счет" to listOf(
            "счет", "invoice", "чек", "оплата", "сумма", "итого", "платеж", "квитанция",
            "оплатить", "счет-фактура", "инвойс", "стоимость", "цена", "счёт", "сч."
        ),
        "Договор" to listOf(
            "договор", "контракт", "соглашение", "условия", "стороны", "обязательства",
            "подпись", "agreement", "contract", "доверенность"
        ),
        "Письмо" to listOf(
            "письмо", "email", "сообщение", "уведомление", "извещение", "обращение",
            "запрос", "ответ", "почта", "корреспонденция", "претензия"
        ),
        "Чек" to listOf(
            "чек", "receipt", "кассовый", "фискальный", "возврат", "покупка", "товар",
            "продажа", "магазин", "штрих-код", "штрихкод", "скидка", "кассир", "кбт"
        ),
        "Справка" to listOf(
            "справка", "certificate", "удостоверение", "подтверждение", "выписка",
            "документ", "заявление"
        )
    )

    /**
     * Классифицирует документ по его тексту
     */
    fun classifyDocument(text: String): String {
        if (text.isBlank()) return "Пустой документ"

        val lowerText = text.lowercase(Locale.getDefault())
        val scores = mutableMapOf<String, Int>()

        // Подсчитываем количество совпадений для каждой категории
        for ((category, keywords) in categories) {
            var score = 0
            for (keyword in keywords) {
                val count = countOccurrences(lowerText, keyword)
                score += count
            }
            scores[category] = score
        }

        // Находим категорию с максимальным счетом
        val maxEntry = scores.maxByOrNull { it.value }

        // Если нашли какую-то категорию с положительным счетом, возвращаем ее
        if (maxEntry != null && maxEntry.value > 0) {
            return maxEntry.key
        }

        // Иначе просто "Документ"
        return "Документ"
    }

    /**
     * Извлекает ключевые слова из текста документа
     */
    fun extractKeywords(text: String): String {
        if (text.isBlank()) return ""

        val lowerText = text.lowercase(Locale.getDefault())
        val foundKeywords = mutableSetOf<String>()

        // Проходим по всем категориям и их ключевым словам
        for ((_, keywords) in categories) {
            for (keyword in keywords) {
                if (lowerText.contains(keyword)) {
                    foundKeywords.add(keyword)
                }
            }
        }

        // Добавляем частотные слова из текста
        val words = lowerText.split(Regex("\\s+|\\p{Punct}"))
            .filter { it.length > 3 } // отфильтровываем короткие слова
            .filter { it !in commonWords } // отфильтровываем общие слова

        val wordFreq = words.groupingBy { it }.eachCount()
        val sortedByFreq = wordFreq.entries.sortedByDescending { it.value }

        // Добавляем 5 наиболее частых слов
        sortedByFreq.take(5).forEach { foundKeywords.add(it.key) }

        return foundKeywords.joinToString(", ")
    }

    /**
     * Подсчитывает количество вхождений подстроки в строку
     */
    private fun countOccurrences(text: String, subtext: String): Int {
        // Для начала проверяем на точное вхождение целого слова
        val regex = Regex("\\b$subtext\\b")
        val matches = regex.findAll(text)
        val exactMatches = matches.count() * 2 // даем больший вес точным совпадениям

        // Затем проверяем на вхождение как подстроки
        var index = 0
        var count = 0
        while (index != -1) {
            index = text.indexOf(subtext, index)
            if (index != -1) {
                count++
                index += subtext.length
            }
        }

        return exactMatches + count
    }

    // Список общих слов в русском языке
    private val commonWords = setOf(
        "этот", "который", "такой", "свой", "весь", "наш", "самый", "мой", "кто", "что",
        "быть", "весь", "этот", "один", "как", "при", "или", "без", "для", "она", "оно",
        "они", "его", "него", "ему", "нему", "него", "ней", "нее", "нею", "них", "ними",
        "когда", "где", "там", "тут", "тогда", "потом", "также", "чтобы", "даже"
    )
}