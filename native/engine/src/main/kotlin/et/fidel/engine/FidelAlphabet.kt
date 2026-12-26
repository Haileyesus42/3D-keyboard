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

    /** ሀ, and how many code points the letters take from there. */
    private const val FIRST_LETTER = 0x1200
    private const val TABLE = 0x158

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

    /**
     * Letters that sound like another. Writers choose between them (ሠራ or ሰራ,
     * ፀሐይ or ጸሐይ, ዓለም or አለም); the word list keeps one spelling of each word.
     */
    private val soundsLike = mapOf(0x1220 to 0x1230, 0x1340 to 0x1338, 0x12D0 to 0x12A0)

    /** The Latin letters for each consonant, by the first code point of its row. */
    private val consonantSpellings = mapOf(
        0x1200 to "h", 0x1208 to "l", 0x1210 to "H", 0x1218 to "m", 0x1220 to "s", 0x1228 to "r", 0x1230 to "s", 0x1238 to "sh",
        0x1240 to "q", 0x1250 to "Q", 0x1260 to "b", 0x1268 to "v", 0x1270 to "t", 0x1278 to "ch", 0x1280 to "h", 0x1290 to "n",
        0x1298 to "ny", 0x12A0 to "", 0x12A8 to "k", 0x12B8 to "kh", 0x12C8 to "w", 0x12D0 to "", 0x12D8 to "z", 0x12E0 to "zh",
        0x12E8 to "y", 0x12F0 to "d", 0x1300 to "j", 0x1308 to "g", 0x1320 to "T", 0x1328 to "C", 0x1330 to "P", 0x1338 to "ts",
        0x1340 to "ts", 0x1348 to "f", 0x1350 to "p",
    )
    private val vowelSpellings = listOf("e", "u", "i", "a", "ie", "", "o", "ua")

    /** አ begins a word: a is አ (ኣ in Tigrinya), e is እ, and ኧረ is written ere. */
    private val initialSpellings = listOf("a", "u", "i", "a", "ie", "e", "o", "e")

    /** How a letter is typed in Latin letters: se for ሰ, sie for ሴ, s for ስ, sua for ሷ. */
    fun spelling(firstCodePoint: Int, order: Int): String {
        val consonant = consonantSpellings.getValue(firstCodePoint)
        return if (consonant.isEmpty()) initialSpellings[order] else consonant + vowelSpellings[order]
    }

    /** Whether a consonant has a wa letter. ወ, የ, ዐ and ፀ have none that anyone writes. */
    fun hasWa(firstCodePoint: Int): Boolean = firstCodePoint !in WITHOUT_WA
    private val WITHOUT_WA = intArrayOf(0x12C8, 0x12E8, 0x12D0, 0x1340)

    // Looked up for every letter of every word that is compared, so worked out once.
    private val bases = IntArray(TABLE) { index ->
        val code = FIRST_LETTER + index
        labialisedWa.entries.firstOrNull { (base, wa) -> wa == code && base != 0x1200 }?.key ?: (code - index % 8)
    }
    private val folded = CharArray(TABLE) { index ->
        val letter = (FIRST_LETTER + index).toChar()
        val listed = soundsLike[bases[index]] ?: bases[index]
        val order = orderOf(letter)
        syllable(listed, if (listed == 0x12A0 && order == ORDER_A) ORDER_FIRST else order)[0]
    }

    fun isFidel(letter: Char): Boolean = letter.code - FIRST_LETTER in 0 until TABLE

    /** The first code point of the row [letter] belongs to: ሰ for ሴ, ቀ for ቋ. */
    fun baseOf(letter: Char): Int = if (isFidel(letter)) bases[letter.code - FIRST_LETTER] else letter.code

    /** Which form of its consonant [letter] is, 0 for the first. */
    fun orderOf(letter: Char): Int =
        if (labialisedWa.containsValue(letter.code)) ORDER_WA else (letter.code - FIRST_LETTER) % 8

    /** [letter] the way the word list writes it: ሥ as ስ, ፀ as ጸ, and ዐ, ዓ and ኣ as አ. */
    fun fold(letter: Char): Char = if (isFidel(letter)) folded[letter.code - FIRST_LETTER] else letter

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
