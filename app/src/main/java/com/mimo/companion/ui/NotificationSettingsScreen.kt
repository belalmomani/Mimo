package com.mimo.companion.ui

import android.content.Context
import androidx.compose.foundation.layout.*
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
import com.mimo.companion.AlarmScheduler
import com.mimo.companion.Graph

private const val PREFS = "mimo_notif_settings"
private const val KEY_WATER_INTERVAL = "water_interval_min"
private const val KEY_WATER_ON       = "water_on"
private const val KEY_MOOD_ON        = "mood_on"
private const val KEY_QUOTE_ON       = "quote_on"
private const val KEY_SLEEP_ON       = "sleep_on"

/** قراءة/كتابة إعدادات التنبيهات من SharedPreferences */
object NotifSettings {
    fun waterIntervalMin(ctx: Context): Int =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_WATER_INTERVAL, 60)

    fun setWaterInterval(ctx: Context, min: Int) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt(KEY_WATER_INTERVAL, min).apply()
    }

    fun isOn(ctx: Context, key: String, default: Boolean = true): Boolean =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(key, default)

    fun setOn(ctx: Context, key: String, value: Boolean) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(key, value).apply()
    }

    val WATER_ON  get() = KEY_WATER_ON
    val MOOD_ON   get() = KEY_MOOD_ON
    val QUOTE_ON  get() = KEY_QUOTE_ON
    val SLEEP_ON  get() = KEY_SLEEP_ON
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationSettingsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current

    var waterInterval by remember { mutableIntStateOf(NotifSettings.waterIntervalMin(ctx)) }
    var waterOn  by remember { mutableStateOf(NotifSettings.isOn(ctx, NotifSettings.WATER_ON)) }
    var moodOn   by remember { mutableStateOf(NotifSettings.isOn(ctx, NotifSettings.MOOD_ON)) }
    var quoteOn  by remember { mutableStateOf(NotifSettings.isOn(ctx, NotifSettings.QUOTE_ON)) }
    var sleepOn  by remember { mutableStateOf(NotifSettings.isOn(ctx, NotifSettings.SLEEP_ON)) }

    var saved by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("🔔 إعدادات التنبيهات") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // ── قسم الماء ──────────────────────────────────────────────
            SectionCard(title = "💧 تذكير الماء") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("تفعيل", modifier = Modifier.weight(1f))
                    Switch(checked = waterOn, onCheckedChange = { waterOn = it; saved = false })
                }
                if (waterOn) {
                    Spacer(Modifier.height(8.dp))
                    Text("فترة التذكير", fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(30, 60, 90).forEach { min ->
                            FilterChip(
                                selected = waterInterval == min,
                                onClick  = { waterInterval = min; saved = false },
                                label    = { Text("كل $min د") }
                            )
                        }
                    }
                }
            }

            // ── مزاج ──────────────────────────────────────────────────
            SectionCard(title = "😊 تذكير المزاج (٨ مساءً)") {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("تفعيل", modifier = Modifier.weight(1f))
                    Switch(checked = moodOn, onCheckedChange = { moodOn = it; saved = false })
                }
            }

            // ── اقتباس ────────────────────────────────────────────────
            SectionCard(title = "✨ اقتباس الصباح (٨ صباحاً)") {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("تفعيل", modifier = Modifier.weight(1f))
                    Switch(checked = quoteOn, onCheckedChange = { quoteOn = it; saved = false })
                }
            }

            // ── نوم ───────────────────────────────────────────────────
            SectionCard(title = "🌙 تنبيه النوم والاستيقاظ") {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("تفعيل", modifier = Modifier.weight(1f))
                    Switch(checked = sleepOn, onCheckedChange = { sleepOn = it; saved = false })
                }
            }

            // ── زر الحفظ ─────────────────────────────────────────────
            Button(
                onClick = {
                    NotifSettings.setWaterInterval(ctx, waterInterval)
                    NotifSettings.setOn(ctx, NotifSettings.WATER_ON,  waterOn)
                    NotifSettings.setOn(ctx, NotifSettings.MOOD_ON,   moodOn)
                    NotifSettings.setOn(ctx, NotifSettings.QUOTE_ON,  quoteOn)
                    NotifSettings.setOn(ctx, NotifSettings.SLEEP_ON,  sleepOn)
                    // أعد جدولة الكل
                    AlarmScheduler.scheduleAll(ctx)
                    saved = true
                },
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text("💾 حفظ وتطبيق", fontSize = 16.sp) }

            if (saved) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "✅ تم حفظ الإعدادات وإعادة جدولة التنبيهات",
                        modifier = Modifier.padding(12.dp),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            content()
        }
    }
}
