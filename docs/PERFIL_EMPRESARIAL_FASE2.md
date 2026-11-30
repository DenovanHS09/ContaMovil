# Perfil empresarial — Fase 2

## Incluido

- Pantalla de edición del perfil desde Ajustes.
- Edición del nombre o razón social, dirección, actividad económica y organismo.
- Selección de logotipo desde el almacenamiento del dispositivo. La imagen se reduce a un máximo de 640 px y se comprime antes de guardarse como BLOB en Room.
- El logotipo y los datos del perfil permanecen dentro de la base de datos, por lo que se incluyen en el respaldo SQLite integral existente.
- Bloqueo de titularidad y forma jurídica cuando existen comprobantes o asientos.
- La protección del cambio de clasificación se aplica también en el repositorio, no depende únicamente de controles deshabilitados en pantalla.
- Si se modifica la clasificación antes de registrar operaciones, se eliminan las referencias de nomenclador/variante y el estado pasa a PENDIENTE para evitar asignar un plan no verificado.

## Pendiente para fases siguientes

- Incorporar nombre y logotipo al encabezado de los informes PDF y XLSX.
- Completar el motor de correspondencias normativas y la asignación de nomencladores solo cuando exista respaldo documental.
- Rediseñar visualmente Comprobantes y trasladar la consulta normativa a su apartado independiente.
- Ejecutar compilación y pruebas en GitHub Actions; este entorno de edición no dispone de Gradle ni de wrapper en el ZIP recibido.

## Compatibilidad

No se modifica el esquema Room ni se requiere una nueva migración. El campo `logo` y los demás datos del perfil fueron añadidos en la Fase 1 (versión de base de datos 8). Los cambios de esta fase reutilizan esa estructura.


### Corrección de arranque (FIX 1)

Se separa el estado de carga de la existencia del perfil. La pantalla principal espera la primera lectura de Room antes de decidir si debe mostrar el asistente inicial. Esto evita el parpadeo del formulario de configuración al iniciar la aplicación cuando ya existe un perfil guardado.
