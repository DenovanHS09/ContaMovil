package com.contamovil.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.contamovil.core.database.dao.ComprobanteDao
import com.contamovil.core.database.dao.CuentaDao
import com.contamovil.core.database.dao.InformeDao
import com.contamovil.core.database.dao.ProductoInventarioDao
import com.contamovil.core.database.dao.AlmacenInventarioDao
import com.contamovil.core.database.dao.ExistenciaInventarioDao
import com.contamovil.core.database.dao.ClienteInventarioDao
import com.contamovil.core.database.dao.PrecioInventarioDao
import com.contamovil.core.database.dao.MovimientoInventarioDao
import com.contamovil.core.database.dao.ConceptoInventarioDao
import com.contamovil.core.database.dao.FechaOperativaInventarioDao
import com.contamovil.core.database.dao.NormativaDao
import com.contamovil.core.database.dao.PerfilDao
import com.contamovil.core.database.entity.AsientoEntity
import com.contamovil.core.database.entity.CambioNormativoEntity
import com.contamovil.core.database.entity.ComprobanteEntity
import com.contamovil.core.database.entity.CuentaEntity
import com.contamovil.core.database.entity.CuentaVersionEntity
import com.contamovil.core.database.entity.NormaEntity
import com.contamovil.core.database.entity.PerfilEntidadEntity
import com.contamovil.core.database.entity.RevisionNormativaEntity
import com.contamovil.core.database.entity.ProductoEntity
import com.contamovil.core.database.entity.AlmacenEntity
import com.contamovil.core.database.entity.ExistenciaEntity
import com.contamovil.core.database.entity.ClienteInventarioEntity
import com.contamovil.core.database.entity.ListaPrecioEntity
import com.contamovil.core.database.entity.PrecioProductoEntity
import com.contamovil.core.database.entity.MovimientoInventarioEntity
import com.contamovil.core.database.entity.DetalleMovimientoInventarioEntity
import com.contamovil.core.database.entity.ConceptoInventarioEntity
import com.contamovil.core.database.entity.FechaOperativaInventarioEntity

@Database(
    entities = [
        CuentaEntity::class,
        ComprobanteEntity::class,
        AsientoEntity::class,
        NormaEntity::class,
        CuentaVersionEntity::class,
        CambioNormativoEntity::class,
        PerfilEntidadEntity::class,
        RevisionNormativaEntity::class,
        ProductoEntity::class,
        AlmacenEntity::class,
        ExistenciaEntity::class,
        ClienteInventarioEntity::class,
        ListaPrecioEntity::class,
        PrecioProductoEntity::class,
        MovimientoInventarioEntity::class,
        DetalleMovimientoInventarioEntity::class,
        ConceptoInventarioEntity::class,
        FechaOperativaInventarioEntity::class
    ],
    version = AppDatabase.VERSION,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun cuentaDao(): CuentaDao
    abstract fun comprobanteDao(): ComprobanteDao
    abstract fun informeDao(): InformeDao
    abstract fun normativaDao(): NormativaDao
    abstract fun perfilDao(): PerfilDao
    abstract fun productoInventarioDao(): ProductoInventarioDao
    abstract fun almacenInventarioDao(): AlmacenInventarioDao
    abstract fun existenciaInventarioDao(): ExistenciaInventarioDao
    abstract fun clienteInventarioDao(): ClienteInventarioDao
    abstract fun precioInventarioDao(): PrecioInventarioDao
    abstract fun movimientoInventarioDao(): MovimientoInventarioDao
    abstract fun conceptoInventarioDao(): ConceptoInventarioDao
    abstract fun fechaOperativaInventarioDao(): FechaOperativaInventarioDao

    companion object {
        const val NOMBRE = "contamovil.db"
        /** Versión actual del esquema. Cambiarla aquí al añadir una migración. */
        const val VERSION = 12
    }
}
