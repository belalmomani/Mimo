package com.mimo.companion.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mimo.companion.admin.AdminAuth
import kotlinx.coroutines.launch
import com.mimo.companion.admin.AdminKey
import com.mimo.companion.admin.AdminKeyStore

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var loggedIn by remember { mutableStateOf(AdminAuth.isLoggedIn(ctx)) }

    if (!loggedIn) {
        AdminLoginScreen(onLogin = { loggedIn = true }, onBack = onBack)
    } else {
        AdminDashboard(onLogout = { AdminAuth.logout(ctx); loggedIn = false }, onBack = onBack)
    }
}

// ── شاشة تسجيل الدخول ──────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminLoginScreen(onLogin: () -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var email    by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error    by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("🔐 لوحة التحكم") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            MimoCharacter(expression = "neutral", shapeId = "s14")
            Spacer(Modifier.height(24.dp))
            Text("دخول Admin", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(24.dp))
            OutlinedTextField(
                value = email, onValueChange = { email = it; error = "" },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("البريد الإلكتروني") },
                singleLine = true
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = password, onValueChange = { password = it; error = "" },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("كلمة المرور") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true
            )
            if (error.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(error, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    scope.launch {
                        val ok = AdminAuth.login(email, password) || AdminAuth.loginRemote(email, password)
                        if (ok) { AdminAuth.saveSession(ctx); onLogin() }
                        else error = "❌ بيانات الدخول غير صحيحة (أو الخادم غير متاح)"
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text("دخول", fontSize = 16.sp) }
        }
    }
}

// ── لوحة التحكم الرئيسية ───────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminDashboard(onLogout: () -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var keys by remember { mutableStateOf(AdminKeyStore.getAll(ctx)) }
    var newKey   by remember { mutableStateOf("") }
    var newLabel by remember { mutableStateOf("") }
    var addError by remember { mutableStateOf("") }

    fun refresh() { keys = AdminKeyStore.getAll(ctx) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("🛡️ Admin Dashboard") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
                actions = {
                    TextButton(onClick = onLogout) { Text("خروج", color = MaterialTheme.colorScheme.error) }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ── إضافة مفتاح جديد ──────────────────────────────────
            item {
                Surface(shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("➕ إضافة مفتاح AI مجاني", fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = newKey, onValueChange = { newKey = it; addError = "" },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("المفتاح (sk-... أو AIza...)") },
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = newLabel, onValueChange = { newLabel = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("ملاحظة (اختياري)") },
                            singleLine = true
                        )
                        if (addError.isNotBlank())
                            Text(addError, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                        Button(
                            onClick = {
                                if (newKey.isBlank()) { addError = "أدخل المفتاح"; return@Button }
                                AdminKeyStore.add(ctx, AdminKey(key = newKey.trim(), label = newLabel.trim()))
                                newKey = ""; newLabel = ""; addError = ""
                                refresh()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("إضافة") }
                    }
                }
            }

            // ── قائمة المفاتيح ─────────────────────────────────────
            item {
                Text("المفاتيح المحفوظة (${keys.size})", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }

            if (keys.isEmpty()) {
                item {
                    Text("لا توجد مفاتيح بعد", color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp)
                }
            }

            items(keys) { k ->
                Surface(shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                // اعرض أول 8 + ... + آخر 4 أحرف
                                k.key.let { if (it.length > 14) "${it.take(8)}...${it.takeLast(4)}" else it },
                                fontWeight = FontWeight.Medium, fontSize = 13.sp
                            )
                            if (k.label.isNotBlank())
                                Text(k.label, fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                if (k.expiresAt == 0L) "لا ينتهي" else "ينتهي: ${
                                    java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                                        .format(java.util.Date(k.expiresAt))}",
                                fontSize = 11.sp, color = MaterialTheme.colorScheme.primary
                            )
                        }
                        TextButton(
                            onClick = { AdminKeyStore.remove(ctx, k.key); refresh() },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) { Text("حذف") }
                    }
                }
            }

            // ── إحصائيات ──────────────────────────────────────────
            item { Spacer(Modifier.height(8.dp)) }
            item {
                Surface(shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("📊 إحصائيات سريعة", fontWeight = FontWeight.Bold)
                        Text("• إجمالي المفاتيح المحفوظة: ${keys.size}")
                        Text("• المفاتيح السارية: ${keys.count { it.expiresAt == 0L || it.expiresAt > System.currentTimeMillis() }}")
                    }
                }
            }
        }
    }
}
