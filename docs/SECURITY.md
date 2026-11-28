# Security notes: Android apps in windows

This describes the code; it is not an independent security audit.

## The privileged service
`NativeDisplayService` runs in a separate process that Shizuku starts as `shell`. Its whole interface
(`INativeDisplayService.aidl`) is: create, resize and release a display; open an installed app's
launcher screen on it; send a touch or key to it. There is no method that runs a command.

- Every call checks that the caller is Nexus's own Android user ID.
- It acts only on displays it created (at most two), within size limits.
- The screen to open is looked up from the package name by Android's package manager. The only
  program started is `am start`, with arguments passed separately (no shell).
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
Nexus does not use Shizuku to install anything.
