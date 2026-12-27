# Validación F-07 y F-14 — ContaMovil 0.8.0

## Alcance incorporado

Se añadieron pruebas instrumentadas Android para ejecutar Room real:

- `ComprobanteDaoInstrumentedTest`: creación y lectura, edición correcta conservando numeración, rollback lógico ante edición inválida, anulación conservando asientos y no reutilización del número, y exclusión de anulados en diario, mayor, balance y saldo anterior.
- `MigracionesInstrumentedTest`: migración autenticada desde el esquema 7 hasta el 9 usando los JSON históricos incluidos en `core/database/schemas`; verifica que los datos de cabecera sobreviven y que los nuevos campos de anulación quedan nulos para registros anteriores.

## Límite de evidencia histórica

El repositorio contiene esquemas exportados 7, 8 y 9. No contiene JSON históricos 1 a 6. Por tanto, no se fabrican bases antiguas ni se afirma que las rutas 1→7 hayan sido verificadas por esta batería. La migración cubierta con evidencia reproducible es 7→8→9.

## Ejecución y resultado registrado

Las pruebas están en `core/database/src/androidTest` y requieren un emulador o dispositivo Android. Se ejecutan mediante el workflow **ContaMovil 0.8.0 - Pruebas instrumentadas F-07 F-14**.

En el commit de integración `7e5e5613ca6f62610e1837bfe3d4342561e4416c`, el workflow terminó correctamente:

- Run: `47970548078`
- Resultado: `completed / success`

La ejecución verde confirma que el workflow y las pruebas instrumentadas asociadas finalizaron satisfactoriamente en ese commit. No sustituye las pruebas físicas manuales ni amplía por sí misma el rango de esquemas históricos disponibles.

## Cambios visuales incluidos en el mismo paquete

- La pantalla «Datos y respaldos» se reorganizó en secciones diferenciadas: estado de las copias, creación y restauración.
- Se muestra de forma más visible la fecha de la última copia y si conviene actualizarla.
- Se reforzó la advertencia de que restaurar sustituye los datos actuales; se conserva la confirmación existente del ViewModel y el mecanismo de rollback de `RespaldoManager`.
- El estado de operación usa indicador de progreso y los mensajes se presentan en superficies semánticas del tema activo.
- Se amplió moderadamente la tipografía base de textos secundarios y de lectura; las escalas de accesibilidad y las familias tipográficas configurables se mantienen.
- No se modificaron en ese paquete la lógica de exportación/restauración, el esquema Room, las migraciones productivas ni las reglas contables.
