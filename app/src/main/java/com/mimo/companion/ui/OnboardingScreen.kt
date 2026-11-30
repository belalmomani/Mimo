package com.mimo.companion.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private data class OnboardingPage(
    val emoji: String,
    val title: String,
    val body: String
)

private val pages = listOf(
    OnboardingPage("👋", "مرحباً بك في Mimo!",
        "رفيقك الرقمي العائم الذي يبقى معك على الشاشة ويذكّرك بأهم الأشياء طوال يومك."),
    OnboardingPage("💧", "اشرب ماءً",
        "Mimo يذكّرك بشرب الماء كل ساعة ويتابع تقدّمك نحو هدفك اليومي."),
    OnboardingPage("🍅", "وضع التركيز",
        "تقنية بومودورو مدمجة — تركيز عميق وراحة منظّمة لإنجاز أكثر."),
    OnboardingPage("😊", "تتبع مزاجك",
        "سجّل كيف تشعر يومياً وشاهد نمط مزاجك بمرور الوقت."),
    OnboardingPage("⭐", "اجمع النقاط",
        "كل تفاعل مع Mimo يكسبك نقاطاً تستخدمها لفتح أشكال جديدة في المتجر."),
    OnboardingPage("🚀", "ابدأ الآن!",
        "Mimo جاهز — اضغط ابدأ لتشغيله على شاشتك.")
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val isLast = pagerState.currentPage == pages.lastIndex

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f)
        ) { index ->
            OnboardingPageContent(pages[index])
        }

        // مؤشر الصفحات
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 16.dp)
        ) {
            repeat(pages.size) { i ->
                val selected = pagerState.currentPage == i
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.size(if (selected) 24.dp else 8.dp, 8.dp)
                ) {}
            }
        }

        // أزرار التنقل
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!isLast) {
                TextButton(
                    onClick = onFinish,
                    modifier = Modifier.weight(1f)
                ) { Text("تخطّى") }
            }
            Button(
                onClick = {
                    if (isLast) onFinish()
                    else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                },
                modifier = Modifier.weight(if (isLast) 1f else 2f).height(52.dp)
            ) {
                Text(if (isLast) "🚀 ابدأ Mimo" else "التالي →", fontSize = 16.sp)
            }
        }
    }
}

@Composable
private fun OnboardingPageContent(page: OnboardingPage) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(page) { visible = true }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AnimatedVisibility(visible = visible, enter = fadeIn() + slideInVertically { it / 3 }) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // شخصية Mimo مع لون مختلف لكل صفحة
                val shapeIds = listOf("s01","s02","s03","s04","s09","s20")
                val idx = pages.indexOf(page).coerceIn(0, shapeIds.lastIndex)
                MimoCharacter(
                    expression = listOf("neutral","happy","neutral","happy","happy","happy")[idx],
                    shapeId = shapeIds[idx]
                )
                Spacer(Modifier.height(24.dp))
                Text(page.emoji, fontSize = 48.sp)
                Spacer(Modifier.height(16.dp))
                Text(
                    page.title,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    page.body,
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 26.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
