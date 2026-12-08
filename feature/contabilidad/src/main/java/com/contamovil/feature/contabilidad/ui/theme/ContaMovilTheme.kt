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

private tailrec fun Context.buscarActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.buscarActivity()
    else -> null
}

/** Paleta oficial de ContaMovil. Mantener los colores de producto centralizados aquí. */
private val ContaMovilLightColors = lightColorScheme(
    primary = Color(0xFF087F7B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC6F1ED),
    onPrimaryContainer = Color(0xFF00201E),
    secondary = Color(0xFF183653),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD7E7F8),
    onSecondaryContainer = Color(0xFF102A43),
    tertiary = Color(0xFF9A6500),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDEA6),
    onTertiaryContainer = Color(0xFF2D1B00),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF4F7F8),
    onBackground = Color(0xFF17232D),
    surface = Color(0xFFFFFEFF),
    onSurface = Color(0xFF17232D),
    surfaceVariant = Color(0xFFE6ECEF),
    onSurfaceVariant = Color(0xFF4B5D68),
    outline = Color(0xFF7B8B94),
    outlineVariant = Color(0xFFC5D0D5),
    inverseSurface = Color(0xFF29343B),
    inverseOnSurface = Color(0xFFECF1F3),
    inversePrimary = Color(0xFF80D5CE),
    surfaceTint = Color(0xFF087F7B)
)

private val ContaMovilDarkColors = darkColorScheme(
    primary = Color(0xFF80D5CE),
    onPrimary = Color(0xFF003735),
    primaryContainer = Color(0xFF00504C),
    onPrimaryContainer = Color(0xFF9CF2E9),
    secondary = Color(0xFFB7CBE0),
    onSecondary = Color(0xFF21384F),
    secondaryContainer = Color(0xFF354D65),
    onSecondaryContainer = Color(0xFFD7E7F8),
    tertiary = Color(0xFFFFB95C),
    onTertiary = Color(0xFF4F2E00),
    tertiaryContainer = Color(0xFF704400),
    onTertiaryContainer = Color(0xFFFFDEA6),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF10191F),
    onBackground = Color(0xFFE0E8EC),
    surface = Color(0xFF172229),
    onSurface = Color(0xFFE0E8EC),
    surfaceVariant = Color(0xFF34434B),
    onSurfaceVariant = Color(0xFFC0CDD3),
    outline = Color(0xFF8999A1),
    outlineVariant = Color(0xFF45545C),
    inverseSurface = Color(0xFFE0E8EC),
    inverseOnSurface = Color(0xFF29343B),
    inversePrimary = Color(0xFF006A66),
    surfaceTint = Color(0xFF80D5CE)
)

private val ContaMovilShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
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

private fun Typography.conFuente(fuente: FontFamily) = copy(
    displayLarge = displayLarge.copy(fontFamily = fuente),
    displayMedium = displayMedium.copy(fontFamily = fuente),
    displaySmall = displaySmall.copy(fontFamily = fuente),
    headlineLarge = headlineLarge.copy(fontFamily = fuente),
    headlineMedium = headlineMedium.copy(fontFamily = fuente),
    headlineSmall = headlineSmall.copy(fontFamily = fuente),
    titleLarge = titleLarge.copy(fontFamily = fuente),
    titleMedium = titleMedium.copy(fontFamily = fuente),
    titleSmall = titleSmall.copy(fontFamily = fuente),
    bodyLarge = bodyLarge.copy(fontFamily = fuente),
    bodyMedium = bodyMedium.copy(fontFamily = fuente),
    bodySmall = bodySmall.copy(fontFamily = fuente),
    labelLarge = labelLarge.copy(fontFamily = fuente),
    labelMedium = labelMedium.copy(fontFamily = fuente),
    labelSmall = labelSmall.copy(fontFamily = fuente)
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
    val acento = when (config.paleta) {
        PALETA_AZUL -> Triple(Color(0xFF2864B4), Color(0xFFBFD7FF), Color(0xFF102E57))
        PALETA_VIOLETA -> Triple(Color(0xFF7250A8), Color(0xFFE5D5FF), Color(0xFF32165C))
        PALETA_VERDE -> Triple(Color(0xFF477A39), Color(0xFFD2EAC7), Color(0xFF173B12))
        else -> Triple(Color(0xFF087F7B), Color(0xFFC6F1ED), Color(0xFF00201E))
    }
    val paletaClara = ContaMovilLightColors.copy(primary = acento.first, primaryContainer = acento.second, onPrimaryContainer = acento.third, surfaceTint = acento.first)
    val acentoOscuro = when (config.paleta) {
        PALETA_AZUL -> Triple(Color(0xFF9FC5FF), Color(0xFF244A78), Color(0xFFD7E7FF))
        PALETA_VIOLETA -> Triple(Color(0xFFD0B7FF), Color(0xFF503A73), Color(0xFFF0E7FF))
        PALETA_VERDE -> Triple(Color(0xFFB0D99F), Color(0xFF31542A), Color(0xFFE0F3D7))
        else -> Triple(Color(0xFF80D5CE), Color(0xFF00504C), Color(0xFF9CF2E9))
    }
    val paletaOscura = ContaMovilDarkColors.copy(
        primary = acentoOscuro.first,
        primaryContainer = acentoOscuro.second,
        onPrimaryContainer = acentoOscuro.third,
        surfaceTint = acentoOscuro.first
    )
    val fuente = when (config.familiaFuente) {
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
    val view = LocalView.current
    SideEffect {
        val activity = view.context.buscarActivity()
        activity?.window?.let { window ->
            window.statusBarColor = (if (oscuro) ContaMovilDarkColors.background else ContaMovilLightColors.background).toArgb()
            window.navigationBarColor = (if (oscuro) ContaMovilDarkColors.surface else ContaMovilLightColors.surface).toArgb()
            window.decorView.systemUiVisibility = if (oscuro) 0 else (
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            )
        }
    }
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale * escala)
    ) {
        MaterialTheme(
            colorScheme = if (oscuro) paletaOscura else paletaClara,
            typography = ContaMovilTypography.conFuente(fuente),
            shapes = ContaMovilShapes,
            content = content
        )
    }
}


/** Familia tipográfica compartida con las muestras de la pantalla de Apariencia. */
fun fuentePrevisualizacion(id: String): FontFamily = when (id) {
    FUENTE_GOOGLE_SANS_FLEX -> GoogleSansFlex
    FUENTE_INTER -> Inter
    FUENTE_SOURCE_SANS_PRO -> SourceSansPro
    FUENTE_SERIF -> FontFamily.Serif
    FUENTE_MONO -> FontFamily.Monospace
    else -> FontFamily.SansSerif
}
