# Perfil empresarial de ContaMovil — Fase 1

## Alcance implementado

- Amplía `perfil_entidad` con identidad, titularidad, forma jurídica, actividad, régimen, nomenclador, variante patrimonial, estado de validación y columna BLOB para el logotipo.
- Añade la migración Room 7 → 8. Las columnas nuevas son opcionales, excepto `estadoValidacion`, que usa `PENDIENTE` por defecto. Los perfiles anteriores conservan `tipoEntidad`.
- Añade un asistente inicial obligatorio cuando no existe ningún perfil.
- La clasificación inicial es jerárquica: titularidad y después categoría.
- Los casos no respaldados suficientemente quedan con nomenclador nulo y estado `PENDIENTE`.
- La variante y el nomenclador de empresa estatal se marcan `PROVISIONAL`; no se presenta como asignación normativa definitiva.
- Los respaldos de base de datos completa incluyen la nueva tabla/columnas y el BLOB, sin requerir un formato de archivo separado.

## Compatibilidad

Los perfiles existentes no se reemplazan ni se obliga a repetir el asistente. `tipoEntidad` se conserva para compatibilidad con pantallas y código heredados. Los campos ampliados quedan nulos en registros antiguos hasta que el usuario complete el perfil.

## Restricciones pendientes

Esta fase no implementa todavía:
- Selector/carga del logotipo en la interfaz.
- Pantalla de edición completa del perfil.
- Motor normativo versionado ni carga automática de planes distintos.
- Bloqueo integral de cambios del nomenclador en todas las rutas.
- Inclusión del perfil en cabeceras PDF/XLSX.
- Rediseño visual de Comprobantes y reubicación de Normativa.

No se debe interpretar `nomencladorId` como autorización para cargar un plan completo. La asignación de TCP, entidades mixtas, cooperativas y regímenes especiales permanece pendiente de validación documental.

## Validación

El ZIP de entrada no contiene `gradlew`/Gradle Wrapper y el entorno de preparación no dispone de Gradle instalado. Por tanto, no se declara compilación ni pruebas ejecutadas. Ejecutar `test` y `assembleDebug` mediante el workflow de GitHub antes de integrar.
