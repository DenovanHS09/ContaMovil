# Actualizador integrado con GitHub

El apartado Actualizaciones consulta las publicaciones públicas del repositorio `DenovanHS09/ContaMovil` mediante la API REST de GitHub.

- Por defecto solo considera publicaciones estables (`prerelease=false`).
- El usuario puede activar «Incluir versiones preliminares»; la preferencia queda guardada localmente.
- Se selecciona el primer APK publicado y adjunto a la release, sin asumir un nombre fijo.
- Se muestran el título, la etiqueta, el tipo de publicación y las notas.
- La descarga solo comienza después de la confirmación del usuario.
- La instalación se entrega al instalador oficial de Android; no existe instalación silenciosa.
- Si Android exige autorizar instalaciones externas para ContaMovil, se abre el ajuste del sistema correspondiente.

La consulta requiere conexión a Internet. Las releases públicas pueden consultarse sin token. La aplicación compara el código de versión derivado de la etiqueta `vMAJOR.MINOR[.PATCH]` con el `versionCode` instalado; por tanto, las publicaciones destinadas al actualizador deben mantener ese formato y el cálculo de versión usado por `.github/workflows/release.yml`.

## Seguridad y limitaciones

La firma del APK y la identidad de paquete siguen siendo verificadas por Android durante la instalación. El actualizador no elude el consentimiento del usuario ni modifica la base de datos contable.
