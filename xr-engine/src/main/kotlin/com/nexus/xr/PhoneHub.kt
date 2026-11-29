package com.nexus.xr

/** The rules behind the phone screens: first-run setup, recent and favourite apps, help search. */

/** The first-run steps, in order. Only a required step cannot be skipped. */
enum class SetupStep(val required: Boolean = false) {
    WELCOME, SPATIAL, DEVICE, PRIVACY(required = true), PERMISSIONS, INTERACTION, HANDS, DISPLAY, BASICS, NATIVE_APPS, HOME_VIEW
}

enum class StepState { NOT_STARTED, IN_PROGRESS, COMPLETED, SKIPPED }

/** Each step keeps its own state, so setup can be left at any point and picked up later. */
class Onboarding(saved: String = "") {
    private val states = saved.split(',').mapNotNull { item ->
        val parts = item.split(':')
        val step = SetupStep.entries.firstOrNull { it.name == parts[0] } ?: return@mapNotNull null
        val state = StepState.entries.firstOrNull { it.name == parts.getOrNull(1) } ?: return@mapNotNull null
        step to state
    }.toMap().toMutableMap()

    fun state(step: SetupStep) = states[step] ?: StepState.NOT_STARTED

    /** The step is on screen. A finished or skipped step stays so when it is looked at again. */
    fun visit(step: SetupStep) {
        if (state(step) == StepState.NOT_STARTED) states[step] = StepState.IN_PROGRESS
    }

    fun complete(step: SetupStep) { states[step] = StepState.COMPLETED }

    /** Returns false for a required step. Skipping never undoes a completed step. */
    fun skip(step: SetupStep): Boolean {
        if (step.required && state(step) != StepState.COMPLETED) return false
        if (state(step) != StepState.COMPLETED) states[step] = StepState.SKIPPED
        return true
    }

    /** "Skip for now": everything unfinished that may be skipped is marked skipped. */
    fun skipRest() = SetupStep.entries.filter { !it.required && !done(it) }.forEach { states[it] = StepState.SKIPPED }

    private fun done(step: SetupStep) = state(step) == StepState.COMPLETED || state(step) == StepState.SKIPPED

    /** Where to continue: the first unfinished step, or null when nothing is left. */
    fun resumeAt(): SetupStep? = SetupStep.entries.firstOrNull { !done(it) }

    /** The step after [step] that is still unfinished, going round to earlier ones. */
    fun after(step: SetupStep): SetupStep? =
        SetupStep.entries.drop(step.ordinal + 1).firstOrNull { !done(it) } ?: resumeAt()

    val finished get() = resumeAt() == null
    val started get() = states.isNotEmpty()

    fun encode() = SetupStep.entries.filter { it in states }.joinToString(",") { "${it.name}:${states.getValue(it).name}" }
}

/** Favourite and recently used apps, as short keys such as "b:BROWSER" or "a:com.example.app". */
object AppKeys {
    const val MAX_RECENT = 8

    fun builtIn(app: AppType) = "b:" + app.name
    fun android(packageName: String) = "a:$packageName"
    fun appOf(key: String): AppType? =
        if (key.startsWith("b:")) AppType.entries.firstOrNull { it.name == key.substring(2) } else null
    fun packageOf(key: String): String? = if (key.startsWith("a:") && key.length > 2) key.substring(2) else null

    fun decode(text: String): List<String> =
        text.split(',').filter { appOf(it) != null || packageOf(it) != null }.distinct()

    fun encode(keys: List<String>) = keys.joinToString(",")

    /** Newest first, each app once. */
    fun remember(recent: List<String>, key: String) = (listOf(key) + recent.filter { it != key }).take(MAX_RECENT)

    fun toggle(favourites: List<String>, key: String) =
        if (key in favourites) favourites - key else favourites + key

    /** Apps a person opens by choice; the keyboard and the shell's own windows are left out. */
    val LISTED: List<AppType> = AppType.entries.filter {
        it != AppType.HOME && it != AppType.KEYBOARD && it != AppType.NATIVE && it != AppType.NATIVE_APPS
    }
}

/** Search that forgives capitals, Arabic vowel marks and the usual Arabic letter variants. */
object TextSearch {
    fun fold(text: String): String = buildString {
        for (c in text.lowercase()) {
            when (c) {
                in 'ً'..'ٟ', 'ٰ', 'ـ' -> {} // vowel marks and the stretching line
                'أ', 'إ', 'آ' -> append('ا')
                'ى' -> append('ي')
                'ة' -> append('ه')
                else -> append(c)
            }
        }
    }

    /** True when every word of [query] is somewhere in [texts]. An empty query matches everything. */
    fun matches(query: String, vararg texts: String): Boolean {
        val all = fold(texts.joinToString(" "))
        return fold(query).split(' ', '\n', '\t').filter { it.isNotEmpty() }.all { it in all }
    }
}
