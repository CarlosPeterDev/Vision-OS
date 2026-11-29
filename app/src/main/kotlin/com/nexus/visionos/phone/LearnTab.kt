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

private val TOPICS = listOf(
    Topic(R.string.help_start_title, R.string.help_start),
    Topic(R.string.help_possible_title, R.string.help_possible),
    Topic(R.string.help_gestures_title, R.string.help_gestures),
    Topic(R.string.help_windows_title, R.string.help_windows),
    Topic(R.string.help_voice_title, R.string.help_voice),
    Topic(R.string.help_shortcuts_title, R.string.help_shortcuts),
    Topic(R.string.help_native_title, R.string.help_native),
    Topic(R.string.help_browser_title, R.string.help_browser),
    Topic(R.string.help_entertainment_title, R.string.help_entertainment),
    Topic(R.string.help_productivity_title, R.string.help_productivity),
    Topic(R.string.help_trouble_title, R.string.help_trouble),
    Topic(R.string.news_title, R.string.news_body)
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
    // The list of apps comes from the apps themselves, so it cannot fall out of date.
    val apps = AppKeys.LISTED.joinToString("\n") { "• " + appTitle(this@fillHelp, it) }
    val all = TOPICS.map { getString(it.title) to getString(it.body) } + (getString(R.string.help_apps_title) to apps)
    val found = all.filter { (title, text) -> TextSearch.matches(query, title, text) }
    if (found.isEmpty()) body(getString(R.string.learn_nothing))
    found.forEach { (title, text) ->
        card {
            val details = context.text(text, 15f, PhoneColors.SOFT)
            val open = query.isNotEmpty() || title in openTopics
            details.visibility = if (open) View.VISIBLE else View.GONE
            row(title, null, trailing = context.text("⌄", 20f, PhoneColors.SOFT)) {
                val show = details.visibility != View.VISIBLE
                details.visibility = if (show) View.VISIBLE else View.GONE
                if (show) openTopics += title else openTopics -= title
            }
            addView(details)
        }
    }
}
