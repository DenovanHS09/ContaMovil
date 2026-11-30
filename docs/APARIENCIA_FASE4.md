# Fase 4 — Preferencias de apariencia

## Incluido
- Preferencia de tema: seguir Android, claro u oscuro.
- Preferencia de tamaño de texto: seguir Android, muy pequeño, pequeño, normal, grande y muy grande.
- Preferencias guardadas en SharedPreferences, separadas de Room y de los datos contables.
- Aplicación inmediata de los cambios mientras la aplicación está abierta.
- Primer bloque de Apariencia integrado en Ajustes.

## Decisiones y pendientes
- Esta entrega ofrece Roboto/Sans Serif, Serif y Monoespaciada usando familias disponibles en Android.
- Google Sans Flex, Inter y Source Sans 3 no se declaran como opciones instaladas todavía: sus archivos tipográficos deben incorporarse y probarse como recursos locales antes de ofrecerlas. No se debe mostrar una opción que en realidad use otra fuente.
- La reorganización completa de Ajustes y el actualizador de GitHub pertenecen a la siguiente etapa.

## Compatibilidad
- No se modifica el esquema Room ni se agregan migraciones.
- No se modifican cálculos, comprobantes, asientos ni exportaciones contables.
- Las preferencias se conservan al cerrar y volver a abrir la aplicación.
