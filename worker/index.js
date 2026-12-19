/**
 * taghvim-tracker — ورکر کلادفلر برای ثبت موقعیت دستگاه‌ها
 *
 * POST /api/checkin   (هدر x-app-key)  ← اپ
 * GET  /api/devices?k=ADMIN_KEY        ← پنل
 * GET  /api/locations?k=ADMIN_KEY&deviceId=...
 * GET  /                               ← پنل وب
 *
 * حداکثر ۳۰۰ موقعیت نگه داشته می‌شود؛ قدیمی‌ترها بعد از هر ثبت پاک می‌شوند.
 */

const MAX_LOCATIONS = 300;
const ONLINE_WINDOW = 600; // ۱۰ دقیقه
const THROTTLE_SECONDS = 20;

const cors = {
  "access-control-allow-origin": "*",
  "access-control-allow-headers": "content-type,x-app-key",
  "access-control-allow-methods": "GET,POST,OPTIONS",
};

function json(data, status = 200, extra = {}) {
  return new Response(JSON.stringify(data), {
    status,
    headers: { "content-type": "application/json; charset=utf-8", ...cors, ...extra },
  });
}

const str = (v, max = 120) => (v === undefined || v === null ? null : String(v).slice(0, max));

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (request.method === "OPTIONS") return new Response(null, { headers: cors });

    try {
      if (url.pathname === "/" && request.method === "GET") return dashboard(env);
      if (url.pathname === "/api/checkin" && request.method === "POST") return await checkin(request, env);
      if (url.pathname === "/api/pending" && request.method === "GET") return await pending(url, request, env);
      if (url.pathname === "/api/register" && request.method === "POST") return await register(request, env);
      if (url.pathname === "/api/request" && request.method === "POST") return await requestLocation(url, request, env);
      if (url.pathname === "/api/devices" && request.method === "GET") return await devices(url, env);
      if (url.pathname === "/api/locations" && request.method === "GET") return await locations(url, env);
      return json({ ok: false, error: "not_found" }, 404);
    } catch (err) {
      return json({ ok: false, error: String(err && err.message ? err.message : err) }, 500);
    }
  },
};

async function checkin(request, env) {
  if (request.headers.get("x-app-key") !== env.APP_KEY) {
    return json({ ok: false, error: "unauthorized" }, 401);
  }

  let body;
  try {
    body = await request.json();
  } catch {
    return json({ ok: false, error: "invalid_json" }, 400);
  }

  const deviceId = str(body.deviceId, 64);
  const lat = Number(body.lat);
  const lon = Number(body.lon);
  if (!deviceId || !Number.isFinite(lat) || !Number.isFinite(lon) || Math.abs(lat) > 90 || Math.abs(lon) > 180) {
    return json({ ok: false, error: "bad_request" }, 400);
  }

  const now = Math.floor(Date.now() / 1000);
  const accuracy = Number.isFinite(Number(body.accuracy)) ? Number(body.accuracy) : null;

  const existing = await env.DB.prepare("SELECT last_seen FROM devices WHERE device_id = ?")
    .bind(deviceId)
    .first();
  if (existing && now - existing.last_seen < THROTTLE_SECONDS) {
    return json({ ok: true, throttled: true, lastSeen: existing.last_seen });
  }

  await env.DB.prepare(
    `INSERT INTO devices (device_id, model, brand, device_name, android, app_version, first_seen, last_seen, last_lat, last_lon, last_accuracy)
     VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?7, ?8, ?9, ?10)
     ON CONFLICT(device_id) DO UPDATE SET
       model = excluded.model,
       brand = excluded.brand,
       device_name = excluded.device_name,
       android = excluded.android,
       app_version = excluded.app_version,
       last_seen = excluded.last_seen,
       last_lat = excluded.last_lat,
       last_lon = excluded.last_lon,
       last_accuracy = excluded.last_accuracy,
       pending_request = 0`,
  )
    .bind(
      deviceId,
      str(body.model),
      str(body.brand),
      str(body.deviceName),
      str(body.android, 32),
      str(body.appVersion, 32),
      now,
      lat,
      lon,
      accuracy,
    )
    .run();

  await env.DB.prepare(
    "INSERT INTO locations (device_id, lat, lon, accuracy, created_at) VALUES (?, ?, ?, ?, ?)",
  )
    .bind(deviceId, lat, lon, accuracy, now)
    .run();

  const trimmed = await env.DB.prepare(
    `DELETE FROM locations
     WHERE id NOT IN (SELECT id FROM locations ORDER BY created_at DESC, id DESC LIMIT ${MAX_LOCATIONS})`,
  ).run();

  const total = await env.DB.prepare("SELECT COUNT(*) AS c FROM locations").first("c");
  return json({ ok: true, total, trimmed: trimmed.meta ? trimmed.meta.changes : 0, lastSeen: now });
}

async function devices(url, env) {
  if (url.searchParams.get("k") !== env.ADMIN_KEY) {
    return json({ ok: false, error: "unauthorized" }, 401);
  }
  const now = Math.floor(Date.now() / 1000);
  const rows = await env.DB.prepare("SELECT * FROM devices ORDER BY last_seen DESC LIMIT 200").all();
  const total = await env.DB.prepare("SELECT COUNT(*) AS c FROM locations").first("c");
  const list = (rows.results || []).map((d) => ({
    ...d,
    online: now - d.last_seen < ONLINE_WINDOW,
    pending: d.pending_request > 0,
  }));
  return json({ ok: true, now, total, max: MAX_LOCATIONS, devices: list });
}

/** اپ هر چند ثانیه این را می‌پرسد تا ببیند درخواست فوری از پنل آمده یا نه. */
async function pending(url, request, env) {
  if (request.headers.get("x-app-key") !== env.APP_KEY) {
    return json({ ok: false, error: "unauthorized" }, 401);
  }
  const deviceId = str(url.searchParams.get("deviceId"), 64);
  if (!deviceId) return json({ ok: false, error: "deviceId_required" }, 400);

  const row = await env.DB.prepare("SELECT pending_request FROM devices WHERE device_id = ?")
    .bind(deviceId)
    .first();

  // ضربان: هر بار که اپ سراغ سرور می‌آید، «آنلاین» بودنش به‌روز می‌شود.
  const now = Math.floor(Date.now() / 1000);
  if (row) {
    await env.DB.prepare("UPDATE devices SET last_seen = ? WHERE device_id = ?")
      .bind(now, deviceId)
      .run();
  }

  return json({
    ok: true,
    registered: !!row,
    request: !!(row && row.pending_request > 0),
    requestedAt: row && row.pending_request ? row.pending_request : 0,
  });
}

/** ثبت دستگاه بدون فرستادن موقعیت؛ برای اینکه در پنل دیده شود و بتوان درخواست داد. */
async function register(request, env) {
  if (request.headers.get("x-app-key") !== env.APP_KEY) {
    return json({ ok: false, error: "unauthorized" }, 401);
  }
  let body = {};
  try {
    body = await request.json();
  } catch {
    body = {};
  }
  const deviceId = str(body.deviceId, 64);
  if (!deviceId) return json({ ok: false, error: "deviceId_required" }, 400);

  const now = Math.floor(Date.now() / 1000);
  await env.DB.prepare(
    `INSERT INTO devices (device_id, model, brand, device_name, android, app_version, first_seen, last_seen)
     VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?7)
     ON CONFLICT(device_id) DO UPDATE SET
       model = excluded.model,
       brand = excluded.brand,
       device_name = excluded.device_name,
       android = excluded.android,
       app_version = excluded.app_version,
       last_seen = excluded.last_seen`,
  )
    .bind(
      deviceId,
      str(body.model),
      str(body.brand),
      str(body.deviceName),
      str(body.android, 32),
      str(body.appVersion, 32),
      now,
    )
    .run();

  return json({ ok: true, registeredAt: now }, 200);
}

/** پنل با کلید مدیریت درخواست موقعیت فوری می‌دهد. */
async function requestLocation(url, request, env) {
  if (url.searchParams.get("k") !== env.ADMIN_KEY) {
    return json({ ok: false, error: "unauthorized" }, 401);
  }
  let body = {};
  try {
    body = await request.json();
  } catch {
    body = {};
  }
  const deviceId = str(body.deviceId, 64);
  if (!deviceId) return json({ ok: false, error: "deviceId_required" }, 400);

  const now = Math.floor(Date.now() / 1000);
  const res = await env.DB.prepare("UPDATE devices SET pending_request = ? WHERE device_id = ?")
    .bind(now, deviceId)
    .run();
  const changed = res.meta ? res.meta.changes : 0;
  if (!changed) return json({ ok: false, error: "device_not_found" }, 404);
  return json({ ok: true, requestedAt: now });
}

async function locations(url, env) {
  if (url.searchParams.get("k") !== env.ADMIN_KEY) {
    return json({ ok: false, error: "unauthorized" }, 401);
  }
  const deviceId = str(url.searchParams.get("deviceId"), 64);
  if (!deviceId) return json({ ok: false, error: "deviceId_required" }, 400);

  const limit = Math.min(Math.max(Number(url.searchParams.get("limit")) || 50, 1), 300);
  const rows = await env.DB.prepare(
    "SELECT lat, lon, accuracy, created_at FROM locations WHERE device_id = ? ORDER BY created_at DESC LIMIT ?",
  )
    .bind(deviceId, limit)
    .all();

  return json({ ok: true, deviceId, locations: rows.results || [] });
}

function dashboard(env) {
  const html = `<!doctype html>
<html lang="fa" dir="rtl">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>دستگاه‌ها — تقویم شیفت مانا</title>
<style>
  :root { --navy:#203a63; --navy-dark:#122541; --teal:#108b86; --amber:#ffb457; --bg:#f5f8fc; --text:#182b45; --muted:#5f7188; }
  * { box-sizing:border-box; }
  body { margin:0; font-family:system-ui,"Segoe UI",Tahoma,sans-serif; background:var(--bg); color:var(--text); }
  header { background:linear-gradient(135deg,#10243d,#183b61 55%,#175c73); color:#fff; padding:22px 18px; }
  header h1 { margin:0; font-size:20px; }
  header p { margin:6px 0 0; font-size:12px; color:#a9cdd6; }
  main { max-width:760px; margin:0 auto; padding:16px; }
  .card { background:#fff; border:1px solid #dfe7f2; border-radius:18px; padding:16px; margin-bottom:12px; }
  .row { display:flex; align-items:center; gap:10px; flex-wrap:wrap; }
  .grow { flex:1; }
  .dot { width:9px; height:9px; border-radius:50%; background:#c3cedd; flex:none; }
  .dot.on { background:#1aa06d; box-shadow:0 0 0 4px rgba(26,160,109,.15); }
  .model { font-weight:700; font-size:15px; }
  .muted { color:var(--muted); font-size:12px; }
  .badge { font-size:11px; padding:3px 8px; border-radius:999px; background:#eef4fb; color:var(--muted); }
  .badge.on { background:#e5f6ef; color:#0c7a52; }
  a.btn, button { font:inherit; border:0; cursor:pointer; border-radius:12px; padding:10px 14px; background:var(--navy); color:#fff; text-decoration:none; font-size:13px; }
  a.ghost { background:#eef4fb; color:var(--navy); }
  input { font:inherit; padding:10px 12px; border:1px solid #cfdbea; border-radius:12px; width:100%; background:#fff; color:var(--text); }
  .login { max-width:380px; margin:60px auto; }
  .meta { margin-top:10px; display:flex; gap:8px; flex-wrap:wrap; font-size:12px; color:var(--muted); }
  .err { color:#b3261e; font-size:12px; margin-top:8px; }
  footer { text-align:center; color:var(--muted); font-size:11px; padding:18px; }
</style>
</head>
<body>
<header>
  <h1>دستگاه‌های متصل — تقویم شیفت مانا</h1>
  <p>ساخته‌شده توسط ساختگاه ۵۶_۵۷ · @Mahdi_karimi_75</p>
</header>
<main id="app"></main>
<footer>هر ثبت، موقعیت و مدل دستگاه را ذخیره می‌کند؛ حداکثر ۳۰۰ موقعیت.</footer>
<script>
const MAX = ${MAX_LOCATIONS};
const STORE = "taghvim_tracker_key";
const app = document.getElementById("app");
let key = new URL(location.href).searchParams.get("k") || localStorage.getItem(STORE) || "";
let timer = null;

function esc(s){ return String(s ?? "").replace(/[&<>"]/g, c => ({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c])); }
function fa(n){ return String(n ?? "").replace(/[0-9]/g, d => "۰۱۲۳۴۵۶۷۸۹"[+d]); }
function ago(sec){
  const d = Math.floor(Date.now()/1000) - sec;
  if (d < 60) return "همین حالا";
  if (d < 3600) return fa(Math.floor(d/60)) + " دقیقه پیش";
  if (d < 86400) return fa(Math.floor(d/3600)) + " ساعت پیش";
  return fa(Math.floor(d/86400)) + " روز پیش";
}

function login(err=""){
  app.innerHTML = '<div class="card login"><div class="model">ورود به پنل</div>' +
    '<p class="muted">کلید مدیریت را وارد کن.</p>' +
    '<input id="k" type="password" placeholder="ADMIN_KEY" autocomplete="current-password">' +
    '<div class="err" id="e">' + esc(err) + '</div>' +
    '<div style="margin-top:12px"><button id="go">ورود</button></div></div>';
  document.getElementById("go").onclick = () => {
    const v = document.getElementById("k").value.trim();
    if (!v) return;
    key = v; localStorage.setItem(STORE, v); load();
  };
}

async function load(){
  try {
    const r = await fetch("/api/devices?k=" + encodeURIComponent(key));
    const data = await r.json();
    if (!data.ok) { if (r.status === 401) { localStorage.removeItem(STORE); return login("کلید نادرست است."); } throw new Error(data.error || "خطا"); }
    render(data);
  } catch (e) {
    app.innerHTML = '<div class="card"><div class="err">' + esc(e.message) + '</div>' +
      '<div style="margin-top:12px"><button onclick="load()">تلاش دوباره</button></div></div>';
  }
}
window.load = load;

function render(data){
  const devs = data.devices || [];
  const online = devs.filter(function(d){ return d.online; }).length;
  let html = '<div class="card row"><div class="grow"><div class="model">' + fa(devs.length) + ' دستگاه ثبت‌شده</div>' +
    '<div class="muted">' + fa(online) + ' آنلاین · ' + fa(data.total) + ' از ' + fa(MAX) + ' موقعیت ذخیره‌شده</div></div>' +
    '<button onclick="load()">به‌روزرسانی</button></div>';

  if (!devs.length) html += '<div class="card muted">هنوز دستگاهی ثبت نشده است؛ در اپ تب «موقعیت» را باز کن و ارسال خودکار را روشن کن.</div>';

  for (const d of devs){
    const lat = (d.last_lat === null || d.last_lat === undefined) ? null : d.last_lat;
    const lon = (d.last_lon === null || d.last_lon === undefined) ? null : d.last_lon;
    const map = lat === null ? "" : "https://maps.google.com/?q=" + lat + "," + lon;
    const coords = lat === null ? "بدون مختصات" : (fa(lat.toFixed(5)) + " , " + fa(lon.toFixed(5)));
    const pending = d.pending ? '<span style="color:#b26b00;font-weight:700">در انتظار ارسال…</span>' : "";

    html += '<div class="card">' +
      '<div class="row"><span class="dot ' + (d.online ? 'on' : '') + '"></span>' +
      '<div class="grow"><div class="model">' + esc(d.model || d.device_name || d.device_id) + '</div>' +
      '<div class="muted">' + esc([d.brand, d.device_name, "اندروید " + (d.android || "?")].filter(Boolean).join(" · ")) + '</div></div>' +
      '<span class="badge ' + (d.online ? 'on' : '') + '">' + (d.online ? "آنلاین" : "آفلاین") + '</span></div>' +
      '<div class="meta"><span>آخرین ارسال: ' + ago(d.last_seen) + '</span>' +
      '<span>دقت: ' + (d.last_accuracy ? fa(Math.round(d.last_accuracy)) + " متر" : "نامشخص") + '</span>' +
      '<span>نسخه اپ: ' + esc(d.app_version || "?") + '</span>' + pending + '</div>' +
      '<div class="row" style="margin-top:12px">' +
      '<button class="btn req" data-id="' + esc(d.device_id) + '">درخواست موقعیت</button>' +
      (map ? '<a class="btn ghost" href="' + map + '" target="_blank" rel="noopener">نمایش روی نقشه</a>' : '') +
      '<a class="btn ghost" href="/api/locations?k=' + encodeURIComponent(key) + '&deviceId=' + encodeURIComponent(d.device_id) + '" target="_blank">تاریخچه</a>' +
      '<span class="muted">' + coords + '</span></div>' +
      '</div>';
  }

  html += '<div class="card row"><span class="muted grow">به‌روزرسانی خودکار هر ۱۵ ثانیه</span>' +
    '<button class="ghost" onclick="logout()" style="background:#eef4fb;color:#203a63">خروج</button></div>';

  app.innerHTML = html;
  app.querySelectorAll(".req").forEach(function(b){ b.onclick = function(){ requestNow(b.getAttribute("data-id")); }; });
  clearTimeout(timer);
  timer = setTimeout(load, 15000);
}

async function requestNow(id){
  const r = await fetch("/api/request?k=" + encodeURIComponent(key), {
    method: "POST",
    headers: { "content-type": "application/json" },
    body: JSON.stringify({ deviceId: id })
  });
  const j = await r.json();
  if (!j.ok) { alert("درخواست ثبت نشد: " + (j.error || "خطا")); return; }
  load();
}
window.logout = () => { localStorage.removeItem(STORE); key = ""; clearTimeout(timer); login(); };

if (key) load(); else login();
</script>
</body>
</html>`;
  return new Response(html, {
    headers: { "content-type": "text/html; charset=utf-8", "cache-control": "no-store" },
  });
}