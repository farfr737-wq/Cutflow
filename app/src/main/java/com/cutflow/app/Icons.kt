package com.cutflow.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Собственные иконки приложения: рисуются кодом на сетке 24x24, красятся цветом темы. Никаких эмодзи. */
enum class Ic {
    Play, Pause, Undo, Redo, Plus, Minus, Scissors, Trash, Copy, Text, Music, Speaker, Filter, Transition,
    Speed, Canvas, Pack, Template, Export, Rotate, Mirror, Adjust, Frame, Trim, Close, Back, Check, Sparkle,
    Clock, Media, New, Bolt, Left, Right, Style, Move,
}

private fun DrawScope.drawIc(ic: Ic, color: Color) {
    val s = size.minDimension / 24f
    val sw = Stroke(width = 1.9f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun o(x: Float, y: Float) = Offset(x * s, y * s)
    fun line(x1: Float, y1: Float, x2: Float, y2: Float, w: Float = 1.9f) =
        drawLine(color, o(x1, y1), o(x2, y2), strokeWidth = w * s, cap = StrokeCap.Round)
    fun poly(vararg p: Float, close: Boolean = false, fill: Boolean = false) {
        val path = Path()
        path.moveTo(p[0] * s, p[1] * s)
        var i = 2
        while (i < p.size) { path.lineTo(p[i] * s, p[i + 1] * s); i += 2 }
        if (close) path.close()
        drawPath(path, color, style = if (fill) Fill else sw)
    }
    fun circle(cx: Float, cy: Float, r: Float, fill: Boolean = false) =
        drawCircle(color, r * s, o(cx, cy), style = if (fill) Fill else sw)
    fun rr(l: Float, t: Float, r: Float, b: Float, rad: Float = 2.5f, fill: Boolean = false) =
        drawRoundRect(color, o(l, t), Size((r - l) * s, (b - t) * s), CornerRadius(rad * s), style = if (fill) Fill else sw)
    fun arc(l: Float, t: Float, r: Float, b: Float, start: Float, sweep: Float) =
        drawArc(color, start, sweep, false, o(l, t), Size((r - l) * s, (b - t) * s), style = sw)

    when (ic) {
        Ic.Play -> poly(8f, 5f, 19f, 12f, 8f, 19f, close = true, fill = true)
        Ic.Pause -> { rr(6f, 5f, 10f, 19f, 1.2f, true); rr(14f, 5f, 18f, 19f, 1.2f, true) }
        Ic.Undo, Ic.Redo -> {
            val f = if (ic == Ic.Undo) 1f else -1f
            fun x(v: Float) = if (f > 0) v else 24f - v
            val path = Path()
            path.moveTo(x(4f) * s, 10f * s)
            path.lineTo(x(14f) * s, 10f * s)
            path.cubicTo(x(20f) * s, 10f * s, x(20f) * s, 19f * s, x(14f) * s, 19f * s)
            path.lineTo(x(9f) * s, 19f * s)
            drawPath(path, color, style = sw)
            line(x(4f), 10f, x(8.5f), 5.5f); line(x(4f), 10f, x(8.5f), 14.5f)
        }
        Ic.Plus -> { line(12f, 5f, 12f, 19f); line(5f, 12f, 19f, 12f) }
        Ic.Minus -> line(5f, 12f, 19f, 12f)
        Ic.Scissors -> {
            circle(7f, 17f, 2.6f); circle(17f, 17f, 2.6f)
            line(8.6f, 15f, 18f, 4f); line(15.4f, 15f, 6f, 4f)
        }
        Ic.Trash -> {
            line(5f, 7f, 19f, 7f); poly(9f, 7f, 9f, 4f, 15f, 4f, 15f, 7f)
            poly(7f, 7f, 8f, 20f, 16f, 20f, 17f, 7f)
            line(10f, 11f, 10f, 16f, 1.6f); line(14f, 11f, 14f, 16f, 1.6f)
        }
        Ic.Copy -> { rr(9f, 9f, 19.5f, 19.5f); poly(6f, 15f, 5f, 15f, 5f, 5f, 15f, 5f, 15f, 6f) }
        Ic.Text -> { line(6f, 6f, 18f, 6f); line(12f, 6f, 12f, 19f); line(9f, 19f, 15f, 19f, 1.6f) }
        Ic.Music -> { circle(8f, 17f, 3f, true); line(11f, 17f, 11f, 5f); poly(11f, 5f, 18f, 7.5f, 18f, 11f) }
        Ic.Speaker -> {
            poly(4f, 10f, 8f, 10f, 13f, 6f, 13f, 18f, 8f, 14f, 4f, 14f, close = true)
            arc(9f, 8f, 17f, 16f, -60f, 120f); arc(7f, 5f, 21f, 19f, -55f, 110f)
        }
        Ic.Filter -> { circle(9f, 10f, 5f); circle(15f, 10f, 5f); circle(12f, 15f, 5f) }
        Ic.Transition -> { rr(3.5f, 6f, 14f, 16.5f); rr(10f, 8f, 20.5f, 18.5f) }
        Ic.Speed -> { arc(4f, 5f, 20f, 21f, 180f, 180f); line(12f, 14f, 17f, 9f); circle(12f, 14f, 1.4f, true) }
        Ic.Canvas -> {
            rr(4f, 6f, 20f, 18f, 2f)
            line(8f, 3.5f, 8f, 6f); line(16f, 3.5f, 16f, 6f); line(8f, 18f, 8f, 20.5f); line(16f, 18f, 16f, 20.5f)
        }
        Ic.Pack -> {
            poly(12f, 3f, 20f, 7.5f, 20f, 16.5f, 12f, 21f, 4f, 16.5f, 4f, 7.5f, close = true)
            poly(4f, 7.5f, 12f, 12f, 20f, 7.5f); line(12f, 12f, 12f, 21f)
        }
        Ic.Template -> { rr(4f, 4f, 11f, 11f); rr(13f, 4f, 20f, 11f); rr(4f, 13f, 11f, 20f); rr(13f, 13f, 20f, 20f) }
        Ic.Export -> {
            poly(5f, 14f, 5f, 19f, 19f, 19f, 19f, 14f); line(12f, 15f, 12f, 4f); poly(8f, 8f, 12f, 4f, 16f, 8f)
        }
        Ic.Rotate -> { arc(5f, 5f, 19f, 19f, -40f, 270f); poly(15f, 3.5f, 18.5f, 6.5f, 14.5f, 9f) }
        Ic.Mirror -> {
            line(12f, 3.5f, 12f, 20.5f, 1.4f)
            poly(9f, 7f, 9f, 18f, 3f, 18f, close = true); poly(15f, 7f, 15f, 18f, 21f, 18f, close = true)
        }
        Ic.Adjust -> {
            line(4f, 7f, 20f, 7f); line(4f, 12f, 20f, 12f); line(4f, 17f, 20f, 17f)
            circle(9f, 7f, 2.3f, true); circle(15f, 12f, 2.3f, true); circle(8f, 17f, 2.3f, true)
        }
        Ic.Frame -> { poly(7f, 3f, 7f, 17f, 21f, 17f); poly(3f, 7f, 17f, 7f, 17f, 21f) }
        Ic.Trim -> { line(7f, 5f, 7f, 19f, 3f); line(17f, 5f, 17f, 19f, 3f); line(7f, 12f, 17f, 12f, 1.6f) }
        Ic.Close -> { line(6f, 6f, 18f, 18f); line(18f, 6f, 6f, 18f) }
        Ic.Back -> poly(15f, 5f, 8f, 12f, 15f, 19f)
        Ic.Check -> poly(5f, 12.5f, 10f, 17.5f, 19f, 7f)
        Ic.Sparkle -> poly(12f, 3f, 14f, 10f, 21f, 12f, 14f, 14f, 12f, 21f, 10f, 14f, 3f, 12f, 10f, 10f, close = true)
        Ic.Clock -> { circle(12f, 12f, 8f); poly(12f, 7f, 12f, 12f, 16f, 14f) }
        Ic.Media -> {
            rr(4f, 5f, 20f, 19f); poly(4f, 16f, 9f, 11f, 13f, 15f, 16f, 12f, 20f, 16f); circle(16f, 9f, 1.5f, true)
        }
        Ic.New -> { poly(7f, 3.5f, 14f, 3.5f, 19f, 8.5f, 19f, 20.5f, 7f, 20.5f, close = true); poly(14f, 3.5f, 14f, 8.5f, 19f, 8.5f) }
        Ic.Bolt -> poly(13f, 3f, 6f, 13f, 11f, 13f, 10f, 21f, 18f, 10f, 13f, 10f, close = true)
        Ic.Left -> poly(14f, 6f, 8f, 12f, 14f, 18f)
        Ic.Right -> poly(10f, 6f, 16f, 12f, 10f, 18f)
        Ic.Style -> { line(5f, 19f, 11f, 5f); line(11f, 5f, 17f, 19f); line(7.5f, 14f, 14.5f, 14f); rr(18f, 4f, 21f, 7f, 1f, true) }
        Ic.Move -> { line(12f, 4f, 12f, 20f); line(4f, 12f, 20f, 12f); poly(9f, 7f, 12f, 4f, 15f, 7f); poly(9f, 17f, 12f, 20f, 15f, 17f) }
    }
}

@Composable
fun Icon(ic: Ic, tint: Color = MaterialTheme.colorScheme.onSurface, size: Dp = 24.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) { drawIc(ic, tint) }
}

/** Круглая кнопка-иконка. */
@Composable
fun IconBtn(ic: Ic, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
            tint: Color = MaterialTheme.colorScheme.onSurface, size: Dp = 40.dp, iconSize: Dp = 22.dp) {
    Box(
        modifier.size(size).clip(RoundedCornerShape(size / 2)).clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(ic, if (enabled) tint else tint.copy(alpha = 0.3f), iconSize) }
}

/** Кнопка нижней панели инструментов: иконка + подпись. */
@Composable
fun ToolBtn(ic: Ic, label: String, onClick: () -> Unit, selected: Boolean = false, danger: Boolean = false, enabled: Boolean = true) {
    val base = when {
        danger -> Color(0xFFFF6B6B)
        selected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }
    Column(
        Modifier.width(64.dp).clip(RoundedCornerShape(10.dp)).clickable(enabled = enabled, onClick = onClick).padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(ic, if (enabled) base else base.copy(alpha = 0.3f), 24.dp)
        Text(label, fontSize = 10.5.sp, color = if (enabled) base else base.copy(alpha = 0.3f), maxLines = 1, modifier = Modifier.padding(horizontal = 1.dp))
    }
}
