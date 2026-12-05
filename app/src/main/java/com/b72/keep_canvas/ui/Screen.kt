package com.b72.keep_canvas.ui

/*
 * The back stack, for Navigation 3: the tabs at the bottom (Root), at most one canvas over them, then any note pages, each opened from
 * the one below. Plain list work with no Android in it. Each change returns the screens it removed, so the app can tidy up after them.
 */
sealed interface Screen {
    /** The four tabs. Always at the bottom, never removed. */
    data object Root : Screen
    data class Canvas(val tag: String) : Screen
    data class Page(val id: String) : Screen
}

/** For saved state, so the stack comes back after the system has reclaimed the app. */
fun Screen.encode(): String = when (this) {
    Screen.Root -> "r"
    is Screen.Canvas -> "c:$tag"
    is Screen.Page -> "n:$id"
}

fun screenOf(s: String): Screen = when {
    s.startsWith("c:") -> Screen.Canvas(s.substring(2))
    s.startsWith("n:") -> Screen.Page(s.substring(2))
    else -> Screen.Root
}

/** Removes everything above the first [size] screens, the topmost first. removeAt, as removeLast is missing below Android 15. */
private fun MutableList<Screen>.keep(size: Int): List<Screen> {
    val gone = mutableListOf<Screen>()
    while (this.size > size.coerceAtLeast(1)) gone.add(removeAt(lastIndex))
    return gone
}

/** One step back. */
fun MutableList<Screen>.pop(): List<Screen> = keep(size - 1)

fun MutableList<Screen>.toRoot(): List<Screen> = keep(1)

/** Shows a note on top of what is showing; one already open further down is gone back to instead, as a screen can be in the stack only once. */
fun MutableList<Screen>.openNote(id: String): List<Screen> {
    val at = indexOf(Screen.Page(id))
    if (at >= 0) return keep(at + 1)
    add(Screen.Page(id))
    return emptyList()
}

/** Shows a note straight over the tabs, for one that arrives from outside (a share, a reminder). */
fun MutableList<Screen>.openOnly(id: String): List<Screen> {
    if (size == 2 && this[1] == Screen.Page(id)) return emptyList()
    val gone = toRoot()
    add(Screen.Page(id))
    return gone - Screen.Page(id)
}

/** Shows a tag's canvas straight over the tabs. */
fun MutableList<Screen>.openCanvas(tag: String): List<Screen> {
    if (size > 1 && this[1] == Screen.Canvas(tag)) return keep(2)
    val gone = toRoot()
    add(Screen.Canvas(tag))
    return gone
}
