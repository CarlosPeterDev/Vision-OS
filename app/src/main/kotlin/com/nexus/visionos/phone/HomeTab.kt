package com.nexus.visionos.phone

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import android.widget.LinearLayout
import com.nexus.visionos.MainActivity
import com.nexus.visionos.R
import com.nexus.visionos.nativeapps.appLabel
import com.nexus.visionos.nativeapps.NativeLink
import com.nexus.visionos.xr.APP_INFO
import com.nexus.visionos.xr.XrSettings
import com.nexus.visionos.xr.appTitle
import com.nexus.xr.AppType
import com.nexus.xr.LayoutCodec
import com.nexus.xr.NativeState

/** Whether the phone has what spatial mode uses, in plain words. */
class Readiness(activity: android.app.Activity) {
    val camera = activity.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    val cameraAllowed = activity.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    val microphoneAllowed = activity.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    val motion = activity.getSystemService(SensorManager::class.java).getDefaultSensor(Sensor.TYPE_GYROSCOPE) != null
    val nativeSupported = Build.VERSION.SDK_INT >= 31
}

fun LinearLayout.status(ok: Boolean, text: Int) {
    body((if (ok) "✓  " else "!  ") + context.getString(text), if (ok) PhoneColors.GOOD else PhoneColors.WARN)
}

fun LinearLayout.deviceStatus(ready: Readiness) {
    status(ready.camera, if (ready.camera) R.string.ready_camera else R.string.ready_no_camera)
    if (ready.camera) status(ready.cameraAllowed, if (ready.cameraAllowed) R.string.ready_camera_allowed else R.string.ready_camera_ask)
    status(ready.motion, if (ready.motion) R.string.ready_motion else R.string.ready_no_motion)
    status(ready.microphoneAllowed, if (ready.microphoneAllowed) R.string.ready_mic else R.string.ready_mic_off)
}

fun MainActivity.homeTab(page: LinearLayout) = with(page) {
    heading(getString(R.string.app_name))
    val phone = PhonePrefs(this@homeTab)
    val setup = phone.onboarding()
    if (!setup.finished) card {
        section(getString(if (setup.started) R.string.home_resume_setup else R.string.home_start_setup))
        body(getString(R.string.home_setup_note))
        pill(getString(R.string.home_open_setup), primary = true) {
            startActivity(Intent(this@homeTab, OnboardingActivity::class.java))
        }
    }
    if (phone.newsSeen < WhatsNew.REVISION) card {
        section(getString(R.string.news_title))
        body(getString(WhatsNew.TEXT))
        pill(getString(R.string.news_got_it)) { phone.newsSeen = WhatsNew.REVISION; refresh() }
    }

    val xr = XrSettings(this@homeTab)
    val previous = if (xr.restoreLayout) {
        LayoutCodec.decodeSession(xr.layout, 0f, 0f).filter { it.window.app != AppType.HOME && it.window.app in APP_INFO }
    } else emptyList()
    card {
        if (previous.isNotEmpty()) {
            pill(getString(R.string.home_continue), primary = true) { enterSpatial() }
            body(previous.joinToString(getString(R.string.list_separator)) { held ->
                held.packageName?.let { appLabel(this@homeTab, it) } ?: appTitle(this@homeTab, held.window.app)
            }, size = 13f)
            // Throwing the session away is the second choice and says what it does.
            pill(getString(R.string.home_start_fresh)) { enterSpatial(fresh = true) }
            body(getString(R.string.home_fresh_note), size = 13f)
        } else pill(getString(R.string.home_enter_spatial), primary = true) { enterSpatial() }
        pill(getString(R.string.home_enter_headset)) { confirmHeadset() }
    }

    val ready = Readiness(this@homeTab)
    card {
        section(getString(R.string.home_device))
        deviceStatus(ready)
        pill(getString(R.string.passthrough)) {
            startActivity(Intent(this@homeTab, com.nexus.visionos.PassthroughActivity::class.java))
        }
    }

    card {
        section(getString(R.string.home_android_apps))
        val state = NativeLink.state(this@homeTab)
        status(
            state == NativeState.READY,
            when (state) {
                NativeState.OLD_ANDROID -> R.string.native_state_old
                NativeState.READY -> R.string.home_native_ready
                NativeState.CONNECT, NativeState.CONNECTING -> R.string.home_native_reconnect
                else -> R.string.home_native_setup
            }
        )
        body(getString(R.string.home_native_optional), size = 13f)
        pill(getString(R.string.native_open_setup)) { openNativeSetup() }
    }

    // One tip at a time, below everything needed to get started; turning tips off also stops them in spatial mode.
    if (xr.tips && setup.finished) {
        val tips = resources.getStringArray(R.array.home_tips)
        card {
            section(getString(R.string.home_tip_title))
            body(tips[Math.floorMod(phone.tip, tips.size)])
            pill(getString(R.string.home_tip_next)) { phone.tip = Math.floorMod(phone.tip + 1, tips.size); refresh() }
            pill(getString(R.string.home_tip_off)) { xr.tips = false; refresh() }
        }
    }

    card {
        section(getString(R.string.tab_learn))
        row(getString(R.string.home_learn_row), getString(R.string.home_learn_detail),
            getDrawable(R.drawable.ic_ui_tutorial), PhoneColors.ACCENT) { show(MainActivity.Tab.LEARN) }
    }
}
