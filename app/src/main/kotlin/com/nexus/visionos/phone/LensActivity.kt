package com.nexus.visionos.phone

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import com.nexus.visionos.R
import com.nexus.visionos.xr.LensPreview
import com.nexus.visionos.xr.XrSettings
import com.nexus.xr.HeadsetFit
import com.nexus.xr.LensChoice

private const val STEP = 0.01f

/** Places the two lens pictures from the phone, with a drawing of where they will sit. */
class LensActivity : ComponentActivity() {
    private lateinit var settings: XrSettings
    private var chosen = LensChoice.BOTH
    private val refreshers = mutableListOf<() -> Unit>()

    private fun change(edit: (HeadsetFit) -> HeadsetFit) {
        settings.fit = edit(settings.fit)
        refresh()
    }

    private fun refresh() = refreshers.forEach { it() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        darkBars()
        settings = XrSettings(this)
        chosen = savedInstanceState?.getString("lens")?.let { LensChoice.valueOf(it) } ?: LensChoice.BOTH
        setContentView(page { build() })
        refresh()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("lens", chosen.name)
    }

    private fun LinearLayout.build() {
        heading(getString(R.string.lens_title))
        body(getString(R.string.lens_phone_help))
        // The preview sits right above the controls, so each press is seen at once.
        card {
            val preview = LensPreview(context, { settings.fit }, { chosen })
            addView(preview, LinearLayout.LayoutParams(-1, px(190)))
            refreshers += { preview.update() }
            val position = body("", size = 13f).apply { textAlignment = View.TEXT_ALIGNMENT_CENTER }
            refreshers += {
                val fit = settings.fit
                position.text = getString(
                    R.string.lens_position, percent(fit.gap),
                    percent(fit.leftX) + " " + percent(fit.leftY), percent(fit.rightX) + " " + percent(fit.rightY)
                )
            }
        }
        card {
            section(getString(R.string.lens_which))
            side {
                for ((lens, name) in listOf(LensChoice.LEFT to R.string.lens_left, LensChoice.BOTH to R.string.lens_both, LensChoice.RIGHT to R.string.lens_right)) {
                    val button = part(getString(name)) { chosen = lens; refresh() }
                    var picked: Boolean? = null
                    refreshers += {
                        if (picked != (chosen == lens)) {
                            picked = chosen == lens
                            paintPill(button, chosen == lens)
                        }
                    }
                }
            }
            side {
                for ((arrow, name, move) in listOf(
                    Triple("←", R.string.lens_move_left, -STEP to 0f), Triple("→", R.string.lens_move_right, STEP to 0f),
                    Triple("↑", R.string.lens_move_up, 0f to STEP), Triple("↓", R.string.lens_move_down, 0f to -STEP)
                )) part(arrow) { change { it.moved(chosen, move.first, move.second) } }.contentDescription = getString(name)
            }
            side {
                part(getString(R.string.lens_closer)) { change { it.spread(chosen, -STEP) } }
                part(getString(R.string.lens_apart)) { change { it.spread(chosen, STEP) } }
            }
        }
        card {
            section(getString(R.string.lens_size))
            stepper({ getString(R.string.fit_width) + ": %.0f%%".format(settings.fit.width * 100) },
                { change { it.copy(width = it.width - 0.03f) } }, { change { it.copy(width = it.width + 0.03f) } })
            stepper({ getString(R.string.fit_height) + ": %.0f%%".format(settings.fit.height * 100) },
                { change { it.copy(height = it.height - 0.03f) } }, { change { it.copy(height = it.height + 0.03f) } })
            pill(getString(R.string.fit_reset)) { change { HeadsetFit() } }
        }
        card {
            section(getString(R.string.lens_optics))
            stepper({ "IPD %.0f mm".format(settings.ipd * 1000) }, { settings.ipd -= 0.002f; refresh() }, { settings.ipd += 0.002f; refresh() })
            stepper({ getString(R.string.lens_curve) + ": %.2f".format(settings.distortion) },
                { settings.distortion -= 0.03f; refresh() }, { settings.distortion += 0.03f; refresh() })
            stepper({ getString(R.string.lens_zoom) + ": %.2f".format(settings.lensZoom) },
                { settings.lensZoom -= 0.03f; refresh() }, { settings.lensZoom += 0.03f; refresh() })
        }
    }

    private fun percent(value: Float) = "%+.0f%%".format(value * 100)

    /** Buttons side by side, left to right in every language so each is on the side it moves. */
    private fun LinearLayout.side(build: LinearLayout.() -> Unit) {
        val line = LinearLayout(context).apply { layoutDirection = View.LAYOUT_DIRECTION_LTR }
        line.build()
        addView(line, LinearLayout.LayoutParams(-1, -2))
    }

    /** One of several buttons sharing a line. [height] fills the line unless it must set the line's own height. */
    private fun LinearLayout.part(label: String, height: Int = -1, onClick: () -> Unit): TextView {
        val button = pill(label, onClick = onClick)
        button.layoutParams = LinearLayout.LayoutParams(0, height, 1f).apply { topMargin = px(8); marginStart = px(3); marginEnd = px(3) }
        button.setPadding(px(6), px(12), px(6), px(12))
        return button
    }

    private fun LinearLayout.stepper(label: () -> String, less: () -> Unit, more: () -> Unit) {
        val title = context.text("", 15f).apply { gravity = Gravity.CENTER; textAlignment = View.TEXT_ALIGNMENT_CENTER }
        refreshers += { title.text = label() }
        val line = LinearLayout(context).apply {
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            gravity = Gravity.CENTER_VERTICAL
            // Lining the words up would push a taller button out of the line and cut it off.
            isBaselineAligned = false
        }
        line.part("−", -2, less).apply { contentDescription = getString(R.string.lens_less, label().substringBefore(':')) }
        line.addView(title, LinearLayout.LayoutParams(0, -2, 3f))
        line.part("+", -2, more).apply { contentDescription = getString(R.string.lens_more, label().substringBefore(':')) }
        addView(line, LinearLayout.LayoutParams(-1, -2))
    }
}
