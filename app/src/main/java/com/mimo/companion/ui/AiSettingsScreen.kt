package com.mimo.companion.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mimo.companion.Graph
import com.mimo.companion.ai.AiClient
import com.mimo.companion.ai.AiKeyManager
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiSettingsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var userKey   by remember { mutableStateOf(AiKeyManager.getUserKey(ctx)) }
    var showKey   by remember { mutableStateOf(false) }
    var saved     by remember { mutableStateOf(false) }
    var testing   by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf("") }

    val tier     = AiKeyManager.getTier(ctx)
    val usage    = AiKeyManager.dailyUsage(ctx)
    val remaining = AiKeyManager.remainingFree(ctx)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("🤖 إعدادات الذكاء الاصطناعي") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // ── الخطة الحالية ────────────────────────────────────────
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = if (tier == AiKeyManager.Tier.PRO)
                    MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(
                            if (tier == AiKeyManager.Tier.PRO) "✨ خطة Pro — مفتوح" else "🆓 خطة مجانية",
                            fontWeight = FontWeight.ExtraBold, fontSize = 16.sp
                        )
                        if (tier == AiKeyManager.Tier.FREE)
                            Text("استخدمت $usage/${AiKeyManager.FREE_DAILY_LIMIT} طلباً اليوم — باقي $remaining",
                                fontSize = 12.sp)
                    }
                    Text(if (tier == AiKeyManager.Tier.PRO) "🔑" else "🔒", fontSize = 28.sp)
                }
            }

            // ── إدخال المفتاح ────────────────────────────────────────
            Surface(shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("مفتاحك الخاص (Groq / Gemini / OpenAI / OpenRouter)", fontWeight = FontWeight.Bold)
                    Text(
                        "احصل على مفتاح مجاني من:\n• Groq (الأسهل): console.groq.com\n• Google Gemini: aistudio.google.com\n• OpenAI (مدفوع): platform.openai.com",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = userKey,
                        onValueChange = { userKey = it; saved = false },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("sk-... أو AIza...") },
                        visualTransformation = if (showKey) VisualTransformation.None
                                               else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            TextButton(onClick = { showKey = !showKey }) {
                                Text(if (showKey) "إخفاء" else "إظهار", fontSize = 12.sp)
                            }
                        },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                AiKeyManager.setUserKey(ctx, userKey)
                                saved = true
                                testResult = ""
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("💾 حفظ المفتاح") }
                        OutlinedButton(
                            onClick = {
                                AiKeyManager.setUserKey(ctx, "")
                                userKey = ""
                                saved = false
                                testResult = ""
                            }
                        ) { Text("مسح") }
                    }
                    if (saved) Text("✅ تم حفظ المفتاح", color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium)
                }
            }

            // ── اختبار المفتاح ───────────────────────────────────────
            Surface(shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("اختبار الاتصال", fontWeight = FontWeight.Bold)
                    Button(
                        onClick = {
                            testing = true
                            testResult = ""
                            scope.launch {
                                val r = AiClient.chat(ctx, "قل مرحبا باختصار")
                                testResult = r.getOrElse { "❌ ${it.message}" }
                                if (r.isSuccess) Graph.showScreenComment(r.getOrDefault(""))
                                testing = false
                            }
                        },
                        enabled = !testing && AiKeyManager.hasKey(ctx),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (testing) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(if (testing) "جاري الاختبار..." else "🔌 اختبر الاتصال")
                    }
                    if (testResult.isNotBlank()) {
                        Surface(shape = MaterialTheme.shapes.small,
                            color = if (testResult.startsWith("❌"))
                                MaterialTheme.colorScheme.errorContainer
                            else MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(testResult, modifier = Modifier.padding(10.dp), fontSize = 13.sp)
                        }
                    }
                }
            }

            // ── Chat مع Mimo ──────────────────────────────────────────
            if (AiKeyManager.hasKey(ctx)) {
                MimoAiChatCard()
            }
        }
    }
}

@Composable
private fun MimoAiChatCard() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var question by remember { mutableStateOf("") }
    var answer   by remember { mutableStateOf("") }
    var loading  by remember { mutableStateOf(false) }

    Surface(shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("💬 تحدث مع Mimo AI", fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = question,
                onValueChange = { question = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("اسأل Mimo أي شيء...") },
                minLines = 2
            )
            Button(
                onClick = {
                    loading = true
                    scope.launch {
                        val r = AiClient.chat(ctx, question)
                        answer = r.getOrElse { "❌ ${it.message}" }
                        if (r.isSuccess) Graph.showScreenComment(r.getOrDefault(""))
                        loading = false
                    }
                },
                enabled = !loading && question.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (loading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    Spacer(Modifier.width(8.dp))
                }
                Text(if (loading) "يفكر Mimo..." else "إرسال ➤")
            }
            if (answer.isNotBlank()) {
                Surface(shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                    Text(answer, modifier = Modifier.padding(12.dp), fontSize = 14.sp)
                }
            }
        }
    }
}
