# Android apps in Nexus windows: setup

**Optional and experimental.** It has been tested only on emulators with a small test app, never on
a physical phone or with other companies' apps. Nexus's own apps work without any of this.

You need Android 12 or newer, and [Shizuku](https://shizuku.rikka.app/), a separate free app made
by other developers. Root is not needed.

1. Open Nexus on the phone (headset off) and tap **Android apps setup (optional)**. The screen shows
   what is done and the next step.
2. Install Shizuku from the [official page](https://shizuku.rikka.app/download/) or its
   [GitHub releases](https://github.com/RikkaApps/Shizuku/releases). Do not use modified copies.
3. Start Shizuku (Android 11 or newer, no computer):
   1. Connect to Wi-Fi.
   2. If there are no Developer options: Settings > About phone, tap **Build number** seven times.
   3. In Developer options turn on **Wireless debugging**.
   4. In Shizuku choose **Pairing**. In Wireless debugging choose **Pair device with pairing code**,
      then type the code into Shizuku's notification.
   5. Back in Shizuku, press **Start**.

   Menu names differ between phones; follow [Shizuku's guide](https://shizuku.rikka.app/guide/setup/).
   Pair only your own phone and never send the pairing code to anyone.
4. In Nexus press **Connect** and allow Nexus in Shizuku's own dialog.
5. When all four lines are ticked, choose **Open … in Nexus**. In the headset view you can also use
   the **Android apps** window on page 2 of Home.

After a phone restart Shizuku usually stops. Start it again, then press **Check again**.

## Using an app window
- Pinch, poke or tap inside the window as you would on the phone screen. Holding for 2 seconds
  (adjustable) lets the app see a long press.
- The arrow button under the window is Android Back.
- The Nexus keyboard types English letters, numbers and symbols only.
- Voice and AI commands cannot tap, type or go Back inside another app. This is on purpose.
- A Bluetooth keyboard or game controller may start talking to the other app directly after you use
  it, because Android sends keys to the display that has focus. Then Nexus does not receive them
  until its own screen is touched. **Not tested with real hardware.**
- Closing the window removes its private display. Nexus does not force-stop the app or delete its data.

## Installing an APK
**Install an APK file** shows the package, version, size, signer fingerprint and where the file came
from. Android then asks you to confirm; Nexus never installs silently. Split APKs and AAB files are
not supported. **This installer has not been run in a test.**

## Turning it off
Open Shizuku > authorised applications and switch Nexus off.

---

<div dir="rtl">

# تطبيقات أندرويد جوه نوافذ Nexus: الإعداد

**ميزة اختيارية وتجريبية.** اتجربت على محاكي بس مع تطبيق تجريبي صغير، ومتجربتش على موبايل حقيقي
ولا مع تطبيقات شركات تانية. تطبيقات Nexus نفسها شغالة من غيرها.

محتاج أندرويد 12 أو أحدث، وتطبيق Shizuku وهو تطبيق مجاني منفصل من مطورين تانيين. مش محتاج روت.

1. افتح Nexus على الموبايل (من غير النضارة) ودوس **إعداد تطبيقات أندرويد (اختياري)**. الشاشة بتوريك
   اللي خلص والخطوة الجاية.
2. ثبت Shizuku من [الصفحة الرسمية](https://shizuku.rikka.app/download/) أو من
   [إصدارات GitHub](https://github.com/RikkaApps/Shizuku/releases). متستخدمش نسخ معدلة.
3. شغل Shizuku (أندرويد 11 أو أحدث من غير كمبيوتر):
   1. اتصل بالواي فاي.
   2. لو مفيش خيارات المطور: الإعدادات > حول الهاتف ودوس على **رقم الإصدار** سبع مرات.
   3. من خيارات المطور شغل **Wireless debugging**.
   4. في Shizuku اختار **Pairing**، ومن Wireless debugging اختار **Pair device with pairing code**
      واكتب الكود في إشعار Shizuku.
   5. ارجع لـ Shizuku ودوس **Start**.

   أسامي القوايم بتختلف من موبايل للتاني، فاتبع [دليل Shizuku](https://shizuku.rikka.app/guide/setup/).
   اقرن موبايلك أنت بس ومتبعتش كود الإقران لأي حد.
4. في Nexus دوس **اتصال** واسمح لـ Nexus من رسالة Shizuku نفسها.
5. لما الأربع سطور يتعلم عليهم، اختار **افتح … في Nexus**. وجوه النضارة تقدر تستخدم نافذة
   **تطبيقات أندرويد** في الصفحة التانية من الرئيسية.

بعد ما الموبايل يعمل إعادة تشغيل Shizuku غالبًا بيقف. شغله تاني ودوس **افحص تاني**.

## استخدام نافذة التطبيق
- اعمل قرصة أو المس أو دوس جوه النافذة زي شاشة الموبايل.
- زرار السهم تحت النافذة هو رجوع أندرويد.
- كيبورد Nexus بيكتب حروف إنجليزي وأرقام ورموز بس.
- الأوامر الصوتية والذكاء الاصطناعي ميقدروش يدوسوا أو يكتبوا أو يرجعوا جوه تطبيق تاني، وده مقصود.
- كيبورد البلوتوث أو دراع الألعاب ممكن يبعت للتطبيق التاني على طول بعد ما تستخدمه، لأن أندرويد بيبعت
  الزراير للشاشة اللي عليها التركيز. **متجربش على أجهزة حقيقية.**
- قفل النافذة بيشيل الشاشة الخاصة بس. Nexus مبيقفلش التطبيق بالعافية ومبيمسحش بياناته.

## تثبيت ملف APK
**ثبت ملف APK** بيعرض اسم الحزمة والإصدار والحجم وبصمة التوقيع ومصدر الملف، وبعدين أندرويد نفسه بيطلب
منك التأكيد. مفيش تثبيت في الخفاء. ملفات Split APK و AAB مش مدعومة. **المثبت ده متجربش في أي اختبار.**

## الإيقاف
افتح Shizuku > التطبيقات المصرح لها واقفل Nexus.

</div>
