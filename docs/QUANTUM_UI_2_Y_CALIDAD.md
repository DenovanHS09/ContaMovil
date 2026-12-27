# Quantum UI 2.0 y calidad de interfaz

## Objetivo

Unificar la experiencia visual de ContaMovil sin sustituir Quantum, RikkaUI, Tabler ni Material 3. La prioridad es aumentar la información útil visible en teléfonos compactos, conservar legibilidad y evitar superficies decorativas que consuman espacio.

## Decisiones visuales

- Las tarjetas son superficies de agrupación, no el contenedor predeterminado de cada dato.
- Preferir filas y listas compactas para movimientos, productos, cuentas y registros repetitivos.
- Usar tarjetas solo para resúmenes, acciones agrupadas y contenido que realmente necesite separación.
- Superficies planas, sin elevación decorativa, borde fino y esquinas moderadas (14 dp como base).
- Padding compacto de 12 dp en tarjetas informativas; los objetivos táctiles no deben reducirse por debajo de las recomendaciones Android.
- Cyan Quantum y violeta se reservan para selección, acciones y jerarquía; no colorear todas las superficies.
- Mantener contraste, escalado de fuente, temas claro/oscuro y paletas configurables.
- Mantener Tabler Outline como lenguaje de iconografía y RikkaUI como base de componentes Compose.

## Referencias de diseño

- IBM Carbon: densidad de información, tablas, formularios y jerarquía empresarial.
- Radix UI: patrones de interacción accesibles (foco, teclado, popovers, menús y diálogos). Radix UI es React/web; no se incorpora directamente a Android.
- Material 3 / Material 3 Adaptive: integración nativa Compose, accesibilidad y adaptación de navegación.
- Fluent 2: consistencia de superficies y controles.
- Vico: candidato para gráficos Compose de informes, sujeto a integración funcional y validación de rendimiento.
- Reordenación de accesos: se resuelve con gestos nativos de Compose, sin incorporar una dependencia externa para una interacción sencilla.

## Librerías: política de incorporación

No añadir dependencias sin un caso de uso integrado, versión compatible con Kotlin/Compose/AGP, licencia comprobada y prueba en Android 13/ARM32.

| Herramienta | Uso previsto | Condición |
|---|---|---|
| Material 3 Adaptive | navegación y layouts adaptables | introducir donde existan vistas lista-detalle o pantallas amplias |
| Roborazzi | pruebas de regresión visual | configurar primero tareas de captura y baseline en CI |
| Vico | gráficos de informes | integrar en una pantalla real y medir tamaño/rendimiento |
| Arrastre nativo Compose | Reordenar accesos rápidos desde el editor, con asa Tabler y alternativa por flechas. | Persistencia al guardar; validar gestos y orden en dispositivo. |
| Macrobenchmark + Baseline Profiles | medir y optimizar arranque/desplazamiento | ejecutar en dispositivo compatible y comparar métricas |
| Paging | listados extensos | solo si Room y las pantallas muestran necesidad real |
| WorkManager | tareas diferidas recuperables | solo para procesos que deban sobrevivir a la salida de la app |
| DataStore | preferencias no contables | no migrar preferencias existentes sin plan de compatibilidad |
| Coil 3 | carga de imágenes y caché | solo si la app incorpora carga de imágenes remotas o archivos grandes |

## Criterios de aceptación visual

1. Inicio y paneles muestran más contenido útil sin tarjetas gigantes.
2. Listas repetitivas usan filas densas y separadores discretos.
3. Tarjetas, botones, campos, diálogos, selectores, pestañas y tablas comparten tokens.
4. No hay textos cortados a escala de fuente normal ni a escala de accesibilidad.
5. Contraste comprobado en tema claro, oscuro y alto contraste.
6. Targets táctiles conservan tamaño accesible aunque el espaciado visual sea compacto.
7. Capturas de Roborazzi cubren al menos Inicio, Contabilidad, Inventarios, Normativa, formularios y diálogos.
8. La prueba física se realiza en Redmi A2 Plus (Android 13, ARM32, 3 GB RAM).

## Estado de esta entrega

- Se compactaron los componentes compartidos de tarjeta: radio base 14 dp, superficie plana y borde más perceptible.
- Se redujo el padding del estado vacío.
- Inventarios usa pestañas superiores desplazables, de modo que «Movimientos» y «Configuración» no se compriman ni queden truncadas en pantallas estrechas.
- Inicio permite reordenar los accesos rápidos mediante asa Tabler con pulsación prolongada y arrastre; las flechas se mantienen como alternativa y el orden se persiste al guardar.
- Normativa distingue la carga inicial de una lista realmente vacía para disposiciones, cambios y revisiones; los mensajes de vacío ya no aparecen antes de recibir los datos de Room.
- El contador de normativa aclara que los estados «vigentes» son los registrados en la base local, no una certificación automática de vigencia jurídica.
- Los diálogos compartidos usan radio moderado.
- La integración de nuevas bibliotecas queda condicionada a una implementación funcional verificable; no se añaden dependencias decorativas o sin uso.
- Esta documentación no declara completa la migración visual: botones, campos, selectores, tablas, navegación y tarjetas personalizadas requieren auditoría por familias.

## Dirección visual definitiva: Quantum + Material You

La referencia visual aprobada para la evolución de ContaMovil es Material You, implementado mediante Material Design 3 para Jetpack Compose. Quantum conserva la identidad de marca y define la paleta; Material 3 aporta el sistema de componentes, estados, superficies, formas, tipografía, navegación y accesibilidad.

### Reglas de aplicación

- Usar componentes Material 3 como base nativa cuando resuelvan el caso de uso; conservar RikkaUI donde aporte comportamiento o componentes útiles y compatibles.
- Mantener Tabler como familia de iconos, con superficies circulares tonales para opciones y accesos cuando ayuden a reconocer la función.
- Agrupar ajustes y opciones relacionadas en contenedores compartidos, con filas compactas, descripciones breves, separadores y affordance de navegación.
- Aplicar superficies tonales y jerarquía de elevación de Material 3 con moderación; no crear una tarjeta independiente para cada dato.
- Usar cyan Quantum (#24C6D9) y violeta (#7867F5) como acentos de marca, selección y jerarquía, sin sustituirlos por el esquema azul/violeta de la referencia.
- Mantener variantes claras y oscuras coherentes, contraste suficiente, escalado tipográfico, estados de foco/selección/deshabilitado y objetivos táctiles accesibles.
- Conservar la navegación inferior y superior propias de ContaMovil; adaptar sus indicadores y superficies al lenguaje Material You sin alterar rutas ni comportamiento.
- Priorizar densidad empresarial: filas y tablas para registros; tarjetas tonales solo para resúmenes, agrupaciones, estados o acciones que realmente lo requieran.

### Alcance y validación

Esta dirección se aplica progresivamente a Inicio, módulos, ajustes, catálogos, formularios, listados, informes, diálogos y navegación. Cada familia de componentes debe auditarse y probarse antes de considerarse migrada. No se incorporan dependencias adicionales solo por imitar la referencia: Material 3 ya está presente en la base Compose y se aprovechará primero. RikkaUI no se elimina en bloque; se evalúa componente por componente para evitar regresiones y duplicación.
