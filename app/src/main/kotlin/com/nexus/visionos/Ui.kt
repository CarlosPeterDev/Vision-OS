package com.nexus.visionos

import android.app.Activity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import com.nexus.visionos.phone.PhoneColors
import com.nexus.visionos.phone.body
import com.nexus.visionos.phone.heading
import com.nexus.visionos.phone.page
import com.nexus.visionos.phone.pill
import com.nexus.visionos.phone.px
import com.nexus.visionos.phone.section

fun Activity.dp(v: Int) = (v * resources.displayMetrics.density).toInt()

/** The voice screens, in the same look as the rest of the phone app. */
fun Activity.column(build: LinearLayout.() -> Unit): View = page(build)

/** Large text is the screen's title, medium text starts a section, and the rest is ordinary text. */
fun LinearLayout.label(text: CharSequence = "", size: Float = 15f): TextView = when {
    size >= 24f -> heading(text)
    size >= 20f -> section(text)
    else -> body(text, if (size > 15f) PhoneColors.TEXT else PhoneColors.SOFT, size)
}

fun LinearLayout.button(text: CharSequence, primary: Boolean = false, onClick: () -> Unit): TextView = pill(text, primary, onClick)

/** A text box that can be read on the dark background. */
fun styledInput(input: EditText) {
    input.setTextColor(PhoneColors.TEXT)
    input.setHintTextColor(PhoneColors.SOFT)
    input.background = android.graphics.drawable.GradientDrawable().apply {
        setColor(PhoneColors.CARD)
        cornerRadius = input.context.px(14).toFloat()
        setStroke(input.context.px(1), PhoneColors.EDGE)
    }
    input.setPadding(input.context.px(14), input.context.px(12), input.context.px(14), input.context.px(12))
}
