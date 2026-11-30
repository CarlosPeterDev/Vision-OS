package com.nexus.visionos.xr

import android.content.Context
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.nexus.visionos.R
import com.nexus.visionos.nativeapps.AppIcons
import com.nexus.visionos.nativeapps.NativeLink
import com.nexus.visionos.nativeapps.appLabel
import com.nexus.visionos.nativeapps.installedApps
import com.nexus.xr.NativeState

/** Installed Android apps, to open in a window. Setup itself happens on the phone screen. */
internal fun nativeLibrary(context: Context, shell: Shell): SpatialApp {
    lateinit var status: TextView
    lateinit var list: LinearLayout
    val apps by lazy { installedApps(context) }
    var shown: NativeState? = null
    var query = ""
    var triedConnect = false
    val search = editor(context).apply { isSingleLine = true; hint = context.getString(R.string.native_search) }
    fun fill() {
        list.removeAllViews()
        if (shown != NativeState.READY) {
            list.key(context.getString(R.string.native_open_setup), tint = 0x5AB0FF) { shell.openNativeSetup() }
            return
        }
        apps.filter { query.isBlank() || it.label.contains(query, ignoreCase = true) }.take(80).forEach { app ->
            list.key(app.label) { shell.openNative(app.packageName) }
                .leadingIcon(AppIcons.of(context, app.packageName, context.px(30), app.icon))
        }
    }
    fun refresh() {
        val state = NativeLink.state(context)
        // Once paired, opening this window is enough to connect.
        if (state == NativeState.CONNECT && !triedConnect) {
            triedConnect = true
            NativeLink.connect(context) {}
        }
        if (state == shown) return
        shown = state
        status.text = context.getString(if (state == NativeState.READY) R.string.native_library_ready else R.string.native_library_setup)
        search.visibility = if (state == NativeState.READY) android.view.View.VISIBLE else android.view.View.GONE
        fill()
    }
    search.addTextChangedListener(object : TextWatcher {
        override fun afterTextChanged(s: Editable?) { query = s.toString(); fill() }
        override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
    })
    // What voice asked for. It fills the window, with the first choice in the very middle.
    lateinit var question: LinearLayout
    lateinit var usual: LinearLayout
    var askedId: Int? = null
    var askedState: NativeState? = null
    fun showRequest() {
        val request = shell.appRequest
        if (request?.id == askedId && shown == askedState) return
        askedId = request?.id
        askedState = shown
        question.visibility = if (request == null) View.GONE else View.VISIBLE
        usual.visibility = if (request == null) View.VISIBLE else View.GONE
        question.removeAllViews()
        if (request == null) return
        question.text(context.getString(R.string.voice_app_asked, request.spoken), 14f).also {
            it.gravity = Gravity.CENTER
            it.layoutParams = LinearLayout.LayoutParams(-1, context.px(56))
        }
        for (packageName in request.packages) question.row(height = context.px(56)) {
            val ready = shown == NativeState.READY
            val label = context.getString(R.string.voice_app_open, appLabel(context, packageName))
            key(if (ready) label else label + "\n" + context.getString(if (shown == NativeState.OLD_ANDROID) R.string.library_android_old else R.string.library_android_setup), tint = 0x5AB0FF) {
                if (ready) shell.answerAppRequest(packageName) else shell.openNativeSetup()
            }.leadingIcon(AppIcons.of(context, packageName, context.px(30)))
        }
        // As tall as the text above, so that a single choice sits exactly in the middle.
        question.row(height = context.px(56)) { key(context.getString(android.R.string.cancel)) { shell.answerAppRequest(null) } }
    }
    val library = context.vertical {
        status = text(size = 13f)
        addView(search, LinearLayout.LayoutParams(-1, context.px(46)))
        row(height = context.px(50)) {
            key(context.getString(R.string.app_keyboard)) { shell.nativeKeyboard() }
            key(context.getString(R.string.native_open_setup)) { shell.openNativeSetup() }
        }
        scrollingArea { list = this }
    }
    val view = FrameLayout(context).apply {
        usual = library
        addView(library, FrameLayout.LayoutParams(-1, -1))
        question = context.vertical { gravity = Gravity.CENTER_VERTICAL; visibility = View.GONE }
        addView(question, FrameLayout.LayoutParams(-1, -1))
    }
    var sinceRefresh = 0
    val stop = ticker(300) {
        // The connection is looked at less often than a new request.
        if (sinceRefresh-- <= 0) { sinceRefresh = 6; refresh() }
        showRequest()
    }
    return SpatialApp(view, stop)
}
