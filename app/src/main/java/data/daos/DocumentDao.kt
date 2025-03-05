package com.example.docscanner.data.daos

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.docscanner.data.entities.DocumentEntity
import com.example.docscanner.data.models.DocumentWithCategory
import kotlinx.coroutines.flow.Flow
import java.util.Date

@Dao
interface DocumentDao {
    /**
     * Возвращает все документы, которые не архивированы
     */
    @Transaction
    @Query("""
        SELECT d.*, c.name AS category_name, c.color AS category_color 
        FROM documents d 
        JOIN categories c ON d.category_id = c.id 
        WHERE d.is_archived = 0 
        ORDER BY d.date_modified DESC
    """)
    fun getAllDocuments(): Flow<List<DocumentWithCategory>>

    /**
     * Возвращает недавние документы с ограничением
     */
    @Transaction
    @Query("""
        SELECT d.*, c.name AS category_name, c.color AS category_color 
        FROM documents d 
        JOIN categories c ON d.category_id = c.id 
        WHERE d.is_archived = 0 
        ORDER BY d.date_modified DESC 
        LIMIT :limit
    """)
    fun getRecentDocuments(limit: Int): Flow<List<DocumentWithCategory>>

    /**
     * Возвращает избранные документы
     */
    @Transaction
    @Query("""
        SELECT d.*, c.name AS category_name, c.color AS category_color 
        FROM documents d 
        JOIN categories c ON d.category_id = c.id 
        WHERE d.is_favorite = 1 AND d.is_archived = 0 
        ORDER BY d.date_modified DESC
    """)
    fun getFavoriteDocuments(): Flow<List<DocumentWithCategory>>

    /**
     * Поиск документов по текстовому запросу
     */
    @Transaction
    @Query("""
        SELECT d.*, c.name AS category_name, c.color AS category_color 
        FROM documents d 
        JOIN categories c ON d.category_id = c.id 
        WHERE d.is_archived = 0 
        AND (d.title LIKE '%' || :query || '%' OR d.text_content LIKE '%' || :query || '%' OR d.keywords LIKE '%' || :query || '%') 
        ORDER BY 
        CASE WHEN :sortBy = 'title' THEN d.title END ASC,
        CASE WHEN :sortBy = 'date_modified' THEN d.date_modified END DESC,
        CASE WHEN :sortBy = 'category' THEN c.name END ASC
    """)
    fun searchDocuments(query: String, sortBy: String = "date_modified"): Flow<List<DocumentWithCategory>>

    /**
     * Поиск документов по категории
     */
    @Transaction
    @Query("""
        SELECT d.*, c.name AS category_name, c.color AS category_color 
        FROM documents d 
        JOIN categories c ON d.category_id = c.id 
        WHERE d.is_archived = 0 AND d.category_id = :categoryId 
        ORDER BY d.date_modified DESC
    """)
    fun getDocumentsByCategory(categoryId: Long): Flow<List<DocumentWithCategory>>

    /**
     * Получить документ по ID
     */
    @Transaction
    @Query("""
        SELECT d.*, c.name AS category_name, c.color AS category_color 
        FROM documents d 
        JOIN categories c ON d.category_id = c.id 
        WHERE d.id = :id
    """)
    suspend fun getDocumentById(id: Long): DocumentWithCategory?

    /**
     * Вставить новый документ
     */
    @Insert
    suspend fun insertDocument(document: DocumentEntity): Long

    /**
     * Обновить документ
     */
    @Update
    suspend fun updateDocument(document: DocumentEntity): Int

    /**
     * Удалить документ
     */
    @Delete
    suspend fun deleteDocument(document: DocumentEntity): Int

    /**
     * Удалить документ по ID
     */
    @Query("DELETE FROM documents WHERE id = :id")
    suspend fun deleteDocumentById(id: Long): Int

    /**
     * Обновить заголовок документа
     */
    @Query("UPDATE documents SET title = :title, date_modified = :dateModified WHERE id = :id")
    suspend fun updateDocumentTitle(id: Long, title: String, dateModified: Date): Int

    /**
     * Переключить флаг избранного
     */
    @Query("UPDATE documents SET is_favorite = NOT is_favorite WHERE id = :id")
    suspend fun toggleFavorite(id: Long): Int

    /**
     * Архивировать документ
     */
    @Query("UPDATE documents SET is_archived = 1 WHERE id = :id")
    suspend fun archiveDocument(id: Long): Int

    /**
     * Восстановить документ из архива
     */
    @Query("UPDATE documents SET is_archived = 0 WHERE id = :id")
    suspend fun restoreDocument(id: Long): Int
}