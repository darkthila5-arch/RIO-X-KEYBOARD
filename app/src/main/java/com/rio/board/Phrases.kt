package com.rio.board

/** Short Singlish word -> ready Sinhala sentences shown in the suggestion bar. */
object Phrases {
    private val map = mapOf(
        "adarei" to listOf("ආදරෙයි ❤️", "මම ඔයාට ගොඩක් ආදරෙයි ❤️"),
        "gm" to listOf("සුබ උදෑසනක් ☀️", "Good morning 🌸"),
        "gn" to listOf("සුබ රාත්‍රියක් 🌙", "හොඳට නිදාගන්න 😴"),
        "kohomada" to listOf("කොහොමද? 😊", "කොහොමද ඉතින්?"),
        "sorry" to listOf("සමාවෙන්න 🥺", "මට සමාවෙන්න"),
        "thanks" to listOf("ස්තූතියි 🙏", "ගොඩක් ස්තූතියි ❤️")
    )
    fun of(key: String): List<String> = map[key].orEmpty()
}
