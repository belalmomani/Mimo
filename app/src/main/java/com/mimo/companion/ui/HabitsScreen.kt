package com.mimo.companion.ui

import android.app.TimePickerDialog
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
import com.mimo.companion.habits.*

private val DAYS = listOf("أحد", "اثنين", "ثلاثاء", "أربعاء", "خميس", "جمعة", "سبت")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var list by remember { mutableStateOf(HabitStore.all(ctx)) }
    var editing by remember { mutableStateOf<Habit?>(null) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("📌 عاداتي وتذكيراتي") },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { editing = Habit(HabitStore.newId(ctx), "", hour = 9, minute = 0) }) { Text("+ عادة جديدة") }
        }
    ) { pad ->
        if (list.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(pad).padding(24.dp), contentAlignment = Alignment.Center) {
                Text("أضف أي تذكير تحتاجه: دواء، دراسة، سقي النباتات، رياضة…\nوسيذكّرك ميمو في وقته.", fontSize = 15.sp)
            }
        } else LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(list, key = { it.id }) { h ->
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceVariant, onClick = { editing = h }) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(h.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            val days = if (h.daysMask == 127) "كل يوم" else DAYS.filterIndexed { i, _ -> (h.daysMask shr i) and 1 == 1 }.joinToString("، ")
                            Text("%02d:%02d · %s".format(h.hour, h.minute, days), fontSize = 12.sp)
                        }
                        Switch(checked = h.enabled, onCheckedChange = {
                            HabitStore.upsert(ctx, h.copy(enabled = it)); list = HabitStore.all(ctx)
                        })
                    }
                }
            }
        }
    }

    editing?.let { h ->
        var name by remember(h.id) { mutableStateOf(h.name) }
        var msg by remember(h.id) { mutableStateOf(h.message) }
        var hour by remember(h.id) { mutableIntStateOf(h.hour) }
        var minute by remember(h.id) { mutableIntStateOf(h.minute) }
        var mask by remember(h.id) { mutableIntStateOf(h.daysMask) }
        var mode by remember(h.id) { mutableStateOf(h.mode) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (h.name.isBlank()) "عادة جديدة" else "تعديل العادة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("الاسم") }, singleLine = true)
                    OutlinedTextField(msg, { msg = it }, label = { Text("ما يقوله ميمو (اختياري)") }, singleLine = true)
                    OutlinedButton(onClick = {
                        TimePickerDialog(ctx, { _, hh, mm -> hour = hh; minute = mm }, hour, minute, true).show()
                    }) { Text("🕐 الوقت: %02d:%02d".format(hour, minute)) }
                    Text("الأيام", fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        DAYS.forEachIndexed { i, d ->
                            FilterChip(selected = (mask shr i) and 1 == 1, onClick = { mask = mask xor (1 shl i) }, label = { Text(d.take(2), fontSize = 10.sp) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        HabitMode.values().forEach { m -> FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m.labelAr, fontSize = 10.sp) }) }
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = name.isNotBlank() && mask != 0, onClick = {
                    HabitStore.upsert(ctx, h.copy(name = name.trim(), message = msg.trim(), hour = hour, minute = minute, daysMask = mask, mode = mode))
                    list = HabitStore.all(ctx); editing = null
                }) { Text("حفظ") }
            },
            dismissButton = {
                Row {
                    if (list.any { it.id == h.id }) TextButton(onClick = { HabitStore.delete(ctx, h.id); list = HabitStore.all(ctx); editing = null }) {
                        Text("حذف", color = MaterialTheme.colorScheme.error)
                    }
                    TextButton(onClick = { editing = null }) { Text("إلغاء") }
                }
            }
        )
    }
}
