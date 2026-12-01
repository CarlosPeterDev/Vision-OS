package com.nexus.visionos.nativeapps

import android.app.AlertDialog
import android.app.PendingIntent
import android.Manifest
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.view.View
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.nexus.visionos.R
import com.nexus.visionos.phone.PhoneColors
import com.nexus.visionos.phone.appDetails
import com.nexus.visionos.phone.row
import com.nexus.visionos.xr.Imports
import com.nexus.visionos.phone.body
import com.nexus.visionos.phone.card
import com.nexus.visionos.phone.darkBars
import com.nexus.visionos.phone.group
import com.nexus.visionos.phone.heading
import com.nexus.visionos.phone.page
import com.nexus.visionos.phone.pill
import com.nexus.visionos.phone.px
import com.nexus.visionos.phone.searchBox
import com.nexus.visionos.phone.section
import com.nexus.visionos.xr.leadingIcon
import com.nexus.visionos.xr.XrActivity
import com.nexus.xr.InstallOutcome
import com.nexus.xr.NativeState
import com.nexus.xr.installOutcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

private const val ACTION_INSTALL = "com.nexus.visionos.INSTALL_STATUS"
private const val ADB_GUIDE = "https://developer.android.com/tools/adb#connect-to-a-device-over-wi-fi"
private const val DEVELOPER_GUIDE = "https://developer.android.com/studio/debug/dev-options"
private const val MAX_APK_BYTES = 1_500_000_000L

/** Asks this screen to describe an APK file and offer to install it. */
const val ACTION_REVIEW_APK = "com.nexus.visionos.REVIEW_APK"
const val EXTRA_APK_IMPORT = "apk_import"

/** Native Apps setup, the app list and APK installation, on the ordinary phone screen. */
class NativeAppsActivity : ComponentActivity() {
    private lateinit var checklist: LinearLayout
    private lateinit var next: TextView
    private lateinit var actions: LinearLayout
    private lateinit var appList: LinearLayout
    private lateinit var installNote: TextView
    private lateinit var setupNote: TextView
    private lateinit var appsCard: LinearLayout
    private var shown: NativeState? = null
    private var query = ""
    private var apps: List<InstalledApp> = emptyList()

    private val changed: () -> Unit = { refresh() }
    /** Connecting by itself is tried once each time the screen is opened. */
    private var triedConnect = false

    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startPairing() else setupNote.setText(R.string.pair_no_notification)
    }

    private val picker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let(::review) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = getString(R.string.app_native_apps)
        darkBars()
        setContentView(page {
            heading(getString(R.string.app_native_apps))
            body(getString(R.string.native_intro))
            card {
                section(getString(R.string.native_section_setup))
                checklist = group()
                next = body("", PhoneColors.TEXT).apply { setPadding(0, px(10), 0, px(2)) }
                setupNote = note()
                actions = group()
            }
            appsCard = card {
                section(getString(R.string.native_section_apps))
                searchBox(getString(R.string.native_search), query) { query = it; fillApps() }
                appList = group()
            }
            appsCard.visibility = View.GONE
            card {
                section(getString(R.string.native_section_install))
                pill(getString(R.string.native_install_apk)) {
                    picker.launch(arrayOf("application/vnd.android.package-archive", "application/octet-stream"))
                }
                installNote = note()
            }
            card {
                section(getString(R.string.native_help_title))
                body(getString(R.string.native_help), size = 14f)
            }
            card {
                section(getString(R.string.native_trouble_title))
                // Each question opens to its answer.
                val answers = resources.getStringArray(R.array.native_trouble_answers)
                resources.getStringArray(R.array.native_trouble_questions).forEachIndexed { i, question ->
                    lateinit var answer: TextView
                    row("▸  $question") {
                        answer.visibility = if (answer.visibility == View.VISIBLE) View.GONE else View.VISIBLE
                    }
                    answer = body(answers[i], size = 14f).apply { visibility = View.GONE }
                }
                pill(getString(R.string.native_guide)) { web(ADB_GUIDE) }
                pill(getString(R.string.native_guide_developer)) { web(DEVELOPER_GUIDE) }
            }
        })
        NativeLink.changeListeners += changed
        handleInstall(intent)
        if (savedInstanceState == null) handleReview(intent)
    }

    override fun onResume() {
        super.onResume()
        shown = null
        triedConnect = false
        refresh()
        loadApps()
    }

    override fun onDestroy() {
        NativeLink.changeListeners -= changed
        super.onDestroy()
    }

    /** A message line that takes no room while it has nothing to say. */
    private fun LinearLayout.note(): TextView = body("", PhoneColors.WARN).also { line ->
        line.visibility = View.GONE
        line.setPadding(0, px(8), 0, 0)
        line.accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        line.doAfterTextChanged { line.visibility = if (it.isNullOrEmpty()) View.GONE else View.VISIBLE }
    }

    private fun loadApps() {
        lifecycleScope.launch {
            apps = withContext(Dispatchers.IO) { installedApps(this@NativeAppsActivity) }
            fillApps()
        }
    }

    private fun refresh(): Unit = runOnUiThread {
        val status = NativeLink.status(this)
        val state = com.nexus.xr.NativeApps.state(status)
        Log.i("NexusNative", "setup state $state")
        val ready = state == NativeState.READY
        checklist.removeAllViews()
        val version = Build.VERSION.SDK_INT >= 31
        checklist.body((if (version) "✔  " else "!  ") + getString(R.string.native_check_version), if (version) PhoneColors.GOOD else PhoneColors.WARN, 16f)
        // Pairing and connecting both go over Wi-Fi; notifications are only the easy way to type the code.
        if (!ready) {
            val wifi = onWifi()
            checklist.body((if (wifi) "✔  " else "○  ") + getString(R.string.native_check_wifi), if (wifi) PhoneColors.GOOD else PhoneColors.SOFT, 16f)
            if (!status.paired && Build.VERSION.SDK_INT >= 33) {
                val notices = checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                checklist.body(
                    (if (notices) "✔  " else "○  ") + getString(R.string.native_check_notifications),
                    if (notices) PhoneColors.GOOD else PhoneColors.SOFT, 16f
                )
            }
        }
        for ((done, text) in listOf(
            (status.developerOptions || ready) to R.string.native_check_developer,
            (status.paired || ready) to R.string.native_check_paired,
            ready to R.string.native_check_ready
        )) {
            checklist.body((if (done) "✔  " else "○  ") + getString(text), if (done) PhoneColors.GOOD else PhoneColors.SOFT, 16f)
                .setPadding(0, px(3), 0, px(3))
        }
        if (state == NativeState.CONNECT && !triedConnect) {
            triedConnect = true
            NativeLink.connect(this) {}
            return@runOnUiThread
        }
        val guidance = getString(
            when (state) {
                NativeState.OLD_ANDROID -> R.string.native_state_old
                NativeState.DEVELOPER_OPTIONS -> R.string.native_state_developer
                NativeState.PAIR -> R.string.native_state_pair
                NativeState.CONNECT -> R.string.native_state_connect
                NativeState.CONNECTING -> R.string.native_state_connecting
                NativeState.READY -> R.string.native_state_ready
            }
        )
        val failure = when (NativeLink.problem.takeUnless { ready }) {
            null -> null
            LinkProblem.NO_WIRELESS_DEBUGGING -> R.string.native_problem_wireless
            LinkProblem.NOT_PAIRED -> R.string.native_problem_not_paired
            LinkProblem.PAIRING_FAILED -> R.string.pair_failed
            LinkProblem.HELPER_FAILED -> R.string.native_problem_helper
        }
        next.text = if (failure == null) guidance else getString(failure) + "\n\n" + guidance
        if (state == shown) return@runOnUiThread
        shown = state
        actions.removeAllViews()
        when (state) {
            NativeState.DEVELOPER_OPTIONS -> {
                actions.pill(getString(R.string.native_about_phone), primary = true) { start(Intent(Settings.ACTION_DEVICE_INFO_SETTINGS)) }
                actions.pill(getString(R.string.native_developer_settings)) { openDeveloperSettings() }
            }
            NativeState.PAIR -> pairingControls()
            NativeState.CONNECT -> {
                actions.pill(getString(R.string.native_connect), primary = true) { NativeLink.connect(this) {} }
                actions.pill(getString(R.string.native_developer_settings)) { openDeveloperSettings() }
                actions.pill(getString(R.string.native_forget)) { NativeLink.forget(this) }
            }
            NativeState.READY -> actions.pill(getString(R.string.native_forget)) { NativeLink.forget(this) }
            else -> {}
        }
        if (state != NativeState.OLD_ANDROID) {
            actions.pill(getString(R.string.native_guide)) { web(ADB_GUIDE) }
            actions.pill(getString(R.string.native_check_again)) { shown = null; triedConnect = false; refresh() }
        }
        fillApps()
    }

    private fun onWifi(): Boolean {
        val connectivity = getSystemService(android.net.ConnectivityManager::class.java)
        @Suppress("DEPRECATION")
        return connectivity.allNetworks.any {
            connectivity.getNetworkCapabilities(it)?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) == true
        }
    }

    private fun pairingControls() {
        actions.pill(getString(R.string.pair_start), primary = true) {
            val allowed = Build.VERSION.SDK_INT < 33 ||
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (allowed) startPairing() else notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        // Without notifications, the code can be typed here with Settings beside Nexus in split screen.
        actions.body(getString(R.string.pair_here), size = 14f).setPadding(0, px(14), 0, 0)
        val box = actions.searchBox(getString(R.string.pair_code_hint), "") {}
        box.inputType = InputType.TYPE_CLASS_NUMBER
        actions.pill(getString(R.string.pair_now)) {
            val code = com.nexus.xr.NativeApps.pairingCode(box.text)
            if (code == null) setupNote.setText(R.string.pair_bad_code)
            else {
                setupNote.setText(R.string.pair_working)
                NativeLink.pair(this, code, null) { paired -> setupNote.text = ""; if (paired) triedConnect = false; refresh() }
            }
        }
    }

    private fun startPairing() {
        PairingService.start(this)
        setupNote.setText(R.string.pair_started)
        openDeveloperSettings()
    }

    private fun openDeveloperSettings() {
        // Asks Settings to scroll to and highlight Wireless debugging; phones that ignore this still open the list.
        val highlight = Bundle().apply { putString(":settings:fragment_args_key", "toggle_adb_wireless") }
        start(
            Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
                .putExtra(":settings:fragment_args_key", "toggle_adb_wireless")
                .putExtra(":settings:show_fragment_args", highlight)
        )
    }

    private fun fillApps() {
        appList.removeAllViews()
        appsCard.visibility = if (shown == NativeState.READY) View.VISIBLE else View.GONE
        if (shown != NativeState.READY) return
        apps.filter { query.isBlank() || it.label.contains(query, ignoreCase = true) }.take(150).forEach { app ->
            val button = appList.pill(getString(R.string.native_open_in_nexus, app.label)) {
                startActivity(
                    Intent(this, XrActivity::class.java).putExtra(XrActivity.EXTRA_NATIVE, app.packageName)
                        // Returns to a running headset view, so its open app windows stay.
                        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                )
            }
            AppIcons.of(this, app.packageName, px(30)) { app.icon() }?.let { button.leadingIcon(it) }
            button.setOnLongClickListener { appDetails(app.packageName, app.label); true }
        }
    }

    private fun start(intent: Intent) {
        runCatching { startActivity(intent) }.onFailure {
            Log.w("NexusNative", "could not open ${intent.action}: ${it.javaClass.simpleName}")
            setupNote.setText(R.string.native_cannot_open)
        }
    }

    private fun web(url: String) = start(Intent(Intent.ACTION_VIEW, Uri.parse(url)))

    // ---- Installing an APK, always through Android's own confirmation ----

    private class Candidate(val file: File, val info: PackageInfo, val label: String, val signer: String)

    private fun review(uri: Uri) {
        installNote.setText(R.string.native_apk_reading)
        lifecycleScope.launch {
            val candidate = withContext(Dispatchers.IO) { runCatching { read(uri) }.getOrNull() }
            if (candidate == null) return@launch installNote.setText(R.string.install_invalid)
            installNote.text = ""
            val info = candidate.info
            val picture = runCatching { info.applicationInfo?.loadIcon(packageManager) }.getOrNull()
            AlertDialog.Builder(this@NativeAppsActivity)
                .setTitle(candidate.label)
                .setIcon(picture)
                .setMessage(
                    getString(
                        R.string.native_apk_details, info.packageName, info.versionName.orEmpty(),
                        android.text.format.Formatter.formatFileSize(this@NativeAppsActivity, candidate.file.length()),
                        candidate.signer, uri.authority ?: getString(R.string.my_files)
                    )
                )
                .setPositiveButton(R.string.native_apk_install) { _, _ -> install(candidate.file) }
                .setNegativeButton(android.R.string.cancel) { _, _ -> candidate.file.delete() }
                .setOnCancelListener { candidate.file.delete() }
                .show()
        }
    }

    /** Copies the file first, so what is described is what gets installed. */
    private fun read(uri: Uri): Candidate? {
        val file = File(cacheDir, "install.apk")
        contentResolver.openInputStream(uri)?.use { input ->
            file.outputStream().use { output ->
                val buffer = ByteArray(1 shl 16)
                var total = 0L
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    check(total <= MAX_APK_BYTES) { "File too large" }
                    output.write(buffer, 0, count)
                }
            }
        } ?: return null
        @Suppress("DEPRECATION")
        val info = packageManager.getPackageArchiveInfo(file.path, PackageManager.GET_SIGNING_CERTIFICATES) ?: return null
        val application = info.applicationInfo ?: return null
        application.sourceDir = file.path
        application.publicSourceDir = file.path
        val signer = info.signingInfo?.apkContentsSigners?.firstOrNull()?.let { certificate ->
            MessageDigest.getInstance("SHA-256").digest(certificate.toByteArray()).joinToString("") { "%02x".format(it) }
        } ?: getString(R.string.native_apk_no_signer)
        return Candidate(file, info, packageManager.getApplicationLabel(application).toString(), signer)
    }

    private fun install(file: File) {
        if (!packageManager.canRequestPackageInstalls()) {
            installNote.setText(R.string.native_apk_allow)
            return start(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName")))
        }
        installNote.setText(R.string.native_apk_preparing)
        lifecycleScope.launch {
            val failed = withContext(Dispatchers.IO) {
                runCatching {
                    val installer = packageManager.packageInstaller
                    val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
                    if (Build.VERSION.SDK_INT >= 31) {
                        params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED)
                    }
                    val id = installer.createSession(params)
                    try {
                        installer.openSession(id).use { session ->
                            session.openWrite("base.apk", 0, file.length()).use { output ->
                                file.inputStream().use { it.copyTo(output) }
                                session.fsync(output)
                            }
                            val back = Intent(this@NativeAppsActivity, NativeAppsActivity::class.java).setAction(ACTION_INSTALL)
                            // Android fills in the result, so this explicit intent has to be mutable.
                            val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                                (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
                            session.commit(PendingIntent.getActivity(this@NativeAppsActivity, id, back, flags).intentSender)
                        }
                    } catch (e: Exception) {
                        installer.abandonSession(id)
                        throw e
                    }
                }.also { file.delete() }.isFailure
            }
            if (failed) installNote.setText(R.string.install_failed)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleInstall(intent)
        handleReview(intent)
    }

    /**
     * "Install" on an APK in the Files window: the same description and the same Android confirmation.
     * This screen is not exported, so only Nexus itself can send the file.
     */
    private fun handleReview(intent: Intent) {
        if (intent.action != ACTION_REVIEW_APK) return
        val name = intent.getStringExtra(EXTRA_APK_IMPORT)
        val uri = if (name != null) {
            // Only one of the imported copies can be named.
            val file = File(Imports.folder(this), name).canonicalFile
            if (file.parentFile != Imports.folder(this).canonicalFile || !file.isFile) return
            Uri.fromFile(file)
        } else intent.data?.takeIf { it.scheme == "content" } ?: return
        intent.action = null
        review(uri)
    }

    private fun handleInstall(intent: Intent) {
        if (intent.action != ACTION_INSTALL) return
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        when (installOutcome(status)) {
            InstallOutcome.NEEDS_CONFIRMATION -> {
                @Suppress("DEPRECATION")
                val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                // Only the system's own confirmation screen is opened.
                val handler = confirm?.resolveActivity(packageManager)?.packageName
                val system = handler != null && runCatching {
                    packageManager.getApplicationInfo(handler, 0).flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM != 0
                }.getOrDefault(false)
                if (confirm != null && (system || handler == null)) start(confirm) else installNote.setText(R.string.install_failed)
            }
            InstallOutcome.INSTALLED -> {
                installNote.setText(R.string.install_done)
                loadApps()
                // Offered, never done by itself.
                intent.getStringExtra(PackageInstaller.EXTRA_PACKAGE_NAME)?.let {
                    appDetails(it, appLabel(this, it), getString(R.string.install_done_title))
                }
            }
            InstallOutcome.CANCELLED -> installNote.setText(R.string.install_cancelled)
            InstallOutcome.BLOCKED -> installNote.setText(R.string.install_blocked)
            InstallOutcome.CONFLICT -> installNote.setText(R.string.install_conflict)
            InstallOutcome.INCOMPATIBLE -> installNote.setText(R.string.install_incompatible)
            InstallOutcome.INVALID -> installNote.setText(R.string.install_invalid)
            InstallOutcome.NO_SPACE -> installNote.setText(R.string.install_space)
            InstallOutcome.FAILED -> installNote.setText(R.string.install_failed)
        }
    }
}
