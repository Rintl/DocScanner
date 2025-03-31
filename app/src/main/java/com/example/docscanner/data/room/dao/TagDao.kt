package com.example.docscanner.data.room.dao

import androidx.room.*
import com.example.docscanner.data.entity.DocumentTagCrossRef
import com.example.docscanner.data.room.entity.DocumentEntity
import com.example.docscanner.data.room.entity.TagEntity
import com.example.docscanner.data.room.relation.TagWithDocuments
import kotlinx.coroutines.flow.Flow

/**
 * DAO для работы с тегами документов в базе данных.
 */
@Dao
interface TagDao {

    /**
     * Получить все теги.
     */
    @Query("SELECT * FROM tags ORDER BY name ASC")
    fun getAllTags(): Flow<List<TagEntity>>

    /**
     * Получить популярные теги, отсортированные по частоте использования.
     */
    @Query("SELECT * FROM tags ORDER BY usage_count DESC LIMIT :limit")
    fun getPopularTags(limit: Int = 10): Flow<List<TagEntity>>

    /**
     * Получить тег по ID.
     */
    @Query("SELECT * FROM tags WHERE id = :tagId")
    suspend fun getTagById(tagId: Long): TagEntity?

    /**
     * Получить тег по имени.
     */
    @Query("SELECT * FROM tags WHERE name = :name")
    suspend fun getTagByName(name: String): TagEntity?

    /**
     * Получить теги для документа.
     */
    @Query(
        """
        SELECT t.* FROM tags t
        JOIN document_tag_cross_ref dt ON t.id = dt.tag_id
        WHERE dt.document_id = :documentId
        ORDER BY t.name ASC
        """
    )
    fun getTagsForDocument(documentId: Long): Flow<List<TagEntity>>

    /**
     * Получить тег с документами.
     */
    @Transaction
    @Query("SELECT * FROM tags WHERE id = :tagId")
    suspend fun getTagWithDocuments(tagId: Long): TagWithDocuments?

    /**
     * Создать новый тег.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTag(tag: TagEntity): Long

    /**
     * Обновить тег.
     */
    @Update
    suspend fun updateTag(tag: TagEntity): Int

    /**
     * Удалить тег.
     */
    @Delete
    suspend fun deleteTag(tag: TagEntity): Int

    /**
     * Создать связь между документом и тегом.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addTagToDocument(documentTagCrossRef: DocumentTagCrossRef)

    /**
     * Удалить связь между документом и тегом.
     */
    @Delete
    suspend fun removeTagFromDocument(documentTagCrossRef: DocumentTagCrossRef): Int

    /**
     * Удалить все теги документа.
     */
    @Query("DELETE FROM document_tag_cross_ref WHERE document_id = :documentId")
    suspend fun removeAllTagsFromDocument(documentId: Long): Int

    /**
     * Получить документы с определенным тегом.
     */
    @Query(
        """
        SELECT d.* FROM documents d
        JOIN document_tag_cross_ref dt ON d.id = dt.document_id
        WHERE dt.tag_id = :tagId AND d.is_archived = 0
        ORDER BY d.date_modified DESC
        """
    )
    fun getDocumentsWithTag(tagId: Long): Flow<List<DocumentEntity>>

    /**
     * Увеличить счетчик использования тега.
     */
    @Query("UPDATE tags SET usage_count = usage_count + 1 WHERE id = :tagId")
    suspend fun incrementTagUsage(tagId: Long): Int

    /**
     * Обновить цвет тега.
     */
    @Query("UPDATE tags SET color = :color WHERE id = :tagId")
    suspend fun updateTagColor(tagId: Long, color: String): Int

    /**
     * Проверить существует ли тег с таким именем.
     */
    @Query("SELECT EXISTS(SELECT 1 FROM tags WHERE name = :name LIMIT 1)")
    suspend fun isTagExists(name: String): Boolean

    /**
     * Получить количество документов с тегом.
     */
    @Query("SELECT COUNT(*) FROM document_tag_cross_ref WHERE tag_id = :tagId")
    suspend fun getTagUsageCount(tagId: Long): Int

    /**
     * Создать теги из ключевых слов и связать с документом.
     * @param documentId ID документа
     * @param keywords Ключевые слова, разделенные запятыми
     */
    @Transaction
    suspend fun createTagsFromKeywords(documentId: Long, keywords: String) {
        // Разделение ключевых слов и обработка каждого
        keywords.split(",", ";").map { it.trim() }.filter { it.isNotEmpty() }.forEach { keyword ->
            var tagId: Long

            // Проверяем существует ли тег с таким именем
            val existingTag = getTagByName(keyword)
            if (existingTag != null) {
                tagId = existingTag.id
                incrementTagUsage(tagId) // Увеличиваем счетчик использования
            } else {
                // Создаем новый тег
                val newTag = TagEntity(name = keyword)
                tagId = insertTag(newTag)
            }

            // Связываем тег с документом
            val crossRef = DocumentTagCrossRef(documentId = documentId, tagId = tagId)
            addTagToDocument(crossRef)
        }
    }
}