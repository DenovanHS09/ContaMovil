package com.contamovil.feature.contabilidad.ui

import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.Alignment
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import zed.rainxch.rikkaui.components.ui.card.Card as RikkaCard
import zed.rainxch.rikkaui.components.ui.card.CardAnimation
import zed.rainxch.rikkaui.components.ui.card.CardVariant

val LocalContaMovilSpacingScale = staticCompositionLocalOf { 1f }

/** Encabezado reutilizable para las pantallas principales y sus subsecciones. */
@Composable
fun ContaMovilScreenHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    val spacingScale = LocalContaMovilSpacingScale.current
    Column(modifier = modifier.semantics { heading() }, verticalArrangement = Arrangement.spacedBy(4.dp * spacingScale)) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Título de sección con texto auxiliar opcional, usado para mantener jerarquía tipográfica. */
@Composable
fun ContaMovilSectionHeader(
    title: String,
    supportingText: String? = null,
    modifier: Modifier = Modifier
) {
    val spacingScale = LocalContaMovilSpacingScale.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.semantics { heading() }, verticalArrangement = Arrangement.spacedBy(2.dp * spacingScale)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            if (!supportingText.isNullOrBlank()) {
                Text(
                    text = supportingText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Superficie interactiva RikkaUI para accesos y opciones de menú Quantum. */
@Composable
fun ContaMovilActionCard(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    RikkaCard(
        modifier = modifier.clip(shape).clickable(onClick = onClick),
        variant = CardVariant.Elevated,
        animation = CardAnimation.None,
        elevation = 0.dp
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = shape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        ) {
            content()
        }
    }
}

/** Superficie RikkaUI neutra para filas y tarjetas cuyo contenido controla su propio espaciado. */
@Composable
fun ContaMovilSurfaceCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    RikkaCard(
        modifier = modifier.fillMaxWidth().clip(shape),
        variant = CardVariant.Elevated,
        animation = CardAnimation.None,
        elevation = 0.dp
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = shape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        ) {
            content()
        }
    }
}

/** Tarjeta base para información, estados y resúmenes contables. */
@Composable
fun ContaMovilInfoCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val spacingScale = LocalContaMovilSpacingScale.current
    val shape = RoundedCornerShape(14.dp)
    RikkaCard(
        modifier = modifier.fillMaxWidth().clip(shape),
        variant = CardVariant.Elevated,
        animation = CardAnimation.None,
        elevation = 0.dp
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = shape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        ) {
            Column(
                Modifier.padding(12.dp * spacingScale),
                verticalArrangement = Arrangement.spacedBy(4.dp * spacingScale)
            ) {
                content()
            }
        }
    }
}


/**
 * Adaptador de tarjetas de pantalla: conserva colores, forma, borde y acciones
 * de las llamadas existentes, usando RikkaUI como superficie base.
 */
@Composable
fun ContaMovilRikkaCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(14.dp),
    colors: androidx.compose.material3.CardColors = androidx.compose.material3.CardDefaults.cardColors(),
    elevation: androidx.compose.material3.CardElevation = androidx.compose.material3.CardDefaults.cardElevation(defaultElevation = 0.dp),
    border: BorderStroke? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val interactiveModifier = if (onClick != null) {
        modifier.clickable(enabled = enabled, onClick = onClick)
    } else modifier
    RikkaCard(
        modifier = interactiveModifier.clip(shape),
        variant = CardVariant.Elevated,
        animation = CardAnimation.None,
        elevation = 0.dp
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = shape,
            color = colors.containerColor,
            contentColor = colors.contentColor,
            border = border ?: BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        ) {
            Column(content = content)
        }
    }
}

/** Variante delineada para paneles que necesitan separar visualmente su contenido. */
@Composable
fun ContaMovilRikkaOutlinedCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    colors: androidx.compose.material3.CardColors = androidx.compose.material3.CardDefaults.outlinedCardColors(),
    border: BorderStroke = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    ContaMovilRikkaCard(
        modifier = modifier,
        shape = shape,
        colors = colors,
        border = border,
        content = content
    )
}


/** Etiqueta compacta para estados informativos; no sustituye mensajes de error accesibles. */
@Composable
fun ContaMovilStatusLabel(
    text: String,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false
) {
    val spacingScale = LocalContaMovilSpacingScale.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = if (emphasized) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceVariant
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp * spacingScale, vertical = 4.dp * spacingScale),
            style = MaterialTheme.typography.labelMedium,
            color = if (emphasized) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}


/**
 * Estado vacío compartido para listas y consultas sin resultados.
 * Mantiene una jerarquía accesible y coherente con las superficies Quantum.
 */
@Composable
fun ContaMovilEmptyState(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    icon: String = "document"
) {
    val spacingScale = LocalContaMovilSpacingScale.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp * spacingScale),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp * spacingScale)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                ContaMovilIcon(
                    icon,
                    // El modificador debe imponer un tamaño finito: sin él,
                    // BoxWithConstraints recibe todo el ancho disponible y
                    // convierte el icono del estado vacío en una ilustración gigante.
                    modifier = Modifier.padding(8.dp).size(40.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    secondaryTint = MaterialTheme.colorScheme.secondary,
                    contentDescription = null
                )
            }
            Text(
                text = title,
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}


/**
 * Diálogo común de ContaMovil. Conserva las acciones y el comportamiento de
 * Material 3, aplicando una superficie y una geometría Quantum coherentes.
 */
@Composable
fun ContaMovilDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable () -> Unit = {},
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    shape: Shape = RoundedCornerShape(16.dp),
    containerColor: Color = MaterialTheme.colorScheme.surface,
    iconContentColor: Color = MaterialTheme.colorScheme.primary,
    titleContentColor: Color = MaterialTheme.colorScheme.onSurface,
    textContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    tonalElevation: Dp = 0.dp,
    properties: DialogProperties = DialogProperties()
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        modifier = modifier,
        dismissButton = dismissButton,
        icon = icon,
        title = title,
        text = text,
        shape = shape,
        containerColor = containerColor,
        iconContentColor = iconContentColor,
        titleContentColor = titleContentColor,
        textContentColor = textContentColor,
        tonalElevation = tonalElevation,
        properties = properties
    )
}
