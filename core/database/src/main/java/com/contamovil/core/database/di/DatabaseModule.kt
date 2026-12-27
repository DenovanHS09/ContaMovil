package com.contamovil.core.database.di

import android.content.Context
import com.contamovil.core.database.AppDatabase
import com.contamovil.core.database.RespaldoManager
import com.contamovil.core.database.dao.ComprobanteDao
import com.contamovil.core.database.dao.CuentaDao
import com.contamovil.core.database.dao.InformeDao
import com.contamovil.core.database.dao.NormativaDao
import com.contamovil.core.database.dao.PerfilDao
import com.contamovil.core.database.dao.ProductoInventarioDao
import com.contamovil.core.database.dao.AlmacenInventarioDao
import com.contamovil.core.database.dao.ExistenciaInventarioDao
import com.contamovil.core.database.dao.ClienteInventarioDao
import com.contamovil.core.database.dao.PrecioInventarioDao
import com.contamovil.core.database.dao.MovimientoInventarioDao
import com.contamovil.core.database.dao.ConceptoInventarioDao
import com.contamovil.core.database.dao.FechaOperativaInventarioDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        // Primero se completa cualquier restauración CMBK interrumpida.
        RespaldoManager.recuperarRestauracionPendiente(context)

        // Después se inspecciona y, si corresponde, recupera la transacción
        // experimental SQLite/SQLCipher antes de que Room abra el archivo.
        return DatabaseStartupRoomProvider(context).open()
    }

    @Provides
    fun provideCuentaDao(db: AppDatabase): CuentaDao = db.cuentaDao()

    @Provides
    fun provideComprobanteDao(db: AppDatabase): ComprobanteDao = db.comprobanteDao()

    @Provides
    fun provideInformeDao(db: AppDatabase): InformeDao = db.informeDao()

    @Provides
    fun provideNormativaDao(db: AppDatabase): NormativaDao = db.normativaDao()

    @Provides
    fun providePerfilDao(db: AppDatabase): PerfilDao = db.perfilDao()

    @Provides fun provideProductoInventarioDao(db: AppDatabase): ProductoInventarioDao = db.productoInventarioDao()
    @Provides fun provideAlmacenInventarioDao(db: AppDatabase): AlmacenInventarioDao = db.almacenInventarioDao()
    @Provides fun provideExistenciaInventarioDao(db: AppDatabase): ExistenciaInventarioDao = db.existenciaInventarioDao()
    @Provides fun provideClienteInventarioDao(db: AppDatabase): ClienteInventarioDao = db.clienteInventarioDao()
    @Provides fun providePrecioInventarioDao(db: AppDatabase): PrecioInventarioDao = db.precioInventarioDao()
    @Provides fun provideMovimientoInventarioDao(db: AppDatabase): MovimientoInventarioDao = db.movimientoInventarioDao()
    @Provides fun provideConceptoInventarioDao(db: AppDatabase): ConceptoInventarioDao = db.conceptoInventarioDao()
    @Provides fun provideFechaOperativaInventarioDao(db: AppDatabase): FechaOperativaInventarioDao = db.fechaOperativaInventarioDao()
}
