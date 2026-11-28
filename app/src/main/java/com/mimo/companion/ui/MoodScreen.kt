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
import com.mimo.companion.domain.mood.MoodLevel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoodScreen(onBack: () -> Unit) {
    val entries by Graph.mood.entries.collectAsState()
    val todayEntry = Graph.mood.todayEntry()
    val fmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("😊 مزاجي اليومي") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("كيف حالك اليوم؟", fontSize = 22.sp, fontWeight = FontWeight.Bold)

            MoodLevel.entries.forEach { level ->
                val selected = todayEntry?.level == level
                Surface(
                    onClick = {
                        Graph.mood.log(level)
                        Graph.onMoodLogged(level)
                    },
                    shape = MaterialTheme.shapes.medium,
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(level.emoji, fontSize = 28.sp)
                        Text(
                            level.labelAr, fontSize = 16.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (selected) {
                            Spacer(Modifier.weight(1f))
                            Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (entries.size > 1) {
                Spacer(Modifier.height(4.dp))
                Text("السجل الأخير", fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.Start))
                entries.takeLast(5).reversed().forEach { entry ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(fmt.format(Date(entry.timestamp)), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${entry.level.emoji} ${entry.level.labelAr}")
                    }
                }
            }
        }
    }
}
