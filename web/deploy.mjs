import fs from "node:fs";

const ACCOUNT = "4628e895d14ed36f52c997dbc546d4dd";
const NAME = "mana";
const token = process.env.CF_API_TOKEN;
if (!token) {
  console.error("CF_API_TOKEN is not set");
  process.exit(1);
}

const htmlRaw = fs.readFileSync(new URL("./index.html", import.meta.url), "utf8");

// فونت وزیرمتن را داخل همان صفحه جاسازی می‌کنیم (بدون درخواست خارجی)
const fontPath = new URL("../app/src/main/res/font/vazirmatn_regular.ttf", import.meta.url);
let fontCss = "";
try {
  const base64 = fs.readFileSync(fontPath).toString("base64");
  fontCss =
    "@font-face{font-family:Vazirmatn;src:url(data:font/ttf;base64," + base64 +
    ") format('truetype');font-weight:100 900;font-style:normal;font-display:swap}";
} catch (error) {
  console.warn("font not found, using system fonts");
}
const html = htmlRaw.replace("/*__VAZIRMATN__*/", fontCss);

const script = `const HTML = ${JSON.stringify(html)};

export default {
  async fetch(request) {
    const url = new URL(request.url);
    if (url.pathname === "/health") {
      return new Response("ok", { headers: { "content-type": "text/plain; charset=utf-8" } });
    }
    return new Response(HTML, {
      headers: {
        "content-type": "text/html; charset=utf-8",
        "cache-control": "public, max-age=600",
        "x-content-type-options": "nosniff",
      },
    });
  },
};
`;

async function api(path, options = {}) {
  const response = await fetch(`https://api.cloudflare.com/client/v4${path}`, {
    ...options,
    headers: { Authorization: `Bearer ${token}`, ...(options.headers || {}) },
  });
  return response.json();
}

const metadata = { main_module: "index.js", compatibility_date: "2026-12-19" };
const form = new FormData();
form.append("metadata", new Blob([JSON.stringify(metadata)], { type: "application/json" }));
form.append("index.js", new Blob([script], { type: "application/javascript+module" }), "index.js");

const upload = await api(`/accounts/${ACCOUNT}/workers/scripts/${NAME}`, { method: "PUT", body: form });
console.log("upload:", upload.success, upload.errors?.length ? JSON.stringify(upload.errors) : "");

const subdomain = await api(`/accounts/${ACCOUNT}/workers/scripts/${NAME}/subdomain`, {
  method: "POST",
  headers: { "content-type": "application/json" },
  body: JSON.stringify({ enabled: true, previews_enabled: false }),
});
console.log("subdomain:", subdomain.success, JSON.stringify(subdomain.result));

console.log(`URL: https://${NAME}.mahdiboybird.workers.dev`);