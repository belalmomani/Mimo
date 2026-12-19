package com.mimo.companion.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mimo.companion.Graph
import com.mimo.companion.ai.AiClient
import com.mimo.companion.ai.AiKeyManager
import com.mimo.companion.companion.ChatMessage
import com.mimo.companion.companion.CompanionPersonality
import com.mimo.companion.companion.EmotionalMemory
import com.mimo.companion.companion.MemoryFacts
import com.mimo.companion.companion.WeeklyReport
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

/**
 * شاشة المحادثة مع Mimo — المرافق العاطفي.
 * تعرض تاريخ المحادثة، تبني System Prompt ذكياً، وتحفظ كل رسالة.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MimoCompanionScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()

    // ── الحالة ──────────────────────────────────────────────────────
    var inputText by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var showNameDialog by remember { mutableStateOf(false) }
    var nameInput by remember { mutableStateOf("") }
    var showMemory by remember { mutableStateOf(false) }
    var facts by remember { mutableStateOf(MemoryFacts.all(ctx)) }
    var reportText by remember { mutableStateOf<String?>(null) }
    var reportLoading by remember { mutableStateOf(false) }

    val userName = remember { mutableStateOf(EmotionalMemory.getUserName(ctx)) }
    val messages = remember { mutableStateListOf<ChatMessage>().also { list ->
        list.addAll(EmotionalMemory.getChatHistory(ctx))
    }}

    val tier = remember { AiKeyManager.getTier(ctx) }
    val remaining = remember { mutableStateOf(AiKeyManager.remainingFree(ctx)) }

    // مرر إلى آخر رسالة عند فتح الشاشة
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    // ── دالة الإرسال ──────────────────────────────────────────────
    fun sendMessage() {
        val text = inputText.trim()
        if (text.isBlank() || isLoading) return
        inputText = ""
        keyboard?.hide()

        val userMsg = ChatMessage(role = "user", content = text)
        messages.add(userMsg)
        EmotionalMemory.addChatMessage(ctx, userMsg)
        val captured = MemoryFacts.extract(ctx, text)
        if (captured != null) facts = MemoryFacts.all(ctx)
        isLoading = true

        scope.launch {
            val systemPrompt = CompanionPersonality.buildSystemPrompt(ctx)
            val history = messages.dropLast(1) // استثني الرسالة الحالية
            val result = AiClient.companionChat(ctx, text, systemPrompt, history)

            val replyText = result.getOrElse { err ->
                when {
                    err.message?.startsWith("limit_reached") == true ->
                        "وصلت للحد اليومي المجاني (${AiKeyManager.FREE_DAILY_LIMIT} رسائل). " +
                        "أضف مفتاحك المجاني (Groq أو Gemini) من إعدادات الذكاء الاصطناعي لمحادثات أكثر 🌟"
                    else ->
                        "تعذّر الوصول للذكاء الاصطناعي الآن، تأكد من الإنترنت أو أضف مفتاحك من إعدادات الذكاء الاصطناعي. " +
                        "أنا هنا وسأسمعك عندما يعود الاتصال."
                }
            }

            val assistantMsg = ChatMessage(
                role = "assistant",
                content = if (captured != null && result.isSuccess) replyText + "\n\n(سأسألك عن هذا لاحقاً 🧠)" else replyText
            )
            messages.add(assistantMsg)
            EmotionalMemory.addChatMessage(ctx, assistantMsg)
            remaining.value = AiKeyManager.remainingFree(ctx)

            // أظهر الرد في فقاعة ميمو أيضاً
            if (result.isSuccess) Graph.showScreenComment(replyText)
            isLoading = false
        }
    }

    // ── واجهة المستخدم ─────────────────────────────────────────────
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Mimo 🌸",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        val nameDisplay = userName.value.ifBlank { null }
                        if (nameDisplay != null) {
                            Text(
                                text = "مرحباً $nameDisplay",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowForward, contentDescription = "رجوع")
                    }
                },
                actions = {
                    // زر تعديل الاسم
                    TextButton(onClick = { nameInput = userName.value; showNameDialog = true }) {
                        Text("👤", fontSize = 20.sp)
                    }
                    TextButton(onClick = { facts = MemoryFacts.all(ctx); showMemory = true }) { Text("🧠", fontSize = 18.sp) }
                    TextButton(onClick = {
                        reportLoading = true; reportText = ""
                        scope.launch { reportText = WeeklyReport.generate(ctx); reportLoading = false }
                    }) { Text("📊", fontSize = 18.sp) }
                    // زر الإبلاغ عن رد غير مناسب (مطلوب لسياسة المحتوى المولَّد بالذكاء الاصطناعي)
                    TextButton(onClick = {
                        val last = messages.lastOrNull { it.role == "assistant" }?.content ?: ""
                        val i = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:bilalalmomani90@gmail.com")).apply {
                            putExtra(Intent.EXTRA_SUBJECT, "Mimo - الإبلاغ عن رد غير مناسب")
                            putExtra(Intent.EXTRA_TEXT, "الرد المُبلَّغ عنه:\n$last\n\nسبب البلاغ:\n")
                        }
                        try { ctx.startActivity(i) } catch (_: Exception) {}
                    }) { Text("🚩", fontSize = 18.sp) }
                    // زر مسح المحادثة
                    IconButton(onClick = { showClearDialog = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "مسح المحادثة")
                    }
                }
            )
        },
        bottomBar = {
            Column {
                // شريط الحالة (tier / remaining)
                if (tier == AiKeyManager.Tier.FREE) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "الخطة المجانية · ${remaining.value} طلب متبقٍ اليوم",
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }

                Text(
                    text = "ردود Mimo مولَّدة بالذكاء الاصطناعي وقد تخطئ. ليس بديلاً عن مختص نفسي أو طبي. اضغط 🚩 للإبلاغ عن رد غير مناسب.",
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp)
                )

                // حقل الإدخال
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("اكتب لـ Mimo...") },
                        shape = RoundedCornerShape(24.dp),
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { sendMessage() }),
                        enabled = !isLoading
                    )
                    Spacer(Modifier.width(8.dp))
                    FilledIconButton(
                        onClick = ::sendMessage,
                        enabled = inputText.isNotBlank() && !isLoading,
                        modifier = Modifier.size(48.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text("➤", fontSize = 18.sp)
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (messages.isEmpty()) {
                // شاشة الترحيب
                WelcomeState(
                    name = userName.value,
                    onSuggestionClick = { inputText = it }
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages) { msg ->
                        MessageBubble(msg)
                    }
                    if (isLoading) {
                        item { TypingIndicator() }
                    }
                }
            }
        }
    }

    // ── Dialogs ──────────────────────────────────────────────────
    if (showMemory) {
        AlertDialog(
            onDismissRequest = { showMemory = false },
            title = { Text("🧠 ما يتذكره ميمو") },
            text = {
                if (facts.isEmpty()) Text("لا شيء بعد. إذا قلت مثلاً «عندي امتحان غداً» سأتذكره وأسألك عنه. بياناتك هنا محلية وتستطيع حذفها.")
                else Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    facts.forEach { f ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(f.text, Modifier.weight(1f), fontSize = 13.sp)
                            TextButton(onClick = { MemoryFacts.delete(ctx, f.id); facts = MemoryFacts.all(ctx) }) { Text("حذف", color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showMemory = false }) { Text("إغلاق") } },
            dismissButton = { if (facts.isNotEmpty()) TextButton(onClick = { MemoryFacts.clear(ctx); facts = emptyList() }) { Text("مسح الكل") } }
        )
    }

    reportText?.let { t ->
        AlertDialog(
            onDismissRequest = { if (!reportLoading) reportText = null },
            title = { Text("📊 تقريرك الأسبوعي") },
            text = { if (reportLoading) CircularProgressIndicator() else Text(t, fontSize = 14.sp, lineHeight = 22.sp) },
            confirmButton = { TextButton(onClick = { reportText = null }, enabled = !reportLoading) { Text("إغلاق") } }
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("مسح المحادثة") },
            text = { Text("هل تريد مسح كل سجل المحادثة مع Mimo؟") },
            confirmButton = {
                TextButton(onClick = {
                    EmotionalMemory.clearHistory(ctx)
                    messages.clear()
                    showClearDialog = false
                }) { Text("مسح", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("إلغاء") }
            }
        )
    }

    if (showNameDialog) {
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = { Text("ما اسمك؟") },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    placeholder = { Text("اكتب اسمك...") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    EmotionalMemory.setUserName(ctx, nameInput.trim())
                    userName.value = nameInput.trim()
                    showNameDialog = false
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

// ── فقاعة رسالة ──────────────────────────────────────────────────
@Composable
private fun MessageBubble(msg: ChatMessage) {
    val isUser = msg.role == "user"
    val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(msg.time))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (!isUser) {
            // أيقونة Mimo
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text("🌸", fontSize = 16.sp)
            }
            Spacer(Modifier.width(6.dp))
        }

        Column(
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(
                    topStart = if (isUser) 18.dp else 4.dp,
                    topEnd = if (isUser) 4.dp else 18.dp,
                    bottomStart = 18.dp,
                    bottomEnd = 18.dp
                ),
                color = if (isUser)
                    MaterialTheme.colorScheme.primary
                else
                    MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = msg.content,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    color = if (isUser)
                        MaterialTheme.colorScheme.onPrimary
                    else
                        MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                )
            }
            Text(
                text = timeStr,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }

        if (isUser) {
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Text("👤", fontSize = 14.sp)
            }
        }
    }
}

// ── مؤشر الكتابة ─────────────────────────────────────────────────
@Composable
private fun TypingIndicator() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) { Text("🌸", fontSize = 16.sp) }
        Spacer(Modifier.width(6.dp))
        Surface(
            shape = RoundedCornerShape(topStart = 4.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                    )
                }
            }
        }
    }
}

// ── شاشة الترحيب (محادثة فارغة) ──────────────────────────────────
@Composable
private fun WelcomeState(name: String, onSuggestionClick: (String) -> Unit) {
    val displayName = name.ifBlank { null }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("🌸", fontSize = 56.sp)
        Spacer(Modifier.height(16.dp))
        Text(
            text = if (displayName != null) "أهلاً $displayName! 👋" else "أهلاً! 👋",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "أنا Mimo، مرافقك الشخصي.\nكيف حالك اليوم؟",
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
            lineHeight = 22.sp
        )
        Spacer(Modifier.height(32.dp))

        // اقتراحات للبدء
        Text(
            text = "جرّب:",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
        )
        Spacer(Modifier.height(10.dp))

        val suggestions = listOf(
            "أنا تعبان اليوم 😔",
            "كيف حالك يا Mimo؟",
            "محتاج تحفيز 💪",
            "💡 أعطني فكرة جديدة"
        )

        suggestions.forEach { suggestion ->
            SuggestionChip(
                onClick = { onSuggestionClick(suggestion) },
                label = { Text(suggestion, fontSize = 13.sp) },
                modifier = Modifier.padding(vertical = 3.dp)
            )
        }
    }
}
