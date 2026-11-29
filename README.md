📱 ContaMovil

Aplicación de contabilidad para Android basada en el nomenclador de cuentas cubano.

ContaMovil es una aplicación diseñada para facilitar el registro, organización y consulta de operaciones contables desde dispositivos Android. Funciona sin conexión a Internet y utiliza una base de datos local para almacenar la información.

Su objetivo es proporcionar herramientas prácticas para la gestión contable, incluyendo administración de cuentas, comprobantes, libros, informes y consulta de normativa contable.

Estado del proyecto

- Versión actual: 0.5.0
- Etiqueta: v0.5
- Estado: Pre-release (versión preliminar)
- Plataforma: Android
- Compatibilidad: Android 8.0 (API 26) o superior.

Esta versión se encuentra en fase de pruebas. Se recomienda realizar copias de seguridad periódicas de la información.

---

Índice de contenidos

- "Características principales" (#características-principales)
  - "Inicio" (#inicio)
  - "Plan de cuentas" (#plan-de-cuentas)
  - "Comprobantes" (#comprobantes)
  - "Informes contables" (#informes-contables)
  - "Exportación de informes" (#exportación-de-informes)
  - "Normativa contable" (#normativa-contable)
  - "Respaldo y conservación de datos" (#respaldo-y-conservación-de-datos)
- "Instalación" (#instalación)
- "Uso básico" (#uso-básico)
- "Tecnologías utilizadas" (#tecnologías-utilizadas)
- "Estructura del proyecto" (#estructura-del-proyecto)
- "Compilar desde el código fuente" (#compilar-desde-el-código-fuente)
  - "Requisitos" (#requisitos)
  - "Compilación de prueba" (#compilación-de-prueba)
  - "Publicación" (#publicación)
- "Hoja de ruta" (#hoja-de-ruta)
  - "Funcionalidades implementadas" (#funcionalidades-implementadas)
  - "Desarrollo futuro" (#desarrollo-futuro)
- "Consideraciones importantes" (#consideraciones-importantes)
- "Contribuciones" (#contribuciones)
- "Licencia" (#licencia)

---

Características principales

Inicio

- Pantalla principal con información general de la actividad contable.
- Acceso organizado a las principales secciones de la aplicación.
- Interfaz renovada con identidad visual propia.

Plan de cuentas

- Nomenclador de cuentas cubano.
- Estructuras de grupos, subgrupos, cuentas y subcuentas.
- Organización jerárquica de las cuentas.
- Búsqueda por código o denominación.
- Sugerencia automática de cuenta madre.
- Identificación de códigos fuera de los rangos establecidos.
- Configuración de perfiles para entidades estatales y no estatales.

Comprobantes

- Registro de operaciones contables mediante partida doble.
- Validación de igualdad entre débitos y créditos.
- Edición de comprobantes existentes.
- Conservación de la numeración original al editar.
- Registro de fecha y hora de modificación.
- Almacenamiento de importes en CUP.

Informes contables

- Libro diario.
- Libro mayor, con saldo anterior y saldo corriente.
- Balance de comprobación.
- Informe de saldos por niveles:
  - Grupos.
  - Subgrupos.
  - Cuentas.
  - Subcuentas.
- Identificación de cuentas sin movimientos.
- Detección de saldos contrarios y códigos fuera del nomenclador.

Exportación de informes

- Generación de documentos PDF.
- Exportación a Excel (XLSX).
- Formato de informes adaptado para su consulta e impresión.
- Guardado de documentos mediante el selector de archivos de Android.
- Posibilidad de compartir los informes generados.

Normativa contable

- Sección dedicada a la consulta normativa.
- Registro de versiones y modificaciones de cuentas.
- Historial de cambios normativos.
- Revisiones y auditoría del nomenclador.
- Consulta de estructuras contables según el perfil de entidad.
- Referencias a las resoluciones incorporadas en los datos normativos del proyecto.

Respaldo y conservación de datos

- Base de datos local mediante Room (SQLite).
- Migraciones para adaptar la estructura de datos entre versiones.
- Respaldo de la información.
- Restauración desde archivos de respaldo.
- Validación del archivo antes de restaurar.

---

Instalación

1. Accede a la sección "Releases" (../../releases).
2. Selecciona la versión que deseas probar.
3. Descarga el archivo APK.
4. Abre el archivo desde tu dispositivo Android.
5. Autoriza la instalación desde fuentes externas si Android lo solicita.

Requisitos mínimos: Android 8.0 (API 26).

«Las versiones preliminares están destinadas a pruebas. Antes de actualizar, realiza un respaldo de tus datos.»

---

Uso básico

1. Cuentas: consulta el nomenclador y configura el perfil de entidad correspondiente.
2. Comprobantes: registra operaciones seleccionando las cuentas e introduciendo los importes en débito y crédito.
3. Informes: consulta los libros contables y los estados de saldos.
4. Exportación: genera informes en PDF o Excel para guardarlos o compartirlos.
5. Normativa: consulta las referencias, versiones y revisiones del nomenclador.
6. Ajustes: administra las opciones de la aplicación y realiza copias de seguridad.

---

Tecnologías utilizadas

Área| Tecnología
Lenguaje principal| Kotlin
Interfaz| Jetpack Compose
Diseño| Material 3
Base de datos| Room / SQLite
Arquitectura| MVVM
Inyección de dependencias| Hilt
Procesamiento asíncrono| Kotlin Coroutines
Compilación| Gradle 8.9
Automatización| GitHub Actions

---

Estructura del proyecto

ContaMovil/
│
├── app/
│   └── Aplicación Android, configuración y tema
│
├── core/
│   └── database/
│       └── Base de datos, entidades,
│           DAOs, migraciones y respaldos
│
├── feature/
│   └── contabilidad/
│       └── Pantallas, ViewModels,
│           repositorios y lógica contable
│
├── docs/
│   └── Documentación técnica
│
├── gradle/
│   └── Configuración de Gradle
│
└── .github/
    └── workflows/
        └── Automatización y publicación

---

Compilar desde el código fuente

Requisitos

- JDK 17.
- Android SDK 35.
- Android Build Tools 35.0.0.
- Gradle 8.9.

Compilación de prueba

Desde la raíz del proyecto:

Ejecutar las pruebas unitarias:

gradle test

Para generar una APK de depuración:

gradle assembleDebug

La APK se genera en:

app/build/outputs/apk/debug/

También se puede utilizar GitHub Actions para automatizar las pruebas y la compilación.

Publicación

El proyecto dispone de un workflow independiente para generar versiones preliminares o publicaciones de ContaMovil mediante GitHub Actions.

---

Hoja de ruta

Funcionalidades implementadas

- [x] Nomenclador de cuentas cubano.
- [x] Gestión de cuentas y subcuentas.
- [x] Comprobantes con partida doble.
- [x] Edición de comprobantes.
- [x] Libro diario y libro mayor.
- [x] Balance de comprobación.
- [x] Informes de saldos por niveles.
- [x] Exportación a PDF y Excel.
- [x] Respaldo y restauración de datos.
- [x] Consulta y revisión de normativa.
- [x] Migraciones de base de datos.
- [x] Interfaz renovada.

Desarrollo futuro

- [ ] Cifrado de la base de datos.
- [ ] Acceso mediante PIN o autenticación biométrica.
- [ ] Gestión de inventarios y almacenes.
- [ ] Cobros y pagos.
- [ ] Cuentas por cobrar y por pagar.
- [ ] Activos fijos.
- [ ] Contabilidad de costos.
- [ ] Gestión de nóminas.
- [ ] Soporte multimoneda.

---

Consideraciones importantes

- ContaMovil es un proyecto independiente.
- La aplicación funciona sin conexión a Internet.
- La información se almacena localmente en el dispositivo.
- El nomenclador incorpora referencias a la normativa contable cubana, pero estas referencias no sustituyen la consulta de las disposiciones oficiales vigentes.
- La aplicación es una herramienta de apoyo y no sustituye el criterio profesional de un especialista contable.
- Se recomienda mantener copias de seguridad actualizadas.

---

Contribuciones

Las contribuciones, sugerencias y reportes de errores son bienvenidos.

Para colaborar:

1. Realiza un fork del repositorio.
2. Crea una rama para tus modificaciones.
3. Realiza los cambios y sus correspondientes pruebas.
4. Envía un Pull Request con una descripción de las modificaciones.

También puedes utilizar la sección "Issues" (../../issues) para comunicar errores, proponer funcionalidades o compartir sugerencias.

---

Licencia

Este proyecto se distribuye bajo la licencia MIT. Consulta el archivo "LICENSE" (LICENSE) para conocer sus condiciones.

---

ContaMovil — Herramientas digitales para una gestión contable más organizada.
