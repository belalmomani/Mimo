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
import com.mimo.companion.focus.PomodoroState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PomodoroScreen(onBack: () -> Unit) {
    val pomState by Graph.pomodoro.state.collectAsState()
    val secondsLeft by Graph.pomodoro.secondsLeft.collectAsState()
    val sessionCount by Graph.pomodoro.sessionCount.collectAsState()

    val isRunning = pomState != PomodoroState.IDLE
    val isBreak = pomState == PomodoroState.SHORT_BREAK || pomState == PomodoroState.LONG_BREAK
    var workMin by remember { mutableIntStateOf(Graph.pomodoro.workMinutes) }
    val breakMin = Graph.pomodoro.shortBreakMinutes

    val totalSecs = if (isBreak) breakMin * 60f else workMin * 60f
    val progress = if (totalSecs > 0 && isRunning) 1f - (secondsLeft / totalSecs) else 0f

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("🍅 وضع التركيز") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = when {
                    isBreak -> MaterialTheme.colorScheme.secondaryContainer
                    isRunning -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surfaceVariant
                },
                modifier = Modifier.size(220.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            when (pomState) {
                                PomodoroState.WORK -> "تركيز 🍅"
                                PomodoroState.SHORT_BREAK -> "استراحة قصيرة ☕"
                                PomodoroState.LONG_BREAK -> "استراحة طويلة 🛋️"
                                PomodoroState.IDLE -> "جاهز"
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (isRunning) formatTime(secondsLeft) else "%02d:00".format(workMin),
                            fontSize = 52.sp, fontWeight = FontWeight.ExtraBold,
                            color = if (isBreak) MaterialTheme.colorScheme.secondary
                                    else MaterialTheme.colorScheme.primary
                        )
                        Text("دورة ${sessionCount + 1}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(8.dp)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!isRunning) {
                    Button(onClick = { Graph.pomodoro.start() }, modifier = Modifier.weight(1f).height(52.dp)) {
                        Text("▶ ابدأ", fontSize = 16.sp)
                    }
                } else {
                    Button(onClick = { Graph.pomodoro.stop() }, modifier = Modifier.weight(1f).height(52.dp)) {
                        Text("⏹ إيقاف", fontSize = 16.sp)
                    }
                }
                OutlinedButton(onClick = { Graph.pomodoro.stop() }, modifier = Modifier.weight(1f).height(52.dp)) {
                    Text("↺ إعادة", fontSize = 16.sp)
                }
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("الإعدادات", fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("وقت التركيز:", modifier = Modifier.weight(1f))
                        OutlinedButton(
                            onClick = { if (workMin > 5) { workMin -= 5; Graph.pomodoro.workMinutes = workMin } },
                            contentPadding = PaddingValues(0.dp), modifier = Modifier.size(36.dp)
                        ) { Text("−") }
                        Text(" ${workMin} د ", fontWeight = FontWeight.Bold)
                        OutlinedButton(
                            onClick = { workMin += 5; Graph.pomodoro.workMinutes = workMin },
                            contentPadding = PaddingValues(0.dp), modifier = Modifier.size(36.dp)
                        ) { Text("+") }
                    }
                }
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("دورات مكتملة")
                    Text("$sessionCount 🍅", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun formatTime(seconds: Int): String = "%02d:%02d".format(seconds / 60, seconds % 60)
