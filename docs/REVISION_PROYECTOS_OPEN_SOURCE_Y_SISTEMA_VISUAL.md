# Evaluación de proyectos de código abierto para ContaMovil

Fecha de revisión: 16/12/2026

## Criterio de selección

Se revisaron proyectos Android/Kotlin relacionados con inventarios, contabilidad, persistencia cifrada y sistemas de diseño. No se incorporan dependencias solo por ser populares: deben ser compatibles con la arquitectura modular actual, Android 13/API objetivo, operación sin conexión, base Room cifrada con SQLCipher, respaldos CMBK y precisión monetaria entera.

## Proyectos y prácticas evaluados

| Proyecto | Licencia / estado observado | Aporte potencial | Decisión |
|---|---|---|---|
| [RikkaUI](https://github.com/rainxchzed/RikkaUi) | Biblioteca de componentes Compose; versión 0.3.0 ya integrada | Sistema de componentes, tokens, tarjetas, formularios, navegación y feedback | Mantener como sistema visual principal. No sumar otra biblioteca visual competidora. |
| [RetailPilot](https://github.com/chinmaygit-lab/retailpilot) | Apache-2.0; proyecto de inventario offline-first | Separación modular, ledger de movimientos, validación de stock, pruebas de migraciones, dinero en unidades menores, exportación PDF | Adoptar patrones, no código ni dependencias. |
| [Inventra](https://github.com/itswael/inventra) | MIT; proyecto pequeño de inventario | Vista previa del costo promedio ponderado antes de confirmar entradas y registro del costo histórico | Patrón útil. No importar código: el proyecto tiene una trayectoria pública muy reducida y ContaMovil ya implementa costo promedio ponderado con precisión propia. |
| [Expense Manager](https://github.com/nkuppan/expensemanager) | Apache-2.0; proyecto de mayor actividad | Pruebas de repositorios, WorkManager, DataStore, exportación, testabilidad, métricas de cobertura y perfiles de rendimiento | Referencia para fortalecer pruebas y automatización; no incorporar su arquitectura completa. |
| [SQLCipher for Android](https://github.com/sqlcipher/sqlcipher-android) | Código abierto con licencia publicada en el repositorio | Cifrado SQLite para Android | No sustituir ni actualizar a ciegas: ContaMovil ya usa SQLCipher y tiene pruebas instrumentadas de ciclo de claves, migración y recuperación. Cualquier actualización requiere auditoría de compatibilidad y pruebas de respaldo/restauración. |
| [Showkase](https://github.com/airbnb/Showkase) | Apache-2.0 | Catálogo navegable de componentes Compose y variaciones de tema, RTL y escala de fuente | Candidato para una fase de QA visual; no se añade ahora para evitar introducir KSP/processor y nuevas tareas de mantenimiento antes de cerrar la capa visual. |
| [Android Performance Samples](https://github.com/android/performance-samples) | Muestras oficiales Android | Macrobenchmark, perfiles de inicio, medición de scroll y jank | Referencia para medir rendimiento en una fase posterior; no añadir instrumentación de benchmark al APK de producción. |

## Decisiones técnicas para ContaMovil

1. No añadir otra biblioteca de componentes: RikkaUI ya está declarado en el catálogo de versiones y el tema global convierte el esquema Quantum a RikkaColors.
2. Mantener Material 3 únicamente donde se requiera compatibilidad temporal con componentes existentes. La migración visual debe realizarse mediante componentes compartidos RikkaUI y preservar las personalizaciones de accesibilidad, paletas, densidad y tipografía.
3. No copiar código de inventarios o contabilidad de terceros. Las reglas cubanas de nomencladores, costo promedio, moneda, cierres y comprobantes son específicas de ContaMovil.
4. No modificar SQLCipher, esquema Room ni formato CMBK como parte de una modernización visual.
5. Priorizar pruebas sobre costo ponderado, movimientos, restauración, integridad referencial, exportaciones y estados vacíos.

## Hallazgos de la auditoría visual

El tema Quantum global ya está conectado a RikkaTheme y Tabler Outline. Sin embargo, la auditoría estática de los principales archivos de interfaz todavía encontró llamadas directas a tarjetas Material 3 en:
- AjustesScreen.kt (14)
- ComprobantesScreen.kt (2)
- InformesScreen.kt (1)
- InicioScreen.kt (3)
- NormativaScreen.kt (4)
- PerfilEmpresarialScreen.kt (3)
- PerfilInicialScreen.kt (4)
- PlanCuentasScreen.kt (2)
- InventariosScreen.kt (18)
- InventarioHistoricoScreen.kt (2)
- PanelModulosScreen.kt (0; actividad reciente migrada a ContaMovilSurfaceCard)

Total observado inicialmente: 54 usos directos de Card/OutlinedCard/ElevatedCard en esos archivos. Estos usos heredaban los colores Quantum, pero no estaban unificados como superficies RikkaUI.

Resultado de esta migración: los 53 usos restantes se sustituyeron por los adaptadores compartidos ContaMovilRikkaCard y ContaMovilRikkaOutlinedCard. Se conservaron las acciones de clic, modificadores, colores de contenedor, formas y bordes configurados en cada pantalla; RikkaUI aporta la superficie elevada común. La tarjeta de actividad reciente del panel ya se había migrado previamente a ContaMovilSurfaceCard. La auditoría estática de los diez archivos objetivo confirma cero llamadas directas restantes a Card/OutlinedCard/ElevatedCard.

## Resultado

La evaluación externa no justifica incorporar ahora una dependencia funcional nueva. Los mejores aportes son patrones de diseño y pruebas. La migración de las 54 tarjetas identificadas queda completada a nivel de código. Pendiente: compilación y CI sobre el último commit, pruebas automatizadas y validación visual en el Redmi A2 Plus. También queda auditar botones, campos, diálogos, selectores, tablas, navegación, estados vacíos y superficies nativas restantes; por tanto, la modernización global RikkaUI/Quantum todavía no se declara cerrada.