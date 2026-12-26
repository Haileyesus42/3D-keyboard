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
     * Seven rows keep their wa form in a separate labialised block (ቈ ቊ ቋ …),
     * and the slot after their seventh order holds a rare Ge'ez "oa" form
     * instead (ሇ, ቇ, ኯ, ጏ) or nothing at all. Map those rows to the real wa
     * form. ሀ has none of its own: people write ኋ, as in በኋላ.
     */
    private val labialisedWa = mapOf(
        0x1200 to 0x128B, // ሀ -> ኋ
        0x1240 to 0x124B, // ቀ -> ቋ
        0x1250 to 0x125B, // ቐ -> ቛ
        0x1280 to 0x128B, // ኀ -> ኋ
        0x12A8 to 0x12B3, // ከ -> ኳ
        0x12B8 to 0x12C3, // ኸ -> ዃ
        0x1308 to 0x1313, // ገ -> ጓ
    )

    /** The Latin letters that type each consonant, by the first code point of its row. */
    private val consonantSpellings = mapOf(
        0x1200 to "h", 0x1208 to "l", 0x1210 to "H", 0x1218 to "m", 0x1228 to "r", 0x1230 to "s", 0x1238 to "sh",
        0x1240 to "q", 0x1250 to "Q", 0x1260 to "b", 0x1268 to "v", 0x1270 to "t", 0x1278 to "ch", 0x1290 to "n",
        0x1298 to "ny", 0x12A0 to "", 0x12A8 to "k", 0x12B8 to "kh", 0x12C8 to "w", 0x12D8 to "z", 0x12E0 to "zh", 0x12E8 to "y",
        0x12F0 to "d", 0x1300 to "j", 0x1308 to "g", 0x1320 to "T", 0x1328 to "C", 0x1330 to "P", 0x1338 to "ts",
        0x1348 to "f", 0x1350 to "p",
    )
    private val vowelSpellings = listOf("e", "u", "i", "a", "ie", "", "o", "ua")

    /** አ begins a word: a is አ (ኣ in Tigrinya), e is እ, and ኧረ is written ere. */
    private val initialSpellings = listOf("a", "u", "i", "a", "ie", "e", "o", "e")

    /** How a letter is typed in Latin letters: se for ሰ, sie for ሴ, s for ስ, sua for ሷ. */
    fun spelling(firstCodePoint: Int, order: Int): String {
        val consonant = consonantSpellings.getValue(firstCodePoint)
        return if (consonant.isEmpty()) initialSpellings[order] else consonant + vowelSpellings[order]
    }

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
