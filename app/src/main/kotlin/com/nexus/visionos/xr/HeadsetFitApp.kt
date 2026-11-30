package com.nexus.visionos.xr

import android.content.Context
import android.view.Gravity
import android.widget.LinearLayout
import com.nexus.visionos.R
import com.nexus.xr.HeadsetFit
import com.nexus.xr.LensChoice

/** Places each headset picture behind its lens. Every change shows at once. */
internal fun headsetFitApp(context: Context, shell: Shell): SpatialApp {
    val settings = shell.settings
    val refreshers = mutableListOf<() -> Unit>()
    fun change(edit: (HeadsetFit) -> HeadsetFit) {
        settings.fit = edit(settings.fit)
        refreshers.forEach { it() }
    }
    fun percent(value: Float) = "%+.0f%%".format(value * 100)
    val step = 0.01f
    var chosen = LensChoice.BOTH
    val view = context.scrolling {
        val preview = LensPreview(context, { settings.fit }, { chosen })
        addView(preview, LinearLayout.LayoutParams(-1, context.px(150)))
        refreshers += { preview.update() }
        // Left to right in every language, so each button is on the side it moves.
        row(height = context.px(48)) {
            layoutDirection = android.view.View.LAYOUT_DIRECTION_LTR
            for ((lens, name) in listOf(LensChoice.LEFT to R.string.lens_left, LensChoice.BOTH to R.string.lens_both, LensChoice.RIGHT to R.string.lens_right)) {
                val button = key(context.getString(name)) { chosen = lens; refreshers.forEach { it() } }
                var tinted: Boolean? = null
                refreshers += {
                    val on = chosen == lens
                    if (on != tinted) {
                        tinted = on
                        button.background = glassStates(if (on) 0x7FC4FF else 0xFFFFFF, if (on) 0x6A else 0x26, context.px(18).toFloat())
                        button.isSelected = on
                    }
                }
            }
        }
        row(height = context.px(52)) {
            layoutDirection = android.view.View.LAYOUT_DIRECTION_LTR
            for ((arrow, dx, dy) in listOf(Triple("←", -step, 0f), Triple("→", step, 0f), Triple("↑", 0f, step), Triple("↓", 0f, -step))) {
                key(arrow) { change { it.moved(chosen, dx, dy) } }
            }
        }
        row(height = context.px(52)) {
            key(context.getString(R.string.lens_closer)) { change { it.spread(chosen, -step) } }
            key(context.getString(R.string.lens_apart)) { change { it.spread(chosen, step) } }
        }
        val position = text("", 12f).apply { gravity = Gravity.CENTER }
        refreshers += {
            val fit = settings.fit
            position.text = context.getString(
                R.string.lens_position, percent(fit.gap),
                percent(fit.leftX) + " " + percent(fit.leftY), percent(fit.rightX) + " " + percent(fit.rightY)
            )
        }
        row(height = context.px(52)) {
            key(context.getString(R.string.ctl_headset)) { shell.toggleHeadset() }
            key(context.getString(R.string.lens_grid)) { shell.toggleLensGrid() }
            key(context.getString(R.string.fit_drag)) { shell.startDragFit() }
        }
        fun stepper(label: () -> String, less: () -> Unit, more: () -> Unit) = row(height = context.px(48)) {
            // Left to right in every language, so minus stays on the left.
            layoutDirection = android.view.View.LAYOUT_DIRECTION_LTR
            key("−") { less() }
            val title = text(label(), 14f)
            removeView(title)
            addView(title, LinearLayout.LayoutParams(0, -1, 3f))
            title.gravity = Gravity.CENTER
            refreshers += { title.text = label() }
            key("+") { more() }
        }
        stepper({ context.getString(R.string.fit_width) + ": %.0f%%".format(settings.fit.width * 100) },
            { change { it.copy(width = it.width - 0.03f) } }, { change { it.copy(width = it.width + 0.03f) } })
        stepper({ context.getString(R.string.fit_height) + ": %.0f%%".format(settings.fit.height * 100) },
            { change { it.copy(height = it.height - 0.03f) } }, { change { it.copy(height = it.height + 0.03f) } })
        row(height = context.px(48)) {
            key(context.getString(R.string.fit_reset)) { change { HeadsetFit() } }
        }
        text(context.getString(R.string.fit_help), 12f).alpha = 0.75f
    }
    refreshers.forEach { it() }
    // A finger drag or a voice command can change the values while this window is open.
    val stop = ticker(500) { refreshers.forEach { it() } }
    return SpatialApp(view, stop)
}
