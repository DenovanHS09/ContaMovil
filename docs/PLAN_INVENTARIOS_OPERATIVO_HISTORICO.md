# Inventarios: operación diaria, saldos históricos y rediseño Quantum

Este documento registra el alcance aprobado para la siguiente evolución del módulo Inventarios. Es una especificación de implementación; no sustituye las pruebas ni autoriza a eliminar datos históricos.

## Navegación

La navegación principal del módulo tendrá cuatro destinos:

1. Resumen.
2. Movimientos.
3. Existencias.
4. Configuración de Inventarios.

Productos, almacenes y conceptos se administrarán desde Configuración de Inventarios. Los accesos de Clientes y Precios dejarán de formar parte de la navegación operativa; sus tablas y datos históricos se conservarán mientras se evalúen todas sus dependencias.

## Movimientos y fecha operativa

- La parte superior de Movimientos mostrará la Fecha operativa antes de la acción para crear un movimiento.
- La fecha se cambiará manualmente y se aplicará por defecto a los movimientos nuevos.
- La fecha operativa es monotónica: puede avanzar, pero nunca retroceder.
- No podrá superar la fecha actual del dispositivo.
- La validación debe existir en la capa de dominio/persistencia, no solo en la interfaz.
- El valor debe persistir entre reinicios y cierres de la aplicación. Debe evaluarse su relación con la entidad/empresa activa y el comportamiento al restaurar un CMBK.
- Cada movimiento conserva su fecha propia e inmutable después de registrarse.

El cambio de fecha operativa no reescribe fechas de movimientos anteriores. Ejemplo: estando en día 2, el usuario puede avanzar al día 7; no puede volver al día 5 ni avanzar al día 12 si el día real es 11.

## Nuevo movimiento

El botón + abre un selector de tipo: Entrada, Salida, Ajuste o Transferencia. Después se abre una pantalla completa. El concepto seleccionado determina la categoría compatible del movimiento, por lo que no se pedirá escoger dos veces el tipo.

Cada movimiento tendrá número secuencial interno y número de control independiente (texto, para preservar ceros iniciales), fecha operativa, concepto, almacén o almacenes, productos y cantidades. Las entradas pedirán cantidad y valor total; el sistema derivará el costo unitario y recalculará el costo promedio ponderado. Transferencias actualizarán origen y destino en una sola transacción y conservarán el costo de origen.

## Existencias y consultas históricas

- Consultar todos los almacenes o filtrar uno concreto.
- Mostrar producto, código, unidad, almacén, cantidad, mínimo y costo aplicable.
- Permitir seleccionar una fecha de corte.
- Las existencias históricas se reconstruirán a partir del saldo y de los movimientos registrados hasta la fecha seleccionada. No se debe cambiar solo la etiqueta de fecha de un saldo actual.
- La consulta debe poder exportarse/imprimirse en PDF con fecha de corte, almacén(es), productos, unidades y cantidades.

La reconstrucción histórica debe definir expresamente el tratamiento de transferencias, ajustes y movimientos con fecha operativa adelantada. Debe ser determinista y estar cubierta por pruebas.

## Precisión, valoración e integridad

El modelo actual usa milésimas de unidad y costos unitarios en centavos. La ampliación a cinco decimales exige migrar de forma coordinada entidades, DAO, cálculos, validaciones, informes, esquema Room, CMBK y pruebas. No se aceptan cambios solo de teclado o formato.

La valoración usará aritmética decimal/entera exacta y reglas de redondeo explícitas. Las entradas calcularán costo unitario desde el valor total; el promedio ponderado incluirá existencias anteriores. Se evitará la pérdida de precisión intermedia.

No se borrarán físicamente productos, almacenes, conceptos ni tablas que tengan movimientos, existencias o dependencias históricas. Se preferirá desactivar/archivar y conservar las referencias. Las transferencias y actualizaciones de existencias serán transaccionales.

## Configuración

- Almacenes: alta, edición y desactivación segura.
- Productos: código, nombre, unidad, cuenta contable asociada, fraccionamiento y precisión de cantidad.
- Conceptos: categorías Entrada, Salida, Ajuste (+), Ajuste (-) y Transferencia; cada concepto tendrá descripción y tipo fijo.

Los cambios de cuenta contable de productos no deben reinterpretar operaciones históricas. Se deberá bloquear el cambio tras el primer uso o conservar un snapshot por movimiento.

## Diseño y tipografía

Toda nueva pantalla y las pantallas de Inventarios que se reorganicen adoptarán Quantum Prism Fusion, respetando temas claro/oscuro, paletas, escalas, fuentes y densidad configurables. El icono oficial y los recursos de marca ya incorporados en la PR #69 se conservan sin rediseño.

Cuando Manrope esté seleccionada, la jerarquía tipográfica reforzará la lectura con pesos Medium en cuerpo, SemiBold en etiquetas y títulos secundarios, y Bold en encabezados. Las demás familias tipográficas conservarán sus pesos definidos por el sistema de apariencia.

## Criterios de aceptación

- Navegación de cuatro secciones y configuración interna.
- Fecha operativa persistente, monotónica y nunca posterior al día real.
- Fecha aplicada automáticamente a nuevos movimientos.
- Consultas de saldo actual e histórico por almacén y para todos los almacenes.
- PDF fiel a los filtros y fecha de corte seleccionados.
- Cantidades de hasta cinco decimales con migración de datos sin pérdida.
- Costos unitarios y promedio ponderado probados con casos decimales.
- Transferencias atómicas y saldos conciliados.
- Integridad referencial y datos históricos preservados.
- Exportación/restauración CMBK probada con el nuevo esquema.
- Pruebas unitarias, instrumentadas y compilación Release.
- Verificación física en Android de legibilidad, navegación, filtros y PDF.
