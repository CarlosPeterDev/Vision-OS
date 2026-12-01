package com.nexus.xr

/** The user's own voice shortcut: one phrase that runs several built-in commands. */
class Routine(val name: String, val steps: List<VoiceCommand>)

class RoutineBook(val routines: List<Routine>, val problems: List<Problem>) {
    /** [line] counts from 1. [detail] is the part that was not accepted. */
    class Problem(val line: Int, val kind: Kind, val detail: String)
    enum class Kind { FORMAT, NAME_TAKEN, UNKNOWN_STEP, TOO_MANY }

    fun find(sentence: String): Routine? {
        val heard = VoiceCommands.normalize(sentence)
        return routines.firstOrNull { VoiceCommands.normalize(it.name) == heard }
    }

    companion object {
        const val MAX_ROUTINES = 30

        /** One shortcut per line, written as: name = command; command; command */
        fun parse(text: String): RoutineBook {
            val parser = VoiceCommands()
            val routines = mutableListOf<Routine>()
            val problems = mutableListOf<Problem>()
            val names = HashSet<String>()
            text.lines().forEachIndexed { index, raw ->
                val line = raw.trim()
                // A line starting with # is switched off: kept, but not listened for.
                if (line.isEmpty() || line.startsWith(RoutineList.OFF)) return@forEachIndexed
                fun reject(kind: Kind, detail: String) { problems += Problem(index + 1, kind, detail) }
                val name = line.substringBefore('=', "").trim()
                val parts = line.substringAfter('=', "").split(';', '؛').map { it.trim() }.filter { it.isNotEmpty() }
                if (VoiceCommands.normalize(name).isEmpty() || parts.isEmpty()) return@forEachIndexed reject(Kind.FORMAT, line)
                // A built-in command keeps its meaning, and so do the words that answer a question.
                if (parser.parse(name) != null || VoiceCommands.isAnswer(name) || !names.add(VoiceCommands.normalize(name))) {
                    return@forEachIndexed reject(Kind.NAME_TAKEN, name)
                }
                if (parts.size > AiControl.MAX_STEPS) return@forEachIndexed reject(Kind.TOO_MANY, name)
                val steps = parts.map { part -> parser.parse(part) ?: return@forEachIndexed reject(Kind.UNKNOWN_STEP, part) }
                if (routines.size >= MAX_ROUTINES) return@forEachIndexed reject(Kind.TOO_MANY, name)
                routines += Routine(name, steps)
            }
            return RoutineBook(routines, problems)
        }
    }
}

/** One shortcut as the visual editor shows it. */
data class RoutineEntry(val name: String, val steps: List<String>, val enabled: Boolean = true)

/** The saved text of the shortcuts, read into entries and written back for the visual editor. */
object RoutineList {
    const val OFF = "#"

    fun read(text: String): List<RoutineEntry> = text.lines().mapNotNull { raw ->
        val line = raw.trim()
        val enabled = !line.startsWith(OFF)
        val rest = line.removePrefix(OFF).trim()
        if ('=' !in rest) return@mapNotNull null
        val name = rest.substringBefore('=').trim()
        if (name.isEmpty()) null else RoutineEntry(name, steps(rest.substringAfter('=')), enabled)
    }

    fun steps(text: String) = text.split(';', '؛').map { it.trim() }.filter { it.isNotEmpty() }

    fun write(entries: List<RoutineEntry>) = entries.joinToString("\n") {
        (if (it.enabled) "" else "$OFF ") + it.name + " = " + it.steps.joinToString("; ")
    }

    /**
     * Why [entry] cannot be saved among [others], or null when it can. Characters that would change
     * how the saved text is read are refused in the name.
     */
    fun problem(entry: RoutineEntry, others: List<RoutineEntry>): RoutineBook.Problem? {
        if (entry.name.any { it == '=' || it == '\n' } || entry.name.startsWith(OFF) || entry.steps.any { step -> step.any { it == ';' || it == '؛' || it == '\n' } }) {
            return RoutineBook.Problem(1, RoutineBook.Kind.FORMAT, entry.name)
        }
        val wanted = VoiceCommands.normalize(entry.name)
        if (others.any { VoiceCommands.normalize(it.name) == wanted }) return RoutineBook.Problem(1, RoutineBook.Kind.NAME_TAKEN, entry.name)
        if (others.size >= RoutineBook.MAX_ROUTINES) return RoutineBook.Problem(1, RoutineBook.Kind.TOO_MANY, entry.name)
        return RoutineBook.parse(write(listOf(entry.copy(enabled = true)))).problems.firstOrNull()
    }
}
