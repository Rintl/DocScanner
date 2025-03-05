package com.example.docscanner.data.room.relation

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation
import com.example.docscanner.data.room.entity.CategoryEntity
import com.example.docscanner.data.room.entity.DocumentEntity
import com.example.docscanner.data.room.entity.DocumentTagCrossRef
import com.example.docscanner.data.room.entity.TagEntity

/**
 * Документ с информацией о его категории
 */
data class DocumentWithCategory(
    @Embedded val document: DocumentEntity,

    @Relation(
        parentColumn = "category_id",
        entityColumn = "id"
    )
    val category: CategoryEntity
)

/**
 * Документ с его тегами
 */
data class DocumentWithTags(
    @Embedded val document: DocumentEntity,

    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = DocumentTagCrossRef::class,
            parentColumn = "document_id",
            entityColumn = "tag_id"
        )
    )
    val tags: List<TagEntity>
)

/**
 * Категория с ее документами
 */
data class CategoryWithDocuments(
    @Embedded val category: CategoryEntity,

    @Relation(
        parentColumn = "id",
        entityColumn = "category_id"
    )
    val documents: List<DocumentEntity>
)

/**
 * Тег с документами, к которым он прикреплен
 */
data class TagWithDocuments(
    @Embedded val tag: TagEntity,

    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = DocumentTagCrossRef::class,
            parentColumn = "tag_id",
            entityColumn = "document_id"
        )
    )
    val documents: List<DocumentEntity>
)

/**
 * Полная информация о документе, включая категорию и теги
 */
data class FullDocumentInfo(
    @Embedded val document: DocumentEntity,

    @Relation(
        parentColumn = "category_id",
        entityColumn = "id"
    )
    val category: CategoryEntity,

    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = DocumentTagCrossRef::class,
            parentColumn = "document_id",
            entityColumn = "tag_id"
        )
    )
    val tags: List<TagEntity>
)