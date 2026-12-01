#!/usr/bin/env bash
# Emulator smoke test. The arm64 libraries that ship to phones run through the emulator's
# ARM translation. It proves the pipeline runs; it says nothing about tracking accuracy,
# performance or behaviour on real hardware.
set -uo pipefail
PKG=com.nexus.visionos
mkdir -p smoke
adb install -r --abi arm64-v8a dist/*.apk || exit 1
adb root; sleep 3; adb wait-for-device
adb shell pm grant $PKG android.permission.CAMERA
adb shell settings put secure immersive_mode_confirmations confirmed
# A slow emulator makes the system launcher show "not responding" dialogs over the app.
adb shell settings put global hide_error_dialogs 1
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS
# The head is held still (fixedHead): this emulator's rotation sensor jumps by over a radian
# while idle. Real sensor tracking is therefore not covered here.
# Pose the virtual phone upright in landscape.
adb emu sensor set acceleration 9.81:0:0
fail=0
wait_for() { # message, seconds
  for _ in $(seq 1 "$2"); do adb logcat -d -s NexusXR | grep -q "$1" && { echo "PASS: $1"; return 0; }; sleep 1; done
  echo "FAIL: $1"; fail=1; return 1
}
adb logcat -c
adb shell am start -W -n $PKG/.xr.XrActivity --ez fixedHead true
wait_for "First XR frame rendered" 60
wait_for "Spatial surface nexus-1 ready" 30
wait_for "Windows placed" 30
wait_for "Hand landmarker ready" 30
wait_for "First camera frame" 60
wait_for "First hand tracking result" 90
sleep 8
adb exec-out screencap -p > smoke/spatial-home.png
# Touch goes through the same ray, window and virtual display path as a pinch.
# The middle of the upper icon row in Home is the Calculator.
# The physical panel in landscape. The app's own virtual displays must not be picked up.
read -r A B < <(adb shell wm size | grep -m1 'Physical size' | grep -o '[0-9]*x[0-9]*' | sed 's/x/ /')
W=$((A > B ? A : B)); H=$((A > B ? B : A))
echo "Pressing on a ${W}x${H} panel"
press() { adb shell input swipe $((W / 2)) $((H / 2)) $((W / 2)) $((H / 2)) "$1"; }
# A 4 second hold is a long press and must not click.
press 4000
wait_for "long press on" 20
sleep 3
if adb logcat -d -s NexusXR | grep -q "open CALCULATOR"; then echo "FAIL: a long hold clicked"; fail=1; else echo "PASS: long hold did not click"; fi
# 1.2 seconds is past Android's own long-press time but under 2 seconds, so it is a tap.
press 1200
wait_for "open CALCULATOR" 20
sleep 8
adb exec-out screencap -p > smoke/spatial-after-tap.png
# A photo and a short recording must both be written to the media store.
adb shell am force-stop $PKG
adb logcat -c
adb shell am start -W -n $PKG/.xr.XrActivity --ez fixedHead true --es open CAMERA --ez captureTest true
wait_for "Photo saved" 60
wait_for "Recording saved" 60
adb exec-out screencap -p > smoke/app-camera.png
adb logcat -d > smoke/logcat-capture.txt
# Sentences go through the same path as the microphone (recognition itself is not covered here):
# typing into a field, then reshaping the window, which must keep what was typed.
adb shell am force-stop $PKG
adb logcat -c
adb shell "am start -W -n $PKG/.xr.XrActivity --ez fixedHead true --es say 'open notes|type hello from voice control|wider|wider|shorter'"
wait_for "Command Type done" 60
wait_for "Command Do done" 60
sleep 25
adb exec-out screencap -p > smoke/voice-typing.png
if [ "$(adb logcat -d -s NexusXR | grep -c 'Command Do done')" -ge 3 ]; then echo "PASS: window reshaped three times"; else echo "FAIL: reshape commands"; fail=1; fi
if adb logcat -d -s NexusXR | grep -q "Resizing nexus-.* failed"; then echo "FAIL: reshaping failed"; fail=1; fi
adb logcat -d > smoke/logcat-voice.txt
# Screens of other windows, for review.
for apps in CENTER SETTINGS BROWSER PHOTOS FILES FIT SPACES MEDIA KEYBOARD TASKS CALENDAR PAINT CONVERTER GAMES WEATHER VOICE PRACTICE CHECKUP; do
  adb shell am force-stop $PKG
  adb shell am start -W -n $PKG/.xr.XrActivity --ez fixedHead true --ez fresh true --es open $apps
  sleep 22
  adb exec-out screencap -p > smoke/app-$(echo $apps | tr 'A-Z' 'a-z').png
done
adb shell am force-stop $PKG
adb shell am start -W -n $PKG/.xr.XrActivity --ez fixedHead true --ez headset true
sleep 25
adb exec-out screencap -p > smoke/headset.png
# Moved, resized pictures with a message and the microphone badge, which both eyes must see.
adb shell am force-stop $PKG
adb logcat -c
adb shell "am start -W -n $PKG/.xr.XrActivity --ez fixedHead true --ez headset true --es say 'smaller screens|smaller screens|wider gap|wider gap|what time is it'"
for _ in $(seq 1 90); do [ "$(adb logcat -d -s NexusXR | grep -c 'Command Do done')" -ge 5 ] && break; sleep 1; done
sleep 1
adb exec-out screencap -p > smoke/headset-fitted.png
if [ "$(adb logcat -d -s NexusXR | grep -c 'Command Do done')" -ge 5 ]; then echo "PASS: headset screens moved by voice"; else echo "FAIL: headset fit commands"; fail=1; fi
adb logcat -d > smoke/logcat-headset.txt
# What voice hears is written at the bottom left of each eye.
adb shell am force-stop $PKG
adb logcat -c
adb shell "am start -W -n $PKG/.xr.XrActivity --ez fixedHead true --ez fresh true --ez headset true --es say 'open notes'"
if wait_for "Caption shown at BOTTOM_LEFT" 90; then sleep 1; adb exec-out screencap -p > smoke/headset-captions.png; fi
adb logcat -d >> smoke/logcat-headset.txt
# A locked window refuses to change, and the browser can look inside a page.
adb shell am force-stop $PKG
adb logcat -c
adb shell "am start -W -n $PKG/.xr.XrActivity --ez fixedHead true --ez fresh true --es say 'open notes|lock window|bigger'"
if wait_for "Command Do not possible" 100; then sleep 3; adb exec-out screencap -p > smoke/window-locked.png; fi
adb logcat -d >> smoke/logcat-headset.txt
adb shell am force-stop $PKG
adb logcat -c
adb shell "am start -W -n $PKG/.xr.XrActivity --ez fixedHead true --ez fresh true --es say 'open browser|find in page search'"
if wait_for "Command Find done" 100; then sleep 8; adb exec-out screencap -p > smoke/browser-find.png; fi
adb logcat -d >> smoke/logcat-headset.txt
# Finger fitting through real screen touches: the button in the Screen fit window, a drag on each
# half, then a double tap. Button position is for the window centred on a 2400x1080 panel.
adb shell am force-stop $PKG
adb shell pm clear $PKG > /dev/null
adb shell pm grant $PKG android.permission.CAMERA
adb logcat -c
adb shell am start -W -n $PKG/.xr.XrActivity --ez fixedHead true --es open FIT
wait_for "Windows placed" 60
sleep 20
adb shell input swipe $((W * 59 / 100)) $((H * 317 / 1000)) $((W * 59 / 100)) $((H * 317 / 1000)) 600
if wait_for "Finger fit on" 20; then
  sleep 3
  adb shell input swipe $((W / 4)) $((H / 2)) $((W * 29 / 100)) $((H * 58 / 100)) 600
  adb shell input swipe $((W * 3 / 4)) $((H / 2)) $((W * 71 / 100)) $((H * 45 / 100)) 600
  sleep 5
  adb exec-out screencap -p > smoke/headset-finger-fit.png
  adb shell "input tap $((W / 4)) $((H / 2)) & sleep 0.25; input tap $((W / 4)) $((H / 2)); wait"
  wait_for "Finger fit saved" 20
fi
# A saved shortcut, a workspace, a spoken reminder that comes due, and two of the new places.
adb shell am force-stop $PKG
adb shell pm clear $PKG > /dev/null
adb shell pm grant $PKG android.permission.CAMERA
adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS 2>/dev/null
adb logcat -c
adb shell "am start -W -n $PKG/.xr.XrActivity --ez fixedHead true --es say 'morning routine|study mode|remind me in 1 minutes to stretch|next scene|next scene|next scene|next scene|next scene'"
if wait_for "Shortcut\|Command Do done" 60; then :; fi
if wait_for "Command Remind done" 90; then
  # A very slow emulator can trip the camera safety stop while a web page loads. Reminders wait
  # behind that warning, so tap it away once, as the user would.
  for _ in $(seq 1 100); do
    adb logcat -d -s NexusXR | grep -q "Reminder shown" && break
    if adb logcat -d -s NexusXR | grep -q "Immersive view halted"; then
      sleep 3; press 300; break
    fi
    sleep 1
  done
  if wait_for "Reminder shown" 120; then
    sleep 1
    adb exec-out screencap -p > smoke/reminder.png
  fi
fi
adb logcat -d > smoke/logcat-batch2.txt
# One place further on; the choice was saved.
adb shell am force-stop $PKG
adb logcat -c
adb shell "am start -W -n $PKG/.xr.XrActivity --ez fixedHead true --es say 'next scene'"
if wait_for "Command Do done" 60; then sleep 6; fi
adb exec-out screencap -p > smoke/new-place.png
adb logcat -d >> smoke/logcat-batch2.txt
# Walk mode needs ARCore, which this emulator lacks. Asking for it must leave the camera view working.
adb shell am force-stop $PKG
adb logcat -c
adb shell "am start -W -n $PKG/.xr.XrActivity --ez fixedHead true --es say 'walk mode on'"
if wait_for "Command Do done" 90; then
  sleep 15
  adb exec-out screencap -p > smoke/walk-mode.png
  if adb shell pidof $PKG > /dev/null; then echo "PASS: walk mode request did not crash"; else echo "FAIL: walk mode crashed"; fail=1; fi
fi
adb logcat -d >> smoke/logcat-batch2.txt
adb shell pm clear $PKG > /dev/null
adb shell pm grant $PKG android.permission.CAMERA
adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS 2>/dev/null
# Home's searchable list and one of its shelves, pressed by name.
adb shell am force-stop $PKG
adb logcat -c
adb shell "am start -W -n $PKG/.xr.XrActivity --ez fixedHead true --ez fresh true --es say 'click all apps|click web'"
if wait_for "Library shelf ALL lists" 90 && wait_for "Library shelf WEB lists" 60; then
  sleep 8
  adb exec-out screencap -p > smoke/home-library.png
fi
adb shell am force-stop $PKG
adb logcat -c
adb shell "am start -W -n $PKG/.xr.XrActivity --ez fixedHead true --ez fresh true --es say 'click all apps'"
if wait_for "Library shelf ALL lists" 90; then sleep 8; adb exec-out screencap -p > smoke/home-library-all.png; fi
adb logcat -d >> smoke/logcat-batch2.txt
# The same list scrolled: rows must stay between the search row and the buttons under the list.
adb shell am force-stop $PKG
adb logcat -c
adb shell "am start -W -n $PKG/.xr.XrActivity --ez fixedHead true --ez fresh true --es say 'click all apps|scroll down'"
if wait_for "Command Do done" 100; then sleep 5; adb exec-out screencap -p > smoke/home-library-scrolled.png; fi
adb logcat -d >> smoke/logcat-batch2.txt
# The taskbar: Home is closed and a window minimized; both stay reachable from the bar.
adb shell am force-stop $PKG
adb logcat -c
adb shell "am start -W -n $PKG/.xr.XrActivity --ez fixedHead true --ez fresh true --es say 'open notes|open calculator|minimize|close home'"
if wait_for "Spatial surface nexus-.* ready" 60; then
  sleep 45
  adb exec-out screencap -p > smoke/taskbar.png
fi
adb logcat -d >> smoke/logcat-batch2.txt
# New spoken actions: minimize everything, then ask for the list of all apps.
adb shell am force-stop $PKG
adb logcat -c
adb shell "am start -W -n $PKG/.xr.XrActivity --ez fixedHead true --ez fresh true --es say 'open notes|show desktop|all apps'"
if wait_for "Library shelf ALL lists" 100; then sleep 6; adb exec-out screencap -p > smoke/voice-all-apps.png; fi
adb logcat -d >> smoke/logcat-batch2.txt
# A camera that stops is tried again, and the view returns once new pictures arrive.
adb shell am force-stop $PKG
adb shell setprop debug.nexus.drop_camera 0
adb logcat -c
adb shell am start -W -n $PKG/.xr.XrActivity --ez fixedHead true --ez fresh true
if wait_for "Windows placed" 60 && wait_for "First camera frame" 60; then
  sleep 12
  adb shell setprop debug.nexus.drop_camera 1
  wait_for "Camera lost, trying again" 40
  sleep 1
  adb exec-out screencap -p > smoke/camera-retrying.png
  if wait_for "Camera is back" 60; then sleep 5; adb exec-out screencap -p > smoke/camera-back.png; fi
fi
adb shell setprop debug.nexus.drop_camera 0
# The phone's volume buttons change the media volume from inside spatial mode.
adb shell input keyevent KEYCODE_VOLUME_DOWN
wait_for "Media volume" 30
adb logcat -d >> smoke/logcat-batch2.txt
adb logcat -d >> smoke/logcat-batch2.txt
# Control Center's places, and one press on Exit, which must not end the session.
in_front() { adb shell dumpsys activity activities | grep -E "mResumedActivity|topResumedActivity" | grep -q "XrActivity"; }
adb shell am force-stop $PKG
adb logcat -c
adb shell "am start -W -n $PKG/.xr.XrActivity --ez fixedHead true --ez fresh true --es say 'open control center|click places'"
if wait_for "Control Center lists places" 90; then
  sleep 8
  adb exec-out screencap -p > smoke/control-places.png
fi
adb logcat -d >> smoke/logcat-batch2.txt
adb shell am force-stop $PKG
adb logcat -c
adb shell "am start -W -n $PKG/.xr.XrActivity --ez fixedHead true --ez fresh true --es say 'open control center|click exit'"
if wait_for "Command ClickLabel done" 90; then
  sleep 12
  adb exec-out screencap -p > smoke/control-exit-asked.png
  if in_front; then echo "PASS: one press on Exit kept the session"; else echo "FAIL: one press on Exit ended the session"; fail=1; fi
fi
adb logcat -d >> smoke/logcat-batch2.txt
# The tutorial opens by itself only the first time, and open windows come back after the app is
# stopped by force, which gives it no chance to save on the way out.
adb shell pm clear $PKG > /dev/null
adb shell pm grant $PKG android.permission.CAMERA
adb logcat -c
adb shell am start -W -n $PKG/.xr.XrActivity --ez fixedHead true
wait_for "Tutorial shown for the first time" 90
sleep 5
adb shell am force-stop $PKG
adb logcat -c
adb shell "am start -W -n $PKG/.xr.XrActivity --ez fixedHead true --es say 'open notes'"
if wait_for "Command Open done" 90; then
  if adb logcat -d -s NexusXR | grep -q "Tutorial shown"; then echo "FAIL: the tutorial opened a second time"; fail=1; else echo "PASS: the tutorial did not open again"; fi
fi
sleep 12
adb logcat -d >> smoke/logcat-batch2.txt
adb shell am force-stop $PKG
adb logcat -c
adb shell am start -W -n $PKG/.xr.XrActivity --ez fixedHead true
wait_for "Session restored: 2 windows, 0 waiting" 90
sleep 12
adb exec-out screencap -p > smoke/restored.png
adb logcat -d >> smoke/logcat-batch2.txt
# Keys from a keyboard must reach the focused field, through the same path a Bluetooth keyboard uses.
adb shell am force-stop $PKG
adb logcat -c
adb shell am start -W -n $PKG/.xr.XrActivity --ez fixedHead true --es open NOTES
if wait_for "Windows placed" 60; then
  sleep 20
  adb shell input text bluetooth
  adb shell input keyevent KEYCODE_SPACE KEYCODE_K KEYCODE_E KEYCODE_Y KEYCODE_S KEYCODE_X KEYCODE_DEL
  wait_for "Keys from a keyboard" 20
  sleep 8
  adb exec-out screencap -p > smoke/hardware-keyboard.png
fi
adb logcat -d >> smoke/logcat-batch2.txt
# Touch a day in the calendar: its event list must open without a crash.
adb shell am force-stop $PKG
adb logcat -c
adb shell am start -W -n $PKG/.xr.XrActivity --ez fixedHead true --es open CALENDAR
if wait_for "Windows placed" 60; then
  sleep 20
  adb shell input swipe $((W * 575 / 1000)) $((H * 575 / 1000)) $((W * 575 / 1000)) $((H * 575 / 1000)) 600
  sleep 8
  adb exec-out screencap -p > smoke/calendar-day.png
fi
if adb logcat -d | grep -q "FATAL EXCEPTION" || ! adb shell pidof $PKG > /dev/null; then echo "FAIL: calendar day view crashed"; fail=1; else echo "PASS: calendar day view"; fi
adb logcat -d >> smoke/logcat-batch2.txt
# The recording badge must reach both eyes too.
adb shell am force-stop $PKG
adb logcat -c
adb shell am start -W -n $PKG/.xr.XrActivity --ez fixedHead true --ez headset true --ez captureTest true
wait_for "Recording started" 60
sleep 1
adb exec-out screencap -p > smoke/headset-recording.png
adb logcat -d >> smoke/logcat-headset.txt
adb shell am force-stop $PKG
adb shell am start -W -n $PKG/.MainActivity; sleep 8
adb exec-out screencap -p > smoke/start-screen.png
adb logcat -d > smoke/logcat-last.txt
# Screens to look at in the job log, where the artifact cannot be fetched.
for shot in headset-captions headset-fitted window-locked browser-find app-browser app-settings spatial-home home-library home-library-all home-library-scrolled taskbar voice-all-apps camera-retrying camera-back app-center control-places control-exit-asked restored; do
  [ -f smoke/$shot.png ] && echo "IMG smoke/$shot.png $(base64 -w0 smoke/$shot.png)"
done
cat smoke/logcat-capture.txt smoke/logcat-voice.txt smoke/logcat-headset.txt smoke/logcat-batch2.txt smoke/logcat-last.txt > smoke/logcat.txt
grep -E "NexusXR|FATAL EXCEPTION" smoke/logcat.txt > smoke/summary.txt
grep -q "FATAL EXCEPTION" smoke/logcat.txt && { echo "FAIL: crash detected"; fail=1; }
if grep -q "Immersive view halted" smoke/logcat.txt; then echo "NOTE: the camera safety stop appeared during this run"; fi
exit $fail
