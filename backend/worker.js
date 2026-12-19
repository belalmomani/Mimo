// Mimo backend — Cloudflare Worker (مجاني). يحفظ مفتاح الذكاء الاصطناعي وبيانات الأدمن كأسرار على الخادم،
// فلا يوجد أي مفتاح أو كلمة مرور داخل التطبيق.
//
// الأسرار المطلوبة (wrangler secret put ...):  GROQ_KEY, ADMIN_EMAIL, ADMIN_PASSWORD, TOKEN_SECRET
// ربط KV باسم:  KV   (لعدّ الاستخدام اليومي)
const DAILY_LIMIT = 15;               // طلبات يومية لكل جهاز في الخطة المجانية
const MODEL = "llama-3.1-8b-instant"; // مجاني على Groq

const json = (o, s = 200) => new Response(JSON.stringify(o), { status: s, headers: { "content-type": "application/json; charset=utf-8" } });
const today = () => new Date().toISOString().slice(0, 10);

async function hmac(secret, data) {
  const k = await crypto.subtle.importKey("raw", new TextEncoder().encode(secret), { name: "HMAC", hash: "SHA-256" }, false, ["sign"]);
  const sig = await crypto.subtle.sign("HMAC", k, new TextEncoder().encode(data));
  return [...new Uint8Array(sig)].map(b => b.toString(16).padStart(2, "0")).join("");
}
async function makeToken(env) { const exp = Date.now() + 12 * 3600e3; return `${exp}.${await hmac(env.TOKEN_SECRET, String(exp))}`; }
async function checkToken(env, t) {
  if (!t) return false; const [exp, sig] = t.split(".");
  return Number(exp) > Date.now() && sig === await hmac(env.TOKEN_SECRET, exp);
}
function safeEq(a, b) { if (a.length !== b.length) return false; let r = 0; for (let i = 0; i < a.length; i++) r |= a.charCodeAt(i) ^ b.charCodeAt(i); return r === 0; }

export default {
  async fetch(req, env) {
    const url = new URL(req.url);
    if (req.method !== "POST") return json({ ok: true, service: "mimo" });

    if (url.pathname === "/chat") {
      const id = (req.headers.get("x-install-id") || "").slice(0, 64);
      if (id.length < 8) return json({ error: "bad_install" }, 400);
      const key = `u:${today()}:${id}`;
      const used = parseInt((await env.KV.get(key)) || "0", 10);
      if (used >= DAILY_LIMIT) return json({ error: "limit_reached" }, 429);
      let body; try { body = await req.json(); } catch { return json({ error: "bad_json" }, 400); }
      const messages = Array.isArray(body.messages) ? body.messages.slice(-14) : [];
      if (!messages.length) return json({ error: "no_messages" }, 400);
      const r = await fetch("https://api.groq.com/openai/v1/chat/completions", {
        method: "POST",
        headers: { "content-type": "application/json", authorization: `Bearer ${env.GROQ_KEY}` },
        body: JSON.stringify({ model: MODEL, messages, max_tokens: Math.min(body.max_tokens || 200, 300), temperature: body.temperature ?? 0.9 }),
      });
      if (!r.ok) return json({ error: "upstream", status: r.status }, 502);
      await env.KV.put(key, String(used + 1), { expirationTtl: 172800 });
      const tk = `t:${today()}`; await env.KV.put(tk, String(parseInt((await env.KV.get(tk)) || "0", 10) + 1), { expirationTtl: 172800 });
      const data = await r.json();
      return json({ reply: data.choices?.[0]?.message?.content?.trim() || "", remaining: DAILY_LIMIT - used - 1 });
    }

    if (url.pathname === "/admin/login") {
      let b; try { b = await req.json(); } catch { return json({ error: "bad_json" }, 400); }
      const ok = safeEq(String(b.email || "").trim(), env.ADMIN_EMAIL) && safeEq(String(b.password || ""), env.ADMIN_PASSWORD);
      if (!ok) return json({ error: "invalid" }, 401);
      return json({ token: await makeToken(env) });
    }

    if (url.pathname === "/admin/stats") {
      if (!(await checkToken(env, req.headers.get("x-admin-token")))) return json({ error: "unauthorized" }, 401);
      return json({ date: today(), requestsToday: parseInt((await env.KV.get(`t:${today()}`)) || "0", 10), dailyLimitPerDevice: DAILY_LIMIT });
    }
    return json({ error: "not_found" }, 404);
  },
};
