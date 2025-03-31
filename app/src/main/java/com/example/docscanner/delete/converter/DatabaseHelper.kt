package com.example.docscanner.delete.converter

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Log
import java.text.SimpleDateFormat
import java.util.*

class DatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "DocumentsDB.db"
        private const val DATABASE_VERSION = 2
        private const val TABLE_DOCUMENTS = "Documents"
        private const val TABLE_CATEGORIES = "Categories"
        private const val TABLE_TAGS = "Tags"
        private const val TABLE_DOCUMENT_TAGS = "DocumentTags"
        private const val TAG = "DatabaseHelper"
    }

    override fun onCreate(db: SQLiteDatabase) {
        // Create Categories table
        val createCategoriesTable = """
            CREATE TABLE $TABLE_CATEGORIES (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT UNIQUE NOT NULL,
                color TEXT DEFAULT '#607D8B'
            )
        """.trimIndent()
        db.execSQL(createCategoriesTable)

        // Insert default categories
        insertDefaultCategories(db)

        // Create Documents table
        val createDocumentsTable = """
            CREATE TABLE $TABLE_DOCUMENTS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                category_id INTEGER NOT NULL,
                text_content TEXT,
                image_path TEXT,
                date TEXT NOT NULL,
                date_modified TEXT NOT NULL,
                keywords TEXT,
                is_favorite INTEGER DEFAULT 0,
                is_archived INTEGER DEFAULT 0,
                FOREIGN KEY (category_id) REFERENCES $TABLE_CATEGORIES(id)
            )
        """.trimIndent()
        db.execSQL(createDocumentsTable)

        // Create Tags table
        val createTagsTable = """
            CREATE TABLE $TABLE_TAGS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT UNIQUE NOT NULL
            )
        """.trimIndent()
        db.execSQL(createTagsTable)

        // Create DocumentTags junction table
        val createDocumentTagsTable = """
            CREATE TABLE $TABLE_DOCUMENT_TAGS (
                document_id INTEGER,
                tag_id INTEGER,
                PRIMARY KEY (document_id, tag_id),
                FOREIGN KEY (document_id) REFERENCES $TABLE_DOCUMENTS(id) ON DELETE CASCADE,
                FOREIGN KEY (tag_id) REFERENCES $TABLE_TAGS(id) ON DELETE CASCADE
            )
        """.trimIndent()
        db.execSQL(createDocumentTagsTable)

        // Create FTS table for full-text search
        try {
            // Используем FTS4 вместо FTS5 для лучшей совместимости
            val createFtsTable = """
                CREATE VIRTUAL TABLE Documents_fts USING fts4(
                    title, 
                    text_content, 
                    keywords,
                    content='$TABLE_DOCUMENTS',
                    content_rowid='id'
                )
            """.trimIndent()
            db.execSQL(createFtsTable)

            // Create triggers to keep FTS table in sync
            createFtsTriggers(db)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create FTS table: ${e.message}")
        }
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            // Upgrade from version 1 to 2
            // Create backup of documents
            db.execSQL("CREATE TABLE Documents_backup (id INTEGER PRIMARY KEY, title TEXT, category TEXT, text_content TEXT, image_path TEXT, date TEXT, keywords TEXT)")
            db.execSQL("INSERT INTO Documents_backup SELECT id, title, category, text_content, image_path, date, keywords FROM Documents")

            // Drop old tables
            db.execSQL("DROP TABLE IF EXISTS Documents_fts")
            db.execSQL("DROP TABLE IF EXISTS Documents")

            // Create new schema
            onCreate(db)

            // Migrate data from backup
            migrateDataFromBackup(db)

            // Drop backup table
            db.execSQL("DROP TABLE IF EXISTS Documents_backup")
        }
    }

    private fun migrateDataFromBackup(db: SQLiteDatabase) {
        // Get data from backup
        val cursor = db.rawQuery("SELECT * FROM Documents_backup", null)

        while (cursor.moveToNext()) {
            val id = cursor.getLong(0)
            val title = cursor.getString(1)
            val categoryName = cursor.getString(2)
            val textContent = cursor.getString(3)
            val imagePath = cursor.getString(4)
            val date = cursor.getString(5)
            val keywords = cursor.getString(6)

            // Get or create category
            var categoryId = getCategoryIdByName(db, categoryName)
            if (categoryId == -1L) {
                val values = ContentValues().apply {
                    put("name", categoryName)
                }
                categoryId = db.insert(TABLE_CATEGORIES, null, values)
            }

            // Insert document with new structure
            val documentValues = ContentValues().apply {
                put("id", id)
                put("title", title)
                put("category_id", categoryId)
                put("text_content", textContent)
                put("image_path", imagePath)
                put("date", date)
                put("date_modified", date)
                put("keywords", keywords)
                put("is_favorite", 0)
                put("is_archived", 0)
            }
            db.insert(TABLE_DOCUMENTS, null, documentValues)
        }

        cursor.close()
    }

    private fun getCategoryIdByName(db: SQLiteDatabase, name: String): Long {
        val cursor = db.rawQuery(
            "SELECT id FROM $TABLE_CATEGORIES WHERE name = ?",
            arrayOf(name)
        )

        val categoryId = if (cursor.moveToFirst()) {
            cursor.getLong(0)
        } else {
            -1L
        }

        cursor.close()
        return categoryId
    }

    private fun insertDefaultCategories(db: SQLiteDatabase) {
        val categories = arrayOf(
            ContentValues().apply {
                put("name", "Документ")
                put("color", "#607D8B") // Blue Grey
            },
            ContentValues().apply {
                put("name", "Счет")
                put("color", "#4CAF50") // Green
            },
            ContentValues().apply {
                put("name", "Договор")
                put("color", "#2196F3") // Blue
            },
            ContentValues().apply {
                put("name", "Письмо")
                put("color", "#9C27B0") // Purple
            },
            ContentValues().apply {
                put("name", "Чек")
                put("color", "#FF9800") // Orange
            }
        )

        for (category in categories) {
            db.insert(TABLE_CATEGORIES, null, category)
        }
    }

    private fun createFtsTriggers(db: SQLiteDatabase) {
        try {
            // Insert trigger
            db.execSQL("""
                CREATE TRIGGER documents_ai AFTER INSERT ON $TABLE_DOCUMENTS BEGIN
                    INSERT INTO Documents_fts(rowid, title, text_content, keywords)
                    VALUES (new.id, new.title, new.text_content, new.keywords);
                END
            """.trimIndent())

            // Delete trigger
            db.execSQL("""
                CREATE TRIGGER documents_ad AFTER DELETE ON $TABLE_DOCUMENTS BEGIN
                    INSERT INTO Documents_fts(Documents_fts, rowid, title, text_content, keywords)
                    VALUES('delete', old.id, old.title, old.text_content, old.keywords);
                END
            """.trimIndent())

            // Update trigger
            db.execSQL("""
                CREATE TRIGGER documents_au AFTER UPDATE ON $TABLE_DOCUMENTS BEGIN
                    INSERT INTO Documents_fts(Documents_fts, rowid, title, text_content, keywords)
                    VALUES('delete', old.id, old.title, old.text_content, old.keywords);
                    INSERT INTO Documents_fts(rowid, title, text_content, keywords)
                    VALUES (new.id, new.title, new.text_content, new.keywords);
                END
            """.trimIndent())
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create FTS triggers: ${e.message}")
        }
    }

    // Методы для документов

    fun addDocument(title: String, categoryId: Long, textContent: String, imagePath: String, keywords: String): Long {
        val db = writableDatabase
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        val currentDate = dateFormat.format(Date())

        val values = ContentValues().apply {
            put("title", title)
            put("category_id", categoryId)
            put("text_content", textContent)
            put("image_path", imagePath)
            put("date", currentDate)
            put("date_modified", currentDate)
            put("keywords", keywords)
            put("is_favorite", 0)
            put("is_archived", 0)
        }

        return db.insert(TABLE_DOCUMENTS, null, values)
    }

    fun updateDocument(id: Long, title: String, categoryId: Long, textContent: String, keywords: String): Int {
        val db = writableDatabase
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        val currentDate = dateFormat.format(Date())

        val values = ContentValues().apply {
            put("title", title)
            put("category_id", categoryId)
            put("text_content", textContent)
            put("date_modified", currentDate)
            put("keywords", keywords)
        }

        return db.update(TABLE_DOCUMENTS, values, "id = ?", arrayOf(id.toString()))
    }

    fun getAllDocuments(includeArchived: Boolean = false): List<Document> {
        val documents = mutableListOf<Document>()
        val db = readableDatabase

        val whereClause = if (!includeArchived) "is_archived = 0" else null
        val orderBy = "date_modified DESC"

        val cursor = db.rawQuery("""
            SELECT d.id, d.title, c.name, d.text_content, d.image_path, d.date, d.date_modified, 
                   d.keywords, d.is_favorite, d.is_archived, c.color
            FROM $TABLE_DOCUMENTS d
            INNER JOIN $TABLE_CATEGORIES c ON d.category_id = c.id
            ${if (whereClause != null) "WHERE $whereClause" else ""}
            ORDER BY $orderBy
        """.trimIndent(), null)

        while (cursor.moveToNext()) {
            documents.add(
                Document(
                    id = cursor.getLong(0),
                    title = cursor.getString(1),
                    category = cursor.getString(2),
                    textContent = cursor.getString(3),
                    imagePath = cursor.getString(4),
                    date = cursor.getString(5),
                    dateModified = cursor.getString(6),
                    keywords = cursor.getString(7),
                    isFavorite = cursor.getInt(8) == 1,
                    isArchived = cursor.getInt(9) == 1,
                    categoryColor = cursor.getString(10)
                )
            )
        }
        cursor.close()
        return documents
    }

    fun getRecentDocuments(limit: Int = 10): List<Document> {
        val documents = mutableListOf<Document>()
        val db = readableDatabase

        val cursor = db.rawQuery("""
            SELECT d.id, d.title, c.name, d.text_content, d.image_path, d.date, d.date_modified, 
                   d.keywords, d.is_favorite, d.is_archived, c.color
            FROM $TABLE_DOCUMENTS d
            INNER JOIN $TABLE_CATEGORIES c ON d.category_id = c.id
            WHERE d.is_archived = 0
            ORDER BY d.date_modified DESC
            LIMIT $limit
        """.trimIndent(), null)

        while (cursor.moveToNext()) {
            documents.add(
                Document(
                    id = cursor.getLong(0),
                    title = cursor.getString(1),
                    category = cursor.getString(2),
                    textContent = cursor.getString(3),
                    imagePath = cursor.getString(4),
                    date = cursor.getString(5),
                    dateModified = cursor.getString(6),
                    keywords = cursor.getString(7),
                    isFavorite = cursor.getInt(8) == 1,
                    isArchived = cursor.getInt(9) == 1,
                    categoryColor = cursor.getString(10)
                )
            )
        }
        cursor.close()
        return documents
    }

    fun getFavoriteDocuments(): List<Document> {
        val documents = mutableListOf<Document>()
        val db = readableDatabase

        val cursor = db.rawQuery("""
            SELECT d.id, d.title, c.name, d.text_content, d.image_path, d.date, d.date_modified, 
                   d.keywords, d.is_favorite, d.is_archived, c.color
            FROM $TABLE_DOCUMENTS d
            INNER JOIN $TABLE_CATEGORIES c ON d.category_id = c.id
            WHERE d.is_favorite = 1 AND d.is_archived = 0
            ORDER BY d.date_modified DESC
        """.trimIndent(), null)

        while (cursor.moveToNext()) {
            documents.add(
                Document(
                    id = cursor.getLong(0),
                    title = cursor.getString(1),
                    category = cursor.getString(2),
                    textContent = cursor.getString(3),
                    imagePath = cursor.getString(4),
                    date = cursor.getString(5),
                    dateModified = cursor.getString(6),
                    keywords = cursor.getString(7),
                    isFavorite = cursor.getInt(8) == 1,
                    isArchived = cursor.getInt(9) == 1,
                    categoryColor = cursor.getString(10)
                )
            )
        }
        cursor.close()
        return documents
    }

    fun searchDocuments(query: String, filterOptions: Map<String, Any> = emptyMap()): List<Document> {
        val documents = mutableListOf<Document>()
        val db = readableDatabase

        try {
            // Prepare query parameters
            val searchTerms = query.split(" ").filter { it.isNotEmpty() }
                .joinToString(" OR ", prefix = "(", postfix = ")*")

            // Build the base query
            var sqlQuery = """
                SELECT d.id, d.title, c.name, d.text_content, d.image_path, d.date, d.date_modified, 
                       d.keywords, d.is_favorite, d.is_archived, c.color
                FROM $TABLE_DOCUMENTS d
                INNER JOIN $TABLE_CATEGORIES c ON d.category_id = c.id
                WHERE d.is_archived = 0
            """.trimIndent()

            val args = mutableListOf<String>()

            // Добавляем поиск по FTS только если запрос непустой
            if (query.isNotBlank()) {
                try {
                    sqlQuery += " AND d.id IN (SELECT rowid FROM Documents_fts WHERE Documents_fts MATCH ?)"
                    args.add(searchTerms)
                } catch (e: Exception) {
                    Log.e(TAG, "FTS search failed, falling back to LIKE: ${e.message}")
                    // Если FTS не работает, используем LIKE
                    sqlQuery += " AND (d.title LIKE ? OR d.text_content LIKE ? OR d.keywords LIKE ?)"
                    val likeParam = "%$query%"
                    args.add(likeParam)
                    args.add(likeParam)
                    args.add(likeParam)
                }
            }

            // Category filter
            if (filterOptions.containsKey("categoryId")) {
                sqlQuery += " AND d.category_id = ?"
                args.add(filterOptions["categoryId"].toString())
            }

            // Favorite filter
            if (filterOptions.containsKey("isFavorite") && filterOptions["isFavorite"] as Boolean) {
                sqlQuery += " AND d.is_favorite = 1"
            }

            // Date range filter
            if (filterOptions.containsKey("dateFrom")) {
                sqlQuery += " AND d.date >= ?"
                args.add(filterOptions["dateFrom"].toString())
            }

            if (filterOptions.containsKey("dateTo")) {
                sqlQuery += " AND d.date <= ?"
                args.add(filterOptions["dateTo"].toString())
            }

            // Add order by clause
            val sortBy = filterOptions["sortBy"]?.toString() ?: "date_modified"
            val sortDirection = filterOptions["sortDirection"]?.toString() ?: "DESC"
            sqlQuery += " ORDER BY d.$sortBy $sortDirection"

            // Execute query
            val cursor = db.rawQuery(sqlQuery, args.toTypedArray())

            while (cursor.moveToNext()) {
                documents.add(
                    Document(
                        id = cursor.getLong(0),
                        title = cursor.getString(1),
                        category = cursor.getString(2),
                        textContent = cursor.getString(3),
                        imagePath = cursor.getString(4),
                        date = cursor.getString(5),
                        dateModified = cursor.getString(6),
                        keywords = cursor.getString(7),
                        isFavorite = cursor.getInt(8) == 1,
                        isArchived = cursor.getInt(9) == 1,
                        categoryColor = cursor.getString(10)
                    )
                )
            }
            cursor.close()
        } catch (e: Exception) {
            Log.e(TAG, "Search error: ${e.message}")
        }

        return documents
    }

    fun updateDocumentTitle(id: Long, newTitle: String): Int {
        val db = writableDatabase
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        val currentDate = dateFormat.format(Date())

        val values = ContentValues().apply {
            put("title", newTitle)
            put("date_modified", currentDate)
        }

        return db.update(TABLE_DOCUMENTS, values, "id = ?", arrayOf(id.toString()))
    }

    fun toggleFavorite(id: Long): Int {
        val db = writableDatabase
        val document = getDocumentById(id)

        val values = ContentValues().apply {
            put("is_favorite", if (document?.isFavorite == true) 0 else 1)
        }

        return db.update(TABLE_DOCUMENTS, values, "id = ?", arrayOf(id.toString()))
    }

    fun archiveDocument(id: Long): Int {
        val db = writableDatabase

        val values = ContentValues().apply {
            put("is_archived", 1)
        }

        return db.update(TABLE_DOCUMENTS, values, "id = ?", arrayOf(id.toString()))
    }

    fun restoreDocument(id: Long): Int {
        val db = writableDatabase

        val values = ContentValues().apply {
            put("is_archived", 0)
        }

        return db.update(TABLE_DOCUMENTS, values, "id = ?", arrayOf(id.toString()))
    }

    fun deleteDocument(id: Long): Int {
        val db = writableDatabase
        return db.delete(TABLE_DOCUMENTS, "id = ?", arrayOf(id.toString()))
    }

    fun getDocumentById(id: Long): Document? {
        val db = readableDatabase

        val cursor = db.rawQuery("""
            SELECT d.id, d.title, c.name, d.text_content, d.image_path, d.date, d.date_modified, 
                   d.keywords, d.is_favorite, d.is_archived, c.color
            FROM $TABLE_DOCUMENTS d
            INNER JOIN $TABLE_CATEGORIES c ON d.category_id = c.id
            WHERE d.id = ?
        """.trimIndent(), arrayOf(id.toString()))

        val document = if (cursor.moveToFirst()) {
            Document(
                id = cursor.getLong(0),
                title = cursor.getString(1),
                category = cursor.getString(2),
                textContent = cursor.getString(3),
                imagePath = cursor.getString(4),
                date = cursor.getString(5),
                dateModified = cursor.getString(6),
                keywords = cursor.getString(7),
                isFavorite = cursor.getInt(8) == 1,
                isArchived = cursor.getInt(9) == 1,
                categoryColor = cursor.getString(10)
            )
        } else {
            null
        }

        cursor.close()
        return document
    }

    // Методы для категорий

    fun getAllCategories(): List<Category> {
        val categories = mutableListOf<Category>()
        val db = readableDatabase

        val cursor = db.query(TABLE_CATEGORIES, null, null, null, null, null, "name ASC")
        while (cursor.moveToNext()) {
            categories.add(
                Category(
                    id = cursor.getLong(0),
                    name = cursor.getString(1),
                    color = cursor.getString(2)
                )
            )
        }
        cursor.close()
        return categories
    }

    fun addCategory(name: String, color: String): Long {
        val db = writableDatabase

        val values = ContentValues().apply {
            put("name", name)
            put("color", color)
        }

        return db.insert(TABLE_CATEGORIES, null, values)
    }

    fun updateCategory(id: Long, name: String, color: String): Int {
        val db = writableDatabase

        val values = ContentValues().apply {
            put("name", name)
            put("color", color)
        }

        return db.update(TABLE_CATEGORIES, values, "id = ?", arrayOf(id.toString()))
    }

    fun deleteCategory(id: Long): Int {
        val db = writableDatabase

        // First update all documents with this category to default category (id=1)
        val updateValues = ContentValues().apply {
            put("category_id", 1)
        }
        db.update(TABLE_DOCUMENTS, updateValues, "category_id = ?", arrayOf(id.toString()))

        // Then delete the category
        return db.delete(TABLE_CATEGORIES, "id = ?", arrayOf(id.toString()))
    }

    // Методы для тегов и связей

    fun getAllTags(): List<Tag> {
        val tags = mutableListOf<Tag>()
        val db = readableDatabase

        val cursor = db.query(TABLE_TAGS, null, null, null, null, null, "name ASC")
        while (cursor.moveToNext()) {
            tags.add(
                Tag(
                    id = cursor.getLong(0),
                    name = cursor.getString(1)
                )
            )
        }
        cursor.close()
        return tags
    }

    fun getTagsForDocument(documentId: Long): List<Tag> {
        val tags = mutableListOf<Tag>()
        val db = readableDatabase

        val cursor = db.rawQuery("""
            SELECT t.id, t.name
            FROM $TABLE_TAGS t
            INNER JOIN $TABLE_DOCUMENT_TAGS dt ON t.id = dt.tag_id
            WHERE dt.document_id = ?
            ORDER BY t.name ASC
        """.trimIndent(), arrayOf(documentId.toString()))

        while (cursor.moveToNext()) {
            tags.add(
                Tag(
                    id = cursor.getLong(0),
                    name = cursor.getString(1)
                )
            )
        }
        cursor.close()
        return tags
    }

    fun addTagToDocument(documentId: Long, tagName: String) {
        val db = writableDatabase

        // First get or create tag
        var tagId = getTagIdByName(tagName)
        if (tagId == -1L) {
            val values = ContentValues().apply {
                put("name", tagName)
            }
            tagId = db.insert(TABLE_TAGS, null, values)
        }

        // Then add relation in junction table if it doesn't exist
        val cursor = db.rawQuery(
            "SELECT 1 FROM $TABLE_DOCUMENT_TAGS WHERE document_id = ? AND tag_id = ?",
            arrayOf(documentId.toString(), tagId.toString())
        )

        val exists = cursor.moveToFirst()
        cursor.close()

        if (!exists) {
            val values = ContentValues().apply {
                put("document_id", documentId)
                put("tag_id", tagId)
            }
            db.insert(TABLE_DOCUMENT_TAGS, null, values)
        }
    }

    fun removeTagFromDocument(documentId: Long, tagId: Long): Int {
        val db = writableDatabase

        return db.delete(
            TABLE_DOCUMENT_TAGS,
            "document_id = ? AND tag_id = ?",
            arrayOf(documentId.toString(), tagId.toString())
        )
    }

    private fun getTagIdByName(name: String): Long {
        val db = readableDatabase

        val cursor = db.rawQuery(
            "SELECT id FROM $TABLE_TAGS WHERE name = ?",
            arrayOf(name)
        )

        val tagId = if (cursor.moveToFirst()) {
            cursor.getLong(0)
        } else {
            -1L
        }

        cursor.close()
        return tagId
    }
}