# هوش‌کیبورد فارسی

پروژهٔ کیبورد فارسی اندروید. نسخهٔ فعلی شامل سرویس IME پایه و یک موتور واقعی متن‌به‌گفتار فارسی آفلاین است.

## موتور گفتار
موتور «آوا» از پروژهٔ AvaCore استفاده می‌کند (کد GPL-3.0، موتور Sherpa-ONNX و صدای فارسی Piper). فایل‌های بزرگ هنگام ساخت از منبع اصلی دریافت می‌شوند و داخل APK قرار می‌گیرند؛ پس از نصب، تولید گفتار روی خود گوشی و بدون اینترنت انجام می‌شود. در تنظیمات Android → Text-to-speech output، موتور «صدای فارسی آوا» را انتخاب کنید.

## وضعیت سایر قابلیت‌ها
- کیبورد فارسی native: نسخهٔ پایه اضافه شده؛ هنوز چیدمان و امکانات کامل سامسونگ نیست.
- متن‌به‌گفتار فارسی آفلاین: موتور AvaCore در فرایند ساخت به پروژه افزوده می‌شود.
- گفتاربه‌متن فارسی آفلاین: مدل Shenava و اتصال sherpa-onnx هنوز نیازمند پیاده‌سازی و آزمون است.
- اصلاح املایی، فرهنگ لغت و پیش‌بینی کلمه بعدی: در حال توسعه؛ هنوز مدل نهایی در APK نیست.
- ۱۰۰۰ استیکر و پیشنهاد هوشمند: هنوز در APK ادغام نشده‌اند.

## منابع و مجوزها
- AvaCore: GPL-3.0 — https://github.com/PlayFoundryHQ/AvaCore
- Sherpa-ONNX: Apache-2.0 — https://github.com/k2-fsa/sherpa-onnx
- Piper Persian voice and eSpeak-NG assets: see upstream notices in AvaCore.
- This project must preserve GPL-3.0 notices for the integrated AvaCore code.

## Build
GitHub Actions provisions the offline voice engine and builds the debug APK.
