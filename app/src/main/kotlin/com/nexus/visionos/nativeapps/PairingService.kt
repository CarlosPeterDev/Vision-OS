package com.nexus.visionos.nativeapps

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.RemoteInput
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import com.nexus.visionos.R
import com.nexus.xr.NativeApps
import io.github.muntashirakon.adb.android.AdbMdns

private const val CHANNEL = "pairing"
private const val ONGOING = 7001
private const val RESULT = 7002
private const val KEY_CODE = "code"
private const val ACTION_CODE = "com.nexus.visionos.PAIRING_CODE"
private const val ACTION_STOP = "com.nexus.visionos.PAIRING_STOP"

/**
 * Android only shows a pairing code while its own pairing dialog is open, so the code is typed into a
 * notification without leaving that screen. Runs for at most the few minutes Android allows.
 */
class PairingService : Service() {
    private var search: AdbMdns? = null
    @Volatile private var port: Int? = null
    private val notifications by lazy { getSystemService(NotificationManager::class.java) }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        notifications.createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.pair_channel), NotificationManager.IMPORTANCE_HIGH)
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Every start has to show the notification at once, whatever the action.
        foreground(waiting(if (port == null) R.string.pair_waiting else R.string.pair_found))
        when (intent?.action) {
            ACTION_STOP -> finish()
            ACTION_CODE -> {
                val typed = RemoteInput.getResultsFromIntent(intent)?.getCharSequence(KEY_CODE)
                val code = NativeApps.pairingCode(typed ?: "")
                if (code == null) notifications.notify(ONGOING, waiting(R.string.pair_bad_code))
                else pair(code)
            }
            else -> look()
        }
        return START_NOT_STICKY
    }

    private fun look() {
        if (search != null) return
        search = AdbMdns(this, AdbMdns.SERVICE_TYPE_TLS_PAIRING) { _, value ->
            mainExecutor.execute {
                port = value.takeIf { it > 0 }
                Log.i("NexusNative", "pairing screen ${if (port == null) "closed" else "found"}")
                if (search != null) notifications.notify(ONGOING, waiting(if (port == null) R.string.pair_waiting else R.string.pair_found))
            }
        }.also { it.start() }
    }

    private fun pair(code: String) {
        notifications.notify(ONGOING, builder(R.string.pair_working).setOngoing(true).build())
        NativeLink.pair(this, code, port) { paired ->
            if (!paired) {
                notifications.notify(ONGOING, waiting(R.string.pair_failed))
                return@pair
            }
            NativeLink.connect(this) { helper ->
                notifications.notify(
                    RESULT,
                    builder(if (helper != null) R.string.pair_ready else R.string.pair_done).setAutoCancel(true)
                        .setContentIntent(openSetup()).build()
                )
                finish()
            }
        }
    }

    private fun openSetup() = PendingIntent.getActivity(
        this, 0, Intent(this, NativeAppsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_IMMUTABLE
    )

    private fun builder(text: Int) = Notification.Builder(this, CHANNEL)
        .setSmallIcon(R.drawable.ic_ui_keyboard)
        .setContentTitle(getString(R.string.pair_title))
        .setContentText(getString(text))
        .setStyle(Notification.BigTextStyle().bigText(getString(text)))

    /** The notification with a box for the code. */
    private fun waiting(text: Int): Notification {
        val reply = Intent(this, PairingService::class.java).setAction(ACTION_CODE)
        // Android adds the typed text to this explicit intent, so it has to be mutable.
        val mutable = if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
        val send = PendingIntent.getService(this, 1, reply, PendingIntent.FLAG_UPDATE_CURRENT or mutable)
        val stop = PendingIntent.getService(
            this, 2, Intent(this, PairingService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE
        )
        val box = RemoteInput.Builder(KEY_CODE).setLabel(getString(R.string.pair_code_hint)).build()
        return builder(text).setOngoing(true).setOnlyAlertOnce(true).setContentIntent(openSetup())
            .addAction(Notification.Action.Builder(null, getString(R.string.pair_enter_code), send).addRemoteInput(box).build())
            .addAction(Notification.Action.Builder(null, getString(android.R.string.cancel), stop).build())
            .build()
    }

    private fun foreground(notification: Notification) {
        if (Build.VERSION.SDK_INT >= 34) startForeground(ONGOING, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SHORT_SERVICE)
        else startForeground(ONGOING, notification)
    }

    private fun finish() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onTimeout(startId: Int) = finish()

    override fun onDestroy() {
        search?.stop()
        search = null
        super.onDestroy()
    }

    companion object {
        fun start(context: Context) {
            context.startForegroundService(Intent(context, PairingService::class.java))
        }
    }
}
