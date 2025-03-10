package com.example.docscanner.ai

import android.content.Context
import com.example.docscanner.BuildConfig
import com.example.docscanner.data.model.ExtractedField
import com.example.docscanner.enterprise.auth.EnterpriseAuthManager
import com.example.docscanner.network.ApiService
import com.example.docscanner.network.models.FieldExtractionRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import timber.log.Timber
import java.util.regex.Pattern
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Сервис для извлечения структурированных данных из документов
 */
@Singleton
class ContentExtractionService @Inject constructor(
    private val context: Context,
    private val apiService: ApiService,
    private val authManager: EnterpriseAuthManager,
    private val localAIModelManager: LocalAIModelManager
) {
    companion object {
        private const val MAX_TEXT_LENGTH = 10000 // Максимальная длина текста для API

        // Типы документов и их поля
        private val DOCUMENT_FIELD_TYPES = mapOf(
            "invoice" to listOf("number", "date", "amount", "vendor", "customer", "due_date", "items", "tax_amount", "payment_terms"),
            "contract" to listOf("number", "date", "parties", "subject", "term", "value", "obligations", "signature_date"),
            "act" to listOf("number", "date", "description", "amount", "performer", "customer"),
            "waybill" to listOf("number", "date", "sender", "recipient", "items", "quantity", "weight"),
            "application" to listOf("number", "date", "applicant", "recipient", "subject", "approval"),
            "certificate" to listOf("number", "date", "issued_to", "purpose", "validity"),
            "order" to listOf("number", "date", "authority", "subject", "effective_date"),
            "document" to listOf("number", "date", "title", "content")
        )
    }

    /**
     * Извлечение структурированных полей из документа
     */
    suspend fun extractFields(text: String, documentType: String): List<ExtractedField> = withContext(Dispatchers.IO) {
        val truncatedText = text.take(MAX_TEXT_LENGTH)
        val type = normalizeDocumentType(documentType)

        try {
            // Сначала пытаемся использовать API
            if (BuildConfig.USE_EXTRACTION_API) {
                try {
                    val apiFields = extractFieldsApi(truncatedText, type)
                    if (apiFields.isNotEmpty()) {
                        return@withContext apiFields
                    }
                } catch (e: Exception) {
                    Timber.e(e, "Ошибка извлечения полей через API")
                }
            }

            // В случае ошибки API или если API не используется, применяем локальные методы
            extractFieldsLocal(truncatedText, type)
        } catch (e: Exception) {
            Timber.e(e, "Ошибка при извлечении полей документа")
            emptyList<ExtractedField>()
        }
    }

    /**
     * Извлечение полей через API
     */
    private suspend fun extractFieldsApi(text: String, documentType: String): List<ExtractedField> {
        val fieldTypes = DOCUMENT_FIELD_TYPES[documentType] ?: DOCUMENT_FIELD_TYPES["document"] ?: emptyList()

        val request = FieldExtractionRequest(
            text = text,
            language = "ru",
            documentType = documentType,
            fieldTypes = fieldTypes
        )

        val token = authManager.getAuthToken()
        val response = if (token != null) {
            apiService.extractFields("Bearer $token", request)
        } else {
            apiService.extractFields(request)
        }

        if (!response.isSuccessful || response.body() == null) {
            throw HttpException(response)
        }

        return response.body()!!.fields.map { field ->
            ExtractedField(
                name = field.name,
                value = field.value,
                confidence = field.confidence,
                metadata = field.metadata
            )
        }
    }

    /**
     * Локальное извлечение полей
     */
    private fun extractFieldsLocal(text: String, documentType: String): List<ExtractedField> {
        val fields = mutableListOf<ExtractedField>()
        val lowerText = text.lowercase()

        // Определяем поля для извлечения на основе типа документа
        val fieldsToExtract = DOCUMENT_FIELD_TYPES[documentType] ?: DOCUMENT_FIELD_TYPES["document"] ?: emptyList()

        // Извлекаем общие поля для всех типов документов
        extractCommonFields(text, fields)

        // Извлекаем специфичные поля в зависимости от типа документа
        when (documentType) {
            "invoice" -> extractInvoiceFields(text, lowerText, fields)
            "contract" -> extractContractFields(text, lowerText, fields)
            "act" -> extractActFields(text, lowerText, fields)
            "waybill" -> extractWaybillFields(text, lowerText, fields)
            "application" -> extractApplicationFields(text, lowerText, fields)
            // Для других типов используем только общие поля
        }

        // Фильтруем результаты по запрошенным полям
        return fields.filter { fieldsToExtract.contains(it.name) }
    }

    /**
     * Извлечение общих полей, которые могут быть в любом документе
     */
    private fun extractCommonFields(text: String, fields: MutableList<ExtractedField>) {
        // Извлечение номера документа
        val numberPatterns = listOf(
            Pattern.compile("(?:№|N|номер)[:\\s]*(\\d+(?:[/\\-]\\d+)*)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("(?:договор|контракт|акт|счет)[\\s]+(?:№|N)\\s*(\\d+(?:[/\\-]\\d+)*)", Pattern.CASE_INSENSITIVE)
        )

        for (pattern in numberPatterns) {
            val matcher = pattern.matcher(text)
            if (matcher.find() && matcher.groupCount() >= 1) {
                fields.add(ExtractedField("number", matcher.group(1), 0.9f))
                break
            }
        }

        // Извлечение даты
        val datePatterns = listOf(
            Pattern.compile("от\\s*(\\d{1,2}[.]\\d{1,2}[.]\\d{2,4})", Pattern.CASE_INSENSITIVE),
            Pattern.compile("(?:дата|date)[:\\s]*(\\d{1,2}[.]\\d{1,2}[.]\\d{2,4})", Pattern.CASE_INSENSITIVE),
            Pattern.compile("(\\d{1,2}[.]\\d{1,2}[.]\\d{2,4})\\s*(?:г\\.?)?", Pattern.CASE_INSENSITIVE)
        )

        for (pattern in datePatterns) {
            val matcher = pattern.matcher(text)
            if (matcher.find() && matcher.groupCount() >= 1) {
                fields.add(ExtractedField("date", matcher.group(1), 0.85f))
                break
            }
        }

        // Извлечение организаций
        val orgPatterns = listOf(
            Pattern.compile("(?:ООО|ЗАО|ОАО|АО|ИП)\\s+[«\"]([^»\"]+)[»\"]", Pattern.CASE_INSENSITIVE),
            Pattern.compile("(?:общество с ограниченной ответственностью|закрытое акционерное общество|открытое акционерное общество)\\s+[«\"]?([^»\".]+)[»\"]?", Pattern.CASE_INSENSITIVE)
        )

        val orgs = mutableListOf<String>()
        for (pattern in orgPatterns) {
            val matcher = pattern.matcher(text)
            while (matcher.find() && matcher.groupCount() >= 1) {
                orgs.add(matcher.group(1).trim())
            }
        }

        if (orgs.size == 1) {
            fields.add(ExtractedField("organization", orgs[0], 0.8f))
        } else if (orgs.size >= 2) {
            fields.add(ExtractedField("vendor", orgs[0], 0.75f))
            fields.add(ExtractedField("customer", orgs[1], 0.75f))
        }

        // Извлечение ИНН/КПП
        val innPattern = Pattern.compile("ИНН[/\\s]*([\\d]{10,12})", Pattern.CASE_INSENSITIVE)
        val matcher = innPattern.matcher(text)
        if (matcher.find() && matcher.groupCount() >= 1) {
            fields.add(ExtractedField("inn", matcher.group(1), 0.95f))
        }

        val kppPattern = Pattern.compile("КПП[/\\s]*([\\d]{9})", Pattern.CASE_INSENSITIVE)
        val kppMatcher = kppPattern.matcher(text)
        if (kppMatcher.find() && kppMatcher.groupCount() >= 1) {
            fields.add(ExtractedField("kpp", kppMatcher.group(1), 0.95f))
        }
    }

    /**
     * Извлечение полей для счетов
     */
    private fun extractInvoiceFields(text: String, lowerText: String, fields: MutableList<ExtractedField>) {
        // Извлечение суммы
        val amountPatterns = listOf(
            Pattern.compile("(?:сумма|итого|всего|итого к оплате|на сумму)\\s*:?\\s*(\\d+[\\s\\d]*(?:[,.]\\d+)?)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("(?:общая стоимость)\\s*:?\\s*(\\d+[\\s\\d]*(?:[,.]\\d+)?)", Pattern.CASE_INSENSITIVE)
        )

        for (pattern in amountPatterns) {
            val matcher = pattern.matcher(text)
            if (matcher.find() && matcher.groupCount() >= 1) {
                val amount = matcher.group(1).replace("\\s".toRegex(), "")
                fields.add(ExtractedField("amount", amount, 0.8f))
                break
            }
        }

        // Извлечение срока оплаты
        val dueDatePatterns = listOf(
            Pattern.compile("(?:срок оплаты|оплатить до)\\s*:?\\s*(\\d{1,2}[.]\\d{1,2}[.]\\d{2,4})", Pattern.CASE_INSENSITIVE),
            Pattern.compile("(?:оплатить в течение|в течение)\\s*(\\d+)\\s*(?:календарных|рабочих|банковских)?\\s*дн", Pattern.CASE_INSENSITIVE)
        )

        for (pattern in dueDatePatterns) {
            val matcher = pattern.matcher(text)
            if (matcher.find() && matcher.groupCount() >= 1) {
                fields.add(ExtractedField("payment_terms", matcher.group(1), 0.7f))
                break
            }
        }

        // Извлечение налогов
        val taxPatterns = listOf(
            Pattern.compile("НДС\\s*(?:\\(|:|)\\s*(\\d+(?:[,.]\\d+)?)\\s*%?", Pattern.CASE_INSENSITIVE),
            Pattern.compile("НДС\\s*(?:в сумме|в размере|составляет)\\s*(\\d+[\\s\\d]*(?:[,.]\\d+)?)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("(?:в том числе НДС|включая НДС)\\s*:?\\s*(\\d+[\\s\\d]*(?:[,.]\\d+)?)", Pattern.CASE_INSENSITIVE)
        )

        for (pattern in taxPatterns) {
            val matcher = pattern.matcher(text)
            if (matcher.find() && matcher.groupCount() >= 1) {
                val taxAmount = matcher.group(1).replace("\\s".toRegex(), "")
                fields.add(ExtractedField("tax_amount", taxAmount, 0.75f))
                break
            }
        }
    }

    /**
     * Извлечение полей для договоров
     */
    private fun extractContractFields(text: String, lowerText: String, fields: MutableList<ExtractedField>) {
        // Извлечение предмета договора
        val subjectPatterns = listOf(
            Pattern.compile("(?:предмет\\s+договора|предмет\\s+контракта|предмет\\s+соглашения)\\s*:?\\s*([^\\n.]+(?:\\n[^\\n.]+)?)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("(?:1|1\\.1|I)\\s*\\.\\s*(?:предмет\\s+договора|предмет\\s+контракта)\\s*:?\\s*([^\\n.]+(?:\\n[^\\n.]+)?)", Pattern.CASE_INSENSITIVE)
        )

        for (pattern in subjectPatterns) {
            val matcher = pattern.matcher(text)
            if (matcher.find() && matcher.groupCount() >= 1) {
                fields.add(ExtractedField("subject", matcher.group(1).trim(), 0.7f))
                break
            }
        }

        // Извлечение срока действия
        val termPatterns = listOf(
            Pattern.compile("(?:срок\\s+действия\\s+(?:настоящего\\s+)?договора|договор\\s+действует)\\s*:?\\s*([^\\n.]+)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("(?:договор\\s+вступает\\s+в\\s+силу|контракт\\s+вступает\\s+в\\s+силу)\\s*[^\\n.]*\\s*и\\s+действует\\s*[^\\n.]*\\s*до\\s*([^\\n.]+)", Pattern.CASE_INSENSITIVE)
        )

        for (pattern in termPatterns) {
            val matcher = pattern.matcher(text)
            if (matcher.find() && matcher.groupCount() >= 1) {
                fields.add(ExtractedField("term", matcher.group(1).trim(), 0.65f))
                break
            }
        }

        // Извлечение стоимости/цены договора
        val valuePatterns = listOf(
            Pattern.compile("(?:цена\\s+договора|стоимость\\s+договора|общая\\s+стоимость|цена\\s+контракта)\\s*(?:составляет|:)?\\s*(\\d+[\\s\\d]*(?:[,.]\\d+)?)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("(?:на\\s+общую\\s+сумму|в\\s+размере)\\s*(\\d+[\\s\\d]*(?:[,.]\\d+)?)", Pattern.CASE_INSENSITIVE)
        )

        for (pattern in valuePatterns) {
            val matcher = pattern.matcher(text)
            if (matcher.find() && matcher.groupCount() >= 1) {
                val value = matcher.group(1).replace("\\s".toRegex(), "")
                fields.add(ExtractedField("value", value, 0.7f))
                break
            }
        }
    }

    /**
     * Извлечение полей для актов
     */
    private fun extractActFields(text: String, lowerText: String, fields: MutableList<ExtractedField>) {
        // Извлечение описания работ/услуг
        val descriptionPatterns = listOf(
            Pattern.compile("(?:выполнены\\s+следующие\\s+работы|оказаны\\s+следующие\\s+услуги)\\s*:?\\s*([^.]+(?:\\n[^.]+)?)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("(?:наименование\\s+работ\\s*\\(услуг\\))\\s*:?\\s*([^.]+(?:\\n[^.]+)?)", Pattern.CASE_INSENSITIVE)
        )

        for (pattern in descriptionPatterns) {
            val matcher = pattern.matcher(text)
            if (matcher.find() && matcher.groupCount() >= 1) {
                fields.add(ExtractedField("description", matcher.group(1).trim(), 0.7f))
                break
            }
        }

        // Извлечение сторон (исполнитель и заказчик)
        val performerPatterns = listOf(
            Pattern.compile("(?:исполнитель)\\s*:?\\s*([^\\n.]+)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("(?:подрядчик)\\s*:?\\s*([^\\n.]+)", Pattern.CASE_INSENSITIVE)
        )

        for (pattern in performerPatterns) {
            val matcher = pattern.matcher(text)
            if (matcher.find() && matcher.groupCount() >= 1) {
                fields.add(ExtractedField("performer", matcher.group(1).trim(), 0.7f))
                break
            }
        }

        val customerPatterns = listOf(
            Pattern.compile("(?:заказчик)\\s*:?\\s*([^\\n.]+)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("(?:покупатель)\\s*:?\\s*([^\\n.]+)", Pattern.CASE_INSENSITIVE)
        )

        for (pattern in customerPatterns) {
            val matcher = pattern.matcher(text)
            if (matcher.find() && matcher.groupCount() >= 1) {
                fields.add(ExtractedField("customer", matcher.group(1).trim(), 0.7f))
                break
            }
        }
    }

    /**
     * Извлечение полей для накладных
     */
    private fun extractWaybillFields(text: String, lowerText: String, fields: MutableList<ExtractedField>) {
        // Извлечение отправителя и получателя
        val senderPatterns = listOf(
            Pattern.compile("(?:грузоотправитель|отправитель)\\s*:?\\s*([^\\n.]+)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("(?:поставщик)\\s*:?\\s*([^\\n.]+)", Pattern.CASE_INSENSITIVE)
        )

        for (pattern in senderPatterns) {
            val matcher = pattern.matcher(text)
            if (matcher.find() && matcher.groupCount() >= 1) {
                fields.add(ExtractedField("sender", matcher.group(1).trim(), 0.7f))
                break
            }
        }

        val recipientPatterns = listOf(
            Pattern.compile("(?:грузополучатель|получатель)\\s*:?\\s*([^\\n.]+)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("(?:плательщик)\\s*:?\\s*([^\\n.]+)", Pattern.CASE_INSENSITIVE)
        )

        for (pattern in recipientPatterns) {
            val matcher = pattern.matcher(text)
            if (matcher.find() && matcher.groupCount() >= 1) {
                fields.add(ExtractedField("recipient", matcher.group(1).trim(), 0.7f))
                break
            }
        }

        // Извлечение информации о количестве
        val quantityPatterns = listOf(
            Pattern.compile("(?:всего\\s+мест|количество\\s+мест)\\s*:?\\s*(\\d+)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("(?:всего\\s+наименований|количество\\s+наименований)\\s*:?\\s*(\\d+)", Pattern.CASE_INSENSITIVE)
        )

        for (pattern in quantityPatterns) {
            val matcher = pattern.matcher(text)
            if (matcher.find() && matcher.groupCount() >= 1) {
                fields.add(ExtractedField("quantity", matcher.group(1), 0.7f))
                break
            }
        }

        // Извлечение информации о весе
        val weightPattern = Pattern.compile("(?:масса\\s+брутто|вес\\s+брутто|общий\\s+вес)\\s*:?\\s*(\\d+(?:[,.]\\d+)?)", Pattern.CASE_INSENSITIVE)
        val weightMatcher = weightPattern.matcher(text)
        if (weightMatcher.find() && weightMatcher.groupCount() >= 1) {
            fields.add(ExtractedField("weight", weightMatcher.group(1), 0.7f))
        }
    }

    /**
     * Извлечение полей для заявлений
     */
    private fun extractApplicationFields(text: String, lowerText: String, fields: MutableList<ExtractedField>) {
        // Извлечение заявителя
        val applicantPatterns = listOf(
            Pattern.compile("от\\s*:?\\s*([^\\n.]+)\\s*(?=\\n|$)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("(?:заявитель|от кого|податель)\\s*:?\\s*([^\\n.]+)", Pattern.CASE_INSENSITIVE)
        )

        for (pattern in applicantPatterns) {
            val matcher = pattern.matcher(text)
            if (matcher.find() && matcher.groupCount() >= 1) {
                fields.add(ExtractedField("applicant", matcher.group(1).trim(), 0.7f))
                break
            }
        }

        // Извлечение адресата
        val recipientPatterns = listOf(
            Pattern.compile("(?:кому|директору|руководителю|начальнику)\\s*:?\\s*([^\\n.]+)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("(?:в|на\\s+имя)\\s*:?\\s*([^\\n.]+)", Pattern.CASE_INSENSITIVE)
        )

        for (pattern in recipientPatterns) {
            val matcher = pattern.matcher(text)
            if (matcher.find() && matcher.groupCount() >= 1) {
                fields.add(ExtractedField("recipient", matcher.group(1).trim(), 0.7f))
                break
            }
        }

        // Извлечение темы/предмета заявления
        val subjectPattern = Pattern.compile("(?:заявление|прошение)\\s+(?:на|о|об)\\s+([^.]+)", Pattern.CASE_INSENSITIVE)
        val subjectMatcher = subjectPattern.matcher(text)
        if (subjectMatcher.find() && subjectMatcher.groupCount() >= 1) {
            fields.add(ExtractedField("subject", subjectMatcher.group(1).trim(), 0.7f))
        }
    }

    /**
     * Нормализация типа документа
     */
    private fun normalizeDocumentType(documentType: String): String {
        return when (documentType.lowercase()) {
            "счет", "invoice", "счет-фактура", "счёт" -> "invoice"
            "договор", "contract", "соглашение", "контракт" -> "contract"
            "акт", "act", "акт выполненных работ" -> "act"
            "накладная", "waybill", "товарная накладная", "тн", "ттн" -> "waybill"
            "заявление", "application", "прошение" -> "application"
            "справка", "certificate", "сертификат" -> "certificate"
            "приказ", "order", "распоряжение" -> "order"
            else -> "document"
        }
    }
}