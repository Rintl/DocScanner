package com.example.docscanner.ocr

import java.util.regex.Pattern
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Класс для классификации документов и извлечения ключевой информации
 */
@Singleton
class DocumentClassifier @Inject constructor() {

    companion object {
        // Категории документов и их ключевые слова
        private val DOCUMENT_CATEGORIES = mapOf(
            "Счет" to listOf(
                "счет", "invoice", "чек", "оплата", "сумма", "итого", "платеж", "квитанция",
                "оплатить", "счет-фактура", "инвойс", "стоимость", "цена", "счёт", "сч.",
                "счет №", "к оплате", "всего к оплате", "цена за ед.", "заказчик", "исполнитель",
                "товарный чек", "кассовый чек", "без НДС", "с НДС", "аванс", "предоплата"
            ),
            "Договор" to listOf(
                "договор", "контракт", "соглашение", "условия", "стороны", "обязательства",
                "подпись", "agreement", "contract", "доверенность", "предмет договора",
                "заключили", "настоящий договор", "юридический адрес", "договор №", "обязуется",
                "обязанности сторон", "ответственность сторон", "форс-мажор", "акцепт",
                "публичная оферта", "срок действия", "приложение к договору", "дополнительное соглашение"
            ),
            "Письмо" to listOf(
                "письмо", "email", "сообщение", "уведомление", "извещение", "обращение",
                "запрос", "ответ", "почта", "корреспонденция", "претензия", "исх. №", "вх. №",
                "уважаемый", "с уважением", "просим вас", "информируем вас", "в ответ на ваше",
                "гарантийное письмо", "деловое предложение", "приглашение", "заявление"
            ),
            "Чек" to listOf(
                "чек", "receipt", "кассовый", "фискальный", "возврат", "покупка", "товар",
                "продажа", "магазин", "штрих-код", "штрихкод", "скидка", "кассир", "кбт",
                "фн:", "фд:", "фп:", "инн:", "рн ккт:", "смена:", "кассовый чек", "итого:",
                "сумма:", "рубль", "руб", "копейка", "коп", "товарный", "сдача", "наличные", "карта"
            ),
            "Накладная" to listOf(
                "накладная", "товарная накладная", "расходная накладная", "приходная накладная",
                "торг-12", "товарно-транспортная", "ттн", "отгрузка", "поставка", "отправитель",
                "получатель", "груз", "товар", "количество мест", "вес", "брутто", "нетто",
                "упаковка", "наименование товара", "единица измерения", "номенклатура"
            ),
            "Акт" to listOf(
                "акт", "приема-передачи", "выполненных работ", "оказанных услуг", "сверки",
                "расхождений", "приемки", "осмотра", "инвентаризации", "списания", "утилизации",
                "работы", "услуги", "сдал", "принял", "исполнитель", "заказчик", "претензий не имею"
            ),
            "Справка" to listOf(
                "справка", "удостоверение", "certificate", "свидетельство", "подтверждение",
                "выписка", "заявление", "справка №", "выдана", "в том что", "настоящим удостоверяется",
                "действительна", "действительно", "дана", "подтверждается"
            )
        )

        // Нежелательные шаблоны для фильтрации
        private val UNWANTED_PATTERNS = listOf(
            "сканировано", "отсканировано", "scan", "scanned with",
            "камер", "camera", "сохранить", "сохранено", "save", "saved",
            "принтер", "printer", "печать", "printed",
            "doc scanner", "docscanner", "scanner app"
        )

        // Общие слова для фильтрации
        private val COMMON_WORDS = setOf(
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
            if (text.isBlank()) return "Документ"

            val lowerText = text.lowercase(Locale.getDefault())
            val scores = mutableMapOf<String, Int>()

            // Подсчитываем количество совпадений для каждой категории
            for ((category, keywords) in DOCUMENT_CATEGORIES) {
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
        fun extractKeywords(text: String, maxKeywords: Int = 10): String {
            if (text.isBlank()) return ""

            val lowerText = text.lowercase(Locale.getDefault())
            val foundKeywords = mutableSetOf<String>()

            // Проходим по всем категориям и их ключевым словам
            for ((_, keywords) in DOCUMENT_CATEGORIES) {
                for (keyword in keywords) {
                    if (lowerText.contains(keyword)) {
                        foundKeywords.add(keyword)
                    }
                }
            }

            // Добавляем частотные слова из текста
            val words = lowerText.split(Regex("\\s+|\\p{Punct}"))
                .filter { it.length > 3 } // отфильтровываем короткие слова
                .filter { it !in COMMON_WORDS } // отфильтровываем общие слова
                .filter { !hasUnwantedPattern(it) } // отфильтровываем нежелательные шаблоны

            val wordFreq = words.groupingBy { it }.eachCount()
            val sortedByFreq = wordFreq.entries.sortedByDescending { it.value }

            // Добавляем наиболее частые слова (но не больше указанного количества)
            sortedByFreq.take(maxKeywords - foundKeywords.size).forEach {
                if (foundKeywords.size < maxKeywords) {
                    foundKeywords.add(it.key)
                }
            }

            return foundKeywords.joinToString(", ")
        }

        /**
         * Проверяет наличие нежелательных шаблонов в слове
         */
        private fun hasUnwantedPattern(word: String): Boolean {
            for (pattern in UNWANTED_PATTERNS) {
                if (word.contains(pattern)) {
                    return true
                }
            }
            return false
        }

        /**
         * Подсчитывает количество вхождений подстроки в строку с учетом границ слов
         */
        private fun countOccurrences(text: String, subtext: String): Int {
            // Для начала проверяем на точное вхождение целого слова
            val regex = Regex("\\b$subtext\\b")
            val matches = regex.findAll(text)
            val exactMatches = matches.count() * 2 // даем больший вес точным совпадениям

            // Затем проверяем на вхождение как подстроки
            var index = 0
            var count = 0
            while (index != -1 && index < text.length) {
                index = text.indexOf(subtext, index)
                if (index != -1) {
                    count++
                    index += subtext.length
                }
            }

            return exactMatches + count
        }

        /**
         * Извлекает дату из документа
         */
        fun extractDate(text: String): String? {
            val datePatterns = listOf(
                Regex("\\b(\\d{1,2}[./-]\\d{1,2}[./-]\\d{4})\\b"), // 01.01.2023, 01/01/2023, 01-01-2023
                Regex("\\b(\\d{4}[./-]\\d{1,2}[./-]\\d{1,2})\\b"), // 2023.01.01, 2023/01/01, 2023-01-01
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
                Regex("(?:№|номер|н/н|No)\\s*(\\d+(?:[\\/-]\\d+)*)"),
                Regex("(?:счет|договор|контракт|заказ)\\s+(?:№|N|#)\\s*(\\d+(?:[\\/-]\\d+)*)", RegexOption.IGNORE_CASE),
                Regex("\\b(?:инвойс|invoice|order)\\s+(?:№|N|#)\\s*(\\d+(?:[\\/-]\\d+)*)", RegexOption.IGNORE_CASE),
                Regex("счет на оплату №?\\s*(\\d+(?:[\\/-]\\d+)*)", RegexOption.IGNORE_CASE),
                Regex("накладная №?\\s*(\\d+(?:[\\/-]\\d+)*)", RegexOption.IGNORE_CASE)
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
                Regex("\\b(\\d+(?:\\s\\d+)*(?:,\\d+)?(?:\\.\\d+)?)\\s*(?:руб(?:лей|ля)?|₽|р\\.|р|RUB)\\b"),
                Regex("\\b(\\d{1,3}(?:\\s\\d{3})+(?:,\\d+)?)\\s*(?:руб(?:лей)?|₽|рубл(?:ей|я)|RUB)\\b"),
                Regex("\\b(\\d+(?:,\\d+)?(?:\\.\\d+)?)\\s*(?:USD|\\$|€|EUR)\\b"),
                Regex("итого:?\\s*(\\d+(?:\\s\\d+)*(?:,\\d+)?(?:\\.\\d+)?)", RegexOption.IGNORE_CASE),
                Regex("всего:?\\s*(\\d+(?:\\s\\d+)*(?:,\\d+)?(?:\\.\\d+)?)", RegexOption.IGNORE_CASE),
                Regex("общая\\s+сумма:?\\s*(\\d+(?:\\s\\d+)*(?:,\\d+)?(?:\\.\\d+)?)", RegexOption.IGNORE_CASE),
                Regex("сумма(?:\\s+к\\s+оплате)?:?\\s*(\\d+(?:\\s\\d+)*(?:,\\d+)?(?:\\.\\d+)?)", RegexOption.IGNORE_CASE)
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

        /**
         * Извлекает название компании/организации
         */
        fun extractCompanyName(text: String): String? {
            val companyPatterns = listOf(
                Regex("(?:ООО|ЗАО|ОАО|АО|ИП)\\s+[«\"]([^»\"]+)[»\"]", RegexOption.IGNORE_CASE),
                Regex("(?:Общество с ограниченной ответственностью|Закрытое акционерное общество|Открытое акционерное общество|Акционерное общество|Индивидуальный предприниматель)\\s+[«\"]([^»\"]+)[»\"]", RegexOption.IGNORE_CASE),
                Regex("(?:поставщик|исполнитель|продавец|отправитель|получатель):\\s*(?:ООО|ЗАО|ОАО|АО|ИП)?\\s*[«\"]?([\\wа-яА-ЯёЁ\\s-]+)[»\"]?", RegexOption.IGNORE_CASE),
                Regex("наименование организации:?\\s*([\\wа-яА-ЯёЁ\\s-]+)", RegexOption.IGNORE_CASE)
            )

            for (pattern in companyPatterns) {
                val match = pattern.find(text)
                if (match != null) {
                    return if (match.groupValues.size > 1) match.groupValues[1].trim() else match.value.trim()
                }
            }

            return null
        }

        /**
         * Извлекает ИНН/КПП
         */
        fun extractInn(text: String): String? {
            val innKppPatterns = listOf(
                Regex("ИНН(?:/КПП)?:?\\s*(\\d{10}(?:/\\d{9})?)", RegexOption.IGNORE_CASE),
                Regex("ИНН\\s*(\\d{10,12})", RegexOption.IGNORE_CASE),
                Regex("ИНН[/:]?\\s*(\\d{10})[/:\\s]КПП[/:]?\\s*(\\d{9})", RegexOption.IGNORE_CASE)
            )

            for (pattern in innKppPatterns) {
                val match = pattern.find(text)
                if (match != null) {
                    return match.value.trim()
                }
            }

            return null
        }
    }
}