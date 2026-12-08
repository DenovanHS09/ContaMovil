# Herramienta Debug de transferencia portátil SQLCipher

## Objetivo y alcance

Esta herramienta permite probar de forma aislada el recorrido:

`SQLCipher de prueba → PortableBackupExporter → CMBK v2 → transferencia manual → PortableBackupImporter → SQLCipher de prueba`.

Existe únicamente en el source set `app/src/debug`. La variante Debug usa `applicationIdSuffix = ".debug"`, por lo que tiene un sandbox y un Android Keystore separados de la aplicación de producción. No abre, reemplaza ni modifica Room ni `contamovil.db`.

La herramienta sirve como prueba auxiliar del formato portátil y de la independencia entre claves locales. **No es el flujo productivo de respaldo/restauración ni sustituye las pruebas instrumentadas de `RespaldoManager` y del proveedor de Room.**

## Obtener e instalar

1. Abre la ejecución de GitHub Actions que corresponda a la rama o PR que publica el artefacto.
2. Descarga el artefacto `contamovil-portable-transfer-debug`.
3. Instala el APK en ambos teléfonos. Es una aplicación Debug independiente, con identificador `com.contamovil.debug`; no sustituye la versión normal.
4. Abre **Prueba portátil SQLCipher** en ambos dispositivos.

## Dispositivo de origen

1. Introduce una contraseña CMBK de al menos 12 caracteres y consérvala para el dispositivo destino.
2. Pulsa **Preparar y exportar CMBK**.
3. La herramienta crea una base sintética, la convierte a SQLCipher con una clave local protegida por Android Keystore y exporta el CMBK.
4. Guarda el archivo `contamovil-portable-test.cmbk`.
5. Anota la huella SHA-256 de la clave local que muestra la pantalla.
6. Transfiere únicamente el archivo CMBK. No transfieras la clave local ni datos del sandbox.

## Dispositivo de destino

1. Recibe el archivo CMBK.
2. Introduce la misma contraseña portátil.
3. Pulsa **Importar CMBK recibido** y selecciona el archivo.
4. La herramienta crea una clave local nueva protegida por el Keystore de este dispositivo e importa el respaldo.
5. Comprueba el resultado, el esquema 9 y el comprobante sintético.
6. Compara las huellas de las claves locales: deben ser diferentes.

## Criterios de aceptación

- El CMBK se transfiere sin copiar la clave SQLCipher del origen.
- La importación termina correctamente y la base destino se abre con su clave local.
- La integridad y las claves foráneas pasan la validación.
- El registro sintético esperado está presente.
- Las claves locales de origen y destino son diferentes.
- El CMBK original permanece disponible y no se sobrescribe una base existente.
- La herramienta no accede a la base Room ni a los datos contables reales.

## Casos negativos

- Contraseña incorrecta: la importación debe fallar sin crear una base destino válida.
- Archivo ajeno al formato CMBK o archivo alterado: debe rechazarse.
- Reimportación sobre un destino ya creado: debe rechazarse sin sobrescribirlo.

Para repetir desde cero, desinstala únicamente la aplicación Debug de ambos teléfonos y vuelve a instalar el APK. Esto elimina el sandbox de prueba y su clave local; no desinstales ni borres los datos de la aplicación de producción.

## Relación con el flujo productivo

La rama 0.8.0 integra SQLCipher con Room y adapta el flujo productivo CMBK en `RespaldoManager`. La herramienta Debug continúa siendo independiente y no debe utilizarse como evidencia única de esa integración. La evidencia de producción se obtiene de las pruebas instrumentadas del proveedor de Room, del gestor de respaldos y de la validación física en dispositivos.
