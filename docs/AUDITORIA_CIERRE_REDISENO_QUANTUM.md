# Auditoría de cierre del rediseño Quantum — PR #68

Base auditada: `stabilization/0.8.0` en `6b45da98f56dfa8feb530f8c1e2997b090b5e370` (integración de PR #67).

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
| Adaptación responsive | Parcial | Panel de módulos usa cuadrícula adaptativa; formularios/listados aún requieren revisión con anchuras y escalas grandes. |
| Identidad gráfica / launcher | Implementado, verificación visual pendiente | Existen recursos de launcher y un recurso de marca en `branding/`; confirmar coherencia y legibilidad en dispositivo, sin regenerar el símbolo innecesariamente. |
| PDF e informes | Funcionalidad existente | Plantillas Clásica, Institucional y Compacta, papel y orientación ya configurables. No ampliar personalización PDF en este bloque. |
| Rendimiento en dispositivo modesto | Pendiente de prueba física | CI comprueba pruebas unitarias y compilación; la fluidez final debe verificarse en el Redmi A2 Plus. |

## Alcance de esta PR

- Consolidar iconografía duotono y eliminar glifos de sistema en accesos rápidos.
- Mantener la densidad física Android y aplicar densidad compacta mediante espaciado.
- Mejorar semántica de encabezados y anuncios de errores en formularios principales.
- Sincronizar la documentación con la navegación y el sistema visual reales.
- Mantener intactos Room, SQLCipher, claves, CMBK, migraciones y reglas contables.

## Validación pendiente

- CI completo: pruebas unitarias, compilación Debug y verificación del esquema Room.
- APK Release firmado mediante el workflow manual de validación.
- Dispositivo: cuatro destinos, perfiles y paletas, formularios, TalkBack, escalas de texto, contraste, iconografía, modo compacto y operaciones normales.
- No considerar finalizado el rediseño hasta cerrar los puntos pendientes de la matriz y la validación manual.
