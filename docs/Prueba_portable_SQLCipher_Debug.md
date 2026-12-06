# Prueba física de transferencia portátil SQLCipher (Debug)

## Objetivo y límites

Esta herramienta permite probar en dos instalaciones independientes el recorrido:

`SQLCipher (origen) → PortableBackupExporter → CMBK v2 → transferencia manual → PortableBackupImporter → SQLCipher (destino)`.

La herramienta solo existe en el source set `app/src/debug`. La variante Debug usa
`applicationIdSuffix = ".debug"`, por lo que tiene un sandbox y un Android Keystore
separados de la aplicación de producción. No abre, reemplaza ni modifica Room ni
`contamovil.db`.

**Importante:** la base de origen contiene datos sintéticos de prueba. Esta etapa
comprueba el transporte CMBK y la creación de claves locales diferentes; no prueba
todavía la migración del esquema Room real ni la transferencia de los datos contables
de producción.

## Obtener e instalar

1. Abre la ejecución de GitHub Actions que corresponda a esta rama/PR.
2. Descarga el artefacto `contamovil-portable-transfer-debug`.
3. Instala el APK en ambos teléfonos. Es una aplicación Debug independiente, con
   identificador `com.contamovil.debug`; no sustituye la versión normal.
4. Abre el icono **Prueba portátil SQLCipher** en ambos dispositivos.

## Dispositivo de origen

1. Introduce una contraseña CMBK de al menos 12 caracteres. Anótala de forma segura
   para introducir exactamente la misma en el dispositivo destino.
2. Pulsa **Preparar y exportar CMBK**.
3. El programa crea una base SQLite sintética, la convierte a SQLCipher usando una
   clave local protegida por Android Keystore y exporta el CMBK mediante
   `PortableBackupExporter`.
4. Guarda el archivo `contamovil-portable-test.cmbk` en una ubicación accesible.
5. Anota la huella SHA-256 de la clave local de origen que muestra la pantalla.
6. Transfiere únicamente el archivo CMBK al segundo teléfono. No transfieras el
   archivo de clave local ni datos del sandbox.

## Dispositivo de destino

1. Recibe el archivo CMBK.
2. Introduce la misma contraseña portátil.
3. Pulsa **Importar CMBK recibido** y selecciona el archivo.
4. La herramienta crea una clave local nueva con `DatabaseKeyManager`, protegida
   por el Android Keystore de este dispositivo, y llama a `PortableBackupImporter`.
5. Comprueba que la pantalla indique **IMPORTACIÓN CORRECTA**, esquema 9 y un
   comprobante de prueba.
6. Anota la huella SHA-256 de la clave local de destino. Debe ser distinta de la
   huella anotada en el origen.

## Criterios de aceptación

- El archivo CMBK se puede transferir sin copiar la clave SQLCipher del origen.
- La importación termina correctamente y la base resultante se abre con la clave
  local del destino.
- La integridad SQLite/SQLCipher y las claves foráneas pasan la validación.
- El registro sintético esperado está presente.
- Las huellas de las claves locales de origen y destino son diferentes.
- El CMBK original permanece disponible y no se sobrescribe ninguna base existente.
- La herramienta no accede a la base Room ni a los datos contables reales.

## Casos negativos manuales

- Contraseña incorrecta: la importación debe fallar sin crear una base destino válida.
- Archivo que no sea CMBK o CMBK alterado: debe rechazarse.
- Intento de importar de nuevo en un destino ya creado: debe rechazarse sin sobrescribirlo.

Para repetir desde cero, desinstala **solo** la aplicación Debug de ambos teléfonos
y vuelve a instalar el APK. Esto elimina el sandbox de prueba y su clave local; no
desinstales ni borres datos de la aplicación de producción.

## Qué no concluye esta prueba

No demuestra que SQLCipher esté conectado a Room, que el respaldo incluya el esquema
y los datos reales de ContaMovil, ni que el flujo de rollback/recovery cifrado esté
integrado. Esos puntos siguen siendo etapas posteriores de la auditoría.
