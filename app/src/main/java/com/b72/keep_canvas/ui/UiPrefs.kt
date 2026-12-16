package com.b72.keep_canvas.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import kotlin.reflect.KProperty

/** A setting that is read like any Compose state and written straight through to the phone, so it is still there next launch. */
class IntPref(private val key: String, def: Int) {
    private var st by mutableIntStateOf(def)
    internal fun load(sp: SharedPreferences) { st = sp.getInt(key, st) }
    val value: Int get() = st
    operator fun getValue(t: Any?, p: KProperty<*>): Int = st
    operator fun setValue(t: Any?, p: KProperty<*>, v: Int) { st = v; UiPrefs.save(key, v) }
    fun set(v: Int) { st = v; UiPrefs.save(key, v) }
}

/** Like [IntPref] but only for as long as the app runs: nothing is written to the phone. */
class MemInt(def: Int) {
    private var st by mutableIntStateOf(def)
    operator fun getValue(t: Any?, p: KProperty<*>): Int = st
    operator fun setValue(t: Any?, p: KProperty<*>, v: Int) { st = v }
    fun set(v: Int) { st = v }
}

/**
 * Where the Library was left, so that opening an item and coming back lands on the same one. Kept in memory only, and cleared when the
 * Library tab is left, so it starts again from the first item after another screen or a new launch.
 */
object LibraryPos {
    val film = MemInt(0)
    val book = MemInt(0)
    /** The status filter (to read, reading...) on the shelf. */
    val stage = MemInt(-1)
    /** The focused item of each shelf that scrolls sideways, by shelf. */
    val row = androidx.compose.runtime.mutableStateMapOf<Int, Int>()
    fun reset() {
        film.set(0); book.set(0); stage.set(-1); row.clear()
    }
}

/**
 * What the app remembers about where you were: the tab, the shelf and the place on it, how the notes are laid out. These live here, not
 * in a screen, because a screen that is left (to open a note, say) forgets everything it held, and back must return to the same place.
 */
object UiPrefs {
    private var sp: SharedPreferences? = null
    val tab = IntPref("tab", 0)
    val shelf = IntPref("shelf", 0)
    val cube = IntPref("cube", 0)
    val hub = IntPref("hub", 0)
    val cols = IntPref("cols", 2)
    val sort = IntPref("sort", 0)
    val boardGrid = IntPref("boardGrid", 1)
    val artifactTab = IntPref("artifactTab", 0)
    val shotTab = IntPref("shotTab", 0)
    /** 1: a title reshapes (size and width axis) between its tile and its page; 0: it is only scaled. */
    val titleMorph = IntPref("titleMorph", 1)
    val saveShots = IntPref("saveShots", 1)
    /** Which typefaces a title may be set in when the app picks (1 = allowed): Google Sans Flex, Roboto Flex, Instrument Serif. */
    val faceSans = IntPref("faceSans", 1)
    val faceRf = IntPref("faceRf", 1)
    val faceSerif = IntPref("faceSerif", 0)
    /** 1: photos on a note page are tinted in the page's colour (duotone); 0: shown as taken. */
    val duotone = IntPref("duotone", 1)
    /** 1: the journal profile sets its text in a handwriting-like face (when the app has it); 0: the usual body font. */
    val journalFont = IntPref("journalFont", 1)
    /** 1: a note page is a card inset from the screen on a frame (black in the dark theme); 0: the page fills the screen. */
    val noteInset = IntPref("noteInset", 1)
    /** Debug builds only: the insights strip. */
    val insights = IntPref("insights", 0)
    /** 1 once the first-look tips on Home have been dismissed. */
    val tipsSeen = IntPref("tipsSeen", 0)
    /** 0 follows the phone, 1 is always light, 2 always dark. */
    val themeMode = IntPref("themeMode", 0)
    /** 1 takes the colours from the wallpaper (Android 12 and up); 0 uses B-72's own. */
    val dynamic = IntPref("dynamic", 1)
    /** 1 moves a ticked checklist item down below the open ones, as Keep does. */
    val tickedSink = IntPref("tickedSink", 1)

    /** The last few searches that led to a note, newest first. */
    var recents by androidx.compose.runtime.mutableStateOf(listOf<String>())
        private set
    fun pushRecent(q: String) {
        val v = q.trim()
        if (v.length < 2) return
        recents = (listOf(v) + recents.filterNot { it.equals(v, true) }).take(6)
        sp?.edit()?.putString("recents", recents.joinToString("\u001f"))?.apply()
    }
    fun clearRecents() { recents = emptyList(); sp?.edit()?.remove("recents")?.apply() }

    fun init(ctx: Context) {
        if (sp != null) return
        val p = ctx.applicationContext.getSharedPreferences("b72_ui", Context.MODE_PRIVATE)
        sp = p
        listOf(tab, shelf, cube, hub, cols, sort, boardGrid, artifactTab, shotTab, titleMorph, saveShots, faceSans, faceRf, faceSerif, duotone, journalFont, noteInset, insights, tipsSeen, themeMode, dynamic, tickedSink).forEach { it.load(p) }
        Insights.shown = insights.value == 1
        recents = p.getString("recents", "").orEmpty().split('\u001f').filter { it.isNotBlank() }
    }
    fun setInsights(on: Boolean) { sp?.edit()?.putInt("insights", if (on) 1 else 0)?.apply() }
    internal fun save(key: String, v: Int) { sp?.edit()?.putInt(key, v)?.apply() }
}
