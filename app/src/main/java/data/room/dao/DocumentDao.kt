package com.example.docscanner.data.room.dao

import androidx.lifecycle.LiveData
import androidx.room.*
import com.example.docscanner.data.room.entity.DocumentEntity
import com.example.docscanner.data.room.relation.DocumentWithCategory
import com.example.docscanner.data.room.relation.DocumentWithTags
import kotlinx.coroutines.flow.Flow

/**
 * DAO для работы с документами в базе данных.
 */
@Dao
interface DocumentDao {

    /**
     * Получить все документы (не архивированные).
     */
    @Query("SELECT * FROM documents WHERE is_archived = 0 ORDER BY date_modified DESC")
    fun getAllDocuments(): Flow<List<DocumentEntity>>

    /**
     * Получить документ по ID.
     */
    @Query("SELECT * FROM documents WHERE id = :documentId")
    suspend fun getDocumentById(documentId: Long): DocumentEntity?

    /**
     * Получить документ по UUID.
     */
    @Query("SELECT * FROM documents WHERE uuid = :uuid")
    suspend fun getDocumentByUuid(uuid: String): DocumentEntity?

    /**
     * Получить документы определенной категории.
     */
    @Query("SELECT * FROM documents WHERE category_id = :categoryId AND is_archived = 0 ORDER BY date_modified DESC")
    fun getDocumentsByCategory(categoryId: Long): Flow<List<DocumentEntity>>

    /**
     * Получить избранные документы.
     */
    @Query("SELECT * FROM documents WHERE is_favorite = 1 AND is_archived = 0 ORDER BY date_modified DESC")
    fun getFavoriteDocuments(): Flow<List<DocumentEntity>>

    /**
     * Получить последние документы.
     */
    @Query("SELECT * FROM documents WHERE is_archived = 0 ORDER BY date_modified DESC LIMIT :limit")
    fun getRecentDocuments(limit: Int = 10): Flow<List<DocumentEntity>>

    /**
     * Получить архивированные документы.
     */
    @Query("SELECT * FROM documents WHERE is_archived = 1 ORDER BY date_modified DESC")
    fun getArchivedDocuments(): Flow<List<DocumentEntity>>

    /**
     * Поиск документов по тексту.
     */
    @Query(
        """
        SELECT d.* FROM documents d
        WHERE d.is_archived = 0 AND
        (d.title LIKE '%' || :query || '%' OR
         d.text_content LIKE '%' || :query || '%' OR
         d.keywords LIKE '%' || :query || '%')
        ORDER BY 
        CASE WHEN :sortBy = 'title' THEN d.title ELSE NULL END COLLATE NOCASE ASC,
        CASE WHEN :sortBy = 'date' THEN d.date_modified ELSE NULL END DESC
        """
    )
    fun searchDocuments(query: String, sortBy: String = "date"): Flow<List<DocumentEntity>>

    /**
     * Расширенный поиск документов с фильтрами.
     * @param query поисковый запрос
     * @param categoryId ID категории (null для всех категорий)
     * @param isFavoriteOnly искать только в избранных
     * @param fromDate начальная дата (timestamp)
     * @param toDate конечная дата (timestamp)
     * @param sortBy поле сортировки ('title', 'date', 'category')
     * @param sortDirection направление сортировки ('ASC', 'DESC')
     */
    @RawQuery(observedEntities = [DocumentEntity::class])
    fun advancedSearchDocuments(query: androidx.sqlite.db.SupportSQLiteQuery): Flow<List<DocumentEntity>>

    /**
     * Получить документ с подробной информацией о категории.
     */
    @Transaction
    @Query("SELECT * FROM documents WHERE id = :documentId")
    suspend fun getDocumentWithCategory(documentId: Long): DocumentWithCategory?

    /**
     * Получить документ с его тегами.
     */
    @Transaction
    @Query("SELECT * FROM documents WHERE id = :documentId")
    suspend fun getDocumentWithTags(documentId: Long): DocumentWithTags?

    /**
     * Вставить новый документ.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocument(document: DocumentEntity): Long

    /**
     * Обновить документ.
     */
    @Update
    suspend fun updateDocument(document: DocumentEntity): Int

    /**
     * Удалить документ.
     */
    @Delete
    suspend fun deleteDocument(document: DocumentEntity): Int

    /**
     * Удалить документ по ID.
     */
    @Query("DELETE FROM documents WHERE id = :documentId")
    suspend fun deleteDocumentById(documentId: Long): Int

    /**
     * Установить флаг избранного для документа.
     */
    @Query("UPDATE documents SET is_favorite = :isFavorite, date_modified = :timestamp WHERE id = :documentId")
    suspend fun setFavorite(documentId: Long, isFavorite: Boolean, timestamp: Long = System.currentTimeMillis()): Int

    /**
     * Архивировать/разархивировать документ.
     */
    @Query("UPDATE documents SET is_archived = :isArchived, date_modified = :timestamp WHERE id = :documentId")
    suspend fun setArchived(documentId: Long, isArchived: Boolean, timestamp: Long = System.currentTimeMillis()): Int

    /**
     * Обновить название документа.
     */
    @Query("UPDATE documents SET title = :newTitle, date_modified = :timestamp WHERE id = :documentId")
    suspend fun updateTitle(documentId: Long, newTitle: String, timestamp: Long = System.currentTimeMillis()): Int

    /**
     * Обновить категорию документа.
     */
    @Query("UPDATE documents SET category_id = :categoryId, date_modified = :timestamp WHERE id = :documentId")
    suspend fun updateCategory(documentId: Long, categoryId: Long, timestamp: Long = System.currentTimeMillis()): Int

    /**
     * Получить общее количество документов.
     */
    @Query("SELECT COUNT(*) FROM documents WHERE is_archived = 0")
    fun getDocumentCount(): Flow<Int>

    /**
     * Получить размер всех файлов документов в байтах.
     */
    @Query("SELECT SUM(file_size) FROM documents WHERE is_archived = 0")
    suspend fun getTotalStorageUsed(): Long?

    /**
     * Очистить базу данных от удаленных файлов.
     * Удаляет записи о документах, файлы которых больше не существуют по указанному пути.
     * @return количество удаленных записей
     */
    @Query("DELETE FROM documents WHERE NOT EXISTS (SELECT 1 FROM documents d WHERE d.image_path = documents.image_path LIMIT 1)")
    suspend fun cleanupDeletedFiles(): Int

    /**
     * Подсчитать количество документов по категориям.
     * @return Map с ID категории и количеством документов
     */
    @Query("SELECT category_id, COUNT(*) as count FROM documents WHERE is_archived = 0 GROUP BY category_id")
    suspend fun getDocumentCountByCategory(): Map<Long, Int>
}