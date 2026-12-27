# Auditoría de arranque, SQLCipher y CMBK — ContaMovil 0.8.0

**Base auditada:** `stabilization/0.8.0`  
**Última actualización:** 2026-12-08  
**Alcance:** coordinación del arranque, recuperación de restauraciones, gestión de claves, migración SQLite/SQLCipher, apertura de Room y compatibilidad de respaldos CMBK.

## 1. Resumen ejecutivo

La auditoría pasó de una inspección estática inicial a una integración productiva de SQLCipher con Room y CMBK. Las fases de diseño del coordinador, migración transaccional, adaptación de respaldos e integración final están implementadas en la rama 0.8.0 y la PR #57 fue fusionada.

Los workflows ejecutados sobre el commit de fusión `7e5e5613ca6f62610e1837bfe3d4342561e4416c` finalizaron correctamente:

| Workflow | Run | Resultado |
|---|---:|---|
| ContaMovil 0.8.0 - CI | 47970548208 | Éxito |
| ContaMovil 0.8.0 - Validación | 47970548082 | Éxito |
| ContaMovil 0.8.0 - Pruebas instrumentadas F-07 F-14 | 47970548078 | Éxito |

Estos resultados demuestran la ejecución satisfactoria de esos workflows sobre el commit de integración. No equivalen por sí solos a una prueba física completa de todos los escenarios en teléfonos.

## 2. Estado de las fases

### Fase A — Coordinador aislado y pruebas

**Estado: implementada e integrada.**

- Coordinador de arranque independiente de la composición de Room/Hilt.
- Estados explícitos y resultados tipados para clasificar la situación de la base.
- Inspección conservadora de base ausente, SQLite convencional, SQLCipher, clave disponible/no disponible y formatos desconocidos.
- Detección de artefactos y marcadores de recuperación.
- Pruebas de estados de arranque, preservación de claves y recuperación ante interrupciones.
- Recuperación de transacciones pendientes antes de inspeccionar/abrir Room.

### Fase B — Migración transaccional

**Estado: implementada e integrada.**

- Migración SQLite → SQLCipher a un archivo de staging.
- Validación del origen y destino, versión Room, integridad y claves foráneas.
- Cierre de conexiones antes del intercambio de archivos.
- Marcadores durables, swap y rollback recuperable.
- Reintentos de recuperación después de interrupciones simuladas.
- Compatibilidad con Room y el esquema vigente 9.
- Copia SQLCipher → SQLCipher para el snapshot de rollback, evitando una copia temporal SQLite plaintext.

### Fase C — Compatibilidad CMBK

**Estado: implementada e integrada.**

- Exportación e importación mediante el formato portátil CMBK v2.
- La contraseña CMBK protege el archivo portátil; no se exporta la clave SQLCipher local del dispositivo.
- La importación crea/utiliza una clave local del dispositivo receptor.
- Restauración a staging cifrado, validación y sustitución controlada de la base activa.
- Conservación de rollback cifrado y recuperación de restauraciones pendientes.
- Validaciones de integridad antes de instalar la base restaurada.

### Fase D — Integración final

**Estado: integrada en la rama de desarrollo.**

- El proveedor productivo de Room carga SQLCipher y abre con `SupportOpenHelperFactory`.
- La recuperación de rollback se ejecuta antes de abrir Room.
- Se coordina la recuperación/creación segura de clave y la migración de instalaciones SQLite existentes.
- Las rutas principales de `RespaldoManager` usan los componentes portátiles CMBK compatibles con SQLCipher.
- Las pruebas instrumentadas cubren instalación nueva, migración, apertura cifrada, clave incorrecta, rollback y respaldo/restauración.
- PR #57 fusionada en `stabilization/0.8.0`.

## 3. Decisiones y garantías de seguridad

- Una base cifrada que no se abre con la clave disponible no debe tratarse como una base nueva.
- No se debe regenerar una clave para reemplazar una clave perdida de una base existente.
- Los archivos vacíos, truncados o de formato desconocido deben conservarse para diagnóstico/recuperación.
- La recuperación de rollback precede a la apertura de Room.
- El respaldo portátil no depende de la clave local del dispositivo de origen.
- El snapshot de rollback de la restauración se copia directamente entre bases SQLCipher; no se genera una copia SQLite plaintext intermedia.
- La validación debe preceder a cualquier sustitución de la base activa.

## 4. Evidencia automatizada y pruebas físicas

### Evidencia automatizada confirmada

Los tres workflows enumerados en el resumen ejecutivo finalizaron con conclusión `success` sobre el commit de fusión. Las pruebas instrumentadas asociadas a F-07/F-14 también se ejecutaron correctamente.

### Validación física

La validación física previa del flujo CMBK incluyó exportación, restauración, contraseña incorrecta, archivo inválido, conservación de datos y transferencia entre dos teléfonos. Esa prueba se realizó antes de la integración productiva final.

**Estado: completada según la prueba física comunicada por el usuario el 2026-12-08.** Se generó el APK mediante el workflow de validación, se probó en el dispositivo y el usuario informó que los avances funcionan correctamente. También confirmó que la creación del respaldo CMBK y su restauración funcionan.

La evidencia disponible es el resultado práctico comunicado por el usuario; no se adjuntó un registro técnico detallado con modelo/build exacto, capturas, tiempos ni resultados individuales de cada operación contable. Por tanto, el documento no atribuye a esta pasada detalles que no fueron reportados.

## 5. Historial de implementación

| PR | Alcance |
|---|---|
| #42–46 | Arquitectura de arranque, inspección, transacción y orquestador |
| #47–48 | Integración experimental Room/SQLCipher y migración integral |
| #49–52 | Recuperación transaccional, preservación de claves y detección de rollback |
| #53–56 | Integración progresiva de recuperación, claves y guardia de arranque |
| #57 | Integración productiva SQLCipher + CMBK y snapshot de rollback cifrado |

## 6. Criterios de cierre

La implementación técnica de las fases A–D está completada y fusionada. Para cerrar también la validación operativa de esta auditoría:

- [x] Integración productiva SQLCipher + Room.
- [x] Integración CMBK con clave local independiente.
- [x] Workflows de CI, validación y pruebas instrumentadas verdes sobre el commit de fusión.
- [x] Prueba física del APK generado por el workflow de validación; funcionamiento general reportado como correcto.
- [x] Exportación y restauración CMBK probadas en el dispositivo; funcionamiento confirmado por el usuario.
- [x] Registrar el resultado físico comunicado y cerrar formalmente la auditoría.

## 7. Próximo paso

No se propone otra PR de implementación SQLCipher/CMBK. La pasada física final fue reportada como satisfactoria y queda registrada en esta actualización. La auditoría de arranque, SQLCipher y CMBK 0.8.0 se considera cerrada. No se propone otra PR de implementación SQLCipher/CMBK; el desarrollo puede concentrarse en la siguiente prioridad funcional de ContaMovil.
