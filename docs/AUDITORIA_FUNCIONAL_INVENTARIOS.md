# Auditoría funcional de Inventarios

**Estado:** evaluación técnica para la siguiente evolución del módulo.  
**Referencia funcional consultada:** *Versat–Sarasola 2.8, Manual de Usuario del Subsistema Inventarios* (69 páginas). El documento se utiliza como referencia comparativa, no como especificación que deba copiarse literalmente.

## 1. Funciones que ContaMovil ya cubre

- Catálogo de productos con código, unidad de medida, control de fracciones y cuenta contable asociada.
- Catálogo de almacenes y estado activo/inactivo.
- Entradas, salidas, ajustes positivos/negativos y transferencias.
- Registro transaccional de cabecera, detalles y actualización de existencias.
- Validación de cantidades, productos, almacenes, conceptos y saldo suficiente para salidas.
- Costo promedio ponderado y precisión interna de cinco decimales para cantidades.
- Consulta de existencias actuales y reconstrucción histórica por fecha.
- Fecha operativa monotónica: no retrocede y no supera la fecha real del dispositivo.
- Mínimos de existencia, listas de precios, clientes e informes PDF.
- Relación del producto con una cuenta contable.

## 2. Diferencias funcionales relevantes

| Área | Referencia del manual | Situación actual de ContaMovil | Tratamiento recomendado |
|---|---|---|---|
| Ciclo documental | Edición, validación (OK) y confirmación; después de confirmar no se edita | El movimiento se registra y afecta existencias en una sola transacción | Diseñar estados y contabilización diferida antes de cambiar el modelo actual |
| Inventario físico | Hojas de conteo por almacén, fecha de conteo por producto, diferencias y cierre | No existen hojas de inventario físico; solo ajustes manuales | Prioridad alta: hoja de conteo, saldo esperado a fecha, diferencia, validación y cierre |
| Ajustes por conteo | Sobrantes y faltantes con conceptos diferenciados; los documentos de ajuste quedan trazables | Hay ajustes positivos/negativos manuales, pero no se generan desde una hoja de conteo | Generar ajustes desde diferencias aprobadas, conservando referencia a la hoja |
| Carga inicial | Documentos de apertura antes de comenzar la operación normal | Puede registrarse una entrada, pero no hay flujo guiado de apertura | Incorporar operación explícita de saldo inicial y control de fecha de inicio |
| Transferencias | Transferencia emitida y recibida, con posibilidad de recepción pendiente | Transferencia local atómica entre dos almacenes de la misma base | Mantener atomicidad local; estudiar recepción pendiente y transferencia externa como flujo separado |
| Clasificación | Categorías de inventario, ubicación física por producto y cuentas según clasificación | El producto tiene una cuenta y el almacén una ubicación general | Evaluar categoría y ubicación por producto/almacén sin duplicar catálogos |
| Control de acceso | Permisos por rol y por almacén | Aplicación local sin matriz de permisos por almacén | No introducir roles empresariales complejos hasta contar con usuarios múltiples |
| Consultas | Existencias, movimientos, hojas de inventario y filtros por almacén/categoría | Resumen, movimientos, existencias y corte histórico | Añadir consulta de hojas y diferencias cuando se implemente el conteo físico |
| Numeración | Numeración reiniciable por período o ejercicio | Secuencia interna global y número de control del usuario | Mantener ambos identificadores; evaluar numeración por período como preferencia opcional |

## 3. Reglas que deben conservarse

1. No modificar saldos directamente desde la interfaz.
2. Toda operación que afecte existencias debe ejecutarse dentro de una transacción de base de datos.
3. Las salidas no pueden superar la existencia disponible del almacén de origen.
4. Una transferencia local debe descontar origen y acreditar destino de forma atómica.
5. La valoración debe conservar el costo promedio ponderado y la precisión actual.
6. Los documentos históricos no deben reinterpretarse al editar productos, cuentas o conceptos.
7. Las diferencias de inventario físico deben convertirse en movimientos trazables, nunca en una edición silenciosa del saldo.
8. Una hoja cerrada debe quedar inmutable; cualquier corrección posterior se realiza con un nuevo documento.
9. Las fechas de conteo deben calcular el saldo esperado hasta el día anterior al conteo, excluyendo movimientos de la propia fecha de conteo, conforme al procedimiento descrito en el manual consultado.
10. Toda migración debe preservar bases existentes y disponer de pruebas instrumentadas desde los esquemas anteriores.

## 4. Diseño propuesto para el inventario físico

El flujo previsto para ContaMovil es:

1. Crear una hoja para un almacén y un intervalo de fechas.
2. Incorporar productos desde las existencias del almacén o agregarlos por código.
3. Capturar para cada producto la fecha y cantidad física contada.
4. Reconstruir el saldo teórico a la fecha del conteo usando el libro de movimientos.
5. Mostrar diferencia positiva (sobrante), negativa (faltante) o cero.
6. Validar la hoja y señalar errores de fecha, duplicidad, producto o almacén.
7. Permitir revisar y aprobar las diferencias.
8. Generar movimientos de ajuste vinculados a la hoja y a los conceptos configurados.
9. Cerrar la hoja y bloquear cambios posteriores.

**No se debe implementar este flujo como una simple pantalla sobre los ajustes actuales.** Requiere entidades, migración Room, DAO transaccional, reglas de validación, trazabilidad y pruebas de reconstrucción histórica.

## 5. Cambios de interfaz incluidos en esta PR

- Navegación superior de Inventarios desplazable para que las cuatro pestañas no se compriman ni corten.
- Altura y márgenes de pestañas más compactos.
- Eliminación de la tarjeta exterior redundante que envolvía otra tarjeta de existencia.
- Corrección del orden de modificadores del botón de movimiento para respetar sus márgenes.
- Corrección del contraste del icono dentro del botón principal.
- Corrección del adaptador de tarjetas compartido: una sola superficie Material 3, sin el doble fondo y doble contorno que producía el envoltorio anterior.
- Nuevo icono adaptativo vectorial, con capas de fondo, primer plano y versión monocroma para Android compatible.

## 6. Fuera de alcance de esta etapa

- Custodios, desgaste de útiles y herramientas.
- Recepción ciega, pre-despacho y distribución automática de una recepción entre varios almacenes.
- Integración con subsistemas externos de Finanzas o Compras.
- Matriz de permisos multiusuario por almacén.
- Cierre mensual/anual y reinicio configurable de numeración.

Estas funciones pertenecen a un sistema empresarial más amplio. Solo deben incorporarse si responden a un flujo real de ContaMovil y pueden probarse sin comprometer los datos existentes.

## 7. Referencia

- Manual de Usuario Versat–Sarasola 2.8, Subsistema Inventarios: [documento consultado](https://es.scribd.com/document/488857643/versat-sarasola-2-8-0-manual-inventarios3).
