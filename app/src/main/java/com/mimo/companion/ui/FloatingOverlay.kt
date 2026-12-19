package com.mimo.companion.ui

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun FloatingOverlay(bubbleText: String, isBubbleVisible: Boolean, activeShapeId: String = "s01", expression: String = "neutral", sizeDp: Int = 96, alpha: Float = 1f, onLongPress: () -> Unit = {}, onTap: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        AnimatedVisibility(
            visible = isBubbleVisible,
            enter = fadeIn() + slideInVertically(),
            exit = fadeOut() + slideOutVertically()
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 220.dp)
                    .background(Color(0xEE6650A4), RoundedCornerShape(12.dp))
                    .padding(10.dp)
            ) {
                Text(
                    text = bubbleText,
                    color = Color.White,
                    fontSize = 13.sp,
                    style = MaterialTheme.typography.bodySmall.copy(
                        textDirection = TextDirection.Rtl
                    )
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        MimoCharacter(expression = expression, shapeId = activeShapeId, size = sizeDp.dp, alpha = alpha, onLongPress = onLongPress, onTap = onTap)
    }
}
