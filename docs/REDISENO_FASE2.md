# Rediseño de experiencia: temas, configuración y documentos

## Objetivo

Corregir problemas detectados durante la validación física de la PR #60 y consolidar la distribución de ajustes de ContaMovil sin modificar datos contables ni el esquema Room.

## Cambios de esta etapa

- La bienvenida conduce al asistente de configuración empresarial; si ya existe un perfil, se muestra directamente el panel principal.
- El asistente empresarial y las pantallas principales utilizan superficies y colores semánticos del tema activo.
- Las tarjetas de módulos próximos mantienen texto legible en modo claro y oscuro y no heredan la atenuación automática de un componente deshabilitado.
- La opción Empresa del menú general abre directamente la edición del perfil.
- Se permite quitar expresamente el logotipo empresarial, conservando el comportamiento anterior cuando no se solicita su eliminación.
- La configuración general queda en el panel principal. El menú Ajustes de Contabilidad contiene las preferencias del plan/nomenclador y los informes PDF.
- La pantalla de Apariencia presenta opciones de tema más claras y separa controles de tema y legibilidad.
- Acerca de incorpora una presentación renovada del propósito del proyecto, versión, autoría, agradecimiento y accesos a la guía y las licencias.
- La pantalla de licencias evita el desplazamiento vertical anidado que podía provocar restricciones de medición en Compose.
- Los informes PDF permiten seleccionar papel A4 o Carta y orientación vertical u horizontal. La configuración se conserva de forma independiente de la base de datos contable.

## Compatibilidad y límites

- No se modifica el esquema Room ni se requiere migración.
- Los valores predeterminados conservan A4 horizontal, plantilla Clásica y las opciones actuales de logotipo/dirección.
- Excel no cambia su estructura ni sus datos.
- El formato de papel y orientación se aplica al PDF; las columnas se redistribuyen proporcionalmente al ancho disponible y el texto se ajusta dentro de las celdas.
- La causa exacta del cierre de Licencias debe confirmarse con la validación en dispositivo y, si persiste, con Logcat. La corrección elimina el desplazamiento vertical anidado identificado en esa ruta.

## Validación pendiente

- Compilación y pruebas automáticas de GitHub Actions.
- Primera ejecución: bienvenida → formulario de empresa → panel de módulos.
- Reapertura con perfil existente y acceso directo al panel.
- Módulos y asistente empresarial en tema Sistema, Claro y Oscuro.
- Apariencia: selección de tema, tamaño de texto y familia tipográfica; persistencia tras reiniciar.
- Empresa: acceso directo, edición, guardado y retirada de logotipo.
- Licencias: apertura, lectura completa, regreso a Acerca de y navegación Atrás sin cerrar la aplicación.
- Ajustes generales separados de Ajustes de Contabilidad.
- PDF A4/Carta, vertical/horizontal, tres plantillas, con/sin logotipo y dirección, reportes multipágina.
- Confirmar que las preferencias sobreviven a reinicios y que los datos contables existentes permanecen intactos.
