package com.nexus.visionos.phone

import android.content.Context
import com.nexus.xr.AppKeys
import com.nexus.xr.Onboarding

/** What the phone screens remember. It stays on the phone. */
class PhonePrefs(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("phone", Context.MODE_PRIVATE)

    fun onboarding() = Onboarding(prefs.getString("onboarding", "") ?: "")
    fun save(setup: Onboarding) {
        prefs.edit().putString("onboarding", setup.encode()).apply()
        // Someone who has just finished setup has nothing "new" to catch up on.
        if (setup.finished && !prefs.contains("newsSeen")) newsSeen = WhatsNew.REVISION
    }

    /** The last "What's New" the user has dismissed. */
    var newsSeen: Int
        get() = prefs.getInt("newsSeen", 0)
        set(v) = prefs.edit().putInt("newsSeen", v).apply()

    /** Which tip the Home tab shows. */
    var tip: Int
        get() = prefs.getInt("tip", 0)
        set(v) = prefs.edit().putInt("tip", v).apply()

    var recent: List<String>
        get() = AppKeys.decode(prefs.getString("recent", "") ?: "")
        private set(v) = prefs.edit().putString("recent", AppKeys.encode(v)).apply()

    var favourites: List<String>
        get() = AppKeys.decode(prefs.getString("favourites", "") ?: "")
        private set(v) = prefs.edit().putString("favourites", AppKeys.encode(v)).apply()

    fun used(key: String) { recent = AppKeys.remember(recent, key) }
    fun toggleFavourite(key: String) { favourites = AppKeys.toggle(favourites, key) }
}
