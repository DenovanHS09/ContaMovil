package com.contamovil.core.database.di

import android.content.Context
import androidx.room.Room
import com.contamovil.core.database.AppDatabase
import com.contamovil.core.database.MIGRACION_1_2
import com.contamovil.core.database.MIGRACION_2_3
import com.contamovil.core.database.MIGRACION_3_4
import com.contamovil.core.database.MIGRACION_4_5
import com.contamovil.core.database.MIGRACION_5_6
import com.contamovil.core.database.MIGRACION_6_7
import com.contamovil.core.database.MIGRACION_7_8
import com.contamovil.core.database.MIGRACION_8_9
import com.contamovil.core.database.security.DatabaseStartupAction
import com.contamovil.core.database.security.DatabaseStartupFlow
import com.contamovil.core.database.security.DatabaseStartupInspector
import java.io.File
import java.io.IOException

/**
 * Evalúa y recupera el estado de la base antes de permitir que Room la abra.
 *
 * SQLCipher continúa deshabilitado en producción: el flujo reconoce una base
 * cifrada de forma autenticada, pero se detiene hasta que CMBK pueda exportar
 * y restaurar de forma compatible con una base cifrada.
 */
class DatabaseStartupRoomProvider(
    private val context: Context,
    private val databaseName: String = AppDatabase.NOMBRE
) {

    private val databaseFile: File
        get() = context.getDatabasePath(databaseName)

    fun open(): AppDatabase {
        val assessment = DatabaseStartupFlow(
            inspector = DatabaseStartupInspector(context)
        ).recoverAndAssess(databaseFile)

        when (assessment.decision.action) {
            DatabaseStartupAction.INITIALIZE_NEW_DATABASE,
            DatabaseStartupAction.OPEN_PLAINTEXT_AND_PREPARE_ENCRYPTION -> {
                // La clave preexistente, si la hay, no se sustituye ni se elimina.
                // La conversión a SQLCipher requiere una fase posterior compatible con CMBK.
            }

            DatabaseStartupAction.OPEN_SQLCIPHER -> {
                throw IOException(
                    "Se detectó una base SQLCipher válida, pero su apertura en producción " +
                        "permanece deshabilitada hasta completar la compatibilidad CMBK. " +
                        "No se modificó la base ni el material de clave."
                )
            }

            DatabaseStartupAction.RECOVER_PENDING_ROLLBACK,
            DatabaseStartupAction.STOP_AND_PRESERVE_STATE -> {
                throw IOException(
                    "El arranque de la base de datos se detuvo de forma segura: " +
                        assessment.decision.reason
                )
            }
        }

        return Room.databaseBuilder(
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
    }
}
