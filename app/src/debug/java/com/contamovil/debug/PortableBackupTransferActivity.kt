package com.contamovil.debug

import android.app.Activity
import android.content.Intent
import android.database.sqlite.SQLiteDatabase as FrameworkSQLiteDatabase
import android.os.Bundle
import android.text.InputType
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.contamovil.core.database.security.DatabaseEncryptionMigrator
import com.contamovil.core.database.security.DatabaseKeyManager
import com.contamovil.core.database.security.PortableBackupExporter
import com.contamovil.core.database.security.PortableBackupImporter
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.Executors
import net.zetetic.database.sqlcipher.SQLiteDatabase as SQLCipherDatabase

/**
 * Herramienta exclusiva de Debug para comprobar el transporte CMBK entre
 * instalaciones independientes. Trabaja solo en el sandbox de la variante
 * applicationIdSuffix=.debug y nunca abre la base Room de producción.
 *
 * El origen usa un conjunto de datos sintético. La prueba física valida el
 * transporte y la creación de una clave local distinta, no la migración Room.
 */
class PortableBackupTransferActivity : Activity() {

    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var passwordInput: EditText
    private lateinit var status: TextView
    private lateinit var keyManager: DatabaseKeyManager

    private val transferDirectory: File
        get() = File(filesDir, "portable-transfer-test")

    private val sourceDatabase: File
        get() = File(transferDirectory, "source-encrypted.db")

    private val destinationDatabase: File
        get() = File(transferDirectory, "destination-encrypted.db")

    private val pendingBackup: File
        get() = File(cacheDir, "portable-transfer-test.cmbk")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        keyManager = DatabaseKeyManager(this)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
        }
        val title = TextView(this).apply {
            text = "ContaMovil · Prueba portátil SQLCipher"
            textSize = 20f
        }
        val explanation = TextView(this).apply {
            text = "Herramienta Debug aislada. Usa datos sintéticos; no accede a Room ni a la base contable activa. Ejecuta Exportar en el teléfono de origen e Importar en el teléfono destino."
            textSize = 14f
        }
        passwordInput = EditText(this).apply {
            hint = "Contraseña CMBK (mínimo 12 caracteres)"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val exportButton = Button(this).apply {
            text = "Preparar y exportar CMBK"
            setOnClickListener { exportBackup() }
        }
        val importButton = Button(this).apply {
            text = "Importar CMBK recibido"
            setOnClickListener { openBackup() }
        }
        status = TextView(this).apply {
            text = "Listo. Selecciona la operación correspondiente a este dispositivo."
            textSize = 14f
        }

        listOf(title, explanation, passwordInput, exportButton, importButton, status).forEach {
            content.addView(
                it,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 20 }
            )
        }
        setContentView(ScrollView(this).apply { addView(content) })
    }

    private fun exportBackup() {
        val password = consumePassword()
        if (password.size < 12) {
            password.fill('\u0000')
            status.text = "La contraseña debe tener al menos 12 caracteres."
            return
        }
        status.text = "Preparando la base SQLCipher sintética y exportando…"
        executor.execute {
            var localKey: ByteArray? = null
            try {
                check(transferDirectory.exists() || transferDirectory.mkdirs()) {
                    "No se pudo crear el directorio privado de prueba."
                }
                localKey = keyManager.readDatabaseKey() ?: run {
                    check(!sourceDatabase.exists()) {
                        "Existe una base de origen sin una clave recuperable. No se regenerará la clave."
                    }
                    val plaintext = File(transferDirectory, "source-plaintext.db")
                    createSyntheticDatabase(plaintext)
                    val createdKey = keyManager.createDatabaseKey()
                    try {
                        DatabaseEncryptionMigrator().convert(
                            plaintext, sourceDatabase, createdKey, SCHEMA_VERSION
                        )
                    } finally {
                        plaintext.delete()
                        createdKey.fill(0)
                    }
                    keyManager.readDatabaseKey()
                        ?: error("No se pudo recuperar la clave local de origen.")
                }

                val key = checkNotNull(localKey)
                pendingBackup.delete()
                val metadata = PortableBackupExporter(this).exportBackup(
                    source = sourceDatabase,
                    destination = pendingBackup,
                    password = password,
                    databaseKey = key,
                    expectedVersion = SCHEMA_VERSION
                )
                val fingerprint = key.fingerprint()
                runOnUiThread {
                    status.text = "CMBK preparado. Esquema: ${metadata.schemaVersion}. Huella SHA-256 de la clave local de origen: $fingerprint. Ahora pulsa Importar en el otro teléfono y transfiere el archivo CMBK."
                    launchCreateDocument()
                }
            } catch (failure: Throwable) {
                runOnUiThread { status.text = "Error al exportar: ${failure.message}" }
            } finally {
                localKey?.fill(0)
                password.fill('\u0000')
            }
        }
    }

    private fun launchCreateDocument() {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/octet-stream"
            putExtra(Intent.EXTRA_TITLE, "contamovil-portable-test.cmbk")
        }
        startActivityForResult(intent, REQUEST_CREATE)
    }

    private fun openBackup() {
        val password = consumePassword()
        if (password.size < 12) {
            password.fill('\u0000')
            status.text = "La contraseña debe tener al menos 12 caracteres."
            return
        }
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
        pendingPassword = password
        startActivityForResult(intent, REQUEST_OPEN)
    }

    private var pendingPassword: CharArray? = null

    @Deprecated("SAF callback retained for compatibility with the minimum Android API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK || data?.data == null) {
            pendingPassword?.fill('\u0000')
            pendingPassword = null
            return
        }
        val uri = data.data ?: return
        if (requestCode == REQUEST_CREATE) {
            executor.execute {
                try {
                    contentResolver.openOutputStream(uri, "wt")?.use { output ->
                        pendingBackup.inputStream().use { input -> input.copyTo(output) }
                    } ?: error("No se pudo escribir el documento CMBK.")
                    runOnUiThread { status.text = "CMBK exportado. Transfiérelo al segundo teléfono junto con la contraseña." }
                } catch (failure: Throwable) {
                    runOnUiThread { status.text = "No se pudo guardar el CMBK: ${failure.message}" }
                }
            }
        } else if (requestCode == REQUEST_OPEN) {
            val password = pendingPassword ?: return
            pendingPassword = null
            status.text = "Importando y validando el respaldo…"
            executor.execute {
                try {
                    check(transferDirectory.exists() || transferDirectory.mkdirs()) {
                        "No se pudo crear el directorio privado de prueba."
                    }
                    check(!destinationDatabase.exists()) {
                        "Ya existe una base importada. No se sobrescribirá."
                    }
                    val key = keyManager.readDatabaseKey() ?: keyManager.createDatabaseKey()
                    val incoming = File(cacheDir, "incoming-portable-test.cmbk")
                    try {
                        contentResolver.openInputStream(uri)?.use { input ->
                            incoming.outputStream().use { output -> input.copyTo(output) }
                        } ?: error("No se pudo leer el CMBK seleccionado.")

                        val metadata = PortableBackupImporter(this).importBackup(
                            source = incoming,
                            destination = destinationDatabase,
                            password = password,
                            databaseKey = key,
                            maxSupportedSchemaVersion = SCHEMA_VERSION
                        )
                        val fingerprint = key.fingerprint()
                        val count = validateImportedDatabase(destinationDatabase, key)
                        key.fill(0)
                        runOnUiThread {
                            status.text = "IMPORTACIÓN CORRECTA. Esquema: ${metadata.schemaVersion}. Registros de prueba: $count. Huella SHA-256 de la clave local de destino: $fingerprint. Compárala con la huella del origen: deben ser diferentes."
                        }
                    } finally {
                        key.fill(0)
                        incoming.delete()
                        password.fill('\u0000')
                    }
                } catch (failure: Throwable) {
                    password.fill('\u0000')
                    runOnUiThread { status.text = "Error al importar: ${failure.message}" }
                }
            }
        }
    }

    private fun consumePassword(): CharArray {
        val chars = passwordInput.text.toString().toCharArray()
        passwordInput.text.clear()
        return chars
    }

    private fun createSyntheticDatabase(file: File) {
        file.delete()
        FrameworkSQLiteDatabase.openOrCreateDatabase(file.absolutePath, null).use { db ->
            db.execSQL("PRAGMA foreign_keys = ON")
            db.execSQL("CREATE TABLE cuentas (id INTEGER PRIMARY KEY, codigo TEXT NOT NULL, nombre TEXT NOT NULL)")
            db.execSQL("CREATE TABLE comprobantes (id INTEGER PRIMARY KEY, cuentaId INTEGER NOT NULL, concepto TEXT NOT NULL, FOREIGN KEY(cuentaId) REFERENCES cuentas(id))")
            db.execSQL("INSERT INTO cuentas VALUES (1, '101', 'Caja de prueba')")
            db.execSQL("INSERT INTO comprobantes VALUES (1, 1, 'Transferencia entre dispositivos')")
            db.version = SCHEMA_VERSION
        }
    }

    private fun validateImportedDatabase(file: File, key: ByteArray): Int {
        val keyHex = key.toHex()
        SQLCipherDatabase.openDatabase(
            file.absolutePath,
            keyHex.toByteArray(Charsets.UTF_8),
            null,
            SQLCipherDatabase.OPEN_READONLY,
            null
        ).use { db ->
            db.rawQuery("PRAGMA integrity_check", emptyArray<String>()).use { cursor ->
                check(cursor.moveToFirst() && cursor.getString(0) == "ok") {
                    "La comprobación de integridad SQLCipher falló."
                }
            }
            db.rawQuery("PRAGMA foreign_key_check", emptyArray<String>()).use { cursor ->
                check(!cursor.moveToFirst()) { "Se detectaron errores de claves foráneas." }
            }
            db.rawQuery("SELECT count(*) FROM comprobantes", emptyArray<String>()).use { cursor ->
                check(cursor.moveToFirst()) { "No se pudo consultar la tabla de comprobantes." }
                val count = cursor.getInt(0)
                check(count == 1) { "No se conservó el comprobante sintético esperado." }
                return count
            }
        }
    }

    private fun ByteArray.fingerprint(): String =
        MessageDigest.getInstance("SHA-256").digest(this).toHex()

    private fun ByteArray.toHex(): String {
        val alphabet = "0123456789abcdef"
        return buildString(size * 2) {
            for (byte in this@toHex) {
                val value = byte.toInt() and 0xff
                append(alphabet[value ushr 4])
                append(alphabet[value and 0x0f])
            }
        }
    }

    override fun onDestroy() {
        pendingPassword?.fill('\u0000')
        pendingPassword = null
        executor.shutdownNow()
        super.onDestroy()
    }

    private companion object {
        const val SCHEMA_VERSION = 9
        const val REQUEST_CREATE = 4101
        const val REQUEST_OPEN = 4102
    }
}
