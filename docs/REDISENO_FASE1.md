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

## Alcance de esta fase

Esta entrega establece la infraestructura visual. No constituye todavía el rediseño completo de cada pantalla: Comprobantes, Informes, Ajustes, Normativa y el detalle de Plan de cuentas se modernizarán en las siguientes etapas utilizando estos tokens y componentes.

## Archivos funcionales protegidos

No se modificaron entidades Room, DAOs, migraciones, repositorios, ViewModels, cálculos contables, exportadores ni pruebas unitarias.

## Validación

El ZIP recibido no incluye `gradlew` ni el Gradle Wrapper, y este entorno no dispone de una instalación Gradle configurada para el proyecto. Por tanto, no se declara una compilación local exitosa. La compilación debe verificarse con el workflow de GitHub Actions al integrar esta fase.
