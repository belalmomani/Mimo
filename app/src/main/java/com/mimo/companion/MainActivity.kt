package com.mimo.companion

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.mimo.companion.companion.EmotionalMemory
import com.mimo.companion.ui.OnboardingScreen
import com.mimo.companion.ui.SettingsScreen

class MainActivity : ComponentActivity() {

    private val overlayPermission =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { checkAndStart() }

    private val notifPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Graph.init(this)
        requestNotificationPermission()
        setContent {
            val darkOverride by Graph.darkThemeOverride
            val useDark = darkOverride ?: isSystemInDarkTheme()
            MaterialTheme(colorScheme = if (useDark) darkColorScheme() else lightColorScheme()) {
                MimoRoot(
                    onStartService = { checkAndStart() },
                    onStopService = { stopService(Intent(this, FloatingService::class.java)) }
                )
            }
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
                notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun checkAndStart() {
        if (!Settings.canDrawOverlays(this)) {
            overlayPermission.launch(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            )
        } else {
            startForegroundService(Intent(this, FloatingService::class.java))
        }
    }
}

@Composable
private fun MimoRoot(onStartService: () -> Unit, onStopService: () -> Unit) {
    var onboardingDone by remember { mutableStateOf(!Graph.isFirstLaunch) }
    var nameAsked by remember { mutableStateOf(EmotionalMemory.getUserName(Graph.appContext).isNotBlank() || !Graph.isFirstLaunch) }
    if (!onboardingDone) {
        OnboardingScreen(onFinish = { onboardingDone = true })
    } else if (!nameAsked) {
        NamePromptScreen(onDone = { nameAsked = true })
    } else {
        MimoHome(onStartService = onStartService, onStopService = onStopService)
    }
}

@Composable
private fun MimoHome(onStartService: () -> Unit, onStopService: () -> Unit) {
    var showSettings by remember { mutableStateOf(false) }
    val balance by Graph.points.balance.collectAsState()

    if (showSettings) { SettingsScreen(onBack = { showSettings = false }); return }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("Mimo", fontSize = 42.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            Text("رفيقك الرقمي العائم", fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primaryContainer) {
                Text("$balance نقطة ⭐", modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(40.dp))
            Button(onClick = onStartService, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text("▶ تشغيل Mimo", fontSize = 16.sp)
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = onStopService, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text("⏹ إيقاف Mimo", fontSize = 16.sp)
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = { showSettings = true }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text("⚙️ الإعدادات والمتجر", fontSize = 16.sp)
            }
        }
    }
}

@Composable
private fun NamePromptScreen(onDone: () -> Unit) {
    var name by remember { mutableStateOf("") }
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("🌸", fontSize = 56.sp)
        Spacer(Modifier.height(16.dp))
        Text("ما اسمك؟", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("حتى أناديك به وأكون قريباً منك", fontSize = 14.sp)
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            singleLine = true,
            placeholder = { Text("اكتب اسمك...") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                if (name.isNotBlank()) EmotionalMemory.setUserName(Graph.appContext, name.trim())
                onDone()
            },
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text("متابعة", fontSize = 16.sp) }
        TextButton(onClick = onDone) { Text("تخطّي") }
    }
}
