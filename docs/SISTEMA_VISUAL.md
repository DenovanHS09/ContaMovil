# Sistema visual de ContaMovil

Este documento define la base visual que deben reutilizar las pantallas y las nuevas funciones de ContaMovil.

## Dirección de diseño

- Estilo: profesional moderno, sobrio y orientado al trabajo contable.
- Apariencia: tema claro y oscuro, siguiendo inicialmente la preferencia del sistema Android.
- Navegación principal: barra inferior persistente de cuatro secciones: Inicio, Contabilidad, Inventarios y Más.
- Densidad: cómoda o compacta. La opción compacta reduce espaciados de componentes adaptados sin escalar la densidad física ni reducir objetivos táctiles.
- Plataforma: Android, con especial atención a teléfonos de pantalla y recursos modestos.

## Implementación

El tema se encuentra en:

`feature/contabilidad/src/main/java/com/contamovil/feature/contabilidad/ui/theme/ContaMovilTheme.kt`

La Activity debe envolver la aplicación con `ContaMovilTheme`. No deben definirse paletas paralelas en cada pantalla.

### Colores semánticos

Usar `MaterialTheme.colorScheme` en lugar de valores `Color(...)` locales:

- `primary` / `onPrimary`: acción principal e identidad turquesa.
- `primaryContainer` / `onPrimaryContainer`: selección y resaltados suaves.
- `secondary` / `onSecondary`: identidad azul secundaria.
- `tertiary`: avisos informativos que no sean errores.
- `background` / `onBackground`: fondo general y texto principal.
- `surface` / `onSurface`: tarjetas, diálogos y superficies.
- `surfaceVariant` / `onSurfaceVariant`: superficies y textos secundarios.
- `error` / `onError`: errores y validaciones fallidas.

No codificar colores de texto o fondos para forzar el tema claro: usar siempre los pares semánticos correspondientes.

## Formas y tipografía

Las formas compartidas están centralizadas en `ContaMovilTheme`:

- Extra small: 8 dp.
- Small: 12 dp.
- Medium: 16 dp.
- Large: 22 dp.
- Extra large: 28 dp.

Usar los estilos de `MaterialTheme.typography` y evitar tamaños tipográficos arbitrarios cuando exista un estilo semántico equivalente.

## Componentes compartidos

`ContaMovilComponents.kt` contiene componentes base reutilizables:

- `ContaMovilScreenHeader`: título y subtítulo de pantalla.
- `ContaMovilSectionHeader`: encabezado de subsección.
- `ContaMovilInfoCard`: tarjeta de información.
- `ContaMovilStatusLabel`: etiqueta compacta de estado.

Las nuevas pantallas deben priorizar estos componentes o ampliar esta biblioteca antes de crear variantes locales.

## Navegación

La navegación principal conserva cuatro destinos: Inicio, Contabilidad, Inventarios y Más. La barra inferior usa colores derivados del tema, tanto en claro como en oscuro; se oculta en flujos internos y cada sección conserva razonablemente su estado al cambiar de destino. Las vistas secundarias se abren desde el módulo correspondiente y conservan su navegación de retorno.

## Reglas para futuras novedades

1. No añadir paletas locales por pantalla.
2. No alterar cálculos ni reglas contables al realizar cambios puramente visuales.
3. Mantener contraste suficiente en ambos temas, incluidos menús, diálogos, tarjetas, estados deshabilitados, campos y barras del sistema.
4. Mantener densidad equilibrada y cifras fáciles de leer en teléfonos pequeños.
5. Reutilizar componentes comunes para tarjetas, encabezados, estados, formularios y acciones.
6. Comprobar la interfaz en tema claro y oscuro antes de integrar una novedad.
7. Los menús deben derivar fondos y textos de `MaterialTheme.colorScheme`; no usar negro o blanco fijo como color de interfaz.
8. La bienvenida inicial debe mostrarse una sola vez y permitir volver a consultarse desde Acerca de.
9. La identidad del perfil empresarial se reutiliza en documentos; no duplicar campos de nombre o logotipo.

## Presentación de informes PDF

Las preferencias se almacenan separadas de la base de datos contable y permiten elegir las plantillas Clásica, Institucional y Compacta. La visibilidad del logotipo y la dirección se configura en Ajustes → Informes y documentos. El nombre y el logotipo se obtienen del perfil empresarial; el encabezado se repite en informes multipágina. La exportación Excel conserva su modelo neutral de datos.

## Comprobación visual requerida

- Tema claro y oscuro.
- Panel de módulos y categorías de Ajustes.
- Acerca de y Licencias de Código Abierto.
- Perfil empresarial con y sin logotipo.
- Diálogos de confirmación y formularios.
- PDF con las tres plantillas, con y sin dirección/logotipo y con varias páginas.
