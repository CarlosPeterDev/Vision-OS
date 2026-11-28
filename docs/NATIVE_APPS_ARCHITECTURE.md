# Android apps in windows: how it works

Optional, experimental, Android 12 or newer. See [setup](NATIVE_APPS_SETUP.md) and
[security](SECURITY.md).

1. `NativeAppsActivity` checks Shizuku and permission, and lists apps that have a launcher screen.
2. The Nexus renderer creates a `SurfaceTexture` for the window and passes its `Surface` over
   binder to `NativeDisplayService` (a Shizuku `UserService`).
3. The service creates a virtual display on that surface and runs `am start --display`.
4. Pointer positions on the window become pixels, and `InputManager.injectInputEvent` (hidden API)
   sends them to that display.
5. Closing the window releases the display. If Shizuku stops, the window closes.

It relies on hidden Android interfaces, which a new Android version or a manufacturer can change.
One window at a time.

## End-to-end emulator test
`ci/native-e2e` installs the official Shizuku 13.6.0 release, starts it as `shell` (no root), grants
permission through Shizuku's own dialog and drives Nexus through its own screens
([passing run](https://github.com/CarlosPeterDev/Vision-OS/actions/runs/46173545728), [second passing run](https://github.com/CarlosPeterDev/Vision-OS/actions/runs/46173504432)). x86_64 `google_apis`
emulators; the debug build gets an extra x86_64 library set for this test only.

| Check | Android 13 | Android 14 |
|---|---|---|
| Setup screen reaches Ready | Pass | Pass |
| Display created, test app opened on it | Pass | Pass |
| App's pixels appear in the Nexus window | Pass | Pass |
| A screen touch on the window reaches the app | Pass | Pass |
| The window's Back button reaches the app | **Not checked**: the button is off this image's screen | Pass |
| Display removed when Nexus is force-stopped | Pass | Pass |
| Stopping Shizuku is noticed and Nexus keeps running | Pass | Pass |

The head is held still with a debug-build-only system property, because this emulator's rotation
sensor jumps. In earlier runs the emulator camera sometimes stalled and Nexus showed its safety
screen; the test can tap through it. Hand tracking does not load on x86_64.

## Platform probe
`ci/native-probe` runs the platform calls directly as `shell`, without Shizuku
([first run](https://github.com/CarlosPeterDev/Vision-OS/actions/runs/46142695089)). Android 13 and 14: trusted display, launch, pixels, tap, resize,
Back and release all passed. Android 12 refuses a trusted display (the shell lacks
`ADD_TRUSTED_DISPLAY` there); the untrusted fallback passed the other checks. **The full Nexus
feature has not been run on Android 12.**

## Not tested
Any physical phone or manufacturer build; Android 12 or 15 and newer end to end; third-party apps;
secondary activities, dialogs and on-screen keyboards; typing, dragging and long press into an app;
window resizing with an app open; hand pinch; headset view with an app open; the APK installer;
Wireless debugging pairing; heat, battery and speed.

## References
- [Shizuku-API](https://github.com/RikkaApps/Shizuku-API) (MIT), version 13.1.5.
- [scrcpy `NewDisplayCapture`](https://github.com/Genymobile/scrcpy/blob/master/server/src/main/java/com/genymobile/scrcpy/video/NewDisplayCapture.java):
  read for display flag selection; no code copied.
- Not studied: Pocket XR, NextVR-Android, SimpleVirtualDisplay.
