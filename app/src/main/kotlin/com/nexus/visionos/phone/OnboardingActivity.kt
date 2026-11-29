package com.nexus.visionos.phone

import android.Manifest
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.os.Build
import android.os.Bundle
import android.widget.LinearLayout
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import com.nexus.visionos.R
import com.nexus.visionos.column
import com.nexus.visionos.nativeapps.NativeLink
import com.nexus.visionos.xr.XrSettings
import com.nexus.xr.AppType
import com.nexus.xr.Lesson
import com.nexus.xr.NativeState
import com.nexus.xr.Onboarding
import com.nexus.xr.SetupStep
import com.nexus.xr.StepState
import com.nexus.xr.TutorialProgress

/**
 * First-run setup. It can be left at any point and continued later, every step but the safety and
 * privacy page can be skipped, and nothing asks for a permission before saying what it is for.
 */
class OnboardingActivity : ComponentActivity() {
    private lateinit var prefs: PhonePrefs
    private lateinit var setup: Onboarding
    private var step = SetupStep.WELCOME
    /** Opened again on purpose: shows a list of the steps to pick from. */
    private var review = false
    private var listing = false
    private var practiceOpened = false

    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { render() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        darkBars()
        prefs = PhonePrefs(this)
        setup = prefs.onboarding()
        review = intent.getBooleanExtra(EXTRA_REVIEW, false)
        listing = savedInstanceState?.getBoolean("listing") ?: (review && setup.started)
        step = savedInstanceState?.getString("step")?.let { SetupStep.valueOf(it) }
            ?: setup.resumeAt() ?: SetupStep.WELCOME
        practiceOpened = savedInstanceState?.getBoolean("practice") ?: false
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Leaving keeps every step's state; setup continues from here next time.
                if (listing || step.ordinal == 0) finish() else go(SetupStep.entries[step.ordinal - 1])
            }
        })
    }

    override fun onResume() {
        super.onResume()
        setup = prefs.onboarding()
        render()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("step", step.name)
        outState.putBoolean("listing", listing)
        outState.putBoolean("practice", practiceOpened)
    }

    private fun go(target: SetupStep) {
        step = target
        listing = false
        render()
    }

    private fun advance() {
        prefs.save(setup)
        val next = if (review) SetupStep.entries.getOrNull(step.ordinal + 1) else setup.after(step)
        if (next == null) finish() else go(next)
    }

    private fun next() { setup.complete(step); advance() }
    private fun skip() { if (setup.skip(step)) advance() }

    private fun render() {
        if (listing) return renderList()
        setup.visit(step)
        prefs.save(setup)
        val view = column {
            body(getString(R.string.setup_step, step.ordinal + 1, SetupStep.entries.size), size = 13f)
            heading(getString(title(step)))
            page(this)
        }
        view.background = screenBackground()
        view.alpha = 0f
        setContentView(view)
        view.animate().alpha(1f).setDuration(220).start()
    }

    private fun renderList() {
        val view = column {
            heading(getString(R.string.learn_setup_again))
            card {
                SetupStep.entries.forEach { entry ->
                    row(getString(title(entry)), getString(stateName(setup.state(entry)))) { go(entry) }
                }
            }
            pill(getString(R.string.setup_close), primary = true) { finish() }
        }
        view.background = screenBackground()
        setContentView(view)
    }

    private fun LinearLayout.continueAndSkip() {
        pill(getString(R.string.setup_continue), primary = true) { next() }
        if (!step.required) pill(getString(R.string.skip_step)) { skip() }
    }

    private fun page(page: LinearLayout): Unit = with(page) {
        val xr = XrSettings(this@OnboardingActivity)
        val ready = Readiness(this@OnboardingActivity)
        when (step) {
            SetupStep.WELCOME -> {
                card { body(getString(R.string.setup_welcome)) }
                pill(getString(R.string.setup_continue), primary = true) { next() }
                if (!review) pill(getString(R.string.setup_skip_all)) {
                    // Everything optional is skipped; the safety and privacy page is still shown.
                    setup.skipRest()
                    prefs.save(setup)
                    val left = setup.resumeAt()
                    if (left == null) finish() else go(left)
                }
            }
            SetupStep.SPATIAL -> { card { body(getString(R.string.setup_spatial)) }; continueAndSkip() }
            SetupStep.DEVICE -> {
                card {
                    deviceStatus(ready)
                    body(getString(R.string.setup_android_version, Build.VERSION.RELEASE))
                    status(ready.nativeSupported, if (ready.nativeSupported) R.string.setup_native_possible else R.string.native_state_old)
                    body(getString(R.string.setup_device_note), size = 13f)
                }
                continueAndSkip()
            }
            SetupStep.PRIVACY -> {
                card { section(getString(R.string.setup_safety_title)); body(getString(R.string.setup_safety)) }
                card { section(getString(R.string.setup_privacy_title)); body(getString(R.string.setup_privacy)) }
                pill(getString(R.string.setup_understand), primary = true) { next() }
            }
            SetupStep.PERMISSIONS -> {
                fun LinearLayout.ask(name: String, why: Int, title: Int, granted: Boolean) = card {
                    body(getString(why))
                    if (granted) body("✓  " + getString(R.string.setup_allowed), PhoneColors.GOOD)
                    else pill(getString(title)) { permission.launch(name) }
                }
                ask(Manifest.permission.CAMERA, R.string.setup_why_camera, R.string.setup_allow_camera, ready.cameraAllowed)
                ask(Manifest.permission.RECORD_AUDIO, R.string.setup_why_mic, R.string.setup_allow_mic, ready.microphoneAllowed)
                body(getString(R.string.setup_permission_note), size = 13f)
                // Counts as done only if the camera, which spatial mode is built around, was allowed.
                if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                    pill(getString(R.string.setup_continue), primary = true) { next() }
                } else pill(getString(R.string.skip_step)) { skip() }
            }
            SetupStep.INTERACTION -> {
                body(getString(R.string.setup_interaction))
                val current = if (xr.poke) 2 else if (xr.lookAndPinch) 1 else 0
                listOf(
                    R.string.setup_pinch to R.string.setup_pinch_note,
                    R.string.set_look_pinch to R.string.set_look_pinch_note,
                    R.string.set_poke to R.string.set_poke_note
                ).forEachIndexed { i, (name, note) ->
                    card {
                        row((if (i == current) "●  " else "○  ") + getString(name), getString(note)) {
                            xr.lookAndPinch = i == 1
                            xr.poke = i == 2
                            render()
                        }
                    }
                }
                continueAndSkip()
            }
            SetupStep.HANDS -> {
                card { body(getString(R.string.setup_hands)) }
                pill(getString(R.string.learn_hands), primary = !practiceOpened) { practiceOpened = true; enterSpatial(open = AppType.PRACTICE) }
                if (practiceOpened || setup.state(step) == StepState.COMPLETED) pill(getString(R.string.setup_continue), primary = true) { next() }
                pill(getString(R.string.skip_step)) { skip() }
            }
            SetupStep.DISPLAY -> {
                val metrics = resources.displayMetrics
                val rate = getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)?.refreshRate
                card {
                    body(getString(R.string.setup_screen, maxOf(metrics.widthPixels, metrics.heightPixels), minOf(metrics.widthPixels, metrics.heightPixels)))
                    if (rate != null) body(getString(R.string.setup_refresh, rate))
                    body(getString(R.string.setup_display))
                }
                continueAndSkip()
            }
            SetupStep.BASICS -> {
                val practised = TutorialProgress(xr.tutorialMastered).practised.size
                card {
                    body(getString(R.string.setup_basics))
                    body(getString(R.string.learn_progress, practised, Lesson.entries.size), PhoneColors.TEXT)
                }
                pill(getString(R.string.learn_tutorial), primary = practised == 0) { enterSpatial(open = AppType.TUTORIAL) }
                // Only a lesson that was really practised completes this step.
                if (practised > 0) pill(getString(R.string.setup_continue), primary = true) { next() }
                pill(getString(R.string.skip_step)) { skip() }
            }
            SetupStep.NATIVE_APPS -> {
                val state = NativeLink.state(this@OnboardingActivity)
                val done = state == NativeState.READY || NativeLink.paired(this@OnboardingActivity)
                card {
                    body(getString(R.string.setup_native))
                    if (state == NativeState.OLD_ANDROID) body(getString(R.string.native_state_old), PhoneColors.WARN)
                    if (done) body("✓  " + getString(R.string.setup_native_paired), PhoneColors.GOOD)
                }
                if (state != NativeState.OLD_ANDROID) pill(getString(R.string.native_open_setup), primary = !done) { openNativeSetup() }
                if (done) pill(getString(R.string.setup_continue), primary = true) { next() }
                pill(getString(R.string.skip_step)) { skip() }
            }
            SetupStep.HOME_VIEW -> {
                card { body(getString(R.string.setup_home)) }
                pill(getString(R.string.setup_finish), primary = true) { setup.complete(step); prefs.save(setup); finish() }
            }
        }
    }

    private fun title(step: SetupStep) = when (step) {
        SetupStep.WELCOME -> R.string.setup_welcome_title
        SetupStep.SPATIAL -> R.string.setup_spatial_title
        SetupStep.DEVICE -> R.string.home_device
        SetupStep.PRIVACY -> R.string.setup_privacy_page
        SetupStep.PERMISSIONS -> R.string.setup_permissions_title
        SetupStep.INTERACTION -> R.string.setup_interaction_title
        SetupStep.HANDS -> R.string.setup_hands_title
        SetupStep.DISPLAY -> R.string.setup_display_title
        SetupStep.BASICS -> R.string.setup_basics_title
        SetupStep.NATIVE_APPS -> R.string.setup_native_title
        SetupStep.HOME_VIEW -> R.string.setup_home_title
    }

    private fun stateName(state: StepState) = when (state) {
        StepState.NOT_STARTED -> R.string.setup_not_started
        StepState.IN_PROGRESS -> R.string.setup_in_progress
        StepState.COMPLETED -> R.string.setup_completed
        StepState.SKIPPED -> R.string.setup_skipped
    }

    companion object {
        const val EXTRA_REVIEW = "review"
    }
}
