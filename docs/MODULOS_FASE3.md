# ContaMovil – Fase 3: Panel principal de módulos

## Objetivo

Establecer un punto de entrada modular para ContaMovil. La aplicación abre en el panel principal y desde allí el usuario selecciona el área de trabajo.

## Módulos visibles

- **Contabilidad:** disponible. Reutiliza las pantallas y los ViewModels contables existentes.
- **Inventarios:** en desarrollo. La fundación de datos del esquema 10 está en preparación; la interfaz y operaciones se habilitarán tras su validación.
- **Nóminas:** planificado; se muestra deshabilitado.
- **Cobros y pagos:** planificado; se muestra deshabilitado.

## Navegación

- `ContaMovilRoot` mantiene la selección del módulo en memoria de estado guardable.
- `PanelModulosScreen` presenta los módulos.
- Al seleccionar Contabilidad se abre `ContabilidadScreen`.
- La barra superior de Contabilidad ofrece retorno al panel.
- El botón Atrás de Android también regresa al panel mientras se está dentro de Contabilidad.

## Compatibilidad y límites

- No se modifica la base de datos ni se agrega una migración.
- No se modifican cálculos, comprobantes, asientos, saldos ni reglas contables.
- Se reutiliza la navegación interna existente de Contabilidad.
- La configuración de apariencia, las preferencias tipográficas, el actualizador y los módulos funcionales futuros pertenecen a fases posteriores.
- El tema continúa siguiendo la preferencia del sistema Android, como en la versión de partida.

## Verificación

La entrega debe pasar `gradle test` y `gradle assembleDebug` en GitHub Actions. Esta copia de trabajo no contiene Gradle Wrapper ni una instalación local de Gradle, por lo que no se declara una compilación local exitosa.
