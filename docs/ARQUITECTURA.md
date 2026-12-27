# Arquitectura de ContaMovil

## Módulos Gradle

El proyecto está dividido actualmente en tres módulos:

- **`:app`**: aplicación Android, punto de entrada, configuración, firma y composición de los módulos.
- **`:core:database`**: persistencia Room, entidades, DAOs, migraciones, esquemas versionados, cifrado, gestión de claves y respaldos.
- **`:feature:contabilidad`**: funcionalidad contable, pantallas Jetpack Compose, ViewModels, repositorios, informes y flujos de trabajo.

## Dependencias y límites

- `:app` integra los módulos de la aplicación.
- `:feature:contabilidad` puede depender de `:core:database`.
- Los módulos de funcionalidad no deben depender entre sí; la infraestructura compartida debe residir en módulos `:core:*`.
- La lógica contable, las migraciones y la persistencia deben mantenerse separadas de la presentación.
- Los cambios de interfaz no deben modificar reglas contables ni datos persistidos salvo que el alcance lo requiera y exista una migración compatible.

## Persistencia y cifrado

- Room administra la base de datos local.
- En la rama 0.8.0, Room abre la base productiva mediante SQLCipher y `SupportOpenHelperFactory`.
- La clave local de la base se gestiona mediante `DatabaseKeyManager` y Android Keystore; no se comparte como parte del respaldo portátil.
- La migración desde SQLite convencional utiliza staging, validaciones, marcadores durables y recuperación/rollback antes de abrir Room.
- Las operaciones de apertura deben fallar de forma conservadora ante claves ausentes o incorrectas y formatos desconocidos; no deben regenerar una clave para intentar abrir una base cifrada existente.
- Los esquemas Room se exportan a `core/database/schemas/` y se versionan en el repositorio. Toda modificación requiere migración explícita y pruebas de conservación de datos.

## Respaldos CMBK

- El formato portátil CMBK mantiene independencia de la clave SQLCipher local de cada dispositivo.
- La exportación e importación se realizan mediante los componentes portátiles de respaldo; el destino utiliza su propia clave local.
- La restauración valida el archivo y la base resultante antes de sustituir la base activa.
- Se conserva una ruta de rollback cifrado y se recuperan operaciones pendientes antes de abrir Room.
- La transferencia manual de un CMBK entre dispositivos no constituye sincronización simultánea ni crea una base compartida.

## Pruebas y evidencia

- Las pruebas unitarias cubren lógica que puede ejecutarse en JVM.
- Las pruebas instrumentadas verifican comportamiento con Android, Room y SQLCipher reales.
- Los workflows de CI, validación y pruebas instrumentadas F-07/F-14 asociados a la fusión de la integración SQLCipher/CMBK finalizaron correctamente.
- La evidencia automatizada no sustituye la validación física de actualización, apertura, respaldo y restauración en dispositivos.
- Las migraciones deben probarse con esquemas históricos disponibles; no se deben fabricar esquemas antiguos para afirmar una cobertura que el repositorio no contiene.

## Evolución prevista

La arquitectura debe permitir incorporar nuevos módulos funcionales sin acoplarlos directamente a Contabilidad. Entre las áreas previstas están Inventarios, gestión comercial y Facturación, Nóminas, Cobros y Pagos, activos fijos y costos.

Antes de introducir nuevos módulos o conexiones externas, se deben definir sus límites de datos, permisos, seguridad, migraciones y pruebas.
