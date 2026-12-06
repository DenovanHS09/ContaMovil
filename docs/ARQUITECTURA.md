# Arquitectura de ContaMovil

## Módulos Gradle

El proyecto está dividido actualmente en tres módulos:

- **`:app`**: aplicación Android, punto de entrada, configuración, firma y composición de los módulos.
- **`:core:database`**: persistencia Room/SQLite, entidades, DAOs, migraciones, esquemas versionados y componentes de seguridad de base de datos.
- **`:feature:contabilidad`**: funcionalidad contable, pantallas Jetpack Compose, ViewModels, repositorios, informes y flujos de trabajo de la aplicación.

## Dependencias y límites

- `:app` integra los módulos de la aplicación.
- `:feature:contabilidad` puede depender de `:core:database`.
- Los módulos de funcionalidad no deben depender entre sí; la infraestructura compartida debe residir en módulos `:core:*`.
- La lógica contable, las migraciones y la persistencia deben mantenerse separadas de la presentación.
- Los cambios de interfaz no deben modificar reglas contables ni datos persistidos salvo que el alcance lo requiera expresamente y exista una migración compatible.

## Persistencia y datos

- Room administra la base de datos local.
- Los esquemas de Room se exportan a `core/database/schemas/` y se versionan en el repositorio.
- Toda modificación del esquema requiere una migración explícita y pruebas de conservación de datos.
- Los respaldos y las restauraciones deben validar el contenido antes de sustituir la base activa y conservar una ruta segura de recuperación ante fallos.
- La base de datos local es independiente en cada dispositivo. La transferencia de un respaldo entre dispositivos no constituye sincronización simultánea.

## Seguridad: estado de desarrollo

La rama 0.8.0 incorpora componentes y pruebas para el cifrado de respaldos portátiles, la gestión de claves y la preparación de la migración a SQLCipher. La presencia de dependencias o componentes de cifrado en el código **no significa que la base de datos activa esté ya cifrada**. La integración de SQLCipher, la protección de los mecanismos de recuperación y las pruebas de actualización/restauración deben validarse antes de declarar completado el cifrado integral.

## Pruebas

- Las pruebas unitarias cubren lógica de dominio, validaciones y componentes que pueden ejecutarse en JVM.
- Las pruebas instrumentadas verifican comportamiento con Android, Room y SQLite reales.
- La compilación de una APK no sustituye las pruebas instrumentadas ni la comprobación funcional en dispositivos.
- Las migraciones deben probarse con esquemas históricos disponibles; no se deben fabricar esquemas antiguos para afirmar una cobertura que el repositorio no contiene.

## Evolución prevista

La arquitectura debe permitir incorporar nuevos módulos funcionales sin acoplarlos directamente a Contabilidad. Entre las áreas previstas están Inventarios, Nóminas, Cobros y Pagos, gestión comercial y activos fijos. La integración con instalaciones existentes mediante Microsoft SQL Server es una línea futura de investigación y diseño; no existe actualmente una conexión SQL Server operativa ni sincronización en tiempo real.

Antes de introducir nuevos módulos o conexiones externas, se deben definir sus límites de datos, permisos, seguridad, migraciones y pruebas.
