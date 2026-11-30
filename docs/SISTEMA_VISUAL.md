# Sistema visual de ContaMovil

Este documento define la base visual que deben reutilizar las pantallas y las nuevas funciones de ContaMovil.

## Dirección de diseño

- Estilo: profesional moderno, sobrio y orientado al trabajo contable.
- Apariencia: tema claro y oscuro, siguiendo inicialmente la preferencia del sistema Android.
- Navegación principal: barra inferior de cinco secciones.
- Densidad: equilibrada, priorizando legibilidad de cifras, formularios y tablas.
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

La navegación principal conserva cinco destinos: Inicio, Cuentas, Comprobantes, Informes y Ajustes. La barra inferior usa colores derivados del tema, tanto en claro como en oscuro. Las vistas secundarias, como Normativa, se abren desde Ajustes y conservan su navegación de retorno.

## Reglas para futuras novedades

1. No añadir paletas locales por pantalla.
2. No alterar cálculos, reglas contables, ViewModels, repositorios ni persistencia al realizar cambios puramente visuales.
3. Mantener contraste suficiente en ambos temas.
4. Mantener densidad equilibrada y cifras fáciles de leer.
5. Reutilizar componentes comunes para tarjetas, encabezados, estados, formularios y acciones.
6. Comprobar la interfaz en tema claro y oscuro antes de integrar una novedad.
