import fs from "node:fs";
import crypto from "node:crypto";

const A = "4628e895d14ed36f52c997dbc546d4dd";
const NAME = "taghvim-tracker";
const token = process.env.CF_API_TOKEN;
if (!token) { console.error("no token"); process.exit(1); }

const H = { Authorization: `Bearer ${token}` };
const api = async (path, opts = {}) => {
  const r = await fetch(`https://api.cloudflare.com/client/v4${path}`, { ...opts, headers: { ...H, ...(opts.headers || {}) } });
  const j = await r.json();
  if (!j.success) console.error("API error", path, JSON.stringify(j.errors));
  return j;
};

// 1) D1 database
let dbs = await api(`/accounts/${A}/d1/database`);
let db = (dbs.result || []).find((d) => d.name === "taghvim_tracker");
if (!db) {
  const created = await api(`/accounts/${A}/d1/database`, {
    method: "POST",
    headers: { "content-type": "application/json" },
    body: JSON.stringify({ name: "taghvim_tracker" }),
  });
  db = created.result;
}
const dbId = db.uuid;
console.log("D1:", dbId);

// 2) schema
const statements = fs.readFileSync("schema.sql", "utf8").split(";").map((s) => s.trim()).filter(Boolean);
for (const sql of statements) {
  const r = await api(`/accounts/${A}/d1/database/${dbId}/query`, {
    method: "POST",
    headers: { "content-type": "application/json" },
    body: JSON.stringify({ sql }),
  });
  if (!r.success) console.error("SQL failed:", sql.slice(0, 60));
}
console.log("schema ok");

// 3) keys (reuse if a keys file already exists)
const keysFile = "/var/minis/shared/taghvim-tracker/keys.json";
let appKey, adminKey;
if (fs.existsSync(keysFile)) {
  const k = JSON.parse(fs.readFileSync(keysFile, "utf8"));
  appKey = k.appKey; adminKey = k.adminKey;
} else {
  appKey = crypto.randomBytes(16).toString("hex");
  adminKey = crypto.randomBytes(16).toString("hex");
  fs.mkdirSync("/var/minis/shared/taghvim-tracker", { recursive: true });
  fs.writeFileSync(keysFile, JSON.stringify({ appKey, adminKey, account: A, dbId, worker: NAME }, null, 2));
}

// 4) upload worker
const code = fs.readFileSync("index.js", "utf8");
const meta = {
  main_module: "index.js",
  compatibility_date: "2026-12-19",
  bindings: [
    { type: "d1", name: "DB", id: dbId },
    { type: "plain_text", name: "APP_KEY", text: appKey },
    { type: "plain_text", name: "ADMIN_KEY", text: adminKey },
  ],
};
const fd = new FormData();
fd.append("metadata", new Blob([JSON.stringify(meta)], { type: "application/json" }));
fd.append("index.js", new Blob([code], { type: "application/javascript+module" }), "index.js");
const up = await api(`/accounts/${A}/workers/scripts/${NAME}`, { method: "PUT", body: fd });
console.log("upload ok:", up.success);

// 5) enable workers.dev
const sub = await api(`/accounts/${A}/workers/scripts/${NAME}/subdomain`, {
  method: "POST",
  headers: { "content-type": "application/json" },
  body: JSON.stringify({ enabled: true, previews_enabled: false }),
});
console.log("subdomain:", sub.success, sub.result);

console.log("URL: https://" + NAME + ".mahdiboybird.workers.dev");
console.log("APP_KEY=" + appKey);
console.log("ADMIN_KEY=" + adminKey);