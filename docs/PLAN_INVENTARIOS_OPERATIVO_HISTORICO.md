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
- La consulta debe poder exportarse/imprimirse en PDF con fecha de corte, almacén(es), productos, unidades, cantidades, costo promedio ponderado y valor total.
- La valoración del inventario se obtiene del costo de adquisición registrado en las entradas y del promedio ponderado por producto y almacén. No depende de listas de precios de venta ni de precios comerciales externos.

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
- PDF fiel a los filtros y fecha de corte seleccionados, valorado por costo promedio ponderado histórico.
- Los precios/listas de venta no intervienen en la valoración de existencias.
- Cantidades de hasta cinco decimales con migración de datos sin pérdida.
- Costos unitarios y promedio ponderado probados con casos decimales.
- Transferencias atómicas y saldos conciliados.
- Integridad referencial y datos históricos preservados.
- Exportación/restauración CMBK probada con el nuevo esquema.
- Pruebas unitarias, instrumentadas y compilación Release.
- Verificación física en Android de legibilidad, navegación, filtros y PDF.


## Funciones de control a incorporar tomando Versat como referencia

### Consulta tipo mapa de stock
- Filtros por almacén, período, producto/código y tipo de movimiento.
- Agrupación intercambiable por almacén y por producto.
- Entradas y salidas separadas, con cantidades de salida representadas como disminuciones.
- Saldo final reconstruido por movimientos, sin confundir stock físico con valor contable.
- Acceso desde cada saldo al historial de movimientos que lo forman.

### Inventario físico por hojas de conteo
- Crear hoja para un almacén y fecha de corte.
- Incluir productos con existencia o seleccionados por el usuario; permitir conteos parciales por ciclos.
- Registrar cantidad contada y observación por producto.
- Calcular cantidad esperada a la fecha del conteo y diferencia.
- Estados: En preparación, Con diferencias, Validada y Terminada.
- La validación debe comprobar movimientos del día de conteo según una regla explícita y mostrar las diferencias antes de confirmar.
- Al terminar, bloquear la hoja; nunca borrar el historial.
- Confirmar diferencias como ajustes de inventario en una transacción atómica, conservando costo promedio y referencia a la hoja.

### Integridad y control
- Evitar saldos negativos y doble confirmación de una hoja.
- Registrar número de control, fechas, usuario/autor disponible y motivo.
- Mantener la distinción entre existencia física y valoración/costo.
- Cubrir conteos parciales, diferencias positivas/negativas, transferencias durante conteo, reversión y restauración CMBK con pruebas instrumentadas.

### Alcance de esta actualización
La consulta histórica incorpora búsqueda por código, descripción y almacén, además de alternar agrupación por almacén/producto. La hoja de inventario físico requiere modelo persistente y migración Room/CMBK coordinada; no debe simularse con dos movimientos separados ni confirmarse parcialmente.

## Modelo de exportación de existencias basado en el reporte de Versat

El PDF de existencias seguirá la organización contable del documento de referencia enviado por el usuario:

- Encabezado empresarial con nombre, dirección y logotipo configurables.
- Título “Existencias de productos en Almacén”, fecha de corte y almacén consultado.
- Bloques separados por almacén, identificados con código y nombre.
- Tabla compacta con Código, Descripción, UM, Cantidad, Costo promedio, Importe, Cuenta y Ubicación.
- Cantidades expresadas con la precisión almacenada (hasta cinco decimales); costo promedio con precisión de cálculo y valores monetarios a dos decimales.
- Subtotal valorizado por almacén, cantidad de surtidos y total general.
- Importes calculados exclusivamente desde el costo promedio ponderado histórico de adquisición; nunca desde listas de precios de venta.
- Orientación y tamaño de papel siguen siendo configurables; el formato horizontal es el recomendado para conservar la legibilidad de todas las columnas.
- Los datos de cuenta y ubicación solo se muestran cuando existen en los catálogos; no se inventan valores para completar el reporte.

## Auditoría de coherencia visual Quantum + RikkaUI

La apariencia es un estándar transversal y no exclusivo de Inventarios. La actividad principal aplica `ContaMovilTheme` a toda la aplicación; el tema configura simultáneamente Material 3, `RikkaTheme`, el preset RikkaUI y el paquete global Tabler Outline. Las pantallas deben consumir los tokens de tema y no introducir colores de marca aislados.

Cobertura revisada en esta ronda:
- Navegación raíz y barra inferior: Inicio, Contabilidad, Inventarios y Más.
- Inicio y accesos rápidos de módulos.
- Contabilidad: Inicio, Comprobantes, Plan de cuentas, Informes y Normativa.
- Más/Configuración: categorías, apariencia, perfil empresarial, respaldos, licencias y ajustes de Contabilidad.
- Inventarios: Resumen, Movimientos, Existencias, Configuración y submenús de Productos, Almacenes, Conceptos, Formato y PDF.
- Flujos de bienvenida, perfil inicial, diálogos, selectores y pantallas internas.

Correcciones visuales de esta ronda:
- Acento principal Quantum Cyan `#24C6D9` y secundario Quantum Violet `#7867F5` centralizados en ambos esquemas de color.
- Texto oscuro sobre los acentos para conservar contraste; el violeta usa primer plano `#09051F`.
- Fondo, superficies y variantes Slate/Graphite/Cloud unificados en los tokens del tema.
- Vistas previas de apariencia actualizadas para representar la paleta Quantum real, sin alterar las paletas alternativas que el usuario puede seleccionar.
- Accesos rápidos de Inicio y panel de módulos migrados a tarjetas interactivas RikkaUI; los componentes Material 3 restantes consumen el mismo esquema global.
- Iconografía Tabler Outline proporcionada globalmente desde el tema.

Criterio de aceptación: ninguna pantalla puede definir colores de marca por su cuenta ni presentar una jerarquía, superficie o navegación visual ajena al sistema Quantum. La validación final requiere revisar las pantallas en ejecución y comprobar contraste, recortes y densidad en dispositivos pequeños.
