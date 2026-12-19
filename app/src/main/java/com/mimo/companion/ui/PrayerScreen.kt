package com.mimo.companion.ui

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
import com.mimo.companion.prayer.*
import com.mimo.companion.quiet.QuietHours
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var enabled by remember { mutableStateOf(PrayerSettings.enabled(ctx)) }
    var cityIdx by remember { mutableIntStateOf(PrayerSettings.cityIndex(ctx)) }
    var method by remember { mutableStateOf(PrayerSettings.method(ctx)) }
    var lead by remember { mutableIntStateOf(PrayerSettings.leadMinutes(ctx)) }
    var snooze by remember { mutableIntStateOf(PrayerSettings.snoozeMinutes(ctx)) }
    var phrase by remember { mutableStateOf(PrayerSettings.customPhrase(ctx)) }
    var cityMenu by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }

    fun apply() {
        PrayerSettings.setEnabled(ctx, enabled)
        PrayerSettings.setCityIndex(ctx, cityIdx)
        PrayerSettings.setMethod(ctx, method)
        PrayerSettings.setLeadMinutes(ctx, lead)
        PrayerSettings.setSnoozeMinutes(ctx, snooze)
        PrayerSettings.setCustomPhrase(ctx, phrase)
        PrayerScheduler.scheduleNext(ctx)
        refresh++
    }

    val city = Cities.all[cityIdx]
    val times = remember(cityIdx, method, refresh) { PrayerCalculator.today(city, method) }
    val fmt = remember(cityIdx) { SimpleDateFormat("hh:mm a", Locale("ar")).apply { timeZone = TimeZone.getTimeZone(city.tzId) } }
    val next = remember(cityIdx, method, refresh) { PrayerCalculator.next(city, method) }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("🕌 أوقات الصلاة") },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } }
        )
    }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("الصلاة القادمة", fontSize = 12.sp)
                    Text(next.first.nameAr, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    val mins = ((next.second - System.currentTimeMillis()) / 60_000L).toInt().coerceAtLeast(0)
                    Text("${fmt.format(Date(next.second))} · بعد ${mins / 60} س ${mins % 60} د", fontSize = 14.sp)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("تفعيل تذكير الصلاة", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                Switch(checked = enabled, onCheckedChange = { enabled = it; apply() })
            }

            // المدينة
            Box {
                OutlinedButton(onClick = { cityMenu = true }, modifier = Modifier.fillMaxWidth()) { Text("📍 المدينة: ${city.nameAr}") }
                DropdownMenu(expanded = cityMenu, onDismissRequest = { cityMenu = false }) {
                    Cities.all.forEachIndexed { i, c ->
                        DropdownMenuItem(text = { Text(c.nameAr) }, onClick = { cityIdx = i; cityMenu = false; apply() })
                    }
                }
            }

            // طريقة الحساب
            Text("طريقة الحساب", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            CalcMethod.values().forEach { m ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = method == m, onClick = { method = m; apply() })
                    Text(m.labelAr, fontSize = 13.sp)
                }
            }

            HorizontalDivider()
            // قائمة الأوقات
            times.forEach { (pr, at) ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(pr.nameAr, Modifier.weight(1f), fontSize = 16.sp,
                        fontWeight = if (pr == next.first) FontWeight.Bold else FontWeight.Normal)
                    Text(fmt.format(Date(at)), fontSize = 15.sp)
                    if (pr.isPrayer) {
                        var done by remember(refresh, pr) { mutableStateOf(PrayerSettings.isPrayed(ctx, pr)) }
                        Spacer(Modifier.width(8.dp))
                        FilterChip(selected = done, onClick = {
                            done = !done; PrayerSettings.setPrayed(ctx, pr, done)
                            if (done) { Graph.express("happy", 4000); Graph.showScreenComment("الله يتقبل منك") }
                        }, label = { Text(if (done) "صليت ✓" else "صليت؟") })
                        var on by remember(refresh, pr) { mutableStateOf(PrayerSettings.prayerOn(ctx, pr)) }
                        Switch(checked = on, onCheckedChange = { on = it; PrayerSettings.setPrayerOn(ctx, pr, it); PrayerScheduler.scheduleNext(ctx) })
                    }
                }
            }
            Text("الأوقات حسابية تقريبية وقد تختلف دقيقة أو دقيقتين عن تقويم دار الإفتاء/وزارة الأوقاف في بلدك؛ طابقها معه. كل البيانات محلية ولا تُرسل لأي جهة.",
                fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))

            HorizontalDivider()
            Text("التذكير قبل الأذان", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0, 5, 10, 15).forEach { m ->
                    FilterChip(selected = lead == m, onClick = { lead = m; apply() }, label = { Text(if (m == 0) "عند الوقت" else "$m د") })
                }
            }
            Text("مدة التأجيل", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 10, 15, 20).forEach { m ->
                    FilterChip(selected = snooze == m, onClick = { snooze = m; apply() }, label = { Text("$m د") })
                }
            }
            OutlinedTextField(
                value = phrase, onValueChange = { phrase = it },
                label = { Text("عبارة التذكير (اختياري)") }, singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            Button(onClick = { apply() }, modifier = Modifier.fillMaxWidth().height(48.dp)) { Text("حفظ") }

            var ignoreQuiet by remember { mutableStateOf(QuietHours.prayerIgnoresQuiet(ctx)) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("نبّهني للصلاة حتى في ساعات الصمت", Modifier.weight(1f), fontSize = 13.sp)
                Switch(checked = ignoreQuiet, onCheckedChange = { ignoreQuiet = it; QuietHours.setPrayerIgnoresQuiet(ctx, it) })
            }
            TextButton(onClick = { PrayerSettings.clearLog(ctx); refresh++ }) { Text("مسح سجل «صليت»") }
        }
    }
}
