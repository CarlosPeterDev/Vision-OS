package com.nexus.visionos.nativeapps

import android.annotation.SuppressLint
import android.content.Context
import android.os.Binder
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Process
import android.provider.Settings
import android.util.Log
import com.nexus.xr.LinkStatus
import com.nexus.xr.NativeApps
import com.nexus.xr.NativeState
import io.github.muntashirakon.adb.AdbAuthenticationFailedException
import io.github.muntashirakon.adb.AdbPairingRequiredException
import io.github.muntashirakon.adb.android.AdbMdns
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

enum class LinkProblem { NO_WIRELESS_DEBUGGING, NOT_PAIRED, PAIRING_FAILED, HELPER_FAILED }

/** Android debugging is only ever reached on this phone itself, never at an address found on the network. */
private const val LOCAL = "127.0.0.1"

/**
 * Nexus's own connection to this phone's Wireless debugging. It is used for two things only: pairing,
 * and starting the narrow [NativeDisplayService]. It is closed as soon as that helper has answered.
 * Public functions are for the main thread.
 */
object NativeLink {
    private const val TAG = "NexusNative"
    private val main = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()
    private var service: INativeDisplayService? = null
    private var serverUid = -1
    private val waiting = mutableListOf<(INativeDisplayService?) -> Unit>()

    /** Why the last attempt failed; cleared by the next one. */
    var problem: LinkProblem? = null
        private set

    /** Told when the helper goes away: stopped, crashed or turned off. */
    val lostListeners = mutableSetOf<() -> Unit>()

    /** Told whenever [status] may have changed, for the setup screen. */
    val changeListeners = mutableSetOf<() -> Unit>()

    private class Expected(val token: String) {
        val arrived = CountDownLatch(1)
        /** Dies with this process, which tells the helper to exit. */
        val lifeline = Binder()
    }

    @Volatile private var expected: Expected? = null

    private fun prefs(context: Context) = context.getSharedPreferences("native_link", Context.MODE_PRIVATE)

    fun paired(context: Context) = prefs(context).getBoolean("paired", false)

    private fun setPaired(context: Context, value: Boolean) = prefs(context).edit().putBoolean("paired", value).apply()

    private fun alive() = service?.takeIf { it.asBinder().pingBinder() }

    fun status(context: Context) = LinkStatus(
        sdk = Build.VERSION.SDK_INT,
        developerOptions = Settings.Global.getInt(context.contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1,
        paired = paired(context),
        connecting = waiting.isNotEmpty(),
        serverUid = if (alive() != null) serverUid else -1
    )

    fun state(context: Context) = NativeApps.state(status(context))

    private fun changed() = changeListeners.toList().forEach { it() }

    /** Looks for the port Android debugging announces on this phone; null when it is not on. */
    private fun discover(context: Context, type: String, timeoutMs: Long): Int? {
        val port = AtomicInteger(-1)
        val found = CountDownLatch(1)
        val search = AdbMdns(context, type) { _, value ->
            if (value > 0) {
                port.set(value)
                found.countDown()
            }
        }
        search.start()
        try {
            found.await(timeoutMs, TimeUnit.MILLISECONDS)
        } finally {
            search.stop()
        }
        return port.get().takeIf { it > 0 }
    }

    /** Pairs with the code Android is showing. [knownPort] is used when the pairing screen was already found. */
    fun pair(context: Context, code: String, knownPort: Int?, done: (Boolean) -> Unit) {
        val app = context.applicationContext
        problem = null
        worker.execute {
            val paired = runCatching {
                val port = knownPort ?: discover(app, AdbMdns.SERVICE_TYPE_TLS_PAIRING, 8_000) ?: error("No pairing screen found")
                AdbIdentity.load(app).pair(LOCAL, port, code)
            }.onFailure { Log.w(TAG, "pairing failed: ${it.javaClass.simpleName}: ${it.message}") }.getOrDefault(false)
            main.post {
                if (paired) setPaired(app, true) else problem = LinkProblem.PAIRING_FAILED
                Log.i(TAG, "paired: $paired")
                done(paired)
                changed()
            }
        }
    }

    /** Hands over the helper, starting it first if needed; null when it cannot be had. */
    fun connect(context: Context, done: (INativeDisplayService?) -> Unit) {
        alive()?.let { return done(it) }
        if (Build.VERSION.SDK_INT < NativeApps.MIN_SDK || !paired(context)) return done(null)
        waiting += done
        if (waiting.size > 1) return
        problem = null
        changed()
        val app = context.applicationContext
        worker.execute {
            val failure = startHelper(app)
            main.post {
                if (failure != null) {
                    problem = failure
                    if (failure == LinkProblem.NOT_PAIRED) setPaired(app, false)
                    Log.w(TAG, "connect failed: $failure")
                }
                // serverArrived() posted before this, so the service is already set on success.
                val ready = waiting.toList()
                waiting.clear()
                val helper = alive()
                ready.forEach { it(helper) }
                changed()
            }
        }
    }

    private fun startHelper(context: Context): LinkProblem? {
        val announced = runCatching { discover(context, AdbMdns.SERVICE_TYPE_TLS_CONNECT, 10_000) }.getOrNull()
        // Android does not always answer a second search. Its port stays the same until Wireless
        // debugging is restarted, so the one that worked last time is tried then.
        val port = announced ?: prefs(context).getInt("port", -1).takeIf { it > 0 }
            ?: return LinkProblem.NO_WIRELESS_DEBUGGING
        Log.i(TAG, if (announced != null) "Wireless debugging found" else "not announced; trying the last port")
        var identity: AdbIdentity? = null
        try {
            val adb = AdbIdentity.load(context).also { identity = it }
            if (!adb.connect(LOCAL, port)) return LinkProblem.HELPER_FAILED
            prefs(context).edit().putInt("port", port).apply()
            val token = ByteArray(16).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
            val expecting = Expected(token)
            expected = expecting
            val command = NativeApps.serverCommand(context.applicationInfo.sourceDir, token, Process.myUid() / 100_000)
            adb.openStream("shell:$command").use { stream ->
                // Waits until the shell has launched the helper before the connection may close.
                val reply = StringBuilder()
                val buffer = ByteArray(256)
                val input = stream.openInputStream()
                runCatching {
                    while (!reply.contains("started")) {
                        val count = input.read(buffer, 0, buffer.size)
                        if (count < 0) break
                        reply.append(String(buffer, 0, count))
                    }
                }
            }
            return if (expecting.arrived.await(20, TimeUnit.SECONDS)) null else LinkProblem.HELPER_FAILED
        } catch (e: AdbPairingRequiredException) {
            return LinkProblem.NOT_PAIRED
        } catch (e: AdbAuthenticationFailedException) {
            return LinkProblem.NOT_PAIRED
        } catch (e: Exception) {
            Log.w(TAG, "could not start the helper", e)
            // Nothing answering on an old port simply means Wireless debugging is off.
            return if (announced == null) LinkProblem.NO_WIRELESS_DEBUGGING else LinkProblem.HELPER_FAILED
        } finally {
            expected = null
            // Nothing else is ever sent over Android debugging, so it does not stay open.
            runCatching { identity?.disconnect() }
        }
    }

    /**
     * Called on a binder thread by [ServerLinkProvider] once the helper runs. Accepts it only from the
     * shell identity and only with the one-time token just sent. Returns the lifeline, or null.
     */
    internal fun serverArrived(token: String, helper: IBinder, callerUid: Int): IBinder? {
        val expecting = expected ?: return null
        if (callerUid != NativeApps.SHELL_UID) return null
        if (!MessageDigest.isEqual(token.toByteArray(), expecting.token.toByteArray())) return null
        expected = null
        val connected = INativeDisplayService.Stub.asInterface(helper)
        main.post {
            service = connected
            serverUid = callerUid
            runCatching { helper.linkToDeath({ main.post { lost(connected) } }, 0) }.onFailure { lost(connected) }
            Log.i(TAG, "service connected")
        }
        expecting.arrived.countDown()
        return expecting.lifeline
    }

    private fun lost(which: INativeDisplayService) {
        if (service !== which) return
        Log.w(TAG, "service disconnected")
        service = null
        serverUid = -1
        lostListeners.toList().forEach { it() }
        changed()
    }

    /** Stops the helper and deletes the pairing key. Android's own list of paired devices is not changed. */
    @SuppressLint("ApplySharedPref")
    fun forget(context: Context) {
        val helper = alive()
        val app = context.applicationContext
        worker.execute {
            // The helper exits inside this call, so the call itself reports a failure.
            runCatching { helper?.destroy() }
            AdbIdentity.delete(app)
        }
        prefs(app).edit().clear().commit()
        problem = null
        changed()
    }
}
