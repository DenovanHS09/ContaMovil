# Actualizador integrado con GitHub

El apartado **Actualizaciones** de ContaMovil consulta las publicaciones públicas de GitHub Releases del repositorio `DenovanHS09/ContaMovil` mediante la API REST de GitHub.

## Consulta de publicaciones

- Las publicaciones marcadas como borrador (`draft`) se ignoran.
- Por defecto se consideran únicamente publicaciones estables (`prerelease=false`).
- El usuario puede activar **Incluir versiones preliminares** para incorporar publicaciones marcadas como preliminares (`prerelease=true`). La preferencia se guarda localmente en el dispositivo.
- La respuesta de GitHub se conserva en caché durante un minuto; la búsqueda manual permite forzar una consulta nueva.
- Se muestran la versión instalada, el estado de la búsqueda, la actualización disponible y un historial de publicaciones.
- El historial puede mostrar publicaciones aunque no tengan un APK verificable. Esas publicaciones no se ofrecen para instalar.

## Selección de una actualización

Para que una publicación pueda ofrecerse como actualización debe incluir un archivo APK y su archivo de checksum correspondiente, con el nombre del APK seguido de `.sha256`. Ambos recursos deben estar alojados en direcciones HTTPS autorizadas de GitHub y el APK debe tener un tamaño mínimo válido.

La etiqueta de la publicación se interpreta numéricamente. Se admiten etiquetas con prefijo `v`, componentes numéricos separados por puntos y sufijos de versiones preliminares. Solo se considera una actualización cuando su versión interpretada es estrictamente superior a la versión instalada y pertenece al canal seleccionado.

Esta comparación de etiquetas es únicamente un filtro inicial. **No sustituye la validación del `versionCode` real** leído del APK descargado. Si la versión instalada o la etiqueta no se pueden interpretar con seguridad, la publicación no se ofrece como actualización.

## Descarga y reanudación

- La descarga comienza únicamente después de que el usuario la confirme.
- Se muestra el progreso y la cantidad de datos transferidos.
- El APK se descarga primero en un archivo temporal `.part` dentro de `cache/updates`.
- Se guardan metadatos para asociar el archivo parcial con la publicación y el APK correspondientes.
- Si una descarga se cancela o se interrumpe por un problema de red, el archivo parcial compatible se conserva para intentar reanudarla.
- Para reanudar se utiliza HTTP `Range`; cuando corresponde, se envía también `If-Range` con el identificador de entidad (`ETag`) anterior. Se comprueba que la respuesta parcial y `Content-Range` sean coherentes.
- Si el servidor no permite continuar de forma segura, se descarta el parcial y se reinicia la descarga desde cero.
- La descarga tiene reintentos limitados ante interrupciones de red.

## Verificaciones obligatorias antes de instalar

El APK no se presenta como listo para instalar hasta superar todas estas comprobaciones:

1. El checksum publicado existe y tiene un formato válido.
2. El tamaño del archivo descargado coincide con el tamaño anunciado por GitHub y cumple el mínimo establecido.
3. El SHA-256 calculado del APK coincide con el SHA-256 publicado en el archivo `.apk.sha256`.
4. Android puede analizar el APK.
5. El identificador de paquete coincide con el de la aplicación instalada (`com.contamovil`).
6. El `versionCode` real del APK es estrictamente superior al instalado.
7. La huella SHA-256 del certificado de firma del APK coincide con la identidad de firma esperada por ContaMovil.

La huella de certificado configurada en el actualizador es:

`d6e4482e0b926a9850c0480fd549c92cfb44764e7aebb2e0906024e115b5de34`

Si falla una comprobación, el APK se rechaza y no se ofrece para instalación.

## Instalación

La instalación se entrega al instalador oficial de Android mediante un `FileProvider`. El proveedor utiliza la autoridad `${applicationId}.exportaciones` y expone el directorio `cache/updates` mediante la configuración de rutas de archivos de la aplicación.

No existe instalación silenciosa: el usuario debe continuar el proceso en Android. En las versiones del sistema que lo requieren, ContaMovil solicita autorización para instalar aplicaciones desde esa fuente y abre el ajuste correspondiente.

## Red y limitaciones

La consulta y descarga requieren conexión a Internet. Las publicaciones públicas se consultan sin token. Las conexiones de descarga utilizan HTTPS, validan los hosts permitidos y siguen manualmente un número limitado de redirecciones.

La disponibilidad de una publicación depende de que GitHub Releases incluya los recursos requeridos y de que la API pueda consultarse. Los límites temporales de GitHub (por ejemplo, HTTP 403 o 429) se muestran como errores de consulta para que el usuario pueda intentarlo más tarde.

El actualizador no elude el consentimiento del usuario, no instala versiones con `versionCode` inferior o igual y no modifica la base de datos ni los datos contables.
