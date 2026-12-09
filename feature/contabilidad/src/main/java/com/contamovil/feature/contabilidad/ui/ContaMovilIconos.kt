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
        fun accentLine(x1: Float, y1: Float, x2: Float, y2: Float) {
            drawLine(Color(0xFF101B35).copy(alpha = 0.58f), Offset(x1 + 0.75f, y1 + 0.75f), Offset(x2 + 0.75f, y2 + 0.75f), sw + 1.0f, cap = StrokeCap.Round)
            drawLine(accent.copy(alpha = 0.78f), Offset(x1, y1), Offset(x2, y2), sw + 0.35f, cap = StrokeCap.Round)
            drawLine(accent, Offset(x1 - 0.18f, y1 - 0.18f), Offset(x2 - 0.18f, y2 - 0.18f), sw * 0.38f, cap = StrokeCap.Round)
        }
        fun accentCircle(x: Float, y: Float, r: Float) {
            drawCircle(Color(0xFF101B35).copy(alpha = 0.55f), r, Offset(x + 0.7f, y + 0.8f), style = Stroke(sw + 0.9f))
            drawCircle(accent.copy(alpha = 0.78f), r, Offset(x, y), style = Stroke(sw + 0.3f))
            drawCircle(accent, r, Offset(x - 0.15f, y - 0.15f), style = Stroke(sw * 0.42f))
        }
        fun accentRect(l: Float, t: Float, r: Float, b: Float, radius: Float = 2f) {
            drawRoundRect(Color(0xFF101B35).copy(alpha = 0.55f), Offset(l + 0.7f, t + 0.8f), Size(r-l, b-t), androidx.compose.ui.geometry.CornerRadius(radius), style = Stroke(sw + 0.9f))
            drawRoundRect(accent.copy(alpha = 0.78f), Offset(l, t), Size(r-l, b-t), androidx.compose.ui.geometry.CornerRadius(radius), style = Stroke(sw + 0.3f))
            drawRoundRect(accent, Offset(l - 0.15f, t - 0.15f), Size(r-l, b-t), androidx.compose.ui.geometry.CornerRadius(radius), style = Stroke(sw * 0.42f))
        }
        fun accentPath(vararg points: Float) {
            val shadow = Path().apply {
                moveTo(points[0] + 0.75f, points[1] + 0.8f)
                var i = 2
                while (i < points.size) { lineTo(points[i] + 0.75f, points[i+1] + 0.8f); i += 2 }
            }
            val p = Path().apply {
                moveTo(points[0], points[1])
                var i = 2
                while (i < points.size) { lineTo(points[i], points[i+1]); i += 2 }
            }
            drawPath(shadow, Color(0xFF101B35).copy(alpha = 0.58f), style = Stroke(sw + 1.0f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(p, accent.copy(alpha = 0.78f), style = Stroke(sw + 0.35f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(p, accent, style = Stroke(sw * 0.42f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) {
            drawLine(Color(0xFF101B35).copy(alpha = 0.58f), Offset(x1 + 0.75f, y1 + 0.8f), Offset(x2 + 0.75f, y2 + 0.8f), sw + 1.0f, cap = StrokeCap.Round)
            drawLine(c.copy(alpha = 0.88f), Offset(x1, y1), Offset(x2, y2), sw + 0.35f, cap = StrokeCap.Round)
            drawLine(c, Offset(x1 - 0.15f, y1 - 0.15f), Offset(x2 - 0.15f, y2 - 0.15f), sw * 0.42f, cap = StrokeCap.Round)
        }
        fun circle(x: Float, y: Float, r: Float) {
            drawCircle(Color(0xFF101B35).copy(alpha = 0.58f), r, Offset(x + 0.75f, y + 0.8f), style = Stroke(sw + 1.0f))
            drawCircle(c.copy(alpha = 0.88f), r, Offset(x, y), style = Stroke(sw + 0.35f))
            drawCircle(c, r, Offset(x - 0.15f, y - 0.15f), style = Stroke(sw * 0.42f))
        }
        fun rect(l: Float, t: Float, r: Float, b: Float, radius: Float = 2f) {
            drawRoundRect(Color(0xFF101B35).copy(alpha = 0.58f), Offset(l + 0.75f, t + 0.8f), Size(r-l, b-t), androidx.compose.ui.geometry.CornerRadius(radius), style = Stroke(sw + 1.0f))
            drawRoundRect(c.copy(alpha = 0.88f), Offset(l, t), Size(r-l, b-t), androidx.compose.ui.geometry.CornerRadius(radius), style = Stroke(sw + 0.35f))
            drawRoundRect(c, Offset(l - 0.15f, t - 0.15f), Size(r-l, b-t), androidx.compose.ui.geometry.CornerRadius(radius), style = Stroke(sw * 0.42f))
        }
        fun path(vararg points: Float) {
            val shadow = Path().apply {
                moveTo(points[0] + 0.75f, points[1] + 0.8f)
                var i = 2
                while (i < points.size) { lineTo(points[i] + 0.75f, points[i+1] + 0.8f); i += 2 }
            }
            val p = Path().apply {
                moveTo(points[0], points[1])
                var i = 2
                while (i < points.size) { lineTo(points[i], points[i+1]); i += 2 }
            }
            drawPath(shadow, Color(0xFF101B35).copy(alpha = 0.58f), style = Stroke(sw + 1.0f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(p, c.copy(alpha = 0.88f), style = Stroke(sw + 0.35f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(p, c, style = Stroke(sw * 0.42f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        fun cube(cx: Float, cy: Float, r: Float) {
            val top = Path().apply { moveTo(cx,cy-r); lineTo(cx+r,cy-r/2); lineTo(cx,cy); lineTo(cx-r,cy-r/2); close() }
            val left = Path().apply { moveTo(cx-r,cy-r/2); lineTo(cx,cy); lineTo(cx,cy+r); lineTo(cx-r,cy+r/2); close() }
            val right = Path().apply { moveTo(cx+r,cy-r/2); lineTo(cx,cy); lineTo(cx,cy+r); lineTo(cx+r,cy+r/2); close() }
            drawPath(top, accent.copy(alpha = 0.30f)); drawPath(left, c.copy(alpha = 0.22f)); drawPath(right, accent.copy(alpha = 0.18f))
            drawPath(top, accent, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(left, c, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(right, accent, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }

        scale(factor, factor, pivot = Offset.Zero) {
            when (name) {
                "accounting" -> { cube(12f,8f,5f); path(5f,15f,19f,15f,19f,21f,5f,21f,5f,15f); line(8f,18f,16f,18f) }
                "inventory" -> { cube(12f,11f,8f) }
                "people" -> {
                    circle(9f,8f,3.2f); circle(17f,9f,2.5f)
                    path(2.8f,20f,3.5f,17f,6f,14.8f,12f,14.8f,14.5f,17f,15.2f,20f)
                    path(14.5f,15f,18f,14.8f,20.5f,17f,21.2f,20f); accentCircle(17f,9f,2.5f)
                }
                "payments" -> {
                    path(4f,7f,18f,7f,15f,4f); line(18f,7f,15f,10f)
                    path(20f,17f,6f,17f,9f,14f); line(6f,17f,9f,20f); accentPath(4f,7f,18f,7f,15f,4f)
                }
                "invoice" -> { path(6f,3f,16f,3f,20f,7f,20f,21f,16f,19f,12f,21f,8f,19f,4f,21f,4f,5f,6f,3f); path(16f,3f,16f,7f,20f,7f); line(8f,11f,16f,11f); line(8f,15f,16f,15f); accentLine(8f,18f,13f,18f) }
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
                "analytics" -> { line(3f,21f,21f,21f); cube(7f,15f,2.5f); cube(13f,11f,2.5f); cube(19f,7f,2.5f) }
                "company" -> { cube(12f,7f,5f); rect(5f,13f,19f,21f,1f); line(9f,16f,9f,19f); line(15f,16f,15f,19f) }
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
                    circle(12f,12f,7.5f); circle(12f,12f,3f)
                    line(12f,1f,12f,3.5f); line(12f,20.5f,12f,23f)
                    line(1f,12f,3.5f,12f); line(20.5f,12f,23f,12f)
                    line(4.2f,4.2f,6f,6f); line(18f,18f,19.8f,19.8f)
                    line(19.8f,4.2f,18f,6f); line(6f,18f,4.2f,19.8f)
                    accentCircle(12f,12f,3f)
                }
                "calendar" -> {
                    rect(3f,5f,21f,21f,2f); line(3f,9f,21f,9f); accentLine(3f,9f,21f,9f)
                    line(8f,3f,8f,7f); line(16f,3f,16f,7f)
                    circle(8f,13f,0.7f); circle(12f,13f,0.7f); circle(16f,13f,0.7f)
                    circle(8f,17f,0.7f); circle(12f,17f,0.7f)
                }
                "chevron-right" -> { path(9f,5f,16f,12f,9f,19f); accentPath(9f,5f,16f,12f,9f,19f) }
                "quantum" -> { cube(12f,5f,3f); cube(8f,11f,3f); cube(16f,11f,3f); cube(4.5f,17f,3f); cube(12f,17f,3f); cube(19.5f,17f,3f) }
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
