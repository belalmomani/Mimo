package com.mimo.companion.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mimo.companion.quotes.Quote
import com.mimo.companion.quotes.QuoteBank

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuoteScreen(onBack: () -> Unit) {
    var current by remember { mutableStateOf(QuoteBank.todayQuote()) }
    val favorites = remember { mutableStateListOf<Quote>() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("✨ اقتباس اليوم") },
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
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("✨", fontSize = 32.sp)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "\"${current.text}\"",
                        fontSize = 18.sp, fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center, lineHeight = 28.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("— ${current.author}", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { current = QuoteBank.random() }, modifier = Modifier.weight(1f).height(48.dp)) {
                    Text("🔄 اقتباس جديد")
                }
                Button(
                    onClick = { if (!favorites.contains(current)) favorites.add(current) },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("⭐ المفضلة") }
            }

            if (favorites.isNotEmpty()) {
                HorizontalDivider()
                Text("المفضلة", fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.Start))
                favorites.forEach { q ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("\"${q.text}\"", fontSize = 13.sp, lineHeight = 20.sp)
                                Text("— ${q.author}", style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { favorites.remove(q) }, modifier = Modifier.size(32.dp)) {
                                Text("✕", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
