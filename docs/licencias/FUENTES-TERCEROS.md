# Licencias y atribuciones de componentes de terceros

Este inventario refleja las dependencias de ejecución y los recursos de terceros empaquetados por ContaMovil en la rama revisada. Los números de versión corresponden al catálogo Gradle del proyecto. Las dependencias transitivas conservan sus propios avisos; las agrupadas bajo Apache-2.0 se distribuyen bajo esa licencia según sus metadatos de publicación. Los textos legales aplicables prevalecen sobre cualquier resumen.

## Bibliotecas y componentes de software

### Apache License 2.0

- **RikkaUI Foundation y Components 0.3.0** — sistema de componentes y temas utilizado por la interfaz.
- **RikkaIcons Core, Tokens Core y Pack Tabler 0.1.0** — sistema de tokens e integración de iconos para Compose.
- **AndroidX Core KTX 1.15.0, Activity Compose 1.9.3 y Lifecycle Compose 2.8.7**.
- **Jetpack Compose UI, Animation y Material 3**, gestionados mediante Compose BOM 2025.12.00.
- **Room 2.8.5** — persistencia local.
- **AndroidX SQLite 2.6.2** — integración SQLite para Android.
- **Hilt 2.58 y Hilt Navigation Compose 1.2.0** — inyección de dependencias.
- **Kotlin 2.3.20 y Kotlin Coroutines 1.9.0** — lenguaje, runtime y concurrencia.

Texto completo: feature/contabilidad/src/main/assets/licenses/Apache-2.0.txt.

### BSD 3-Clause

- **SQLCipher for Android 4.17.0 — Zetetic LLC**. Se utiliza para el cifrado de la base de datos local. Se conserva el aviso de copyright y el texto BSD-3-Clause en feature/contabilidad/src/main/assets/licenses/BSD-3-Clause-Zetetic.txt.

### MIT

- **ContaMovil** — el código fuente propio del proyecto se distribuye bajo MIT; texto en LICENSE y copia consultable en feature/contabilidad/src/main/assets/licenses/MIT-LICENSE.txt.
- **Tabler Icons** — iconos vectoriales incorporados mediante el paquete Tabler de RikkaIcons. Se conserva el aviso de Paweł Kuna y el texto MIT en feature/contabilidad/src/main/assets/licenses/Tabler-MIT.txt. Proyecto: https://github.com/tabler/tabler-icons.

## Tipografías incluidas en la aplicación

Las siguientes familias están empaquetadas en feature/contabilidad/src/main/res/font y se distribuyen bajo **SIL Open Font License 1.1**:

- **Google Sans Flex** — Google Sans Flex Project Authors. Aviso y licencia: feature/contabilidad/src/main/assets/licenses/Google-Sans-Flex-OFL.txt. Proyecto: https://github.com/googlefonts/googlesans-flex.
- **Inter** — The Inter Project Authors. Aviso y licencia: feature/contabilidad/src/main/assets/licenses/Inter-OFL.txt. Proyecto: https://github.com/rsms/inter.
- **Manrope** — The Manrope Project Authors. Aviso y licencia: feature/contabilidad/src/main/assets/licenses/Manrope-OFL.txt. Proyecto: https://github.com/google/fonts/tree/main/ofl/manrope.
- **Source Sans Pro** — Adobe. Aviso y licencia: feature/contabilidad/src/main/assets/licenses/Source-Sans-Pro-OFL.txt. Proyecto: https://github.com/adobe-fonts/source-sans.

Las variantes tipográficas empaquetadas se han reducido a los rangos Unicode utilizados por la aplicación. Los archivos conservan sus metadatos de familia y autoría. Cada fuente mantiene su aviso individual y su licencia OFL 1.1.

## Dominio público

- **SQLite** — el código fuente del motor SQLite está dedicado al dominio público por sus autores y no requiere una licencia de copyright. La integración AndroidX SQLite es un componente separado y se identifica bajo Apache-2.0. Aviso informativo incluido en feature/contabilidad/src/main/assets/licenses/SQLite-Public-Domain.txt. Fuente oficial: https://www.sqlite.org/copyright.html.

## Componentes excluidos del inventario del APK

Las herramientas de compilación, plugins de Gradle, procesadores de anotaciones y dependencias exclusivas de pruebas no se presentan como bibliotecas incluidas en la aplicación instalada, porque no forman parte del paquete de ejecución distribuido. Sus licencias deben mantenerse en los avisos de desarrollo cuando se redistribuyan esos componentes por separado.

## Aviso

La pantalla «Licencias de Código Abierto» ofrece la identificación de los componentes, sus versiones, titulares y enlaces a los textos originales. No sustituye los avisos de copyright ni las condiciones completas de redistribución. Al actualizar una dependencia, fuente o paquete de iconos, este inventario y los archivos legales empaquetados deben revisarse junto con el cambio.
