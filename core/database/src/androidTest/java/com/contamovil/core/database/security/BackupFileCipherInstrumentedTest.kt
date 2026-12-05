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
        directory = File(context.cacheDir, "backup-cipher-tests-${System.nanoTime()}")
        assertTrue(directory.mkdirs())
        cipher = BackupFileCipher()
    }

    @After
    fun tearDown() {
        password.fill('\u0000')
        directory.deleteRecursively()
    }

    @Test
    fun encryptAndDecrypt_preservesMultiBlockContent() {
        val original = ByteArray(150_000)
        SecureRandom().nextBytes(original)

        val source = File(directory, "source.db").apply { writeBytes(original) }
        val encrypted = File(directory, "backup.cmbk")
        val restored = File(directory, "restored.db")

        cipher.encrypt(source, encrypted, password)
        assertTrue(encrypted.isFile)
        assertTrue(encrypted.length() > original.size)

        cipher.decrypt(encrypted, restored, password)
        assertArrayEquals(original, restored.readBytes())
    }

    @Test
    fun decrypt_withWrongPassword_failsAndRemovesPartialOutput() {
        val source = createSource("wrong-password-source.db", ByteArray(90_000) { it.toByte() })
        val encrypted = File(directory, "wrong-password.cmbk")
        val restored = File(directory, "wrong-password-restored.db")

        cipher.encrypt(source, encrypted, password)

        val error = assertThrows(IOException::class.java) {
            cipher.decrypt(encrypted, restored, "Otra-clave-invalida".toCharArray())
        }

        assertTrue(error.message.orEmpty().contains("contraseña", ignoreCase = true))
        assertFalse(restored.exists())
    }

    @Test
    fun decrypt_withModifiedCiphertext_failsAndRemovesPartialOutput() {
        val source = createSource("tamper-source.db", ByteArray(100_000) { (it * 7).toByte() })
        val encrypted = File(directory, "tampered.cmbk")
        val restored = File(directory, "tampered-restored.db")

        cipher.encrypt(source, encrypted, password)

        val bytes = encrypted.readBytes()
        val firstCiphertextByte = HEADER_SIZE
        bytes[firstCiphertextByte + 3] = (bytes[firstCiphertextByte + 3].toInt() xor 0x40).toByte()
        encrypted.writeBytes(bytes)

        assertThrows(IOException::class.java) {
            cipher.decrypt(encrypted, restored, password)
        }
        assertFalse(restored.exists())
    }

    @Test
    fun decrypt_withTruncatedFile_failsAndRemovesPartialOutput() {
        val source = createSource("truncated-source.db", ByteArray(100_000) { it.toByte() })
        val encrypted = File(directory, "truncated.cmbk")
        val restored = File(directory, "truncated-restored.db")

        cipher.encrypt(source, encrypted, password)
        val bytes = encrypted.readBytes()
        encrypted.writeBytes(bytes.copyOf(bytes.size - 7))

        assertThrows(IOException::class.java) {
            cipher.decrypt(encrypted, restored, password)
        }
        assertFalse(restored.exists())
    }

    @Test
    fun decrypt_withTrailingData_rejectsFile() {
        val source = createSource("trailing-source.db", ByteArray(70_000) { (it + 2).toByte() })
        val encrypted = File(directory, "trailing.cmbk")
        val restored = File(directory, "trailing-restored.db")

        cipher.encrypt(source, encrypted, password)
        encrypted.appendBytes(byteArrayOf(0x01, 0x02, 0x03))

        assertThrows(IOException::class.java) {
            cipher.decrypt(encrypted, restored, password)
        }
        assertFalse(restored.exists())
    }

    @Test
    fun encrypt_doesNotOverwriteExistingDestination() {
        val source = createSource("no-overwrite-source.db", ByteArray(1024) { 5 })
        val destination = File(directory, "already-exists.cmbk")
        val originalDestination = "preserve-me".toByteArray()
        destination.writeBytes(originalDestination)

        assertThrows(IOException::class.java) {
            cipher.encrypt(source, destination, password)
        }

        assertArrayEquals(originalDestination, destination.readBytes())
    }

    @Test
    fun encrypt_rejectsPasswordShorterThanMinimum() {
        val source = createSource("short-password-source.db", ByteArray(1024) { 9 })
        val destination = File(directory, "short-password.cmbk")

        assertThrows(IllegalArgumentException::class.java) {
            cipher.encrypt(source, destination, "short".toCharArray())
        }
        assertFalse(destination.exists())
    }

    private fun createSource(name: String, content: ByteArray): File {
        return File(directory, name).apply { writeBytes(content) }
    }

    companion object {
        private const val HEADER_SIZE = 4 + 1 + 4 + 4 + 8 + 16 + 8
    }
}
