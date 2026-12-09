package com.contamovil.feature.contabilidad.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Iconografía vectorial propia de ContaMovil. Se dibuja en una cuadrícula 24x24,
 * con trazos redondeados y sin depender de glifos Unicode ni de fuentes externas.
 */
@Composable
fun ContaMovilIcon(
    name: String,
    modifier: Modifier = Modifier.size(24.dp),
    tint: Color,
    secondaryTint: Color = MaterialTheme.colorScheme.secondary,
    contentDescription: String? = null,
    strokeWidth: Dp = 1.8.dp
) {
    Canvas(
        modifier = modifier.then(
            if (contentDescription != null) Modifier.semantics {
                this.contentDescription = contentDescription
            } else Modifier
        )
    ) {
        val factor = size.minDimension / 24f
        val sw = strokeWidth.toPx() / factor
        val c = tint
        val accent = secondaryTint
        fun accentLine(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(accent, Offset(x1, y1), Offset(x2, y2), sw, cap = StrokeCap.Round)
        fun accentCircle(x: Float, y: Float, r: Float) =
            drawCircle(accent, r, Offset(x, y), style = Stroke(sw))
        fun accentRect(l: Float, t: Float, r: Float, b: Float, radius: Float = 2f) =
            drawRoundRect(accent, Offset(l, t), Size(r-l, b-t), androidx.compose.ui.geometry.CornerRadius(radius), style = Stroke(sw))
        fun accentPath(vararg points: Float) {
            val p = Path().apply {
                moveTo(points[0], points[1])
                var i = 2
                while (i < points.size) { lineTo(points[i], points[i+1]); i += 2 }
            }
            drawPath(p, accent, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(c, Offset(x1, y1), Offset(x2, y2), sw, cap = StrokeCap.Round)
        fun circle(x: Float, y: Float, r: Float) =
            drawCircle(c, r, Offset(x, y), style = Stroke(sw))
        fun rect(l: Float, t: Float, r: Float, b: Float, radius: Float = 2f) =
            drawRoundRect(c, Offset(l, t), Size(r-l, b-t), androidx.compose.ui.geometry.CornerRadius(radius), style = Stroke(sw))
        fun path(vararg points: Float) {
            val p = Path().apply {
                moveTo(points[0], points[1])
                var i = 2
                while (i < points.size) { lineTo(points[i], points[i+1]); i += 2 }
            }
            drawPath(p, c, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        scale(factor, factor, pivot = Offset.Zero) {
            when (name) {
                "accounting" -> {
                    rect(4f, 2.8f, 20f, 21.2f, 2f); line(8f, 7f, 16f, 7f)
                    line(8f, 11f, 10f, 11f); line(13f, 11f, 16f, 11f)
                    line(8f, 15f, 10f, 15f); line(13f, 15f, 16f, 15f)
                    line(8f, 18.5f, 16f, 18.5f); accentLine(8f, 7f, 16f, 7f)
                }
                "inventory" -> {
                    path(3f,8f,12f,3f,21f,8f,12f,13f,3f,8f); path(3f,8f,3f,18f,12f,23f,21f,18f,21f,8f)
                    line(12f,13f,12f,23f); line(7.5f,5.5f,16.5f,10.5f); accentPath(3f,8f,12f,3f,21f,8f)
                }
                "people" -> {
                    circle(9f,8f,3.2f); circle(17f,9f,2.5f)
                    path(2.8f,20f,3.5f,17f,6f,14.8f,12f,14.8f,14.5f,17f,15.2f,20f)
                    path(14.5f,15f,18f,14.8f,20.5f,17f,21.2f,20f); accentCircle(17f,9f,2.5f)
                }
                "payments" -> {
                    path(4f,7f,18f,7f,15f,4f); line(18f,7f,15f,10f)
                    path(20f,17f,6f,17f,9f,14f); line(6f,17f,9f,20f); accentPath(4f,7f,18f,7f,15f,4f)
                }
                "invoice" -> {
                    path(6f,2.8f,16f,2.8f,19f,5.8f,19f,21f,16f,19f,13f,21f,10f,19f,7f,21f,5f,19f,5f,4f,6f,2.8f)
                    line(8.5f,9f,15.5f,9f); line(8.5f,13f,15.5f,13f); line(8.5f,17f,13f,17f); accentLine(8.5f,13f,15.5f,13f)
                }
                "factory" -> {
                    path(3f,21f,3f,11f,9f,14f,9f,10f,15f,13f,15f,8f,21f,11f,21f,21f,3f,21f)
                    rect(6f,16f,8f,18f,0.4f); rect(11f,16f,13f,18f,0.4f); rect(17f,16f,19f,18f,0.4f)
                    line(18f,8f,18f,4f); accentPath(15f,8f,21f,11f,21f,21f)
                }
                "assets" -> {
                    path(4f,21f,4f,5f,8f,3f,20f,3f,20f,21f,4f,21f)
                    line(8f,7f,16f,7f); line(8f,11f,16f,11f); line(8f,15f,13f,15f)
                    circle(17f,18f,2.2f); accentCircle(17f,18f,2.2f)
                }
                "analytics" -> {
                    line(3f,21f,21f,21f); line(3f,21f,3f,4f)
                    rect(6f,13f,9f,20f,0.5f); rect(11f,9f,14f,20f,0.5f); rect(16f,5f,19f,20f,0.5f); accentRect(11f,9f,14f,20f,0.5f)
                }
                "company" -> {
                    rect(4f,3f,20f,21f,2f); rect(8f,7f,11f,10f,0.3f)
                    rect(13f,7f,16f,10f,0.3f); rect(8f,13f,11f,16f,0.3f)
                    rect(13f,13f,16f,16f,0.3f); line(10f,21f,10f,18f); line(14f,21f,14f,18f); accentRect(13f,7f,16f,10f,0.3f)
                }
                "palette" -> {
                    circle(12f,12f,9f); circle(8f,9f,1f); circle(13f,6.5f,1f)
                    circle(17f,10f,1f); path(12f,21f,12f,18f,14f,16f,17f,16f); accentCircle(13f,6.5f,1f)
                }
                "refresh" -> {
                    path(20f,8f,20f,3f,15f,3f); path(19f,7f,16f,5f,12f,4f,7f,6f,4f,11f,4f,16f,7f,20f,12f,21f,17f,19f,19f,16f); accentPath(20f,8f,20f,3f,15f,3f)
                }
                "backup" -> {
                    rect(3f,5f,21f,20f,2f); path(8f,11f,12f,7f,16f,11f); line(12f,7f,12f,16f)
                    line(8f,16f,8f,17f); line(16f,16f,16f,17f); accentPath(8f,11f,12f,7f,16f,11f)
                }
                "info" -> {
                    circle(12f,12f,9f); circle(12f,7.2f,0.8f); line(12f,11f,12f,17f); accentLine(12f,11f,12f,17f)
                }
                "settings" -> {
                    circle(12f,12f,3.2f); circle(12f,12f,8f); accentCircle(12f,12f,3.2f)
                    for (a in 0 until 8) {
                        val angle = a * (Math.PI / 4.0)
                        val x1 = 12f + kotlin.math.cos(angle).toFloat() * 9f
                        val y1 = 12f + kotlin.math.sin(angle).toFloat() * 9f
                        val x2 = 12f + kotlin.math.cos(angle).toFloat() * 10.5f
                        val y2 = 12f + kotlin.math.sin(angle).toFloat() * 10.5f
                        line(x1,y1,x2,y2)
                    }
                }
                "calendar" -> {
                    rect(3f,5f,21f,21f,2f); line(3f,9f,21f,9f); accentLine(3f,9f,21f,9f)
                    line(8f,3f,8f,7f); line(16f,3f,16f,7f)
                    circle(8f,13f,0.7f); circle(12f,13f,0.7f); circle(16f,13f,0.7f)
                    circle(8f,17f,0.7f); circle(12f,17f,0.7f)
                }
                "chevron-right" -> { path(9f,5f,16f,12f,9f,19f); accentPath(9f,5f,16f,12f,9f,19f) }
                "quantum" -> {
                    rect(2.5f, 2.5f, 10.5f, 10.5f, 2f)
                    accentRect(13.5f, 2.5f, 21.5f, 10.5f, 2f)
                    rect(8f, 13.5f, 16f, 21.5f, 2f)
                    line(10.5f, 6.5f, 13.5f, 6.5f)
                    accentLine(8f, 10.5f, 10f, 13.5f)
                    accentLine(16f, 13.5f, 18f, 10.5f)
                }
                "add" -> {
                    circle(12f, 12f, 8.5f); line(12f, 7f, 12f, 17f); line(7f, 12f, 17f, 12f)
                    accentLine(12f, 7f, 12f, 12f)
                }
                "delete" -> {
                    rect(5f, 7f, 19f, 21f, 1.5f); line(3f, 5f, 21f, 5f)
                    line(9f, 3f, 15f, 3f); line(9f, 10f, 9f, 18f); line(15f, 10f, 15f, 18f)
                    accentLine(9f, 10f, 9f, 18f)
                }
                "close" -> {
                    circle(12f, 12f, 9f); line(8f, 8f, 16f, 16f); line(16f, 8f, 8f, 16f)
                    accentLine(8f, 8f, 12f, 12f)
                }
                "back" -> {
                    path(14f,5f,7f,12f,14f,19f); line(7.5f,12f,21f,12f); accentPath(14f,5f,7f,12f,14f,19f)
                }
            }
        }
    }
}
