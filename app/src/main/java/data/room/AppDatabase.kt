package data.room

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.docscanner.data.room.converter.Converters
import com.example.docscanner.data.room.dao.CategoryDao
import com.example.docscanner.data.room.dao.DocumentDao
import com.example.docscanner.data.room.dao.TagDao
import com.example.docscanner.data.room.entity.CategoryEntity
import com.example.docscanner.data.room.entity.DocumentEntity
import com.example.docscanner.data.room.entity.DocumentTagCrossRef
import com.example.docscanner.data.room.entity.TagEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Основной класс базы данных приложения
 */
@Database(
    entities = [
        DocumentEntity::class,
        CategoryEntity::class,
        TagEntity::class,
        DocumentTagCrossRef::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun documentDao(): DocumentDao
    abstract fun categoryDao(): CategoryDao
    abstract fun tagDao(): TagDao

    companion object {
        private const val DATABASE_NAME = "docscanner.db"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                )
                    .addCallback(object : RoomDatabase.Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            // Заполняем базу данных начальными данными
                            CoroutineScope(Dispatchers.IO).launch {
                                prepopulateDatabase(getInstance(context))
                            }
                        }
                    })
                    .fallbackToDestructiveMigration() // В продакшене заменить на правильные миграции
                    .build()
                INSTANCE = instance
                instance
            }
        }

        /**
         * Заполняет базу данных начальными категориями
         */
        private suspend fun prepopulateDatabase(database: AppDatabase) {
            val categoryDao = database.categoryDao()

            // Добавляем стандартные категории
            val defaultCategories = listOf(
                CategoryEntity(
                    id = 1,
                    name = "Документ",
                    color = "#607D8B", // Blue Grey
                    isSystem = true,
                    position = 1
                ),
                CategoryEntity(
                    id = 2,
                    name = "Счет",
                    color = "#4CAF50", // Green
                    isSystem = true,
                    position = 2
                ),
                CategoryEntity(
                    id = 3,
                    name = "Договор",
                    color = "#2196F3", // Blue
                    isSystem = true,
                    position = 3
                ),
                CategoryEntity(
                    id = 4,
                    name = "Письмо",
                    color = "#9C27B0", // Purple
                    isSystem = true,
                    position = 4
                ),
                CategoryEntity(
                    id = 5,
                    name = "Чек",
                    color = "#FF9800", // Orange
                    isSystem = true,
                    position = 5
                )
            )

            categoryDao.insertCategories(*defaultCategories.toTypedArray())
        }
    }
}