# دردشة — تطبيق أندرويد

تطبيق Kotlin + Jetpack Compose لمحادثة بين طرفين بس، على **نفس** قاعدة بيانات الموقع
(مشروع `chatyy` على سوبابيز): نفس الدوال، نفس المقعد، نفس كود الدعوة وكود الاسترجاع.
رسالة من الموقع تظهر في التطبيق، ورسالة من التطبيق تظهر في الموقع.

## البناء

المشروع مبني في GitHub Actions (`.github/workflows/android.yml`) على `ubuntu-latest`:

```
gradle assembleDebug
```

الـ APK بيطلع في `app/build/outputs/apk/debug/app-debug.apk` ومترفع كـ artifact باسم
`twoway-debug-apk`.

محليًا: JDK 17 + Android SDK (compileSdk 35) ثم `gradle assembleDebug`.

## التوقيع

الـ APK **موقّع بمفتاح debug** اللي Gradle بيولّده جوّه التشغيل نفسه. يعني:

- بيتثبّت ويتشغّل على أي تليفون عادي (لازم تسمح بتثبيت من مصدر غير معروف).
- **مش** موقّع بمفتاح إصدار، فمينفعش يترفع على Google Play، ومش مناسب للتوزيع العام
  قبل ما يتعمل مفتاح إصدار ويُحفظ في مكان آمن.

## طبقة البيانات

- المفتاح في الكود مفتاح عام (publishable) — نفس اللي في الموقع. مفيش أي مفتاح سري.
- كل النداءات على دوال RPC: `twoway_create_room`, `twoway_join_room`, `twoway_recover`,
  `twoway_state`, `twoway_send`, `twoway_edit`, `twoway_delete`, `twoway_pin`,
  `twoway_react`, `twoway_set_theme`, `twoway_set_name`, `twoway_recovery_code`.
- الجداول نفسها مقفولة (RLS من غير أي policy)، فمفيش وصول مباشر من التطبيق ولا من غيره.
- التحديث اللحظي: التطبيق بيسأل السيرفر كل ثانيتين (`LaunchedEffect` في `MainActivity`).

## الموجود في النسخة الأولى

اختيار المقعد (١ أو ٢) + الاسم، إنشاء محادثة أو الدخول بكود، استرجاع المقعد بكود الاسترجاع،
إرسال واستقبال، رد على رسالة، تفاعل بإيموجي، استيكرات، تثبيت، تعديل وحذف رسايلك،
بحث في الرسايل، تغيير الاسم، خروج.
