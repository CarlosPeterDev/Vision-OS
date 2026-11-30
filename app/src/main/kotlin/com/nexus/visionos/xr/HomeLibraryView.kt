package com.nexus.visionos.xr

import android.content.Context
import android.graphics.drawable.Drawable
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.widget.LinearLayout
import com.nexus.visionos.R
import com.nexus.visionos.nativeapps.AppIcons
import com.nexus.visionos.nativeapps.InstalledApp
import com.nexus.visionos.nativeapps.NativeLink
import com.nexus.visionos.nativeapps.installedApps
import com.nexus.visionos.phone.PhonePrefs
import com.nexus.xr.AppKeys
import com.nexus.xr.AppType
import com.nexus.xr.HomeLibrary
import com.nexus.xr.LibraryItem
import com.nexus.xr.LibraryKind
import com.nexus.xr.LibraryShelf
import com.nexus.xr.NativeState

private const val ACTIVE = 0x5AB0FF
private const val MAX_ROWS = 80

private val SHELVES = listOf(
    LibraryShelf.ALL to R.string.shelf_all, LibraryShelf.FAVOURITES to R.string.apps_favourites,
    LibraryShelf.RECENT to R.string.shelf_recent, LibraryShelf.NEXUS to R.string.shelf_nexus,
    LibraryShelf.WEB to R.string.shelf_web, LibraryShelf.ANDROID to R.string.shelf_android
)

/** The places to be in: the camera view, each virtual place, and the user's own 360° photo. */
internal fun LinearLayout.placeRows(shell: Shell, changed: () -> Unit) {
    val settings = shell.settings
    val names = context.resources.getStringArray(R.array.scenes).take(Places.count(context))
    val choices = listOf(context.getString(R.string.env_camera) to -1) + names.mapIndexed { index, name -> name to index }
    for (pair in choices.chunked(2)) {
        row(height = context.px(46)) {
            for ((name, scene) in pair) {
                val chosen = if (scene < 0) settings.passthrough else !settings.passthrough && settings.scene == scene
                key(if (chosen) "● $name" else name, tint = if (chosen) ACTIVE else 0xFFFFFF) {
                    settings.passthrough = scene < 0
                    if (scene >= 0) settings.scene = scene
                    shell.settingsChanged()
                    changed()
                }
            }
        }
    }
    row(height = context.px(46)) { key(context.getString(R.string.photo_place)) { shell.pickPhotoPlace() } }
}

/**
 * Everything Home can open, with search, favourites and recent apps. Favourites and recent apps are
 * the same ones the phone screens show.
 */
internal class LibraryPanel(private val context: Context, private val shell: Shell, close: () -> Unit) {
    private val phone = PhonePrefs(context)
    private val installed: List<InstalledApp> by lazy { installedApps(context) }
    private var shelf = LibraryShelf.ALL
    private var places = false
    /** True while the list has a row that opens another company's app. */
    var showsPhoneApps = false
        private set
    private var state: NativeState? = null
    private var triedConnect = false
    private lateinit var list: LinearLayout
    private lateinit var chips: LinearLayout
    private val search = editor(context).apply { isSingleLine = true; hint = context.getString(R.string.apps_search) }
    val view: View

    init {
        search.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { places = false; fill() }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
        view = context.vertical {
            row(height = context.px(48)) {
                iconKey(R.drawable.ic_ui_back) { close() }.also { it.contentDescription = context.getString(R.string.library_back) }
                addView(search, LinearLayout.LayoutParams(0, -1, 5f))
                iconKey(R.drawable.ic_ui_keyboard) { search.requestFocus(); shell.open(AppType.KEYBOARD) }
                    .also { it.contentDescription = context.getString(R.string.app_keyboard) }
                iconKey(R.drawable.ic_ui_mic) { search.requestFocus(); shell.dictate() }
                    .also { it.contentDescription = context.getString(R.string.library_speak) }
            }
            chips = row(height = context.px(42)) {}
            scrollingArea { list = this }
            row(height = context.px(42)) {
                key(context.getString(R.string.library_places)) { places = !places; fill() }
                key(context.getString(R.string.app_center)) { shell.open(AppType.CENTER) }
                key(context.getString(R.string.app_controls)) { shell.open(AppType.SETTINGS) }
                key(context.getString(R.string.library_tips)) { shell.open(AppType.TUTORIAL) }
            }
        }
    }

    /** Called each time the list comes on screen, since apps and bookmarks may have changed. */
    fun show() {
        places = false
        state = NativeLink.state(context)
        fill()
    }

    /** Follows the Android apps connection while the list is on screen. */
    fun refresh() {
        val now = NativeLink.state(context)
        // Once paired, looking at the list is enough to connect.
        if (now == NativeState.CONNECT && !triedConnect) {
            triedConnect = true
            NativeLink.connect(context) {}
        }
        if (now != state) { state = now; if (!places) fill() }
    }

    private fun items(): List<LibraryItem> {
        val builtIn = AppKeys.LISTED.filter { it in APP_INFO }
            .map { LibraryItem(AppKeys.builtIn(it), appTitle(context, it), LibraryKind.NEXUS) }
        val web = Bookmarks(context).all().map { (title, address) -> LibraryItem.web(title, address) }
        val android = installed.map { LibraryItem(AppKeys.android(it.packageName), it.label, LibraryKind.ANDROID) }
        return builtIn + web + android
    }

    private fun kindName(item: LibraryItem) = context.getString(
        when (item.kind) {
            LibraryKind.NEXUS -> R.string.shelf_nexus
            LibraryKind.WEB -> R.string.library_web_page
            // Another company's app: say plainly when it cannot open in a window yet.
            LibraryKind.ANDROID -> when (state) {
                NativeState.READY -> R.string.apps_android_label
                NativeState.OLD_ANDROID -> R.string.library_android_old
                else -> R.string.library_android_setup
            }
        }
    )

    private fun iconFor(item: LibraryItem): Drawable? {
        val size = context.px(30)
        val packageName = AppKeys.packageOf(item.key)
        if (packageName != null) {
            return AppIcons.of(context, packageName, size, installed.firstOrNull { it.packageName == packageName }?.icon)
        }
        val type = if (item.address != null) AppType.BROWSER else AppKeys.appOf(item.key)
        val info = APP_INFO[type] ?: return null
        return context.discIcon(info.icon, info.colours, size)
    }

    private fun open(item: LibraryItem) {
        val address = item.address
        val packageName = AppKeys.packageOf(item.key)
        when {
            address != null -> shell.openUrl(address)
            packageName != null -> if (state == NativeState.READY) shell.openNative(packageName) else shell.openNativeSetup()
            else -> AppKeys.appOf(item.key)?.let(shell::open)
        }
    }

    private fun fill() {
        chips.removeAllViews()
        for ((which, name) in SHELVES) {
            val chosen = !places && which == shelf
            chips.key(context.getString(name), tint = if (chosen) ACTIVE else 0xFFFFFF) { shelf = which; places = false; fill() }
                .also { it.textSize = 12f; it.isSelected = chosen }
        }
        list.removeAllViews()
        showsPhoneApps = false
        if (places) { list.placeRows(shell) { fill() }; return }
        if (shelf == LibraryShelf.ANDROID && state != NativeState.READY) {
            list.text(context.getString(R.string.native_library_setup), 13f)
            list.row(height = context.px(46)) { key(context.getString(R.string.native_open_setup), tint = ACTIVE) { shell.openNativeSetup() } }
        }
        val favourites = phone.favourites
        val found = HomeLibrary.show(shelf, search.text.toString().trim(), items(), favourites, phone.recent)
        Log.i("NexusXR", "Library shelf $shelf lists ${found.size}")
        if (found.isEmpty()) list.text(
            context.getString(
                when {
                    search.text.isNotBlank() -> R.string.apps_no_match
                    shelf == LibraryShelf.FAVOURITES -> R.string.library_no_favourites
                    shelf == LibraryShelf.RECENT -> R.string.library_no_recent
                    shelf == LibraryShelf.WEB -> R.string.no_bookmarks
                    else -> R.string.apps_no_match
                }
            ), 13f
        )
        for (item in found.take(MAX_ROWS)) {
            list.row(height = context.px(50)) {
                key(item.name + "\n" + kindName(item), weight = 6f) { open(item) }.also {
                    it.textSize = 13f
                    it.leadingIcon(iconFor(item))
                    if (item.kind == LibraryKind.ANDROID) { it.tag = HAND_ONLY; showsPhoneApps = true }
                }
                if (item.canBeFavourite) {
                    val starred = item.key in favourites
                    key(if (starred) "★" else "☆") { phone.toggleFavourite(item.key); fill() }.also {
                        it.textSize = 18f
                        it.contentDescription = context.getString(
                            if (starred) R.string.apps_unfavourite else R.string.apps_favourite, item.name
                        )
                    }
                }
            }
        }
        if (found.size > MAX_ROWS) list.text(context.getString(R.string.apps_more, found.size - MAX_ROWS), 12f)
    }
}
