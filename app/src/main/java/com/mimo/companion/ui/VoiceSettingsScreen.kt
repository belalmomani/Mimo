package com.mimo.companion.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mimo.companion.Graph
import com.mimo.companion.tts.VoiceEvent
import com.mimo.companion.tts.VoiceProfile

/** اسم عربي لكل حدث */
private fun VoiceEvent.arabicName() = when (this) {
    VoiceEvent.TAP            -> "👆 ضغطة على Mimo"
    VoiceEvent.WATER          -> "💧 شرب ماء"
    VoiceEvent.WATER_GOAL     -> "💧✅ إتمام هدف الماء"
    VoiceEvent.MOOD_GREAT     -> "😄 مزاج: رائع"
    VoiceEvent.MOOD_GOOD      -> "🙂 مزاج: جيد"
    VoiceEvent.MOOD_OKAY      -> "😐 مزاج: عادي"
    VoiceEvent.MOOD_TIRED     -> "😴 مزاج: متعب"
    VoiceEvent.MOOD_STRESSED  -> "😟 مزاج: متوتر"
    VoiceEvent.MOOD_SAD       -> "😢 مزاج: حزين"
    VoiceEvent.POMODORO_START -> "🍅 بدء بومودورو"
    VoiceEvent.POMODORO_BREAK -> "☕ راحة بومودورو"
    VoiceEvent.POMODORO_DONE  -> "🎉 إتمام جلسة"
    VoiceEvent.SLEEP_BED      -> "🌙 وقت النوم"
    VoiceEvent.SLEEP_WAKE     -> "☀️ وقت الاستيقاظ"
    VoiceEvent.MORNING        -> "✨ اقتباس الصباح"
    VoiceEvent.REMINDER       -> "🔔 تذكير عام"
    VoiceEvent.MOOD_REMINDER  -> "😊 تذكير المزاج"
    VoiceEvent.AI_REPLY       -> "🤖 رد الذكاء الاصطناعي"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceSettingsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var editingEvent by remember { mutableStateOf<VoiceEvent?>(null) }
    var saved by remember { mutableStateOf(false) }

    // حوار التعديل
    editingEvent?.let { event ->
        var draft by remember(event) { mutableStateOf(VoiceProfile.getText(ctx, event)) }
        AlertDialog(
            onDismissRequest = { editingEvent = null },
            title = { Text(event.arabicName()) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("العبارة التي سيقولها Mimo عند هذا الحدث:",
                        fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        placeholder = { Text(VoiceProfile.allDefaults()[event] ?: "") }
                    )
                    // زر تجربة الصوت
                    OutlinedButton(
                        onClick = { Graph.voice(draft.ifBlank { VoiceProfile.getText(ctx, event) }) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("🔊 تجربة الصوت") }
                }
            },
            confirmButton = {
                Button(onClick = {
                    VoiceProfile.setText(ctx, event, draft)
                    editingEvent = null
                    saved = true
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { editingEvent = null }) { Text("إلغاء") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("🔊 إعدادات الأصوات") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
                actions = {
                    TextButton(onClick = {
                        VoiceProfile.resetAll(ctx)
                        saved = true
                    }) { Text("إعادة ضبط") }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (saved) {
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                    Text("✅ تم الحفظ", modifier = Modifier.padding(12.dp),
                        color = MaterialTheme.colorScheme.onSecondaryContainer, fontWeight = FontWeight.Medium)
                }
            }
            Text(
                "اضغط على أي حدث لتخصيص العبارة الصوتية",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(VoiceEvent.entries.filter { it != VoiceEvent.AI_REPLY }) { event ->
                    val currentText = VoiceProfile.getText(ctx, event)
                    Surface(
                        onClick = { editingEvent = event; saved = false },
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(event.arabicName(), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text(
                                    currentText.ifBlank { "—" },
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            // زر تشغيل سريع
                            IconButton(onClick = { Graph.voice(currentText) }) {
                                Text("🔊", fontSize = 18.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
