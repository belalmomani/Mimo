package com.mimo.companion.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mimo.companion.Graph

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceScreen(onBack: () -> Unit) {
    var size by remember { mutableFloatStateOf(Graph.charSizeDp.value.toFloat()) }
    var alpha by remember { mutableFloatStateOf(Graph.charAlpha.value) }
    var autoHide by remember { mutableStateOf(Graph.autoHideEnabled) }
    val activeId by Graph.storeRepo.activeShapeId.collectAsState()

    Scaffold(topBar = {
        TopAppBar(title = { Text("🎛️ مظهر ميمو") },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } })
    }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {

            Box(Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                MimoCharacter(shapeId = activeId, size = size.dp, alpha = alpha)
            }

            Text("الحجم: ${size.toInt()}", fontWeight = FontWeight.SemiBold)
            Slider(value = size, onValueChange = { size = it }, valueRange = 56f..160f,
                onValueChangeFinished = { Graph.setCharSize(size.toInt()) })

            Text("الشفافية: ${(alpha * 100).toInt()}%", fontWeight = FontWeight.SemiBold)
            Slider(value = alpha, onValueChange = { alpha = it }, valueRange = 0.3f..1f,
                onValueChangeFinished = { Graph.setCharAlpha(alpha) })

            HorizontalDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("إخفاء تلقائي أثناء الفيديو والألعاب", fontWeight = FontWeight.SemiBold)
                    Text("يعمل فقط إذا فعّلت قارئ الشاشة (اختياري) من الإعدادات", fontSize = 11.sp)
                }
                Switch(checked = autoHide, onCheckedChange = { autoHide = it; Graph.setAutoHide(it) })
            }

            HorizontalDivider()
            Text("إخفاء مؤقت", fontWeight = FontWeight.SemiBold)
            Text("اضغط مطولاً على ميمو لإخفائه 30 دقيقة، أو اختر هنا:", fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 30, 60).forEach { m -> OutlinedButton(onClick = { Graph.hideFor(m) }) { Text("$m د") } }
                Button(onClick = { Graph.hideFor(0) }) { Text("إظهار الآن") }
            }
            Text("ملاحظة: بعد الإخفاء اليدوي سيعود ميمو تلقائياً بعد المدة.", fontSize = 11.sp)
        }
    }
}
