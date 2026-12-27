# Auditoría de cierre del rediseño Quantum — seguimiento PR #68 y PR #69

Base auditada: `stabilization/0.8.0` tras la integración de PR #68 (`3b3eb0652fa044450f2bac5d73d7e0781132e0f3`). La PR #69 incorpora la identidad vectorial Quantum y conecta el icono adaptativo Android.

Este documento separa implementación comprobable en código de validación visual/manual. La compilación no acredita por sí sola contraste real, lectura con TalkBack ni comportamiento físico de los objetivos táctiles.

## Matriz inicial

| Área | Estado en la base | Evidencia / observación |
|---|---|---|
| Tema Quantum y paletas heredadas | Implementado | `ContaMovilTheme.kt` mantiene paletas Quantum, Turquesa, Azul, Violeta y Verde; tema claro/oscuro/sistema. |
| Manrope y familias tipográficas | Implementado | Preferencias persistentes y tipografías incluidas en el tema. Falta comprobación manual de desbordamientos con escalas extremas. |
| Perfiles Profesional, Alto contraste y Personalizado | Implementado | `AparienciaPreferencias.kt` y pruebas unitarias de presets. Contraste por combinación requiere verificación automatizada y en dispositivo. |
| Densidad cómoda/compacta | Parcial | La base escalaba toda la densidad Compose al 94 %, lo que podía reducir físicamente controles táctiles. Esta PR sustituye esa escala global por un factor de espaciado y lo aplica a componentes/vistas adaptados. La adopción debe ampliarse y comprobarse en dispositivo. |
| Navegación inferior persistente | Implementado | Cuatro destinos: Inicio, Contabilidad, Inventarios y Más; oculta en pantallas internas y conserva estado con `SaveableStateHolder`. |
| Documentación de navegación | Pendiente de sincronización | La guía visual anterior describía cinco destinos; esta PR la actualiza a cuatro. |
| Iconografía propia | Implementado parcialmente | Catálogo vectorial Compose 24×24 existente; la base era monocromática. Esta PR incorpora el tratamiento duotono desde los colores semánticos del tema y reemplaza el glifo de accesos rápidos por iconos vectoriales. |
| Componentes visuales compartidos | Parcial | Encabezados, tarjetas y etiquetas compartidas ya existen. Se refuerza su semántica y su adaptación al espaciado; la adopción en todas las pantallas seguirá siendo gradual. |
| Formularios y etiquetas | Parcial | Los campos principales ya usan etiquetas persistentes Material 3. Esta PR asocia el error de nombre obligatorio al campo y anuncia errores de formulario; quedan por revisar formularios secundarios y validaciones específicas. |
| Diálogos y confirmaciones | Parcial | Se usan componentes Material 3 y confirmaciones existentes. Falta uniformar los patrones de severidad y revisar cada flujo destructivo. |
| Semántica accesible | Parcial | PR #67 añadió encabezados y estados en Inicio, módulos, comprobantes, cuentas, normativa e inventarios. Esta PR amplía encabezados y regiones de error en perfiles e informes. |
| Contraste WCAG | Pendiente de auditoría completa | El perfil Alto contraste modifica colores principales y superficies de texto, pero no hay aún una prueba automatizada que recorra todas las parejas de texto/superficie y estados. |
| Privacidad visual | Parcial | Hay protección de datos y diagnóstico local seguro; falta recorrer pantallas sensibles para comprobar ocultación y exposición en capturas/vistas previas. |
| Movimiento reducido | Pendiente | No se ha verificado todavía una política global que respete la preferencia del sistema para reducir animaciones; requiere revisión específica y prueba en dispositivo. |
| Adaptación responsive | Parcial | Inicio utiliza tarjetas KPI en dos columnas y accesos flexibles; formularios/listados aún requieren revisión con anchuras y escalas grandes. |
| Identidad gráfica / launcher | Vectorial implementado en PR #69; verificación física pendiente | Se incorporan `branding/contamovil-symbol.svg`, `branding/contamovil-logo.svg`, el símbolo Compose Quantum y el foreground VectorDrawable del launcher. El icono adaptativo usa Cyan `#24C6D9` + Violet `#7867F5`, con módulos dentro de la zona segura. |
| PDF e informes | Funcionalidad existente | Plantillas Clásica, Institucional y Compacta, papel y orientación ya configurables. No ampliar personalización PDF en este bloque. |
| Rendimiento en dispositivo modesto | Pendiente de prueba física | CI comprueba pruebas unitarias y compilación; la fluidez final debe verificarse en el Redmi A2 Plus. |

## Trabajo incorporado

### PR #68 — consolidación de interfaz y accesibilidad

- Consolidar iconografía duotono y eliminar glifos de sistema en accesos rápidos.
- Mantener la densidad física Android y aplicar densidad compacta mediante espaciado.
- Mejorar semántica de encabezados y anuncios de errores en formularios principales.
- Sincronizar la documentación con la navegación y el sistema visual reales.

### PR #69 — identidad Quantum, launcher y pantalla Inicio

- Incorporar símbolo maestro y logotipo horizontal en SVG, con Cyan `#24C6D9` y Violet `#7867F5`.
- Sustituir el foreground del icono de instalación por un VectorDrawable nativo.
- Mantener el icono adaptativo separado en fondo y primer plano para respetar las máscaras de Android.
- Centrar el símbolo en la zona segura del launcher y evitar que un PNG `drawable-nodpi` antiguo prevalezca sobre el vector.
- Ajustar el script auxiliar para verificar recursos vectoriales sin regenerar un foreground PNG obsoleto.
- Documentar reglas de uso, proporciones y alcance de la identidad.
- Rediseñar el Inicio siguiendo la referencia visual aprobada: encabezado de marca, resumen general, tarjetas KPI, accesos rápidos y actividad reciente.
- Alimentar los indicadores con datos locales reales: comprobantes, productos, almacenes y existencias bajo mínimo; no mostrar cifras ficticias ni tendencias no calculadas.
- Adaptar las superficies y colores al tema claro/oscuro y reutilizar la escala de espaciado y los componentes/iconos existentes.

Se mantienen intactos Room, SQLCipher, claves, CMBK, migraciones y reglas contables.

## Validación pendiente

- CI completo: pruebas unitarias, compilación Debug y verificación del esquema Room.
- APK Release firmado mediante el workflow manual de validación.
- Dispositivo: cuatro destinos, perfiles y paletas, formularios, TalkBack, escalas de texto, contraste, iconografía, modo compacto, revisión de máscara del launcher (circular, cuadrada y squircle) y operaciones normales.
- No considerar finalizado el rediseño hasta cerrar los puntos pendientes de la matriz y la validación manual.


## Actualización tras la prueba física de PR #69 — 9 de diciembre de 2026

El usuario instaló y probó la APK generada desde la rama de la PR #69 y confirmó que la nueva iconografía Quantum se visualiza correctamente en el dispositivo. Esto cierra la comprobación física de iconos para esa compilación, sin extender el resultado a pantallas que no se han revisado visualmente.

La prueba también detectó que el rediseño de interfaz todavía no cubre toda la aplicación. Por tanto, el estado de cierre de la etapa permanece **incompleto**.

### Cobertura de interfaz que debe migrarse

| Área / pantalla | Situación observada en el código de la rama | Trabajo pendiente |
|---|---|---|
| Inicio / panel principal | Rediseñado en `PanelModulosScreen.kt`; la APK confirma la iconografía | Validar el diseño completo en claro/oscuro y escalas de texto. |
| Navegación principal | Cuatro destinos y persistencia de estado ya implementados | Revisar coherencia visual y comportamiento en todas las secciones. |
| Contabilidad | Existen componentes Quantum compartidos; varias vistas mantienen estructuras Material 3 anteriores | Migrar de forma coherente listados, formularios, cabeceras, acciones y estados. |
| Inventarios | Pantalla funcional con estructura visual propia y componentes Material 3 | Aplicar el sistema Quantum a productos, almacenes, existencias, movimientos, precios y formularios sin alterar operaciones. |
| Informes | Pantalla funcional con pestañas, filtros, fechas, resultados y exportación | Unificar cabecera, filtros, tarjetas, tablas/listados, vacíos, errores y acciones de exportación. |
| Ajustes | Secciones funcionales para empresa, apariencia, actualizaciones, respaldos y acerca de | Unificar categorías, navegación interna, formularios, diálogos y estados de procesos. |
| Perfil empresarial e inicial | Formularios funcionales con componentes Material 3 | Migrar jerarquía visual, campos, selección de opciones, carga de logotipo y validación. |
| Diálogos y flujos internos | Conviven patrones de distintas etapas del proyecto | Normalizar confirmaciones, errores, progreso, selectores y acciones destructivas. |

### Criterio para la siguiente implementación

La migración debe realizarse por bloques funcionales completos y conservar el comportamiento actual. No se deben reemplazar componentes de forma mecánica ni alterar ViewModels, repositorios, reglas contables, Room, SQLCipher o respaldos por motivos puramente visuales.

Cada bloque debe incluir revisión de estados vacíos, carga, error y éxito; accesibilidad y escalas de texto; tema claro/oscuro y paletas configurables; y pruebas de regresión pertinentes. La etapa solo se considerará cerrada cuando todas las áreas de la aplicación hayan sido revisadas, no únicamente Inicio y los iconos.


### Implementación posterior a la prueba física — Inventarios e Informes

En la rama de la PR #69 se ha ampliado la migración visual:

- **Inventarios:** cabecera con símbolo Tabler, jerarquía tipográfica Quantum, pestañas con selección reforzada, tarjeta principal con acción de alto contraste e indicadores con superficies, bordes y acentos semánticos. Se conservan las siete vistas y todos sus flujos existentes.
- **Informes:** cabecera con iconografía Quantum y descripción contextual; filtros de vista, período y acciones de consulta/exportación agrupados en una superficie coherente con el tema y los colores semánticos.
- **Lógica protegida:** no se modificaron ViewModels, DAOs, cálculos de valoración, reglas contables, exportadores ni persistencia.

Estado de esta ampliación: código actualizado en la PR; **compilación/CI y prueba física de estas dos áreas pendientes**. La migración global continúa abierta; los formularios, diálogos, Ajustes y perfiles todavía necesitan revisión y adaptación.


### Auditoría de unicidad semántica de iconos — 9 de diciembre de 2026

Se corrigieron colisiones entre conceptos funcionales distintos en el catálogo semántico de Tabler:

- Contabilidad: calculadora (calculator).
- Comprobantes/facturas: documento de factura (file-invoice).
- Empresa: edificio (building).
- Almacenes: edificio de almacén (building-warehouse).
- Fábrica: edificio industrial (building-factory).
- Activos: maletín (briefcase).
- Documentos: archivo de texto (file-text).
- Analítica: gráfico de barras (chart-bar).

Inventarios conserva el paquete (package), y los iconos de acciones comunes (volver, guardar, eliminar, descargar, etc.) pueden repetirse cuando la acción es la misma. La regla no es prohibir toda repetición visual, sino impedir que conceptos distintos compartan accidentalmente el mismo token.

Se amplió el test ContaMovilIconosTest para comprobar los nombres esperados y exigir unicidad entre los conceptos principales. La prueba automatizada todavía debe ejecutarse en CI para confirmar el resultado en esta rama.

### Consolidación visual de Ajustes y perfiles — 9 de diciembre de 2026

Se amplía la implementación en la misma PR:

- **Ajustes generales:** icono contextual por categoría, tarjetas con geometría y elevación coherentes, iconografía Quantum y jerarquía tipográfica reforzada.
- **Ajustes de Contabilidad:** accesos a configuración contable e informes con iconos semánticos, superficie y navegación coherentes.
- **Perfil empresarial:** tarjetas y jerarquía de secciones refinadas para identidad, datos generales, logotipo y clasificación.
- **Configuración inicial:** tarjetas de titularidad, categoría y asignación inicial armonizadas con las formas globales Quantum.
- **Integridad funcional:** se mantienen callbacks, ViewModels, validaciones, persistencia y operaciones existentes. No se modifica lógica contable ni el formato CMBK.

La implementación visual pendiente de esta etapa se considera cubierta en código dentro de esta PR. La aceptación técnica queda condicionada a los nuevos checks del head actualizado; la aceptación visual final requiere validar en dispositivo los flujos de Ajustes, perfiles, formularios, diálogos, escalas de texto, TalkBack y máscaras del launcher. No se declara validación física de pantallas que no se hayan probado.


### Consolidación de estados vacíos Quantum — 9 de diciembre de 2026

Se incorpora el componente compartido `ContaMovilEmptyState`, con superficie delineada, iconografía semántica, jerarquía tipográfica y encabezado accesible. Se aplica a:

- Comprobantes y plan de cuentas, incluidos resultados de búsqueda sin coincidencias.
- Normativa: disposiciones, versiones consultadas y revisiones.
- Informes: libro diario, libro mayor, balance y consultas de saldos sin datos.
- Inventarios: productos, almacenes, existencias, clientes, listas de precios e historial de movimientos.

El cambio es exclusivamente de presentación. No modifica consultas, estados de ViewModel, reglas contables, persistencia ni operaciones de inventario.

**Pendiente de validación:** CI de este nuevo head y revisión visual de los estados vacíos en claro/oscuro, densidad compacta y escalas de texto. La auditoría global continúa abierta: quedan la normalización de formularios y diálogos secundarios, accesibilidad/contraste de todas las combinaciones, movimiento reducido, privacidad visual y pruebas responsive y de rendimiento en dispositivo.


### Normalización de diálogos y formularios estrechos — 9 de diciembre de 2026

Se incorpora `ContaMovilDialog` como fachada común de Material 3 para aplicar geometría Quantum, superficie y colores semánticos uniformes sin cambiar los contratos de confirmación, cancelación, descarte ni las propiedades de cada diálogo. Se migra su uso en ajustes, nomencladores, comprobantes, plan de cuentas, inventarios, actualización y bienvenida.

Se adapta la consulta de normativa y el editor de partidas de comprobantes: en anchuras de teléfono los campos se apilan para conservar espacio de lectura; en anchuras amplias mantienen disposición horizontal. Los valores, callbacks, reglas de débito/crédito y validaciones permanecen intactos. También se armoniza la barra de Ajustes de Contabilidad con la identidad Quantum.

**Pendiente de validación:** compilación y pruebas del nuevo head; revisión visual de diálogos y formularios con escalas de texto grandes, TalkBack y temas claro/oscuro. La política global de movimiento reducido, contraste automatizado completo, privacidad visual y rendimiento físico siguen abiertos.


### Verificación automatizada de contraste de paletas — 9 de diciembre de 2026

Se centralizan los acentos de las cinco paletas y los esquemas de alto contraste para que la aplicación y las pruebas consuman exactamente los mismos valores. Se añade una prueba WCAG que comprueba las parejas de texto/superficie de los temas claro y oscuro, los acentos de cada paleta y los esquemas de alto contraste. El umbral de texto normal es 4.5:1.

Esta prueba automatizada cubre los colores semánticos definidos por el tema; no sustituye la revisión visual de estados deshabilitados, transparencias, gráficos ni combinaciones introducidas por componentes externos.


### Corrección de estados vacíos y navegación de Contabilidad — 11 de diciembre de 2026

La revisión de capturas del dispositivo identificó un defecto en el componente compartido `ContaMovilEmptyState`: el icono se renderizaba sin una dimensión máxima explícita. Al medirlo dentro de `BoxWithConstraints`, podía ocupar todo el ancho disponible y convertirse en una ilustración desproporcionada, desplazando o tapando la información de estado.

- Se fija el icono de estado vacío a 44 dp, con 10 dp de separación interior; la medida queda acotada antes de calcular el tamaño vectorial.
- La corrección es compartida y alcanza las vistas que reutilizan el componente, incluidas Cuentas y Comprobantes.
- Se refuerza la navegación superior de Contabilidad con iconos semánticos, destinos identificables y separador de superficie, manteniendo los cinco destinos y sus callbacks.
- No se alteran datos, lógica contable, consultas, ViewModels ni persistencia.

**Validación pendiente:** los checks deben ejecutarse sobre el nuevo commit y el usuario debe confirmar visualmente en el dispositivo que los estados vacíos ya no invaden el contenido. La migración global de menús continúa sujeta a revisión de cada pantalla y a las capturas adicionales que se aporten; esta corrección no se presenta como cierre total de la auditoría.
