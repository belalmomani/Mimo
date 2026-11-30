package com.mimo.companion.ui

import androidx.compose.foundation.layout.*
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
fun SleepScreen(onBack: () -> Unit) {
    val sleepTracker = Graph.sleep
    var bedHour by remember { mutableIntStateOf(sleepTracker.bedtimeHour) }
    var bedMin by remember { mutableIntStateOf(sleepTracker.bedtimeMin) }
    var wakeHour by remember { mutableIntStateOf(sleepTracker.wakeHour) }
    var wakeMin by remember { mutableIntStateOf(sleepTracker.wakeMin) }
    val lastSleep = remember { sleepTracker.lastSleep() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("🌙 تتبع النوم") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (lastSleep > 0f) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("آخر نوم مسجّل", fontWeight = FontWeight.Bold)
                        Text("${"%.1f".format(lastSleep)} ساعة 🌙", fontSize = 18.sp, fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }

            // Bedtime card
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("وقت النوم 🌙", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { if (bedHour > 0) bedHour-- }, Modifier.size(40.dp), contentPadding = PaddingValues(0.dp)) { Text("−") }
                        Text("%02d".format(bedHour), fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        OutlinedButton(onClick = { if (bedHour < 23) bedHour++ }, Modifier.size(40.dp), contentPadding = PaddingValues(0.dp)) { Text("+") }
                        Text(":", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        OutlinedButton(onClick = { if (bedMin > 0) bedMin -= 5 else bedMin = 55 }, Modifier.size(40.dp), contentPadding = PaddingValues(0.dp)) { Text("−") }
                        Text("%02d".format(bedMin), fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        OutlinedButton(onClick = { bedMin = (bedMin + 5) % 60 }, Modifier.size(40.dp), contentPadding = PaddingValues(0.dp)) { Text("+") }
                    }
                }
            }

            // Wake time card
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("وقت الاستيقاظ ☀️", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { if (wakeHour > 0) wakeHour-- }, Modifier.size(40.dp), contentPadding = PaddingValues(0.dp)) { Text("−") }
                        Text("%02d".format(wakeHour), fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        OutlinedButton(onClick = { if (wakeHour < 23) wakeHour++ }, Modifier.size(40.dp), contentPadding = PaddingValues(0.dp)) { Text("+") }
                        Text(":", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        OutlinedButton(onClick = { if (wakeMin > 0) wakeMin -= 5 else wakeMin = 55 }, Modifier.size(40.dp), contentPadding = PaddingValues(0.dp)) { Text("−") }
                        Text("%02d".format(wakeMin), fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        OutlinedButton(onClick = { wakeMin = (wakeMin + 5) % 60 }, Modifier.size(40.dp), contentPadding = PaddingValues(0.dp)) { Text("+") }
                    }
                }
            }

            val ctx = androidx.compose.ui.platform.LocalContext.current
            Button(
                onClick = {
                    sleepTracker.bedtimeHour = bedHour; sleepTracker.bedtimeMin = bedMin
                    sleepTracker.wakeHour = wakeHour; sleepTracker.wakeMin = wakeMin
                    com.mimo.companion.AlarmScheduler.scheduleSleepAlarms(ctx)
                },
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text("💾 حفظ الإعدادات", fontSize = 16.sp) }

            // Duration preview
            val bedTotal = bedHour * 60 + bedMin
            val wakeTotal = wakeHour * 60 + wakeMin
            val durMin = if (wakeTotal > bedTotal) wakeTotal - bedTotal else (24 * 60 - bedTotal + wakeTotal)
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("مدة النوم المتوقعة")
                    Text("${"%.1f".format(durMin / 60f)} ساعة", fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
