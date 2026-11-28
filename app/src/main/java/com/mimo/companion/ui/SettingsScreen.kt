package com.mimo.companion.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mimo.companion.Graph

enum class SettingsDestination { HOME, STORE, WATER, POMODORO, MOOD, QUOTE, SLEEP, CUSTOM_PHRASES, POINTS_HISTORY }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    var dest by remember { mutableStateOf(SettingsDestination.HOME) }
    val balance by Graph.points.balance.collectAsState()

    when (dest) {
        SettingsDestination.STORE          -> { StoreScreen(onBack = { dest = SettingsDestination.HOME }); return }
        SettingsDestination.WATER          -> { WaterScreen(onBack = { dest = SettingsDestination.HOME }); return }
        SettingsDestination.POMODORO       -> { PomodoroScreen(onBack = { dest = SettingsDestination.HOME }); return }
        SettingsDestination.MOOD           -> { MoodScreen(onBack = { dest = SettingsDestination.HOME }); return }
        SettingsDestination.QUOTE          -> { QuoteScreen(onBack = { dest = SettingsDestination.HOME }); return }
        SettingsDestination.SLEEP          -> { SleepScreen(onBack = { dest = SettingsDestination.HOME }); return }
        SettingsDestination.CUSTOM_PHRASES -> { CustomPhrasesScreen(onBack = { dest = SettingsDestination.HOME }); return }
        SettingsDestination.POINTS_HISTORY -> { PointsHistoryScreen(onBack = { dest = SettingsDestination.HOME }); return }
        else -> {}
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("الإعدادات") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("رصيد النقاط", fontWeight = FontWeight.Bold)
                    Text("$balance ⭐", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
                }
            }

            val buttons = listOf(
                "🏪 متجر Mimo"         to SettingsDestination.STORE,
                "💧 اشرب ماء"          to SettingsDestination.WATER,
                "🍅 وضع التركيز"        to SettingsDestination.POMODORO,
                "😊 مزاجي اليومي"       to SettingsDestination.MOOD,
                "✨ اقتباس اليوم"        to SettingsDestination.QUOTE,
                "🌙 تتبع النوم"          to SettingsDestination.SLEEP,
                "💌 العبارات المخصصة"   to SettingsDestination.CUSTOM_PHRASES,
                "📊 سجل النقاط"         to SettingsDestination.POINTS_HISTORY,
            )
            buttons.forEach { (label, d) ->
                OutlinedButton(onClick = { dest = d }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Text(label, fontSize = 16.sp)
                }
            }
        }
    }
}
