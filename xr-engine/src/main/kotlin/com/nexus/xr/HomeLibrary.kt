package com.nexus.xr

/** The rules behind the app list on Home inside the headset, and the status lines beside it. */

enum class LibraryShelf { ALL, FAVOURITES, RECENT, NEXUS, WEB, ANDROID }

enum class LibraryKind { NEXUS, WEB, ANDROID }

/** One thing Home can open. [key] is an [AppKeys] key; for a web page it is "w:" and the address. */
data class LibraryItem(val key: String, val name: String, val kind: LibraryKind) {
    /** Only apps can be favourites; a saved web page is already a bookmark. */
    val canBeFavourite get() = kind != LibraryKind.WEB
    val address get() = if (kind == LibraryKind.WEB) key.removePrefix("w:") else null

    companion object {
        fun web(title: String, address: String) = LibraryItem("w:$address", title.ifBlank { address }, LibraryKind.WEB)
    }
}

object HomeLibrary {
    /**
     * What one shelf shows. Favourites and recent apps keep their own order, and one that is gone
     * (an uninstalled app) is left out. ALL puts favourites first and keeps the rest as given.
     */
    fun show(
        shelf: LibraryShelf, query: String, items: List<LibraryItem>,
        favourites: List<String>, recent: List<String>
    ): List<LibraryItem> {
        val byKey = items.associateBy { it.key }
        val chosen = when (shelf) {
            LibraryShelf.ALL -> favourites.mapNotNull { byKey[it] } + items.filter { it.key !in favourites }
            LibraryShelf.FAVOURITES -> favourites.mapNotNull { byKey[it] }
            LibraryShelf.RECENT -> recent.mapNotNull { byKey[it] }
            LibraryShelf.NEXUS -> items.filter { it.kind == LibraryKind.NEXUS }
            LibraryShelf.WEB -> items.filter { it.kind == LibraryKind.WEB }
            LibraryShelf.ANDROID -> items.filter { it.kind == LibraryKind.ANDROID }
        }
        return chosen.filter { TextSearch.matches(query, it.name, it.address.orEmpty()) }
    }
}

/** What is using the microphone right now, as Control Center reports it. */
enum class MicUse {
    NOT_ALLOWED, OFF, VOICE_CONTROL, DICTATION, ASSISTANT, TEST;

    companion object {
        fun of(allowed: Boolean, voiceControl: Boolean, dictation: Boolean, assistant: Boolean, test: Boolean) = when {
            !allowed -> NOT_ALLOWED
            test -> TEST
            dictation -> DICTATION
            voiceControl -> VOICE_CONTROL
            assistant -> ASSISTANT
            else -> OFF
        }
    }
}

/** An action that must be asked for twice in a short time, so one stray pinch does nothing. */
class SecondPress(private val windowMs: Long = 4000) {
    private var askedAt: Long? = null

    fun armed(now: Long) = askedAt?.let { now - it in 0 until windowMs } == true

    /** True when this press carries the action out. */
    fun press(now: Long): Boolean {
        if (armed(now)) { askedAt = null; return true }
        askedAt = now
        return false
    }
}
