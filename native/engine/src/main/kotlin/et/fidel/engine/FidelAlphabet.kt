package et.fidel.engine

/**
 * The Ethiopic syllable grid used by the transliterator.
 *
 * A consonant row has eight code points: seven vowel orders plus the
 * labialised "wa" form. Unicode lays every row out consecutively, so keeping
 * only the row's first code point avoids a hand-typed table that can drift.
 */
object FidelAlphabet {
    const val ORDER_FIRST = 0
    const val ORDER_U = 1
    const val ORDER_I = 2
    const val ORDER_A = 3
    const val ORDER_E = 4
    const val ORDER_SIXTH = 5
    const val ORDER_O = 6
    const val ORDER_WA = 7

    val monthNames = listOf(
        "መስከረም", "ጥቅምት", "ኅዳር", "ታኅሣሥ", "ጥር", "የካቲት", "መጋቢት",
        "ሚያዝያ", "ግንቦት", "ሰኔ", "ሐምሌ", "ነሐሴ", "ጳጉሜ",
    )

    val dayNames = listOf(
        "እሑድ", "ሰኞ", "ማክሰኞ", "ረቡዕ", "ሐሙስ", "ዓርብ", "ቅዳሜ",
    )

    /** Returns the eight forms of a consonant row, in order 1..7 then wa. */
    fun row(firstCodePoint: Int): List<String> =
        (0 until 8).map { offset ->
            String(Character.toChars(firstCodePoint + offset))
        }

    fun syllable(firstCodePoint: Int, order: Int): String =
        String(Character.toChars(firstCodePoint + order))
}
