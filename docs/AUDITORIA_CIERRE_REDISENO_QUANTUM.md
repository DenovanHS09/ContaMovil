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
