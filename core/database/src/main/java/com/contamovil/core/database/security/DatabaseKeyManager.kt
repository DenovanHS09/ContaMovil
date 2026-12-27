
package com.contamovil.core.database.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.system.Os
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.security.KeyStore
import java.security.SecureRandom
import java.util.concurrent.locks.ReentrantLock
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlin.concurrent.withLock

/**
 * Gestiona la clave local utilizada por SQLCipher.
 *
 * La clave de la base de datos se genera aleatoriamente
 * y se protege mediante una clave AES almacenada en Android Keystore.
 *
 * La recuperación de una creación interrumpida requiere comprobar
 * previamente que la base de datos no está cifrada.
 */
class DatabaseKeyManager(context: Context) {

    private val directory =
        File(context.noBackupFilesDir, "database-security")

    private val keyFile =
        File(directory, "database-key-v1.bin")

    private val temporaryFile =
        File(directory, "database-key-v1.tmp")

    companion object {
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS =
            "com.contamovil.database.master.v1"

        private const val KEY_SIZE_BITS = 256
        private const val DATABASE_KEY_SIZE = 32
        private const val GCM_TAG_BITS = 128
        private const val GCM_IV_SIZE = 12
        private const val GCM_CIPHER_SIZE = 48

        private const val FORMAT_VERSION: Byte = 1

        private val MAGIC = byteArrayOf(
            0x43, 0x4D, 0x4B, 0x31
        )

        private val AAD =
            MAGIC + byteArrayOf(FORMAT_VERSION)

        private val SQLITE_HEADER =
            "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)

        /**
         * Bloqueo compartido por todas las instancias
         * de DatabaseKeyManager dentro del mismo proceso.
         */
        private val processLock = ReentrantLock()
    }

    /**
     * Lee y descifra la clave local existente.
     *
     * Devuelve null exclusivamente cuando no existe
     * ni el archivo protegido ni la clave maestra.
     */
    fun readDatabaseKey(): ByteArray? =
        processLock.withLock {
            readDatabaseKeyLocked()
        }

    private fun readDatabaseKeyLocked(): ByteArray? {
        val keyStore = loadKeyStore()

        if (!keyFile.exists()) {
            if (keyStore.containsAlias(KEY_ALIAS)) {
                throw IOException(
                    "Existe una clave maestra sin archivo de clave."
                )
            }

            return null
        }

        if (!keyStore.containsAlias(KEY_ALIAS)) {
            throw IOException(
                "No se encuentra la clave maestra de la base de datos."
            )
        }

        return decryptKeyFile(keyFile, keyStore)
    }

    /**
     * Recupera una creación de clave interrumpida.
     *
     * Solo permite eliminar una clave maestra huérfana
     * cuando se ha comprobado que la base de datos no está cifrada.
     *
     * Si existe una clave protegida válida, la devuelve.
     * Si se recupera un archivo temporal válido, lo promueve
     * al archivo definitivo y devuelve la clave.
     * Si no existe una clave recuperable, devuelve null.
     *
     * No crea una clave nueva automáticamente.
     */
    fun recoverInterruptedCreation(databaseFile: File): ByteArray? =
        processLock.withLock {

            if (keyFile.exists()) {
                return@withLock readDatabaseKeyLocked()
            }

            if (!isDatabasePlaintextOrAbsent(databaseFile)) {
                throw IOException(
                    "No se puede recuperar la clave: " +
                        "la base de datos no está identificada " +
                        "como SQLite sin cifrar."
                )
            }

            val keyStore = loadKeyStore()
            val hasMasterKey = keyStore.containsAlias(KEY_ALIAS)

            if (temporaryFile.exists()) {
                if (hasMasterKey) {
                    try {
                        val recoveredKey =
                            decryptKeyFile(temporaryFile, keyStore)

                        if (keyFile.exists()) {
                            recoveredKey.fill(0)

                            throw IOException(
                                "El archivo definitivo apareció durante la recuperación."
                            )
                        }

                        Os.rename(
                            temporaryFile.absolutePath,
                            keyFile.absolutePath
                        )

                        return@withLock recoveredKey

                    } catch (exception: Exception) {
                        if (exception is IOException &&
                            exception.message?.contains(
                                "apareció durante"
                            ) == true
                        ) {
                            throw exception
                        }

                        // El temporal no es recuperable.
                        // La base se ha comprobado como no cifrada.
                    }
                }

                if (!temporaryFile.delete() &&
                    temporaryFile.exists()
                ) {
                    throw IOException(
                        "No se pudo eliminar el archivo temporal incompleto."
                    )
                }
            }

            if (hasMasterKey) {
                keyStore.deleteEntry(KEY_ALIAS)
            }

            null
        }

    /**
     * Genera una clave aleatoria de 256 bits.
     *
     * Solo debe invocarse después de comprobar que no existe
     * una clave recuperable y que la base puede inicializarse
     * o convertirse de forma segura.
     */
    fun createDatabaseKey(): ByteArray =
        processLock.withLock {

            if (keyFile.exists()) {
                throw IOException(
                    "Ya existe un archivo de clave."
                )
            }

            val keyStore = loadKeyStore()

            if (keyStore.containsAlias(KEY_ALIAS)) {
                throw IOException(
                    "Ya existe una clave maestra en Android Keystore."
                )
            }

            var databaseKey: ByteArray? = null

            try {
                val wrappingKey = generateWrappingKey()

                databaseKey = ByteArray(DATABASE_KEY_SIZE)
                SecureRandom().nextBytes(databaseKey)

                val cipher = Cipher.getInstance("AES/GCM/NoPadding")

                cipher.init(
                    Cipher.ENCRYPT_MODE,
                    wrappingKey
                )

                cipher.updateAAD(AAD)

                val iv = cipher.iv
                    ?: throw IOException(
                        "No se pudo generar el vector de inicialización."
                    )

                if (iv.size != GCM_IV_SIZE) {
                    throw IOException(
                        "Longitud de vector de inicialización inesperada."
                    )
                }

                val encryptedKey = cipher.doFinal(databaseKey)

                val envelope = ByteBuffer.allocate(
                    MAGIC.size + 1 + GCM_IV_SIZE + encryptedKey.size
                ).apply {
                    put(MAGIC)
                    put(FORMAT_VERSION)
                    put(iv)
                    put(encryptedKey)
                }.array()

                if (!directory.exists() && !directory.mkdirs()) {
                    throw IOException(
                        "No se pudo crear el directorio de seguridad."
                    )
                }

                if (temporaryFile.exists() &&
                    !temporaryFile.delete()
                ) {
                    throw IOException(
                        "No se pudo limpiar el archivo temporal."
                    )
                }

                FileOutputStream(temporaryFile).use { output ->
                    output.write(envelope)
                    output.fd.sync()
                }

                if (keyFile.exists()) {
                    throw IOException(
                        "El archivo de clave apareció durante la creación."
                    )
                }

                Os.rename(
                    temporaryFile.absolutePath,
                    keyFile.absolutePath
                )

                databaseKey
                    ?: throw IOException(
                        "No se pudo recuperar la clave recién generada."
                    )

            } catch (exception: Exception) {

                databaseKey?.fill(0)

                runCatching {
                    temporaryFile.delete()
                }

                /*
                 * Si el archivo definitivo no existe,
                 * la clave todavía no ha sido entregada al
                 * código que podría cifrar la base de datos.
                 *
                 * Por tanto, en este bloque de error es seguro
                 * eliminar la clave maestra recién creada.
                 */
                if (!keyFile.exists()) {
                    runCatching {
                        keyStore.deleteEntry(KEY_ALIAS)
                    }
                }

                throw IOException(
                    "No se pudo crear la clave de la base de datos.",
                    exception
                )
            }
        }

    /**
     * Comprueba que el archivo de base de datos está ausente
     * o conserva una cabecera SQLite sin cifrar.
     *
     * Un archivo existente y vacío no demuestra que la base
     * sea SQLite sin cifrar: puede ser un archivo incompleto
     * dejado por una creación o conversión interrumpida.
     * Por seguridad, se considera un estado desconocido.
     */
    private fun isDatabasePlaintextOrAbsent(
        databaseFile: File
    ): Boolean {

        if (!databaseFile.exists()) {
            return true
        }

        if (!databaseFile.isFile) {
            return false
        }

        if (databaseFile.length() == 0L) {
            return false
        }

        if (databaseFile.length() < SQLITE_HEADER.size) {
            return false
        }

        val header = ByteArray(SQLITE_HEADER.size)

        FileInputStream(databaseFile).use { input ->
            var offset = 0

            while (offset < header.size) {
                val count = input.read(
                    header,
                    offset,
                    header.size - offset
                )

                if (count < 0) {
                    return false
                }

                offset += count
            }
        }

        return header.contentEquals(SQLITE_HEADER)
    }

    /**
     * Lee el contenedor cifrado y recupera la clave
     * mediante AES-256-GCM.
     */
    private fun decryptKeyFile(
        file: File,
        keyStore: KeyStore
    ): ByteArray {

        val envelope = try {
            file.readBytes()
        } catch (exception: Exception) {
            throw IOException(
                "No se pudo leer el archivo de clave.",
                exception
            )
        }

        val expectedSize =
            MAGIC.size + 1 + GCM_IV_SIZE + GCM_CIPHER_SIZE

        if (envelope.size != expectedSize) {
            throw IOException(
                "El archivo de clave tiene un tamaño inválido."
            )
        }

        val buffer = ByteBuffer.wrap(envelope)

        val magic = ByteArray(MAGIC.size)
        buffer.get(magic)

        if (!magic.contentEquals(MAGIC)) {
            throw IOException(
                "Formato de archivo de clave desconocido."
            )
        }

        val version = buffer.get()

        if (version != FORMAT_VERSION) {
            throw IOException(
                "Versión de archivo de clave no compatible."
            )
        }

        val iv = ByteArray(GCM_IV_SIZE)
        buffer.get(iv)

        val encryptedKey = ByteArray(GCM_CIPHER_SIZE)
        buffer.get(encryptedKey)

        val wrappingKey = keyStore.getKey(
            KEY_ALIAS,
            null
        ) as? SecretKey
            ?: throw IOException(
                "No se pudo recuperar la clave maestra."
            )

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")

        cipher.init(
            Cipher.DECRYPT_MODE,
            wrappingKey,
            GCMParameterSpec(GCM_TAG_BITS, iv)
        )

        cipher.updateAAD(AAD)

        val databaseKey = try {
            cipher.doFinal(encryptedKey)
        } catch (exception: Exception) {
            throw IOException(
                "No se pudo autenticar el archivo de clave.",
                exception
            )
        }

        if (databaseKey.size != DATABASE_KEY_SIZE) {
            databaseKey.fill(0)

            throw IOException(
                "La clave recuperada tiene una longitud inválida."
            )
        }

        return databaseKey
    }

    private fun loadKeyStore(): KeyStore {
        return KeyStore.getInstance(KEYSTORE_PROVIDER).apply {
            load(null)
        }
    }

    private fun generateWrappingKey(): SecretKey {
        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            KEYSTORE_PROVIDER
        )

        val specification = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or
                KeyProperties.PURPOSE_DECRYPT
        )
            .setKeySize(KEY_SIZE_BITS)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(
                KeyProperties.ENCRYPTION_PADDING_NONE
            )
            .setRandomizedEncryptionRequired(true)
            .setUserAuthenticationRequired(false)
            .build()

        generator.init(specification)

        return generator.generateKey()
    }
}
