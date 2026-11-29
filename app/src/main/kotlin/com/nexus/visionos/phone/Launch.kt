package com.nexus.visionos.phone

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import com.nexus.visionos.R
import com.nexus.visionos.nativeapps.NativeAppsActivity
import com.nexus.visionos.nativeapps.NativeLink
import com.nexus.visionos.xr.XrActivity
import com.nexus.xr.AppKeys
import com.nexus.xr.AppType
import com.nexus.xr.NativeState

/** Starts spatial mode. [fresh] starts with Home only instead of the last session's windows. */
fun Activity.enterSpatial(headset: Boolean = false, open: AppType? = null, fresh: Boolean = false) {
    val intent = Intent(this, XrActivity::class.java)
        .putExtra(XrActivity.EXTRA_HEADSET, headset)
        .putExtra(XrActivity.EXTRA_FRESH, fresh)
    if (open != null) {
        PhonePrefs(this).used(AppKeys.builtIn(open))
        intent.putExtra(XrActivity.EXTRA_OPEN, open.name)
    }
    startActivity(intent)
}

fun Activity.confirmHeadset() {
    AlertDialog.Builder(this)
        .setTitle(R.string.start_headset)
        .setMessage(R.string.headset_warning)
        .setPositiveButton(R.string.headset_accept) { _, _ -> enterSpatial(headset = true) }
        .setNegativeButton(android.R.string.cancel, null)
        .show()
}

fun Activity.openNativeSetup() = startActivity(Intent(this, NativeAppsActivity::class.java))

/** Opens an installed app in a Nexus window, or says what has to happen first. */
fun Activity.openAndroidApp(packageName: String, label: String) {
    val state = NativeLink.state(this)
    if (state == NativeState.READY) {
        PhonePrefs(this).used(AppKeys.android(packageName))
        startActivity(Intent(this, XrActivity::class.java).putExtra(XrActivity.EXTRA_NATIVE, packageName))
        return
    }
    val dialog = AlertDialog.Builder(this)
        .setTitle(label)
        .setMessage(if (state == NativeState.OLD_ANDROID) R.string.native_state_old else R.string.apps_needs_setup)
        .setNeutralButton(R.string.apps_open_on_phone) { _, _ ->
            packageManager.getLaunchIntentForPackage(packageName)?.let { runCatching { startActivity(it) } }
        }
        .setNegativeButton(android.R.string.cancel, null)
    if (state != NativeState.OLD_ANDROID) dialog.setPositiveButton(R.string.native_open_setup) { _, _ -> openNativeSetup() }
    dialog.show()
}
