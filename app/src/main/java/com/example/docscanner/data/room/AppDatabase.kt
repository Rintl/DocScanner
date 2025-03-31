package com.example.docscanner.data.room

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.docscanner.data.entity.CategoryEntity
import com.example.docscanner.data.entity.DocumentEntity
import com.example.docscanner.data.entity.DocumentTagCrossRef
import com.example.docscanner.data.entity.TagEntity
import com.example.docscanner.data.room.converter.Converters
import com.example.docscanner.data.room.dao.CategoryDao
import com.example.docscanner.data.room.dao.DocumentDao
import com.example.docscanner.data.room.dao.TagDao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import net.sqlcipher.database.SQLiteDatabase
import net.sqlcipher.database.SupportFactory
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

/**
 * Основной класс базы данных приложения с использованием Room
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

        fun getInstance(context: Context, passphrase: String? = null): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                buildDatabase(context, passphrase).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context, passphrase: String?): AppDatabase {
            val builder = Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                DATABASE_NAME
            )
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        // При первом создании БД заполняем её начальными данными
                        CoroutineScope(Dispatchers.IO).launch {
                            prepopulateDatabase(getInstance(context, passphrase))
                        }
                    }
                })
                .fallbackToDestructiveMigration() // В продакшене заменить на правильные миграции

            // Добавляем шифрование, если передан пароль
            if (!passphrase.isNullOrEmpty()) {
                val factory = SupportFactory(SQLiteDatabase.getBytes(passphrase.toCharArray()))
                builder.openHelperFactory(factory)
            }

            return builder.build()
        }

        /**
         * Заполняет базу данных начальными категориями
         */
        private suspend fun prepopulateDatabase(database: AppDatabase) {
            try {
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
                    ),
                    CategoryEntity(
                        id = 6,
                        name = "Накладная",
                        color = "#F44336", // Red
                        isSystem = true,
                        position = 6
                    ),
                    CategoryEntity(
                        id = 7,
                        name = "Акт",
                        color = "#00BCD4", // Cyan
                        isSystem = true,
                        position = 7
                    )
                )

                categoryDao.insertAll(defaultCategories)
                Timber.d("Предустановленные категории добавлены")
            } catch (e: Exception) {
                Timber.e(e, "Ошибка при добавлении предустановленных категорий")
            }
        }
    }
}

/**
 * Провайдер для AppDatabase с поддержкой Dagger Hilt
 */
@Singleton
class AppDatabaseProvider @Inject constructor(
    private val context: Context,
    private val encryptionKeyProvider: Provider<String?>
) {
    val database: AppDatabase by lazy {
        AppDatabase.getInstance(context, encryptionKeyProvider.get())
    }
}