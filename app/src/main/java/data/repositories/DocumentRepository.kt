package com.example.docscanner.data.repository

import android.content.Context
import androidx.sqlite.db.SimpleSQLiteQuery
import com.example.docscanner.data.model.Document
import com.example.docscanner.data.room.AppDatabase
import com.example.docscanner.data.room.entity.DocumentEntity
import com.example.docscanner.data.room.relation.DocumentWithCategory
import com.example.docscanner.util.FileUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Репозиторий для работы с документами
 */
@Singleton
class DocumentRepository @Inject constructor(
    private val database: AppDatabase,
    private val context: Context
) {
    private val documentDao = database.documentDao()
    private val tagDao = database.tagDao()

    /**
     * Получить все документы (не архивированные)
     */
    fun getAllDocuments(): Flow<List<Document>> {
        return documentDao.getAllDocuments().map { documents ->
            documents.map { it.toDocument() }
        }
    }

    /**
     * Получить документ по ID
     */
    suspend fun getDocumentById(id: Long): Document? {
        val documentWithCategory = documentDao.getDocumentWithCategory(id)
        val documentWithTags = documentDao.getDocumentWithTags(id)

        return documentWithCategory?.let {
            val tags = documentWithTags?.tags ?: emptyList()
            Document(
                id = it.document.id,
                title = it.document.title,
                category = it.category.name,
                textContent = it.document.textContent,
                imagePath = it.document.imagePath,
                date = it.document.dateCreated.toString(),
                dateModified = it.document.dateModified.toString(),
                keywords = it.document.keywords,
                isFavorite = it.document.isFavorite,
                isArchived = it.document.isArchived,
                categoryColor = it.category.color,
                tags = tags.map { tag -> tag.name },
                ocrConfidence = it.document.ocrConfidence,
                fileSize = it.document.fileSize
            )
        }
    }

    /**
     * Получить последние документы
     */
    fun getRecentDocuments(limit: Int = 10): Flow<List<Document>> {
        return documentDao.getRecentDocuments(limit).map { documents ->
            documents.map { it.toDocument() }
        }
    }

    /**
     * Получить избранные документы
     */
    fun getFavoriteDocuments(): Flow<List<Document>> {
        return documentDao.getFavoriteDocuments().map { documents ->
            documents.map { it.toDocument() }
        }
    }

    /**
     * Поиск документов
     */
    fun searchDocuments(query: String, sortBy: String = "date"): Flow<List<Document>> {
        return documentDao.searchDocuments(query, sortBy).map { documents ->
            documents.map { it.toDocument() }
        }
    }

    /**
     * Расширенный поиск документов с фильтрами
     */
    fun advancedSearchDocuments(
        query: String = "",
        categoryId: Long? = null,
        isFavoriteOnly: Boolean = false,
        fromDate: LocalDateTime? = null,
        toDate: LocalDateTime? = null,
        sortBy: String = "date_modified",
        sortDirection: String = "DESC"
    ): Flow<List<Document>> {
        // Строим SQL запрос на основе параметров
        val queryBuilder = StringBuilder("SELECT d.* FROM documents d WHERE d.is_archived = 0")
        val params = mutableListOf<Any>()

        // Поисковый запрос
        if (query.isNotBlank()) {
            queryBuilder.append(" AND (d.title LIKE ? OR d.text_content LIKE ? OR d.keywords LIKE ?)")
            val searchParam = "%$query%"
            params.add(searchParam)
            params.add(searchParam)
            params.add(searchParam)
        }

        // Фильтр по категории
        if (categoryId != null) {
            queryBuilder.append(" AND d.category_id = ?")
            params.add(categoryId)
        }

        // Фильтр по избранным
        if (isFavoriteOnly) {
            queryBuilder.append(" AND d.is_favorite = 1")
        }

        // Фильтр по дате
        if (fromDate != null) {
            queryBuilder.append(" AND d.date_created >= ?")
            params.add(fromDate.toString())
        }

        if (toDate != null) {
            queryBuilder.append(" AND d.date_created <= ?")
            params.add(toDate.toString())
        }

        // Сортировка
        queryBuilder.append(" ORDER BY d.$sortBy $sortDirection")

        // Создаем SQL запрос
        val query = SimpleSQLiteQuery(queryBuilder.toString(), params.toArray())

        return documentDao.advancedSearchDocuments(query).map { documents ->
            documents.map { it.toDocument() }
        }
    }

    /**
     * Добавить новый документ
     */
    suspend fun addDocument(
        title: String,
        categoryId: Long,
        textContent: String,
        imagePath: String,
        keywords: String = "",
        ocrConfidence: Float = 0f,
        ocrLanguage: String = "ru"
    ): Long {
        // Получаем размер файла
        val fileSize = try {
            File(imagePath).length()
        } catch (e: Exception) {
            0L
        }

        // Создаем сущность документа
        val document = DocumentEntity(
            title = title,
            categoryId = categoryId,
            textContent = textContent,
            imagePath = imagePath,
            keywords = keywords,
            ocrConfidence = ocrConfidence,
            ocrLanguage = ocrLanguage,
            fileSize = fileSize,
            dateCreated = LocalDateTime.now(),
            dateModified = LocalDateTime.now()
        )

        // Вставляем документ и получаем его ID
        val documentId = documentDao.insertDocument(document)

        // Создаем теги из ключевых слов
        if (keywords.isNotBlank()) {
            tagDao.createTagsFromKeywords(documentId, keywords)
        }

        return documentId
    }

    /**
     * Обновить документ
     */
    suspend fun updateDocument(
        id: Long,
        title: String,
        categoryId: Long,
        textContent: String,
        keywords: String = ""
    ): Boolean {
        // Получаем текущий документ
        val currentDocument = documentDao.getDocumentById(id) ?: return false

        // Обновляем документ
        val updatedDocument = currentDocument.copy(
            title = title,
            categoryId = categoryId,
            textContent = textContent,
            keywords = keywords,
            dateModified = LocalDateTime.now()
        )

        // Обновляем в базе данных
        val success = documentDao.updateDocument(updatedDocument) > 0

        // Обновляем теги
        if (success && keywords.isNotBlank()) {
            // Удаляем старые теги
            tagDao.removeAllTagsFromDocument(id)
            // Добавляем новые
            tagDao.createTagsFromKeywords(id, keywords)
        }

        return success
    }

    /**
     * Удалить документ
     */
    suspend fun deleteDocument(id: Long): Boolean {
        // Получаем документ
        val document = documentDao.getDocumentById(id) ?: return false

        // Удаляем файл изображения
        try {
            if (document.imagePath.isNotBlank()) {
                File(document.imagePath).delete()
            }
            // Удаляем миниатюру, если она есть
            if (document.thumbnailPath.isNotBlank()) {
                File(document.thumbnailPath).delete()
            }
        } catch (e: Exception) {
            // Игнорируем ошибки с файлами
        }

        // Удаляем из базы данных
        return documentDao.deleteDocumentById(id) > 0
    }

    /**
     * Установить флаг избранного для документа
     */
    suspend fun toggleFavorite(id: Long): Boolean {
        val document = documentDao.getDocumentById(id) ?: return false
        return documentDao.setFavorite(id, !document.isFavorite) > 0
    }

    /**
     * Архивировать/разархивировать документ
     */
    suspend fun toggleArchive(id: Long): Boolean {
        val document = documentDao.getDocumentById(id) ?: return false
        return documentDao.setArchived(id, !document.isArchived) > 0
    }

    /**
     * Обновить название документа
     */
    suspend fun updateDocumentTitle(id: Long, newTitle: String): Boolean {
        return documentDao.updateTitle(id, newTitle) > 0
    }

    /**
     * Получить количество документов
     */
    fun getDocumentCount(): Flow<Int> {
        return documentDao.getDocumentCount()
    }

    /**
     * Получить общий размер всех файлов
     */
    suspend fun getTotalStorageUsed(): Long {
        return documentDao.getTotalStorageUsed() ?: 0L
    }

    /**
     * Очистить базу данных от удаленных файлов
     */
    suspend fun cleanupDeletedFiles(): Int {
        return documentDao.cleanupDeletedFiles()
    }

    /**
     * Создать временный файл для сканирования
     */
    fun createTempImageFile(): File {
        return FileUtils.createTempImageFile(context)
    }

    /**
     * Конвертирует DocumentEntity в Document
     */
    private fun DocumentEntity.toDocument(): Document {
        return Document(
            id = this.id,
            title = this.title,
            category = "", // Заполняется позже через join
            textContent = this.textContent,
            imagePath = this.imagePath,
            date = this.dateCreated.toString(),
            dateModified = this.dateModified.toString(),
            keywords = this.keywords,
            isFavorite = this.isFavorite,
            isArchived = this.isArchived,
            categoryColor = "#607D8B", // Заполняется позже через join
            tags = emptyList(), // Заполняется позже через join
            ocrConfidence = this.ocrConfidence,
            fileSize = this.fileSize
        )
    }
}