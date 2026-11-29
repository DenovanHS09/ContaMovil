<div align="center">

<!-- Si tienes un logo en /branding, descomenta y ajusta la ruta:
<img src="branding/logo.png" alt="Logo de ContaMovil" width="120">
-->

# ContaMovil

**Gestión contable cubana en tu bolsillo: registra, consulta y analiza tu información contable desde Android, incluso sin conexión.**

[![Versión](https://img.shields.io/badge/versión-0.5.0-blue)](https://github.com/DenovanHS09/ContaMovil/releases)
[![Estado](https://img.shields.io/badge/estado-pre--release-orange)](#-consideraciones)
[![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?logo=android&logoColor=white)](#-instalación)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)](#-tecnologías)
[![Licencia](https://img.shields.io/badge/licencia-MIT-green)](LICENSE)

[⬇️ Descargar](https://github.com/DenovanHS09/ContaMovil/releases) ·
[✨ Características](#-características) ·
[🛠️ Compilar](#%EF%B8%8F-compilación-desde-el-código-fuente) ·
[🤝 Contribuir](#-contribuciones)

</div>

---

## 📖 Acerca del proyecto

**ContaMovil** es una aplicación Android nativa, desarrollada con **Kotlin** y **Jetpack Compose**, que facilita el registro, la consulta y el análisis de información contable desde el teléfono. Utiliza un plan de cuentas (nomenclador) de referencia y valida el principio de **partida doble** en cada comprobante.

| | |
|---|---|
| **Versión actual** | 0.5.0 (`v0.5`) |
| **Estado** | Pre-release |
| **Plataforma** | Android 8.0 o superior (API 26) |
| **Datos** | Almacenamiento local con Room |

<!-- 📸 Añade aquí capturas de pantalla para que el README gane mucho impacto visual:
<p align="center">
  <img src="docs/screenshots/inicio.png" width="22%" alt="Inicio">
  <img src="docs/screenshots/cuentas.png" width="22%" alt="Plan de cuentas">
  <img src="docs/screenshots/comprobantes.png" width="22%" alt="Comprobantes">
  <img src="docs/screenshots/informes.png" width="22%" alt="Informes">
</p>
-->

## 📑 Tabla de contenidos

- [Características](#-características)
- [Instalación](#-instalación)
- [Uso básico](#-uso-básico)
- [Tecnologías](#-tecnologías)
- [Estructura del proyecto](#-estructura-del-proyecto)
- [Compilación desde el código fuente](#%EF%B8%8F-compilación-desde-el-código-fuente)
- [Hoja de ruta](#%EF%B8%8F-hoja-de-ruta)
- [Consideraciones](#-consideraciones)
- [Reportar errores y sugerencias](#-reportar-errores-y-sugerencias)
- [Contribuciones](#-contribuciones)
- [Licencia](#-licencia)

---

## ✨ Características

| Módulo | Qué ofrece |
|---|---|
| 🏠 **Inicio** | Resumen general de la actividad contable, acceso rápido a las secciones y navegación simplificada con diseño renovado. |
| 📚 **Plan de cuentas** | Estructura jerárquica por grupos, subgrupos, cuentas y subcuentas, adaptada del nomenclador contable de referencia. |
| 🧾 **Comprobantes** | Registro y edición de operaciones, conservación de la numeración original al editar y **validación de partida doble** (débitos = créditos). |
| 📊 **Informes** | Saldos por niveles del plan de cuentas, detección de cuentas sin movimiento, saldos contrarios y códigos fuera del plan. |
| 📒 **Libros contables** | Libro diario, libro mayor y balance de comprobación. |
| 💾 **Respaldo** | Respaldo y restauración de los datos de la aplicación. |
| 📤 **Exportación** | Informes en **PDF** y **Excel (XLSX)**, con opción de guardar y compartir los documentos. |
| ⚖️ **Normativa** | Referencias normativas y sus modificaciones, revisión de cambios en las cuentas según su vigencia y herramientas de revisión del nomenclador. |

## 📲 Instalación

**Requisitos:** dispositivo Android 8.0 (API 26) o superior.

1. Ve a la sección de [**Releases**](https://github.com/DenovanHS09/ContaMovil/releases).
2. Descarga la APK de la versión más reciente.
3. Ábrela en tu dispositivo y permite la instalación desde orígenes desconocidos si Android lo solicita.

> [!WARNING]
> Esta es una versión preliminar. Úsala con fines de prueba y conserva copias de seguridad de la información importante.

## 🚀 Uso básico

1. Instala y abre **ContaMovil**.
2. En **Inicio**, consulta la información general.
3. En **Cuentas**, revisa el plan contable.
4. En **Comprobantes**, registra o consulta operaciones.
5. En **Informes**, analiza los resultados y expórtalos si lo necesitas.
6. En **Normativa**, consulta la información contable disponible.

## 🧰 Tecnologías

| Tecnología | Función |
|---|---|
| **Kotlin** | Lenguaje principal |
| **Jetpack Compose** | Interfaz de usuario |
| **Material 3** | Componentes visuales |
| **Room** | Persistencia de datos local |
| **MVVM** | Arquitectura de la aplicación |
| **Hilt** | Inyección de dependencias |
| **Gradle** | Construcción del proyecto |

## 🗂️ Estructura del proyecto

```text
ContaMovil/
├── .github/workflows/    # Compilación automática del APK
├── app/                  # Punto de entrada, tema y firma
├── branding/             # Recursos de identidad visual
├── core/database/        # Room: entidades, DAOs, migraciones y respaldo
├── docs/                 # Arquitectura y notas del nomenclador
├── feature/contabilidad/ # Pantallas, ViewModels y repositorios
├── gradle/
├── build.gradle.kts
├── gradle.properties
├── settings.gradle.kts
└── LICENSE
```

## 🛠️ Compilación desde el código fuente

<details>
<summary><b>Requisitos de desarrollo</b></summary>

- Android Studio
- JDK 17
- Android SDK 35
- Gradle 8.9

</details>

```bash
# 1. Clonar el repositorio
git clone https://github.com/DenovanHS09/ContaMovil.git
cd ContaMovil

# 2. Ejecutar las pruebas
gradle test

# 3. Generar la APK de depuración
gradle assembleDebug
```

La APK generada se encuentra normalmente en `app/build/outputs/apk/debug/`.

## 🗺️ Hoja de ruta

**Implementado**

- [x] Aplicación Android nativa con persistencia local (Room)
- [x] Nomenclador de cuentas cubano
- [x] Comprobantes con partida doble y edición de comprobantes existentes
- [x] Libro diario, mayor y balance de comprobación
- [x] Respaldo y restauración de datos
- [x] Saldos acumulados por subgrupo y grupo (informes por niveles)
- [x] Exportación de informes a PDF y Excel (XLSX)
- [x] Sección de información normativa
- [x] Rediseño de Inicio y Cuentas
- [x] Pruebas unitarias iniciales
- [x] Publicación de la versión preliminar 0.5.0

**Próximas etapas**

*Seguridad*
- [ ] Cifrado de la base de datos
- [ ] Acceso con huella o PIN

*Nuevos módulos contables*
- [ ] Inventario y almacenes
- [ ] Cobros, pagos, cuentas por cobrar y por pagar
- [ ] Activos fijos, costos y nómina

*Mejoras de la aplicación*
- [ ] Modernización visual de Comprobantes, Informes y Ajustes
- [ ] Ampliación de las pruebas funcionales
- [ ] Mejoras en la gestión y actualización del nomenclador
- [ ] Evaluación de integración con sistemas contables externos

## ⚠️ Consideraciones

- ContaMovil está en desarrollo; la versión 0.5.0 es preliminar y puede contener errores.
- Comprueba los resultados contables antes de usarlos en procesos oficiales.
- Contrasta las referencias normativas incluidas con las disposiciones oficiales vigentes.
- Conserva copias de seguridad de tus datos importantes.

## 🐞 Reportar errores y sugerencias

¿Encontraste un fallo, tienes una idea o una duda? Abre un issue desde el formulario guiado:

[**➕ Crear un nuevo issue**](https://github.com/DenovanHS09/ContaMovil/issues/new/choose)

| Si quieres... | Elige la plantilla |
|---|---|
| Informar de un fallo o comportamiento inesperado | 🐞 **Reportar un error** |
| Proponer una idea o mejora | 💡 **Sugerir una mejora** |
| Consultar o comunicar algo sobre cuentas, saldos, nomenclador o normativa | 📒 **Consulta o incidencia contable/normativa** |
| Resolver problemas de instalación, apertura o compatibilidad con tu dispositivo | 📱 **Instalación o compatibilidad** |
| Hacer cualquier otra pregunta | 💬 **Consulta general u otro asunto** |

**Para que podamos ayudarte mejor, indica:**
- La versión de ContaMovil y la sección de la app donde ocurre.
- Los pasos para reproducir el problema, lo que esperabas y lo que ocurrió.
- En temas contables, un **ejemplo numérico ficticio** y, si la conoces, la norma de referencia.

> [!IMPORTANT]
> Los issues son **públicos**. No publiques datos personales, contraseñas, documentos contables reales ni nombres de entidades, clientes o terceros. Usa datos ficticios o anonimizados.

> [!NOTE]
> Enviar una sugerencia no garantiza que se implemente. Una diferencia contable o normativa no siempre es un fallo del programa; se revisa antes de clasificarla.

## 🤝 Contribuciones

¡Las contribuciones, sugerencias y reportes de errores son bienvenidos!

1. Haz un **fork** del repositorio.
2. Crea una rama para tus cambios (`git checkout -b mi-mejora`).
3. Describe las modificaciones realizadas en tus commits.
4. Envía un **Pull Request** para su revisión.

Para errores, ideas o dudas sobre el nomenclador, consulta [Reportar errores y sugerencias](#-reportar-errores-y-sugerencias).

## 📄 Licencia

Distribuido bajo la licencia **MIT**. Consulta el archivo [LICENSE](LICENSE) para más información.
