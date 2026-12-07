package com.fichacosto.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private data class Particle(val x: Float, val size: Float, val speed: Int, val phase: Float)

/**
 * Bienvenida cinematográfica (~4,3 s): barras de cine que se retiran, aurora y partículas,
 * la hoja se dibuja a trazo, entra la moneda con destello, el título aparece letra a letra
 * y una barra de carga dorada cierra la secuencia. Un toque la omite.
 */
@Composable
fun WelcomeScreen(onFinished: () -> Unit) {
    val bg = remember { Animatable(0f) }
    val bars = remember { Animatable(1f) }
    val push = remember { Animatable(1.07f) }
    val draw = remember { Animatable(0f) }
    val fill = remember { Animatable(0f) }
    val lines = remember { List(3) { Animatable(0f) } }
    val coin = remember { Animatable(0f) }
    val check = remember { Animatable(0f) }
    val ring = remember { Animatable(0f) }
    val shine = remember { Animatable(0f) }
    val title = remember { Animatable(0f) }
    val sub = remember { Animatable(0f) }
    val bar = remember { Animatable(0f) }
    var finished by remember { mutableStateOf(false) }

    fun finish() {
        if (!finished) {
            finished = true
            onFinished()
        }
    }

    LaunchedEffect(Unit) {
        launch { bg.animateTo(1f, tween(700)) }
        launch { delay(100); bars.animateTo(0f, tween(1500, easing = FastOutSlowInEasing)) }
        launch { push.animateTo(1f, tween(4200, easing = LinearOutSlowInEasing)) }
        launch { delay(250); draw.animateTo(1f, tween(1000, easing = FastOutSlowInEasing)) }
        launch { delay(900); fill.animateTo(1f, tween(500)) }
        lines.forEachIndexed { i, a ->
            launch { delay(1100L + i * 140L); a.animateTo(1f, tween(450, easing = FastOutSlowInEasing)) }
        }
        launch { delay(1500); coin.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow)) }
        launch { delay(1750); check.animateTo(1f, tween(350)) }
        launch { delay(1700); ring.animateTo(1f, tween(1100, easing = LinearOutSlowInEasing)) }
        launch { delay(1900); shine.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
        launch { delay(1500); title.animateTo(1f, tween(1100, easing = LinearOutSlowInEasing)) }
        launch { delay(2200); sub.animateTo(1f, tween(700)) }
        launch { delay(300); bar.animateTo(1f, tween(3600, easing = LinearEasing)) }
        delay(4200)
        finish()
    }

    val inf = rememberInfiniteTransition(label = "welcome")
    val drift by inf.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse),
        label = "drift"
    )
    val rise by inf.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(20000, easing = LinearEasing), RepeatMode.Restart),
        label = "rise"
    )
    val particles = remember {
        val r = Random(11)
        List(22) { Particle(r.nextFloat(), 1f + r.nextFloat() * 2.2f, 1 + r.nextInt(2), r.nextFloat()) }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Brand.Ink, Brand.EmeraldDeep, Brand.Ink)))
            .pointerInput(Unit) { detectTapGestures { finish() } }
    ) {
        // Aurora y partículas
        Canvas(Modifier.fillMaxSize()) {
            val a = bg.value
            val c1 = Offset(size.width * (0.15f + 0.55f * drift), size.height * 0.28f)
            drawCircle(
                brush = Brush.radialGradient(listOf(Brand.Emerald.copy(alpha = 0.55f * a), Color.Transparent), center = c1, radius = size.width * 0.9f),
                radius = size.width * 0.9f, center = c1
            )
            val c2 = Offset(size.width * (0.85f - 0.45f * drift), size.height * 0.78f)
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFF2DD4BF).copy(alpha = 0.12f * a), Color.Transparent), center = c2, radius = size.width * 0.8f),
                radius = size.width * 0.8f, center = c2
            )
            drawRect(
                Brush.radialGradient(
                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f * a)),
                    center = center, radius = size.maxDimension * 0.78f
                )
            )
            particles.forEach { p ->
                val yf = (rise * p.speed + p.phase) % 1f
                val alpha = (sin(PI * yf).toFloat() * 0.38f) * a
                drawCircle(
                    Color.White.copy(alpha = alpha),
                    radius = p.size.dp.toPx() * 0.6f,
                    center = Offset(size.width * p.x, size.height * (1f - yf))
                )
            }
        }

        // Escena central con empuje de cámara
        Column(
            Modifier
                .fillMaxSize()
                .graphicsLayer { scaleX = push.value; scaleY = push.value; alpha = bg.value },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Canvas(Modifier.size(224.dp)) {
                val s = size.width / 108f
                drawCircle(
                    brush = Brush.radialGradient(listOf(Brand.Gold.copy(alpha = 0.22f * fill.value), Color.Transparent), center = center, radius = size.width * 0.8f),
                    radius = size.width * 0.8f, center = center
                )
                val l = 24f * s; val t = 14f * s; val r = 78f * s; val b = 90f * s
                val sheet = Path().apply { addRoundRect(RoundRect(l, t, r, b, CornerRadius(9f * s, 9f * s))) }

                // Cristal de la hoja
                drawPath(
                    sheet,
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.20f * fill.value), Color.White.copy(alpha = 0.05f * fill.value)),
                        startY = t, endY = b
                    )
                )
                // Trazo que se dibuja
                val pm = PathMeasure()
                pm.setPath(sheet, false)
                val seg = Path()
                pm.getSegment(0f, pm.length * draw.value, seg, true)
                drawPath(
                    seg,
                    Brush.linearGradient(listOf(Brand.GoldLight, Brand.Gold, Brand.GoldLight), start = Offset(l, t), end = Offset(r, b)),
                    style = Stroke(width = 1.9f * s, cap = StrokeCap.Round)
                )
                // Renglones
                val x0 = 33f * s
                drawRoundRect(Brand.Gold, Offset(x0, 32f * s), Size(36f * s * lines[0].value, 4.5f * s), CornerRadius(2.2f * s))
                drawRoundRect(Color.White.copy(alpha = 0.6f), Offset(x0, 44f * s), Size(40f * s * lines[1].value, 4f * s), CornerRadius(2f * s))
                drawRoundRect(Color.White.copy(alpha = 0.6f), Offset(x0, 55f * s), Size(26f * s * lines[2].value, 4f * s), CornerRadius(2f * s))
                // Destello que cruza la hoja
                clipPath(sheet) {
                    val bx = (-40f + 150f * shine.value) * s
                    drawRect(
                        Brush.linearGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.38f), Color.Transparent),
                            start = Offset(bx, t), end = Offset(bx + 34f * s, t + 34f * s)
                        )
                    )
                }
                // Moneda
                val cc = Offset(70f * s, 74f * s)
                val rc = (19f * s * coin.value).coerceAtLeast(0f)
                if (ring.value > 0.001f && ring.value < 0.999f) {
                    drawCircle(
                        Brand.Gold.copy(alpha = (1f - ring.value) * 0.55f),
                        radius = 19f * s + 34f * s * ring.value, center = cc, style = Stroke(1.6f * s)
                    )
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFF6D77C), Brand.Gold, Color(0xFFB98A2E)),
                        center = Offset(cc.x - 5f * s, cc.y - 6f * s), radius = rc * 1.4f + 0.01f
                    ),
                    radius = rc, center = cc
                )
                drawCircle(Color.White.copy(alpha = 0.35f), radius = rc * 0.82f, center = cc, style = Stroke(1.2f * s))
                // Rayo anamórfico al cruzar el destello
                val st = sin(PI * shine.value).toFloat()
                if (st > 0.01f) {
                    drawRect(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, Brand.GoldLight.copy(alpha = 0.6f * st), Color.Transparent),
                            startX = -size.width * 0.6f, endX = size.width * 1.6f
                        ),
                        topLeft = Offset(-size.width * 0.6f, cc.y - 0.6f * s),
                        size = Size(size.width * 2.2f, 1.2f * s)
                    )
                }
                // Verificación que se dibuja
                val cp = Path().apply {
                    moveTo(61f * s, 74f * s); lineTo(67.5f * s, 80.5f * s); lineTo(79f * s, 67f * s)
                }
                val pm2 = PathMeasure()
                pm2.setPath(cp, false)
                val seg2 = Path()
                pm2.getSegment(0f, pm2.length * check.value, seg2, true)
                drawPath(seg2, Brand.Ink, style = Stroke(width = 4f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            Spacer(Modifier.height(26.dp))

            // Título letra a letra
            val word = "FICHA DE COSTO"
            Row(horizontalArrangement = Arrangement.Center) {
                word.forEachIndexed { i, ch ->
                    Text(
                        ch.toString(),
                        color = Color.White,
                        fontSize = 24.sp,
                        fontFamily = Display,
                        fontWeight = FontWeight.Light,
                        letterSpacing = 6.sp,
                        modifier = Modifier.graphicsLayer {
                            val p = ((title.value * (word.length + 6) - i) / 6f).coerceIn(0f, 1f)
                            alpha = p
                            translationY = (1f - p) * 24f
                        }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Box(
                Modifier
                    .width((120 * sub.value).dp)
                    .height(1.dp)
                    .background(Brand.Gold.copy(alpha = 0.8f))
            )
            Spacer(Modifier.height(14.dp))
            Text(
                "COSTOS Y PRECIOS CON PRECISIÓN",
                color = Brand.Gold.copy(alpha = sub.value),
                fontSize = 11.sp,
                letterSpacing = 3.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Basada en el modelo de ficha de costos y gastos",
                color = Color.White.copy(alpha = 0.55f * sub.value),
                fontSize = 11.sp,
                letterSpacing = 0.5.sp
            )
        }

        // Pie: barra de carga y versión
        Column(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier.width(140.dp).height(2.dp).clip(RoundedCornerShape(1.dp))
                    .background(Color.White.copy(alpha = 0.12f))
            ) {
                Box(
                    Modifier.fillMaxWidth(bar.value).fillMaxHeight()
                        .background(Brush.horizontalGradient(listOf(Brand.Emerald, Brand.Gold)))
                )
            }
            Spacer(Modifier.height(12.dp))
            Text("v1.0", color = Color.White.copy(alpha = 0.35f * bg.value), fontSize = 10.sp, letterSpacing = 2.sp)
        }

        // Barras de cine
        Box(
            Modifier.fillMaxWidth().height((110 * bars.value).dp).align(Alignment.TopCenter)
                .background(Color.Black)
        )
        Box(
            Modifier.fillMaxWidth().height((110 * bars.value).dp).align(Alignment.BottomCenter)
                .background(Color.Black)
        )
    }
}
