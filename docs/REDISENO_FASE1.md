# Rediseño visual — Fase 1

## Preferencias acordadas

- Estilo profesional moderno.
- Temas claro y oscuro, siguiendo la configuración del sistema Android.
- Navegación inferior de cinco secciones.
- Densidad equilibrada.

## Cambios incluidos

- Incorporación de `ContaMovilTheme` con paletas claras y oscuras centralizadas.
- Definición central de formas y tipografía Material 3.
- Creación de componentes visuales reutilizables para encabezados, tarjetas y etiquetas de estado.
- Aplicación del tema centralizado desde `MainActivity`.
- Actualización visual de la barra inferior para utilizar los colores semánticos del tema.
- Adaptación de Inicio para que sus colores respondan al tema claro u oscuro.
- Documentación de las reglas del sistema visual para futuras funciones.

## Evolución de experiencia de usuario — PR #60

La siguiente fase amplía la infraestructura visual con:

- Bienvenida de primera ejecución y acceso posterior desde Acerca de.
- Autoría, descripción del proyecto, agradecimiento y versión instalada en Acerca de.
- Identificación de licencias MIT, Apache 2.0, BSD-3-Clause y SIL OFL 1.1.
- Panel de módulos reorganizado y ocultación del módulo inactivo Compras.
- Perfil empresarial con jerarquía visual renovada.
- Preferencias PDF persistentes: plantillas Clásica, Institucional y Compacta, además de opciones para mostrar logotipo y dirección.
- Integración de nombre, dirección y logotipo del perfil en los encabezados PDF, incluidos los informes multipágina.

## Archivos funcionales protegidos

Los cambios de esta fase no modifican entidades Room, DAOs, migraciones, reglas contables ni el formato CMBK. El perfil empresarial se consulta mediante su repositorio existente. La exportación Excel conserva su estructura; la personalización de identidad se aplica al generador PDF.

## Validación

La validación de compilación y pruebas automáticas corresponde a GitHub Actions. La comprobación visual final requiere instalar el APK y probar bienvenida, perfil, informes multipágina y plantillas en temas claro y oscuro, con y sin logotipo empresarial.
