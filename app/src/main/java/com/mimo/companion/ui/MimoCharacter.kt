package com.mimo.companion.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mimo.companion.Graph
import com.mimo.companion.R
import kotlinx.coroutines.delay
import kotlin.random.Random

/**
 * وجه ميمو الحقيقي — مأخوذ من الصورة المرجعية (20 تعبيراً بخلفية شفافة).
 * face_01 .. face_20 داخل res/drawable-nodpi
 *
 * ترتيب الصور كما في اللوحة الأصلية (من اليسار لليمين، من الأعلى للأسفل):
 *  1 ابتسامة (الأساسي)   2 غمزة سعيدة   3 دهشة صغيرة   4 ماكر      5 حزين
 *  6 نعسان               7 لسان          8 ضحك          9 مبتسم     10 غاضب
 * 11 دهشة (فم مفتوح)    12 نظرة جانبية  13 حيرة        14 ضحكة كبيرة 15 قلق
 * 16 نظارة شمسية         17 قبلة وقلب    18 قلق/عرق      19 تثاؤب     20 عيون نجوم
 */
private val FACE_IDS = intArrayOf(
    R.drawable.face_01, R.drawable.face_02, R.drawable.face_03, R.drawable.face_04, R.drawable.face_05,
    R.drawable.face_06, R.drawable.face_07, R.drawable.face_08, R.drawable.face_09, R.drawable.face_10,
    R.drawable.face_11, R.drawable.face_12, R.drawable.face_13, R.drawable.face_14, R.drawable.face_15,
    R.drawable.face_16, R.drawable.face_17, R.drawable.face_18, R.drawable.face_19, R.drawable.face_20
)

/** رقم الوجه (1..20) من معرّف الشكل s01..s20 */
fun faceIndexOf(shapeId: String): Int =
    (shapeId.removePrefix("s").toIntOrNull() ?: 1).coerceIn(1, 20)

fun faceResOf(index: Int): Int = FACE_IDS[(index - 1).coerceIn(0, 19)]

/** التعبير المطلوب من نظام السياق → رقم وجه. null = ابقَ على وجه الشكل النشط */
fun faceForExpression(expression: String): Int? = when (expression) {
    "happy"     -> 2
    "laugh"     -> 14
    "surprised" -> 11
    "curious"   -> 4
    "thinking"  -> 13
    "sad"       -> 5
    "worried"   -> 15
    "sleepy"    -> 6
    "yawn"      -> 19
    "angry"     -> 10
    "love"      -> 17
    "cool"      -> 16
    "excited"   -> 20
    "playful"   -> 7
    else        -> null
}

/** وجه ثابت (للمتجر والمعاينة) */
@Composable
fun FaceImage(shapeId: String, size: Dp, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(faceResOf(faceIndexOf(shapeId))),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

// وجوه عيونها مغلقة أصلاً — لا نُجري عليها رمشاً
private val EYES_CLOSED = setOf(2, 6, 8, 14, 16, 17, 19)

@Composable
fun MimoCharacter(
    expression: String = "neutral",
    shapeId: String = "s01",
    size: Dp = 96.dp,
    alpha: Float = 1f,
    onLongPress: () -> Unit = {},
    onTap: () -> Unit = {}
) {
    val baseIndex = faceIndexOf(shapeId)
    val exprIndex = faceForExpression(expression)
    val isSpeaking = Graph.isBubbleVisible.value

    var blink by remember { mutableStateOf(false) }
    var talkOpen by remember { mutableStateOf(false) }

    // رمش طبيعي بفواصل عشوائية
    LaunchedEffect(baseIndex, exprIndex) {
        while (true) {
            delay(Random.nextLong(2500, 6000))
            if ((exprIndex ?: baseIndex) !in EYES_CLOSED) {
                blink = true; delay(110); blink = false
                if (Random.nextInt(5) == 0) { delay(160); blink = true; delay(100); blink = false }
            }
        }
    }
    // حركة الفم أثناء الكلام (تقريبية، مرتبطة بظهور الفقاعة)
    LaunchedEffect(isSpeaking) {
        if (!isSpeaking) { talkOpen = false; return@LaunchedEffect }
        while (true) { talkOpen = !talkOpen; delay(Random.nextLong(160, 260)) }
    }

    val shown = when {
        blink -> 6
        isSpeaking && talkOpen && (exprIndex ?: baseIndex) !in EYES_CLOSED -> 11
        else -> exprIndex ?: baseIndex
    }

    // الطفو يقرأ داخل graphicsLayer فقط => لا إعادة تركيب ولا قياس أثناء السحب
    val transition = rememberInfiniteTransition(label = "float")
    val floatY = transition.animateFloat(
        initialValue = 0f, targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(2000, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "floatY"
    )

    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer { translationY = floatY.value * density; this.alpha = alpha }
            .pointerInput(Unit) { detectTapGestures(onTap = { onTap() }, onLongPress = { onLongPress() }) }
    ) {
        Crossfade(targetState = shown, animationSpec = tween(90), label = "face") { idx ->
            Image(
                painter = painterResource(faceResOf(idx)),
                contentDescription = "Mimo",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(size)
            )
        }
    }
}
