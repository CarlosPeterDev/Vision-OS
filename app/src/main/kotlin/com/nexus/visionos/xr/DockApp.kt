package com.nexus.visionos.xr

import android.content.Context
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.nexus.visionos.R
import com.nexus.xr.AppType
import com.nexus.xr.Dock

/** One window as the taskbar shows it. [icon] is asked for only when the bar is drawn again. */
class DockEntry(
    val id: Int,
    val title: String,
    val minimized: Boolean,
    val inUse: Boolean,
    val icon: (Int) -> Drawable?
)

private const val IN_USE = 0x7FC4FF

/** The taskbar under the windows. A dot marks an open window; a minimized one is faded, with no dot. */
internal fun dockApp(context: Context, shell: Shell): SpatialApp {
    var shown: String? = null
    var page = 0
    var inUse = -1
    lateinit var bar: LinearLayout

    fun item(label: String, icon: Drawable?, dot: Boolean, highlighted: Boolean, faded: Boolean, click: () -> Unit) {
        val button = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = glassStates(if (highlighted) IN_USE else 0xFFFFFF, if (highlighted) 0x4A else 0x00, context.px(14).toFloat())
            isClickable = true
            contentDescription = label
            setOnClickListener { click() }
        }
        button.addView(ImageView(context).apply {
            setImageDrawable(icon)
            alpha = if (faded) 0.5f else 1f
        }, LinearLayout.LayoutParams(context.px(34), context.px(34)))
        button.addView(TextView(context).apply {
            text = label
            textSize = 9f
            setTextColor(-1)
            alpha = if (faded) 0.65f else 0.95f
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }, LinearLayout.LayoutParams(-1, -2))
        button.addView(View(context).apply {
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(-1) }
            visibility = if (dot) View.VISIBLE else View.INVISIBLE
        }, LinearLayout.LayoutParams(context.px(5), context.px(5)))
        bar.addView(button, LinearLayout.LayoutParams(0, -1, 1f).apply { setMargins(context.px(2), 0, context.px(2), 0) })
    }

    fun draw(force: Boolean = false) {
        val entries = shell.dockEntries()
        // Turn to the page of a window that has just come into use.
        val now = entries.indexOfFirst { it.inUse }
        val nowId = entries.getOrNull(now)?.id ?: -1
        if (nowId != inUse) {
            inUse = nowId
            if (now >= 0) page = now / Dock.PAGE
        }
        page = page.coerceIn(0, Dock.pages(entries.size) - 1)
        val state = "$page " + entries.joinToString { "${it.id}${it.title}${it.minimized}${it.inUse}" }
        if (state == shown && !force) return
        shown = state
        bar.removeAllViews()
        val home = APP_INFO.getValue(AppType.HOME)
        val size = context.px(34)
        item(context.getString(R.string.app_home), context.discIcon(home.icon, home.colours, size), false, false, false) {
            shell.dockHome()
        }
        for (entry in entries.drop(page * Dock.PAGE).take(Dock.PAGE)) {
            item(entry.title, entry.icon(size), !entry.minimized, entry.inUse, entry.minimized) { shell.dockPress(entry.id) }
        }
        if (entries.size > Dock.PAGE) {
            val label = context.getString(R.string.dock_more, page + 1, Dock.pages(entries.size))
            item(label, context.getDrawable(R.drawable.ic_ui_forward), false, false, false) {
                page = (page + 1) % Dock.pages(entries.size)
                draw(force = true)
            }
        }
    }

    bar = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        layoutDirection = View.LAYOUT_DIRECTION_LTR
        setPadding(context.px(8), context.px(5), context.px(8), context.px(5))
    }
    val stop = ticker(250) { draw() }
    return SpatialApp(bar, stop)
}
