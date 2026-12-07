package com.fichacosto.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.unit.Dp
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.drawscope.Stroke as RingStroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/** Cifra que se desliza suavemente hasta su nuevo valor (sin perder precisión decimal). */
@Composable
fun rememberAnimatedDouble(target: Double): Double {
    var from by remember { mutableStateOf(target) }
    var to by remember { mutableStateOf(target) }
    val frac = remember { Animatable(1f) }
    LaunchedEffect(target) {
        if (target != to) {
            from = from + (to - from) * frac.value
            to = target
            frac.snapTo(0f)
            frac.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
        }
    }
    return if (frac.value >= 1f) to else from + (to - from) * frac.value
}

/** Importe con la parte entera grande y los decimales más pequeños. */
@Composable
fun MoneyText(
    value: Double?,
    big: TextUnit,
    color: Color,
    modifier: Modifier = Modifier,
    weight: FontWeight = FontWeight.ExtraBold,
    animate: Boolean = false
) {
    val animated = rememberAnimatedDouble(value ?: 0.0)
    val shown = if (animate && value != null) animated else value
    if (shown == null) {
        Text("—", modifier = modifier, color = color, fontSize = big, fontWeight = weight, style = TextStyle(fontFamily = Display))
        return
    }
    val (whole, dec) = shown.moneyParts()
    Text(
        buildAnnotatedString {
            append(whole)
            withStyle(SpanStyle(fontSize = big * 0.56f, fontWeight = FontWeight.SemiBold, color = color.copy(alpha = 0.72f))) {
                append(dec)
            }
        },
        modifier = modifier,
        color = color,
        fontSize = big,
        fontWeight = weight,
        maxLines = 1,
        style = TextStyle(fontFamily = Display, fontFeatureSettings = "tnum", letterSpacing = (-0.5).sp)
    )
}

/** Anillo de avance con porcentaje en el centro. */
@Composable
fun ProgressRing(progress: Float, modifier: Modifier = Modifier) {
    val p by animateFloatAsState(progress, tween(700, easing = FastOutSlowInEasing), label = "ring")
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = 4.dp.toPx()
            val inset = w / 2f
            val d = size.minDimension - w
            drawArc(
                color = Color.White.copy(alpha = 0.16f), startAngle = -90f, sweepAngle = 360f, useCenter = false,
                topLeft = Offset(inset, inset), size = androidx.compose.ui.geometry.Size(d, d),
                style = RingStroke(width = w, cap = StrokeCap.Round)
            )
            drawArc(
                color = Brand.Gold, startAngle = -90f, sweepAngle = 360f * p, useCenter = false,
                topLeft = Offset(inset, inset), size = androidx.compose.ui.geometry.Size(d, d),
                style = RingStroke(width = w, cap = StrokeCap.Round)
            )
        }
        Text(
            "${(p * 100).toInt()}%",
            color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
    }
}

/** Borde de cristal en modo oscuro y filete fino en modo claro. */
@Composable
fun glassBorder(): BorderStroke {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return if (dark) {
        BorderStroke(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.13f), Color.White.copy(alpha = 0.03f))))
    } else {
        BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
    }
}

/** Entrada escalonada: aparece desplazándose hacia arriba. */
@Composable
fun Reveal(index: Int, content: @Composable () -> Unit) {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index.coerceAtMost(8) * 70L)
        a.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
    }
    Box(Modifier.graphicsLayer { alpha = a.value; translationY = (1f - a.value) * 36f }) { content() }
}

/** Barra de composición del precio: costos, impuestos y utilidad. */
@Composable
fun CostBar(f: Ficha, modifier: Modifier = Modifier, legend: Boolean = true, onDark: Boolean = false) {
    val cost = f.barCost.coerceAtLeast(0.0)
    val tax = f.barTax.coerceAtLeast(0.0)
    val profit = f.barProfit.coerceAtLeast(0.0)
    val total = cost + tax + profit
    val taxColor = Brand.Tax
    val track = if (onDark) Color.White.copy(alpha = 0.12f) else MaterialTheme.colorScheme.outlineVariant
    val text = if (onDark) Color.White.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurfaceVariant
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(track)) {
            if (total > 0.0) {
                if (cost > 0.0) Box(Modifier.weight(cost.toFloat()).fillMaxHeight().background(Brand.Cost))
                if (tax > 0.0) Box(Modifier.weight(tax.toFloat()).fillMaxHeight().background(taxColor))
                if (profit > 0.0) Box(Modifier.weight(profit.toFloat()).fillMaxHeight().background(Brand.Gold))
            }
        }
        if (legend && total > 0.0) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                LegendDot(Brand.Cost, "Costos ${(cost / total * 100).toInt()} %", text)
                if (tax > 0.0) LegendDot(taxColor, "Impuestos ${(tax / total * 100).toInt()} %", text)
                LegendDot(Brand.Gold, "Utilidad ${(profit / total * 100).toInt()} %", text)
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String, textColor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(7.dp).background(color, CircleShape))
        Box(Modifier.width(5.dp))
        Text(label, fontSize = 11.sp, color = textColor, maxLines = 1)
    }
}

/** Línea suave con relleno degradado que se dibuja al aparecer. */
@Composable
fun Sparkline(values: List<Double>, modifier: Modifier = Modifier, color: Color = Brand.Gold) {
    val prog = remember { Animatable(0f) }
    LaunchedEffect(values) {
        prog.snapTo(0f)
        prog.animateTo(1f, tween(1100, easing = FastOutSlowInEasing))
    }
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val pad = 6.dp.toPx()
        val pts = if (values.size >= 2) values else List(2) { values.firstOrNull() ?: 0.0 }
        val mn = pts.min()
        val mx = pts.max()
        val flat = (mx - mn) < 1e-9
        val span = if (flat) 1.0 else (mx - mn)
        fun px(i: Int): Float = pad + (w - 2 * pad) * i / (pts.size - 1)
        fun py(v: Double): Float =
            if (flat) h * 0.5f else (h - pad - ((v - mn) / span).toFloat() * (h - 2 * pad))

        val path = Path()
        path.moveTo(px(0), py(pts[0]))
        for (i in 1 until pts.size) {
            val x0 = px(i - 1); val y0 = py(pts[i - 1])
            val x1 = px(i); val y1 = py(pts[i])
            val cx = (x0 + x1) / 2f
            path.cubicTo(cx, y0, cx, y1, x1, y1)
        }
        val fill = Path()
        fill.addPath(path)
        fill.lineTo(px(pts.size - 1), h)
        fill.lineTo(px(0), h)
        fill.close()

        clipRect(left = 0f, top = 0f, right = w * prog.value, bottom = h) {
            drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = 0.30f), Color.Transparent)))
            drawPath(path, color, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        if (prog.value > 0.98f) {
            val lx = px(pts.size - 1)
            val ly = py(pts.last())
            drawCircle(color.copy(alpha = 0.25f), 9.dp.toPx(), Offset(lx, ly))
            drawCircle(color, 3.5.dp.toPx(), Offset(lx, ly))
        }
    }
}


// ───────────────────────── Lenguaje visual: cristal y tecnología ─────────────────────────

@Composable
fun isDark(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

@Composable
fun glassCardColors() = CardDefaults.cardColors(
    containerColor = if (isDark()) Color.White.copy(alpha = 0.055f) else MaterialTheme.colorScheme.surface
)

@Composable
fun glassElevation() = CardDefaults.cardElevation(defaultElevation = if (isDark()) 0.dp else 2.dp)

@Composable
fun glassFieldColor(): Color =
    if (isDark()) Color.White.copy(alpha = 0.07f) else MaterialTheme.colorScheme.surfaceVariant

/** Fondo de la app: aurora que se desplaza despacio y rejilla de puntos que se desvanece hacia abajo. */
@Composable
fun TechBackdrop(dark: Boolean, modifier: Modifier = Modifier) {
    val inf = rememberInfiniteTransition(label = "backdrop")
    val t by inf.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Reverse),
        label = "t"
    )
    val dot = if (dark) Color.White else Brand.Ink
    Box(modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val a1 = Offset(size.width * (0.1f + 0.5f * t), -size.height * 0.02f)
            drawCircle(
                Brush.radialGradient(listOf(Brand.Mint.copy(alpha = if (dark) 0.20f else 0.10f), Color.Transparent), center = a1, radius = size.width * 0.9f),
                radius = size.width * 0.9f, center = a1
            )
            val a2 = Offset(size.width * (0.95f - 0.4f * t), size.height * 0.08f)
            drawCircle(
                Brush.radialGradient(listOf(Brand.Gold.copy(alpha = if (dark) 0.09f else 0.06f), Color.Transparent), center = a2, radius = size.width * 0.7f),
                radius = size.width * 0.7f, center = a2
            )
        }
        Canvas(Modifier.fillMaxSize()) {
            val step = 22.dp.toPx()
            var y = step / 2f
            while (y < size.height) {
                val fade = (1f - y / size.height).coerceIn(0f, 1f)
                val alpha = (if (dark) 0.12f else 0.07f) * fade * fade
                var x = step / 2f
                while (x < size.width) {
                    drawCircle(dot.copy(alpha = alpha), 1.1.dp.toPx(), Offset(x, y))
                    x += step
                }
                y += step
            }
        }
    }
}

/** Tarjeta destacada: base oscura con brillos, borde de cristal y un destello que cruza cada pocos segundos. */
@Composable
fun HeroSurface(
    modifier: Modifier = Modifier,
    spacing: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(30.dp)
    val inf = rememberInfiniteTransition(label = "hero")
    val sweep by inf.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Restart),
        label = "sweep"
    )
    Box(
        modifier.fillMaxWidth().clip(shape).background(Color(0xFF07130F))
            .border(BorderStroke(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.04f)))), shape)
    ) {
        Canvas(Modifier.matchParentSize()) {
            val g1 = Offset(size.width * 0.05f, size.height * 0.0f)
            drawCircle(
                Brush.radialGradient(listOf(Brand.Mint.copy(alpha = 0.26f), Color.Transparent), center = g1, radius = size.width * 0.75f),
                radius = size.width * 0.75f, center = g1
            )
            val g2 = Offset(size.width * 0.98f, size.height * 1.0f)
            drawCircle(
                Brush.radialGradient(listOf(Brand.Gold.copy(alpha = 0.16f), Color.Transparent), center = g2, radius = size.width * 0.7f),
                radius = size.width * 0.7f, center = g2
            )
            val k = (sweep / 0.6f).coerceIn(0f, 1f)
            val bx = size.width * (-0.4f + 1.8f * k)
            drawRect(
                Brush.linearGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.07f), Color.Transparent),
                    start = Offset(bx, 0f), end = Offset(bx + size.width * 0.35f, size.height * 0.5f)
                )
            )
        }
        Column(Modifier.fillMaxWidth().padding(22.dp), verticalArrangement = Arrangement.spacedBy(spacing), content = content)
    }
}

/** Anillo de composición del precio: costos, impuestos y utilidad. */
@Composable
fun DonutRing(
    cost: Double,
    tax: Double,
    profit: Double,
    modifier: Modifier = Modifier,
    stroke: Dp = 14.dp,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val total = cost.coerceAtLeast(0.0) + tax.coerceAtLeast(0.0) + profit.coerceAtLeast(0.0)
    fun frac(v: Double): Float = if (total <= 0.0) 0f else (v.coerceAtLeast(0.0) / total).toFloat()
    val fc by animateFloatAsState(frac(cost), tween(800, easing = FastOutSlowInEasing), label = "fc")
    val ft by animateFloatAsState(frac(tax), tween(800, easing = FastOutSlowInEasing), label = "ft")
    val fp by animateFloatAsState(frac(profit), tween(800, easing = FastOutSlowInEasing), label = "fp")
    val track = MaterialTheme.colorScheme.outlineVariant
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = stroke.toPx()
            val d = size.minDimension - w
            val tl = Offset((size.width - d) / 2f, (size.height - d) / 2f)
            val sz = androidx.compose.ui.geometry.Size(d, d)
            drawArc(track, -90f, 360f, false, tl, sz, style = Stroke(width = w))
            val segs = listOf(fc to Brand.Cost, ft to Brand.Tax, fp to Brand.Gold)
            val n = segs.count { it.first > 0.001f }
            val gap = if (n > 1) 8f else 0f
            val capDeg = (w / d) * 57.29578f
            var a = -90f
            for ((f, color) in segs) {
                val full = 360f * f
                if (f > 0.001f) {
                    val sweepDeg = (full - gap - 2f * capDeg).coerceAtLeast(0.1f)
                    drawArc(
                        color, a + gap / 2f + capDeg, sweepDeg, false, tl, sz,
                        style = Stroke(width = w, cap = StrokeCap.Round)
                    )
                }
                a += full
            }
        }
        content()
    }
}
