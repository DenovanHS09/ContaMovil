# ContaMovil – Fase 3: Panel principal de módulos

## Objetivo

Establecer un punto de entrada modular para ContaMovil. La aplicación abre en el panel principal y desde allí el usuario selecciona el área de trabajo.

## Módulos visibles

- **Contabilidad:** disponible. Reutiliza las pantallas y los ViewModels contables existentes.
- **Inventarios:** en validación funcional. Incluye catálogo de productos y almacenes, existencias, mínimos, movimientos, clientes y listas de precios; la entrega sigue en desarrollo y no se considera cerrada.
- **Nóminas:** planificado; se muestra deshabilitado.
- **Cobros y pagos:** planificado; se muestra deshabilitado.
- **Facturación, Producción, Activos fijos y Gestión empresarial:** planificados; se muestran deshabilitados.

## Navegación

- `ContaMovilRoot` mantiene la selección del módulo en memoria de estado guardable.
- `PanelModulosScreen` presenta los módulos.
- Al seleccionar Contabilidad se abre `ContabilidadScreen`.
- Al seleccionar Inventarios se abre `InventariosScreen`.
- Ambas pantallas permiten regresar al panel.
- El botón Atrás de Android regresa al panel mientras se está dentro de un módulo.

## Compatibilidad y límites

- Inventarios utiliza la base Room cifrada existente y el esquema 10.
- La migración 9 → 10 conserva las tablas contables previas.
- La apariencia y los componentes continúan usando el sistema visual compartido actual; la renovación integral de identidad visual queda reservada para después de completar Inventarios.
- Nóminas, Cobros y pagos y los demás módulos siguen sin habilitarse.

## Verificación

La entrega requiere pruebas unitarias, instrumentadas, compilación Debug/Release y validación funcional de la APK en el teléfono. La habilitación visual del acceso a Inventarios durante esta PR permite probarlo; no sustituye la aceptación final.
