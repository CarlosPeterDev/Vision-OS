# Compatibility

No physical phone has been tested by the assistant that wrote this.

| Part | Needs | Checked on |
|---|---|---|
| Nexus | Android 10+, arm64 | Android 14 emulator in CI |
| Walk mode | ARCore phone and Google Play Services for AR | Not tested with ARCore |
| Android apps in windows | Android 12+, Wi-Fi, Wireless debugging paired once; no root | Android 13 and 14 emulators, own test app only |

Android 12 refuses the better kind of virtual display, so more apps may fail there, and the whole
feature has not been run on it. Android 15 and newer are untested. See
[the test details](NATIVE_APPS_ARCHITECTURE.md).
