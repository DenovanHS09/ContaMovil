
package com.contamovil.core.database.security

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.IOException
import java.security.SecureRandom

@RunWith(AndroidJUnit4::class)
class BackupFileCipherInstrumentedTest {

    private lateinit var directory: File
    private lateinit var cipher: BackupFileCipher
    private val password = "ContaMovil-Backup-2026".toCharArray()

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        directory = File(context.cacheDir, "backup-cipher-v2-${System.nanoTime()}")
        assertTrue(directory.mkdirs())
        cipher = BackupFileCipher()
    }

    @After
    fun tearDown() {
        password.fill(0.toChar())
        directory.deleteRecursively()
    }

    @Test
    fun encryptAndDecrypt_preservesContentAndAuthenticatedRoomVersion() {
        val original = ByteArray(150_000).also(SecureRandom()::nextBytes)
        val source = createSource("source.db", original)
        val encrypted = File(directory, "backup-v2.cmbk")
        val restored = File(directory, "restored.db")

        cipher.encrypt(source, encrypted, password, schemaVersion = 9)
        val metadata = cipher.decrypt(encrypted, restored, password)

        assertArrayEquals(original, restored.readBytes())
        assertEquals(9, metadata.schemaVersion)
        assertEquals(original.size.toLong(), metadata.plaintextLength)
    }

    @Test
    fun decrypt_withWrongPassword_failsAndRemovesPartialOutput() {
        val source = createSource("wrong-source.db", ByteArray(90_000) { it.toByte() })
        val encrypted = File(directory, "wrong.cmbk")
        val restored = File(directory, "wrong-restored.db")
        cipher.encrypt(source, encrypted, password, schemaVersion = 9)

        assertThrows(IOException::class.java) {
            cipher.decrypt(encrypted, restored, "Otra-clave-invalida".toCharArray())
        }
        assertFalse(restored.exists())
    }

    @Test
    fun decrypt_withModifiedHeader_failsAuthentication() {
        val source = createSource("header-source.db", ByteArray(80_000) { 3 })
        val encrypted = File(directory, "header.cmbk")
        val restored = File(directory, "header-restored.db")
        cipher.encrypt(source, encrypted, password, schemaVersion = 9)

        val bytes = encrypted.readBytes()
        // schemaVersion comienza en el byte 5; se altera sin recalcular las etiquetas GCM.
        bytes[8] = (bytes[8].toInt() xor 0x01).toByte()
        encrypted.writeBytes(bytes)

        assertThrows(IOException::class.java) { cipher.decrypt(encrypted, restored, password) }
        assertFalse(restored.exists())
    }

    @Test
    fun decrypt_withModifiedCiphertext_failsAndCleansOutput() {
        val source = createSource("tamper-source.db", ByteArray(100_000) { (it * 7).toByte() })
        val encrypted = File(directory, "tampered.cmbk")
        val restored = File(directory, "tampered-restored.db")
        cipher.encrypt(source, encrypted, password, schemaVersion = 9)

        val bytes = encrypted.readBytes()
        bytes[HEADER_SIZE + 3] = (bytes[HEADER_SIZE + 3].toInt() xor 0x40).toByte()
        encrypted.writeBytes(bytes)

        assertThrows(IOException::class.java) { cipher.decrypt(encrypted, restored, password) }
        assertFalse(restored.exists())
    }

    @Test
    fun decrypt_withTruncatedFile_failsAndCleansOutput() {
        val source = createSource("truncated-source.db", ByteArray(100_000) { it.toByte() })
        val encrypted = File(directory, "truncated.cmbk")
        val restored = File(directory, "truncated-restored.db")
        cipher.encrypt(source, encrypted, password, schemaVersion = 9)
        encrypted.writeBytes(encrypted.readBytes().copyOf(encrypted.length().toInt() - 7))

        assertThrows(IOException::class.java) { cipher.decrypt(encrypted, restored, password) }
        assertFalse(restored.exists())
    }

    @Test
    fun decrypt_withTrailingData_rejectsFile() {
        val source = createSource("trailing-source.db", ByteArray(70_000) { (it + 2).toByte() })
        val encrypted = File(directory, "trailing.cmbk")
        val restored = File(directory, "trailing-restored.db")
        cipher.encrypt(source, encrypted, password, schemaVersion = 9)
        encrypted.appendBytes(byteArrayOf(1, 2, 3))

        assertThrows(IOException::class.java) { cipher.decrypt(encrypted, restored, password) }
        assertFalse(restored.exists())
    }

    @Test
    fun decrypt_rejectsProvisionalV1Format() {
        val legacy = File(directory, "legacy-v1.cmbk")
        legacy.writeBytes(byteArrayOf(0x43, 0x4d, 0x42, 0x4b, 0x01))
        val restored = File(directory, "legacy-restored.db")

        assertThrows(IOException::class.java) { cipher.decrypt(legacy, restored, password) }
        assertFalse(restored.exists())
    }

    @Test
    fun encrypt_doesNotOverwriteExistingDestination() {
        val source = createSource("no-overwrite-source.db", ByteArray(1024) { 5 })
        val destination = File(directory, "already-exists.cmbk")
        val original = "preserve-me".toByteArray()
        destination.writeBytes(original)

        assertThrows(IOException::class.java) {
            cipher.encrypt(source, destination, password, schemaVersion = 9)
        }
        assertArrayEquals(original, destination.readBytes())
    }

    @Test
    fun encrypt_rejectsInvalidSchemaVersion() {
        val source = createSource("invalid-schema-source.db", ByteArray(1024) { 7 })
        val destination = File(directory, "invalid-schema.cmbk")

        assertThrows(IllegalArgumentException::class.java) {
            cipher.encrypt(source, destination, password, schemaVersion = 0)
        }
        assertFalse(destination.exists())
    }

    @Test
    fun encrypt_rejectsShortPassword() {
        val source = createSource("short-password-source.db", ByteArray(1024) { 9 })
        val destination = File(directory, "short-password.cmbk")

        assertThrows(IllegalArgumentException::class.java) {
            cipher.encrypt(source, destination, "short".toCharArray(), schemaVersion = 9)
        }
        assertFalse(destination.exists())
    }

    private fun createSource(name: String, content: ByteArray): File =
        File(directory, name).apply { writeBytes(content) }

    companion object {
        private const val HEADER_SIZE = 4 + 1 + 4 + 4 + 4 + 8 + 16 + 8
    }
}
