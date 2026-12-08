package com.contamovil.core.database.di

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteOpenHelper
import com.contamovil.core.database.AppDatabase
import com.contamovil.core.database.MIGRACION_1_2
import com.contamovil.core.database.MIGRACION_2_3
import com.contamovil.core.database.MIGRACION_3_4
import com.contamovil.core.database.MIGRACION_4_5
import com.contamovil.core.database.MIGRACION_5_6
import com.contamovil.core.database.MIGRACION_6_7
import com.contamovil.core.database.MIGRACION_7_8
import com.contamovil.core.database.MIGRACION_8_9
import com.contamovil.core.database.security.DatabaseEncryptionMigrationOrchestrator
import com.contamovil.core.database.security.DatabaseKeyManager
import com.contamovil.core.database.security.DatabaseStartupAction
import com.contamovil.core.database.security.DatabaseStartupFlow
import com.contamovil.core.database.security.DatabaseStartupInspector
import java.io.File
import java.io.IOException
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

/**
 * Abre Room exclusivamente sobre SQLCipher.
 *
 * Las bases SQLite existentes se convierten transaccionalmente antes de que
 * Room vuelva a abrirlas. La clave local se recupera desde Android Keystore y
 * nunca se sustituye si existe material previo que no pueda autenticarse.
 *
 * El flujo CMBK debe usar la misma clave local al exportar/importar; la
 * compatibilidad de ese flujo se integra en RespaldoManager por separado
 * dentro de esta misma unidad de trabajo.
 */
class DatabaseStartupRoomProvider(
    private val context: Context,
    private val databaseName: String = AppDatabase.NOMBRE
) {

    private val databaseFile: File
        get() = context.getDatabasePath(databaseName)

    fun open(): AppDatabase {
        System.loadLibrary(SQLCIPHER_LIBRARY)

        val keyManager = DatabaseKeyManager(context)
        // Resuelve una creación de clave interrumpida solo cuando el archivo
        // activo está ausente o sigue siendo SQLite convencional.
        val recoveredKey = keyManager.recoverInterruptedCreation(databaseFile)

        try {
            val assessment = DatabaseStartupFlow(
                inspector = DatabaseStartupInspector(context)
            ).recoverAndAssess(databaseFile)

            val databaseKey = when (assessment.decision.action) {
                DatabaseStartupAction.INITIALIZE_NEW_DATABASE,
                DatabaseStartupAction.OPEN_PLAINTEXT_AND_PREPARE_ENCRYPTION ->
                    recoveredKey ?: keyManager.createDatabaseKey()

                DatabaseStartupAction.OPEN_SQLCIPHER ->
                    recoveredKey ?: throw IOException(
                        "La base SQLCipher fue reconocida, pero no se pudo recuperar su clave local."
                    )

                DatabaseStartupAction.RECOVER_PENDING_ROLLBACK,
                DatabaseStartupAction.STOP_AND_PRESERVE_STATE ->
                    throw IOException(
                        "El arranque de la base de datos se detuvo de forma segura: " +
                            assessment.decision.reason
                    )
            }

            try {
                when (assessment.decision.action) {
                    DatabaseStartupAction.OPEN_PLAINTEXT_AND_PREPARE_ENCRYPTION -> {
                        // Primero aplica las migraciones Room pendientes sobre SQLite;
                        // el conversor SQLCipher trabaja con el esquema vigente.
                        upgradePlaintextRoomSchema()
                        DatabaseEncryptionMigrationOrchestrator().migrate(
                            active = databaseFile,
                            databaseKey = databaseKey,
                            expectedVersion = AppDatabase.VERSION
                        )
                    }

                    DatabaseStartupAction.INITIALIZE_NEW_DATABASE,
                    DatabaseStartupAction.OPEN_SQLCIPHER -> Unit

                    DatabaseStartupAction.RECOVER_PENDING_ROLLBACK,
                    DatabaseStartupAction.STOP_AND_PRESERVE_STATE -> error(
                        "La decisión de arranque no permite abrir Room."
                    )
                }

                return openEncryptedRoom(databaseKey)
            } finally {
                databaseKey.fill(0)
            }
        } finally {
            recoveredKey?.fill(0)
        }
    }

    private fun upgradePlaintextRoomSchema() {
        val plaintextDatabase = Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            databaseName
        )
            .addMigrations(
                MIGRACION_1_2,
                MIGRACION_2_3,
                MIGRACION_3_4,
                MIGRACION_4_5,
                MIGRACION_5_6,
                MIGRACION_6_7,
                MIGRACION_7_8,
                MIGRACION_8_9
            )
            .build()
        try {
            plaintextDatabase.openHelper.writableDatabase
        } finally {
            plaintextDatabase.close()
        }
    }

    private fun openEncryptedRoom(databaseKey: ByteArray): AppDatabase {
        val passphrase = databaseKey.toSqlCipherPassphrase()
        val factory: SupportSQLiteOpenHelper.Factory =
            SupportOpenHelperFactory(passphrase)

        val database = Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            databaseName
        )
            .openHelperFactory(factory)
            .addMigrations(
                MIGRACION_1_2,
                MIGRACION_2_3,
                MIGRACION_3_4,
                MIGRACION_4_5,
                MIGRACION_5_6,
                MIGRACION_6_7,
                MIGRACION_7_8,
                MIGRACION_8_9
            )
            .build()

        try {
            // Fuerza la apertura mientras el material de clave está disponible.
            // La factory conserva la passphrase necesaria para la conexión Room.
            database.openHelper.writableDatabase
            return database
        } catch (exception: Exception) {
            database.close()
            passphrase.fill(0)
            throw IOException(
                "No se pudo abrir Room sobre SQLCipher; la base y la clave se conservan.",
                exception
            )
        }
    }

    private fun ByteArray.toSqlCipherPassphrase(): ByteArray {
        val alphabet = "0123456789ABCDEF"
        return buildString(size * 2) {
            for (byte in this@toSqlCipherPassphrase) {
                val value = byte.toInt() and 0xFF
                append(alphabet[value ushr 4])
                append(alphabet[value and 0x0F])
            }
        }.toByteArray(Charsets.UTF_8)
    }

    private companion object {
        const val SQLCIPHER_LIBRARY = "sqlcipher"
    }
}
