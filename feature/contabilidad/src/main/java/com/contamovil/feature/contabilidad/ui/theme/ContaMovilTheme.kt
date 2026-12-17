package com.contamovil.feature.contabilidad.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import com.contamovil.feature.contabilidad.R
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Density
import com.contamovil.feature.contabilidad.ui.LocalContaMovilSpacingScale
import zed.rainxch.rikkaui.foundation.RikkaColors
import zed.rainxch.rikkaui.foundation.RikkaStylePreset
import zed.rainxch.rikkaui.foundation.rikkaTypography
import zed.rainxch.rikkaicons.core.ProvideIconPack
import zed.rainxch.rikkaicons.pack.tabler.TablerPack

private tailrec fun Context.buscarActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.buscarActivity()
    else -> null
}

/** Quantum color system. Legacy user-selected palettes remain supported. */
internal val ContaMovilLightColors = lightColorScheme(
    primary = Color(0xFF24C6D9),
    onPrimary = Color(0xFF111827),
    primaryContainer = Color(0xFFC9F6F8),
    onPrimaryContainer = Color(0xFF062B30),
    secondary = Color(0xFF7867F5),
    onSecondary = Color(0xFF09051F),
    secondaryContainer = Color(0xFFE6E0FF),
    onSecondaryContainer = Color(0xFF21175B),
    tertiary = Color(0xFF8A5700),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE2B5),
    onTertiaryContainer = Color(0xFF2B1900),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFE8EEF5),
    onBackground = Color(0xFF111827),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFDCE4EF),
    onSurfaceVariant = Color(0xFF3D4B61),
    outline = Color(0xFF68778D),
    outlineVariant = Color(0xFFB8C4D4),
    inverseSurface = Color(0xFF202C40),
    inverseOnSurface = Color(0xFFE8EEF5),
    inversePrimary = Color(0xFF087F8C),
    surfaceTint = Color(0xFF24C6D9)
)

internal val ContaMovilDarkColors = darkColorScheme(
    primary = Color(0xFF24C6D9),
    onPrimary = Color(0xFF111827),
    primaryContainer = Color(0xFF164B58),
    onPrimaryContainer = Color(0xFFC7F7FA),
    secondary = Color(0xFF7867F5),
    onSecondary = Color(0xFF09051F),
    secondaryContainer = Color(0xFF40366F),
    onSecondaryContainer = Color(0xFFE9E3FF),
    tertiary = Color(0xFFFFC477),
    onTertiary = Color(0xFF2B1900),
    tertiaryContainer = Color(0xFF684000),
    onTertiaryContainer = Color(0xFFFFE2B5),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF111827),
    onBackground = Color(0xFFE8EEF5),
    surface = Color(0xFF202C40),
    onSurface = Color(0xFFE8EEF5),
    surfaceVariant = Color(0xFF34445D),
    onSurfaceVariant = Color(0xFFC3CDDC),
    outline = Color(0xFF8796AC),
    outlineVariant = Color(0xFF4B5A70),
    inverseSurface = Color(0xFFE8EEF5),
    inverseOnSurface = Color(0xFF202C40),
    inversePrimary = Color(0xFF087F8C),
    surfaceTint = Color(0xFF24C6D9)
)

private val ContaMovilShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

/** Tipografía base ligeramente ampliada para mejorar lectura en pantallas pequeñas.
 * La escala de accesibilidad configurada por el usuario se aplica después mediante Density.
 */
private val ContaMovilTypography = Typography().copy(
    bodyLarge = Typography().bodyLarge.copy(fontSize = 17.sp, lineHeight = 25.sp),
    bodyMedium = Typography().bodyMedium.copy(fontSize = 15.sp, lineHeight = 22.sp),
    bodySmall = Typography().bodySmall.copy(fontSize = 13.sp, lineHeight = 19.sp),
    labelSmall = Typography().labelSmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
    titleMedium = Typography().titleMedium.copy(fontSize = 17.sp, lineHeight = 23.sp)
)

private val Manrope = FontFamily(
    Font(R.font.manrope_variable, FontWeight.Thin),
    Font(R.font.manrope_variable, FontWeight.ExtraLight),
    Font(R.font.manrope_variable, FontWeight.Light),
    Font(R.font.manrope_variable, FontWeight.Normal),
    Font(R.font.manrope_variable, FontWeight.Medium),
    Font(R.font.manrope_variable, FontWeight.SemiBold),
    Font(R.font.manrope_variable, FontWeight.Bold),
    Font(R.font.manrope_variable, FontWeight.ExtraBold),
    Font(R.font.manrope_variable, FontWeight.Black)
)

private val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold)
)

private val SourceSansPro = FontFamily(
    Font(R.font.source_sans_pro_regular, FontWeight.Normal),
    Font(R.font.source_sans_pro_semibold, FontWeight.SemiBold),
    Font(R.font.source_sans_pro_bold, FontWeight.Bold)
)

private val GoogleSansFlex = FontFamily(
    Font(R.font.google_sans_flex_thin, FontWeight.Thin),
    Font(R.font.google_sans_flex_extralight, FontWeight.ExtraLight),
    Font(R.font.google_sans_flex_light, FontWeight.Light),
    Font(R.font.google_sans_flex_regular, FontWeight.Normal),
    Font(R.font.google_sans_flex_medium, FontWeight.Medium),
    Font(R.font.google_sans_flex_semibold, FontWeight.SemiBold),
    Font(R.font.google_sans_flex_bold, FontWeight.Bold),
    Font(R.font.google_sans_flex_extrabold, FontWeight.ExtraBold),
    Font(R.font.google_sans_flex_black, FontWeight.Black)
)

/**
 * Manrope usa pesos reforzados para mantener contraste de trazo y lectura,
 * especialmente sobre superficies claras. El refuerzo solo se aplica cuando
 * esa familia está seleccionada; las demás fuentes conservan sus pesos originales.
 */
private fun Typography.conFuente(fuente: FontFamily, reforzarManrope: Boolean = false) = copy(
    displayLarge = displayLarge.copy(fontFamily = fuente, fontWeight = if (reforzarManrope) FontWeight.Bold else displayLarge.fontWeight),
    displayMedium = displayMedium.copy(fontFamily = fuente, fontWeight = if (reforzarManrope) FontWeight.Bold else displayMedium.fontWeight),
    displaySmall = displaySmall.copy(fontFamily = fuente, fontWeight = if (reforzarManrope) FontWeight.Bold else displaySmall.fontWeight),
    headlineLarge = headlineLarge.copy(fontFamily = fuente, fontWeight = if (reforzarManrope) FontWeight.Bold else headlineLarge.fontWeight),
    headlineMedium = headlineMedium.copy(fontFamily = fuente, fontWeight = if (reforzarManrope) FontWeight.Bold else headlineMedium.fontWeight),
    headlineSmall = headlineSmall.copy(fontFamily = fuente, fontWeight = if (reforzarManrope) FontWeight.Bold else headlineSmall.fontWeight),
    titleLarge = titleLarge.copy(fontFamily = fuente, fontWeight = if (reforzarManrope) FontWeight.Bold else titleLarge.fontWeight),
    titleMedium = titleMedium.copy(fontFamily = fuente, fontWeight = if (reforzarManrope) FontWeight.Bold else titleMedium.fontWeight),
    titleSmall = titleSmall.copy(fontFamily = fuente, fontWeight = if (reforzarManrope) FontWeight.Bold else titleSmall.fontWeight),
    bodyLarge = bodyLarge.copy(fontFamily = fuente, fontWeight = if (reforzarManrope) FontWeight.SemiBold else bodyLarge.fontWeight),
    bodyMedium = bodyMedium.copy(fontFamily = fuente, fontWeight = if (reforzarManrope) FontWeight.SemiBold else bodyMedium.fontWeight),
    bodySmall = bodySmall.copy(fontFamily = fuente, fontWeight = if (reforzarManrope) FontWeight.SemiBold else bodySmall.fontWeight),
    labelLarge = labelLarge.copy(fontFamily = fuente, fontWeight = if (reforzarManrope) FontWeight.Bold else labelLarge.fontWeight),
    labelMedium = labelMedium.copy(fontFamily = fuente, fontWeight = if (reforzarManrope) FontWeight.Bold else labelMedium.fontWeight),
    labelSmall = labelSmall.copy(fontFamily = fuente, fontWeight = if (reforzarManrope) FontWeight.Bold else labelSmall.fontWeight)
)


/** Acentos por paleta centralizados para que la interfaz y las pruebas usen los mismos valores. */
internal data class AcentosPaleta(
    val primarioClaro: Color,
    val contenedorClaro: Color,
    val textoContenedorClaro: Color,
    val primarioOscuro: Color,
    val contenedorOscuro: Color,
    val textoContenedorOscuro: Color
)

internal fun textoSobrePrimarioClaro(paleta: String): Color = when (paleta) {
    PALETA_TURQUESA, PALETA_AZUL, PALETA_VIOLETA, PALETA_VERDE -> Color.White
    else -> Color(0xFF111827)
}

internal fun acentosParaPaleta(paleta: String): AcentosPaleta = when (paleta) {
    PALETA_TURQUESA -> AcentosPaleta(
        Color(0xFF087F7B), Color(0xFFC6F1ED), Color(0xFF00201E),
        Color(0xFF80D5CE), Color(0xFF00504C), Color(0xFF9CF2E9)
    )
    PALETA_AZUL -> AcentosPaleta(
        Color(0xFF2864B4), Color(0xFFBFD7FF), Color(0xFF102E57),
        Color(0xFF9FC5FF), Color(0xFF244A78), Color(0xFFD7E7FF)
    )
    PALETA_VIOLETA -> AcentosPaleta(
        Color(0xFF6654E8), Color(0xFFE6E0FF), Color(0xFF21175B),
        Color(0xFFD0C6FF), Color(0xFF40366F), Color(0xFFE9E3FF)
    )
    PALETA_VERDE -> AcentosPaleta(
        Color(0xFF477A39), Color(0xFFD2EAC7), Color(0xFF173B12),
        Color(0xFFB0D99F), Color(0xFF31542A), Color(0xFFE0F3D7)
    )
    else -> AcentosPaleta(
        Color(0xFF24C6D9), Color(0xFFC9F6F8), Color(0xFF062B30),
        Color(0xFF24C6D9), Color(0xFF164B58), Color(0xFFC7F7FA)
    )
}

internal fun esquemaAltoContrasteClaro(base: androidx.compose.material3.ColorScheme) = base.copy(
    primary = Color(0xFF003B50), onPrimary = Color.White,
    primaryContainer = Color(0xFFD6F4FF), onPrimaryContainer = Color(0xFF001D2A),
    secondary = Color(0xFF332477), onSecondary = Color.White,
    onSurface = Color(0xFF000000), onSurfaceVariant = Color(0xFF202020),
    outline = Color(0xFF303030), outlineVariant = Color(0xFF555555)
)

internal fun esquemaAltoContrasteOscuro(base: androidx.compose.material3.ColorScheme) = base.copy(
    primary = Color(0xFF9BEAFF), onPrimary = Color(0xFF00131B),
    primaryContainer = Color(0xFF164B60), onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFFD0C6FF), onSecondary = Color(0xFF17102F),
    onSurface = Color(0xFFFFFFFF), onSurfaceVariant = Color(0xFFE5E5E5),
    outline = Color(0xFFE0E0E0), outlineVariant = Color(0xFFBDBDBD)
)

/** Tema configurable. Las preferencias se guardan fuera de la base de datos contable. */
@Composable
@Suppress("DEPRECATION")
fun ContaMovilTheme(content: @Composable () -> Unit) {
    val config = AparienciaPreferencias.config
    val oscuro = when (config.tema) {
        TEMA_CLARO -> false
        TEMA_OSCURO -> true
        else -> isSystemInDarkTheme()
    }
    val acentos = acentosParaPaleta(config.paleta)
    val paletaClara = ContaMovilLightColors.copy(
        primary = acentos.primarioClaro,
        onPrimary = textoSobrePrimarioClaro(config.paleta),
        primaryContainer = acentos.contenedorClaro,
        onPrimaryContainer = acentos.textoContenedorClaro,
        surfaceTint = acentos.primarioClaro
    )
    val paletaOscura = ContaMovilDarkColors.copy(
        primary = acentos.primarioOscuro,
        primaryContainer = acentos.contenedorOscuro,
        onPrimaryContainer = acentos.textoContenedorOscuro,
        surfaceTint = acentos.primarioOscuro
    )
    val coloresClaros = if (config.perfil == PERFIL_ALTO_CONTRASTE) {
        esquemaAltoContrasteClaro(paletaClara)
    } else paletaClara
    val coloresOscuros = if (config.perfil == PERFIL_ALTO_CONTRASTE) {
        esquemaAltoContrasteOscuro(paletaOscura)
    } else paletaOscura
    val fuente = when (config.familiaFuente) {
        FUENTE_MANROPE -> Manrope
        FUENTE_GOOGLE_SANS_FLEX -> GoogleSansFlex
        FUENTE_INTER -> Inter
        FUENTE_SOURCE_SANS_PRO -> SourceSansPro
        FUENTE_SERIF -> FontFamily.Serif
        FUENTE_MONO -> FontFamily.Monospace
        else -> FontFamily.SansSerif
    }
    val escala = when (config.escalaTexto) {
        "muy_pequeno" -> 0.85f
        "pequeno" -> 0.93f
        "grande" -> 1.12f
        "muy_grande" -> 1.25f
        else -> 1.0f
    }
    val density = LocalDensity.current
    val escalaEspaciado = escalaEspaciadoParaDensidad(config.densidad)
    val esquemaColores = if (oscuro) coloresOscuros else coloresClaros
    val view = LocalView.current
    SideEffect {
        val activity = view.context.buscarActivity()
        activity?.window?.let { window ->
            window.statusBarColor = esquemaColores.background.toArgb()
            window.navigationBarColor = esquemaColores.surface.toArgb()
            window.decorView.systemUiVisibility = if (oscuro) 0 else (
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            )
        }
    }
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale * escala),
        LocalContaMovilSpacingScale provides escalaEspaciado
    ) {
        val coloresRikka = RikkaColors(
            background = esquemaColores.background,
            onBackground = esquemaColores.onBackground,
            surface = esquemaColores.surface,
            onSurface = esquemaColores.onSurface,
            primary = esquemaColores.primary,
            onPrimary = esquemaColores.onPrimary,
            secondary = esquemaColores.secondary,
            onSecondary = esquemaColores.onSecondary,
            muted = esquemaColores.surfaceVariant,
            onMuted = esquemaColores.onSurfaceVariant,
            destructive = esquemaColores.error,
            onDestructive = esquemaColores.onError,
            warning = esquemaColores.tertiary,
            onWarning = esquemaColores.onTertiary,
            success = Color(0xFF22C55E),
            onSuccess = Color(0xFF052E16),
            border = esquemaColores.outlineVariant,
            ring = esquemaColores.primary,
            inverseSurface = esquemaColores.inverseSurface,
            onInverseSurface = esquemaColores.inverseOnSurface,
            primaryTinted = esquemaColores.primaryContainer,
            onPrimaryTinted = esquemaColores.onPrimaryContainer,
            destructiveTinted = esquemaColores.errorContainer,
            onDestructiveTinted = esquemaColores.onErrorContainer
        )
        zed.rainxch.rikkaui.foundation.RikkaTheme(
            colors = coloresRikka,
            preset = RikkaStylePreset.Default,
            typography = rikkaTypography(fontFamily = fuente)
        ) {
            ProvideIconPack(TablerPack.Outline) {
                MaterialTheme(
                    colorScheme = esquemaColores,
                    typography = ContaMovilTypography.conFuente(
                        fuente = fuente,
                        reforzarManrope = config.familiaFuente == FUENTE_MANROPE
                    ),
                    shapes = ContaMovilShapes,
                    content = content
                )
            }
        }
    }
}


/** Familia tipográfica compartida con las muestras de la pantalla de Apariencia. */
fun fuentePrevisualizacion(id: String): FontFamily = when (id) {
    FUENTE_MANROPE -> Manrope
    FUENTE_GOOGLE_SANS_FLEX -> GoogleSansFlex
    FUENTE_INTER -> Inter
    FUENTE_SOURCE_SANS_PRO -> SourceSansPro
    FUENTE_SERIF -> FontFamily.Serif
    FUENTE_MONO -> FontFamily.Monospace
    else -> FontFamily.SansSerif
}
