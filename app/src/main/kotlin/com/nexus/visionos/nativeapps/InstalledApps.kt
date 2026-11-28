package com.nexus.visionos.nativeapps

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import com.nexus.xr.NativeApps

/** An installed app that has a launcher screen. The list never leaves the phone. */
class InstalledApp(val packageName: String, val label: String, val icon: () -> Drawable)

fun installedApps(context: Context): List<InstalledApp> {
    val manager = context.packageManager
    val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return manager.queryIntentActivities(launcher, 0)
        .distinctBy { it.activityInfo.packageName }
        .filterNot { NativeApps.isProtected(it.activityInfo.packageName, context.packageName) }
        .map { info -> InstalledApp(info.activityInfo.packageName, info.loadLabel(manager).toString()) { info.loadIcon(manager) } }
        .sortedBy { it.label.lowercase() }
}

fun appLabel(context: Context, packageName: String): String = runCatching {
    val manager = context.packageManager
    manager.getApplicationLabel(manager.getApplicationInfo(packageName, 0)).toString()
}.getOrDefault(packageName)
