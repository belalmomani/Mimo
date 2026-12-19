package com.mimo.companion.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import com.mimo.companion.activity.StepTracker
import com.mimo.companion.quiet.QuietHours

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var enabled by remember { mutableStateOf(StepTracker.enabled(ctx)) }
    var goal by remember { mutableIntStateOf(StepTracker.goal(ctx)) }
    var idle by remember { mutableIntStateOf(StepTracker.idleMinutes(ctx)) }
    var quietOn by remember { mutableStateOf(QuietHours.enabled(ctx)) }
    var qStart by remember { mutableIntStateOf(QuietHours.startHour(ctx)) }
    var qEnd by remember { mutableIntStateOf(QuietHours.endHour(ctx)) }
    var denied by remember { mutableStateOf(false) }
    val steps by StepTracker.todaySteps

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) { StepTracker.setEnabled(ctx, true); enabled = true; StepTracker.start(ctx); denied = false }
        else { StepTracker.setEnabled(ctx, false); enabled = false; denied = true }
    }

    fun turnOn(v: Boolean) {
        if (!v) { StepTracker.setEnabled(ctx, false); StepTracker.stop(); enabled = false; return }
        if (StepTracker.hasPermission(ctx)) {
            StepTracker.setEnabled(ctx, true); enabled = true; StepTracker.start(ctx)
        } else if (Build.VERSION.SDK_INT >= 29) {
            permLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
        }
    }

    Scaffold(topBar = {
        TopAppBar(title = { Text("🚶 الحركة والمشي") },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } })
    }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {

            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("خطوات اليوم", fontSize = 12.sp)
                    Text("$steps", fontSize = 34.sp, fontWeight = FontWeight.Bold)
                    LinearProgressIndicator(progress = { (steps / goal.toFloat()).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
                    Text("الهدف: $goal خطوة", fontSize = 13.sp)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("تفعيل تتبّع الخطوات والتذكير بالحركة", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                Switch(checked = enabled, onCheckedChange = { turnOn(it) })
            }
            if (denied) Text("لم يُمنح إذن النشاط البدني، فلا يمكن عدّ الخطوات. يمكنك منحه من إعدادات التطبيق.", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            if (enabled && !StepTracker.sensorAvailable) Text("جهازك لا يحتوي مستشعر خطوات، لذلك لن يظهر عدّاد ولن يصل تذكير بالحركة.", fontSize = 12.sp)

            Text("هدف الخطوات", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(4000, 6000, 8000, 10000).forEach { g ->
                    FilterChip(selected = goal == g, onClick = { goal = g; StepTracker.setGoal(ctx, g) }, label = { Text("$g") })
                }
            }
            Text("ذكّرني بالحركة بعد خمول", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(45, 60, 90, 120).forEach { m ->
                    FilterChip(selected = idle == m, onClick = { idle = m; StepTracker.setIdleMinutes(ctx, m) }, label = { Text("$m د") })
                }
            }
            Text("التذكير يظهر بين الساعة ${StepTracker.remindFrom(ctx)} و${StepTracker.remindTo(ctx)} فقط، وبصيغة اقتراح لطيف.",
                fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))

            HorizontalDivider()
            Text("🔕 ساعات الصمت", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("لا كلام ولا فقاعات تلقائية في هذه الفترة", Modifier.weight(1f), fontSize = 13.sp)
                Switch(checked = quietOn, onCheckedChange = { quietOn = it; QuietHours.setEnabled(ctx, it) })
            }
            if (quietOn) {
                Text("من الساعة", fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(21, 22, 23, 0).forEach { h -> FilterChip(selected = qStart == h, onClick = { qStart = h; QuietHours.setRange(ctx, qStart, qEnd) }, label = { Text("$h") }) }
                }
                Text("إلى الساعة", fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(5, 6, 7, 8).forEach { h -> FilterChip(selected = qEnd == h, onClick = { qEnd = h; QuietHours.setRange(ctx, qStart, qEnd) }, label = { Text("$h") }) }
                }
            }
        }
    }
}
