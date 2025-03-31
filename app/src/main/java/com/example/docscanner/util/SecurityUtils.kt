package com.example.docscanner.utils

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Утилиты для обеспечения безопасности приложения
 */
@Singleton
class SecurityUtils @Inject constructor(private val context: Context) {

    companion object {
        private const val KEYSTORE_ALIAS = "docscanner_db_key"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val ENCRYPTION_BLOCK_MODE = KeyProperties.BLOCK_MODE_GCM
        private const val ENCRYPTION_PADDING = KeyProperties.ENCRYPTION_PADDING_NONE
        private const val ENCRYPTION_ALGORITHM = KeyProperties.KEY_ALGORITHM_AES
        private const val GCM_TAG_LENGTH = 128

        private const val PREFERENCES_NAME = "security_preferences"
        private val DB_PASSPHRASE_KEY = stringPreferencesKey("db_passphrase")
        private val DB_IV_KEY = stringPreferencesKey("db_iv")
    }

    private val dataStore: DataStore<Preferences> = PreferenceDataStoreFactory.create {
        context.preferencesDataStoreFile(PREFERENCES_NAME)
    }

    /**
     * Получить ключ шифрования для базы данных
     */
    fun getDatabaseEncryptionKey(): String? {
        return try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE)
            keyStore.load(null)

            // Если ключа еще нет, создаем его
            if (!keyStore.containsAlias(KEYSTORE_ALIAS)) {
                generateKey()
            }

            val preferences = runBlocking { dataStore.data.first() }
            val encryptedPassphrase = preferences[DB_PASSPHRASE_KEY]
            val iv = preferences[DB_IV_KEY]

            if (encryptedPassphrase == null || iv == null) {
                val passphrase = generateRandomPassphrase()
                saveEncryptedPassphrase(passphrase)
                passphrase
            } else {
                decryptPassphrase(encryptedPassphrase, iv)
            }
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Сгенерировать случайный пароль для базы данных
     */
    private fun generateRandomPassphrase(): String {
        val bytes = ByteArray(32)
        java.security.SecureRandom().nextBytes(bytes)
        return Base64.getEncoder().encodeToString(bytes)
    }

    /**
     * Сохранить зашифрованный пароль в хранилище
     */
    private fun saveEncryptedPassphrase(passphrase: String) {
        try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE)
            keyStore.load(null)
            val key = keyStore.getKey(KEYSTORE_ALIAS, null) as SecretKey

            val cipher = Cipher.getInstance(
                "$ENCRYPTION_ALGORITHM/$ENCRYPTION_BLOCK_MODE/$ENCRYPTION_PADDING"
            )
            cipher.init(Cipher.ENCRYPT_MODE, key)

            val encryptedPassphrase = cipher.doFinal(passphrase.toByteArray())
            val iv = cipher.iv

            runBlocking {
                dataStore.edit { preferences ->
                    preferences[DB_PASSPHRASE_KEY] = Base64.getEncoder().encodeToString(encryptedPassphrase)
                    preferences[DB_IV_KEY] = Base64.getEncoder().encodeToString(iv)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Расшифровать пароль
     */
    private fun decryptPassphrase(encryptedPassphraseBase64: String, ivBase64: String): String? {
        return try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE)
            keyStore.load(null)
            val key = keyStore.getKey(KEYSTORE_ALIAS, null) as SecretKey

            val encryptedPassphrase = Base64.getDecoder().decode(encryptedPassphraseBase64)
            val iv = Base64.getDecoder().decode(ivBase64)

            val cipher = Cipher.getInstance(
                "$ENCRYPTION_ALGORITHM/$ENCRYPTION_BLOCK_MODE/$ENCRYPTION_PADDING"
            )
            val spec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
            cipher.init(Cipher.DECRYPT_MODE, key, spec)

            val decryptedPassphrase = cipher.doFinal(encryptedPassphrase)
            String(decryptedPassphrase)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Сгенерировать новый ключ в Android Keystore
     */
    private fun generateKey() {
        val keyGenerator = KeyGenerator.getInstance(ENCRYPTION_ALGORITHM, ANDROID_KEYSTORE)

        val keyGenParameterSpec = KeyGenParameterSpec.Builder(
            KEYSTORE_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(ENCRYPTION_BLOCK_MODE)
            .setEncryptionPaddings(ENCRYPTION_PADDING)
            .setKeySize(256)
            .setUserAuthenticationRequired(false)
            .build()

        keyGenerator.init(keyGenParameterSpec)
        keyGenerator.generateKey()
    }
}