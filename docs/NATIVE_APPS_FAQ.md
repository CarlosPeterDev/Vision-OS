# Android apps in windows: questions

**Do I need Shizuku or another app?** No. The connection is built into Nexus.

**Do Nexus's own apps need this setup?** No.

**How many apps at once?** Nexus sets no limit. Your phone does: more apps mean more lag and heat.

**Will every app work?** No promise. Apps may refuse a second screen, stay black, or open on the
phone instead. Banking apps, protected video and games with anti-cheat checks may refuse. Nexus does
not try to get around those protections. No third-party app has been tested.

**Do I need root?** No. Nexus refuses a helper that does not run as Android's ordinary `shell` user.

**My Android is older than 12.** This feature stays off. The rest of Nexus works from Android 10.

**The window is black.** The app may not support a second screen. Open it normally.

**A tap does nothing on a security or settings screen.** On purpose: Nexus sends no input to
Settings, permission, install or its own screens. Use the phone.

**It stopped after a restart.** Turn Wireless debugging on again, then press **Connect**.

**Is it safe?** Wireless debugging gives powerful access to your phone. Nexus's pairing key stays on
the phone, encrypted with Android's Keystore. Nexus connects only to its own phone, starts its small
helper, and closes the connection. The helper can only create Nexus's displays, open an app's normal
start screen on them, send touches and keys there, and remove them. The pairing libraries have not
had a security audit. See [SECURITY.md](SECURITY.md).

---

<div dir="rtl">

# تطبيقات أندرويد في النوافذ: أسئلة

**محتاج Shizuku أو تطبيق تاني؟** لأ. الاتصال بقى جوه Nexus نفسه.

**تطبيقات Nexus محتاجة الإعداد ده؟** لأ.

**كام تطبيق في نفس الوقت؟** Nexus مش حاطط حد. الحد من الموبايل: كل ما تزود يبقى فيه بطء وسخونة أكتر.

**كل التطبيقات هتشتغل؟** مفيش ضمان. فيه تطبيقات ممكن ترفض الشاشة التانية أو تفضل سودا أو تفتح على
الموبايل. تطبيقات البنوك والفيديو المحمي والألعاب اللي فيها حماية من الغش ممكن ترفض، و Nexus مبيحاولش
يتخطى الحماية دي. متجربش أي تطبيق من شركة تانية.

**محتاج روت؟** لأ. Nexus بيرفض أي مساعد مش شغال بمستخدم `shell` العادي بتاع أندرويد.

**أندرويد عندي أقدم من 12.** الميزة دي هتفضل مقفولة، وباقي Nexus شغال من أندرويد 10.

**النافذة سودا.** غالبًا التطبيق مش بيدعم شاشة تانية. افتحه بالطريقة العادية.

**اللمس مش شغال على شاشة أمان أو الإعدادات.** ده مقصود: Nexus مبيبعتش أي لمس لشاشات الإعدادات أو
الأذونات أو التثبيت أو شاشاته هو. استخدم الموبايل.

**وقف بعد إعادة التشغيل.** شغل Wireless debugging تاني ودوس **اتصال**.

**هل ده آمن؟** Wireless debugging بيدي صلاحيات قوية على موبايلك. مفتاح الاقتران بتاع Nexus بيفضل على
الموبايل ومتشفر بـ Android Keystore. Nexus بيتصل بموبايله هو بس، ويشغل المساعد الصغير بتاعه، ويقفل
الاتصال. المساعد يقدر بس يعمل شاشات Nexus، ويفتح عليها شاشة البداية العادية للتطبيق، ويبعت لمس
وزراير هناك، ويشيلها. مكتبات الاقتران متعملهاش مراجعة أمنية.

</div>
