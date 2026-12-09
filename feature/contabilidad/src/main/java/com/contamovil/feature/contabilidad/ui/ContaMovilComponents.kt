package com.contamovil.feature.contabilidad.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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

/** Tarjeta base para información, estados y resúmenes contables. */
@Composable
fun ContaMovilInfoCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val spacingScale = LocalContaMovilSpacingScale.current
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(16.dp * spacingScale), verticalArrangement = Arrangement.spacedBy(6.dp * spacingScale)) {
            content()
        }
    }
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
            modifier = Modifier.padding(horizontal = 10.dp * spacingScale, vertical = 5.dp * spacingScale),
            style = MaterialTheme.typography.labelMedium,
            color = if (emphasized) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
