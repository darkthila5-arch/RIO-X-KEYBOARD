package com.rio.board

import android.content.SharedPreferences
import org.json.JSONArray
import java.util.Random

/**
 * RIO STYLES: a decoration that is added to every word you type.
 *
 * Two kinds:
 *  - FRONT style (the old kind): goes in front of the word.
 *      "《💗⃝⃘̬͞🍓⃘ٜٜٜ̬͠🎧⃞─⬣" + hello  ->  《💗⃝⃘̬͞🍓⃘ٜٜٜ̬͠🎧⃞─⬣hello
 *  - TAIL style (new): starts with "tail:" and goes right AFTER the word, when you press space.
 *      "tail:─⌈🎈⭐💗⌉》"  +  "hello world"  ->  hello─⌈🎈⭐💗⌉》 world─⌈🎈⭐💗⌉》
 *    Write {e} anywhere in a tail and every word gets a different random emoji there:
 *      "tail:─⌈{e}{e}{e}⌉》"  ->  hello─⌈🍒🎀💗⌉》 world─⌈🦋🍭💎⌉》
 */
object RioStyles {
    const val TAIL = "tail:"
    private const val SLOT = "{e}"

    val builtIn: List<String> = listOf(
        "《💗⃝⃘̬͞🍓⃘ٜٜٜ̬͠🎧⃞─⬣",
        "《💗⃝⃘̬͞🧸⃘ٜٜٜ̬͠🍿⃞─⬣",
        // tails (after the word)
        TAIL + "─⌈{e}{e}{e}⌉》",
        TAIL + "─⌈🎈⭐💗⌉》",
        TAIL + "⋆｡˚{e}˚｡⋆",
        TAIL + " ᵔᴗᵔ{e}{e}"
    )

    private val pool = listOf(
        "💗", "💖", "💕", "💞", "🎀", "🍒", "🍓", "🍇", "🍭", "🍩", "🍪", "🧸", "🦋", "🌸", "🌷", "🌼",
        "⭐", "🌟", "✨", "💫", "🎈", "🎧", "💎", "🌙", "🍀", "🐰", "🐼", "🐻", "🍑", "🍰", "🧁", "🫧"
    )

    private val rnd = Random()

    private const val KEY_CUSTOM = "rio_styles"
    private const val KEY_SELECTED = "rio_style_sel"
    const val MAX_LEN = 60

    fun custom(prefs: SharedPreferences): MutableList<String> {
        val out = ArrayList<String>()
        try {
            val arr = JSONArray(prefs.getString(KEY_CUSTOM, "[]") ?: "[]")
            for (i in 0 until arr.length()) {
                val s = arr.getString(i)
                if (s.isNotEmpty()) out.add(s)
            }
        } catch (e: Exception) {
        }
        return out
    }

    fun saveCustom(prefs: SharedPreferences, list: List<String>) {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        prefs.edit().putString(KEY_CUSTOM, arr.toString()).apply()
    }

    /** built-in styles first, then the ones the user added. */
    fun all(prefs: SharedPreferences): List<String> = builtIn + custom(prefs)

    /** -1 = off */
    fun selected(prefs: SharedPreferences): Int = prefs.getInt(KEY_SELECTED, -1)

    fun select(prefs: SharedPreferences, index: Int) {
        prefs.edit().putInt(KEY_SELECTED, index).apply()
    }

    fun name(index: Int): String = "RIO STYLE ${index + 1}"

    fun name(index: Int, style: String): String =
        if (isTail(style)) "RIO TAIL ${index + 1}" else name(index)

    // ---------------- tail styles ----------------

    fun isTail(style: String): Boolean = style.startsWith(TAIL)

    /** The text that goes after a word (every {e} becomes a random emoji). */
    fun makeTail(style: String): String {
        var t = style.removePrefix(TAIL)
        while (true) {
            val i = t.indexOf(SLOT)
            if (i < 0) break
            t = t.substring(0, i) + pool[rnd.nextInt(pool.size)] + t.substring(i + SLOT.length)
        }
        return t
    }

    /**
     * How many characters at the end of [before] are a tail of this style (0 = none).
     * Used so one backspace removes the whole tail.
     */
    fun tailLength(style: String, before: String): Int {
        if (!isTail(style) || before.isEmpty()) return 0
        val body = style.removePrefix(TAIL)
        val first = body.indexOf(SLOT)
        if (first < 0) return if (before.endsWith(body)) body.length else 0
        val head = body.substring(0, first)
        val tailEnd = body.substring(body.lastIndexOf(SLOT) + SLOT.length)
        if (tailEnd.isNotEmpty() && !before.endsWith(tailEnd)) return 0
        if (head.isEmpty()) return 0
        val i = before.lastIndexOf(head)
        if (i < 0) return 0
        val len = before.length - i
        return if (len <= MAX_LEN + 40) len else 0
    }

    /** Text shown in the style lists. */
    fun preview(style: String): String =
        if (isTail(style)) "hello" + makeTail(style) + " world" + makeTail(style)
        else style + "hello " + style + "world"
}
