package com.example.docscanner.utils

import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Утилита для классификации документов и извлечения ключевых слов
 */
@Singleton
class Classifier @Inject constructor() {
    companion object {
        // Категории документов
        private val categories = mapOf(
            "Счет" to listOf(
                "счет", "invoice", "чек", "оплата", "сумма", "итого", "платеж", "квитанция",
                "оплатить", "счет-фактура", "инвойс", "стоимость", "цена", "счёт", "сч.",
                "счет №", "к оплате", "всего к оплате", "цена за ед.", "заказчик", "исполнитель"
            ),
            "Договор" to listOf(
                "договор", "контракт", "соглашение", "условия", "стороны", "обязательства",
                "подпись", "agreement", "contract", "доверенность", "предмет договора",
                "заключили", "настоящий договор", "юридический адрес", "договор №", "обязуется",
                "обязанности сторон", "ответственность сторон", "форс-мажор"
            ),
            "Письмо" to listOf(
                "письмо", "email", "сообщение", "уведомление", "извещение", "обращение",
                "запрос", "ответ", "почта", "корреспонденция", "претензия", "исх. №", "вх. №",
                "уважаемый", "с уважением", "просим вас", "информируем вас", "в ответ на ваше"
            ),
            "Чек" to listOf(
                "чек", "receipt", "кассовый", "фискальный", "возврат", "покупка", "товар",
                "продажа", "магазин", "штрих-код", "штрихкод", "скидка", "кассир", "кбт",
                "фн:", "фд:", "фп:", "инн:", "рн ккт:", "смена:", "кассовый чек", "итого:"
            ),
            "Справка" to listOf(
                "справка", "certificate", "удостоверение", "подтверждение", "выписка",
                "документ", "заявление", "справка №", "выдана", "в том что", "настоящим удостоверяется",
                "действительна", "действительно", "дана", "подтверждается"
            )
        )

        // Список общих слов для фильтрации
        private val commonWords = setOf(
            "этот", "который", "такой", "свой", "весь", "наш", "самый", "мой", "кто", "что",
            "быть", "весь", "этот", "один", "как", "при", "или", "без", "для", "она", "оно",
            "они", "его", "него", "ему", "нему", "него", "ней", "нее", "нею", "них", "ними",
            "когда", "где", "там", "тут", "тогда", "потом", "также", "чтобы", "даже", "the",
            "and", "для", "this", "that", "with", "from", "как", "все", "всех", "всем"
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

        /**
         * Извлекает дату из документа (если имеется)
         */
        fun extractDate(text: String): String? {
            // Проверяем различные форматы дат
            val datePatterns = listOf(
                Regex("\\b(\\d{2}[./-]\\d{2}[./-]\\d{4})\\b"), // 01.01.2023, 01/01/2023, 01-01-2023
                Regex("\\b(\\d{4}[./-]\\d{2}[./-]\\d{2})\\b"), // 2023.01.01, 2023/01/01, 2023-01-01
                Regex("\\b(\\d{1,2}\\s+(?:января|февраля|марта|апреля|мая|июня|июля|августа|сентября|октября|ноября|декабря)\\s+\\d{4})\\b", RegexOption.IGNORE_CASE) // 1 января 2023
            )

            for (pattern in datePatterns) {
                val match = pattern.find(text)
                if (match != null) {
                    return match.value
                }
            }

            return null
        }

        /**
         * Извлекает номер документа
         */
        fun extractDocumentNumber(text: String): String? {
            val numberPatterns = listOf(
                Regex("(?:№|номер|н/н)\\s*(\\d+(?:[\\/-]\\d+)*)"),
                Regex("(?:счет|договор|контракт|заказ)\\s+(?:№|N|#)\\s*(\\d+(?:[\\/-]\\d+)*)", RegexOption.IGNORE_CASE),
                Regex("\\b(?:инвойс|invoice|order)\\s+(?:№|N|#)\\s*(\\d+(?:[\\/-]\\d+)*)", RegexOption.IGNORE_CASE)
            )

            for (pattern in numberPatterns) {
                val match = pattern.find(text)
                if (match != null) {
                    return if (match.groupValues.size > 1) match.groupValues[1] else match.value
                }
            }

            return null
        }

        /**
         * Извлекает суммы денег из документа
         */
        fun extractMoneyAmounts(text: String): List<String> {
            val moneyPatterns = listOf(
                Regex("\\b(\\d+(?:,\\d+)?(?:\\.\\d+)?)\\s*(?:руб(?:лей)?|₽|RUB)\\b"),
                Regex("\\b(\\d{1,3}(?:\\s\\d{3})+(?:,\\d+)?)\\s*(?:руб(?:лей)?|₽|RUB)\\b"),
                Regex("\\b(\\d+(?:,\\d+)?(?:\\.\\d+)?)\\s*(?:USD|\\$|€|EUR)\\b"),
                Regex("итого:?\\s*(\\d+(?:,\\d+)?(?:\\.\\d+)?)", RegexOption.IGNORE_CASE),
                Regex("всего:?\\s*(\\d+(?:,\\d+)?(?:\\.\\d+)?)", RegexOption.IGNORE_CASE),
                Regex("общая\\s+сумма:?\\s*(\\d+(?:,\\d+)?(?:\\.\\d+)?)", RegexOption.IGNORE_CASE)
            )

            val results = mutableListOf<String>()

            for (pattern in moneyPatterns) {
                val matches = pattern.findAll(text)
                matches.forEach { match ->
                    results.add(match.value.trim())
                }
            }

            return results.distinct()
        }
    }
}