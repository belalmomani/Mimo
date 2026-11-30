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

/** خريطة ألوان الأشكال — s01 هو اللون الافتراضي */
fun shapeColor(shapeId: String): Long = when (shapeId) {
    "s01" -> 0xFF6650A4L  // بنفسجي كلاسيكي
    "s02" -> 0xFFE91E8CL  // وردي
    "s03" -> 0xFF29B6F6L  // سماوي
    "s04" -> 0xFF4CAF50L  // أخضر
    "s05" -> 0xFFFF9800L  // برتقالي
    "s06" -> 0xFFE53935L  // أحمر
    "s07" -> 0xFFFDD835L  // أصفر
    "s08" -> 0xFF90A4AEL  // فضي
    "s09" -> 0xFFFFB300L  // ذهبي
    "s10" -> 0xFF80DEEAL  // كريستال
    "s11" -> 0xFF7E57C2L  // قمر
    "s12" -> 0xFFAB47BCL  // نجمة
    "s13" -> 0xFFFF7043L  // شمس
    "s14" -> 0xFF1A237EL  // كون
    "s15" -> 0xFF00BCD4L  // ماسة
    "s16" -> 0xFF388E3CL  // غابة
    "s17" -> 0xFF0288D1L  // بحر
    "s18" -> 0xFFB3E5FCL  // جليد
    "s19" -> 0xFFDD2C00L  // نار
    "s20" -> 0xFFFFD700L  // أسطوري
    else  -> 0xFF6650A4L
}

@Composable
fun MimoCharacter(expression: String = "neutral", shapeId: String = "s01", onTap: () -> Unit = {}) {
    val bodyColor = Color(shapeColor(shapeId))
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
        drawCircle(bodyColor, r, Offset(cx, cy))
        // وجه
        drawCircle(Color.White, r * 0.75f, Offset(cx, cy))

        when (expression) {
            "happy"    -> drawHappy(cx, cy, r, blinkScale, bodyColor)
            "sad"      -> drawSad(cx, cy, r, blinkScale, bodyColor)
            "surprised"-> drawSurprised(cx, cy, r, blinkScale, bodyColor)
            "sleepy"   -> drawSleepy(cx, cy, r, blinkScale, bodyColor)
            else       -> drawNeutral(cx, cy, r, blinkScale, bodyColor)
        }
    }
}

private fun DrawScope.drawNeutral(cx: Float, cy: Float, r: Float, blink: Float, c: Color) {
    val ey = cy - r * 0.1f
    drawEye(cx - r * 0.28f, ey, r * 0.1f, blink, c)
    drawEye(cx + r * 0.28f, ey, r * 0.1f, blink, c)
    drawSmile(cx, cy + r * 0.15f, r * 0.3f, 0f, 180f, c)
}

private fun DrawScope.drawHappy(cx: Float, cy: Float, r: Float, blink: Float, c: Color) {
    val ey = cy - r * 0.1f
    drawEye(cx - r * 0.28f, ey, r * 0.1f, blink, c)
    drawEye(cx + r * 0.28f, ey, r * 0.1f, blink, c)
    drawSmile(cx, cy + r * 0.1f, r * 0.35f, 0f, 180f, c)
}

private fun DrawScope.drawSad(cx: Float, cy: Float, r: Float, blink: Float, c: Color) {
    val ey = cy - r * 0.1f
    drawEye(cx - r * 0.28f, ey, r * 0.1f, blink, c)
    drawEye(cx + r * 0.28f, ey, r * 0.1f, blink, c)
    drawSmile(cx, cy + r * 0.3f, r * 0.3f, 180f, 180f, c)
}

private fun DrawScope.drawSurprised(cx: Float, cy: Float, r: Float, blink: Float, c: Color) {
    drawEye(cx - r * 0.28f, cy - r * 0.1f, r * 0.13f, blink, c)
    drawEye(cx + r * 0.28f, cy - r * 0.1f, r * 0.13f, blink, c)
    drawCircle(c, r * 0.1f, Offset(cx, cy + r * 0.25f))
}

private fun DrawScope.drawSleepy(cx: Float, cy: Float, r: Float, blink: Float, c: Color) {
    val ey = cy - r * 0.1f
    drawEye(cx - r * 0.28f, ey, r * 0.1f, 0.2f, c)
    drawEye(cx + r * 0.28f, ey, r * 0.1f, 0.2f, c)
    drawSmile(cx, cy + r * 0.2f, r * 0.25f, 0f, 180f, c)
}

private fun DrawScope.drawEye(x: Float, y: Float, r: Float, blink: Float, c: Color) {
    val h = r * blink
    if (h < 0.01f) {
        drawLine(c, Offset(x - r, y), Offset(x + r, y), r * 0.4f)
        return
    }
    drawOval(c, Offset(x - r, y - h), androidx.compose.ui.geometry.Size(r * 2, h * 2))
    drawCircle(Color.White, r * 0.35f, Offset(x + r * 0.2f, y - h * 0.3f))
}

private fun DrawScope.drawSmile(cx: Float, cy: Float, r: Float, startAngle: Float, sweepAngle: Float, c: Color) {
    drawArc(
        color = c,
        startAngle = startAngle,
        sweepAngle = sweepAngle,
        useCenter = false,
        topLeft = Offset(cx - r, cy - r * 0.5f),
        size = androidx.compose.ui.geometry.Size(r * 2, r),
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = r * 0.18f)
    )
}
