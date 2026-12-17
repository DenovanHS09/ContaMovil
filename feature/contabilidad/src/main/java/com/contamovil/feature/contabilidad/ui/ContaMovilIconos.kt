package com.contamovil.feature.contabilidad.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import zed.rainxch.rikkaicons.core.AppIcon
import zed.rainxch.rikkaicons.core.DecorativeAppIcon
import zed.rainxch.rikkaicons.core.IconToken
import zed.rainxch.rikkaicons.pack.tabler.TablerPack
import zed.rainxch.rikkaicons.tokens.*

/**
 * Fachada semántica de iconografía ContaMovil.
 *
 * Toda la aplicación utiliza tokens estables y el pack Tabler oficial.
 * El tratamiento híbrido superpone una silueta Filled tenue en violeta/cian
 * bajo el contorno Outline, manteniendo contraste, legibilidad y accesibilidad.
 */
internal fun tokenContaMovilIcon(name: String): IconToken = when (name) {
    "accounting" -> IconToken("calculator")
    "inventory" -> RikkaIcons.Package
    "people" -> RikkaIcons.Users
    "payments" -> RikkaIcons.CreditCard
    "invoice" -> IconToken("file-invoice")
    "factory" -> IconToken("building-factory")
    "company" -> IconToken("building")
    "warehouse" -> IconToken("building-warehouse")
    "assets" -> IconToken("briefcase")
    "analytics" -> IconToken("chart-bar")
    "palette" -> RikkaIcons.Sliders
    "refresh" -> RikkaIcons.Refresh
    "backup" -> RikkaIcons.Database
    "info" -> RikkaIcons.Info
    "settings" -> RikkaIcons.Settings
    "calendar" -> RikkaIcons.Calendar
    "chevron-right" -> RikkaIcons.ChevronRight
    "quantum" -> RikkaIcons.Layers
    "add" -> RikkaIcons.Plus
    "delete" -> RikkaIcons.Trash
    "close" -> RikkaIcons.X
    "back" -> RikkaIcons.ArrowLeft
    "search" -> RikkaIcons.Search
    "filter" -> RikkaIcons.Filter
    "edit" -> RikkaIcons.Edit
    "save" -> RikkaIcons.Save
    "download" -> RikkaIcons.Download
    "upload" -> RikkaIcons.Upload
    "folder" -> RikkaIcons.Folder
    "document" -> RikkaIcons.FileText
    "receipt" -> RikkaIcons.Receipt
    "menu" -> RikkaIcons.Menu
    "grip-vertical" -> IconToken("grip-vertical")
    else -> RikkaIcons.Grid
}

/**
 * Sustituto compatible con las llamadas existentes. Conserva los nombres
 * semánticos ya utilizados por las pantallas y evita redibujar iconos a mano.
 */
@Composable
@Suppress("UNUSED_PARAMETER")
fun ContaMovilIcon(
    name: String,
    modifier: Modifier = Modifier.size(24.dp),
    tint: Color,
    secondaryTint: Color = MaterialTheme.colorScheme.secondary,
    contentDescription: String? = null,
    strokeWidth: Dp = 1.8.dp
) {
    val token = tokenContaMovilIcon(name)
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val iconSize = minOf(maxWidth, maxHeight, 48.dp)
        DecorativeAppIcon(
            token = token,
            modifier = Modifier.offset(x = 0.35.dp, y = 0.35.dp),
            tint = secondaryTint.copy(alpha = 0.24f),
            size = iconSize,
            pack = TablerPack.Filled
        )
        if (contentDescription.isNullOrBlank()) {
            DecorativeAppIcon(
                token = token,
                tint = tint,
                size = iconSize,
                pack = TablerPack.Outline
            )
        } else {
            AppIcon(
                token = token,
                contentDescription = contentDescription,
                tint = tint,
                size = iconSize,
                pack = TablerPack.Outline
            )
        }
    }
}
