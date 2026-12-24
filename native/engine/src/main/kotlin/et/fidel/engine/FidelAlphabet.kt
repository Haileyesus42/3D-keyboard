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

    /**
     * Six rows keep their wa form in a separate labialised block (ቈ ቊ ቋ …),
     * and the slot after their seventh order holds a rare Ge'ez "oa" form
     * instead (ቇ, ኯ, ጏ) or nothing at all. Map those rows to the real wa form.
     */
    private val labialisedWa = mapOf(
        0x1240 to 0x124B, // ቀ -> ቋ
        0x1250 to 0x125B, // ቐ -> ቛ
        0x1280 to 0x128B, // ኀ -> ኋ
        0x12A8 to 0x12B3, // ከ -> ኳ
        0x12B8 to 0x12C3, // ኸ -> ዃ
        0x1308 to 0x1313, // ገ -> ጓ
    )

    /** Whether a consonant has a wa letter. ወ and የ have none that anyone writes. */
    fun hasWa(firstCodePoint: Int): Boolean = firstCodePoint != 0x12C8 && firstCodePoint != 0x12E8

    /** Returns the eight forms of a consonant row, in order 1..7 then wa. */
    fun row(firstCodePoint: Int): List<String> =
        (0 until 8).map { order -> syllable(firstCodePoint, order) }

    fun syllable(firstCodePoint: Int, order: Int): String {
        val codePoint = if (order == ORDER_WA) {
            labialisedWa[firstCodePoint] ?: (firstCodePoint + order)
        } else {
            firstCodePoint + order
        }
        return String(Character.toChars(codePoint))
    }
}
