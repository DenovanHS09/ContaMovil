package com.contamovil.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** v1 -> v2: añade comprobantes y asientos. No toca la tabla de cuentas. */
val MIGRACION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `comprobantes` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`numero` INTEGER NOT NULL, " +
                "`fecha` INTEGER NOT NULL, " +
                "`concepto` TEXT NOT NULL, " +
                "`creadoEn` INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_comprobantes_numero` " +
                "ON `comprobantes` (`numero`)"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `asientos` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`comprobanteId` INTEGER NOT NULL, " +
                "`cuentaId` INTEGER NOT NULL, " +
                "`debito` INTEGER NOT NULL, " +
                "`credito` INTEGER NOT NULL, " +
                "`descripcion` TEXT NOT NULL, " +
                "FOREIGN KEY(`comprobanteId`) REFERENCES `comprobantes`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE, " +
                "FOREIGN KEY(`cuentaId`) REFERENCES `cuentas`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE RESTRICT)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_asientos_comprobanteId` " +
                "ON `asientos` (`comprobanteId`)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_asientos_cuentaId` " +
                "ON `asientos` (`cuentaId`)"
        )
    }
}

/** v2 -> v3: guarda el rango de cada cuenta del nomenclador (columna opcional). */
val MIGRACION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `cuentas` ADD COLUMN `codigoHasta` TEXT")
    }
}

/**
 * v3 -> v4: normativa del nomenclador (normas, versiones de cuenta y cambios normativos).
 * Solo crea tablas nuevas: no modifica ni borra ningún dato existente.
 */
val MIGRACION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `normas` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`codigo` TEXT NOT NULL, " +
                "`numero` INTEGER NOT NULL, " +
                "`anio` INTEGER NOT NULL, " +
                "`organismo` TEXT NOT NULL, " +
                "`titulo` TEXT NOT NULL, " +
                "`gaceta` TEXT NOT NULL, " +
                "`identificador` TEXT, " +
                "`fechaFirma` TEXT, " +
                "`fechaPublicacion` TEXT, " +
                "`fechaVigencia` TEXT, " +
                "`instrumento` TEXT NOT NULL, " +
                "`estado` TEXT NOT NULL, " +
                "`derogadaPorCodigo` TEXT, " +
                "`verificacion` TEXT NOT NULL, " +
                "`observaciones` TEXT)"
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_normas_codigo` ON `normas` (`codigo`)")

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `cuenta_versiones` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`cuentaCodigo` TEXT NOT NULL, " +
                "`variante` TEXT, " +
                "`denominacion` TEXT NOT NULL, " +
                "`naturaleza` TEXT NOT NULL, " +
                "`grupo` TEXT NOT NULL, " +
                "`subgrupo` TEXT NOT NULL, " +
                "`usoContenido` TEXT, " +
                "`funcionamientoDebitos` TEXT, " +
                "`funcionamientoCreditos` TEXT, " +
                "`normaOrigenCodigo` TEXT NOT NULL, " +
                "`vigenteDesde` TEXT, " +
                "`vigenteHasta` TEXT, " +
                "`estadoNormativo` TEXT NOT NULL, " +
                "`observaciones` TEXT)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_cuenta_versiones_cuentaCodigo` " +
                "ON `cuenta_versiones` (`cuentaCodigo`)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_cuenta_versiones_normaOrigenCodigo` " +
                "ON `cuenta_versiones` (`normaOrigenCodigo`)"
        )

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `cambios_normativos` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`cuentaCodigo` TEXT NOT NULL, " +
                "`normaCodigo` TEXT NOT NULL, " +
                "`tipoCambio` TEXT NOT NULL, " +
                "`valorAnterior` TEXT, " +
                "`valorNuevo` TEXT, " +
                "`estado` TEXT NOT NULL, " +
                "`observaciones` TEXT)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_cambios_normativos_cuentaCodigo` " +
                "ON `cambios_normativos` (`cuentaCodigo`)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_cambios_normativos_normaCodigo` " +
                "ON `cambios_normativos` (`normaCodigo`)"
        )
    }
}

/** v4 -> v5: perfil de la entidad (tipo de entidad). Solo crea una tabla nueva. */
val MIGRACION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `perfil_entidad` (" +
                "`id` INTEGER NOT NULL, " +
                "`tipoEntidad` TEXT NOT NULL, " +
                "`actualizadoEn` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`))"
        )
    }
}

/** v5 -> v6: registro de revisiones normativas. Solo crea una tabla nueva. */
val MIGRACION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `normas_revisiones` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`clave` TEXT NOT NULL, " +
                "`tabla` TEXT NOT NULL, " +
                "`registro` TEXT NOT NULL, " +
                "`campo` TEXT NOT NULL, " +
                "`valorAnterior` TEXT, " +
                "`valorNuevo` TEXT, " +
                "`motivo` TEXT NOT NULL, " +
                "`fuente` TEXT NOT NULL, " +
                "`aplicadoEn` INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_normas_revisiones_clave` " +
                "ON `normas_revisiones` (`clave`)"
        )
    }
}

/** v6 -> v7: marca de edición de los comprobantes (columna opcional; no toca ningún dato). */
val MIGRACION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `comprobantes` ADD COLUMN `modificadoEn` INTEGER")
    }
}


/**
 * v7 -> v8: amplía el perfil empresarial. Todas las columnas nuevas son nullable
 * (salvo estadoValidacion con valor por defecto) para conservar perfiles existentes.
 * No modifica cuentas, comprobantes ni asientos.
 */
val MIGRACION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `perfil_entidad` ADD COLUMN `nombreNegocio` TEXT")
        db.execSQL("ALTER TABLE `perfil_entidad` ADD COLUMN `direccion` TEXT")
        db.execSQL("ALTER TABLE `perfil_entidad` ADD COLUMN `titularidad` TEXT")
        db.execSQL("ALTER TABLE `perfil_entidad` ADD COLUMN `formaJuridica` TEXT")
        db.execSQL("ALTER TABLE `perfil_entidad` ADD COLUMN `tamano` TEXT")
        db.execSQL("ALTER TABLE `perfil_entidad` ADD COLUMN `organismo` TEXT")
        db.execSQL("ALTER TABLE `perfil_entidad` ADD COLUMN `actividadPrincipal` TEXT")
        db.execSQL("ALTER TABLE `perfil_entidad` ADD COLUMN `regimenContable` TEXT")
        db.execSQL("ALTER TABLE `perfil_entidad` ADD COLUMN `nomencladorId` TEXT")
        db.execSQL("ALTER TABLE `perfil_entidad` ADD COLUMN `variantePatrimonial` TEXT")
        db.execSQL("ALTER TABLE `perfil_entidad` ADD COLUMN `estadoValidacion` TEXT NOT NULL DEFAULT 'PENDIENTE'")
        db.execSQL("ALTER TABLE `perfil_entidad` ADD COLUMN `logo` BLOB")
    }
}


/** v8 -> v9: incorpora anulación trazable sin borrar comprobantes ni asientos. */
val MIGRACION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `comprobantes` ADD COLUMN `anuladoEn` INTEGER")
        db.execSQL("ALTER TABLE `comprobantes` ADD COLUMN `motivoAnulacion` TEXT")
    }
}


/**
 * v9 -> v10: incorpora el núcleo relacional de inventarios, almacenes,
 * clientes y precios históricos. No altera datos contables existentes.
 */
val MIGRACION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""CREATE TABLE IF NOT EXISTS `productos` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `codigo` TEXT NOT NULL, `nombre` TEXT NOT NULL, `descripcion` TEXT,
            `unidadMedida` TEXT NOT NULL, `permiteFraccion` INTEGER NOT NULL,
            `activo` INTEGER NOT NULL, `creadoEn` INTEGER NOT NULL, `actualizadoEn` INTEGER)""")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_productos_codigo` ON `productos` (`codigo`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_productos_nombre` ON `productos` (`nombre`)")

        db.execSQL("""CREATE TABLE IF NOT EXISTS `almacenes` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `codigo` TEXT NOT NULL, `nombre` TEXT NOT NULL, `descripcion` TEXT,
            `ubicacion` TEXT, `activo` INTEGER NOT NULL, `creadoEn` INTEGER NOT NULL,
            `actualizadoEn` INTEGER)""")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_almacenes_codigo` ON `almacenes` (`codigo`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_almacenes_nombre` ON `almacenes` (`nombre`)")

        db.execSQL("""CREATE TABLE IF NOT EXISTS `existencias` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `productoId` INTEGER NOT NULL, `almacenId` INTEGER NOT NULL,
            `cantidadMilli` INTEGER NOT NULL, `minimoMilli` INTEGER NOT NULL,
            `costoPromedioCentavos` INTEGER NOT NULL, `actualizadoEn` INTEGER NOT NULL,
            FOREIGN KEY(`productoId`) REFERENCES `productos`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT,
            FOREIGN KEY(`almacenId`) REFERENCES `almacenes`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT)""")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_existencias_productoId_almacenId` ON `existencias` (`productoId`, `almacenId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_existencias_almacenId` ON `existencias` (`almacenId`)")

        db.execSQL("""CREATE TABLE IF NOT EXISTS `clientes_inventario` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `identificacion` TEXT, `nombre` TEXT NOT NULL, `telefono` TEXT,
            `correo` TEXT, `direccion` TEXT, `observaciones` TEXT,
            `activo` INTEGER NOT NULL, `creadoEn` INTEGER NOT NULL, `actualizadoEn` INTEGER)""")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_clientes_inventario_identificacion` ON `clientes_inventario` (`identificacion`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_clientes_inventario_nombre` ON `clientes_inventario` (`nombre`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_clientes_inventario_activo` ON `clientes_inventario` (`activo`)")

        db.execSQL("""CREATE TABLE IF NOT EXISTS `listas_precios` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `codigo` TEXT NOT NULL, `nombre` TEXT NOT NULL, `descripcion` TEXT,
            `moneda` TEXT NOT NULL, `activaDesde` INTEGER, `activaHasta` INTEGER,
            `activo` INTEGER NOT NULL, `creadoEn` INTEGER NOT NULL)""")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_listas_precios_codigo` ON `listas_precios` (`codigo`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_listas_precios_activo` ON `listas_precios` (`activo`)")

        db.execSQL("""CREATE TABLE IF NOT EXISTS `precios_productos` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `listaPrecioId` INTEGER NOT NULL, `productoId` INTEGER NOT NULL,
            `precioCentavos` INTEGER NOT NULL, `costoReferenciaCentavos` INTEGER,
            `vigenteDesde` INTEGER NOT NULL, `vigenteHasta` INTEGER, `creadoEn` INTEGER NOT NULL,
            FOREIGN KEY(`productoId`) REFERENCES `productos`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT,
            FOREIGN KEY(`listaPrecioId`) REFERENCES `listas_precios`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT)""")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_precios_productos_listaPrecioId_productoId_vigenteDesde` ON `precios_productos` (`listaPrecioId`, `productoId`, `vigenteDesde`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_precios_productos_productoId` ON `precios_productos` (`productoId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_precios_productos_vigenteDesde` ON `precios_productos` (`vigenteDesde`)")

        db.execSQL("""CREATE TABLE IF NOT EXISTS `movimientos_inventario` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `numero` INTEGER NOT NULL, `tipo` TEXT NOT NULL, `fecha` INTEGER NOT NULL,
            `almacenOrigenId` INTEGER, `almacenDestinoId` INTEGER, `clienteId` INTEGER,
            `comprobanteId` INTEGER, `referencia` TEXT, `observaciones` TEXT, `creadoEn` INTEGER NOT NULL,
            FOREIGN KEY(`almacenOrigenId`) REFERENCES `almacenes`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT,
            FOREIGN KEY(`almacenDestinoId`) REFERENCES `almacenes`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT,
            FOREIGN KEY(`clienteId`) REFERENCES `clientes_inventario`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT,
            FOREIGN KEY(`comprobanteId`) REFERENCES `comprobantes`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT)""")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_movimientos_inventario_numero` ON `movimientos_inventario` (`numero`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_movimientos_inventario_fecha` ON `movimientos_inventario` (`fecha`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_movimientos_inventario_tipo` ON `movimientos_inventario` (`tipo`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_movimientos_inventario_almacenOrigenId` ON `movimientos_inventario` (`almacenOrigenId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_movimientos_inventario_almacenDestinoId` ON `movimientos_inventario` (`almacenDestinoId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_movimientos_inventario_clienteId` ON `movimientos_inventario` (`clienteId`)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_movimientos_inventario_comprobanteId` ON `movimientos_inventario` (`comprobanteId`)")

        db.execSQL("""CREATE TABLE IF NOT EXISTS `detalles_movimiento_inventario` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `movimientoId` INTEGER NOT NULL, `productoId` INTEGER NOT NULL,
            `cantidadMilli` INTEGER NOT NULL, `costoUnitarioCentavos` INTEGER NOT NULL,
            `precioUnitarioCentavos` INTEGER,
            FOREIGN KEY(`movimientoId`) REFERENCES `movimientos_inventario`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT,
            FOREIGN KEY(`productoId`) REFERENCES `productos`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT)""")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_detalles_movimiento_inventario_movimientoId` ON `detalles_movimiento_inventario` (`movimientoId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_detalles_movimiento_inventario_productoId` ON `detalles_movimiento_inventario` (`productoId`)")
    }
}


/** v10 -> v11: conceptos configurables, fecha operativa persistente y control visible. */
val MIGRACION_10_11 = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""CREATE TABLE IF NOT EXISTS `conceptos_inventario` (
            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
            `categoria` TEXT NOT NULL,
            `descripcion` TEXT NOT NULL,
            `activo` INTEGER NOT NULL,
            `creadoEn` INTEGER NOT NULL,
            `actualizadoEn` INTEGER)""")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_conceptos_inventario_categoria_descripcion` ON `conceptos_inventario` (`categoria`, `descripcion`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_conceptos_inventario_activo` ON `conceptos_inventario` (`activo`)")
        db.execSQL("""CREATE TABLE IF NOT EXISTS `inventario_configuracion` (
            `id` INTEGER NOT NULL,
            `fechaOperativa` INTEGER NOT NULL,
            `actualizadoEn` INTEGER NOT NULL,
            PRIMARY KEY(`id`))""")
        db.execSQL("ALTER TABLE `movimientos_inventario` ADD COLUMN `numeroControl` TEXT")
        db.execSQL("ALTER TABLE `movimientos_inventario` ADD COLUMN `conceptoId` INTEGER REFERENCES `conceptos_inventario`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_movimientos_inventario_numeroControl` ON `movimientos_inventario` (`numeroControl`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_movimientos_inventario_conceptoId` ON `movimientos_inventario` (`conceptoId`)")
    }
}


/**
 * v11 -> v12: añade la representación fija de cinco decimales y microcentavos.
 *
 * Las columnas históricas se conservan durante esta fase para permitir una
 * transición controlada de DAO/UI y compatibilidad de lectura. Cada valor se
 * convierte con aritmética exacta; cualquier dato negativo o desbordamiento
 * aborta la migración completa en lugar de truncar o corromper saldos.
 */
val MIGRACION_11_12 = object : Migration(11, 12) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `existencias` ADD COLUMN `cantidadE5` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `existencias` ADD COLUMN `minimoE5` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `existencias` ADD COLUMN `costoPromedioMicroCentavos` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `detalles_movimiento_inventario` ADD COLUMN `cantidadE5` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `detalles_movimiento_inventario` ADD COLUMN `costoUnitarioMicroCentavos` INTEGER NOT NULL DEFAULT 0")

        db.query("SELECT `id`, `cantidadMilli`, `minimoMilli`, `costoPromedioCentavos` FROM `existencias`").use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                val cantidad = cursor.getLong(1)
                val minimo = cursor.getLong(2)
                val costo = cursor.getLong(3)
                check(cantidad >= 0L && minimo >= 0L && costo >= 0L) {
                    "La existencia $id contiene valores negativos; se cancela la migración v12."
                }
                val values = android.content.ContentValues().apply {
                    put("cantidadE5", Math.multiplyExact(cantidad, 100L))
                    put("minimoE5", Math.multiplyExact(minimo, 100L))
                    put("costoPromedioMicroCentavos", Math.multiplyExact(costo, 1_000_000L))
                }
                check(db.update(
                    "existencias", android.database.sqlite.SQLiteDatabase.CONFLICT_ABORT,
                    values, "id = ?", arrayOf(id.toString())
                ) == 1) { "No se pudo convertir la existencia $id." }
            }
        }

        db.query("SELECT `id`, `cantidadMilli`, `costoUnitarioCentavos` FROM `detalles_movimiento_inventario`").use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                val cantidad = cursor.getLong(1)
                val costo = cursor.getLong(2)
                check(cantidad >= 0L && costo >= 0L) {
                    "El detalle $id contiene valores negativos; se cancela la migración v12."
                }
                val values = android.content.ContentValues().apply {
                    put("cantidadE5", Math.multiplyExact(cantidad, 100L))
                    put("costoUnitarioMicroCentavos", Math.multiplyExact(costo, 1_000_000L))
                }
                check(db.update(
                    "detalles_movimiento_inventario",
                    android.database.sqlite.SQLiteDatabase.CONFLICT_ABORT,
                    values, "id = ?", arrayOf(id.toString())
                ) == 1) { "No se pudo convertir el detalle $id." }
            }
        }
    }
}


/** v12 -> v13: vincula cada producto con una cuenta hoja del plan contable. */
val MIGRACION_12_13 = object : Migration(12, 13) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE `productos` ADD COLUMN `cuentaContableId` INTEGER " +
                "REFERENCES `cuentas`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_productos_cuentaContableId` " +
                "ON `productos` (`cuentaContableId`)"
        )
    }
}
