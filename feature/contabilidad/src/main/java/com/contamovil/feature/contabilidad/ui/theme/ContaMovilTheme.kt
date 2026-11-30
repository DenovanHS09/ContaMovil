package com.contamovil.feature.contabilidad.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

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

private val ContaMovilTypography = Typography()

/** Tema claro/oscuro sincronizado con la preferencia del sistema Android. */
@Composable
fun ContaMovilTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) ContaMovilDarkColors else ContaMovilLightColors,
        typography = ContaMovilTypography,
        shapes = ContaMovilShapes,
        content = content
    )
}
