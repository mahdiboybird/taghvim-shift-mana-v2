# ملاحظات و قواعد ProGuard برای نسخهٔ release
# فعلاً کوچک‌سازی خاموش است؛ در صورت فعال‌سازی، کلاس‌های org.json و مدل‌ها را نگه دار.
-keep class ir.sakhtgah56.taghvimshift.data.** { *; }
-keep class org.json.** { *; }