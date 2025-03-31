package com.example.docscanner.data.room.dao

import androidx.room.*
import androidx.sqlite.db.SupportSQLiteQuery
import com.example.docscanner.data.room.entity.DocumentEntity
import com.example.docscanner.data.room.relation.DocumentWithCategory
import com.example.docscanner.data.room.relation.DocumentWithTags
import com.example.docscanner.data.room.relation.FullDocumentInfo
import kotlinx.coroutines.flow.Flow
import java.util.Date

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
     * Получить несинхронизированные документы.
     */
    @Query("SELECT * FROM documents WHERE sync_status = 0 ORDER BY date_modified DESC")
    fun getUnsyncedDocuments(): Flow<List<DocumentEntity>>

    /**
     * Получить документы, требующие проверки.
     */
    @Query("SELECT * FROM documents WHERE validation_status = 2 ORDER BY date_modified DESC")
    fun getDocumentsRequiringValidation(): Flow<List<DocumentEntity>>

    /**
     * Поиск документов по тексту.
     */
    @Query(
        """
        SELECT d.* FROM documents d
        WHERE d.is_archived = 0 AND
        (d.title LIKE '%' || :query || '%' OR
         d.text_content LIKE '%' || :query || '%' OR
         d.keywords LIKE '%' || :query || '%' OR
         d.document_number LIKE '%' || :query || '%' OR
         d.vendor_name LIKE '%' || :query || '%')
        ORDER BY 
        CASE WHEN :sortBy = 'title' THEN d.title ELSE NULL END COLLATE NOCASE ASC,
        CASE WHEN :sortBy = 'date' THEN d.date_modified ELSE NULL END DESC
        """
    )
    fun searchDocuments(query: String, sortBy: String = "date"): Flow<List<DocumentEntity>>

    /**
     * Расширенный поиск документов с фильтрами.
     */
    @RawQuery(observedEntities = [DocumentEntity::class])
    fun advancedSearchDocuments(query: SupportSQLiteQuery): Flow<List<DocumentEntity>>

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
     * Полная информация о документе
     */
    @Transaction
    @Query("SELECT * FROM documents WHERE id = :documentId")
    suspend fun getFullDocumentInfo(documentId: Long): FullDocumentInfo?

    /**
     * Вставить новый документ.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocument(document: DocumentEntity): Long

    /**
     * Вставить несколько документов.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocuments(documents: List<DocumentEntity>): List<Long>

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
    @Query("UPDATE documents SET is_favorite = :isFavorite, date_modified = :dateModified WHERE id = :documentId")
    suspend fun setFavorite(documentId: Long, isFavorite: Boolean, dateModified: Date = Date()): Int

    /**
     * Архивировать/разархивировать документ.
     */
    @Query("UPDATE documents SET is_archived = :isArchived, date_modified = :dateModified WHERE id = :documentId")
    suspend fun setArchived(documentId: Long, isArchived: Boolean, dateModified: Date = Date()): Int

    /**
     * Обновить название документа.
     */
    @Query("UPDATE documents SET title = :newTitle, date_modified = :dateModified WHERE id = :documentId")
    suspend fun updateTitle(documentId: Long, newTitle: String, dateModified: Date = Date()): Int

    /**
     * Обновить категорию документа.
     */
    @Query("UPDATE documents SET category_id = :newCategoryId, date_modified = :dateModified WHERE category_id = :oldCategoryId")
    suspend fun updateCategory(oldCategoryId: Long, newCategoryId: Long, dateModified: Date = Date()): Int

    /**
     * Обновить статус документа
     */
    @Query("UPDATE documents SET status = :status, date_modified = :dateModified WHERE id = :documentId")
    suspend fun updateStatus(documentId: Long, status: String, dateModified: Date = Date()): Int

    /**
     * Обновить статус валидации документа
     */
    @Query("UPDATE documents SET validation_status = :validationStatus, date_modified = :dateModified WHERE id = :documentId")
    suspend fun updateValidationStatus(documentId: Long, validationStatus: Int, dateModified: Date = Date()): Int

    /**
     * Обновить статус синхронизации документа
     */
    @Query("UPDATE documents SET sync_status = :syncStatus, date_modified = :dateModified WHERE id = :documentId")
    suspend fun updateSyncStatus(documentId: Long, syncStatus: Int, dateModified: Date = Date()): Int

    /**
     * Получить общее количество документов.
     */
    @Query("SELECT COUNT(*) FROM documents WHERE is_archived = 0")
    fun getDocumentCount(): Flow<Int>

    /**
     * Получить количество документов по категориям.
     */
    @Query("SELECT category_id, COUNT(*) as count FROM documents WHERE is_archived = 0 GROUP BY category_id")
    suspend fun getDocumentCountByCategory(): Map<Long, Int>

    /**
     * Получить суммарную стоимость по документам за указанный период.
     */
    @Query("SELECT SUM(amount) FROM documents WHERE category_id IN (2, 5) AND document_date BETWEEN :startDate AND :endDate")
    suspend fun getTotalAmountForPeriod(startDate: Date, endDate: Date): Double?

    /**
     * Очистка базы данных от удаленных файлов
     */
    @Query("DELETE FROM documents WHERE NOT EXISTS (SELECT 1 FROM documents WHERE image_path = documents.image_path)")
    suspend fun cleanupDeletedFiles(): Int

    /**
     * Получить общий размер всех файлов
     */
    @Query("SELECT SUM(file_size) FROM documents")
    suspend fun getTotalStorageUsed(): Long?
}