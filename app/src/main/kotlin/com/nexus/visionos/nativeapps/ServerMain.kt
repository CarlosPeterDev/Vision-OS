package com.nexus.visionos.nativeapps

import android.annotation.SuppressLint
import android.content.AttributionSource
import android.content.Context
import android.os.Binder
import android.os.Bundle
import android.os.IBinder
import android.os.Looper
import android.os.Process
import android.util.Log
import androidx.annotation.Keep
import com.nexus.xr.NativeApps
import kotlin.system.exitProcess

private const val OWN_PACKAGE = "com.nexus.visionos"
private const val AUTHORITY = "$OWN_PACKAGE.helper"
private const val TAG = "NexusNative"

/**
 * The start of the helper process: `app_process` runs it as `shell` from Nexus's own APK. It offers
 * [NativeDisplayService] to Nexus alone and exits when Nexus's process ends.
 */
@Keep
object ServerMain {
    @JvmStatic
    @Keep
    fun main(args: Array<String>) {
        try {
            check(Process.myUid() == NativeApps.SHELL_UID) { "Refusing to run as uid ${Process.myUid()}" }
            val (token, userId) = args
            @Suppress("DEPRECATION")
            Looper.prepareMainLooper()
            val service = NativeDisplayService(ownContext())
            val lifeline = deliver(token, userId.toInt(), service)
            lifeline.linkToDeath({ service.destroy() }, 0)
            Log.i(TAG, "helper running")
            Looper.loop()
        } catch (e: Throwable) {
            Log.e(TAG, "helper failed", e)
        }
        exitProcess(1)
    }

    @SuppressLint("PrivateApi", "DiscouragedPrivateApi")
    private fun ownContext(): Context {
        val type = Class.forName("android.app.ActivityThread")
        val thread = type.getMethod("systemMain").invoke(null)
        val system = type.getMethod("getSystemContext").invoke(thread) as Context
        return system.createPackageContext(OWN_PACKAGE, Context.CONTEXT_IGNORE_SECURITY)
    }

    /** Calls Nexus's provider the way `adb shell content call` does, which plain intents cannot. */
    @SuppressLint("PrivateApi", "DiscouragedPrivateApi", "BlockedPrivateApi", "NewApi")
    private fun deliver(token: String, userId: Int, helper: Binder): IBinder {
        val manager = checkNotNull(Class.forName("android.app.ActivityManager").getMethod("getService").invoke(null))
        val integer = Int::class.javaPrimitiveType
        val keep = Binder()
        val holder = checkNotNull(
            manager.javaClass.getMethod("getContentProviderExternal", String::class.java, integer, IBinder::class.java, String::class.java)
                .invoke(manager, AUTHORITY, userId, keep, "nexus")
        ) { "Nexus is not reachable" }
        try {
            val provider = checkNotNull(holder.javaClass.getField("provider").get(holder)) { "Nexus is not running" }
            val call = Class.forName("android.content.IContentProvider").methods.first {
                it.name == "call" && it.parameterTypes.size == 5 && it.parameterTypes[0] == AttributionSource::class.java
            }
            val source = AttributionSource.Builder(Process.myUid()).setPackageName("com.android.shell").build()
            val extras = Bundle().apply { putBinder("helper", helper) }
            val reply = call.invoke(provider, source, AUTHORITY, "helper", token, extras) as Bundle?
            return checkNotNull(reply?.getBinder("lifeline")) { "Nexus did not accept the helper" }
        } finally {
            manager.javaClass.getMethod("removeContentProviderExternalAsUser", String::class.java, IBinder::class.java, integer)
                .invoke(manager, AUTHORITY, keep, userId)
        }
    }
}
