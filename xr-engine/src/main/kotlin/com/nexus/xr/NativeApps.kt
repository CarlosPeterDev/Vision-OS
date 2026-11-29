package com.nexus.xr

/** Where Native Apps setup stands. Each state has one next step. */
enum class NativeState { OLD_ANDROID, DEVELOPER_OPTIONS, PAIR, CONNECT, CONNECTING, READY }

/** What the phone reports. [serverUid] is the identity of the running helper, or -1 without one. */
data class LinkStatus(
    val sdk: Int, val developerOptions: Boolean, val paired: Boolean,
    val connecting: Boolean = false, val serverUid: Int = -1
)

object NativeApps {
    /** The platform checks behind this feature were only run from Android 12. */
    const val MIN_SDK = 31
    /**
     * There is no limit on open app windows. From this many on, the user is told once per window that
     * each one is a whole extra screen for the phone to draw.
     */
    const val MANY_WINDOWS = 4
    /** The identity Android debugging gives. Root is neither needed nor accepted. */
    const val SHELL_UID = 2000
    const val SERVER_CLASS = "com.nexus.visionos.nativeapps.ServerMain"

    fun state(s: LinkStatus): NativeState = when {
        s.sdk < MIN_SDK -> NativeState.OLD_ANDROID
        s.serverUid == SHELL_UID -> NativeState.READY
        s.connecting -> NativeState.CONNECTING
        !s.developerOptions -> NativeState.DEVELOPER_OPTIONS
        !s.paired -> NativeState.PAIR
        else -> NativeState.CONNECT
    }

    /** The six digits of a pairing code as typed, with any spaces or dashes; null when it is not one. */
    fun pairingCode(typed: CharSequence): String? =
        typed.filterNot { it.isWhitespace() || it == '-' }.toString().takeIf { c -> c.length == 6 && c.all { it in '0'..'9' } }

    /**
     * The only command Nexus ever sends over Android debugging: start its own helper from its own APK.
     * Nothing a person, a page or a model writes can reach it, and odd characters are refused outright.
     */
    fun serverCommand(apkPath: String, token: String, userId: Int): String {
        require(apkPath.startsWith("/") && apkPath.endsWith(".apk") && apkPath.all { it.isLetterOrDigit() || it in "/._-=~+" }) { "Unexpected APK path" }
        require(token.length == 32 && token.all { it in '0'..'9' || it in 'a'..'f' }) { "Bad token" }
        require(userId >= 0)
        // setsid keeps the helper alive after this debugging connection is closed again.
        return "CLASSPATH='$apkPath' setsid /system/bin/app_process /system/bin --nice-name=nexus_apps " +
            "$SERVER_CLASS $token $userId </dev/null >/dev/null 2>&1 & sleep 2; echo started"
    }

    private val PROTECTED = setOf(
        "android", "com.android.settings", "com.android.systemui", "moe.shizuku.privileged.api",
        "com.android.permissioncontroller", "com.google.android.permissioncontroller",
        "com.android.packageinstaller", "com.google.android.packageinstaller", "com.samsung.android.packageinstaller",
        "com.miui.packageinstaller", "com.miui.securitycenter", "com.android.keychain", "com.android.certinstaller",
        "com.android.vpndialogs", "com.android.credentialmanager"
    )

    /** System and security screens: never opened in a window and never sent input. */
    fun isProtected(packageName: String, ownPackage: String) = packageName == ownPackage || packageName in PROTECTED

    /**
     * Whether a spoken or AI-chosen "click" may press this spot. Anything that would send input to another
     * app, or open one, needs the person's own hand, finger, mouse or controller.
     */
    fun voiceMayPress(app: AppType, region: Region, typingIntoNative: Boolean): Boolean = when (app) {
        AppType.NATIVE -> region != Region.CONTENT && region != Region.BACK
        AppType.NATIVE_APPS -> region != Region.CONTENT
        AppType.KEYBOARD -> region != Region.CONTENT || !typingIntoNative
        else -> true
    }

    /** The window-local position as a pixel on the app's display. */
    fun pixel(u: Float, size: Int): Float = (u * size).coerceIn(0f, (size - 1).toFloat())

    /** A density that makes the window's short side about as wide as a phone screen, in dp. */
    fun density(width: Int, height: Int): Int = (minOf(width, height) * 160 / 360).coerceIn(120, 320)
}

enum class InstallOutcome { NEEDS_CONFIRMATION, INSTALLED, CANCELLED, BLOCKED, CONFLICT, INCOMPATIBLE, INVALID, NO_SPACE, FAILED }

/** Android's PackageInstaller status codes, in plain terms. */
fun installOutcome(status: Int): InstallOutcome = when (status) {
    -1 -> InstallOutcome.NEEDS_CONFIRMATION
    0 -> InstallOutcome.INSTALLED
    2 -> InstallOutcome.BLOCKED
    3 -> InstallOutcome.CANCELLED
    4 -> InstallOutcome.INVALID
    5 -> InstallOutcome.CONFLICT
    6 -> InstallOutcome.NO_SPACE
    7 -> InstallOutcome.INCOMPATIBLE
    else -> InstallOutcome.FAILED
}
