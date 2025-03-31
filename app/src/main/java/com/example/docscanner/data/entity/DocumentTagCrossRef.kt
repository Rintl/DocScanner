package com.example.docscanner.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import com.example.docscanner.data.room.entity.DocumentEntity
import com.example.docscanner.data.room.entity.TagEntity

/**
 * Класс для связи многие-ко-многим между документами и тегами.
 */
@Entity(
    tableName = "document_tag_cross_ref",
    primaryKeys = ["document_id", "tag_id"],
    foreignKeys = [
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["document_id"],
            onDelete = ForeignKey.CASCADE // Удаление документа удаляет все его связи с тегами
        ),
        ForeignKey(
            entity = TagEntity::class,
            parentColumns = ["id"],
            childColumns = ["tag_id"],
            onDelete = ForeignKey.CASCADE // Удаление тега удаляет все его связи с документами
        )
    ],
    indices = [
        Index("document_id"),
        Index("tag_id")
    ]
)
data class DocumentTagCrossRef(
    @ColumnInfo(name = "document_id")
    val documentId: Long,

    @ColumnInfo(name = "tag_id")
    val tagId: Long,

    @ColumnInfo(name = "added_at")
    val addedAt: Long = System.currentTimeMillis() // Время добавления тега к документу
)