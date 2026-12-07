package com.evcharge.tracker.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private val SplashGreen = Color(0xFF2E7D32)
private val SplashAmber = Color(0xFFFFA000)
private val SplashPlug = Color(0xFF00695C)

/**
 * Uygulama-içi açılış animasyonu — 5 sahne, ~2 saniye:
 * Zemin → Bağlantı → Kıvılcım → Dolum → Geçiş. Bir kez oynar, bitince [onFinished] çağrılır.
 * (Android'in sistem SplashScreen API'si bu kadar uzun/çok sahneli bir animasyonu
 * desteklemediği için, kısa sistem splash'inin hemen ardından bunu uygulama içinde gösteriyoruz.)
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val iconScale = remember { Animatable(0.7f) }
    val iconAlpha = remember { Animatable(0f) }
    val plugProgress = remember { Animatable(0f) }
    val sparkProgress = remember { Animatable(0f) }
    val flashAlpha = remember { Animatable(0f) }
    val fillProgress = remember { Animatable(0f) }
    val boltAlpha = remember { Animatable(0f) }
    val exitScale = remember { Animatable(1f) }
    val exitAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        // Sahne 1 — Zemin (350ms): ikon büyüyerek beliriyor
        launch { iconScale.animateTo(1f, tween(350, easing = FastOutSlowInEasing)) }
        iconAlpha.animateTo(1f, tween(350, easing = LinearEasing))

        // Sahne 2 — Bağlantı (450ms): fiş alttan sokete yaklaşıyor
        plugProgress.animateTo(1f, tween(450, easing = FastOutSlowInEasing))

        // Sahne 3 — Kıvılcım (250ms): temas noktasında kıvılcım halkası + beyaz flaş
        launch {
            flashAlpha.animateTo(1f, tween(60, easing = LinearEasing))
            flashAlpha.animateTo(0f, tween(190, easing = LinearEasing))
        }
        sparkProgress.animateTo(1f, tween(250, easing = LinearOutSlowInEasing))

        // Sahne 4 — Dolum (600ms): batarya doluyor, şimşek beliriyor
        launch { boltAlpha.animateTo(1f, tween(250, delayMillis = 250, easing = LinearEasing)) }
        fillProgress.animateTo(1f, tween(600, easing = FastOutSlowInEasing))

        // Sahne 5 — Geçiş (350ms): ikon büyüyüp soluyor, uygulamaya devrediyor
        launch { exitScale.animateTo(1.15f, tween(350, easing = FastOutSlowInEasing)) }
        exitAlpha.animateTo(0f, tween(350, easing = LinearEasing))

        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SplashGreen),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = exitScale.value
                    scaleY = exitScale.value
                    alpha = exitAlpha.value
                }
        ) {
            val alpha = iconAlpha.value
            val batteryWidth = 90.dp.toPx()
            val batteryHeight = 150.dp.toPx()
            val cornerRadius = 20.dp.toPx()
            val nubWidth = 34.dp.toPx()
            val nubHeight = 18.dp.toPx()
            val strokeWidth = 5.dp.toPx()

            val centerX = size.width / 2f
            val batteryTop = size.height / 2f - batteryHeight / 2f
            val batteryLeft = centerX - batteryWidth / 2f
            val batteryBottom = batteryTop + batteryHeight
            val batteryTopLeft = Offset(batteryLeft, batteryTop)
            val batterySize = Size(batteryWidth, batteryHeight)

            withTransform({
                scale(iconScale.value, iconScale.value, pivot = Offset(centerX, batteryTop + batteryHeight / 2f))
            }) {
                // Batarya terminal çıkıntısı
                drawRoundRect(
                    color = Color.White.copy(alpha = alpha),
                    topLeft = Offset(centerX - nubWidth / 2f, batteryTop - nubHeight * 0.6f),
                    size = Size(nubWidth, nubHeight),
                    cornerRadius = CornerRadius(nubHeight / 2.5f)
                )

                // Batarya dış hattı
                drawRoundRect(
                    color = Color.White.copy(alpha = alpha),
                    topLeft = batteryTopLeft,
                    size = batterySize,
                    cornerRadius = CornerRadius(cornerRadius),
                    style = Stroke(width = strokeWidth)
                )

                // Şarj seviyesi dolgusu (alttan yukarı)
                val fillHeight = batteryHeight * fillProgress.value
                if (fillHeight > 0f) {
                    val clipShape = Path().apply {
                        addRoundRect(
                            RoundRect(
                                Rect(batteryLeft, batteryTop, batteryLeft + batteryWidth, batteryBottom),
                                CornerRadius(cornerRadius)
                            )
                        )
                    }
                    clipPath(clipShape) {
                        drawRect(
                            color = SplashAmber.copy(alpha = alpha),
                            topLeft = Offset(batteryLeft, batteryBottom - fillHeight),
                            size = Size(batteryWidth, fillHeight)
                        )
                    }
                }

                // Şimşek
                if (boltAlpha.value > 0f) {
                    val bolt = Path().apply {
                        moveTo(batteryLeft + batteryWidth * 0.62f, batteryTop + batteryHeight * 0.18f)
                        lineTo(batteryLeft + batteryWidth * 0.32f, batteryTop + batteryHeight * 0.56f)
                        lineTo(batteryLeft + batteryWidth * 0.50f, batteryTop + batteryHeight * 0.56f)
                        lineTo(batteryLeft + batteryWidth * 0.38f, batteryTop + batteryHeight * 0.90f)
                        lineTo(batteryLeft + batteryWidth * 0.72f, batteryTop + batteryHeight * 0.44f)
                        lineTo(batteryLeft + batteryWidth * 0.54f, batteryTop + batteryHeight * 0.44f)
                        close()
                    }
                    drawPath(bolt, color = Color.White.copy(alpha = boltAlpha.value * alpha))
                }
            }

            // Fiş + kablo — alttan yukarı kayarak yaklaşıyor
            val dockY = batteryBottom + strokeWidth
            val startY = size.height + 120.dp.toPx()
            val plugY = startY + (dockY - startY) * plugProgress.value
            val plugWidth = 30.dp.toPx()
            val plugHeight = 30.dp.toPx()

            drawLine(
                color = Color.White.copy(alpha = alpha),
                start = Offset(centerX, plugY),
                end = Offset(centerX, size.height + 40.dp.toPx()),
                strokeWidth = strokeWidth * 0.8f
            )
            drawRoundRect(
                color = SplashPlug.copy(alpha = alpha),
                topLeft = Offset(centerX - plugWidth / 2f, plugY - plugHeight),
                size = Size(plugWidth, plugHeight),
                cornerRadius = CornerRadius(8.dp.toPx())
            )
            drawLine(
                color = Color.White.copy(alpha = alpha),
                start = Offset(centerX - 6.dp.toPx(), plugY - plugHeight),
                end = Offset(centerX - 6.dp.toPx(), plugY - plugHeight - 8.dp.toPx()),
                strokeWidth = strokeWidth * 0.6f
            )
            drawLine(
                color = Color.White.copy(alpha = alpha),
                start = Offset(centerX + 6.dp.toPx(), plugY - plugHeight),
                end = Offset(centerX + 6.dp.toPx(), plugY - plugHeight - 8.dp.toPx()),
                strokeWidth = strokeWidth * 0.6f
            )

            // Kıvılcım halkası + flaş
            if (plugProgress.value >= 0.98f) {
                val contactPoint = Offset(centerX, dockY)
                if (sparkProgress.value > 0f) {
                    drawCircle(
                        color = SplashAmber.copy(alpha = (1f - sparkProgress.value) * 0.9f),
                        radius = 10.dp.toPx() + sparkProgress.value * 34.dp.toPx(),
                        center = contactPoint,
                        style = Stroke(width = 3.dp.toPx())
                    )
                }
                if (flashAlpha.value > 0f) {
                    drawCircle(
                        color = Color.White.copy(alpha = flashAlpha.value),
                        radius = 22.dp.toPx(),
                        center = contactPoint
                    )
                }
            }
        }
    }
}
