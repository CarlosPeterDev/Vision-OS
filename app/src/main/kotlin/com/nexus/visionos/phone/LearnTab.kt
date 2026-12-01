package com.nexus.visionos.phone

import android.content.Intent
import android.view.View
import android.widget.LinearLayout
import com.nexus.visionos.MainActivity
import com.nexus.visionos.R
import com.nexus.visionos.xr.XrSettings
import com.nexus.visionos.xr.appTitle
import com.nexus.xr.AppKeys
import com.nexus.xr.AppType
import com.nexus.xr.Lesson
import com.nexus.xr.TextSearch
import com.nexus.xr.TutorialProgress

private class Topic(val title: Int, val body: Int)

/** Help is read by subject. [open] is the screen that goes with the subject, if there is one. */
private class Part(val title: Int, val topics: List<Topic>, val button: Int? = null, val open: (MainActivity.() -> Unit)? = null)

private val PARTS = listOf(
    Part(R.string.learn_part_controls, listOf(
        Topic(R.string.help_start_title, R.string.help_start),
        Topic(R.string.help_gestures_title, R.string.help_gestures),
        Topic(R.string.help_windows_title, R.string.help_windows),
        Topic(R.string.help_voice_title, R.string.help_voice)
    )),
    Part(R.string.learn_part_discover, listOf(
        Topic(R.string.help_possible_title, R.string.help_possible),
        Topic(R.string.help_browser_title, R.string.help_browser),
        Topic(R.string.help_entertainment_title, R.string.help_entertainment),
        Topic(R.string.help_productivity_title, R.string.help_productivity),
        Topic(R.string.help_personal_title, R.string.help_personal),
        Topic(R.string.news_title, R.string.news_body)
    )),
    Part(R.string.learn_part_shortcuts, listOf(Topic(R.string.help_shortcuts_title, R.string.help_shortcuts)),
        R.string.routines_title) { startActivity(Intent(this, ShortcutsActivity::class.java)) },
    Part(R.string.learn_part_native, listOf(Topic(R.string.help_native_title, R.string.help_native)),
        R.string.native_open_setup) { openNativeSetup() },
    Part(R.string.learn_part_trouble, listOf(Topic(R.string.help_trouble_title, R.string.help_trouble)))
)

/** Lessons and searchable help. */
fun MainActivity.learnTab(page: LinearLayout) {
    page.heading(getString(R.string.tab_learn))
    page.card {
        section(getString(R.string.learn_practise))
        val practised = TutorialProgress(XrSettings(this@learnTab).tutorialMastered).practised.size
        body(getString(R.string.learn_progress, practised, Lesson.entries.size))
        pill(getString(R.string.learn_tutorial), primary = true) { enterSpatial(open = AppType.TUTORIAL) }
        pill(getString(R.string.learn_hands)) { enterSpatial(open = AppType.PRACTICE) }
        pill(getString(R.string.learn_setup_again)) {
            startActivity(Intent(this@learnTab, OnboardingActivity::class.java).putExtra(OnboardingActivity.EXTRA_REVIEW, true))
        }
    }
    lateinit var results: LinearLayout
    page.searchBox(getString(R.string.learn_search), helpQuery) {
        helpQuery = it
        fillHelp(results)
    }
    results = page.group()
    fillHelp(results)
}

private fun MainActivity.fillHelp(into: LinearLayout): Unit = with(into) {
    removeAllViews()
    val query = helpQuery.trim()
    fun matching(topics: List<Pair<String, String>>) = topics.filter { (title, text) -> TextSearch.matches(query, title, text) }
    // The list of apps comes from the apps themselves, so it cannot fall out of date.
    val apps = AppKeys.LISTED.joinToString("\n") { "• " + appTitle(this@fillHelp, it) }
    var shown = 0
    PARTS.forEach { part ->
        var topics = part.topics.map { getString(it.title) to getString(it.body) }
        if (part.title == R.string.learn_part_discover) topics = topics + (getString(R.string.help_apps_title) to apps)
        val found = matching(topics)
        if (found.isEmpty()) return@forEach
        shown += found.size
        section(getString(part.title))
        found.forEach { (title, text) -> topic(this@fillHelp, title, text, query.isNotEmpty()) }
        val open = part.open
        if (query.isEmpty() && open != null && part.button != null) pill(getString(part.button)) { open() }
    }
    if (shown == 0) body(getString(R.string.learn_nothing))
}

private fun LinearLayout.topic(activity: MainActivity, title: String, text: String, searching: Boolean) {
    card {
        val details = context.text(text, 15f, PhoneColors.SOFT)
        val open = searching || title in activity.openTopics
        details.visibility = if (open) View.VISIBLE else View.GONE
        row(title, null, trailing = context.text("⌄", 20f, PhoneColors.SOFT)) {
            val show = details.visibility != View.VISIBLE
            details.visibility = if (show) View.VISIBLE else View.GONE
            if (show) activity.openTopics += title else activity.openTopics -= title
        }
        addView(details)
    }
}
