# Nomenclador de cuentas cubano

Fuente base: Resolución 494/2016 del Ministerio de Finanzas y Precios (Anexo 1 y Anexo 2), modificada expresamente por la Resolución 407/2019. Ámbito: actividad empresarial, unidades presupuestadas de tratamiento especial y sector cooperativo agropecuario y no agropecuario. Para MIPYMES, la Resolución 351/2021 dispone el uso de este nomenclador.

> La Gaceta Oficial marca esta resolución como modificada. La Resolución 407/2019 incorpora las cuentas 350 y 576–580 y las subcuentas 0010/0020 de la 914. La modificación de uso y contenido de 865–866 introducida por la Resolución 166/2021 queda pendiente de interpretación tras su derogación por la Resolución 39/2023. No se debe asumir una redacción vigente sin criterio oficial del MFP.

## Estructura

| Grupo | Contenido |
|---|---|
| 10 | Activos: circulantes (10.1), largo plazo (10.2), fijos (10.3), diferidos (10.4), otros (10.5), reguladoras (10.6) |
| 20 | Pasivos: circulantes (20.1), largo plazo (20.2), diferidos (20.3), otros (20.4) |
| 30 | Patrimonio neto (entidades estatales) o Capital contable (no estatales, mercantiles, cooperativas) |
| 40 | Gastos de producción |
| 50 | Cuentas nominales: deudoras (50.1) y acreedoras (50.2) |
| 60 | Cuenta de cierre (999 Resultado) |

## Reglas que la app respeta

- Las cuentas por rango ("101 a 108 Efectivo en Caja") se cargan con el primer código y el
  rango aparece entre corchetes en el nombre. Los demás códigos del rango los abre la entidad.
- Las subcuentas de uso obligatorio se cargan como `cuenta.subcuenta` (ej. `135.0010`).
  Una cuenta con subcuentas no acepta movimientos directos.
- La norma autoriza codificar sin ceros a la izquierda en sistemas informáticos
  (0010 puede ser 10). Por ahora se conservan los ceros.
- Naturaleza: deudora, acreedora o mixta, según el nomenclador.

## Pendiente

- Cuentas de uso exclusivo de empresas de seguro (50.3 y 50.4): no incluidas.
- Validar que un código nuevo pertenezca a un rango válido (requiere guardar el rango en la
  base de datos, con migración).
- Anexo 2 (uso y contenido): los resúmenes están redactados por fases. El contenido 865–866 conserva una incertidumbre jurídica por la secuencia 494/2016 → 166/2021 → 39/2023.\n- MIPYMES: aplican este nomenclador por la Res. 351/2021, que además autoriza la cuenta 600 Patrimonio para aportaciones de socios y movimientos autorizados.\n- TCP: el nomenclador específico de la Res. 346/2021 fue derogado por la Res. 272/2024. Esta última fija obligaciones contables para ingresos superiores a 500 000 CUP y un Registro Control de Ingresos y Gastos para ingresos inferiores, pero no aprueba un nuevo nomenclador ni extiende expresamente el empresarial a todos los TCP. La literalidad no regula expresamente el supuesto de exactamente 500 000 CUP; requiere aclaración del MFP/ONAT.\n- No mezclar el Clasificador por Objeto del Gasto (Res. 39/2023) con las cuentas empresariales. Las resoluciones 355/2025 y 375/2025 son de alcance presupuestario/gubernamental y tampoco modifican el plan empresarial.
