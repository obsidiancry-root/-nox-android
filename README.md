# Nox ☾

پیام‌رسان خصوصی و گاتیک برای اندروید. فقط به یک سرور وصل می‌شه: لپ‌تاپ صاحبش، از راه Tailscale.

A private, gothic messenger for Android. It talks to exactly one server: the owner's own laptop, reached over Tailscale. No Google services, no analytics, no third-party servers.

## چی داره / Features
- چت خصوصی، گروه و کانال با رمزنگاری سرتاسری
- فید، استوری ۲۴ ساعته، ریلز، اکسپلور و پروفایل
- پنل مدیریت مخفی برای صاحب سرور
- تم تیره‌ی گاتیک و فونت وزیرمتن

## ساخت / Build
APK با GitHub Actions ساخته می‌شه (`.github/workflows/build-apk.yml`). از تب **Actions** آخرین اجرای سبز رو باز کن و `nox-debug-apk` رو از Artifacts دانلود کن.

قبل از ساخت نسخه‌ی نهایی، آدرس لپ‌تاپ رو یک‌جا ست کن:

```bash
tools/nox-set-homeserver.sh https://<laptop>.<tailnet>.ts.net
```

## سرور / Server
سرور (Matrix + سرویس اجتماعی Nox) جدا روی لپ‌تاپ Kali Linux اجرا می‌شه.

## License
GNU Affero General Public License v3.0 only. See `LICENSE` and `NOTICE` (required attribution of the upstream open-source project this code is based on).
