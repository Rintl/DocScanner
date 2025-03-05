package com.example.docscanner.data.repositories

import com.example.docscanner.data.daos.DocumentDao
import com.example.docscanner.data.daos.DocumentTagDao
import com.example.docscanner.data.entities.DocumentEntity
import com.example.docscanner.data.entities.DocumentTagCrossRef
import com.example.docscanner.data.models.DocumentFull
import com.example.docscanner.data.models.DocumentUiModel
import com.example.docscanner.data.models.DocumentWithCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Интерфейс репозитория для работы с документами
 */
interface DocumentRepository {
    /**
     * Получить все документы
     */
    fun getAllDocuments(): Flow<List<DocumentUiModel>>

    /**
     * Получить недавние документы
     */
    fun getRecentDocuments(limit: Int = 10): Flow<List<DocumentUiModel>>

    /**
     * Получить избранные документы
     */
    fun getFavoriteDocuments(): Flow<List<DocumentUiModel>>

    /**
     * Поиск документов
     */
    fun searchDocuments(query: String, sortBy: String = "date_modified"): Flow<List<DocumentUiModel>>

    /**
     * Фильтрация документов по категории
     */
    fun getDocumentsByCategory(categoryId: Long): Flow<List<DocumentUiModel>>

    /**
     * Получить документ по ID
     */
    suspend fun getDocumentById(id: Long): DocumentUiModel?

    /**
     * Добавить новый документ
     */
    suspend fun addDocument(document: DocumentData): Long

    /**
     * Обновить документ
     */
    suspend fun updateDocument(id: Long, document: DocumentData): Boolean

    /**
     * Обновить заголовок документа
     */
    suspend fun updateDocumentTitle(id: Long, title: String): Boolean

    /**
     * Удалить документ
     */
    suspend fun deleteDocument(id: Long): Boolean

    /**
     * Переключить избранное
     */
    suspend fun toggleFavorite(id: Long): Boolean

    /**
     * Архивировать документ
     */
    suspend fun archiveDocument(id: Long): Boolean

    /**
     * Восстановить документ из архива
     */
    suspend fun restoreDocument(id: Long): Boolean

    /**
     * Добавить тег к документу
     */
    suspend fun addTagToDocument(documentId: Long, tagId: Long): Boolean

    /**
     * Удалить тег у документа
     */
    suspend fun removeTagFromDocument(documentId: Long, tagId: Long): Boolean
}

/**
 * Класс для передачи данных документа между слоями
 */
data class DocumentData(
    val title: String,
    val categoryId: Long,
    val textContent: String?,
    val imagePath: String,
    val keywords: String?,
    val tags: List<Long> = emptyList()
)

/**
 * Реализация репозитория для работы с документами
 */
@Singleton
class DocumentRepositoryImpl @Inject constructor(
    private val documentDao: DocumentDao,
    private val documentTagDao: DocumentTagDao
) : DocumentRepository {
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    override fun getAllDocuments(): Flow<List<DocumentUiModel>> {
        return documentDao.getAllDocuments().map { documents ->
            documents.map { it.toUiModel() }
        }
    }

    override fun getRecentDocuments(limit: Int): Flow<List<DocumentUiModel>> {
        return documentDao.getRecentDocuments(limit).map { documents ->
            documents.map { it.toUiModel() }
        }
    }

    override fun getFavoriteDocuments(): Flow<List<DocumentUiModel>> {
        return documentDao.getFavoriteDocuments().map { documents ->
            documents.map { it.toUiModel() }
        }
    }

    override fun searchDocuments(query: String, sortBy: String): Flow<List<DocumentUiModel>> {
        return documentDao.searchDocuments(query, sortBy).map { documents ->
            documents.map { it.toUiModel() }
        }
    }

    override fun getDocumentsByCategory(categoryId: Long): Flow<List<DocumentUiModel>> {
        return documentDao.getDocumentsByCategory(categoryId).map { documents ->
            documents.map { it.toUiModel() }
        }
    }

    override suspend fun getDocumentById(id: Long): DocumentUiModel? {
        val document = documentDao.getDocumentById(id) ?: return null
        val tags = documentTagDao.getTagsForDocument(id)

        return document.toUiModel(tags.map { it.name })
    }

    override suspend fun addDocument(document: DocumentData): Long {
        val now = Date()

        val documentEntity = DocumentEntity(
            title = document.title,
            categoryId = document.categoryId,
            textContent = document.textContent,
            imagePath = document.imagePath,
            date = now,
            dateModified = now,
            keywords = document.keywords,
            isFavorite = false,
            isArchived = false
        )

        val documentId = documentDao.insertDocument(documentEntity)

        // Добавляем теги
        document.tags.forEach { tagId ->
            documentTagDao.addTagToDocument(DocumentTagCrossRef(documentId, tagId))
        }

        return documentId
    }

    override suspend fun updateDocument(id: Long, document: DocumentData): Boolean {
        val existingDocument = documentDao.getDocumentById(id) ?: return false

        val updatedDocument = existingDocument.document.copy(
            title = document.title,
            categoryId = document.categoryId,
            textContent = document.textContent,
            imagePath = document.imagePath,
            dateModified = Date(),
            keywords = document.keywords
        )

        val result = documentDao.updateDocument(updatedDocument)

        // Обновляем теги
        documentTagDao.removeAllTagsFromDocument(id)
        document.tags.forEach { tagId ->
            documentTagDao.addTagToDocument(DocumentTagCrossRef(id, tagId))
        }

        return result > 0
    }

    override suspend fun updateDocumentTitle(id: Long, title: String): Boolean {
        return documentDao.updateDocumentTitle(id, title, Date()) > 0
    }

    override suspend fun deleteDocument(id: Long): Boolean {
        return documentDao.deleteDocumentById(id) > 0
    }

    override suspend fun toggleFavorite(id: Long): Boolean {
        return documentDao.toggleFavorite(id) > 0
    }

    override suspend fun archiveDocument(id: Long): Boolean {
        return documentDao.archiveDocument(id) > 0
    }

    override suspend fun restoreDocument(id: Long): Boolean {
        return documentDao.restoreDocument(id) > 0
    }

    override suspend fun addTagToDocument(documentId: Long, tagId: Long): Boolean {
        documentTagDao.addTagToDocument(DocumentTagCrossRef(documentId, tagId))
        return true
    }

    override suspend fun removeTagFromDocument(documentId: Long, tagId: Long): Boolean {
        return documentTagDao.removeTagFromDocument(documentId, tagId) > 0
    }

    /**
     * Конвертировать DocumentWithCategory в модель UI
     */
    private fun DocumentWithCategory.toUiModel(tagNames: List<String> = emptyList()): DocumentUiModel {
        return DocumentUiModel(
            id = document.id,
            title = document.title,
            category = categoryName,
            textContent = document.textContent ?: "",
            imagePath = document.imagePath,
            date = dateFormat.format(document.date),
            dateModified = dateFormat.format(document.dateModified),
            keywords = document.keywords ?: "",
            isFavorite = document.isFavorite,
            isArchived = document.isArchived,
            categoryColor = categoryColor,
            tags = tagNames
        )
    }
}