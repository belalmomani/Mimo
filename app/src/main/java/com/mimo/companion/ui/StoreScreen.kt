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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mimo.companion.Graph
import com.mimo.companion.store.MimoShape
import com.mimo.companion.store.ShapeCatalog
import com.mimo.companion.store.UnlockType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoreScreen(onBack: () -> Unit) {
    val ownerships by Graph.storeRepo.ownerships.collectAsState()
    val balance by Graph.points.balance.collectAsState()
    val activeShapeId by Graph.storeRepo.activeShapeId.collectAsState()
    val shapes = ShapeCatalog.all

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("🏪 متجر Mimo") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
                actions = {
                    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primaryContainer) {
                        Text("$balance ⭐", modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(8.dp))
                }
            )
        }
    ) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            item {
                Spacer(Modifier.height(8.dp))
                // معاينة الشكل النشط
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        MimoCharacter(shapeId = activeShapeId)
                        Column {
                            Text("الشكل النشط", style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                ShapeCatalog.byId(activeShapeId)?.nameAr ?: "الكلاسيكي",
                                fontWeight = FontWeight.Bold, fontSize = 16.sp
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            items(shapes) { shape ->
                val owned = Graph.storeRepo.isOwned(shape.id)
                val ownership = ownerships.find { it.shapeId == shape.id }
                ShapeCard(
                    shape = shape,
                    owned = owned,
                    isActive = shape.id == activeShapeId,
                    adsWatched = ownership?.adsWatched ?: 0,
                    onUnlockPoints = { Graph.storeRepo.unlockWithPoints(shape.id) },
                    onActivate = { Graph.storeRepo.setActive(shape.id) }
                )
                Spacer(Modifier.height(10.dp))
            }
            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}

@Composable
private fun ShapeCard(shape: MimoShape, owned: Boolean, isActive: Boolean, adsWatched: Int, onUnlockPoints: () -> Unit, onActivate: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (owned) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(shape.emoji, fontSize = 36.sp)
            Column(modifier = Modifier.weight(1f)) {
                Text(shape.nameAr, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(shape.rarity.labelAr, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                unlockBadge(shape.unlockType, shape.pointsCost, shape.adCount, adsWatched)
            }
            if (owned) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (isActive) {
                        Text("● نشط", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                    } else {
                        TextButton(onClick = onActivate, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                            Text("تفعيل", fontSize = 12.sp)
                        }
                    }
                }
            } else if (shape.canUsePoints) {
                Button(onClick = onUnlockPoints, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                    Text("${shape.pointsCost} ⭐", fontSize = 13.sp)
                }
            } else if (shape.isFree) {
                Text("مجاني ✓", color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            } else {
                // AD unlock
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("📺 $adsWatched/${shape.adCount}", fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun unlockBadge(type: UnlockType, pointsCost: Int, adCount: Int, adsWatched: Int) {
    val (label, color) = when (type) {
        UnlockType.FREE   -> "🎁 مجاني" to MaterialTheme.colorScheme.tertiary
        UnlockType.POINTS -> "⭐ $pointsCost نقطة" to MaterialTheme.colorScheme.primary
        UnlockType.MIXED  -> "⭐$pointsCost + 📺$adCount" to MaterialTheme.colorScheme.secondary
        else              -> "📺 $adsWatched/$adCount إعلان" to MaterialTheme.colorScheme.secondary
    }
    Surface(shape = MaterialTheme.shapes.small, color = color.copy(alpha = 0.15f)) {
        Text(label, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            color = color, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}
