package com.example.docscanner.data.room.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import data.entity.CategoryEntity
import java.util.Date

/**
 * Entity класс для хранения информации о документе в базе данных.
 */
@Entity(
    tableName = "documents",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.SET_DEFAULT // При удалении категории, устанавливаем категорию по умолчанию
        )
    ],
    indices = [
        Index("category_id"), // Индекс для быстрого поиска по категории
        Index("is_favorite"), // Индекс для быстрого поиска избранных документов
        Index("is_archived"), // Индекс для быстрого исключения архивных документов
        Index("date_created"), // Индекс для сортировки по дате
        Index("date_modified"), // Индекс для сортировки по дате изменения
        Index("document_number") // Индекс для поиска по номеру документа
    ]
)
data class DocumentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(name = "title")
    val title: String,

    @ColumnInfo(name = "category_id", defaultValue = "1") // ID категории "Документ" по умолчанию
    val categoryId: Long = 1,

    @ColumnInfo(name = "text_content")
    val textContent: String = "",

    @ColumnInfo(name = "image_path")
    val imagePath: String,

    @ColumnInfo(name = "date_created")
    val dateCreated: Date = Date(),

    @ColumnInfo(name = "date_modified")
    val dateModified: Date = Date(),

    @ColumnInfo(name = "keywords")
    val keywords: String = "",

    @ColumnInfo(name = "is_favorite", defaultValue = "0")
    val isFavorite: Boolean = false,

    @ColumnInfo(name = "is_archived", defaultValue = "0")
    val isArchived: Boolean = false,

    @ColumnInfo(name = "ocr_confidence")
    val ocrConfidence: Float = 0f,

    @ColumnInfo(name = "ocr_language")
    val ocrLanguage: String = "ru",

    @ColumnInfo(name = "file_size")
    val fileSize: Long = 0,

    @ColumnInfo(name = "thumbnail_path")
    val thumbnailPath: String = "",

    @ColumnInfo(name = "uuid")
    val uuid: String = java.util.UUID.randomUUID().toString(),

    // Дополнительные поля для бизнес-документов
    @ColumnInfo(name = "document_number")
    val documentNumber: String? = null,

    @ColumnInfo(name = "document_date")
    val documentDate: Date? = null,

    @ColumnInfo(name = "amount")
    val amount: Double? = null,

    @ColumnInfo(name = "vendor_name")
    val vendorName: String? = null,

    @ColumnInfo(name = "currency")
    val currency: String? = null,

    @ColumnInfo(name = "status")
    val status: String? = null,

    @ColumnInfo(name = "sync_status", defaultValue = "0")
    val syncStatus: Int = 0, // 0 - не синхронизирован, 1 - синхронизирован, 2 - ожидает синхронизации

    @ColumnInfo(name = "validation_status", defaultValue = "0")
    val validationStatus: Int = 0 // 0 - не проверено, 1 - проверено, 2 - требует проверки
)