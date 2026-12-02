# Android apps in Nexus windows: setup

**Optional and experimental.** It has been tested only on emulators with a small test app of our
own, never on a physical phone or with other companies' apps. Nexus's own apps work without it.

You need Android 12 or newer and Wi-Fi. **No second app, computer or root is needed.** Nexus uses
your phone's own Wireless debugging, which you pair once.

1. Open Nexus on the phone (headset off) and tap **Android apps setup (optional)**. The screen shows
   what is done and the next step.
2. If there are no Developer options: Settings > About phone, tap **Build number** seven times.
3. Connect to Wi-Fi and tap **Start pairing**. Allow the notification if Android asks.
4. In the screen that opens, turn on **Wireless debugging**, open it, and tap **Pair device with
   pairing code**. Keep that code on screen.
5. Pull down the notifications, press **Enter code** on the Nexus notification and type the six
   digits. Without notifications, put Settings beside Nexus in split screen and type the code in Nexus.
6. When the three lines are ticked, choose **Open … in Nexus**. In the headset view you can also use
   the **Android apps** window on page 2 of Home.

Menu names differ between phones
([Android's help](https://developer.android.com/tools/adb#connect-to-a-device-over-wi-fi)).
Pair only your own phone, and never send the pairing code to anyone.

**After a restart** turn Wireless debugging on again; Nexus connects when you open the setup screen
or the Android apps window (or press **Connect**). Pairing is normally needed only once.

## Using app windows
- **Several apps:** Nexus sets no limit. Choose another one from the Android apps window; windows go
  side by side, then in rows above and below. Choosing an app that is already open brings its window
  in front of you. Each open app is a whole extra screen for the phone to draw, so your phone decides
  how many are comfortable: expect lag, heat and battery use as you add more, and Android may close
  apps when memory runs out. From four on, Nexus shows a reminder. It never closes one for this.
- **Portrait or landscape:** press the **round arrow** under a window. Some apps restart when their
  shape changes and lose unsaved work. An app made for one shape only may show black bars.
- Pinch, poke or tap inside a window as you would on the phone screen. Holding for 2 seconds
  (adjustable) lets the app see a long press.
- The **arrow** under a window is Android Back.
- The Nexus keyboard types into the window used last. English letters, numbers and symbols go in as key presses; Arabic and other text is pasted through the clipboard (checked on Android 13 and 14 emulators, not on a phone). A text box that blocks pasting will not take it.
- Voice and AI commands cannot tap, type or go Back inside another app. This is on purpose.
- A Bluetooth keyboard or game controller may talk to the other app directly after you use it,
  because Android sends keys to the display that has focus. **Not tested with real hardware.**
- Closing a window removes its private display. Nexus does not force-stop the app or delete its data.

## Installing an APK
**Install an APK file** shows the package, version, size, signer fingerprint and where the file came
from. Android then asks you to confirm; Nexus never installs silently. Split APKs and AAB files are
not supported. **This installer has not been run in a test.**

## Turning it off
Press **Turn off and delete the pairing** in the setup screen. Then, in Wireless debugging, remove
**Nexus Vision OS** from the paired devices, and turn Wireless debugging off if you do not need it.

---

<div dir="rtl">

# تطبيقات أندرويد جوه نوافذ Nexus: الإعداد

**ميزة اختيارية وتجريبية.** اتجربت على محاكي بس مع تطبيق تجريبي صغير، ومتجربتش على موبايل حقيقي
ولا مع تطبيقات شركات تانية. تطبيقات Nexus نفسها شغالة من غيرها.

محتاج أندرويد 12 أو أحدث وواي فاي. **مش محتاج تطبيق تاني ولا كمبيوتر ولا روت.** Nexus بيستخدم
Wireless debugging الموجود في موبايلك، وبتقترن معاه مرة واحدة.

1. افتح Nexus على الموبايل (من غير النضارة) ودوس **إعداد تطبيقات أندرويد (اختياري)**. الشاشة بتوريك
   اللي خلص والخطوة الجاية.
2. لو مفيش خيارات المطور: الإعدادات > حول الهاتف ودوس على **رقم الإصدار** سبع مرات.
3. اتصل بالواي فاي ودوس **ابدأ الاقتران**، واسمح بالإشعار لو أندرويد سأل.
4. في الشاشة اللي هتفتح شغل **Wireless debugging** وافتحه ودوس **Pair device with pairing code**،
   وسيب الكود على الشاشة.
5. نزل الإشعارات ودوس **اكتب الكود** في إشعار Nexus واكتب الست أرقام. من غير إشعارات، حط الإعدادات
   جنب Nexus في تقسيم الشاشة واكتب الكود جوه Nexus.
6. لما التلات سطور يتعلم عليهم، اختار **افتح … في Nexus**. وجوه النضارة تقدر تستخدم نافذة
   **تطبيقات أندرويد** في الصفحة التانية من الرئيسية.

أسامي القوايم بتختلف من موبايل للتاني. اقرن موبايلك أنت بس ومتبعتش كود الإقران لأي حد.

**بعد إعادة التشغيل** شغل Wireless debugging تاني، و Nexus هيتصل لما تفتح شاشة الإعداد أو نافذة
تطبيقات أندرويد (أو دوس **اتصال**). الاقتران غالبًا محتاج مرة واحدة بس.

## استخدام نوافذ التطبيقات
- **أكتر من تطبيق:** Nexus مش حاطط حد. اختار تطبيق تاني من نافذة تطبيقات أندرويد، والنوافذ بتترص
  جنب بعض وبعدين في صفوف فوق وتحت. لو اخترت تطبيق مفتوح، نافذته هتيجي قدامك. كل تطبيق مفتوح شاشة
  كاملة زيادة، فالموبايل هو اللي بيحدد العدد المريح: كل ما تزود هتلاقي بطء وسخونة واستهلاك بطارية،
  وأندرويد ممكن يقفل تطبيقات لو الذاكرة خلصت. من أول أربعة Nexus بيفكرك، ومبيقفلش حاجة علشان كده.
- **طولي أو عرضي:** دوس على **السهم المدوّر** تحت النافذة. فيه تطبيقات بتعيد تشغيل نفسها لما شكلها
  يتغير وبتضيع الشغل اللي متحفظش، والتطبيق المعمول لشكل واحد ممكن يظهر بحواف سودا.
- اعمل قرصة أو المس أو دوس جوه النافذة زي شاشة الموبايل.
- **السهم** تحت النافذة هو رجوع أندرويد.
- كيبورد Nexus بيكتب حروف إنجليزي وأرقام ورموز بس، في آخر نافذة استخدمتها.
- الأوامر الصوتية والذكاء الاصطناعي ميقدروش يدوسوا أو يكتبوا أو يرجعوا جوه تطبيق تاني، وده مقصود.
- كيبورد البلوتوث أو دراع الألعاب ممكن يبعت للتطبيق التاني على طول بعد ما تستخدمه. **متجربش على
  أجهزة حقيقية.**
- قفل النافذة بيشيل الشاشة الخاصة بس. Nexus مبيقفلش التطبيق بالعافية ومبيمسحش بياناته.

## تثبيت ملف APK
**ثبت ملف APK** بيعرض اسم الحزمة والإصدار والحجم وبصمة التوقيع ومصدر الملف، وبعدين أندرويد نفسه بيطلب
منك التأكيد. مفيش تثبيت في الخفاء. ملفات Split APK و AAB مش مدعومة. **المثبت ده متجربش في أي اختبار.**

## الإيقاف
دوس **اقفل الميزة وامسح الاقتران** في شاشة الإعداد. وبعدين من Wireless debugging امسح
**Nexus Vision OS** من الأجهزة المقترنة، واقفل Wireless debugging لو مش محتاجه.

</div>
