# taghvim-tracker (Cloudflare Worker)

سرور ثبت موقعیت برای اپ «تقویم شیفت مانا».

- ورکر: `taghvim-tracker` روی `https://taghvim-tracker.mahdiboybird.workers.dev`
- دیتابیس: D1 با نام `taghvim_tracker`
- حداکثر ۳۰۰ موقعیت؛ با هر ثبت، قدیمی‌ترها حذف می‌شوند.

## API

| متد | مسیر | توضیح |
| --- | --- | --- |
| `POST` | `/api/checkin` (هدر `x-app-key`) | ثبت موقعیت + مدل دستگاه |
| `GET` | `/api/devices?k=ADMIN_KEY` | فهرست دستگاه‌ها با وضعیت آنلاین |
| `GET` | `/api/locations?k=ADMIN_KEY&deviceId=...` | تاریخچهٔ موقعیت‌های یک دستگاه |
| `GET` | `/` | پنل وب |

آنلاین = ارسال در ۱۰ دقیقهٔ اخیر. هر دستگاه حداکثر هر ۲۰ ثانیه یک ثبت.

## دیپلوی مجدد

```bash
cd worker
CF_API_TOKEN=... node deploy.mjs
```

`deploy.mjs` دیتابیس D1 را می‌سازد (یا پیدا می‌کند)، اسکیمای `schema.sql` را اعمال می‌کند،
ورکر را با بایندینگ‌های `DB` / `APP_KEY` / `ADMIN_KEY` آپلود می‌کند و workers.dev را فعال می‌کند.
کلیدها در `/var/minis/shared/taghvim-tracker/keys.json` نگه داشته می‌شوند.

## امنیت

- `APP_KEY` فقط اجازهٔ نوشتن دارد و داخل اپ است (قابل استخراج از APK).
- `ADMIN_KEY` فقط روی سرور است و برای دیدن پنل لازم است؛ داخل اپ ذخیره نمی‌شود.
- ارسال فقط دستی و با تأیید کاربر انجام می‌شود.