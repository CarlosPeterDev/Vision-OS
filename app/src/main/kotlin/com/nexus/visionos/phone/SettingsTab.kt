package com.nexus.visionos.phone

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.text.InputType
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import com.nexus.visionos.Crashes
import com.nexus.visionos.MainActivity
import com.nexus.visionos.PassthroughActivity
import com.nexus.visionos.R
import com.nexus.visionos.SettingsActivity
import com.nexus.visionos.VoiceActivity
import com.nexus.visionos.xr.BrowserData
import com.nexus.visionos.xr.Places
import com.nexus.visionos.xr.XrSettings
import com.nexus.visionos.xr.actionName
import com.nexus.visionos.xr.poseName
import com.nexus.visionos.xr.searchEngineName
import com.nexus.xr.HandPose
import com.nexus.xr.PoseAction
import com.nexus.xr.TextSearch
import kotlin.math.abs

/** [name] replaces the title where it is not a fixed string, such as a hand shape's name. */
private class Item(val title: Int, val detail: Int? = null, val name: String? = null, val add: LinearLayout.(String, String?) -> Unit)
private class Category(val title: Int, val items: List<Item>)

private fun MainActivity.flag(title: Int, detail: Int?, read: () -> Boolean, write: (Boolean) -> Unit) =
    Item(title, detail) { name, about -> toggle(name, about, read()) { write(it) } }

private fun MainActivity.link(title: Int, detail: Int?, open: () -> Unit) =
    Item(title, detail) { name, about -> row(name, about, trailing = context.text("›", 22f, PhoneColors.SOFT)) { open() } }

private fun MainActivity.choice(
    title: Int, names: () -> List<String>, selected: () -> Int, label: String? = null, pick: (Int) -> Unit
) =
    Item(title, name = label) { name, _ ->
        val options = names()
        row(name, options.getOrNull(selected())) {
            AlertDialog.Builder(this@choice).setTitle(name)
                .setSingleChoiceItems(options.toTypedArray(), selected()) { dialog, i -> pick(i); dialog.dismiss(); refresh() }
                .show()
        }
    }

/** A line of text kept as typed; saving it empty goes back to the usual value. */
private fun MainActivity.typed(title: Int, detail: Int?, lines: Int, read: () -> String, write: (String) -> Unit) =
    Item(title, detail) { name, about ->
        row(name, read().lineSequence().firstOrNull()?.takeIf { it.isNotBlank() } ?: about) {
            val box = EditText(this@typed).apply {
                setText(read())
                if (lines == 1) {
                    isSingleLine = true
                    inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                } else {
                    minLines = lines
                    gravity = Gravity.TOP or Gravity.START
                }
            }
            AlertDialog.Builder(this@typed).setTitle(name).apply { if (about != null) setMessage(about) }
                .setView(box)
                .setPositiveButton(R.string.set_save) { _, _ -> write(box.text.toString().trim().take(4000)); refresh() }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
        }
    }

/** Something that cannot be undone, so it is always asked about first. */
private fun MainActivity.erase(title: Int, detail: Int, action: () -> Unit) =
    Item(title, detail) { name, about ->
        row(name, about) {
            AlertDialog.Builder(this@erase).setTitle(name).setMessage(about)
                .setPositiveButton(name) { _, _ ->
                    action()
                    Toast.makeText(this@erase, R.string.cleared, Toast.LENGTH_SHORT).show()
                    refresh()
                }
                .setNegativeButton(android.R.string.cancel, null)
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
    val pointers = listOf(0.6f, 0.8f, 1f, 1.25f, 1.5f, 1.8f)
    val webSizes = listOf(70, 85, 100, 120, 140, 170, 200)
    // How closely finger and thumb must come together; letting go is a little wider.
    val pinches = listOf(0.33f, 0.30f, 0.27f, 0.23f, 0.19f)
    fun strings(id: Int) = resources.getStringArray(id).toList()
    fun activity(type: Class<*>) = startActivity(Intent(this, type))
    return listOf(
        Category(R.string.set_look, listOf(
            flag(R.string.set_camera_view, R.string.set_camera_view_note, { xr.passthrough }) { xr.passthrough = it },
            choice(R.string.set_place, { strings(R.array.scenes).take(Places.count(this)) }, { xr.scene }) { xr.scene = it },
            choice(R.string.set_dim, { strings(R.array.set_dim_levels) }, { nearest(dims, xr.dim) }) { xr.dim = dims[it] },
            choice(R.string.set_glass, { strings(R.array.glass_levels) }, { xr.quality }) { xr.quality = it },
            link(R.string.photo_place, R.string.set_photo_note) { pickPhotoPlace() },
            flag(R.string.walk_mode, R.string.walk_safety, { xr.walkTracking }) { xr.walkTracking = it },
            flag(R.string.occlusion, R.string.set_occlusion_note, { xr.occlusion }) { xr.occlusion = it }
        )),
        Category(R.string.section_headset, listOf(
            link(R.string.lens_title, R.string.lens_note) { activity(LensActivity::class.java) },
            choice(R.string.set_camera_turn, { (0..3).map { "${it * 90}°" } }, { xr.cameraTurns }) { xr.cameraTurns = it }
        )),
        Category(R.string.set_windows, listOf(
            choice(R.string.set_distance, { strings(R.array.set_distances) }, { nearest(distances, xr.windowDistance) }) { xr.windowDistance = distances[it] },
            choice(R.string.set_text_size, { textSizes.map { "${(it * 100).toInt()}%" } }, { nearest(textSizes, xr.textScale) }) { xr.textScale = textSizes[it] },
            flag(R.string.set_free_resize, null, { xr.freeResize }) { xr.freeResize = it },
            flag(R.string.keep_size, R.string.keep_size_note, { xr.keepApparentSize }) { xr.keepApparentSize = it },
            flag(R.string.reduce_motion, R.string.reduce_motion_note, { xr.reduceMotion }) { xr.reduceMotion = it },
            flag(R.string.set_restore, R.string.set_restore_note, { xr.restoreLayout }) { xr.restoreLayout = it },
            flag(R.string.set_status, null, { xr.showStatus }) { xr.showStatus = it },
            flag(R.string.dock_setting, R.string.set_dock_note, { xr.showDock }) { xr.showDock = it },
            choice(R.string.cursor_size, { pointers.map { "${(it * 100).toInt()}%" } }, { nearest(pointers, xr.cursorSize) }) {
                xr.cursorSize = pointers[it]
            }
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
            flag(R.string.set_air_input, null, { xr.airInput }) { xr.airInput = it },
            flag(R.string.swap_sides, R.string.set_swap_note, { xr.swapHandSides }) { xr.swapHandSides = it },
            choice(R.string.set_pinch, { strings(R.array.set_pinch_levels) }, { nearest(pinches, xr.pressRatio) }) {
                xr.pressRatio = pinches[it]
                xr.releaseRatio = pinches[it] + 0.15f
            }
        )),
        Category(R.string.pose_heading, HandPose.entries.map { pose ->
            choice(R.string.pose_heading, { PoseAction.entries.map { actionName(this, it) } },
                { xr.poseAction(pose).ordinal }, label = poseName(this, pose)) { xr.setPoseAction(pose, PoseAction.entries[it]) }
        }),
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
            flag(R.string.set_voice_ai, R.string.set_voice_ai_note, { xr.voiceAi }) { xr.voiceAi = it },
            choice(R.string.set_voice_language, { strings(R.array.voice_languages) }, { xr.voiceLanguage }) { xr.voiceLanguage = it },
            flag(R.string.conversation_mode, R.string.set_conversation_note, { xr.conversation }) { xr.conversation = it },
            typed(R.string.routines_title, R.string.routines_help, 5,
                { xr.routines.ifBlank { getString(R.string.routines_example) } }) { xr.routines = it }
        )),
        Category(R.string.app_browser, listOf(
            flag(R.string.set_history, null, { xr.saveHistory }) { xr.saveHistory = it },
            flag(R.string.set_tabs, null, { xr.restoreTabs }) { xr.restoreTabs = it },
            flag(R.string.set_desktop, null, { xr.desktopSites }) { xr.desktopSites = it },
            flag(R.string.set_cookies, R.string.set_cookies_note, { xr.thirdPartyCookies }) { xr.thirdPartyCookies = it },
            choice(R.string.set_search_engine, { (0..3).map(::searchEngineName) }, { xr.searchEngine }) { xr.searchEngine = it },
            choice(R.string.web_text_size, { webSizes.map { "$it%" } }, { nearest(webSizes, xr.webTextZoom) }) {
                xr.webTextZoom = webSizes[it]
            },
            typed(R.string.set_home_page, R.string.set_home_page_note, 1, { xr.homePage }) { xr.homePage = it }
        )),
        Category(R.string.set_apps, listOf(
            link(R.string.native_open_setup, R.string.home_native_optional) { openNativeSetup() },
            typed(R.string.set_weather_city, R.string.set_weather_note, 1, { xr.weatherCity }) { xr.weatherCity = it }
        )),
        Category(R.string.set_system, listOf(
            flag(R.string.set_heat, R.string.set_heat_note, { xr.adaptiveHeat }) { xr.adaptiveHeat = it },
            flag(R.string.set_crashes, R.string.set_crashes_note, { Crashes.isOn(this) }) { Crashes.setOn(this, it) },
            link(R.string.passthrough, null) { activity(PassthroughActivity::class.java) },
            link(R.string.learn_setup_again, null) {
                startActivity(Intent(this, OnboardingActivity::class.java).putExtra(OnboardingActivity.EXTRA_REVIEW, true))
            },
            flag(R.string.gpu_tracking, R.string.set_gpu_note, { xr.gpuTracking }) { xr.gpuTracking = it }
        )),
        Category(R.string.section_data, listOf(
            erase(R.string.clear_history, R.string.set_clear_history_note) { BrowserData.clearHistory(this) },
            erase(R.string.sign_out_all, R.string.set_sign_out_note) { BrowserData.clearAll(this) },
            erase(R.string.clear_words, R.string.set_clear_words_note) {
                getSharedPreferences("words", Context.MODE_PRIVATE).edit().clear().apply()
            },
            erase(R.string.reset_settings, R.string.set_reset_note) { xr.reset() }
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
            TextSearch.matches(settingQuery, heading, it.name ?: getString(it.title), it.detail?.let(::getString).orEmpty())
        }
        if (matching.isEmpty()) continue
        shown += matching.size
        into.card {
            section(heading)
            if (category.title == R.string.pose_heading) body(getString(R.string.pose_help), size = 13f)
            matching.forEach { item -> item.add(this, item.name ?: getString(item.title), item.detail?.let(::getString)) }
        }
    }
    if (shown == 0) into.body(getString(R.string.set_nothing))
}
