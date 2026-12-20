package com.nexus.visionos

import com.nexus.visionos.xr.Places
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.nexus.visionos.nativeapps.InstalledApp
import com.nexus.visionos.phone.OnboardingActivity
import com.nexus.visionos.phone.PhoneColors
import com.nexus.visionos.phone.PhonePrefs
import com.nexus.visionos.phone.appsTab
import com.nexus.visionos.phone.darkBars
import com.nexus.visionos.phone.homeTab
import com.nexus.visionos.phone.learnTab
import com.nexus.visionos.phone.px
import com.nexus.visionos.phone.screenBackground
import com.nexus.visionos.phone.settingsTab
import com.nexus.visionos.phone.text
import com.nexus.visionos.xr.XrSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The phone app: Home, Apps, Learn and Settings. */
class MainActivity : ComponentActivity() {
    enum class Tab(val title: Int, val icon: Int) {
        HOME(R.string.tab_home, R.drawable.ic_ui_spaces),
        APPS(R.string.tab_apps, R.drawable.ic_ui_launcher),
        LEARN(R.string.tab_learn, R.drawable.ic_ui_tutorial),
        SETTINGS(R.string.tab_settings, R.drawable.ic_ui_settings)
    }

    private var tab = Tab.HOME
    private lateinit var holder: FrameLayout
    private lateinit var bar: LinearLayout
    private var scroll: View? = null

    internal var appQuery = ""
    internal var helpQuery = ""
    internal var settingQuery = ""
    internal val openTopics = mutableSetOf<String>()
    /** Null until read. The list stays on the phone. */
    internal var installedApps: List<InstalledApp>? = null
    private val icons = HashMap<String, Drawable>()
    internal fun icon(app: InstalledApp): Drawable? =
        icons.getOrPut(app.packageName) { runCatching { app.icon() }.getOrNull() ?: return null }
            // Each view gets its own copy, as one app can appear in several lists.
            .let { it.constantState?.newDrawable(resources) ?: it }

    private val photoPicker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@registerForActivityResult
        lifecycleScope.launch {
            val saved = withContext(Dispatchers.IO) { Places.save(applicationContext, uri) }
            if (saved) XrSettings(this@MainActivity).apply { scene = Places.PHOTO; passthrough = false }
            Toast.makeText(this@MainActivity, if (saved) R.string.photo_place_ready else R.string.photo_place_failed, Toast.LENGTH_LONG).show()
            refresh()
        }
    }

    /** A 360° picture of the user's own, used as the place around the windows. */
    internal fun pickPhotoPlace() =
        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))

    private val back = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() = show(Tab.HOME)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Crashes.install(this)
        darkBars()
        tab = savedInstanceState?.getString("tab")?.let { Tab.valueOf(it) } ?: Tab.HOME
        holder = FrameLayout(this)
        bar = LinearLayout(this).apply { setBackgroundColor(0xF20B0F1C.toInt()) }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = screenBackground()
            addView(holder, LinearLayout.LayoutParams(-1, 0, 1f))
            addView(bar, LinearLayout.LayoutParams(-1, -2))
        }
        ViewCompat.setOnApplyWindowInsetsListener(bar) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, 0, bars.right, bars.bottom)
            insets
        }
        setContentView(root)
        onBackPressedDispatcher.addCallback(this, back)
        // First run, or setup left unfinished. People who used Nexus before setup existed only see a card.
        val setup = PhonePrefs(this).onboarding()
        val usedBefore = !setup.started && XrSettings(this).tutorialSeen
        if (savedInstanceState == null && !setup.finished && !usedBefore) {
            startActivity(Intent(this, OnboardingActivity::class.java))
        }
        // Every time the app is opened, look for a newer release on GitHub.
        if (savedInstanceState == null) lifecycleScope.launch { UpdateChecker.check(this@MainActivity) }
    }

    override fun onResume() {
        super.onResume()
        refresh()
        loadApps()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("tab", tab.name)
    }

    private fun loadApps() {
        lifecycleScope.launch {
            val list = withContext(Dispatchers.IO) { com.nexus.visionos.nativeapps.installedApps(this@MainActivity) }
            val changed = installedApps?.map { it.packageName } != list.map { it.packageName }
            installedApps = list
            if (changed && tab == Tab.APPS) refresh()
        }
    }

    internal fun show(target: Tab) {
        val moved = target != tab
        tab = target
        if (moved) scroll = null
        refresh()
        if (moved) scroll?.let { it.alpha = 0f; it.animate().alpha(1f).setDuration(180).start() }
    }

    /** Draws the current tab again, keeping the place scrolled to. */
    internal fun refresh() {
        val y = scroll?.scrollY ?: 0
        val view = column {
            when (tab) {
                Tab.HOME -> homeTab(this)
                Tab.APPS -> appsTab(this)
                Tab.LEARN -> learnTab(this)
                Tab.SETTINGS -> settingsTab(this)
            }
        }
        holder.removeAllViews()
        holder.addView(view)
        scroll = view
        view.post { view.scrollTo(0, y) }
        // The tab bar already covers the navigation bar, so the page only pads past it for the keyboard.
        ViewCompat.setOnApplyWindowInsetsListener(view) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val keyboard = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
            v.setPadding(bars.left, bars.top, bars.right, (keyboard - bar.height).coerceAtLeast(0))
            insets
        }
        ViewCompat.requestApplyInsets(view)
        back.isEnabled = tab != Tab.HOME
        drawBar()
    }

    private fun drawBar() {
        bar.removeAllViews()
        Tab.entries.forEach { entry ->
            val selected = entry == tab
            val color = if (selected) PhoneColors.ACCENT else PhoneColors.SOFT
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                minimumHeight = px(64)
                isClickable = true
                isFocusable = true
                isSelected = selected
                contentDescription = getString(entry.title)
                setOnClickListener { show(entry) }
            }
            item.addView(ImageView(this).apply { setImageResource(entry.icon); setColorFilter(color) }, LinearLayout.LayoutParams(px(24), px(24)))
            item.addView(text(getString(entry.title), 12f, color, bold = selected).apply {
                textAlignment = View.TEXT_ALIGNMENT_CENTER
            })
            bar.addView(item, LinearLayout.LayoutParams(0, -2, 1f))
        }
    }
}
