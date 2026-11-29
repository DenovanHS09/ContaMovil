ContaMovil

Aplicación Android para la gestión contable y el control de operaciones económicas.

ContaMovil es un proyecto desarrollado con Kotlin y Jetpack Compose, orientado a facilitar el registro, consulta y análisis de información contable desde dispositivos Android.

<escape> </escape>

Versión actual: 0.5.0
Etiqueta: "v0.5"
Estado: Pre-release
Plataforma: Android 8.0 o superior (API 26)

---

Índice

- "Características principales" (#características-principales)
- "Instalación" (#instalación)
- "Uso básico" (#uso-básico)
- "Tecnologías utilizadas" (#tecnologías-utilizadas)
- "Estructura del proyecto" (#estructura-del-proyecto)
- "Compilación desde el código fuente" (#compilación-desde-el-código-fuente)
- "Hoja de ruta" (#hoja-de-ruta)
- "Consideraciones" (#consideraciones)
- "Contribuciones" (#contribuciones)
- "Licencia" (#licencia)

---

Características principales

Inicio

- Pantalla principal con información general de la actividad contable.
- Acceso a las principales secciones de la aplicación.
- Interfaz renovada con diseño profesional y navegación simplificada.

Plan de cuentas

- Consulta y organización de las cuentas contables.
- Estructura jerárquica por grupos, subgrupos, cuentas y subcuentas.
- Adaptación del nomenclador contable utilizado como referencia por el proyecto.

Comprobantes

- Registro de operaciones contables.
- Edición de comprobantes existentes.
- Conservación de la numeración original al editar.
- Validación del principio de partida doble: débitos y créditos deben coincidir.

Informes contables

- Consulta de saldos por diferentes niveles del plan de cuentas.
- Identificación de cuentas sin movimiento.
- Detección de saldos contrarios y códigos fuera del plan.
- Generación de informes para facilitar el análisis contable.

Exportación

- Exportación de informes a PDF.
- Exportación de información a Excel (XLSX).
- Posibilidad de guardar y compartir los documentos generados.

Normativa contable

- Sección dedicada a la información normativa.
- Consulta de referencias normativas y sus modificaciones.
- Revisión de cambios en las cuentas según su vigencia.
- Herramientas de revisión del nomenclador contable.

---

Instalación

Requisitos

- Dispositivo Android 8.0 o superior.
- Arquitectura compatible con la APK publicada.

Descargar la aplicación

Las versiones disponibles se publican en la sección de Releases del repositorio:

"Descargar ContaMovil" (https://github.com/DenovanHS09/ContaMovil/releases)

Al tratarse de una versión preliminar, se recomienda utilizarla con fines de prueba y conservar copias de seguridad de la información importante.

---

Uso básico

1. Instalar la aplicación en el dispositivo Android.
2. Abrir ContaMovil.
3. Acceder a la sección Inicio para consultar la información general.
4. Utilizar Cuentas para consultar el plan contable.
5. Registrar o consultar operaciones desde Comprobantes.
6. Revisar los resultados desde Informes.
7. Consultar la sección Normativa para revisar la información contable disponible.

---

Tecnologías utilizadas

Tecnología| Función
Kotlin| Lenguaje principal
Jetpack Compose| Interfaz de usuario
Material 3| Componentes visuales
Room| Persistencia de datos local
MVVM| Organización de la arquitectura
Hilt| Inyección de dependencias
Gradle| Construcción del proyecto

---

Estructura del proyecto

La organización principal del repositorio es la siguiente:

ContaMovil/
│
├── .github/
│   └── workflows/
│
├── app/
│
├── branding/
│
├── core/
│   └── database/
│
├── docs/
│
├── feature/
│   └── contabilidad/
│
├── gradle/
│
├── build.gradle.kts
├── gradle.properties
├── settings.gradle.kts
└── LICENSE

---

Compilación desde el código fuente

Requisitos de desarrollo

- Android Studio.
- JDK 17.
- Android SDK 35.
- Gradle 8.9.

Compilar

Clonar el repositorio:

git clone https://github.com/DenovanHS09/ContaMovil.git

Entrar en el directorio:

cd ContaMovil

Ejecutar las pruebas:

gradle test

Generar la APK de depuración:

gradle assembleDebug

La APK generada se encuentra normalmente en:

app/build/outputs/apk/debug/

---

Hoja de ruta

Implementado

- [x] Aplicación Android nativa.
- [x] Persistencia local mediante Room.
- [x] Navegación principal.
- [x] Rediseño de Inicio.
- [x] Rediseño de Cuentas.
- [x] Registro y edición de comprobantes.
- [x] Validación de partida doble.
- [x] Informes contables por niveles.
- [x] Exportación PDF y XLSX.
- [x] Sección de información normativa.
- [x] Pruebas unitarias iniciales.
- [x] Publicación de la versión preliminar 0.5.0.

En desarrollo y próximas etapas

- [ ] Modernización visual de Comprobantes.
- [ ] Modernización visual de Informes.
- [ ] Modernización visual de Ajustes.
- [ ] Ampliación de las pruebas funcionales.
- [ ] Mejoras en la gestión y actualización del nomenclador.
- [ ] Evaluación de futuras opciones de integración con sistemas contables externos.

---

Consideraciones

- ContaMovil se encuentra en desarrollo.
- La versión 0.5.0 es una versión preliminar y puede contener errores.
- Se recomienda comprobar los resultados contables antes de utilizarlos en procesos oficiales.
- Las referencias normativas incluidas en el proyecto deben contrastarse con las disposiciones oficiales vigentes.
- Se recomienda conservar copias de seguridad de los datos importantes.

---

Contribuciones

Las contribuciones, sugerencias y reportes de errores son bienvenidos.

Para colaborar:

1. Realiza un fork del repositorio.
2. Crea una rama para tus cambios.
3. Describe las modificaciones realizadas.
4. Envía un Pull Request para su revisión.

Repositorio: "DenovanHS09/ContaMovil" (https://github.com/DenovanHS09/ContaMovil)

---

Licencia

Este proyecto se distribuye bajo la licencia MIT.

Consulta el archivo "LICENSE" (LICENSE) para conocer los términos de uso y distribución.
