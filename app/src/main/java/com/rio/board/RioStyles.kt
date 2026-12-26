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

    /**
     * MIX style: "mix:" + combining marks, optionally followed by {e}. The marks sit on every letter
     * of a finished word, and {e} adds a random emoji after it.
     */
    const val MIX = "mix:"

    val builtIn: List<String> = listOf(
        MIX + "\u0339\u0300\u034A\u035E\u0488",
        MIX + "\u0339\u0300\u034A\u035E\u0488" + SLOT,
        MIX + "\uA672\u0489",
        MIX + "\u035C\u0361" + SLOT,
        MIX + "\u0330\u0303",
        MIX + "\u20DD" + SLOT
    )

    /** Marks offered when building a style. */
    val buildMarks = listOf(
        "\u0339", "\u0300", "\u034A", "\u035E", "\u0488", "\u0489", "\uA672", "\u0336", "\u0338", "\u0330",
        "\u0303", "\u0307", "\u0308", "\u030A", "\u035C", "\u0361", "\u20DD", "\u20DE", "\u20DF", "\u20E3"
    )
    const val MAX_MARKS = 8

    fun isMix(style: String): Boolean = style.startsWith(MIX)

    private fun isWordPart(cp: Int): Boolean {
        val t = Character.getType(cp)
        return Character.isLetterOrDigit(cp) || cp == 0x200D ||
            t == Character.NON_SPACING_MARK.toInt() || t == Character.COMBINING_SPACING_MARK.toInt()
    }

    /** The word at the end of [before]; empty when there is none or it already carries style marks. */
    fun lastWord(before: String): String {
        var k = before.length
        while (k > 0) {
            val cp = before.codePointBefore(k)
            if (!isWordPart(cp)) break
            if (isStickyMark(cp) && cp != 0x0F7D) return ""
            k -= Character.charCount(cp)
        }
        return before.substring(k)
    }

    /** Puts the marks after each whole letter (a Sinhala consonant keeps its vowel signs together). */
    fun mix(style: String, word: String): String {
        if (word.isEmpty()) return word
        val body = style.removePrefix(MIX)
        val marks = body.replace(SLOT, "")
        val out = StringBuilder()
        var i = 0
        while (i < word.length) {
            val cp = word.codePointAt(i)
            out.appendCodePoint(cp)
            i += Character.charCount(cp)
            val next = if (i < word.length) word.codePointAt(i) else -1
            val t = if (next >= 0) Character.getType(next) else -1
            val joins = next == 0x200D || cp == 0x200D ||
                t == Character.NON_SPACING_MARK.toInt() || t == Character.COMBINING_SPACING_MARK.toInt()
            if (!joins) out.append(marks)
        }
        if (body.contains(SLOT)) out.append(emoji())
        return out.toString()
    }

    private val pool = listOf(
        "💗", "💖", "💕", "💞", "🎀", "🍒", "🍓", "🍇", "🍭", "🍩", "🍪", "🧸", "🦋", "🌸", "🌷", "🌼",
        "⭐", "🌟", "✨", "💫", "🎈", "🎧", "💎", "🌙", "🍀", "🐰", "🐼", "🐻", "🍑", "🍰", "🧁", "🌈"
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

    fun name(index: Int, style: String): String = when {
        isTail(style) -> "RIO TAIL ${index + 1}"
        else -> "RIO STYLE ${index + 1}"
    }

    fun isOn(prefs: SharedPreferences): Boolean = selected(prefs) >= 0

    /** The on/off tick: switching on brings back the style used last. */
    fun setOn(prefs: SharedPreferences, on: Boolean) {
        if (on == isOn(prefs)) return
        if (on) select(prefs, prefs.getInt("rio_style_last", 0).coerceIn(0, all(prefs).size - 1))
        else prefs.edit().putInt("rio_style_last", selected(prefs)).putInt(KEY_SELECTED, -1).apply()
    }

    /** How styles are used: not at all, tapped in the suggestion bar, or put on each word at space. */
    val modes = listOf("Off", "Suggestion bar", "On space")

    fun mode(prefs: SharedPreferences): Int =
        if (isOn(prefs)) 2 else if (prefs.getBoolean("stylesug", true)) 1 else 0

    fun setMode(prefs: SharedPreferences, mode: Int) {
        setOn(prefs, mode == 2)
        prefs.edit().putBoolean("stylesug", mode > 0).apply()
    }

    /** The built-in list changed once: an old selection would now point at a different style. */
    fun upgrade(prefs: SharedPreferences) {
        if (!prefs.getBoolean("rio_mix", false)) {
            prefs.edit().putBoolean("rio_mix", true).remove(KEY_SELECTED).remove("rio_style_last").apply()
        }
    }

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
        cp in 0x0300..0x036F || cp in 0x20D0..0x20FF || cp in 0xA670..0xA672 || cp == 0x0488 || cp == 0x0489 || cp == 0x0F7D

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
        if (isMix(style)) mix(style, "හෙලෝ") + "  " + mix(style, "hello")
        else if (isTail(style)) "hello" + makeTail(style, false) + " world" + makeTail(style, false)
        else style + "hello " + style + "world"
}
