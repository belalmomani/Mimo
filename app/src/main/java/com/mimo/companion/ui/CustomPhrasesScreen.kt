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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mimo.companion.Graph
import com.mimo.companion.domain.custom.PhraseEvent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomPhrasesScreen(onBack: () -> Unit) {
    val phrases by Graph.customPhrases.phrases.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("💌 العبارات المخصصة") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
                actions = {
                    TextButton(onClick = { showAddDialog = true }) {
                        Text("+ إضافة", fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    ) { padding ->
        if (phrases.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("💌", fontSize = 48.sp)
                    Text("لا توجد عبارات بعد", style = MaterialTheme.typography.bodyLarge)
                    Button(onClick = { showAddDialog = true }) { Text("+ أضف عبارة") }
                }
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
                item { Spacer(Modifier.height(8.dp)) }
                items(phrases, key = { it.id }) { phrase ->
                    PhraseCard(
                        phrase = phrase,
                        onDelete = { Graph.customPhrases.remove(phrase.id) },
                        onToggle = { Graph.customPhrases.toggle(phrase.id) }
                    )
                    Spacer(Modifier.height(8.dp))
                }
                item { Spacer(Modifier.height(80.dp)) }
            }
        }
    }

    if (showAddDialog) {
        AddPhraseDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { text, event ->
                Graph.customPhrases.add(text, event)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun PhraseCard(phrase: CustomPhrase, onDelete: () -> Unit, onToggle: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (phrase.enabled) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(phrase.text, fontWeight = FontWeight.Medium)
                Text(eventLabel(phrase.event), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (phrase.scheduledHour >= 0)
                    Text("⏰ %02d:%02d".format(phrase.scheduledHour, phrase.scheduledMinute),
                        style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = phrase.enabled, onCheckedChange = { onToggle() })
            Spacer(Modifier.width(4.dp))
            IconButton(onClick = onDelete) { Text("🗑", fontSize = 16.sp) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddPhraseDialog(onDismiss: () -> Unit, onAdd: (String, PhraseEvent) -> Unit) {
    var text by remember { mutableStateOf("") }
    var selectedEvent by remember { mutableStateOf(PhraseEvent.MORNING) }
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة عبارة جديدة") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = text, onValueChange = { text = it },
                    label = { Text("نص العبارة") },
                    modifier = Modifier.fillMaxWidth(), maxLines = 3
                )
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                    OutlinedTextField(
                        value = eventLabel(selectedEvent), onValueChange = {},
                        readOnly = true, label = { Text("الحدث") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        PhraseEvent.entries.forEach { e ->
                            DropdownMenuItem(text = { Text(eventLabel(e)) },
                                onClick = { selectedEvent = e; expanded = false })
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (text.isNotBlank()) onAdd(text.trim(), selectedEvent) }) {
                Text("إضافة")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

private fun eventLabel(event: PhraseEvent): String = when (event) {
    PhraseEvent.MORNING   -> "🌅 صباح"
    PhraseEvent.AFTERNOON -> "☀️ ظهر"
    PhraseEvent.EVENING   -> "🌆 مساء"
    PhraseEvent.NIGHT     -> "🌙 ليل"
    PhraseEvent.RANDOM    -> "🎲 عشوائي"
    PhraseEvent.SCHEDULE  -> "⏰ مجدوَل"
    PhraseEvent.REMINDER  -> "🔔 تذكير"
    PhraseEvent.SLEEP     -> "🛏 نوم"
}
