# خادم ميمو (Cloudflare Worker — مجاني)

يحلّ مشكلتين: (1) ذكاء اصطناعي مجاني لكل المستخدمين دون وضع مفتاح داخل التطبيق، (2) دخول الأدمن بلا كلمة مرور داخل الـ APK.

## الإعداد (حوالي 10 دقائق)
1. أنشئ حساباً مجانياً على cloudflare.com ومفتاحاً مجانياً من console.groq.com.
2. ثبّت الأداة: `npm i -g wrangler` ثم `wrangler login`.
3. داخل مجلد `backend` أنشئ `wrangler.toml`:
   ```
   name = "mimo-backend"
   main = "worker.js"
   compatibility_date = "2024-11-01"
   kv_namespaces = [{ binding = "KV", id = "ضع_المعرف_هنا" }]
   ```
   المعرف من الأمر: `wrangler kv namespace create KV`
4. الأسرار (كل أمر يسألك عن القيمة):
   ```
   wrangler secret put GROQ_KEY
   wrangler secret put ADMIN_EMAIL
   wrangler secret put ADMIN_PASSWORD
   wrangler secret put TOKEN_SECRET     # أي نص عشوائي طويل
   ```
5. `wrangler deploy` — سيعطيك رابطاً مثل `https://mimo-backend.xxx.workers.dev`.
6. في GitHub: Settings → Secrets → Actions → أضف `MIMO_PROXY_URL` بقيمة الرابط. البناء التالي سيضمّنه في التطبيق.

## بعدها
- احذف بيانات الأدمن من `AdminAuth.kt` (في نسخة release تُحذف تلقائياً، وتبقى في debug فقط للتجربة).
- غيّر كلمة مرور الأدمن الحالية، فقد ظهرت في المحادثة.
