<div align="center">

# ContaMovil

**Gestión contable cubana desde Android: registra, consulta y analiza información contable en el teléfono, con almacenamiento local y trabajo sin conexión.**

[![Versión pública](https://img.shields.io/badge/versión%20pública-0.7.1-blue)](https://github.com/DenovanHS09/ContaMovil/releases)
[![Desarrollo](https://img.shields.io/badge/en%20desarrollo-0.8.0-orange)](https://github.com/DenovanHS09/ContaMovil/tree/stabilization/0.8.0)
[![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?logo=android&logoColor=white)](#-instalación)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)](#-tecnologías)
[![Licencia](https://img.shields.io/badge/licencia-MIT-green)](LICENSE)

[⬇️ Descargar](https://github.com/DenovanHS09/ContaMovil/releases) · [✨ Características](#-características) · [🛠️ Compilar](#%EF%B8%8F-compilación-desde-el-código-fuente) · [🗺️ Hoja de ruta](#-hoja-de-ruta) · [🐞 Reportar un problema](#-reportar-errores-y-sugerencias)

</div>

---

## 📖 Acerca del proyecto

**ContaMovil** es una aplicación Android nativa desarrollada con **Kotlin** y **Jetpack Compose**. Su objetivo es llevar al teléfono herramientas de gestión contable inspiradas en los flujos de trabajo de Versat Sarasola, adaptadas al uso móvil y al contexto contable cubano.

El proyecto contempla dos líneas de trabajo a largo plazo: ofrecer funcionalidades de gestión propias en Android y estudiar la integración autorizada con instalaciones existentes que utilicen Microsoft SQL Server. Esta segunda línea todavía no está implementada. ContaMovil no es un producto oficial ni está afiliado a los desarrolladores de Versat Sarasola.

| | Estado |
|---|---|
| **Última versión pública** | 0.7.1 (preliminar) |
| **Rama de desarrollo** | 0.8.0 en validación; todavía no publicada |
| **Plataforma** | Android 8.0 o superior (API 26) |
| **Persistencia actual** | Base de datos local Room |
| **Conectividad diaria** | Las funciones contables principales trabajan con datos locales; las actualizaciones requieren Internet |

## 📑 Contenido

- [Características](#-características)
- [Novedades de la versión 0.7.1](#-novedades-de-la-versión-071)
- [Instalación](#-instalación)
- [Uso básico](#-uso-básico)
- [Tecnologías](#-tecnologías)
- [Estructura del proyecto](#-estructura-del-proyecto)
- [Compilación desde el código fuente](#%EF%B8%8F-compilación-desde-el-código-fuente)
- [Hoja de ruta](#-hoja-de-ruta)
- [Consideraciones](#-consideraciones)
- [Reportar errores y sugerencias](#-reportar-errores-y-sugerencias)
- [Contribuciones](#-contribuciones)
- [Licencia](#-licencia)

---

## ✨ Características

| Área | Funcionalidades disponibles |
|---|---|
| **Contabilidad** | Plan de cuentas jerárquico, comprobantes, partida doble, edición y anulación con conservación de la numeración histórica. |
| **Informes y libros** | Saldos por niveles, Libro Diario, Libro Mayor y Balance de Comprobación. |
| **Exportación** | Informes en PDF y Excel (XLSX). |
| **Perfil empresarial** | Clasificación del perfil, datos de la entidad y logotipo. La asignación normativa de determinados nomencladores continúa en revisión. |
| **Normativa** | Consulta de referencias y seguimiento de modificaciones del nomenclador. La información debe contrastarse con las fuentes oficiales vigentes. |
| **Experiencia de uso** | Navegación por secciones, tema claro/oscuro/sistema, tamaño de texto y familias tipográficas configurables. |
| **Actualizaciones** | Consulta de publicaciones de GitHub y descarga de APK con verificaciones antes de ofrecer su instalación. |
| **Datos y respaldos** | Almacenamiento local y herramientas de respaldo/restauración. Las mejoras de seguridad y portabilidad del respaldo continúan en desarrollo. |
| **Panel de módulos** | Acceso a Contabilidad y presentación de módulos futuros que todavía no están habilitados. |

## 🆕 Novedades de la versión 0.7.1

> Última versión pública preliminar. Consulta las [notas completas de la versión](https://github.com/DenovanHS09/ContaMovil/releases/tag/v0.7.1).

- **Anulación de comprobantes:** conserva los registros originales y la información asociada a la anulación.
- **Integridad de la numeración:** evita reutilizar números de comprobantes anulados.
- **Informes:** excluye los comprobantes anulados del Libro Diario, Libro Mayor y Balance de Comprobación.
- **Base de datos:** migración de Room 8 a Room 9, conservando los registros existentes.
- **Validaciones:** pruebas sobre anulación, numeración, partida doble, edición y exportaciones.

La rama 0.8.0 contiene trabajo posterior de seguridad, respaldos y pruebas. **Ese trabajo no debe interpretarse como una versión publicada** hasta que exista una publicación oficial en Releases.

## 📲 Instalación

**Requisito:** dispositivo con Android 8.0 (API 26) o superior.

1. Abre la sección de [Releases](https://github.com/DenovanHS09/ContaMovil/releases).
2. Descarga el APK de la última versión publicada.
3. Abre el archivo en el dispositivo y autoriza la instalación desde esa fuente si Android lo solicita.

Antes de actualizar, conserva una copia de seguridad de tus datos contables. No desinstales la aplicación para actualizarla: una desinstalación puede eliminar los datos almacenados localmente.

> [!WARNING]
> ContaMovil se encuentra en desarrollo y las versiones disponibles son preliminares. Comprueba los resultados contables y conserva respaldos de la información importante.

## 🚀 Uso básico

1. Abre **Inicio** para consultar el resumen de la aplicación.
2. En **Cuentas**, revisa el plan de cuentas disponible.
3. En **Comprobantes**, registra, consulta, edita o anula operaciones.
4. En **Informes**, consulta los saldos y libros contables.
5. Exporta los informes a PDF o Excel cuando lo necesites.
6. En **Normativa**, consulta las referencias disponibles.
7. En **Ajustes**, administra el perfil, la apariencia, las actualizaciones y los respaldos.

## 🧰 Tecnologías

| Tecnología | Uso |
|---|---|
| **Kotlin** | Lenguaje principal |
| **Jetpack Compose / Material 3** | Interfaz Android |
| **Room / SQLite** | Persistencia local |
| **MVVM** | Organización de presentación y lógica |
| **Hilt** | Inyección de dependencias |
| **Gradle** | Construcción y automatización |

## 🗂️ Estructura del proyecto

```text
ContaMovil/
├── .github/              # Plantillas de incidencias y workflows
├── app/                  # Punto de entrada, navegación y configuración
├── core/database/        # Room, entidades, DAOs, migraciones y seguridad
├── feature/contabilidad/ # Pantallas, ViewModels y lógica de contabilidad
├── docs/                 # Arquitectura, normativa y documentación técnica
├── gradle/
├── build.gradle.kts
├── settings.gradle.kts
└── LICENSE
```

## 🛠️ Compilación desde el código fuente

### Requisitos

- Android Studio compatible con el proyecto.
- JDK 17.
- Android SDK 35.
- Gradle Wrapper incluido en el repositorio.

Clona el repositorio y ejecuta desde su directorio raíz:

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

## 🗺️ Hoja de ruta

La hoja de ruta resume el estado por áreas, en lugar de enumerar cada cambio histórico. Las prioridades pueden ajustarse según las pruebas, la viabilidad técnica y la revisión de las necesidades del proyecto.

### Base funcional ya construida

La aplicación cuenta con un módulo contable operativo de alcance inicial: plan de cuentas, comprobantes con partida doble, libros e informes, exportación PDF/XLSX, perfil empresarial, preferencias visuales, consulta normativa, actualizaciones y persistencia local. También existen migraciones Room y pruebas automatizadas para partes de la lógica contable.

### Trabajo de estabilización — 0.8.0

La rama de desarrollo está centrada en reforzar la integridad y la seguridad de los datos: respaldos portátiles cifrados, validación de restauraciones, recuperación ante fallos, endurecimiento del almacenamiento y ampliación de las pruebas. La integración completa del cifrado de la base de datos local y la validación de todos los escenarios de recuperación siguen sujetas a comprobación. **La versión 0.8.0 no se considera publicada.**

### Funcionalidades pendientes del plan original

- **Inventarios y almacenes:** catálogo de productos, unidades de medida, almacenes, existencias, movimientos y documentos de inventario.
- **Gestión comercial:** clientes y proveedores, compras, ventas, facturación y operaciones relacionadas.
- **Cobros y pagos:** seguimiento de cuentas por cobrar y por pagar y sus documentos.
- **Nóminas:** gestión de trabajadores y procesos de nómina.
- **Activos fijos y costos:** control de activos, depreciación y herramientas de costos.
- **Análisis y automatización:** estadísticas, gráficos, alertas y ampliación de informes; evaluación del uso de cámara y lectura de códigos QR o de barras en los flujos donde aporte valor.
- **Nomencladores por perfil:** completar la correspondencia entre tipo de entidad, normativa aplicable y plan de cuentas, con respaldo documental y control de vigencia.
- **Integración con instalaciones existentes:** estudiar una conexión autorizada con Microsoft SQL Server y entornos Versat. Deben definirse permisos, seguridad, compatibilidad y estrategia de intercambio de datos antes de implementarla.
- **Evolución de la experiencia y calidad:** continuar modernizando Comprobantes e Informes y ampliar las pruebas funcionales, de migración, seguridad y compatibilidad.

### Criterio de conectividad

El funcionamiento local y sin conexión seguirá siendo una capacidad importante. La transferencia de información entre dispositivos mediante respaldos no equivale a sincronización en tiempo real. No existe actualmente una base de datos compartida ni sincronización automática entre teléfonos. Cualquier futura integración con SQL Server deberá diseñarse sin comprometer la autonomía de los datos locales ni la integridad contable.

## ⚠️ Consideraciones

- ContaMovil está en desarrollo. Las versiones publicadas son preliminares y pueden contener errores.
- Verifica los resultados contables antes de utilizarlos en procesos oficiales.
- Contrasta las referencias normativas con las disposiciones oficiales vigentes.
- Conserva respaldos actualizados y comprueba que puedan restaurarse.
- No publiques información real de entidades, clientes, proveedores, trabajadores ni documentos contables en los reportes públicos.

## 🐞 Reportar errores y sugerencias

Si encuentras un comportamiento inesperado, una diferencia contable, un problema de instalación o tienes una propuesta, utiliza el [formulario para crear un issue](https://github.com/DenovanHS09/ContaMovil/issues/new/choose).

| Necesitas... | Plantilla |
|---|---|
| Informar de un fallo o resultado inesperado | 🐞 Reportar un error |
| Proponer una función o mejora | 💡 Sugerir una mejora |
| Consultar cuentas, saldos, nomenclador o normativa | 📒 Consulta contable/normativa |
| Informar de problemas de instalación, actualización o compatibilidad | 📱 Instalación o compatibilidad |
| Hacer una pregunta que no encaja en las anteriores | 💬 Consulta general |

Para que el reporte sea útil, describe qué estabas haciendo, qué esperabas que ocurriera y qué ocurrió realmente. En errores, incluye los pasos para reproducirlos. En consultas contables, utiliza cifras ficticias y aporta la referencia normativa si la conoces.

> [!IMPORTANT]
> Los issues son públicos. No adjuntes bases de datos, respaldos, contraseñas, documentos reales ni capturas que expongan información privada. Anonimiza los ejemplos antes de publicarlos.

Una discrepancia contable o normativa no siempre representa un defecto del programa. Se revisará su origen antes de clasificarla como error.

## 🤝 Contribuciones

Las sugerencias, reportes y contribuciones son bienvenidos.

1. Revisa los issues abiertos para evitar duplicados.
2. Para cambios de código, crea una rama específica a partir de la rama de desarrollo correspondiente.
3. Describe el propósito y el alcance de tus modificaciones.
4. Ejecuta las pruebas aplicables y explica qué validaste.
5. Envía un Pull Request para su revisión.

Los cambios que afecten cálculos, datos, migraciones o reglas contables requieren especial cuidado y pruebas. Consulta también la documentación disponible en `docs/`.

## 📄 Licencia

Distribuido bajo la licencia **MIT**. Consulta el archivo [LICENSE](LICENSE) para más información.
