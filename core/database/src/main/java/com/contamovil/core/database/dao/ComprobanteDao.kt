package com.contamovil.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.contamovil.core.database.entity.AsientoEntity
import com.contamovil.core.database.entity.ComprobanteEntity
import kotlinx.coroutines.flow.Flow
import java.time.DateTimeException
import java.time.LocalDate

data class NuevoAsiento(
    val cuentaId: Long,
    val debito: Long,
    val credito: Long,
    val descripcion: String
)

data class ComprobanteResumen(
    val id: Long,
    val numero: Int,
    val fecha: Long,
    val concepto: String,
    val total: Long,
    val modificadoEn: Long? = null,
    val anuladoEn: Long? = null,
    val motivoAnulacion: String? = null
)

data class LineaDetalle(
    val codigo: String,
    val cuenta: String,
    val debito: Long,
    val credito: Long,
    val descripcion: String
)

@Dao
abstract class ComprobanteDao {

    @Insert
    protected abstract suspend fun insertarComprobante(comprobante: ComprobanteEntity): Long

    @Insert
    protected abstract suspend fun insertarAsientos(asientos: List<AsientoEntity>)

    @Query("SELECT COALESCE(MAX(numero), 0) + 1 FROM comprobantes")
    protected abstract suspend fun siguienteNumero(): Int

    @Query("SELECT COUNT(*) FROM cuentas WHERE id IN (:ids) AND activa = 1 AND aceptaMovimientos = 1")
    protected abstract suspend fun contarCuentasMovimientoValidas(ids: List<Long>): Int

    /** Defensa final en la capa de persistencia; se ejecuta dentro de la transacción. */
    protected suspend fun validarAntesDePersistir(fecha: Long, concepto: String, lineas: List<NuevoAsiento>) {
        try {
            LocalDate.ofEpochDay(fecha)
        } catch (_: DateTimeException) {
            throw IllegalArgumentException("La fecha del comprobante no es válida")
        }
        require(concepto.isNotBlank()) { "El concepto del comprobante es obligatorio" }
        require(lineas.size >= 2) { "Un comprobante necesita al menos dos líneas" }
        for ((indice, linea) in lineas.withIndex()) {
            val numero = indice + 1
            require(linea.cuentaId > 0L) { "Línea $numero: la cuenta no es válida" }
            require(linea.debito >= 0L && linea.credito >= 0L) {
                "Línea $numero: los importes no pueden ser negativos"
            }
            require((linea.debito > 0L) xor (linea.credito > 0L)) {
                "Línea $numero: debe tener un importe positivo en débito o en crédito, pero no en ambos"
            }
        }
        val ids = lineas.map { it.cuentaId }.distinct()
        require(contarCuentasMovimientoValidas(ids) == ids.size) {
            "Una o más cuentas no existen, están inactivas o no admiten movimientos"
        }
        val totalDebito = lineas.fold(0L) { total, linea -> Math.addExact(total, linea.debito) }
        val totalCredito = lineas.fold(0L) { total, linea -> Math.addExact(total, linea.credito) }
        require(totalDebito > 0L && totalCredito > 0L && totalDebito == totalCredito) {
            "El comprobante no cuadra: débitos distintos de créditos o importe total cero"
        }
    }

    /** Guarda el comprobante y todas sus líneas en una sola transacción. */
    @Transaction
    open suspend fun crear(fecha: Long, concepto: String, lineas: List<NuevoAsiento>): Long {
        validarAntesDePersistir(fecha, concepto, lineas)
        val id = insertarComprobante(
            ComprobanteEntity(
                numero = siguienteNumero(),
                fecha = fecha,
                concepto = concepto,
                creadoEn = System.currentTimeMillis()
            )
        )
        insertarAsientos(
            lineas.map {
                AsientoEntity(
                    comprobanteId = id,
                    cuentaId = it.cuentaId,
                    debito = it.debito,
                    credito = it.credito,
                    descripcion = it.descripcion
                )
            }
        )
        return id
    }

    @Query("SELECT * FROM comprobantes WHERE id = :id")
    abstract suspend fun obtener(id: Long): ComprobanteEntity?

    @Query("SELECT * FROM asientos WHERE comprobanteId = :id ORDER BY id")
    abstract suspend fun asientosDe(id: Long): List<AsientoEntity>

    @Query("UPDATE comprobantes SET fecha = :fecha, concepto = :concepto, modificadoEn = :ahora WHERE id = :id AND anuladoEn IS NULL")
    protected abstract suspend fun actualizarCabecera(id: Long, fecha: Long, concepto: String, ahora: Long): Int

    @Query("UPDATE comprobantes SET anuladoEn = :ahora, motivoAnulacion = :motivo WHERE id = :id AND anuladoEn IS NULL")
    abstract suspend fun anular(id: Long, ahora: Long, motivo: String): Int

    @Query("DELETE FROM asientos WHERE comprobanteId = :id")
    protected abstract suspend fun borrarAsientos(id: Long)

    /**
     * Sustituye la fecha, el concepto y las líneas de un comprobante existente. Conserva su número.
     * Todo ocurre en una sola transacción: si algo falla, el comprobante queda como estaba.
     */
    @Transaction
    open suspend fun actualizar(id: Long, fecha: Long, concepto: String, lineas: List<NuevoAsiento>) {
        validarAntesDePersistir(fecha, concepto, lineas)
        val actualizadas = actualizarCabecera(id, fecha, concepto, System.currentTimeMillis())
        check(actualizadas == 1) { "El comprobante no existe o está anulado y no puede editarse" }
        borrarAsientos(id)
        insertarAsientos(
            lineas.map {
                AsientoEntity(
                    comprobanteId = id,
                    cuentaId = it.cuentaId,
                    debito = it.debito,
                    credito = it.credito,
                    descripcion = it.descripcion
                )
            }
        )
    }

    /** No existe eliminación física de comprobantes: se conservan cabecera y asientos. */

    @Query(
        """
        SELECT c.id AS id, c.numero AS numero, c.fecha AS fecha, c.concepto AS concepto,
               COALESCE(SUM(a.debito), 0) AS total, c.modificadoEn AS modificadoEn,
               c.anuladoEn AS anuladoEn, c.motivoAnulacion AS motivoAnulacion
        FROM comprobantes c
        LEFT JOIN asientos a ON a.comprobanteId = c.id
        GROUP BY c.id
        ORDER BY c.fecha DESC, c.numero DESC
        """
    )
    abstract fun observarResumenes(): Flow<List<ComprobanteResumen>>

    @Query(
        """
        SELECT cu.codigo AS codigo, cu.nombre AS cuenta, a.debito AS debito,
               a.credito AS credito, a.descripcion AS descripcion
        FROM asientos a
        JOIN cuentas cu ON cu.id = a.cuentaId
        WHERE a.comprobanteId = :id
        ORDER BY a.id
        """
    )
    abstract suspend fun detalle(id: Long): List<LineaDetalle>
}
