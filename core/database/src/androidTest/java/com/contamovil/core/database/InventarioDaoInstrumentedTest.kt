package com.contamovil.core.database

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.contamovil.core.database.dao.NuevaLineaMovimiento
import com.contamovil.core.database.dao.NuevoMovimientoInventario
import com.contamovil.core.database.entity.AlmacenEntity
import com.contamovil.core.database.entity.ProductoEntity
import com.contamovil.core.database.entity.ListaPrecioEntity
import com.contamovil.core.database.entity.PrecioProductoEntity
import com.contamovil.core.database.inventory.InventarioPrecision
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class InventarioDaoInstrumentedTest {
    private lateinit var db: AppDatabase

    @Before
    fun crearBase() {
        db = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            AppDatabase::class.java
        ).allowMainThreadQueries().build()
    }

    @After
    fun cerrarBase() {
        db.close()
    }

    @Test
    fun entradaSalidaYTransferenciaActualizanExistenciasAtomica() = runBlocking {
        val ahora = 1_800_000_000_000L
        val producto = db.productoInventarioDao().insertar(
            ProductoEntity(codigo = "P-001", nombre = "Producto de prueba",
                unidadMedida = "unidad", creadoEn = ahora)
        )
        val almacenA = db.almacenInventarioDao().insertar(
            AlmacenEntity(codigo = "A-01", nombre = "Almacén A", creadoEn = ahora)
        )
        val almacenB = db.almacenInventarioDao().insertar(
            AlmacenEntity(codigo = "A-02", nombre = "Almacén B", creadoEn = ahora)
        )
        val movimientos = db.movimientoInventarioDao()

        movimientos.registrar(
            NuevoMovimientoInventario(
                tipo = "ENTRADA", fecha = 21000, almacenDestinoId = almacenA,
                lineas = listOf(NuevaLineaMovimiento(producto, 5_000, 1200))
            )
        )
        assertEquals(5_000L, db.existenciaInventarioDao().obtener(producto, almacenA)?.cantidadMilli)

        movimientos.registrar(
            NuevoMovimientoInventario(
                tipo = "ENTRADA", fecha = 21001, almacenDestinoId = almacenA,
                lineas = listOf(NuevaLineaMovimiento(producto, 5_000, 2_000))
            )
        )
        assertEquals(1_600L, db.existenciaInventarioDao().obtener(producto, almacenA)?.costoPromedioCentavos)

        movimientos.registrar(
            NuevoMovimientoInventario(
                tipo = "TRANSFERENCIA", fecha = 21002,
                almacenOrigenId = almacenA, almacenDestinoId = almacenB,
                lineas = listOf(NuevaLineaMovimiento(producto, 2_000, 1200))
            )
        )
        val saldoOrigen = db.existenciaInventarioDao().obtener(producto, almacenA)
        val saldoDestino = db.existenciaInventarioDao().obtener(producto, almacenB)
        assertEquals(8_000L, saldoOrigen?.cantidadMilli)
        assertEquals(2_000L, saldoDestino?.cantidadMilli)
        assertEquals(1_600L, saldoOrigen?.costoPromedioCentavos)
        assertEquals(1_600L, saldoDestino?.costoPromedioCentavos)
    }

    @Test
    fun entradaPorCantidadYValorTotalConservaPrecisionE5YMicroCentavos() = runBlocking {
        val ahora = 1_800_000_000_000L
        val producto = db.productoInventarioDao().insertar(
            ProductoEntity(
                codigo = "P-E5", nombre = "Arroz de prueba",
                unidadMedida = "kg", permiteFraccion = true, creadoEn = ahora
            )
        )
        val almacen = db.almacenInventarioDao().insertar(
            AlmacenEntity(codigo = "A-E5", nombre = "Almacén precisión", creadoEn = ahora)
        )

        db.movimientoInventarioDao().registrar(
            NuevoMovimientoInventario(
                tipo = "ENTRADA",
                fecha = 21_000,
                almacenDestinoId = almacen,
                lineas = listOf(
                    NuevaLineaMovimiento(
                        productoId = producto,
                        cantidadMilli = 0L,
                        costoUnitarioCentavos = 0L,
                        cantidadE5 = 85_000_000L,
                        valorTotalCentavos = 1_256_000L
                    )
                )
            )
        )

        val existencia = requireNotNull(db.existenciaInventarioDao().obtener(producto, almacen))
        assertEquals(85_000_000L, existencia.cantidadE5)
        assertEquals(850_000L, existencia.cantidadMilli)
        assertEquals(1_477_647_059L, existencia.costoPromedioMicroCentavos)
        assertEquals(1_478L, existencia.costoPromedioCentavos)

        db.openHelper.readableDatabase.query(
            "SELECT cantidadE5, costoUnitarioMicroCentavos FROM detalles_movimiento_inventario WHERE movimientoId=1"
        ).use { cursor ->
            cursor.moveToFirst()
            assertEquals(85_000_000L, cursor.getLong(0))
            assertEquals(1_477_647_059L, cursor.getLong(1))
        }

        val almacenDestino = db.almacenInventarioDao().insertar(
            AlmacenEntity(codigo = "A-E5-B", nombre = "Almacén transferencia", creadoEn = ahora)
        )
        db.movimientoInventarioDao().registrar(
            NuevoMovimientoInventario(
                tipo = "TRANSFERENCIA",
                fecha = 21_001,
                almacenOrigenId = almacen,
                almacenDestinoId = almacenDestino,
                lineas = listOf(
                    NuevaLineaMovimiento(
                        productoId = producto,
                        cantidadMilli = 0L,
                        costoUnitarioCentavos = 0L,
                        cantidadE5 = 20_000_000L
                    )
                )
            )
        )
        val origen = requireNotNull(db.existenciaInventarioDao().obtener(producto, almacen))
        val destino = requireNotNull(db.existenciaInventarioDao().obtener(producto, almacenDestino))
        assertEquals(65_000_000L, origen.cantidadE5)
        assertEquals(20_000_000L, destino.cantidadE5)
        assertEquals(1_477_647_059L, origen.costoPromedioMicroCentavos)
        assertEquals(1_477_647_059L, destino.costoPromedioMicroCentavos)
    }

    @Test
    fun entradasFraccionariasRecalculanPromedioPonderadoConPrecisionE5() = runBlocking {
        val ahora = 1_800_000_000_000L
        val producto = db.productoInventarioDao().insertar(
            ProductoEntity(
                codigo = "P-PROM-E5", nombre = "Producto promedio E5",
                unidadMedida = "kg", permiteFraccion = true, creadoEn = ahora
            )
        )
        val almacen = db.almacenInventarioDao().insertar(
            AlmacenEntity(codigo = "A-PROM-E5", nombre = "Almacén promedio E5", creadoEn = ahora)
        )
        val dao = db.movimientoInventarioDao()

        dao.registrar(
            NuevoMovimientoInventario(
                tipo = "ENTRADA", fecha = 21_000, almacenDestinoId = almacen,
                lineas = listOf(
                    NuevaLineaMovimiento(
                        productoId = producto, cantidadMilli = 0L, costoUnitarioCentavos = 0L,
                        cantidadE5 = 33_333L, valorTotalCentavos = 100L
                    )
                )
            )
        )
        dao.registrar(
            NuevoMovimientoInventario(
                tipo = "ENTRADA", fecha = 21_001, almacenDestinoId = almacen,
                lineas = listOf(
                    NuevaLineaMovimiento(
                        productoId = producto, cantidadMilli = 0L, costoUnitarioCentavos = 0L,
                        cantidadE5 = 66_667L, valorTotalCentavos = 200L
                    )
                )
            )
        )

        val existencia = requireNotNull(db.existenciaInventarioDao().obtener(producto, almacen))
        assertEquals(100_000L, existencia.cantidadE5)
        assertEquals(300_000_000L, existencia.costoPromedioMicroCentavos)
        assertEquals(300L, InventarioPrecision.importeEnCentavos(
            existencia.cantidadE5, existencia.costoPromedioMicroCentavos
        ))
        db.openHelper.readableDatabase.query(
            "SELECT cantidadE5, costoUnitarioMicroCentavos FROM detalles_movimiento_inventario ORDER BY id"
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(33_333L, cursor.getLong(0))
            assertEquals(300_003_000L, cursor.getLong(1))
            assertTrue(cursor.moveToNext())
            assertEquals(66_667L, cursor.getLong(0))
            assertEquals(299_998_500L, cursor.getLong(1))
        }
    }

    @Test
    fun productoSinFraccionRechazaCantidadDecimalEnPersistencia() = runBlocking {
        val ahora = 1_800_000_000_000L
        val producto = db.productoInventarioDao().insertar(
            ProductoEntity(
                codigo = "P-005", nombre = "Producto entero",
                unidadMedida = "unidad", permiteFraccion = false, creadoEn = ahora
            )
        )
        val almacen = db.almacenInventarioDao().insertar(
            AlmacenEntity(codigo = "A-05", nombre = "Almacén entero", creadoEn = ahora)
        )
        val fallo = runCatching {
            db.movimientoInventarioDao().registrar(
                NuevoMovimientoInventario(
                    tipo = "ENTRADA", fecha = 21_000, almacenDestinoId = almacen,
                    lineas = listOf(NuevaLineaMovimiento(producto, 1_500, 100))
                )
            )
        }
        assertEquals(true, fallo.isFailure)
        assertEquals(null, db.existenciaInventarioDao().obtener(producto, almacen))
        db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM movimientos_inventario").use { cursor ->
            cursor.moveToFirst()
            assertEquals(0, cursor.getInt(0))
        }
    }

    @Test
    fun costoPromedioPonderadoSeRedondeaAlCentavo() = runBlocking {
        val ahora = 1_800_000_000_000L
        val producto = db.productoInventarioDao().insertar(
            ProductoEntity(
                codigo = "P-004", nombre = "Producto redondeo",
                unidadMedida = "unidad", creadoEn = ahora
            )
        )
        val almacen = db.almacenInventarioDao().insertar(
            AlmacenEntity(codigo = "A-04", nombre = "Almacén redondeo", creadoEn = ahora)
        )
        val movimientos = db.movimientoInventarioDao()
        movimientos.registrar(
            NuevoMovimientoInventario(
                tipo = "ENTRADA", fecha = 21_000, almacenDestinoId = almacen,
                lineas = listOf(NuevaLineaMovimiento(producto, 1_000, 100))
            )
        )
        movimientos.registrar(
            NuevoMovimientoInventario(
                tipo = "ENTRADA", fecha = 21_001, almacenDestinoId = almacen,
                lineas = listOf(NuevaLineaMovimiento(producto, 2_000, 101))
            )
        )
        val existencia = requireNotNull(db.existenciaInventarioDao().obtener(producto, almacen))
        assertEquals(300_000L, existencia.cantidadE5)
        assertEquals(100_666_667L, existencia.costoPromedioMicroCentavos)
        assertEquals(
            101L,
            existencia.costoPromedioCentavos
        )
        db.openHelper.readableDatabase.query(
            "SELECT costoUnitarioMicroCentavos FROM detalles_movimiento_inventario ORDER BY id"
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(100_000_000L, cursor.getLong(0))
            assertTrue(cursor.moveToNext())
            assertEquals(101_000_000L, cursor.getLong(0))
        }
    }

    @Test
    fun preciosHistoricosNoPermitenVigenciasSolapadas() = runBlocking {
        val ahora = 1_800_000_000_000L
        val producto = db.productoInventarioDao().insertar(
            ProductoEntity(
                codigo = "P-003", nombre = "Producto con precio",
                unidadMedida = "unidad", creadoEn = ahora
            )
        )
        val lista = db.precioInventarioDao().insertarLista(
            ListaPrecioEntity(
                codigo = "LP-01", nombre = "Lista general", creadoEn = ahora
            )
        )
        val precios = db.precioInventarioDao()
        precios.registrarPrecioSinSolapamiento(
            PrecioProductoEntity(
                listaPrecioId = lista, productoId = producto, precioCentavos = 1_000,
                vigenteDesde = 21_000, vigenteHasta = 21_010, creadoEn = ahora
            )
        )

        val solapado = runCatching {
            precios.registrarPrecioSinSolapamiento(
                PrecioProductoEntity(
                    listaPrecioId = lista, productoId = producto, precioCentavos = 1_200,
                    vigenteDesde = 21_005, vigenteHasta = 21_020, creadoEn = ahora
                )
            )
        }
        assertEquals(true, solapado.isFailure)

        precios.registrarPrecioSinSolapamiento(
            PrecioProductoEntity(
                listaPrecioId = lista, productoId = producto, precioCentavos = 1_200,
                vigenteDesde = 21_011, vigenteHasta = null, creadoEn = ahora
            )
        )
        Unit
    }

    @Test
    fun salidaSuperiorAExistenciaRevierteTodoElMovimiento() = runBlocking {
        val ahora = 1_800_000_000_000L
        val producto = db.productoInventarioDao().insertar(
            ProductoEntity(codigo = "P-002", nombre = "Producto limitado",
                unidadMedida = "unidad", creadoEn = ahora)
        )
        val almacen = db.almacenInventarioDao().insertar(
            AlmacenEntity(codigo = "A-03", nombre = "Almacén prueba", creadoEn = ahora)
        )
        val movimientos = db.movimientoInventarioDao()
        movimientos.registrar(
            NuevoMovimientoInventario(
                tipo = "ENTRADA", fecha = 21000, almacenDestinoId = almacen,
                lineas = listOf(NuevaLineaMovimiento(producto, 1_000, 100))
            )
        )

        val fallo = runCatching {
            movimientos.registrar(
                NuevoMovimientoInventario(
                    tipo = "SALIDA", fecha = 21001, almacenOrigenId = almacen,
                    lineas = listOf(NuevaLineaMovimiento(producto, 1_001, 100))
                )
            )
        }
        assertEquals(true, fallo.isFailure)
        assertEquals(1_000L, db.existenciaInventarioDao().obtener(producto, almacen)?.cantidadMilli)
        db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM movimientos_inventario").use { cursor ->
            assertNotNull(cursor)
            cursor.moveToFirst()
            assertEquals(1, cursor.getInt(0))
        }
    }

    @Test
    fun transferenciaInsuficienteRevierteOrigenDestinoYCabecera() = runBlocking {
        val ahora = 1_800_000_000_000L
        val producto = db.productoInventarioDao().insertar(
            ProductoEntity(
                codigo = "P-TRANSFER", nombre = "Producto transferencia",
                unidadMedida = "kg", permiteFraccion = true, creadoEn = ahora
            )
        )
        val origen = db.almacenInventarioDao().insertar(
            AlmacenEntity(codigo = "AT-01", nombre = "Origen transferencia", creadoEn = ahora)
        )
        val destino = db.almacenInventarioDao().insertar(
            AlmacenEntity(codigo = "AT-02", nombre = "Destino transferencia", creadoEn = ahora)
        )
        val movimientos = db.movimientoInventarioDao()
        movimientos.registrar(
            NuevoMovimientoInventario(
                tipo = "ENTRADA", fecha = 21_000, almacenDestinoId = origen,
                lineas = listOf(
                    NuevaLineaMovimiento(
                        productoId = producto, cantidadMilli = 0L, costoUnitarioCentavos = 0L,
                        cantidadE5 = 100_000L, valorTotalCentavos = 250L
                    )
                )
            )
        )

        val fallo = runCatching {
            movimientos.registrar(
                NuevoMovimientoInventario(
                    tipo = "TRANSFERENCIA", fecha = 21_001,
                    almacenOrigenId = origen, almacenDestinoId = destino,
                    lineas = listOf(
                        NuevaLineaMovimiento(
                            productoId = producto, cantidadMilli = 0L,
                            costoUnitarioCentavos = 0L, cantidadE5 = 100_001L
                        )
                    )
                )
            )
        }

        assertTrue("La transferencia debe rechazar una cantidad superior al saldo.", fallo.isFailure)
        assertEquals(100_000L, db.existenciaInventarioDao().obtener(producto, origen)?.cantidadE5)
        assertEquals(null, db.existenciaInventarioDao().obtener(producto, destino))
        db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM movimientos_inventario").use { cursor ->
            cursor.moveToFirst()
            assertEquals(1, cursor.getInt(0))
        }
    }

    @Test
    fun fechaOperativaSePersisteYNoPuedeRetrocederNiSuperarElDiaReal() = runBlocking {
        val dao = db.fechaOperativaInventarioDao()
        val hoy = LocalDate.now().toEpochDay()

        assertEquals(hoy, dao.obtenerOInicializar(hoy))
        assertEquals(true, dao.avanzar(hoy, hoy))
        assertEquals(hoy, dao.obtener())

        val retroceso = runCatching { dao.avanzar(hoy - 1, hoy) }
        val futuro = runCatching { dao.avanzar(hoy + 1, hoy) }
        assertEquals(true, retroceso.isFailure)
        assertEquals(true, futuro.isFailure)
        assertEquals(hoy, dao.obtener())
    }

    @Test
    fun conceptosSeGuardanConCategoriaYDescripcionConfigurables() = runBlocking {
        val dao = db.conceptoInventarioDao()
        val id = dao.insertar(
            com.contamovil.core.database.entity.ConceptoInventarioEntity(
                categoria = "ENTRADA",
                descripcion = "Compra a proveedor",
                creadoEn = System.currentTimeMillis()
            )
        )
        val conceptos = dao.observarActivos("ENTRADA").first()
        assertEquals(id > 0L, true)
        assertEquals("Compra a proveedor", conceptos.single().descripcion)
    }

    @Test
    fun movimientoPersisteConceptoYRechazaCategoriaIncompatible() = runBlocking {
        val ahora = System.currentTimeMillis()
        val producto = db.productoInventarioDao().insertar(
            ProductoEntity(codigo = "P-CONCEPTO", nombre = "Producto concepto",
                unidadMedida = "unidad", creadoEn = ahora)
        )
        val almacen = db.almacenInventarioDao().insertar(
            AlmacenEntity(codigo = "A-CONCEPTO", nombre = "Almacén concepto", creadoEn = ahora)
        )
        val entrada = db.conceptoInventarioDao().insertar(
            com.contamovil.core.database.entity.ConceptoInventarioEntity(
                categoria = "ENTRADA", descripcion = "Compra", creadoEn = ahora
            )
        )
        val salida = db.conceptoInventarioDao().insertar(
            com.contamovil.core.database.entity.ConceptoInventarioEntity(
                categoria = "SALIDA", descripcion = "Consumo", creadoEn = ahora
            )
        )
        val dao = db.movimientoInventarioDao()

        val movimientoId = dao.registrar(
            NuevoMovimientoInventario(
                tipo = "ENTRADA", fecha = LocalDate.now().toEpochDay(),
                almacenDestinoId = almacen, conceptoId = entrada,
                lineas = listOf(
                    NuevaLineaMovimiento(
                        productoId = producto, cantidadMilli = 1_000,
                        costoUnitarioCentavos = 125
                    )
                )
            )
        )
        val movimiento = dao.observarTodos().first().single()
        assertEquals(movimientoId, movimiento.id)
        assertEquals(entrada, movimiento.conceptoId)

        val ficha = requireNotNull(dao.obtenerConDetalles(movimientoId))
        assertEquals(movimientoId, ficha.movimiento.id)
        assertEquals(entrada, ficha.movimiento.conceptoId)
        assertEquals(1, ficha.detalles.size)
        assertEquals(producto, ficha.detalles.single().productoId)
        assertEquals(100_000L, ficha.detalles.single().cantidadE5)

        val incompatible = runCatching {
            dao.registrar(
                NuevoMovimientoInventario(
                    tipo = "ENTRADA", fecha = LocalDate.now().toEpochDay(),
                    almacenDestinoId = almacen, conceptoId = salida,
                    lineas = listOf(
                        NuevaLineaMovimiento(
                            productoId = producto, cantidadMilli = 1_000,
                            costoUnitarioCentavos = 125
                        )
                    )
                )
            )
        }
        assertTrue("No debe aceptar un concepto de otra categoría.", incompatible.isFailure)
        assertEquals(1, dao.observarTodos().first().size)
    }
}
