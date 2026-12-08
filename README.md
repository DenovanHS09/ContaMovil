<div align="center">

# ContaMovil

**Gestión contable cubana desde Android. Registra, consulta y analiza información contable desde tu teléfono.**

[![Versión pública](https://img.shields.io/badge/versión%20pública-0.7.1-blue)](https://github.com/DenovanHS09/ContaMovil/releases)
[![Desarrollo](https://img.shields.io/badge/desarrollo-0.8.0-orange)](https://github.com/DenovanHS09/ContaMovil/tree/stabilization/0.8.0)
[![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?logo=android&logoColor=white)](#instalación)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)](#tecnologías)
[![Licencia](https://img.shields.io/badge/licencia-MIT-green)](LICENSE)

[Descargar](https://github.com/DenovanHS09/ContaMovil/releases) · [Características](#características) · [Compilar](#compilación) · [Hoja de ruta](#hoja-de-ruta) · [Reportar un problema](#reportar-errores-y-sugerencias)

</div>

---

## Acerca del proyecto

**ContaMovil** es una aplicación Android nativa desarrollada con **Kotlin** y **Jetpack Compose**, orientada a la gestión contable en dispositivos móviles. Está diseñada para trabajar con información almacenada localmente y mantener disponibles las funciones contables principales sin conexión a Internet.

| | Estado |
|---|---|
| Última versión pública | 0.7.1 (preliminar) |
| Rama de desarrollo | 0.8.0, en estabilización |
| Plataforma | Android 8.0 o superior (API 26) |
| Persistencia | Room sobre SQLite, con cifrado SQLCipher integrado en la rama 0.8.0 |
| Conectividad | Operaciones contables locales; Internet para consultar y descargar actualizaciones |

La versión 0.8.0 continúa en desarrollo y no debe considerarse publicada hasta que aparezca como versión oficial en [Releases](https://github.com/DenovanHS09/ContaMovil/releases).

## Contenido

- [Características](#características)
- [Versión pública 0.7.1](#versión-pública-071)
- [Instalación](#instalación)
- [Uso básico](#uso-básico)
- [Tecnologías](#tecnologías)
- [Estructura](#estructura)
- [Compilación](#compilación)
- [Hoja de ruta](#hoja-de-ruta)
- [Consideraciones](#consideraciones)
- [Reportar errores y sugerencias](#reportar-errores-y-sugerencias)
- [Contribuciones](#contribuciones)
- [Licencia](#licencia)

## Características

| Área | Funcionalidades |
|---|---|
| Contabilidad | Plan de cuentas jerárquico, comprobantes, partida doble, edición y anulación con conservación de la numeración histórica. |
| Informes y libros | Saldos por niveles, Libro Diario, Libro Mayor y Balance de Comprobación. |
| Exportación | Informes en PDF y Excel (XLSX). |
| Perfil empresarial | Datos de la entidad, clasificación y logotipo. |
| Normativa | Consulta de referencias y seguimiento de modificaciones del nomenclador; debe contrastarse con fuentes oficiales vigentes. |
| Apariencia | Temas claro, oscuro y sistema; tamaño de texto y familias tipográficas configurables. |
| Actualizaciones | Consulta de publicaciones y descarga de APK con comprobaciones de integridad, paquete, versión y firma. |
| Datos y respaldos | Almacenamiento local cifrado en la rama 0.8.0 y flujo CMBK portátil con protección mediante contraseña. |
| Panel de módulos | Acceso a Contabilidad y presentación de áreas previstas que aún no están habilitadas. |

## Versión pública 0.7.1

La última versión pública es la **0.7.1**, publicada como preliminar. Consulta las [notas de la versión](https://github.com/DenovanHS09/ContaMovil/releases/tag/v0.7.1).

- Anulación de comprobantes sin borrar su historial.
- Conservación de la numeración: los números anulados no se reutilizan.
- Exclusión de comprobantes anulados de los informes contables correspondientes.
- Migración de Room hasta el esquema 9.
- Validaciones de partida doble, edición, anulación y exportaciones.

La rama 0.8.0 incorpora trabajo posterior de seguridad, almacenamiento cifrado y respaldos. Esos cambios todavía no forman parte de una versión pública.

## Instalación

**Requisito:** Android 8.0 (API 26) o superior.

1. Abre [Releases](https://github.com/DenovanHS09/ContaMovil/releases).
2. Descarga el APK de la última versión publicada.
3. Abre el archivo y autoriza la instalación desde esa fuente si Android lo solicita.

Antes de actualizar, crea y conserva un respaldo de tus datos. No desinstales la aplicación para actualizarla: la desinstalación puede eliminar los datos almacenados localmente.

> **Aviso:** ContaMovil está en desarrollo y las versiones disponibles son preliminares. Comprueba los resultados contables y conserva respaldos de la información importante.

## Uso básico

1. En **Cuentas**, consulta el plan de cuentas.
2. En **Comprobantes**, registra, consulta, edita o anula operaciones.
3. En **Informes**, consulta saldos y libros contables.
4. Exporta informes a PDF o Excel.
5. En **Normativa**, consulta las referencias disponibles.
6. En **Ajustes**, administra el perfil, la apariencia, las actualizaciones y los respaldos.

## Tecnologías

| Tecnología | Uso |
|---|---|
| Kotlin | Lenguaje principal |
| Jetpack Compose / Material 3 | Interfaz Android |
| Room / SQLite | Persistencia local |
| SQLCipher | Cifrado de la base de datos local en 0.8.0 |
| MVVM | Organización de presentación y lógica |
| Hilt | Inyección de dependencias |
| Gradle | Construcción y automatización |

## Estructura

```text
ContaMovil/
├── .github/               # Plantillas de incidencias y workflows
├── app/                   # Entrada, navegación y configuración
├── core/database/         # Room, migraciones, seguridad y respaldos
├── feature/contabilidad/  # Pantallas y lógica contable
├── docs/                  # Arquitectura, auditorías y documentación
├── gradle/
├── build.gradle.kts
├── settings.gradle.kts
└── LICENSE
```

## Compilación

### Requisitos

- Android Studio compatible con el proyecto.
- JDK 17.
- Android SDK 35.
- Gradle Wrapper incluido en el repositorio.

```bash
git clone https://github.com/DenovanHS09/ContaMovil.git
cd ContaMovil

# Pruebas unitarias
./gradlew test

# APK de depuración
./gradlew assembleDebug
```

En Windows utiliza `gradlew.bat`. La APK de depuración se genera normalmente en `app/build/outputs/apk/debug/`.

Las pruebas instrumentadas requieren un emulador o dispositivo Android conectado. Una compilación correcta no sustituye esas pruebas ni la validación funcional en un teléfono.

## Hoja de ruta

La hoja de ruta resume las áreas principales, no cada cambio histórico.

### Base funcional disponible

- Módulo de Contabilidad con plan de cuentas, comprobantes y partida doble.
- Libros e informes contables y exportación PDF/XLSX.
- Perfil empresarial y preferencias de apariencia.
- Consulta de referencias normativas.
- Actualizador basado en GitHub Releases.
- Persistencia local, migraciones Room y pruebas automatizadas.

### Estabilización 0.8.0

La rama 0.8.0 ha incorporado la integración productiva de SQLCipher con Room, gestión de claves, migración transaccional desde SQLite convencional y adaptación del flujo CMBK para exportar y restaurar entre dispositivos con claves locales independientes. Los workflows de CI, validación y pruebas instrumentadas asociados a la fusión de esta integración finalizaron correctamente. Continúan las comprobaciones físicas finales y la estabilización general antes de publicar la versión.

### Funcionalidades pendientes

- **Inventarios y almacenes:** productos, unidades de medida, almacenes, existencias, movimientos y documentos.
- **Gestión comercial y facturación:** clientes, proveedores, compras, ventas y documentos relacionados.
- **Cobros y pagos:** cuentas por cobrar y pagar, vencimientos y seguimiento de operaciones.
- **Nóminas:** trabajadores y procesos de nómina.
- **Activos fijos y costos:** control de activos, depreciación y herramientas de costos.
- **Análisis:** estadísticas, gráficos, alertas y ampliación de informes.
- **Nomencladores por perfil:** completar correspondencias normativas con fuentes y vigencia documentadas.
- **Experiencia y calidad:** evolución de pantallas, accesibilidad, compatibilidad y ampliación de pruebas funcionales y de seguridad.

### Conectividad y datos

El funcionamiento local y sin conexión seguirá siendo una capacidad central. La transferencia de respaldos entre dispositivos no equivale a sincronización en tiempo real: actualmente no existe una base de datos compartida ni sincronización automática entre teléfonos.

## Consideraciones

- ContaMovil está en desarrollo. Las versiones publicadas son preliminares y pueden contener errores.
- Verifica los resultados contables antes de utilizarlos en procesos oficiales.
- Contrasta las referencias normativas con las disposiciones oficiales vigentes.
- Conserva respaldos actualizados y comprueba periódicamente que puedan restaurarse.
- No publiques información real de entidades, clientes, proveedores, trabajadores ni documentos contables en reportes públicos.

## Reportar errores y sugerencias

Utiliza el [formulario de incidencias](https://github.com/DenovanHS09/ContaMovil/issues/new/choose).

| Necesitas... | Plantilla |
|---|---|
| Informar de un fallo o resultado inesperado | 🐞 Reportar un error |
| Proponer una función o mejora | 💡 Sugerir una mejora |
| Consultar cuentas, saldos, nomenclador o normativa | 📒 Consulta contable/normativa |
| Informar de instalación, actualización o compatibilidad | 📱 Instalación o compatibilidad |
| Hacer otra pregunta | 💬 Consulta general |

Describe qué estabas haciendo, qué esperabas y qué ocurrió. En errores, incluye pasos para reproducirlos. En consultas contables, utiliza cifras ficticias y aporta la referencia normativa si la conoces.

> **Privacidad:** los issues son públicos. No adjuntes bases de datos, respaldos, contraseñas, documentos reales ni capturas con información privada. Anonimiza los ejemplos.

Una discrepancia contable o normativa no siempre representa un defecto del programa; se revisará su origen antes de clasificarla como error.

## Contribuciones

Las sugerencias, reportes y contribuciones son bienvenidos.

1. Revisa los issues abiertos para evitar duplicados.
2. Crea una rama específica desde la rama de desarrollo correspondiente.
3. Describe el propósito y alcance de los cambios.
4. Ejecuta las pruebas aplicables y explica qué validaste.
5. Envía un Pull Request para su revisión.

Los cambios que afecten cálculos, datos, migraciones o reglas contables requieren especial cuidado y pruebas. Consulta la documentación de `docs/`.

## Licencia

Distribuido bajo la licencia **MIT**. Consulta [LICENSE](LICENSE) para más información.
