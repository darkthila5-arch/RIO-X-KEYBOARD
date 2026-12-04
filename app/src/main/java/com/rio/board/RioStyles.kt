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
 *    Write {r} for a whole random "video style" cluster (enclosing marks + emoji), different on every word:
 *      "tail:{r}"  ->  අම්මා⃝꙲⃞⃢ཽ🍒⃞🍊   අක්කා⃝҉💐⃟💐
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
        TAIL + "{r}",
        TAIL + "─⌈{e}{e}{e}⌉》",
        TAIL + "─⌈🎈⭐💗⌉》",
        TAIL + "⋆｡˚{e}˚｡⋆",
        TAIL + " ᵔᴗᵔ{e}{e}"
    )

    private val pool = listOf(
        "💗", "💖", "💕", "💞", "🎀", "🍒", "🍓", "🍇", "🍭", "🍩", "🍪", "🧸", "🦋", "🌸", "🌷", "🌼",
        "⭐", "🌟", "✨", "💫", "🎈", "🎧", "💎", "🌙", "🍀", "🐰", "🐼", "🐻", "🍑", "🍰", "🧁", "🫧"
    )

    // enclosing / combining marks that wrap the emoji next to them (the "video look")
    private val marks = listOf(
        "\u20DD", "\uA672", "\u20DE", "\u20E2", "\u0F7D", "\u0489",
        "\u20DF", "\u20E3", "\u20E0", "\u20E4", "\uA670", "\uA671"
    )
    private val extraEmoji = listOf("🍊", "💐", "🌺", "🍋", "🍎", "🍉", "🌹", "🦄", "🍬", "🥀", "🍡", "🐣")

    private val rnd = Random()
    private val recent = ArrayList<String>()       // last tails made, so one backspace can remove a random one

    private fun emoji(): String {
        val i = rnd.nextInt(pool.size + extraEmoji.size)
        return if (i < pool.size) pool[i] else extraEmoji[i - pool.size]
    }

    private fun mark(): String = marks[rnd.nextInt(marks.size)]

    /** e.g. ⃝꙲⃞⃢ཽ🍒⃞🍊  or  ⃝҉💐⃟💐 : 1-3 marks, an emoji, then 1-2 times (mark + emoji). */
    fun cluster(): String {
        val sb = StringBuilder()
        repeat(1 + rnd.nextInt(3)) { sb.append(mark()) }
        sb.append(emoji())
        repeat(1 + rnd.nextInt(2)) { sb.append(mark()).append(emoji()) }
        return sb.toString()
    }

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
    fun makeTail(style: String, record: Boolean = true): String {
        var t = style.removePrefix(TAIL)
        while (true) {
            val i = t.indexOf("{r}")
            if (i < 0) break
            t = t.substring(0, i) + cluster() + t.substring(i + 3)
        }
        while (true) {
            val i = t.indexOf(SLOT)
            if (i < 0) break
            t = t.substring(0, i) + emoji() + t.substring(i + SLOT.length)
        }
        if (record) remember(t)
        return t
    }

    /** Remember a tail that was typed into a text box, so one backspace can remove all of it. */
    fun remember(t: String) {
        if (t.isEmpty()) return
        recent.remove(t)
        recent.add(t)
        if (recent.size > 80) recent.removeAt(0)
    }

    /** Length of a recently typed tail at the end of [before] (0 = none), whatever style is selected. */
    fun recentTailLength(before: String): Int {
        var best = 0
        for (t in recent) if (t.length > best && before.endsWith(t)) best = t.length
        return best
    }

    /** Marks that stick to the letter before them (fancy letters, enclosing marks). */
    private fun isStickyMark(cp: Int): Boolean =
        cp in 0x0300..0x036F || cp in 0x20D0..0x20FF || cp in 0xA670..0xA672 || cp == 0x0489 || cp == 0x0F7D

    /** How many UTF-16 units one backspace removes at the end of [s]: a letter together with the marks on it. */
    fun lastUnitLength(s: String): Int {
        if (s.isEmpty()) return 1
        var k = s.length
        var marks = false
        while (k > 0) {
            val cp = s.codePointBefore(k)
            if (!isStickyMark(cp)) break
            k -= Character.charCount(cp)
            marks = true
        }
        if (k > 0) k -= Character.charCount(s.codePointBefore(k))
        else if (!marks) return 1
        return s.length - k
    }

    /** True if [c] can carry a tail: the end of a word (letter, digit, Sinhala sign). */
    fun endsWord(text: String): Boolean {
        if (text.isEmpty()) return false
        val cp = text.codePointBefore(text.length)
        val t = Character.getType(cp)
        return Character.isLetterOrDigit(cp) ||
            t == Character.NON_SPACING_MARK.toInt() || t == Character.COMBINING_SPACING_MARK.toInt()
    }

    /**
     * How many characters at the end of [before] are a tail of this style (0 = none).
     * Used so one backspace removes the whole tail.
     */
    fun tailLength(style: String, before: String): Int {
        if (!isTail(style) || before.isEmpty()) return 0
        // a tail made a moment ago (works for random ones too); the longest match wins
        val best = recentTailLength(before)
        if (best > 0) return best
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
        if (isTail(style)) "hello" + makeTail(style, false) + " world" + makeTail(style, false)
        else style + "hello " + style + "world"
}
