# Validación de experiencia de usuario — ContaMovil 0.8.0

Este documento recoge las comprobaciones funcionales y visuales que deben realizarse sobre el APK generado desde la PR de experiencia de usuario. Los puntos marcados como prueba de dispositivo requieren validación manual; la compilación por sí sola no los acredita.

## Inicio guiado y restauración

- [ ] Instalación limpia: mostrar bienvenida sin dejar visible el formulario empresarial detrás.
- [ ] «Continuar»: presentar la elección entre primera configuración y respaldo.
- [ ] «Es mi primera vez»: abrir el formulario de perfil empresarial.
- [ ] «Tengo un respaldo»: abrir el selector de documentos de Android una sola vez.
- [ ] Seleccionar un archivo CMBK válido: mantener el flujo existente de confirmación, contraseña, validación e importación.
- [ ] Cancelar el selector: no iniciar importación ni alterar datos.
- [ ] Cancelar la confirmación o introducir contraseña incorrecta: conservar intactos los datos actuales.
- [ ] Volver desde la pantalla de respaldos: no reabrir automáticamente el selector.
- [ ] «Consultar bienvenida» desde Acerca de: mostrar únicamente la bienvenida, sin iniciar la configuración empresarial.

## Apariencia

- [ ] Tema Sistema, Claro y Oscuro: persistencia tras cerrar y abrir la aplicación.
- [ ] Paletas Turquesa, Azul, Violeta y Verde: comprobar que cambian los acentos de los componentes en todos los módulos.
- [ ] Escalas de texto: comprobar legibilidad, desbordamientos y controles en pantallas pequeñas.
- [ ] Tipografías Roboto, Google Sans Flex, Inter, Source Sans Pro, Serif y Monoespaciada: verificar muestras y aplicación global.
- [ ] Reiniciar la aplicación y comprobar que tema, paleta, escala y tipografía se mantienen.

## Fechas y navegación

- [ ] En el formulario de comprobante, seleccionar una fecha del calendario y verificar el valor dd/MM/aaaa.
- [ ] En filtros de informes, seleccionar fechas inicial y final; comprobar validación del rango.
- [ ] En consulta de vigencia normativa, seleccionar fecha y verificar la consulta.
- [ ] Navegar entre meses, incluidos cambios de año, febrero bisiesto y meses que comienzan en domingo.
- [ ] Introducir una fecha manualmente y comprobar que el campo sigue aceptando edición.
- [ ] Verificar el botón de regreso circular y las transiciones en los flujos de Ajustes.
- [ ] Comprobar que los iconos de categorías son legibles y mantienen contraste en tema claro y oscuro.

## Licencias

- [ ] Abrir cada tarjeta de licencia y comprobar que se expande y contrae.
- [ ] Verificar la lectura sin conexión de MIT, Apache 2.0, BSD de Zetetic y las tres licencias OFL de fuentes.
- [ ] Comprobar que los avisos de copyright acompañan al texto legal correspondiente.

## Pruebas automatizadas y de integración

- [ ] Ejecutar pruebas unitarias del módulo Contabilidad, incluida la prueba CalendarioMensualTest.
- [ ] Ejecutar compilación Debug y Release.
- [ ] Ejecutar pruebas instrumentadas disponibles.
- [ ] Revisar logs de navegación, restauración y cambios de preferencias.

## Resultado de validación

Registrar por separado los resultados de CI y las pruebas físicas del APK. No considerar validado un flujo de restauración únicamente porque la pantalla del selector se abra; debe comprobarse también el resultado sobre los datos y la cancelación segura.
