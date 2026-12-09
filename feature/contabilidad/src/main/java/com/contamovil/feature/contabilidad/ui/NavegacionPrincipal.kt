package com.contamovil.feature.contabilidad.ui

/**
 * Centraliza la política de visibilidad de la navegación principal.
 * La barra solo aparece en las áreas principales cuando el perfil está listo
 * y no hay un flujo de bienvenida, configuración o trabajo interno activo.
 */
fun debeMostrarNavegacionPrincipal(
    perfilCargado: Boolean,
    perfilConfigurado: Boolean,
    bienvenidaVisible: Boolean,
    eleccionInicioVisible: Boolean,
    pantallaInterna: Boolean
): Boolean = perfilCargado &&
    perfilConfigurado &&
    !bienvenidaVisible &&
    !eleccionInicioVisible &&
    !pantallaInterna
