package com.nexus.visionos.nativeapps

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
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

/** App icons as small pictures, kept so a list does not load every one again while typing. */
object AppIcons {
    private val cache = LruCache<String, Bitmap>(256)

    /** A picture [size] pixels square, or null when the app has gone. Each call gives its own drawable. */
    fun of(context: Context, packageName: String, size: Int, load: (() -> Drawable)? = null): Drawable? {
        val key = "$packageName@$size"
        val bitmap = cache.get(key) ?: runCatching {
            val icon = load?.invoke() ?: context.packageManager.getApplicationIcon(packageName)
            Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).also {
                icon.setBounds(0, 0, size, size)
                icon.draw(Canvas(it))
            }
        }.getOrNull()?.also { cache.put(key, it) } ?: return null
        return BitmapDrawable(context.resources, bitmap).apply { setBounds(0, 0, size, size) }
    }
}

fun appLabel(context: Context, packageName: String): String = runCatching {
    val manager = context.packageManager
    manager.getApplicationLabel(manager.getApplicationInfo(packageName, 0)).toString()
}.getOrDefault(packageName)
