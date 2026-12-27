# Inventarios y Gestión de Almacenes

## Objetivo

Incorporar un módulo operativo de inventarios sobre la base cifrada de ContaMovil, con existencias por almacén, movimientos trazables, costos y precios históricos, y protección de la información existente.

## Modelo de datos — esquema Room 13

- **Productos:** código único, descripción, unidad de medida, control de fracciones, cuenta contable hoja y estado.
- **Almacenes:** código único, nombre, ubicación y estado.
- **Existencias:** saldo por producto y almacén, mínimo y costo promedio ponderado.
- **Movimientos:** entradas, salidas, ajustes positivos/negativos y transferencias.
- **Detalles:** cantidades, costos y precios unitarios conservados como valores históricos.
- **Clientes:** identificación y datos de contacto.
- **Listas de precios:** moneda y catálogo de precios por producto.
- **Precios históricos:** vigencias sin períodos solapados para una misma lista y producto.

Las cantidades se almacenan como enteros en milésimas de unidad y los importes en centavos CUP. No se utilizan valores de coma flotante para persistir cantidades ni dinero.

## Funcionalidad incorporada en esta entrega

- Panel de Inventarios conectado a la navegación principal.
- Alta y consulta de productos y almacenes.
- Consulta de existencias por almacén.
- Alertas de existencias iguales o inferiores al mínimo y configuración del mínimo.
- Registro de entradas, salidas, ajustes y transferencias.
- Control de productos que permiten o no fraccionamiento.
- Cálculo del costo promedio ponderado en entradas y transferencias.
- Conservación del costo medio al retirar existencias y reinicio del costo cuando el saldo llega a cero.
- Historial de movimientos.
- Alta de clientes.
- Creación de listas de precios y registro/consulta de precios históricos.
- Prevención transaccional de saldos negativos, validación de referencias activas y rollback completo ante errores.
- Verificación de tablas y columnas de inventarios al validar respaldos de esquema 10.

## Reglas de integridad

- Los códigos de producto y almacén son únicos.
- Solo existe un saldo por producto y almacén.
- Las relaciones usan claves foráneas y eliminación restringida para preservar el historial.
- No se admiten cantidades nulas o negativas ni importes negativos.
- No se permite fraccionar productos configurados como unidades enteras.
- Una salida, ajuste negativo o transferencia no puede dejar existencias negativas.
- Las transferencias descuentan y suman en una única transacción y trasladan el costo medio del origen.
- Si cualquier línea o validación falla, se revierte la transacción completa.
- No se admiten períodos de precios solapados para el mismo producto y lista.
- Los movimientos conservan el costo y precio unitarios aplicados.
- Un comprobante contable solo puede asociarse una vez a un movimiento.

## Migración y seguridad

- Migraciones Room 9 → 13 registradas en la apertura normal y SQLCipher. La migración 12 → 13 añade la cuenta contable nullable y su clave foránea, conservando productos históricos sin asignación.
- La migración añade tablas e índices sin modificar cuentas, comprobantes ni asientos anteriores.
- La validación de respaldos exige las tablas y columnas del inventario cuando el esquema es 10.
- El validador CMBK reconoce la columna de cuenta contable en esquema 13; la exportación/restauración debe volver a probarse con datos reales de inventario antes de cerrar la entrega.

## Validación pendiente antes de fusionar

1. Compilación Debug y Release, pruebas unitarias e instrumentadas del último commit.
2. Pruebas de costo promedio, transferencias, precios solapados, saldos insuficientes y rollback.
3. Prueba de migración desde una base real v9 que conserve datos contables.
4. Exportación y restauración CMBK con productos, almacenes, existencias, movimientos y precios.
5. Completar la integración contable automática y validar el flujo completo en el teléfono.
6. Revisión funcional de la interfaz en el dispositivo y corrección de cualquier problema detectado.

La disponibilidad del módulo en el panel durante esta PR es para validación. No debe considerarse una entrega cerrada ni fusionarse hasta completar las comprobaciones anteriores.

 
## Evolución funcional inspirada en Versat

La revisión del manual de usuario del Subsistema Inventarios de Versat Sarasola y de sus flujos de almacenes/custodios aporta criterios funcionales, no una dependencia técnica. ContaMovil adapta estos principios a Android:

- Consultas de existencias por almacén o todos, con búsqueda por código y descripción.
- Agrupación de resultados por almacén o producto para facilitar conciliaciones.
- Inventario físico mediante hojas de conteo con fecha de corte, cantidad del sistema, cantidad contada, diferencia y estados de revisión.
- Validación de diferencias antes de generar ajustes; las hojas terminadas deben quedar bloqueadas y auditables.
- Trazabilidad desde una diferencia hasta el movimiento que la explica.
- Reportes de stock físico con período, almacén, producto y saldo final.
- Alertas de saldos negativos, mínimos y movimientos que requieran revisión.

La implementación debe conservar movimientos inmutables y no permitir que una hoja de conteo altere saldos hasta que sea validada y confirmada. La confirmación de ajustes debe ser transaccional, con un documento de ajuste vinculado a la hoja física. No se copiarán pantallas ni dependencias de Versat/SQL Server.
