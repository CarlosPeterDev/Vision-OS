<div align="center">

<img src="https://capsule-render.vercel.app/api?type=waving&height=170&color=0:07111f,40:172554,75:4c1d95,100:0891b2&text=NEXUS%20VISION%20OS&fontColor=ffffff&fontSize=42&fontAlignY=42&desc=Spatial%20computing%20for%20Android&descAlignY=65&descSize=17&animation=fadeIn" width="100%" alt="Nexus Vision OS — spatial computing for Android">

<p>
  <a href="https://github.com/CarlosPeterDev/Vision-OS/releases"><img src="https://img.shields.io/github/v/release/CarlosPeterDev/Vision-OS?style=for-the-badge&color=7c3aed&label=LATEST%20RELEASE" alt="Latest release"></a>
  <a href="https://github.com/CarlosPeterDev/Vision-OS/actions/workflows/build.yml"><img src="https://img.shields.io/github/actions/workflow/status/CarlosPeterDev/Vision-OS/build.yml?branch=main&style=for-the-badge&label=BUILD" alt="Build status"></a>
  <img src="https://img.shields.io/badge/Android-10%2B-3ddc84?style=for-the-badge&logo=android&logoColor=white" alt="Android 10 and newer">
  <img src="https://img.shields.io/badge/Platform-ARM64-0ea5e9?style=for-the-badge" alt="ARM64">
</p>

**Your Android screen becomes a spatial workspace.**  
Float glass-like windows in your camera view or immersive virtual places. Reach them with hand gestures, voice, touch, or connected input devices.

<a href="https://github.com/CarlosPeterDev/Vision-OS/releases/latest"><img src="https://img.shields.io/badge/⬇%20Download-Latest%20APK-6d28d9?style=for-the-badge" alt="Download latest APK"></a>
<a href="#screenshots"><img src="https://img.shields.io/badge/Explore-Screenshots-0891b2?style=for-the-badge" alt="Explore screenshots"></a>
<a href="docs/VOICE.md"><img src="https://img.shields.io/badge/Explore-Voice%20Commands-334155?style=for-the-badge" alt="Voice commands"></a>

</div>

## First look

<table>
<tr><td align="center" width="33%"><a href="screenshots/start-screen.png"><img src="screenshots/start-screen.png" alt="Start screen" width="260"></a><br><strong>Start screen</strong></td><td align="center" width="33%"><a href="screenshots/spatial-home.png"><img src="screenshots/spatial-home.png" alt="Spatial home" width="260"></a><br><strong>Spatial home</strong></td><td align="center" width="33%"><a href="screenshots/headset.png"><img src="screenshots/headset.png" alt="Headset view" width="260"></a><br><strong>Headset view</strong></td></tr>
<tr><td align="center" width="33%"><a href="screenshots/app-center.png"><img src="screenshots/app-center.png" alt="App center" width="260"></a><br><strong>App center</strong></td><td align="center" width="33%"><a href="screenshots/control-places.png"><img src="screenshots/control-places.png" alt="Control Center" width="260"></a><br><strong>Control Center</strong></td><td align="center" width="33%"><a href="screenshots/walk-mode.png"><img src="screenshots/walk-mode.png" alt="Walk mode" width="260"></a><br><strong>Walk mode</strong></td></tr>
</table>

<div align="center"><sub>Real project screenshots from the Android 14 emulator. Select any image to view it at full size.</sub></div>

## What is Nexus Vision OS?

Nexus is an experimental Android spatial-computing environment. It places resizable, movable app windows over a live camera view or a virtual environment, then gives you several ways to interact with them.

<table>
<tr>
<td width="50%" valign="top">

### ✋ Natural interaction
Pinch, poke, point, drag, flick, or use configurable hand shortcuts. Touch and connected mouse, keyboard, and game controllers are also supported.

</td>
<td width="50%" valign="top">

### 🎙️ Voice-first control
Use 100+ offline English and Arabic commands for windows, navigation, typing, media, and system actions. Optional AI control is permission-limited.

</td>
</tr>
<tr>
<td width="50%" valign="top">

### 🪟 Spatial windows
Move, resize, scale, curve, minimize, restore, and arrange liquid-glass windows. Your workspace can return when you reopen Nexus.

</td>
<td width="50%" valign="top">

### 🌌 Immersive places
Switch between camera passthrough and virtual environments such as mountains, ocean, cinema, beach, dusk, and deep space.

</td>
</tr>
<tr>
<td width="50%" valign="top">

### 📱 Phone companion
Manage apps, settings, help, lens fit, and setup from a bilingual English/Arabic phone interface.

</td>
<td width="50%" valign="top">

### 🧩 Built-in tools
Browser, files, media player, notes, calendar, tasks, photos, games, weather, calculator, paint, and more.

</td>
</tr>
</table>

## How the experience fits together

```mermaid
flowchart LR
    A["Android phone<br/>Camera + sensors"] --> B["Nexus spatial engine"]
    B --> C["Floating windows"]
    C --> D["Built-in apps"]
    C --> E["Optional Android apps"]
    F["Hands / touch"] --> B
    G["Voice commands"] --> B
    H["Mouse / keyboard / controller"] --> B
    I["Camera view or virtual place"] --> C
    B --> J["Saved workspace"]
```

> **Designed as an experimental project:** compatibility and some advanced capabilities depend on the Android version, device hardware, and optional services. See the testing and limitations sections before relying on a feature.

## Get started

| Requirement | Details |
|---|---|
| Android | Android 10 or newer |
| CPU architecture | ARM64 |
| Install | Download the APK from the [latest GitHub release](https://github.com/CarlosPeterDev/Vision-OS/releases/latest) |
| Account | No Nexus account required |
| AI | Not required for core features; optional AI control needs a model you configure |

---

## Detailed capabilities
- **Home and Control Center in the headset:** Home keeps its icon pages and adds a list of everything it can open
  (built-in apps, saved web pages, installed Android apps) with search, favourites and recent apps shared with the
  phone screens. Control Center adds a list of places, immersion, microphone status, tracking controls, Home, Settings
  and an Exit that must be pressed twice.
- **Phone apps by voice:** say “open YouTube” (or “افتح يوتيوب”) with voice control on. Nexus shows the matching
  installed apps, and you pinch or tap one to open it in a window. Voice and the AI model cannot press that button,
  because opening another app uses the helper's extra access. It needs Android 12 or newer and the Android apps setup.
- **Your windows come back:** open windows are saved while you use them, including minimized ones and Android app
  windows, and return the next time unless you choose to start fresh. What is inside an Android app is saved by that app,
  not by Nexus. The tutorial opens by itself only the first time.
- **Phone app:** Home, Apps, Learn and Settings in English and Arabic. First-run setup keeps your
  place and can be repeated; only the safety and privacy page cannot be skipped. Apps has search,
  favourites and recently used apps, Learn has searchable help, and Settings has one search across
  all options, including the ones also found inside spatial mode (actions that need the headset view,
  such as camera calibration, stay there).
- **Lens position:** move the left lens picture, the right one or both, or bring them closer or
  apart, with a preview. In Home > Screen fit inside the headset, or Settings > Lens position on the phone.
- **Taskbar:** a bar under the windows with Home and every open or minimized window. Press one to
  bring it back or minimize it.
- **Windows:** liquid glass, smooth animations (reduced automatically below 15 FPS), move, scale,
  free width and height, distance, curved cinema screen, saved layouts, control center. Either
  lower corner resizes, with the opposite top corner staying put. Optional: windows keep the same
  apparent size as they move nearer or farther, and reduced motion (also follows Android's "remove
  animations"). The content redraws at its new size when the corner is let go.
- **Hands (MediaPipe):** pinch or direct poke to click, drag to scroll, flick, look-and-pinch,
  calibration, left/right hand choice, hand menu, tutorial. A press is a click; only a hold of
  2 seconds (adjustable) is a long press, and lag does not count towards it.
- **Hand shortcuts:** seven still hand shapes each have an action you can change, in Hand practice
  or in the phone's Settings. Held for one second. Unless you change it: two fingers open Home,
  three show all apps, thumbs up recentres.
- **Hand practice:** what the tracker sees, plain advice when it struggles, a pinch exercise and
  easier/harder pinch settings.
- **Keyboard suggestions:** finishes words, guesses the next word from your own typing and fixes
  one-letter slips. Learned words stay on the phone. There is no swipe typing.
- **Mouse, keyboard and game controller** (Bluetooth or USB, paired in the phone's settings). A
  mouse and the left stick move a cursor in the view; keys type into the focused window.
- **Speed check:** frames per second, tracking delay, memory and battery use per hour (shown only
  after five measured minutes). Optional crash reports stay on the phone until you share them and
  leave out error messages and your content. Crashes inside native libraries are not captured.
- **Voice:** over 100 offline English and Arabic commands for windows, pointing, typing, browser,
  media, view and system. `type …`, `search for …`, `go to …`, `click …`, `set timer for … minutes`,
  `add task …`. Pointing works by voice too: “click”, “double click”, “long click”, “scroll up”,
  “scroll down”, “scroll left”, “scroll right”, “again”. These act on Nexus's own windows and window
  buttons, not inside Android app windows. The Voice app lists them all.
- **AI control:** other sentences go, as text, to the AI model you configure. It can only reply
  with commands from the same list. Presses, Enter, closing everything, paste, cut, clear and
  risky button names (pay, send, delete and similar) need "confirm". Can be turned off.
- **Android apps (optional, experimental):** on Android 12 or newer, several installed apps can
  be open at once in Nexus windows (no set limit; the phone decides how many run well), each switchable between portrait and landscape. It uses the
  phone's own Wireless debugging, paired once inside Nexus: no second app, computer or root. Not
  every app will work. APK files can be installed through Android's own confirmation. See
  [setup (English and Arabic)](docs/NATIVE_APPS_SETUP.md), [questions](docs/NATIVE_APPS_FAQ.md),
  [security](docs/SECURITY.md) and [third-party licences](docs/THIRD_PARTY.md).
- **Browser:** tabs that reopen, bookmarks, history, downloads, search engine choice, desktop sites.
  A page's full screen video fills the browser window, with an
  exit button; Back also leaves it. Website sign-ins stay on the phone until you sign out in Settings. Some companies, including
  Google, may refuse sign-in inside a built-in browser.
- **Files:** import copies into "My files"; open pictures, video, audio, PDF and text (editable);
  save a copy to Downloads. A chosen phone folder can be browsed read-only.
- **Apps:** photos, photo and video capture (no sound), notes, tasks, calendar, calculator,
  converter, paint, games, weather, clock, media player, keyboard (EN/AR), Nexus assistant.
- **Spaces and voice shortcuts:** three saved sets of windows (work, study, cinema), and your own
  phrases that each run up to eight built-in commands. Risky steps still ask first.
- **Reminders and calendar:** add events with a reminder, or say "remind me in 10 minutes to ...".
  They are stored on the phone; with notification permission they also arrive when spatial mode is
  closed (Android may be a few minutes late). An event can be copied to the phone's calendar.
- **Player:** several files as a playlist, SRT/VTT subtitle files with timing adjustment, and a
  large or very large curved screen.
- **Walk mode (6DoF, optional):** with Google's ARCore, windows stay in place while you walk. Turn it
  on in Controls or say "walk mode on". It needs an ARCore phone and Google Play Services for AR (free).
  When tracking is lost the view keeps turning with the motion sensor. Uses more battery and heat.
- **Heat:** follows Android's thermal status and does less work as the phone warms (lighter glass,
  slower hand tracking, 30 FPS when very hot). It never stops the app and can be turned off.
- **Conversation:** the assistant keeps listening after each reply until you say "bye" / "خلاص" or stay
  silent. Talking over a reply stops it and your words are answered. A configured AI model also gets
  the last few turns.
- **Phone test:** Speed check > Test on this phone: camera, hand signals, microphone, speaker, speech,
  interruption, walk mode and heat, with a report you can share.
- **Places:** dusk, night, mountains, ocean, cinema hall, deep space, beach, or your own 360° photo.
- **3D interface sound** (left/right, needs headphones) and an opening animation.
- **Headset screen fit:** move each eye's picture on its own, change the gap, width and height with
  buttons, by dragging with a finger (two fingers resize, double tap finishes) or by voice ("wider
  gap", "screens closer", "bigger screens"). Messages and the listening and recording badges are
  drawn in both eyes.
- **Voice engine:** ElevenLabs (optional, your own key) with Android speech as fallback.
  See [docs/VOICE.md](docs/VOICE.md).

No account, API key or paid plan is needed. AI control of free-form requests needs an AI model.

The app no longer slows or stops itself when the phone is hot. Android's own heat protection still
applies. If the phone gets hot, take it out of the headset and let it cool.


## What has been tested
"Emulator" means an Android 14 emulator in CI. **The assistant that wrote this has not tested on a
physical phone.**

| Area | Status |
|---|---|
| Core logic (windows, gestures, press timing, commands, AI command filter, converter, games) | Unit tests |
| Spatial view, Home, most app windows, headset view | Emulator screenshots |
| Short press opens, 2 s hold is a long press; effects reduce below 15 FPS | Emulator |
| Photo and video saving | Emulator checks that the save succeeds; the video was not played back |
| Typing and window reshaping by command | Emulator, by injecting the sentence as text |
| Keys from a keyboard typed into Notes | Emulator, with injected key events (no real Bluetooth device) |
| Hand shapes, tracking advice, suggestions, cursor, crash report contents, battery sums | Unit tests with made-up input |
| Practice and Speed check windows | Emulator screenshot |
| Real mouse, game controller or Bluetooth keyboard | **Not tested** |
| Hand shapes with a real hand; catching and sharing a real crash | **Not tested** |
| Speech recognition (microphone), offline language packs | **Not tested** |
| AI control with a real provider; ElevenLabs live | **Not tested** |
| Real hand gestures, direct touch, calibration, hand occlusion | **Not tested** |
| Website sign-in persistence, file import, PDF viewer, downloads, weather | **Not tested** |
| GPU hand tracking (off by default, falls back to CPU after a crash) | **Not tested** |
| Release signing with your key | **Not tested** until the secrets are added |
| Same window size in camera view and virtual places | Unit test and emulator screenshots |
| Phone app: setup resume and skipping, app lists, help search rules | Unit tests |
| Phone app: walk through setup, tabs, settings search, lens screen, previous session and Arabic screens | Android 14 emulator |
| Phone app: most individual settings switches, opening an installed app from the Apps tab, screen readers, small screens, large system text, tablets | **Not tested** |
| Two resize corners, pinned corner, saved positions, same apparent size, reduced motion | Unit tests; handles seen in emulator screenshots, **dragging them not tested on Android** |
| Walk mode maths (pose joining, rays after walking, picture conversion) | Unit tests with made-up input |
| Walk mode with real ARCore | **Not tested**; the emulator only checks that asking for it does not crash |
| Input matches the animated window on screen; overlaps pick the window painted on top | Unit tests |
| Tutorial counts only the lesson's own action; skipped lessons are not counted | Unit tests; first lesson seen in an emulator screenshot |
| Browser full screen video | Builds; **not tested** with any video |
| Android apps: pairing, helper, up to four own test apps at once, taps reach only the app in front, reconnect, cleanup | Android 13 and 14 emulators ([details](docs/NATIVE_APPS_ARCHITECTURE.md)) |
| Android apps: portrait/landscape button and the window's Back button | Android 14 emulator only |
| Voice and AI commands cannot press into another app | Unit test of the rule |
| Android apps: third-party apps, many at once on a real device, heat and speed, typing, dragging, long press, corner resizing, pinch, headset view, APK installer, Android 12 or 15+, any physical phone | **Not tested** |
| Heat steps | Unit tests; **not tested** on a hot phone |
| Conversation and interruption logic | Unit tests with fake audio; **not tested** with a real microphone |
| Phone test window | Builds and opens; its tests were **not run** on a phone |
| Screen fit by voice, messages drawn in both eyes | Emulator screenshot |
| Moving screens by finger drag | **Not tested** |
| Example voice shortcut, study space, spoken 1-minute reminder, new places | Emulator |
| Warning for an event time that has passed | **Not tested on screen** |
| Reminder notification with spatial mode closed or after a restart | **Not tested** |
| Subtitles, playlist, own 360° photo, copying to the phone calendar | **Not tested on Android** (subtitle reading has unit tests) |
| 3D sound by ear | **Not tested** |
| Headset optics and comfort | **Not tested**; experimental, seated use only |

## Limits
Without walk mode, head tracking is rotation only. Walk mode has no obstacle warnings. No eye
tracking, no true stereo passthrough and no real depth from one camera. Offline recognition depends on your phone: normally Android 12 or
newer with the language pack installed. With "Offline only" off, the phone's speech service may
use the internet; the listening badge shows which service is in use.

## Keep your data across updates
Without a signing key, every build is signed with a new one-time key, so you must uninstall before
updating, which deletes sign-ins, notes and imported files. To fix this once:
1. Make a key (`keytool -genkeypair -keystore nexus.jks -storetype PKCS12 -alias nexus -keyalg RSA
   -keysize 3072 -validity 10000`), using the same password for the store and the key.
2. In the repository: Settings > Secrets and variables > Actions, add `NEXUS_KEYSTORE_PASSWORD`
   and `NEXUS_KEYSTORE_BASE64` (the output of `base64 -w0 nexus.jks`).
3. Run the Build workflow. Uninstall the old app one last time and install the new APK.

The release then has a signed APK and AAB. Without a key, both are debug-signed. Keep a private backup of the key. Never commit it.

## Test on a real phone
1. The camera image is upright and matches where you point (otherwise: Settings > Rotate camera).
2. The hand outline lies on your hand; a quick pinch clicks; lowering your hand leaves nothing stuck.
3. Voice app > Start. Say "open notes", tap the text field, say "type hello".
4. Sign in to a website, close the browser, open it again.
5. Files > Import a PDF and a picture and open both.
6. Take a photo and record a short video, then play it.
7. Home > Screen fit > Drag with finger: line up both pictures, double tap, then put the phone in
   the headset and fine tune with the buttons. Check that messages look single and sharp.
8. Covering or losing the camera shows a stop warning, not a frozen picture.
9. Run Speed check > Test on this phone and share the report.
10. Try each hand shape and the pointing sentences with your own hand and voice.

## Modules
- `xr-engine`: pure Kotlin math, windows, gestures, commands and small app logic.
- `audio-engine`: pure Kotlin voice engine. It does not depend on any AI model.
- `ai-assistant`: AI wire protocol.
- `app`: Android camera, sensors, renderer, apps and screens.

## Build
GitHub Actions (`.github/workflows/build.yml`) runs unit tests and lint, builds the app, runs the
emulator smoke test, and publishes a release only if all pass. Releases tagged `smoke-failed-*`
hold diagnostics from failed runs and contain no app.
Locally: JDK 17, Android SDK 36 and Gradle 8.11.1, then `gradle :app:assembleDebug`.
Pure logic tests: `./run-core-tests.sh`.

<!-- RELEASE-SCREENSHOTS:START -->
## Screenshots

Screenshots from the **v0.1.70-dev** release. Select any image to open it at full size.

<details><summary><strong>Apps</strong> · 19 screenshots</summary>

<table>
<tr><td align="center" width="33%"><a href="screenshots/app-browser.png"><img src="screenshots/app-browser.png" alt="App Browser" width="240"></a><br><sub>App Browser</sub></td><td align="center" width="33%"><a href="screenshots/app-calendar.png"><img src="screenshots/app-calendar.png" alt="App Calendar" width="240"></a><br><sub>App Calendar</sub></td><td align="center" width="33%"><a href="screenshots/app-camera.png"><img src="screenshots/app-camera.png" alt="App Camera" width="240"></a><br><sub>App Camera</sub></td></tr>
<tr><td align="center" width="33%"><a href="screenshots/app-center.png"><img src="screenshots/app-center.png" alt="App Center" width="240"></a><br><sub>App Center</sub></td><td align="center" width="33%"><a href="screenshots/app-checkup.png"><img src="screenshots/app-checkup.png" alt="App Checkup" width="240"></a><br><sub>App Checkup</sub></td><td align="center" width="33%"><a href="screenshots/app-converter.png"><img src="screenshots/app-converter.png" alt="App Converter" width="240"></a><br><sub>App Converter</sub></td></tr>
<tr><td align="center" width="33%"><a href="screenshots/app-files.png"><img src="screenshots/app-files.png" alt="App Files" width="240"></a><br><sub>App Files</sub></td><td align="center" width="33%"><a href="screenshots/app-fit.png"><img src="screenshots/app-fit.png" alt="App Fit" width="240"></a><br><sub>App Fit</sub></td><td align="center" width="33%"><a href="screenshots/app-games.png"><img src="screenshots/app-games.png" alt="App Games" width="240"></a><br><sub>App Games</sub></td></tr>
<tr><td align="center" width="33%"><a href="screenshots/app-keyboard.png"><img src="screenshots/app-keyboard.png" alt="App Keyboard" width="240"></a><br><sub>App Keyboard</sub></td><td align="center" width="33%"><a href="screenshots/app-media.png"><img src="screenshots/app-media.png" alt="App Media" width="240"></a><br><sub>App Media</sub></td><td align="center" width="33%"><a href="screenshots/app-paint.png"><img src="screenshots/app-paint.png" alt="App Paint" width="240"></a><br><sub>App Paint</sub></td></tr>
<tr><td align="center" width="33%"><a href="screenshots/app-photos.png"><img src="screenshots/app-photos.png" alt="App Photos" width="240"></a><br><sub>App Photos</sub></td><td align="center" width="33%"><a href="screenshots/app-practice.png"><img src="screenshots/app-practice.png" alt="App Practice" width="240"></a><br><sub>App Practice</sub></td><td align="center" width="33%"><a href="screenshots/app-settings.png"><img src="screenshots/app-settings.png" alt="App Settings" width="240"></a><br><sub>App Settings</sub></td></tr>
<tr><td align="center" width="33%"><a href="screenshots/app-spaces.png"><img src="screenshots/app-spaces.png" alt="App Spaces" width="240"></a><br><sub>App Spaces</sub></td><td align="center" width="33%"><a href="screenshots/app-tasks.png"><img src="screenshots/app-tasks.png" alt="App Tasks" width="240"></a><br><sub>App Tasks</sub></td><td align="center" width="33%"><a href="screenshots/app-voice.png"><img src="screenshots/app-voice.png" alt="App Voice" width="240"></a><br><sub>App Voice</sub></td></tr>
<tr><td align="center" width="33%"><a href="screenshots/app-weather.png"><img src="screenshots/app-weather.png" alt="App Weather" width="240"></a><br><sub>App Weather</sub></td><td></td><td></td></tr>
</table>

</details>

<details><summary><strong>Home and navigation</strong> · 5 screenshots</summary>

<table>
<tr><td align="center" width="33%"><a href="screenshots/home-library-all.png"><img src="screenshots/home-library-all.png" alt="Home Library All" width="240"></a><br><sub>Home Library All</sub></td><td align="center" width="33%"><a href="screenshots/home-library-scrolled.png"><img src="screenshots/home-library-scrolled.png" alt="Home Library Scrolled" width="240"></a><br><sub>Home Library Scrolled</sub></td><td align="center" width="33%"><a href="screenshots/home-library.png"><img src="screenshots/home-library.png" alt="Home Library" width="240"></a><br><sub>Home Library</sub></td></tr>
<tr><td align="center" width="33%"><a href="screenshots/start-screen.png"><img src="screenshots/start-screen.png" alt="Start Screen" width="240"></a><br><sub>Start Screen</sub></td><td align="center" width="33%"><a href="screenshots/taskbar.png"><img src="screenshots/taskbar.png" alt="Taskbar" width="240"></a><br><sub>Taskbar</sub></td><td></td></tr>
</table>

</details>

<details><summary><strong>Headset and fitting</strong> · 5 screenshots</summary>

<table>
<tr><td align="center" width="33%"><a href="screenshots/headset-captions.png"><img src="screenshots/headset-captions.png" alt="Headset Captions" width="240"></a><br><sub>Headset Captions</sub></td><td align="center" width="33%"><a href="screenshots/headset-finger-fit.png"><img src="screenshots/headset-finger-fit.png" alt="Headset Finger Fit" width="240"></a><br><sub>Headset Finger Fit</sub></td><td align="center" width="33%"><a href="screenshots/headset-fitted.png"><img src="screenshots/headset-fitted.png" alt="Headset Fitted" width="240"></a><br><sub>Headset Fitted</sub></td></tr>
<tr><td align="center" width="33%"><a href="screenshots/headset-recording.png"><img src="screenshots/headset-recording.png" alt="Headset Recording" width="240"></a><br><sub>Headset Recording</sub></td><td align="center" width="33%"><a href="screenshots/headset.png"><img src="screenshots/headset.png" alt="Headset" width="240"></a><br><sub>Headset</sub></td><td></td></tr>
</table>

</details>

<details><summary><strong>Spatial mode and places</strong> · 4 screenshots</summary>

<table>
<tr><td align="center" width="33%"><a href="screenshots/new-place.png"><img src="screenshots/new-place.png" alt="New Place" width="240"></a><br><sub>New Place</sub></td><td align="center" width="33%"><a href="screenshots/spatial-after-tap.png"><img src="screenshots/spatial-after-tap.png" alt="Spatial After Tap" width="240"></a><br><sub>Spatial After Tap</sub></td><td align="center" width="33%"><a href="screenshots/spatial-home.png"><img src="screenshots/spatial-home.png" alt="Spatial Home" width="240"></a><br><sub>Spatial Home</sub></td></tr>
<tr><td align="center" width="33%"><a href="screenshots/walk-mode.png"><img src="screenshots/walk-mode.png" alt="Walk Mode" width="240"></a><br><sub>Walk Mode</sub></td><td></td><td></td></tr>
</table>

</details>

<details><summary><strong>Controls and interactions</strong> · 10 screenshots</summary>

<table>
<tr><td align="center" width="33%"><a href="screenshots/browser-find.png"><img src="screenshots/browser-find.png" alt="Browser Find" width="240"></a><br><sub>Browser Find</sub></td><td align="center" width="33%"><a href="screenshots/calendar-day.png"><img src="screenshots/calendar-day.png" alt="Calendar Day" width="240"></a><br><sub>Calendar Day</sub></td><td align="center" width="33%"><a href="screenshots/control-exit-asked.png"><img src="screenshots/control-exit-asked.png" alt="Control Exit Asked" width="240"></a><br><sub>Control Exit Asked</sub></td></tr>
<tr><td align="center" width="33%"><a href="screenshots/control-places.png"><img src="screenshots/control-places.png" alt="Control Places" width="240"></a><br><sub>Control Places</sub></td><td align="center" width="33%"><a href="screenshots/hardware-keyboard.png"><img src="screenshots/hardware-keyboard.png" alt="Hardware Keyboard" width="240"></a><br><sub>Hardware Keyboard</sub></td><td align="center" width="33%"><a href="screenshots/reminder.png"><img src="screenshots/reminder.png" alt="Reminder" width="240"></a><br><sub>Reminder</sub></td></tr>
<tr><td align="center" width="33%"><a href="screenshots/restored.png"><img src="screenshots/restored.png" alt="Restored" width="240"></a><br><sub>Restored</sub></td><td align="center" width="33%"><a href="screenshots/voice-all-apps.png"><img src="screenshots/voice-all-apps.png" alt="Voice All Apps" width="240"></a><br><sub>Voice All Apps</sub></td><td align="center" width="33%"><a href="screenshots/voice-typing.png"><img src="screenshots/voice-typing.png" alt="Voice Typing" width="240"></a><br><sub>Voice Typing</sub></td></tr>
<tr><td align="center" width="33%"><a href="screenshots/window-locked.png"><img src="screenshots/window-locked.png" alt="Window Locked" width="240"></a><br><sub>Window Locked</sub></td><td></td><td></td></tr>
</table>

</details>
<!-- RELEASE-SCREENSHOTS:END -->
