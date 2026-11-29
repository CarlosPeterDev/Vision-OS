# Android apps in windows: how it works

Optional, experimental, Android 12 or newer. See [setup](NATIVE_APPS_SETUP.md),
[security](SECURITY.md) and [third-party components](THIRD_PARTY.md).

1. `NativeAppsActivity` shows the next setup step. `PairingService` takes the pairing code from a
   notification, so Android's pairing screen can stay open.
2. `NativeLink` connects to this phone's Wireless debugging on `127.0.0.1`, starts
   `ServerMain` with `app_process` as `shell`, receives its binder through
   `ServerLinkProvider`, then closes the connection.
3. For each app window the renderer creates a `SurfaceTexture` and passes its `Surface` to
   `NativeDisplayService`, which creates a virtual display on it and runs `am start --display`.
4. Pointer positions on a window become pixels, and `InputManager.injectInputEvent` (hidden API)
   sends them to that window's display.
5. The round-arrow button swaps the window's width and height; the display is resized to match.
6. Closing a window releases its display. The helper exits when Nexus stops; if the helper stops,
   the app windows close.

Nexus sets no limit on app windows. It relies on hidden Android interfaces, which a new Android
version or a manufacturer can change.

## End-to-end emulator test
`ci/native-e2e` pairs through Android's own Wireless debugging screen, with no other app helping,
and drives Nexus with small test apps of our own (one app and renamed copies of it)
([passing run](https://github.com/CarlosPeterDev/Vision-OS/actions/runs/46252326995)). x86_64
`google_apis` emulators; the debug build gets an extra x86_64 library set for this test only.

| Check | Android 13 | Android 14 |
|---|---|---|
| Pairing through the notification; a wrong code is refused | Pass | Pass |
| Helper runs as `shell` and keeps running with Wireless debugging off | Pass | Pass |
| Reconnect without pairing again | Pass | Pass |
| App's pixels appear in the window and a screen touch reaches the app | Pass | Pass |
| Two apps at once on two displays | Pass | Pass |
| Four apps at once on four displays; no earlier app is closed; a touch reaches the fourth; all four removed on force-stop | Pass | Pass |
| A touch reaches only the app in front; asking for an open app brings it forward | Pass | Pass |
| Portrait to landscape and back (the app sees the new shape) | **Not checked** | Pass |
| The window's Back button reaches the app | **Not checked** | Pass |
| Displays removed and helper exits when Nexus is force-stopped | Pass | Pass |
| Helper killed: noticed, and Nexus keeps running | Pass | Pass |
| Turning the feature off stops the helper and asks to pair again | Pass | Pass |

The two Android 13 gaps are because the buttons under a window are below that emulator's screen.

How the test differs from a person: it picks the second app through a system property that only
`adb` can set and only debuggable builds read, not by pinching the list inside the headset view.
The head is held still the same way, because this emulator's rotation sensor jumps. The emulator
camera sometimes stalls and Nexus shows its safety screen; the test can tap through it. Hand
tracking does not load on x86_64.

## Platform probe
`ci/native-probe` runs the display and input calls directly as `shell`
([first run](https://github.com/CarlosPeterDev/Vision-OS/actions/runs/46142695089)). Android 13 and
14: trusted display, launch, pixels, tap, resize, Back and release all passed. Android 12 refuses a
trusted display (the shell lacks `ADD_TRUSTED_DISPLAY` there); the untrusted fallback passed the
other checks. **The full Nexus feature has not been run on Android 12.**

## Not tested
Any physical phone or manufacturer build; Android 12, or 15 and newer, end to end; third-party apps;
more than four apps at once on an emulator (placement of 40 has unit tests); heat, battery and speed
with several apps; secondary activities, dialogs and on-screen keyboards; typing, dragging and long
press into an app; resizing by the corner with an app open; hand pinch; headset view with an app
open; the APK installer.

## References
- [libadb-android](https://github.com/MuntashirAkon/libadb-android), version 3.1.1.
- [scrcpy `NewDisplayCapture`](https://github.com/Genymobile/scrcpy/blob/master/server/src/main/java/com/genymobile/scrcpy/video/NewDisplayCapture.java):
  read for display flag selection; no code copied.
- Not studied: Pocket XR, NextVR-Android, SimpleVirtualDisplay.
