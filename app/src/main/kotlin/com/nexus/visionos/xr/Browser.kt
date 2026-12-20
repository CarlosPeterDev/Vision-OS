package com.nexus.visionos.xr

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.view.KeyEvent
import android.view.View
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.LinearLayout
import com.nexus.visionos.R
import com.nexus.xr.Act
import org.json.JSONArray
import org.json.JSONObject

private const val MAX_TABS = 4
private const val MAX_HISTORY = 200
private const val MAX_DOWNLOADS = 30
/** Links that belong to another app on the phone. Anything else that is not https is ignored. */
private val PHONE_SCHEMES = setOf("mailto", "tel", "geo")
private const val DESKTOP_MARK = "(X11; Linux x86_64)"

private val SEARCH_ENGINES = listOf(
    "Google" to "https://www.google.com/search?q=",
    "DuckDuckGo" to "https://duckduckgo.com/?q=",
    "Bing" to "https://www.bing.com/search?q=",
    "Brave" to "https://search.brave.com/search?q="
)
private val ENGINE_HOMES = listOf("https://www.google.com", "https://duckduckgo.com", "https://www.bing.com", "https://search.brave.com")

fun searchUrl(index: Int, query: String) = SEARCH_ENGINES[index.coerceIn(SEARCH_ENGINES.indices)].second + Uri.encode(query)

fun searchEngineName(index: Int) = SEARCH_ENGINES[index.coerceIn(SEARCH_ENGINES.indices)].first

/** What the browser keeps on this phone between launches, apart from the web engine's own storage. */
object BrowserData {
    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences("browser", Context.MODE_PRIVATE)

    internal fun pairs(context: Context, key: String): List<Pair<String, String>> = runCatching {
        val list = JSONArray(prefs(context).getString(key, "[]"))
        (0 until list.length()).map { list.getJSONObject(it).let { item -> item.getString("title") to item.getString("url") } }
    }.getOrDefault(emptyList())

    private fun save(context: Context, key: String, items: List<Pair<String, String>>) {
        val array = JSONArray()
        items.forEach { array.put(JSONObject().put("title", it.first).put("url", it.second)) }
        prefs(context).edit().putString(key, array.toString()).apply()
    }

    internal fun visited(context: Context, title: String, url: String) =
        save(context, "history", (listOf(title to url) + pairs(context, "history").filter { it.second != url }).take(MAX_HISTORY))

    private fun removeItem(context: Context, key: String, url: String) = save(context, key, pairs(context, key).filter { it.second != url })

    internal fun forgetVisit(context: Context, url: String) = removeItem(context, "history", url)

    /** The files this browser asked the phone to download, newest first: the name and the phone's own number for it. */
    internal fun downloads(context: Context): List<Pair<String, Long>> =
        pairs(context, "downloads").mapNotNull { (name, id) -> id.toLongOrNull()?.let { name to it } }

    internal fun downloadStarted(context: Context, name: String, id: Long) =
        save(context, "downloads", (listOf(name to id.toString()) + pairs(context, "downloads")).take(MAX_DOWNLOADS))

    /** Takes a line off the list. The file itself stays on the phone. */
    internal fun forgetDownload(context: Context, id: Long) = removeItem(context, "downloads", id.toString())

    internal fun openTabs(context: Context) = pairs(context, "tabs").map { it.second }
    internal fun saveTabs(context: Context, urls: List<String>) = save(context, "tabs", urls.map { "" to it })

    fun clearHistory(context: Context) = prefs(context).edit().remove("history").remove("tabs").apply()

    /** Signs out of every website and forgets what they stored. Bookmarks are kept. */
    fun clearAll(context: Context) {
        clearHistory(context)
        CookieManager.getInstance().apply { removeAllCookies(null); flush() }
        WebStorage.getInstance().deleteAllData()
        WebView(context.applicationContext).apply { clearCache(true); clearFormData(); destroy() }
    }
}

internal class Bookmarks(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("bookmarks", Context.MODE_PRIVATE)
    fun all(): List<Pair<String, String>> = runCatching {
        val list = JSONArray(prefs.getString("list", "[]"))
        (0 until list.length()).map { list.getJSONObject(it).let { item -> item.getString("title") to item.getString("url") } }
    }.getOrDefault(emptyList())

    fun contains(url: String) = all().any { it.second == url }

    fun toggle(title: String, url: String) {
        val next = if (contains(url)) all().filter { it.second != url } else (listOf(title to url) + all()).take(100)
        val array = JSONArray()
        next.forEach { array.put(JSONObject().put("title", it.first).put("url", it.second)) }
        prefs.edit().putString("list", array.toString()).apply()
    }
}

/** Script that sets every media element on the page to [level] of the volume the page chose. */
internal fun duckScript(level: Float): String =
    "(function(l){window.__nexusDuck=l;function a(e){if(e.__nv===undefined)e.__nv=e.volume;e.volume=Math.max(0,Math.min(1,e.__nv*window.__nexusDuck))}" +
        "document.querySelectorAll('video,audio').forEach(a);" +
        "if(!window.__nexusDuckOn){window.__nexusDuckOn=true;document.addEventListener('play',function(ev){if(ev.target&&ev.target.volume!==undefined)a(ev.target)},true)}})($level)"

/** A small tabbed browser. Web content gets no device permissions and no access to files. */
@SuppressLint("SetJavaScriptEnabled")
internal fun browser(context: Context, shell: Shell): SpatialApp {
    val bookmarks = Bookmarks(context)
    val tabs = mutableListOf<WebView>()
    // Web video and audio are played quieter while the microphone listens.
    MediaDuck.onChange { level -> tabs.toList().forEach { tab -> tab.post { tab.evaluateJavascript(duckScript(level), null) } } }
    var current = 0
    val address = editor(context).apply { isSingleLine = true; hint = context.getString(R.string.address_hint) }
    val pages = FrameLayout(context)
    lateinit var strip: LinearLayout
    lateinit var notice: LinearLayout
    lateinit var starButton: View
    val web = { tabs[current] }
    val tabKeys = mutableListOf<android.widget.Button>()
    lateinit var loading: android.widget.ProgressBar
    lateinit var tools: LinearLayout
    lateinit var findBar: LinearLayout
    lateinit var findCount: android.widget.TextView
    val findBox = editor(context).apply { isSingleLine = true; hint = context.getString(R.string.find_hint) }
    /** True while a question that only a hand may answer is on screen. */
    var asking = false

    // A page's full screen video (HTML fullscreen) covers the browser inside its own window.
    lateinit var chrome: View
    val stage = FrameLayout(context).apply { setBackgroundColor(android.graphics.Color.BLACK); visibility = View.GONE }
    var fullscreen: WebChromeClient.CustomViewCallback? = null

    /** Safe to call at any time. [tellPage] is false when the page itself asked to leave. */
    fun leaveFullscreen(tellPage: Boolean = true): Boolean {
        val callback = fullscreen ?: return false
        // Cleared first: telling the page may call back into onHideCustomView.
        fullscreen = null
        stage.removeAllViews()
        stage.visibility = View.GONE
        chrome.visibility = View.VISIBLE
        if (tellPage) callback.onCustomViewHidden()
        return true
    }

    fun enterFullscreen(video: View, callback: WebChromeClient.CustomViewCallback) {
        if (fullscreen != null) return callback.onCustomViewHidden()
        fullscreen = callback
        stage.addView(video, FrameLayout.LayoutParams(-1, -1, android.view.Gravity.CENTER))
        val exit = android.widget.Button(context).apply {
            text = context.getString(R.string.exit_fullscreen)
            isAllCaps = false
            setTextColor(-1)
            background = glassStates(0xFFFFFF, radius = context.px(18).toFloat())
            setOnClickListener { leaveFullscreen() }
        }
        // The second button makes the whole window a wide cinema screen in front of the person.
        val cinema = android.widget.Button(context).apply {
            text = context.getString(R.string.cinema_button)
            isAllCaps = false
            setTextColor(-1)
            background = glassStates(0xFFFFFF, radius = context.px(18).toFloat())
            setOnClickListener { shell.toggleCinema() }
        }
        val buttons = LinearLayout(context).apply {
            addView(cinema, LinearLayout.LayoutParams(-2, context.px(40)).apply { marginEnd = context.px(8) })
            addView(exit, LinearLayout.LayoutParams(-2, context.px(40)))
        }
        stage.addView(buttons, FrameLayout.LayoutParams(-2, -2, android.view.Gravity.TOP or android.view.Gravity.END))
        // Kept attached while hidden, so the page and its playback carry on.
        chrome.visibility = View.INVISIBLE
        stage.visibility = View.VISIBLE
    }

    fun refreshStar() {
        val saved = bookmarks.contains(web().url.orEmpty())
        starButton.alpha = if (saved) 1f else 0.55f
        starButton.isSelected = saved
    }

    fun tabLabel(i: Int) = tabs.getOrNull(i)?.title?.trim()?.takeIf { it.isNotEmpty() }
        ?.let { if (it.length > 14) it.take(13) + "…" else it } ?: context.getString(R.string.tab_number, i + 1)

    fun showProgress(percent: Int) {
        loading.progress = percent
        loading.visibility = if (percent in 1..99) View.VISIBLE else View.INVISIBLE
    }

    fun closeFind(): Boolean {
        if (findBar.visibility != View.VISIBLE) return false
        findBar.visibility = View.GONE
        findBox.setText("")
        findBox.clearFocus()
        tabs.forEach { it.clearMatches() }
        return true
    }

    fun openFind(words: String) {
        leaveFullscreen()
        findBar.visibility = View.VISIBLE
        if (words.isEmpty()) findBox.requestFocus()
        // Setting the text runs the search.
        findBox.setText(words)
        findBox.setSelection(findBox.text.length)
    }

    fun findStep(forward: Boolean): Boolean {
        if (findBar.visibility != View.VISIBLE || findBox.text.isEmpty()) return false
        web().findNext(forward)
        return true
    }

    fun go(input: String) {
        val text = input.trim()
        if (text.isEmpty()) return
        leaveFullscreen()
        val url = when {
            text.startsWith("https://") -> text
            text.startsWith("http://") -> "https://" + text.removePrefix("http://")
            '.' in text && ' ' !in text -> "https://$text"
            else -> SEARCH_ENGINES[shell.settings.searchEngine].second + Uri.encode(text)
        }
        asking = false
        notice.visibility = View.GONE
        web().loadUrl(url)
        web().requestFocus()
    }

    /** A bar inside the window that asks before anything is saved to the phone. */
    fun ask(message: String, confirm: Int, action: (() -> Unit)?) {
        notice.removeAllViews()
        asking = action != null
        notice.text(message, 13f).apply { maxLines = 2; layoutParams = LinearLayout.LayoutParams(0, -2, 3f) }
        if (action != null) notice.key(context.getString(confirm), 1.2f, 0x5AB0FF) {
            asking = false; notice.visibility = View.GONE; action()
        }.tag = HAND_ONLY
        notice.key(context.getString(R.string.dismiss), 1f) { asking = false; notice.visibility = View.GONE }
        notice.visibility = View.VISIBLE
    }

    fun download(url: String, agent: String, disposition: String?, mime: String?) {
        val uri = Uri.parse(url)
        if (uri.scheme != "https") return ask(context.getString(R.string.download_unsupported), 0, null)
        val name = URLUtil.guessFileName(url, disposition, mime).replace(Regex("[\\\\/:*?\"<>|]"), "_").take(120)
        ask(context.getString(R.string.download_question, name, uri.host.orEmpty()), R.string.download) {
            val queued = runCatching {
                val request = DownloadManager.Request(uri)
                    .setTitle(name)
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name)
                    .addRequestHeader("User-Agent", agent)
                CookieManager.getInstance().getCookie(url)?.let { request.addRequestHeader("Cookie", it) }
                val id = context.applicationContext.getSystemService(DownloadManager::class.java).enqueue(request)
                BrowserData.downloadStarted(context, name, id)
            }.isSuccess
            ask(context.getString(if (queued) R.string.download_started else R.string.download_failed), 0, null)
        }
    }

    /** An email, phone or map link: the person is asked before the phone's own app opens it. */
    fun offerPhoneLink(link: Uri) {
        val shown = link.toString().take(90)
        ask(context.getString(R.string.external_link_question, shown), R.string.external_link_open) {
            // A phone number only fills in the dialler; nothing is sent or called by itself.
            val action = if (link.scheme == "tel") android.content.Intent.ACTION_DIAL else android.content.Intent.ACTION_VIEW
            val opened = runCatching {
                shell.activity.startActivity(android.content.Intent(action, link).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
            }.isSuccess
            if (!opened) ask(context.getString(R.string.external_link_none), 0, null)
        }
    }

    /** Switches between asking sites for their phone pages and their desktop pages. */
    fun applyAgent(view: WebView) {
        val usual = android.webkit.WebSettings.getDefaultUserAgent(context)
        view.settings.userAgentString = if (shell.settings.desktopSites) {
            // The same engine name without the mobile markers, which asks sites for their desktop pages.
            usual.replace(Regex("\\(Linux; Android[^)]*\\)"), DESKTOP_MARK).replace(" Mobile ", " ")
        } else usual
    }

    fun home() = shell.settings.homePage.ifBlank { ENGINE_HOMES[shell.settings.searchEngine] }

    /** Cookies keep the user signed in; they are written to storage right away. */
    fun persist() {
        CookieManager.getInstance().flush()
        if (shell.settings.restoreTabs) {
            BrowserData.saveTabs(context, tabs.mapNotNull { it.url?.takeIf { url -> url.startsWith("https://") } })
        }
    }

    fun newWeb() = WebView(context).also { view ->
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(view, shell.settings.thirdPartyCookies)
        view.settings.apply {
            textZoom = shell.settings.webTextZoom
            useWideViewPort = true
            loadWithOverviewMode = true
            builtInZoomControls = true
            displayZoomControls = false
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            setGeolocationEnabled(false)
        }
        applyAgent(view)
        view.setFindListener { active, count, done ->
            if (done && view === web() && findBar.visibility == View.VISIBLE) {
                findCount.text = if (count == 0) context.getString(R.string.find_none) else "${active + 1} / $count"
            }
        }
        view.webViewClient = object : WebViewClient() {
            // Only web pages stay inside the browser; app links and other schemes are ignored.
            // A phone link is offered only for a tap on the page in front, and intent: links never are.
            override fun shouldOverrideUrlLoading(v: WebView, request: WebResourceRequest): Boolean {
                val scheme = request.url.scheme
                if (scheme == "https") return false
                if (scheme in PHONE_SCHEMES && v === web() && request.isForMainFrame && request.hasGesture()) offerPhoneLink(request.url)
                return true
            }
            override fun onPageFinished(v: WebView, url: String) {
                if (v === web()) { if (!address.hasFocus()) address.setText(url); refreshStar() }
                if (shell.settings.saveHistory && url.startsWith("https://")) BrowserData.visited(context, v.title.orEmpty(), url)
                v.evaluateJavascript(duckScript(MediaDuck.level), null)
                persist()
            }
        }
        view.webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(request: PermissionRequest) = request.deny()
            override fun onProgressChanged(v: WebView, newProgress: Int) { if (v === web()) showProgress(newProgress) }
            override fun onReceivedTitle(v: WebView, title: String?) {
                val i = tabs.indexOf(v)
                tabKeys.getOrNull(i)?.text = tabLabel(i)
            }
            override fun onShowCustomView(video: View, callback: CustomViewCallback) {
                // A tab in the background may not take over the window.
                if (view === web()) enterFullscreen(video, callback) else callback.onCustomViewHidden()
            }
            override fun onHideCustomView() { leaveFullscreen(tellPage = false) }
        }
        view.setDownloadListener { url, agent, disposition, mime, _ -> download(url, agent, disposition, mime) }
    }

    fun show(index: Int) {
        leaveFullscreen()
        closeFind()
        current = index
        pages.removeAllViews()
        pages.addView(web(), FrameLayout.LayoutParams(-1, -1))
        address.setText(web().url.orEmpty())
        refreshStar()
        showProgress(web().progress)
        strip.removeAllViews()
        tabKeys.clear()
        tabs.indices.forEach { i ->
            tabKeys += strip.key(tabLabel(i), 1.3f, if (i == current) 0x7FC4FF else 0xFFFFFF) { show(i) }.apply {
                textSize = 13f
                maxLines = 1
            }
        }
        if (tabs.size < MAX_TABS) strip.iconKey(R.drawable.ic_ui_nearer) {
            tabs += newWeb()
            show(tabs.lastIndex)
            go(home())
        }
        if (tabs.size > 1) strip.iconKey(R.drawable.ic_ui_close) {
            leaveFullscreen()
            val old = tabs.removeAt(current)
            pages.removeView(old)
            old.destroy()
            show(current.coerceAtMost(tabs.lastIndex))
            persist()
        }
    }

    fun showPage() { pages.removeAllViews(); pages.addView(web(), FrameLayout.LayoutParams(-1, -1)) }

    fun showPanel(build: LinearLayout.() -> Unit) {
        leaveFullscreen()
        closeFind()
        showPage()
        val list = context.scrolling {
            key(context.getString(R.string.dismiss), tint = 0x5AB0FF) { showPage() }
            build()
        }
        list.background = LiquidGlass(0x101520, 0xE8, 0x66, context.px(18).toFloat())
        pages.addView(list, FrameLayout.LayoutParams(-1, -1))
    }

    /** One saved line: the whole row opens it, and the small button, which only a hand can press, removes it. */
    fun LinearLayout.entry(label: String, open: () -> Unit, remove: () -> Unit) = row(height = context.px(52)) {
        layoutDirection = View.LAYOUT_DIRECTION_LTR
        key(label, 6f) { open() }
        iconKey(R.drawable.ic_ui_close, weight = 1f) { remove() }.apply {
            tag = HAND_ONLY
            contentDescription = context.getString(R.string.remove_entry)
        }
    }

    fun showList(load: () -> List<Pair<String, String>>, empty: Int, remove: (title: String, url: String) -> Unit) {
        val saved = load()
        if (saved.isEmpty()) {
            showPage()
            return ask(context.getString(empty), 0, null)
        }
        showPanel {
            saved.forEach { (title, url) ->
                entry(title.ifBlank { url }, { showPage(); go(url) }) {
                    remove(title, url)
                    refreshStar()
                    showList(load, empty, remove)
                }
            }
        }
    }

    fun showBookmarks() = showList({ bookmarks.all() }, R.string.no_bookmarks) { title, url -> bookmarks.toggle(title, url) }

    fun showHistory() = showList({ BrowserData.pairs(context, "history") }, R.string.no_history) { _, url ->
        BrowserData.forgetVisit(context, url)
    }

    fun downloadState(id: Long): Int {
        val manager = context.applicationContext.getSystemService(DownloadManager::class.java)
        return runCatching {
            manager.query(DownloadManager.Query().setFilterById(id)).use { found ->
                if (!found.moveToFirst()) R.string.download_gone
                else when (found.getInt(found.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))) {
                    DownloadManager.STATUS_SUCCESSFUL -> R.string.download_done
                    DownloadManager.STATUS_FAILED -> R.string.download_failed_short
                    else -> R.string.download_running
                }
            }
        }.getOrDefault(R.string.download_gone)
    }

    fun showDownloads() {
        val saved = BrowserData.downloads(context)
        if (saved.isEmpty()) {
            showPage()
            return ask(context.getString(R.string.no_downloads), 0, null)
        }
        showPanel {
            text(context.getString(R.string.downloads_note), 12f)
            saved.forEach { (name, id) ->
                // Pressing a line reads its state again.
                entry(name + " · " + context.getString(downloadState(id)), { showDownloads() }) {
                    BrowserData.forgetDownload(context, id)
                    showDownloads()
                }
            }
        }
    }

    fun toggleDesktop() {
        shell.settings.desktopSites = !shell.settings.desktopSites
        tabs.forEach { applyAgent(it) }
        web().reload()
        ask(context.getString(if (shell.settings.desktopSites) R.string.desktop_on else R.string.desktop_off), 0, null)
    }

    fun spoken(act: Act): Boolean {
        // "Back" first closes a full screen video; any other browser command closes it and carries on.
        if (leaveFullscreen() && act == Act.BACK) return true
        if (act == Act.BACK && closeFind()) return true
        when (act) {
            Act.BACK -> { if (!web().canGoBack()) return false; web().goBack() }
            Act.FORWARD -> { if (!web().canGoForward()) return false; web().goForward() }
            Act.RELOAD -> web().reload()
            Act.STOP_LOADING -> web().stopLoading()
            Act.NEW_TAB -> {
                if (tabs.size >= MAX_TABS) return false
                tabs += newWeb(); show(tabs.lastIndex); go(home())
            }
            Act.CLOSE_TAB -> {
                if (tabs.size < 2) return false
                val old = tabs.removeAt(current)
                pages.removeView(old); old.destroy(); show(current.coerceAtMost(tabs.lastIndex)); persist()
            }
            Act.NEXT_TAB -> show((current + 1) % tabs.size)
            Act.PREVIOUS_TAB -> show((current + tabs.size - 1) % tabs.size)
            Act.BOOKMARK -> {
                val url = web().url ?: return false
                if (!bookmarks.contains(url)) bookmarks.toggle(web().title.orEmpty(), url)
                refreshStar()
            }
            Act.SHOW_BOOKMARKS -> showBookmarks()
            Act.SHOW_HISTORY -> showHistory()
            Act.SHOW_DOWNLOADS -> showDownloads()
            Act.FIND_NEXT -> return findStep(true)
            Act.CLOSE_FIND -> return closeFind()
            Act.ZOOM_IN -> web().zoomIn()
            Act.ZOOM_OUT -> web().zoomOut()
            Act.HOME_PAGE -> go(home())
            else -> return false
        }
        return true
    }

    findBox.addTextChangedListener(object : android.text.TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        override fun afterTextChanged(s: android.text.Editable?) {
            if (tabs.isEmpty()) return
            val words = s?.toString().orEmpty()
            if (words.isEmpty()) { web().clearMatches(); findCount.text = "" } else web().findAllAsync(words)
        }
    })
    findBox.setOnKeyListener { _, code, event ->
        if (code == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_UP) findStep(true)
        code == KeyEvent.KEYCODE_ENTER
    }
    address.setOnKeyListener { _, code, event ->
        if (code == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_UP) go(address.text.toString())
        code == KeyEvent.KEYCODE_ENTER
    }
    val view = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        row(height = context.px(48)) { strip = this; layoutDirection = View.LAYOUT_DIRECTION_LTR }
        row(height = context.px(50)) {
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            iconKey(R.drawable.ic_ui_back) { if (web().canGoBack()) web().goBack() }
            iconKey(R.drawable.ic_ui_forward) { if (web().canGoForward()) web().goForward() }
            iconKey(R.drawable.ic_ui_reload) { web().reload() }
            addView(address, LinearLayout.LayoutParams(0, -1, 5f))
            iconKey(R.drawable.ic_ui_go) { go(address.text.toString()) }
            starButton = iconKey(R.drawable.ic_ui_star) {
                val url = web().url ?: return@iconKey
                bookmarks.toggle(web().title.orEmpty(), url)
                refreshStar()
            }
            iconKey(R.drawable.ic_ui_files) { showBookmarks() }
            iconKey(R.drawable.ic_ui_clock) { showHistory() }
            iconKey(R.drawable.ic_ui_center) { tools.visibility = if (tools.visibility == View.VISIBLE) View.GONE else View.VISIBLE }
                .contentDescription = context.getString(R.string.browser_more)
            iconKey(R.drawable.ic_ui_keyboard) { shell.open(com.nexus.xr.AppType.KEYBOARD) }
        }
        loading = android.widget.ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            visibility = View.INVISIBLE
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
        addView(loading, LinearLayout.LayoutParams(-1, context.px(4)))
        row(height = context.px(50)) {
            tools = this
            visibility = View.GONE
            key(context.getString(R.string.find_in_page)) { tools.visibility = View.GONE; openFind("") }
            key(context.getString(R.string.desktop_site)) { tools.visibility = View.GONE; toggleDesktop() }
            key(context.getString(R.string.downloads_title)) { tools.visibility = View.GONE; showDownloads() }
        }
        row(height = context.px(50)) {
            findBar = this
            visibility = View.GONE
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            addView(findBox, LinearLayout.LayoutParams(0, -1, 4f))
            findCount = android.widget.TextView(context).apply { setTextColor(-1); textSize = 12f; gravity = android.view.Gravity.CENTER }
            addView(findCount, LinearLayout.LayoutParams(0, -1, 1.4f))
            iconKey(R.drawable.ic_ui_back) { findStep(false) }.contentDescription = context.getString(R.string.find_previous)
            iconKey(R.drawable.ic_ui_forward) { findStep(true) }.contentDescription = context.getString(R.string.find_next)
            iconKey(R.drawable.ic_ui_keyboard) { findBox.requestFocus(); shell.open(com.nexus.xr.AppType.KEYBOARD) }
            iconKey(R.drawable.ic_ui_close) { closeFind() }.contentDescription = context.getString(R.string.dismiss)
        }
        row { notice = this; visibility = View.GONE }
        addView(pages, LinearLayout.LayoutParams(-1, 0, 1f))
    }
    val wanted = shell.pendingUrl()
    val saved = if (shell.settings.restoreTabs) BrowserData.openTabs(context).take(MAX_TABS) else emptyList()
    if (saved.isEmpty()) {
        tabs += newWeb()
        show(0)
        go(wanted ?: home())
    } else {
        saved.forEach { url -> tabs += newWeb().also { it.loadUrl(url) } }
        if (wanted != null && tabs.size < MAX_TABS) tabs += newWeb()
        show(if (wanted != null) tabs.lastIndex else 0)
        if (wanted != null) go(wanted)
    }
    chrome = view
    val root = FrameLayout(context).apply {
        addView(view, FrameLayout.LayoutParams(-1, -1))
        addView(stage, FrameLayout.LayoutParams(-1, -1))
    }
    // The shell reaches an already open browser through the root view's tag.
    root.tag = { url: String -> go(url) }
    return SpatialApp(root) {
        leaveFullscreen()
        persist()
        tabs.forEach { it.stopLoading(); it.destroy() }
        tabs.clear()
    }.also {
        it.command = ::spoken
        it.find = { words -> openFind(words); true }
        it.handOnly = { asking && notice.visibility == View.VISIBLE }
        it.flush = ::persist
        it.back = { leaveFullscreen() }
        it.beforeReshape = { leaveFullscreen() }
    }
}
