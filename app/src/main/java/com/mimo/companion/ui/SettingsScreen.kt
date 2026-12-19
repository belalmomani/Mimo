package com.mimo.companion.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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

enum class SettingsDestination {
    HOME, STORE, WATER, POMODORO, MOOD, QUOTE, SLEEP,
    CUSTOM_PHRASES, POINTS_HISTORY, NOTIF_SETTINGS, ABOUT,
    VOICE_SETTINGS, AI_SETTINGS, ADMIN, COMPANION, PRAYER, ACTIVITY, HABITS, APPEARANCE
}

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
        SettingsDestination.POINTS_HISTORY  -> { PointsHistoryScreen(onBack = { dest = SettingsDestination.HOME }); return }
        SettingsDestination.NOTIF_SETTINGS  -> { NotificationSettingsScreen(onBack = { dest = SettingsDestination.HOME }); return }
        SettingsDestination.ABOUT           -> { AboutScreen(onBack = { dest = SettingsDestination.HOME }); return }
        SettingsDestination.VOICE_SETTINGS  -> { VoiceSettingsScreen(onBack = { dest = SettingsDestination.HOME }); return }
        SettingsDestination.AI_SETTINGS     -> { AiSettingsScreen(onBack = { dest = SettingsDestination.HOME }); return }
        SettingsDestination.ADMIN           -> { AdminScreen(onBack = { dest = SettingsDestination.HOME }); return }
        SettingsDestination.APPEARANCE      -> { AppearanceScreen(onBack = { dest = SettingsDestination.HOME }); return }
        SettingsDestination.PRAYER          -> { PrayerScreen(onBack = { dest = SettingsDestination.HOME }); return }
        SettingsDestination.ACTIVITY        -> { ActivityScreen(onBack = { dest = SettingsDestination.HOME }); return }
        SettingsDestination.HABITS          -> { HabitsScreen(onBack = { dest = SettingsDestination.HOME }); return }
        SettingsDestination.COMPANION       -> { MimoCompanionScreen(onBack = { dest = SettingsDestination.HOME }); return }
        else -> {}
    }

    val ctx = LocalContext.current
    var showA11yDisclosure by remember { mutableStateOf(false) }
    val darkOverride by Graph.darkThemeOverride

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("الإعدادات") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // ── رصيد النقاط ─────────────────────────────────────────
            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("رصيد النقاط", fontWeight = FontWeight.Bold)
                    Text("$balance ⭐", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
                }
            }

            // ── تبديل الوضع الليلي ───────────────────────────────────
            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("🎨 المظهر", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "تلقائي" to null,
                            "🌞 فاتح" to false,
                            "🌙 داكن" to true
                        ).forEach { (label, value) ->
                            FilterChip(
                                selected = darkOverride == value,
                                onClick  = { Graph.setDarkTheme(value) },
                                label    = { Text(label, fontSize = 13.sp) }
                            )
                        }
                    }
                }
            }

            // ── زر المرافق العاطفي (بارز) ───────────────────────────
            Button(
                onClick = { dest = SettingsDestination.COMPANION },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text("🌸 تحدّث مع Mimo", fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }

            // ── قائمة الأقسام ────────────────────────────────────────
            val buttons = listOf(
                "🏪 متجر Mimo"         to SettingsDestination.STORE,
                "💧 اشرب ماء"          to SettingsDestination.WATER,
                "🍅 وضع التركيز"        to SettingsDestination.POMODORO,
                "😊 مزاجي اليومي"       to SettingsDestination.MOOD,
                "✨ اقتباس اليوم"        to SettingsDestination.QUOTE,
                "🌙 تتبع النوم"          to SettingsDestination.SLEEP,
                "🎛️ مظهر ميمو"           to SettingsDestination.APPEARANCE,
                "🕌 أوقات الصلاة"        to SettingsDestination.PRAYER,
                "🚶 الحركة والمشي"       to SettingsDestination.ACTIVITY,
                "📌 عاداتي وتذكيراتي"    to SettingsDestination.HABITS,
                "💌 العبارات المخصصة"   to SettingsDestination.CUSTOM_PHRASES,
                "📊 سجل النقاط"         to SettingsDestination.POINTS_HISTORY,
                "🔔 إعدادات التنبيهات"  to SettingsDestination.NOTIF_SETTINGS,
                "🔊 الأصوات المخصصة"    to SettingsDestination.VOICE_SETTINGS,
                "🤖 الذكاء الاصطناعي"   to SettingsDestination.AI_SETTINGS,
                "🛡️ لوحة التحكم"        to SettingsDestination.ADMIN,
                "ℹ️ عن Mimo"            to SettingsDestination.ABOUT,
            )
            buttons.forEach { (label, d) ->
                OutlinedButton(onClick = { dest = d }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Text(label, fontSize = 16.sp)
                }
            }

            // ── زر تفعيل Screen Reader ───────────────────────────────
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            OutlinedButton(
                onClick = { showA11yDisclosure = true },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.secondary
                )
            ) {
                Text("♿ تفعيل Screen Reader (إعدادات إمكانية الوصول)", fontSize = 14.sp)
            }
            Text(
                text = "ابحث عن \"Mimo\" في قائمة إمكانية الوصول وفعّله للسماح لـ Mimo بمراقبة الشاشة",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            Spacer(Modifier.height(16.dp))
        }
    }

    if (showA11yDisclosure) {
        AlertDialog(
            onDismissRequest = { showA11yDisclosure = false },
            title = { Text("إفصاح عن استخدام خدمة إمكانية الوصول") },
            text = {
                Text(
                    "تتيح هذه الميزة (اختيارية) لـ Mimo معرفة اسم التطبيق المفتوح حالياً فقط " +
                    "ليعلّق عليه بعبارة ودّية (مثل يوتيوب أو واتساب).\n\n" +
                    "• لا نقرأ نصوص الشاشة ولا الرسائل ولا كلمات المرور.\n" +
                    "• لا نجمع هذه المعلومات ولا نخزّنها ولا نرسلها لأي جهة.\n" +
                    "• يمكنك إيقافها في أي وقت من إعدادات إمكانية الوصول.\n\n" +
                    "هل توافق على المتابعة؟"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showA11yDisclosure = false
                    ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    })
                }) { Text("أوافق") }
            },
            dismissButton = { TextButton(onClick = { showA11yDisclosure = false }) { Text("لا") } }
        )
    }
}
