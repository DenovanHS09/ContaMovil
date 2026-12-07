# Auditoría de arranque y coordinación de SQLCipher

**Base auditada:** `stabilization/0.8.0`  
**Fecha:** 2026-12-07  
**Alcance:** inspección estática de la coordinación entre recuperación de restauraciones, Room, gestión de claves y migración SQLite/SQLCipher. No se activa cifrado en producción.

## 1. Estado observado

### 1.1 Punto de entrada de Room

`core/database/src/main/java/com/contamovil/core/database/di/DatabaseModule.kt`

El proveedor `provideDatabase()` ejecuta primero:

1. `RespaldoManager.recuperarRestauracionPendiente(context)`.
2. `Room.databaseBuilder(...)` con las migraciones 1→2 hasta 8→9.
3. Construye Room sin `SupportOpenHelperFactory`; el comentario TODO confirma que SQLCipher aún no está conectado.

**Conclusión:** el arranque recupera una restauración CMBK pendiente antes de Room, pero no coordina todavía la recuperación de la clave SQLCipher, la identificación del formato de la base ni una conversión de cifrado.

### 1.2 Gestor de claves

`DatabaseKeyManager` protege una clave de base de datos de 256 bits mediante AES-GCM y Android Keystore. Su método `recoverInterruptedCreation(databaseFile)`:

- conserva la clave/temporal ante formatos desconocidos o bases que no identifica como SQLite plaintext;
- solo permite limpiar una creación incompleta cuando el archivo está ausente o tiene cabecera SQLite convencional;
- no genera automáticamente una clave nueva;
- no valida por sí mismo el esquema completo ni la integridad SQLite.

**Conclusión:** sus reglas de recuperación son deliberadamente conservadoras, pero el método no está integrado en el proveedor actual de Room. No debe llamarse a ciegas antes de clasificar el estado de la base.

### 1.3 Migrador

`DatabaseEncryptionMigrator` ya implementa conversión SQLite→SQLCipher y exportación SQLCipher→SQLite. La conversión:

- exige origen válido y destino inexistente;
- valida cabecera, `user_version`, `integrity_check` y `foreign_key_check` del origen;
- exporta mediante `sqlcipher_export`;
- valida la base cifrada con la clave y la versión esperada;
- no sustituye ni elimina el archivo original.

**Conclusión:** es una primitiva de conversión, no un coordinador de arranque. El llamador todavía debe controlar cierre de Room, staging, swap, marcador durable y rollback.

### 1.4 Respaldo y restauración CMBK

`RespaldoManager` sigue trabajando con la base activa como SQLite convencional en sus rutas principales:

- `crearCopiaConsistente()` usa `VACUUM INTO` desde el helper de Room;
- `validar()` exige cabecera SQLite y abre con Android `SQLiteDatabase`;
- la restauración prepara una copia SQLite, reemplaza el archivo activo y valida con Room convencional.

**Conclusión:** conectar SQLCipher directamente a Room sin adaptar primero CMBK rompería supuestos de exportación, validación y restauración. La exportación plaintext del migrador es una primitiva disponible, pero aún no está integrada en el flujo CMBK.

## 2. Brecha principal

Actualmente existen componentes probados por separado, pero falta una máquina de estados de arranque que coordine de forma segura:

1. recuperación de rollback CMBK pendiente;
2. identificación de la base activa (ausente, SQLite plaintext, SQLCipher o desconocida);
3. lectura/recuperación de clave sin sustituir una clave perdida;
4. migración a un archivo de staging;
5. validación del staging;
6. reemplazo atómico con marcador durable y copia de rollback;
7. apertura de Room con el factory correspondiente;
8. validación posterior y retirada segura del rollback.

No debe inferirse que una base está vacía/recién creada solo porque no se pueda abrir con una clave, ni generar otra clave cuando existe una base cifrada cuya clave no está disponible.

## 3. Matriz de decisiones requerida

| Estado observado | Comportamiento seguro |
|---|---|
| Base ausente y sin artefactos de clave | Permitir inicialización controlada; crear clave solo dentro de un flujo transaccional definido |
| SQLite plaintext válido, sin clave previa | Mantener Room convencional, validar y preparar conversión en staging |
| SQLCipher válido y clave disponible | Abrir con SQLCipher; no regenerar clave |
| SQLCipher o formato cifrado con clave ausente/dañada | Detener apertura con error recuperable; conservar base, temporales y alias disponibles |
| Archivo vacío, truncado o formato desconocido | No limpiar claves ni sustituir archivos; conservar para diagnóstico/recuperación |
| Marcador de swap/rollback pendiente | Resolver rollback antes de abrir cualquier instancia Room |

Esta matriz es un requisito de diseño; no describe un comportamiento ya implementado.

## 4. Secuencia recomendada antes de activar SQLCipher

### Fase A — coordinador aislado y pruebas

- Diseñar un coordinador de arranque independiente de Hilt/Room.
- Definir estados explícitos y resultados tipados; evitar decisiones basadas únicamente en excepciones genéricas.
- Probar estados de archivo ausente, SQLite válido, SQLCipher válido, clave ausente, clave corrupta, archivo vacío y formato desconocido.
- Probar interrupciones simuladas en cada transición de staging/swap/rollback.
- Verificar que los bytes de la base original y los artefactos de clave permanecen intactos ante estados no reconocidos.

### Fase B — migración transaccional

- Ejecutar migraciones Room necesarias sobre plaintext antes de cifrar.
- Cerrar todos los handles SQLite/Room antes de convertir.
- Convertir a staging en el mismo volumen/directorio privado que permita un reemplazo atómico.
- Validar staging con SQLCipher, versión 9, integridad y claves foráneas.
- Persistir el marcador y la copia previa antes del swap.
- Reabrir y validar con Room+SQLCipher antes de retirar rollback.

### Fase C — compatibilidad CMBK

Antes de conectar el factory SQLCipher a Room, adaptar exportación/restauración CMBK para que el formato portátil siga siendo independiente de la clave local del dispositivo:

- exportar la base cifrada a SQLite plaintext temporal privado;
- validar y cifrar ese temporal con la contraseña CMBK;
- al restaurar, descifrar y validar el CMBK, convertirlo a SQLCipher con la clave local vigente y solo entonces instalarlo;
- mantener rollback cifrado y limpiar sidecars WAL/SHM/journal de forma segura.

### Fase D — integración final

Solo después de completar A–C, conectar `SupportOpenHelperFactory` en `DatabaseModule`, con pruebas de instalación nueva, actualización desde plaintext, apertura cifrada, clave incorrecta/ausente, CMBK y recuperación tras interrupciones.

## 5. Límites de esta auditoría

- Inspección estática de los archivos indicados; no equivale a ejecución en dispositivo.
- No se modificó código de producción.
- No se conectó SQLCipher a Room.
- No se alteró la base activa ni el formato CMBK.
- No se repite la prueba física CMBK ya completada.

## 6. Próximo bloque propuesto

Implementar únicamente la **Fase A**: un coordinador de estados aislado y pruebas instrumentadas, sin conectarlo todavía al arranque real. Tras revisar esas pruebas y los resultados de CI, abordar la transacción de migración y luego CMBK.
