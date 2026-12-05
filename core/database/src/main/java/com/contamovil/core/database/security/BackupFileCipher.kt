package com.contamovil.core.database.security

import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Cifrado autenticado de archivos portátiles de respaldo.
 *
 * Formato v1:
 * - Magic: CMBK
 * - Versión: 1
 * - Iteraciones PBKDF2
 * - Tamaño del bloque
 * - Longitud original
 * - Sal aleatoria de 16 bytes
 * - Prefijo aleatorio de nonce de 8 bytes
 * - Bloques cifrados individualmente con AES-256-GCM
 *
 * Cada bloque utiliza un nonce diferente y autentica la cabecera,
 * su posición y la longitud del bloque.
 *
 * El llamador debe usar destinos temporales y solo instalarlos
 * después de validar completamente la operación.
 */
class BackupFileCipher {

    companion object {
        private const val MAGIC = "CMBK"
        private const val FORMAT_VERSION = 1

        private const val PBKDF2_ITERATIONS = 600_000
        private const val KEY_SIZE_BITS = 256

        private const val SALT_SIZE = 16
        private const val NONCE_PREFIX_SIZE = 8
        private const val GCM_NONCE_SIZE = 12
        private const val GCM_TAG_SIZE = 16
        private const val GCM_TAG_BITS = 128

        private const val CHUNK_SIZE = 64 * 1024

        private const val HEADER_SIZE =
            4 + 1 + 4 + 4 + 8 + SALT_SIZE + NONCE_PREFIX_SIZE

        private const val MIN_PASSWORD_LENGTH = 12
        private const val MAX_PASSWORD_LENGTH = 1024

        private const val MAX_CHUNK_COUNT = 0x1_0000_0000L

        private const val KDF_ALGORITHM = "PBKDF2WithHmacSHA256"
        private const val CIPHER_ALGORITHM = "AES/GCM/NoPadding"

        private val random = SecureRandom()
    }

    /**
     * Cifra un archivo y crea un respaldo portátil.
     * No sobrescribe archivos existentes, incluso ante carreras
     * entre la comprobación inicial y la creación del destino.
     */
    @Throws(IOException::class)
    fun encrypt(
        source: File,
        destination: File,
        password: CharArray
    ) {
        validatePassword(password)
        validateFiles(source, destination)

        val plaintextLength = source.length()
        if (plaintextLength <= 0L) {
            throw IOException("No se puede respaldar un archivo vacío.")
        }

        val salt = ByteArray(SALT_SIZE).also(random::nextBytes)
        val noncePrefix = ByteArray(NONCE_PREFIX_SIZE).also(random::nextBytes)
        val header = createHeader(plaintextLength, salt, noncePrefix)

        var derivedKey: ByteArray? = null
        var destinationCreated = false

        try {
            derivedKey = deriveKey(password, salt)

            createDestinationExclusively(destination)
            destinationCreated = true

            FileInputStream(source).use { input ->
                FileOutputStream(destination).use { output ->
                    encryptStream(
                        input = input,
                        output = output,
                        plaintextLength = plaintextLength,
                        header = header,
                        noncePrefix = noncePrefix,
                        key = derivedKey
                    )
                    output.fd.sync()
                }
            }
        } catch (exception: Exception) {
            if (destinationCreated) {
                deleteDestination(destination, exception)
            }

            if (exception is IOException) throw exception
            throw IOException("No se pudo cifrar el respaldo.", exception)
        } finally {
            derivedKey?.fill(0)
            salt.fill(0)
            noncePrefix.fill(0)
            header.fill(0)
        }
    }

    /**
     * Descifra un respaldo portátil.
     * Una contraseña incorrecta o un archivo alterado producen
     * un error de autenticación. No sobrescribe destinos existentes.
     */
    @Throws(IOException::class)
    fun decrypt(
        source: File,
        destination: File,
        password: CharArray
    ) {
        validatePassword(password)
        validateFiles(source, destination)

        var derivedKey: ByteArray? = null
        var header: ByteArray? = null
        var salt: ByteArray? = null
        var noncePrefix: ByteArray? = null
        var destinationCreated = false

        try {
            FileInputStream(source).use { input ->
                header = readExactly(input, HEADER_SIZE)
                val metadata = parseHeader(header!!)

                salt = metadata.salt
                noncePrefix = metadata.noncePrefix
                derivedKey = deriveKey(password, salt!!)

                createDestinationExclusively(destination)
                destinationCreated = true

                FileOutputStream(destination).use { output ->
                    decryptStream(
                        input = input,
                        output = output,
                        plaintextLength = metadata.plaintextLength,
                        header = header!!,
                        noncePrefix = noncePrefix!!,
                        key = derivedKey!!
                    )
                    output.fd.sync()
                }
            }
        } catch (exception: Exception) {
            if (destinationCreated) {
                deleteDestination(destination, exception)
            }

            if (exception is IOException) throw exception

            if (exception is AEADBadTagException) {
                throw IOException(
                    "La contraseña es incorrecta o el respaldo fue alterado.",
                    exception
                )
            }

            throw IOException(
                "No se pudo validar o descifrar el respaldo.",
                exception
            )
        } finally {
            derivedKey?.fill(0)
            header?.fill(0)
            salt?.fill(0)
            noncePrefix?.fill(0)
        }
    }

    private data class Metadata(
        val plaintextLength: Long,
        val salt: ByteArray,
        val noncePrefix: ByteArray
    )

    private fun createHeader(
        plaintextLength: Long,
        salt: ByteArray,
        noncePrefix: ByteArray
    ): ByteArray {
        return ByteBuffer.allocate(HEADER_SIZE).apply {
            put(MAGIC.toByteArray(Charsets.US_ASCII))
            put(FORMAT_VERSION.toByte())
            putInt(PBKDF2_ITERATIONS)
            putInt(CHUNK_SIZE)
            putLong(plaintextLength)
            put(salt)
            put(noncePrefix)
        }.array()
    }

    private fun parseHeader(header: ByteArray): Metadata {
        if (header.size != HEADER_SIZE) {
            throw IOException("La cabecera del respaldo está incompleta.")
        }

        val buffer = ByteBuffer.wrap(header)
        val magic = ByteArray(4)
        buffer.get(magic)

        if (!magic.contentEquals(MAGIC.toByteArray(Charsets.US_ASCII))) {
            throw IOException("El archivo no es un respaldo de ContaMovil.")
        }

        val version = buffer.get().toInt() and 0xFF
        if (version != FORMAT_VERSION) {
            throw IOException("La versión del respaldo no es compatible.")
        }

        val iterations = buffer.int
        val chunkSize = buffer.int
        val plaintextLength = buffer.long

        if (iterations != PBKDF2_ITERATIONS) {
            throw IOException("Los parámetros de cifrado del respaldo no son compatibles.")
        }
        if (chunkSize != CHUNK_SIZE) {
            throw IOException("El tamaño de bloque del respaldo no es compatible.")
        }
        if (plaintextLength <= 0L) {
            throw IOException("La longitud del respaldo no es válida.")
        }

        val salt = ByteArray(SALT_SIZE)
        buffer.get(salt)

        val noncePrefix = ByteArray(NONCE_PREFIX_SIZE)
        buffer.get(noncePrefix)

        if (calculateChunkCount(plaintextLength) > MAX_CHUNK_COUNT) {
            salt.fill(0)
            noncePrefix.fill(0)
            throw IOException("El respaldo supera el tamaño máximo admitido.")
        }

        return Metadata(plaintextLength, salt, noncePrefix)
    }

    private fun encryptStream(
        input: InputStream,
        output: OutputStream,
        plaintextLength: Long,
        header: ByteArray,
        noncePrefix: ByteArray,
        key: ByteArray
    ) {
        output.write(header)

        val chunkCount = calculateChunkCount(plaintextLength)
        var remaining = plaintextLength
        var counter = 0L

        while (remaining > 0L) {
            val blockLength = minOf(CHUNK_SIZE.toLong(), remaining).toInt()
            val plaintext = readExactly(input, blockLength)

            try {
                val encrypted = encryptBlock(
                    plaintext,
                    header,
                    noncePrefix,
                    key,
                    counter
                )
                try {
                    output.write(encrypted)
                } finally {
                    encrypted.fill(0)
                }
            } finally {
                plaintext.fill(0)
            }

            remaining -= blockLength
            counter++
        }

        if (counter != chunkCount) {
            throw IOException("No se completó el cifrado del respaldo.")
        }
        if (input.read() != -1) {
            throw IOException(
                "El archivo original cambió durante la creación del respaldo."
            )
        }
    }

    private fun decryptStream(
        input: InputStream,
        output: OutputStream,
        plaintextLength: Long,
        header: ByteArray,
        noncePrefix: ByteArray,
        key: ByteArray
    ) {
        val chunkCount = calculateChunkCount(plaintextLength)
        var remaining = plaintextLength
        var counter = 0L

        while (remaining > 0L) {
            val blockLength = minOf(CHUNK_SIZE.toLong(), remaining).toInt()
            val encrypted = readExactly(input, blockLength + GCM_TAG_SIZE)

            val plaintext = try {
                decryptBlock(
                    encrypted,
                    header,
                    noncePrefix,
                    key,
                    counter,
                    blockLength
                )
            } finally {
                encrypted.fill(0)
            }

            try {
                output.write(plaintext)
            } finally {
                plaintext.fill(0)
            }

            remaining -= blockLength
            counter++
        }

        if (counter != chunkCount) {
            throw IOException("El respaldo está incompleto.")
        }
        if (input.read() != -1) {
            throw IOException("El respaldo contiene datos adicionales no válidos.")
        }
    }

    private fun encryptBlock(
        plaintext: ByteArray,
        header: ByteArray,
        noncePrefix: ByteArray,
        key: ByteArray,
        counter: Long
    ): ByteArray {
        val cipher = Cipher.getInstance(CIPHER_ALGORITHM)
        cipher.init(
            Cipher.ENCRYPT_MODE,
            SecretKeySpec(key, "AES"),
            GCMParameterSpec(
                GCM_TAG_BITS,
                createNonce(noncePrefix, counter)
            )
        )
        cipher.updateAAD(createAssociatedData(header, counter, plaintext.size))
        return cipher.doFinal(plaintext)
    }

    private fun decryptBlock(
        encrypted: ByteArray,
        header: ByteArray,
        noncePrefix: ByteArray,
        key: ByteArray,
        counter: Long,
        expectedPlaintextLength: Int
    ): ByteArray {
        val cipher = Cipher.getInstance(CIPHER_ALGORITHM)
        cipher.init(
            Cipher.DECRYPT_MODE,
            SecretKeySpec(key, "AES"),
            GCMParameterSpec(
                GCM_TAG_BITS,
                createNonce(noncePrefix, counter)
            )
        )
        cipher.updateAAD(
            createAssociatedData(header, counter, expectedPlaintextLength)
        )

        val plaintext = cipher.doFinal(encrypted)
        if (plaintext.size != expectedPlaintextLength) {
            plaintext.fill(0)
            throw IOException("Un bloque del respaldo tiene una longitud inválida.")
        }
        return plaintext
    }

    private fun createNonce(
        prefix: ByteArray,
        counter: Long
    ): ByteArray {
        if (counter < 0L || counter >= MAX_CHUNK_COUNT) {
            throw IOException("Contador de bloques no válido.")
        }
        return ByteBuffer.allocate(GCM_NONCE_SIZE).apply {
            put(prefix)
            putInt(counter.toInt())
        }.array()
    }

    private fun createAssociatedData(
        header: ByteArray,
        counter: Long,
        plaintextLength: Int
    ): ByteArray {
        return ByteBuffer.allocate(header.size + 8).apply {
            put(header)
            putInt(counter.toInt())
            putInt(plaintextLength)
        }.array()
    }

    private fun deriveKey(
        password: CharArray,
        salt: ByteArray
    ): ByteArray {
        val specification = PBEKeySpec(
            password,
            salt,
            PBKDF2_ITERATIONS,
            KEY_SIZE_BITS
        )
        return try {
            val factory = SecretKeyFactory.getInstance(KDF_ALGORITHM)
            factory.generateSecret(specification).encoded
        } catch (exception: GeneralSecurityException) {
            throw IOException(
                "El dispositivo no pudo derivar la clave del respaldo.",
                exception
            )
        } finally {
            specification.clearPassword()
        }
    }

    private fun validatePassword(password: CharArray) {
        require(password.size in MIN_PASSWORD_LENGTH..MAX_PASSWORD_LENGTH) {
            "La contraseña debe tener entre 12 y 1024 caracteres."
        }
    }

    private fun validateFiles(source: File, destination: File) {
        if (!source.isFile || !source.canRead()) {
            throw IOException("No se puede leer el archivo de origen.")
        }
        if (source.canonicalFile == destination.canonicalFile) {
            throw IOException("El origen y el destino no pueden ser el mismo archivo.")
        }
        if (destination.exists()) {
            throw IOException("El archivo de destino ya existe.")
        }

        val parent = destination.parentFile
            ?: throw IOException("No se encontró la carpeta de destino.")
        if (!parent.exists() && !parent.mkdirs()) {
            throw IOException("No se pudo preparar la carpeta de destino.")
        }
        if (!parent.isDirectory) {
            throw IOException("La carpeta de destino no es válida.")
        }
    }

    /**
     * createNewFile() reserva el destino de forma exclusiva. Así evitamos
     * truncar un archivo ajeno si aparece después de validateFiles().
     */
    private fun createDestinationExclusively(destination: File) {
        if (!destination.createNewFile()) {
            throw IOException("El archivo de destino ya existe.")
        }
    }

    private fun calculateChunkCount(length: Long): Long {
        if (length <= 0L) return 0L
        return ((length - 1L) / CHUNK_SIZE) + 1L
    }

    private fun readExactly(input: InputStream, length: Int): ByteArray {
        val result = ByteArray(length)
        var offset = 0

        while (offset < length) {
            val count = input.read(result, offset, length - offset)

            if (count < 0) {
                result.fill(0)
                throw IOException("El respaldo está incompleto o truncado.")
            }

            if (count == 0) {
                val singleByte = input.read()
                if (singleByte < 0) {
                    result.fill(0)
                    throw IOException("El respaldo está incompleto o truncado.")
                }
                result[offset] = singleByte.toByte()
                offset++
            } else {
                offset += count
            }
        }
        return result
    }

    private fun deleteDestination(file: File, originalException: Exception) {
        if (file.exists() && !file.delete()) {
            originalException.addSuppressed(
                IOException(
                    "No se pudo eliminar el archivo temporal incompleto: ${file.name}"
                )
            )
        }
    }
}
