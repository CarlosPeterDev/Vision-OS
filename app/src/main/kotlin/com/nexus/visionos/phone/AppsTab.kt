package com.nexus.visionos.phone

import android.view.Gravity
import android.widget.LinearLayout
import com.nexus.visionos.MainActivity
import com.nexus.visionos.R
import com.nexus.visionos.nativeapps.InstalledApp
import com.nexus.visionos.xr.APP_INFO
import com.nexus.visionos.xr.appTitle
import com.nexus.xr.AppKeys
import com.nexus.xr.AppType
import com.nexus.xr.TextSearch

/** Built-in and installed apps in one place, with favourites, recent ones and search. */
fun MainActivity.appsTab(page: LinearLayout) {
    page.heading(getString(R.string.tab_apps))
    page.body(getString(R.string.apps_intro))
    lateinit var results: LinearLayout
    page.searchBox(getString(R.string.apps_search), appQuery) {
        appQuery = it
        fillApps(results)
    }
    results = page.group()
    fillApps(results)
}

fun MainActivity.fillApps(into: LinearLayout): Unit = with(into) {
    removeAllViews()
    val phone = PhonePrefs(this@fillApps)
    val favourites = phone.favourites
    val installed = installedApps.orEmpty().associateBy { it.packageName }

    fun star(key: String, name: String) = context.text(if (key in favourites) "★" else "☆", 24f, PhoneColors.WARN).also {
        it.gravity = Gravity.CENTER
        it.minWidth = context.px(48)
        it.minHeight = context.px(48)
        it.contentDescription = getString(if (key in favourites) R.string.apps_unfavourite else R.string.apps_favourite, name)
        it.isClickable = true
        it.setOnClickListener { _ -> phone.toggleFavourite(key); fillApps(into) }
    }

    fun LinearLayout.builtIn(app: AppType) {
        val info = APP_INFO.getValue(app)
        val name = appTitle(this@fillApps, app)
        row(name, null, getDrawable(info.icon), info.colours[0], star(AppKeys.builtIn(app), name)) { enterSpatial(open = app) }
    }

    fun LinearLayout.android(app: InstalledApp) {
        row(app.label, getString(R.string.apps_android_label), icon(app), null, star(AppKeys.android(app.packageName), app.label)) {
            openAndroidApp(app.packageName, app.label)
        }.setOnLongClickListener { appDetails(app.packageName, app.label); true }
    }

    fun LinearLayout.key(key: String) {
        AppKeys.appOf(key)?.takeIf { it in AppKeys.LISTED }?.let { builtIn(it) }
        // An app that has since been uninstalled is simply not shown.
        AppKeys.packageOf(key)?.let { installed[it] }?.let { android(it) }
    }

    val query = appQuery.trim()
    if (query.isEmpty()) {
        if (favourites.isNotEmpty()) card { section(getString(R.string.apps_favourites)); favourites.forEach { key(it) } }
        val recent = phone.recent
        if (recent.isNotEmpty()) card { section(getString(R.string.apps_recent)); recent.forEach { key(it) } }
    }

    val builtIns = AppKeys.LISTED.filter { it in APP_INFO && TextSearch.matches(query, appTitle(this@fillApps, it)) }
    if (builtIns.isNotEmpty()) card {
        section(getString(R.string.apps_builtin))
        builtIns.forEach { builtIn(it) }
    }

    card {
        section(getString(R.string.apps_android))
        body(getString(R.string.apps_android_note), size = 13f)
        body(getString(R.string.apps_hold_for_details), size = 13f)
        pill(getString(R.string.native_open_setup)) { openNativeSetup() }
        pill(getString(R.string.native_install_apk)) { openNativeSetup() }
        val list = installedApps
        if (list == null) body(getString(R.string.apps_loading))
        else {
            val matching = list.filter { TextSearch.matches(query, it.label) }
            if (matching.isEmpty()) body(getString(R.string.apps_no_match))
            matching.take(MAX_SHOWN).forEach { android(it) }
            if (matching.size > MAX_SHOWN) body(getString(R.string.apps_more, matching.size - MAX_SHOWN))
        }
    }
}

private const val MAX_SHOWN = 150
