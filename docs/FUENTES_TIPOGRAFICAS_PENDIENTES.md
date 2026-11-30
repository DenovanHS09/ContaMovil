# Fuentes tipográficas: archivos pendientes de incorporar

La configuración de apariencia anterior mantiene las familias genéricas de Android. No se deben mostrar Google Sans Flex, Inter ni Source Sans 3 como opciones reales hasta incluir sus archivos TTF/OTF licenciados en `feature/contabilidad/src/main/res/font/` y registrar sus licencias.

Google Sans Flex publica su fuente bajo SIL Open Font License. Su proyecto oficial utiliza un diseño variable de varios ejes. Android Compose admite fuentes variables locales en `res/font`, pero no mediante el mecanismo de fuentes descargables; consultar la documentación oficial de Android antes de seleccionar la variante binaria.

Fuentes de referencia:
- https://github.com/googlefonts/googlesans-flex
- https://developer.android.com/develop/ui/compose/text/fonts

No se incorporó un archivo tipográfico de terceros ni se simuló una familia tipográfica con otra fuente del sistema. Pendiente: obtener los TTF/OTF oficiales de Google Sans Flex, Inter y Source Sans 3, incorporar sus licencias y añadir las familias reales al selector.
