package com.example.docscanner.data.models

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Relation
import com.example.docscanner.data.entities.CategoryEntity
import com.example.docscanner.data.entities.DocumentEntity
import java.util.Date

/**
 * Класс для получения документа вместе с его категорией
 */
data class DocumentWithCategory(
    @Embedded val document: DocumentEntity,

    @ColumnInfo(name = "category_name")
    val categoryName: String,

    @ColumnInfo(name = "category_color")
    val categoryColor: String
)

/**
 * Класс для получения документа с тегами
 */
data class DocumentWithTags(
    @Embedded val document: DocumentEntity,

    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = androidx.room.Junction(
            value = com.example.docscanner.data.entities.DocumentTagCrossRef::class,
            parentColumn = "document_id",
            entityColumn = "tag_id"
        )
    )
    val tags: List<com.example.docscanner.data.entities.TagEntity>
)

/**
 * Класс для полной информации о документе, включая категорию и теги
 */
data class DocumentFull(
    val id: Long,
    val title: String,
    val categoryId: Long,
    val categoryName: String,
    val categoryColor: String,
    val textContent: String?,
    val imagePath: String,
    val date: Date,
    val dateModified: Date,
    val keywords: String?,
    val isFavorite: Boolean,
    val isArchived: Boolean,
    val tags: List<com.example.docscanner.data.entities.TagEntity>
)

/**
 * Модель для отображения документа в UI
 */
data class DocumentUiModel(
    val id: Long,
    val title: String,
    val category: String,
    val textContent: String,
    val imagePath: String,
    val date: String,
    val dateModified: String,
    val keywords: String,
    val isFavorite: Boolean,
    val isArchived: Boolean,
    val categoryColor: String,
    val tags: List<String> = emptyList()
)