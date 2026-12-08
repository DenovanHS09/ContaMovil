# Inventarios y Gestión de Almacenes

## Objetivo
Incorporar inventarios como un módulo real, persistente y trazable, integrado con la base cifrada de ContaMovil y preparado para su futura conexión contable.

## Modelo de datos incorporado en el esquema 10
- **Productos:** código único, nombre, descripción, unidad de medida, fraccionamiento y estado.
- **Almacenes:** código único, nombre, ubicación y estado.
- **Existencias:** saldo por combinación producto/almacén, mínimo y costo promedio de referencia. La cantidad se almacena en milésimas de unidad.
- **Movimientos:** cabecera numerada, tipo, fecha, almacenes de origen/destino, cliente, referencia, observaciones y vínculo opcional con comprobante contable.
- **Detalles de movimiento:** producto, cantidad y valores unitarios históricos de costo y precio.
- **Clientes:** identificación, contacto, dirección, observaciones y estado.
- **Listas de precios:** moneda y período general de vigencia.
- **Precios por producto:** importe en centavos CUP y vigencia individual, conservando el historial.

## Reglas de integridad
- Los códigos de producto y almacén son únicos.
- Solo existe un saldo por producto y almacén.
- Las relaciones usan claves foráneas con eliminación restringida para preservar el historial.
- No se permite registrar movimientos con cantidades nulas o negativas.
- Una salida, ajuste negativo o transferencia no puede dejar existencias negativas.
- Las transferencias descuentan del origen y suman al destino dentro de una única transacción.
- Si cualquier línea falla, la transacción completa se revierte.
- No se admiten dos precios solapados para el mismo producto y lista de precios.
- Los movimientos conservan los costos y precios unitarios aplicados en sus detalles.
- El vínculo con un comprobante contable es único para evitar asociar dos movimientos al mismo comprobante.

## Convenciones numéricas
- Cantidades: entero en milésimas de unidad (por ejemplo, 1.250 unidades se guarda como 1250).
- Dinero: entero en centavos CUP para evitar errores de coma flotante.
- Fechas de operación y vigencias: día de época, coherente con el resto del modelo contable.

## Migración y seguridad
- Esquema Room 9 → 10.
- La migración crea tablas e índices nuevos; no elimina ni reescribe cuentas, comprobantes ni asientos existentes.
- Se registra en las rutas de apertura Room normal y en la apertura cifrada SQLCipher.
- La versión de esquema se comparte con exportación/importación CMBK para que los respaldos incluyan el nuevo modelo.

## Entrega funcional por etapas
1. **Fundación de datos:** entidades, claves foráneas, migración, DAOs y pruebas de transacciones.
2. **Interfaz de inventario:** catálogo de productos, almacenes, existencias, alertas de mínimos, clientes, listas de precios e historial.
3. **Operación e integración:** formularios de entradas/salidas/ajustes/transferencias, valoración, comprobantes contables y validación integral en dispositivo.

La fundación de datos no debe presentarse como módulo terminado: la interfaz y la contabilización automática se incorporarán en la siguiente entrega funcional.
