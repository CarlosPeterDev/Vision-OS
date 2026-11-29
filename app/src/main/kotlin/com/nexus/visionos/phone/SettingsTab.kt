package com.nexus.visionos.phone

import android.app.AlertDialog
import android.content.Intent
import android.widget.LinearLayout
import com.nexus.visionos.Crashes
import com.nexus.visionos.MainActivity
import com.nexus.visionos.PassthroughActivity
import com.nexus.visionos.R
import com.nexus.visionos.SettingsActivity
import com.nexus.visionos.VoiceActivity
import com.nexus.visionos.xr.Places
import com.nexus.visionos.xr.XrSettings
import com.nexus.xr.TextSearch
import kotlin.math.abs

private class Item(val title: Int, val detail: Int? = null, val add: LinearLayout.(String, String?) -> Unit)
private class Category(val title: Int, val items: List<Item>)

private fun MainActivity.flag(title: Int, detail: Int?, read: () -> Boolean, write: (Boolean) -> Unit) =
    Item(title, detail) { name, about -> toggle(name, about, read()) { write(it) } }

private fun MainActivity.link(title: Int, detail: Int?, open: () -> Unit) =
    Item(title, detail) { name, about -> row(name, about, trailing = context.text("›", 22f, PhoneColors.SOFT)) { open() } }

private fun MainActivity.choice(title: Int, names: () -> List<String>, selected: () -> Int, pick: (Int) -> Unit) =
    Item(title) { name, _ ->
        val options = names()
        row(name, options.getOrNull(selected())) {
            AlertDialog.Builder(this@choice).setTitle(name)
                .setSingleChoiceItems(options.toTypedArray(), selected()) { dialog, i -> pick(i); dialog.dismiss(); refresh() }
                .show()
        }
    }

private fun <T : Number> nearest(values: List<T>, value: T) =
    values.indices.minByOrNull { abs(values[it].toFloat() - value.toFloat()) } ?: 0

private fun MainActivity.categories(): List<Category> {
    val xr = XrSettings(this)
    val distances = listOf(1.3f, 1.75f, 2.3f)
    val textSizes = listOf(0.85f, 1f, 1.15f, 1.35f)
    val dims = listOf(0f, 0.3f, 0.6f)
    val presses = listOf(1500, 2000, 3000, 4000)
    fun strings(id: Int) = resources.getStringArray(id).toList()
    fun activity(type: Class<*>) = startActivity(Intent(this, type))
    return listOf(
        Category(R.string.set_look, listOf(
            flag(R.string.set_camera_view, R.string.set_camera_view_note, { xr.passthrough }) { xr.passthrough = it },
            choice(R.string.set_place, { strings(R.array.scenes).take(Places.count(this)) }, { xr.scene }) { xr.scene = it },
            choice(R.string.set_dim, { strings(R.array.set_dim_levels) }, { nearest(dims, xr.dim) }) { xr.dim = dims[it] },
            choice(R.string.set_glass, { strings(R.array.glass_levels) }, { xr.quality }) { xr.quality = it }
        )),
        Category(R.string.set_windows, listOf(
            choice(R.string.set_distance, { strings(R.array.set_distances) }, { nearest(distances, xr.windowDistance) }) { xr.windowDistance = distances[it] },
            choice(R.string.set_text_size, { textSizes.map { "${(it * 100).toInt()}%" } }, { nearest(textSizes, xr.textScale) }) { xr.textScale = textSizes[it] },
            flag(R.string.set_free_resize, null, { xr.freeResize }) { xr.freeResize = it },
            flag(R.string.keep_size, R.string.keep_size_note, { xr.keepApparentSize }) { xr.keepApparentSize = it },
            flag(R.string.reduce_motion, R.string.reduce_motion_note, { xr.reduceMotion }) { xr.reduceMotion = it },
            flag(R.string.set_restore, R.string.set_restore_note, { xr.restoreLayout }) { xr.restoreLayout = it },
            flag(R.string.set_status, null, { xr.showStatus }) { xr.showStatus = it }
        )),
        Category(R.string.set_input, listOf(
            flag(R.string.set_look_pinch, R.string.set_look_pinch_note, { xr.lookAndPinch }) { xr.lookAndPinch = it },
            flag(R.string.set_poke, R.string.set_poke_note, { xr.poke }) { xr.poke = it },
            choice(R.string.set_hand, { strings(R.array.hand_choices) }, { xr.handChoice }) { xr.handChoice = it },
            choice(R.string.set_smoothing, { strings(R.array.smoothing_levels) }, { xr.smoothing }) { xr.smoothing = it },
            choice(R.string.set_long_press, { presses.map { getString(R.string.set_seconds, it / 1000f) } },
                { nearest(presses, xr.longPressMs) }) { xr.longPressMs = presses[it] },
            flag(R.string.set_show_hands, null, { xr.showHands }) { xr.showHands = it },
            flag(R.string.set_palm, null, { xr.palmShortcuts }) { xr.palmShortcuts = it },
            flag(R.string.set_air_input, null, { xr.airInput }) { xr.airInput = it }
        )),
        Category(R.string.set_sound, listOf(
            flag(R.string.set_sounds, null, { xr.sounds }) { xr.sounds = it },
            flag(R.string.set_spatial_sound, R.string.set_spatial_sound_note, { xr.spatialSound }) { xr.spatialSound = it },
            flag(R.string.set_haptics, null, { xr.haptics }) { xr.haptics = it }
        )),
        Category(R.string.set_voice, listOf(
            link(R.string.set_voice_assistant, R.string.set_voice_assistant_note) { activity(VoiceActivity::class.java) },
            link(R.string.voice_settings, R.string.set_voice_keys_note) { activity(SettingsActivity::class.java) },
            flag(R.string.set_voice_start, null, { xr.voiceAutoStart }) { xr.voiceAutoStart = it },
            flag(R.string.set_voice_offline, R.string.set_voice_offline_note, { xr.voiceOfflineOnly }) { xr.voiceOfflineOnly = it },
            flag(R.string.set_wake_word, null, { xr.wakeWord }) { xr.wakeWord = it },
            flag(R.string.set_voice_ai, R.string.set_voice_ai_note, { xr.voiceAi }) { xr.voiceAi = it }
        )),
        Category(R.string.app_browser, listOf(
            flag(R.string.set_history, null, { xr.saveHistory }) { xr.saveHistory = it },
            flag(R.string.set_tabs, null, { xr.restoreTabs }) { xr.restoreTabs = it },
            flag(R.string.set_desktop, null, { xr.desktopSites }) { xr.desktopSites = it },
            flag(R.string.set_cookies, R.string.set_cookies_note, { xr.thirdPartyCookies }) { xr.thirdPartyCookies = it }
        )),
        Category(R.string.set_apps, listOf(
            link(R.string.native_open_setup, R.string.home_native_optional) { openNativeSetup() }
        )),
        Category(R.string.set_system, listOf(
            flag(R.string.set_heat, R.string.set_heat_note, { xr.adaptiveHeat }) { xr.adaptiveHeat = it },
            flag(R.string.set_crashes, R.string.set_crashes_note, { Crashes.isOn(this) }) { Crashes.setOn(this, it) },
            link(R.string.passthrough, null) { activity(PassthroughActivity::class.java) },
            link(R.string.learn_setup_again, null) {
                startActivity(Intent(this, OnboardingActivity::class.java).putExtra(OnboardingActivity.EXTRA_REVIEW, true))
            }
        ))
    )
}

/** Settings grouped by subject, with one search across all of them. */
fun MainActivity.settingsTab(page: LinearLayout) {
    page.heading(getString(R.string.tab_settings))
    lateinit var results: LinearLayout
    page.searchBox(getString(R.string.set_search), settingQuery) {
        settingQuery = it
        fillSettings(results)
    }
    results = page.group()
    fillSettings(results)
    val version = packageManager.getPackageInfo(packageName, 0).versionName
    page.body(getString(R.string.set_version, version.orEmpty()), size = 13f)
}

private fun MainActivity.fillSettings(into: LinearLayout) {
    into.removeAllViews()
    var shown = 0
    for (category in categories()) {
        val heading = getString(category.title)
        val matching = category.items.filter {
            TextSearch.matches(settingQuery, heading, getString(it.title), it.detail?.let(::getString).orEmpty())
        }
        if (matching.isEmpty()) continue
        shown += matching.size
        into.card {
            section(heading)
            matching.forEach { item -> item.add(this, getString(item.title), item.detail?.let(::getString)) }
        }
    }
    if (shown == 0) into.body(getString(R.string.set_nothing))
}
