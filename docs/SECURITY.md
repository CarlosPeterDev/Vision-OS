# Security notes: Android apps in windows

This describes the code; it is not an independent security audit.

## The connection
Nexus pairs with the phone's own Wireless debugging using the code Android shows, typed by the user
into Nexus's notification or setup screen.

- Nexus only ever connects to `127.0.0.1`. Android's local announcement is used for the port number
  only; if it is not repeated, the port that worked last time is tried.
- The pairing key is made on the phone. It is stored outside backups, encrypted with a key held by
  Android Keystore. **Turn off and delete the pairing** removes it. Android keeps its own list of
  paired devices, which the user clears in Wireless debugging.
- The connection is used for one fixed command that starts Nexus's helper from Nexus's own APK, then
  it is closed. The command's only variable parts are that path, a one-time random token and the
  Android user number, all checked (`NativeApps.serverCommand`, unit tested). Nothing typed by a
  user, spoken, or taken from a web page or another app goes into it.
- The helper hands itself back through `ServerLinkProvider`. Only callers holding
  `INTERACT_ACROSS_USERS_FULL` (which ordinary apps cannot get) reach it, and Nexus accepts only the
  `shell` user with the right one-time token.
- The helper exits when the Nexus process ends.
- A key paired with Wireless debugging can do what `adb shell` can. Someone who took over the Nexus
  app itself could misuse it, so delete the pairing if you stop using the feature. The pairing
  libraries ([list](THIRD_PARTY.md)) have not had a security audit.

## The helper
`NativeDisplayService` runs in a separate process as `shell`; it refuses to start as root or any
other user. Its whole interface (`INativeDisplayService.aidl`) is: create, resize and release a
display; open an installed app's launcher screen on it; send a touch or key to it. There is no method
that runs a command typed by anyone.

- Every call checks that the caller is Nexus's own Android user ID.
- It acts only on displays it created, within size limits. Their number is not limited; only Nexus
  can ask for one.
- The screen to open is looked up from the package name by Android's package manager. The only
  program it starts is `am start`, with arguments passed separately (no shell).
- Settings, system UI, permission, installer, credential, VPN and certificate screens, Shizuku and
  Nexus itself cannot be opened. Input is refused when one of these is in front, and also when the
  front app cannot be determined. The list is fixed, so a manufacturer's own security screen with
  another package name is not recognised; Android's own protections still apply.
- Home, Power and the app switcher key are never sent.
- Typed text and screen contents are not logged.

## Who can drive it
Only direct input: hands, screen touch, mouse, controller, keyboard. Spoken and AI commands cannot
type, go Back, or click inside another app's window; a spoken "click" is also refused on the
Android apps list and on the Nexus keyboard while another app is being typed into
(`NativeApps.voiceMayPress`, unit tested). Web pages in the browser have no route to the service.

## Installing APKs
Android's `PackageInstaller` with user confirmation required, started only from the setup screen.
The helper is never used to install anything.
