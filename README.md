# Mimo — رفيقك الرقمي العائم 🤖

تطبيق Android مساعد شخصي يظهر كشخصية عائمة على الشاشة.

## الميزات
- 💧 تذكير شرب الماء (فترة قابلة للتخصيص)
- 🍅 مؤقت بومودورو للتركيز
- 😊 تتبع المزاج اليومي
- 🌙 متابعة أوقات النوم
- ✨ اقتباس يومي ملهم
- ⭐ نظام نقاط + 20 شكل قابل للفتح
- 💌 عبارات مخصصة قابلة للجدولة
- 🔔 تنبيهات ذكية (AlarmManager — تعمل حتى مع إغلاق التطبيق)

## البناء

```bash
./gradlew assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

## المتطلبات
- minSdk 26 (Android 8.0)
- targetSdk 35
- Kotlin 2.0.21 · Compose BOM 2024.11.00

## CI
كل push على `main` يبني APK تلقائياً عبر GitHub Actions.  
نزّل APK من تبويب **Actions → أحدث run → Artifacts**.
