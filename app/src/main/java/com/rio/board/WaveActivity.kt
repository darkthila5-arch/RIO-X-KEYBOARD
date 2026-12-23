package com.rio.board

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Love wave message maker.
 *   🎀ආදරෙයි💗 14%
 *    🎀ආදරෙයි💗 14%
 *      🎀ආදරෙයි💗 15%   ... up to 100%
 * One single message: every line is the same word with a percent that keeps growing,
 * and each line is pushed to the right by a different amount so the lines draw a wave.
 *   1) type the word / name
 *   2) pick the emojis, the percent range and the wave size
 *   3) Put in chat (or Put in chat & send)
 */
class WaveActivity : Activity() {

    companion object {
        val HEARTS = listOf("❤️", "🧡", "💛", "💚", "💙", "💜", "🩷")
        const val MAX_REPEAT = 5          // most lines for one percent
        const val MAX_WIDTH = 12          // widest push to the right (in blank characters)
        private const val BLANK = '\u2800' // invisible character WhatsApp keeps (same one the Blank message tool uses)

        /**
         * Builds the whole message.
         * [from]..[to] percent (counts down when from > to), [repeat] lines for each percent,
         * [width] = biggest indent, [period] = how many lines one full wave takes.
         */
        fun build(
            label: String, pre: String, post: String,
            from: Int, to: Int, repeat: Int, width: Int, period: Int
        ): String {
            val a = from.coerceIn(0, 1000)
            val b = to.coerceIn(0, 1000)
            val rep = repeat.coerceIn(1, MAX_REPEAT)
            val w = width.coerceIn(0, MAX_WIDTH)
            val p = period.coerceIn(4, 60)
            val word = label.replace(Regex("\\s*[\\r\\n]+\\s*"), " ").trim()
            val step = if (b >= a) 1 else -1
            val sb = StringBuilder()
            var i = 0
            var pct = a
            while (true) {
                for (r in 0 until rep) {
                    // starts at 0 and swings smoothly between 0 and w
                    val k = ((sin(2.0 * PI * i / p - PI / 2) + 1.0) / 2.0 * w).roundToInt()
                    if (i > 0) sb.append('\n')
                    for (n in 0 until k) sb.append(BLANK)
                    sb.append(pre).append(word).append(post).append(' ').append(pct).append('%').append(HEARTS[i % HEARTS.size])
                    i++
                }
                if (pct == b) break
                pct += step
            }
            return sb.toString()
        }
    }

    private val BG = 0xFF14141A.toInt()
    private val CHIP = 0xFF2A2A35.toInt()
    private val ACCENT = 0xFFFF4D8D.toInt()
    private val d by lazy { resources.displayMetrics.density }

    private lateinit var wordField: EditText
    private lateinit var preField: EditText
    private lateinit var postField: EditText
    private lateinit var fromField: EditText
    private lateinit var toField: EditText
    private lateinit var repField: EditText
    private lateinit var widthField: EditText
    private lateinit var periodField: EditText
    private lateinit var preview: TextView
    private lateinit var countView: TextView

    private fun dp(v: Int) = (v * d).toInt()

    private fun box(color: Int, r: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(r).toFloat()
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.statusBarColor = BG
        window.navigationBarColor = BG
        val whole = intent.getBooleanExtra("whole", false)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(BG)
            isVerticalScrollBarEnabled = false
        }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(28))
        }
        scroll.addView(col)

        col.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(TextView(this@WaveActivity).apply {
                text = "\u2190"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
                setPadding(dp(4), dp(4), dp(14), dp(4))
                setOnClickListener { finish() }
            })
            addView(TextView(this@WaveActivity).apply {
                text = "Love wave message"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
                typeface = Typeface.DEFAULT_BOLD
            })
        })

        fun label(t: String) = TextView(this).apply {
            text = t
            setTextColor(0xFF9AA3C0.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(4), dp(14), 0, dp(6))
        }

        fun field(hint: String, text: String, number: Boolean) = EditText(this).apply {
            this.hint = hint
            setHintTextColor(Color.GRAY)
            setTextColor(Color.WHITE)
            setText(text)
            inputType = if (number) InputType.TYPE_CLASS_NUMBER else InputType.TYPE_CLASS_TEXT
            setSingleLine(true)
            background = box(CHIP, 12)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
                override fun onTextChanged(s: CharSequence?, st: Int, bf: Int, c: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    if (::preview.isInitialized) refresh()
                }
            })
        }

        // a small box with a title on top, used side by side in a row
        fun cell(title: String, f: EditText, weight: Float = 1f) = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight)
                .apply { setMargins(dp(3), 0, dp(3), 0) }
            addView(TextView(this@WaveActivity).apply {
                text = title
                setTextColor(0xFF9AA3C0.toInt())
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                setPadding(dp(4), dp(10), 0, dp(4))
            })
            addView(f)
        }

        fun row(vararg cells: LinearLayout) = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            cells.forEach { addView(it) }
        }

        col.addView(label("1.  The word or name"))
        wordField = field("e.g. ආදරෙයි  or  a name", intent.getStringExtra("text") ?: "", false)
        col.addView(wordField)

        col.addView(label("2.  Look"))
        preField = field("", "\uD83C\uDF80", false)          // 🎀
        postField = field("", "\uD83D\uDC97", false)         // 💗
        col.addView(row(cell("Before the word", preField), cell("After the word", postField)))

        fromField = field("", "1", true)
        toField = field("", "100", true)
        repField = field("", "3", true)
        col.addView(row(cell("Start %", fromField), cell("End %", toField), cell("Lines per %", repField)))

        widthField = field("", "4", true)
        periodField = field("", "16", true)
        col.addView(row(cell("Wave width (0-$MAX_WIDTH)", widthField), cell("Lines per wave", periodField)))

        col.addView(label("Preview"))
        preview = TextView(this).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            background = box(CHIP, 12)
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        col.addView(preview)
        countView = TextView(this).apply {
            setTextColor(0xFF9AA3C0.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setPadding(dp(4), dp(6), dp(4), 0)
        }
        col.addView(countView)

        fun button(t: String, primary: Boolean, onClick: () -> Unit) = TextView(this).apply {
            text = t
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            typeface = Typeface.DEFAULT_BOLD
            background = box(if (primary) ACCENT else CHIP, 14)
            setPadding(dp(16), dp(14), dp(16), dp(14))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(12) }
            setOnClickListener { onClick() }
        }

        col.addView(button("3.  Put in chat", false) { done(whole, false) })
        col.addView(button("Put in chat & send", true) { done(whole, true) })
        col.addView(TextView(this).apply {
            text = "It becomes one long message. The lines are pushed to the right by invisible characters, so WhatsApp shows them as a wave."
            setTextColor(0xFF9AA3C0.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setPadding(dp(4), dp(14), dp(4), 0)
        })
        setContentView(scroll)
        refresh()
        wordField.requestFocus()
    }

    private fun num(f: EditText, def: Int): Int = f.text.toString().trim().toIntOrNull() ?: def

    private fun make(): String = build(
        wordField.text.toString(), preField.text.toString(), postField.text.toString(),
        num(fromField, 1), num(toField, 100), num(repField, 3), num(widthField, 4), num(periodField, 16)
    )

    /** Shows the first lines of the message and how many lines it has. */
    private fun refresh() {
        val text = make()
        val lines = text.split('\n')
        // blank characters show as a gap; replace with spaces so the preview wave is visible
        val shown = lines.take(12).joinToString("\n") { it.replace('\u2800', '\u2007') }
        preview.text = if (lines.size > 12) shown + "\n\u2026" else shown
        countView.text = "${lines.size} lines"
    }

    private fun done(whole: Boolean, send: Boolean) {
        if (wordField.text.isNullOrBlank()) {
            Toast.makeText(this, "Type the word or name first", Toast.LENGTH_SHORT).show()
            return
        }
        val service = RioBoardService.instance
        if (service == null) {
            Toast.makeText(this, "Open the keyboard in a chat first, then try again", Toast.LENGTH_SHORT).show()
            return
        }
        service.readMoreInsert(make(), whole, send)
        finish()
    }
}
