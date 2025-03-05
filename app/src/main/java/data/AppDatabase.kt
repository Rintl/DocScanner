package com.example.docscanner.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.docscanner.data.converters.DateConverter
import com.example.docscanner.data.daos.CategoryDao
import com.example.docscanner.data.daos.DocumentDao
import com.example.docscanner.data.daos.DocumentTagDao
import com.example.docscanner.data.daos.TagDao
import com.example.docscanner.data.entities.CategoryEntity
import com.example.docscanner.data.entities.DocumentEntity
import com.example.docscanner.data.entities.DocumentTagCrossRef
import com.example.docscanner.data.entities.TagEntity
import net.sqlcipher.database.SQLiteDatabase
import net.sqlcipher.database.SupportFactory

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
@TypeConverters(DateConverter::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun documentDao(): DocumentDao
    abstract fun categoryDao(): CategoryDao
    abstract fun tagDao(): TagDao
    abstract fun documentTagDao(): DocumentTagDao

    companion object {
        private const val DATABASE_NAME = "docscanner_db"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context, passphrase: String? = null): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = buildDatabase(context, passphrase)
                INSTANCE = instance
                instance
            }
        }

        private fun buildDatabase(context: Context, passphrase: String?): AppDatabase {
            val builder = Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                DATABASE_NAME
            )
                .fallbackToDestructiveMigration()
                .addCallback(object : RoomDatabase.Callback() {
                    // Здесь можно добавить код для инициализации базы данных
                })

            // Добавляем шифрование, если предоставлен пароль
            passphrase?.let {
                val passphraseBytes = SQLiteDatabase.getBytes(it.toCharArray())
                val factory = SupportFactory(passphraseBytes)
                builder.openHelperFactory(factory)
            }

            return builder.build()
        }
    }
}