# Sistema de iconografía de ContaMovil

## Objetivo
Mantener una iconografía reconocible, centrada y legible en todos los tamaños de pantalla y en los temas disponibles.

## Implementación
- Los iconos se dibujan como vectores Compose sobre una cuadrícula lógica de 24 × 24.
- Los trazos utilizan extremos y uniones redondeados para mantener una apariencia uniforme.\n- El tratamiento duotono combina el color principal del estado con el color secundario del tema.
- Ambos tonos se reciben de `MaterialTheme.colorScheme`; no se fijan colores independientes para cada icono.
- Los contenedores de iconos principales utilizan dimensiones explícitas y alineación central.
- Las acciones importantes incorporan descripciones accesibles.
- No se incorpora una biblioteca externa de iconos ni se depende de glifos Unicode del dispositivo.

## Catálogo
- Contabilidad: calculadora/libro de operaciones.
- Inventarios: cajas y existencias.
- Nóminas: personas.
- Cobros y pagos: flechas de transferencia.
- Facturación: documento comercial.
- Producción: fábrica.
- Activos fijos: edificio y bienes.
- Gestión empresarial: gráfico.
- Configuración: engranaje.
- Empresa: edificio.
- Apariencia: paleta.
- Actualizaciones: recarga.
- Respaldos: caja protegida.
- Información: símbolo informativo.
- Calendario y navegación: calendario, volver y chevrón.

## Criterios de validación en dispositivo
- Revisar centrado óptico y geométrico en pantallas pequeñas.
- Comprobar contraste en temas Sistema, Claro y Oscuro y en las cuatro paletas.
- Confirmar que las descripciones accesibles se anuncian correctamente.
- Verificar que los botones mantienen áreas táctiles cómodas.
- Comprobar que ningún icono aparece como un carácter vacío o distinto según la fuente del dispositivo.
