package com.mimo.companion.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun MimoCharacter(expression: String = "neutral", onTap: () -> Unit = {}) {
    val infiniteTransition = rememberInfiniteTransition(label = "float")
    val floatY by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(1800, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "floatY"
    )

    var blinkScale by remember { mutableStateOf(1f) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(Random.nextLong(2000, 5000))
            blinkScale = 0f; delay(80); blinkScale = 1f
        }
    }

    Canvas(modifier = Modifier
        .size(80.dp)
        .pointerInput(Unit) { detectTapGestures { onTap() } }
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f + floatY
        val r = size.width * 0.42f

        // جسم
        drawCircle(Color(0xFF6650A4), r, Offset(cx, cy))
        // وجه
        drawCircle(Color.White, r * 0.75f, Offset(cx, cy))

        when (expression) {
            "happy"    -> drawHappy(cx, cy, r, blinkScale)
            "sad"      -> drawSad(cx, cy, r, blinkScale)
            "surprised"-> drawSurprised(cx, cy, r, blinkScale)
            "sleepy"   -> drawSleepy(cx, cy, r, blinkScale)
            else       -> drawNeutral(cx, cy, r, blinkScale)
        }
    }
}

private fun DrawScope.drawNeutral(cx: Float, cy: Float, r: Float, blink: Float) {
    val ey = cy - r * 0.1f
    drawEye(cx - r * 0.28f, ey, r * 0.1f, blink)
    drawEye(cx + r * 0.28f, ey, r * 0.1f, blink)
    drawSmile(cx, cy + r * 0.15f, r * 0.3f, 0f, 180f)
}

private fun DrawScope.drawHappy(cx: Float, cy: Float, r: Float, blink: Float) {
    val ey = cy - r * 0.1f
    drawEye(cx - r * 0.28f, ey, r * 0.1f, blink)
    drawEye(cx + r * 0.28f, ey, r * 0.1f, blink)
    drawSmile(cx, cy + r * 0.1f, r * 0.35f, 0f, 180f)
}

private fun DrawScope.drawSad(cx: Float, cy: Float, r: Float, blink: Float) {
    val ey = cy - r * 0.1f
    drawEye(cx - r * 0.28f, ey, r * 0.1f, blink)
    drawEye(cx + r * 0.28f, ey, r * 0.1f, blink)
    drawSmile(cx, cy + r * 0.3f, r * 0.3f, 180f, 180f)
}

private fun DrawScope.drawSurprised(cx: Float, cy: Float, r: Float, blink: Float) {
    drawEye(cx - r * 0.28f, cy - r * 0.1f, r * 0.13f, blink)
    drawEye(cx + r * 0.28f, cy - r * 0.1f, r * 0.13f, blink)
    drawCircle(Color(0xFF6650A4), r * 0.1f, Offset(cx, cy + r * 0.25f))
}

private fun DrawScope.drawSleepy(cx: Float, cy: Float, r: Float, blink: Float) {
    val ey = cy - r * 0.1f
    drawEye(cx - r * 0.28f, ey, r * 0.1f, 0.2f)
    drawEye(cx + r * 0.28f, ey, r * 0.1f, 0.2f)
    drawSmile(cx, cy + r * 0.2f, r * 0.25f, 0f, 180f)
}

private fun DrawScope.drawEye(x: Float, y: Float, r: Float, blink: Float) {
    val h = r * blink
    if (h < 0.01f) {
        drawLine(Color(0xFF6650A4), Offset(x - r, y), Offset(x + r, y), r * 0.4f)
        return
    }
    drawOval(Color(0xFF6650A4), Offset(x - r, y - h), androidx.compose.ui.geometry.Size(r * 2, h * 2))
    drawCircle(Color.White, r * 0.35f, Offset(x + r * 0.2f, y - h * 0.3f))
}

private fun DrawScope.drawSmile(cx: Float, cy: Float, r: Float, startAngle: Float, sweepAngle: Float) {
    drawArc(
        color = Color(0xFF6650A4),
        startAngle = startAngle,
        sweepAngle = sweepAngle,
        useCenter = false,
        topLeft = Offset(cx - r, cy - r * 0.5f),
        size = androidx.compose.ui.geometry.Size(r * 2, r),
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = r * 0.18f)
    )
}
