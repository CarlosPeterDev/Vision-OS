package com.nexus.xr

import kotlin.math.*

/**
 * The taskbar under the windows: Home, then every open window in the order it was opened, minimized
 * ones included. It is where a minimized window, or a closed Home, is brought back from.
 */
object Dock {
    /** Window buttons shown at once; more are reached a page at a time. */
    const val PAGE = 7
    private const val SLOT = 0.105f
    private const val EDGES = 0.05f
    const val HEIGHT = 0.135f
    const val DISTANCE = 1.4f
    /** How far under the bar its drag handle sits. */
    const val HANDLE_DROP = 0.035f

    /** The windows the dock lists. Home has a button of its own. */
    fun listed(windows: List<SpatialWindow>) =
        windows.filter { !it.app.isFixture && it.app != AppType.HOME }.sortedBy { it.id }

    fun pages(count: Int) = maxOf(1, (count + PAGE - 1) / PAGE)

    /** How wide the dock is with [count] windows: Home, the windows on a page, and the page button. */
    fun width(count: Int): Float {
        val slots = 1 + minOf(count, PAGE) + (if (count > PAGE) 1 else 0)
        return (slots * SLOT + EDGES).coerceAtLeast(SpatialWindow.MIN_SIDE * 0.5f)
    }

    private fun turn(a: Float, b: Float) = abs(atan2(sin(a - b), cos(a - b)))

    fun inView(window: SpatialWindow, headYaw: Float, headPitch: Float) =
        turn(window.yaw, headYaw) < 0.5f && abs(window.pitch - headPitch) < 0.5f

    /**
     * What a press on a window's button does, as on a computer's taskbar: a minimized window comes
     * back, the window in use is minimized, and any other is brought to the front.
     */
    fun press(windows: WindowManager, id: Int, headYaw: Float, headPitch: Float) {
        val window = windows.get(id) ?: return
        val seen = inView(window, headYaw, headPitch)
        when {
            !window.minimized && seen && windows.focused?.id == id -> windows.minimize(id)
            !seen -> windows.bringForward(id, headYaw, headPitch)
            else -> {
                // Where it was, but no farther than the others, or one of them would cover it.
                windows.replace(window.copy(minimized = false))
                windows.raise(id)
            }
        }
    }

    /** Home, from the dock: opened again if it was closed, and brought to where the viewer looks. */
    fun pressHome(windows: WindowManager, headYaw: Float, headPitch: Float) {
        val home = windows.find(AppType.HOME) ?: windows.open(AppType.HOME, headYaw, headPitch)
        if (!home.minimized && windows.focused?.id == home.id && inView(home, headYaw, headPitch)) windows.minimize(home.id)
        else windows.bringForward(home.id, headYaw, headPitch)
    }

    /**
     * Where the dock rests after a frame. Until the user has moved it, it follows the viewer; once
     * moved, it stays where it was put and only its width changes with the number of windows.
     */
    fun place(dock: SpatialWindow, moved: Boolean, followed: SpatialWindow, count: Int): SpatialWindow =
        if (moved) dock.copy(width = width(count)) else followed

    /** The dock turns to follow only after the viewer has looked well away from it. */
    fun follow(dockYaw: Float, headYaw: Float): Float = if (turn(dockYaw, headYaw) > 0.75f) headYaw else dockYaw

    /**
     * How low the dock rests: below the windows in front of it, so that it does not cover their
     * buttons, but never so low that it cannot be glanced at.
     */
    fun pitch(windows: List<SpatialWindow>, dockYaw: Float, level: Float): Float {
        var lowest = level - REST
        for (window in windows) {
            if (window.minimized || window.app == AppType.DOCK || turn(window.yaw, dockYaw) > 0.5f) continue
            val under = window.h / 2 + SpatialWindow.CONTROL_DROP + SpatialWindow.CONTROL_RADIUS
            val bottom = window.pitch - atan(under / window.distance)
            lowest = minOf(lowest, bottom - atan(HEIGHT / 2 / DISTANCE) - GAP)
        }
        return lowest.coerceAtLeast(level - DEEPEST).coerceIn(-1.1f, 1.1f)
    }

    private const val REST = 0.36f
    private const val DEEPEST = 0.62f
    private const val GAP = 0.015f
}
