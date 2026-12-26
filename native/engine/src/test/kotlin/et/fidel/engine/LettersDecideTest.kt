package et.fidel.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The letters typed decide what is written: se is ሰ and sie is ሴ, whatever
 * was typed before. What the user has written before comes next in the bar.
 */
class LettersDecideTest {
    private val words = WordList.loadAmharicDefault()
    private val amharic = Transliterator(Lexicon.loadDefault(), wordList = { words })
    private val tigrinya = Transliterator(Lexicon.loadTigrinyaDefault(), initialAGlottalOrder = FidelAlphabet.ORDER_A)
    private val engines = mapOf(
        "Amharic" to amharic,
        "Amharic while its words load" to Transliterator.default(),
        "Tigrinya" to tigrinya,
    )

    /** Written out here on purpose, not taken from the engine. */
    private val consonants = mapOf(
        "h" to 'ሀ', "l" to 'ለ', "H" to 'ሐ', "m" to 'መ', "r" to 'ረ', "s" to 'ሰ', "sh" to 'ሸ', "x" to 'ሸ', "q" to 'ቀ',
        "Q" to 'ቐ', "b" to 'በ', "v" to 'ቨ', "t" to 'ተ', "ch" to 'ቸ', "c" to 'ቸ', "n" to 'ነ', "ny" to 'ኘ', "gn" to 'ኘ',
        "k" to 'ከ', "kh" to 'ኸ', "w" to 'ወ', "z" to 'ዘ', "zh" to 'ዠ', "y" to 'የ', "d" to 'ደ', "j" to 'ጀ', "g" to 'ገ',
        "T" to 'ጠ', "C" to 'ጨ', "P" to 'ጰ', "S" to 'ጸ', "ts" to 'ጸ', "f" to 'ፈ', "p" to 'ፐ',
    )
    private val vowels = mapOf("e" to 0, "u" to 1, "i" to 2, "a" to 3, "ie" to 4, "E" to 4, "o" to 6)

    private fun learned(vararg spellings: Pair<String, String>, times: Int = 1) = PersonalWords().apply {
        repeat(times) { for ((latin, fidel) in spellings) learn(latin, fidel) }
    }

    private fun Transliterator.offers(latin: String, personal: PersonalWords = PersonalWords.NONE) =
        candidates(latin, personal = personal, limit = 4)

    @Test
    fun `a consonant and a vowel write their letter`() {
        for ((name, engine) in engines) {
            val wrong = consonants.flatMap { (latin, first) ->
                vowels.mapNotNull { (vowel, order) ->
                    val letter = (first + order).toString()
                    val written = engine.offers(latin + vowel).first()
                    if (written == letter) null else "$latin$vowel is $written, not $letter"
                }
            }
            assertTrue("$name: ${wrong.size} wrong: $wrong", wrong.isEmpty())
        }
    }

    @Test
    fun `se stays the first vowel after writing the fifth`() {
        for ((name, engine) in engines) for ((latin, first) in consonants) {
            val plain = first.toString()
            val fifth = (first + 4).toString()
            // Written once with ie, or picked for the plain e again and again,
            // which phones have saved from the time when se turned into ሴ.
            for (own in listOf(learned("${latin}ie" to fifth), learned("${latin}ie" to fifth, "${latin}e" to fifth, times = 20))) {
                val offers = engine.offers("${latin}e", own)
                assertEquals("$name: ${latin}e -> $offers", plain, offers.first())
                assertEquals("$name: ${latin}ie", fifth, engine.offers("${latin}ie", own).first())
            }
            val offers = engine.offers("${latin}e", learned("${latin}e" to fifth))
            assertEquals("$name: the letter picked before is next to it: $offers", fifth, offers[1])
        }
    }

    @Test
    fun `a word written with other letters does not take the place of what is typed`() {
        // ሴራ (a plot) once typed siera must not replace ስራ (work).
        val offers = amharic.offers("sera", learned("siera" to "ሴራ", times = 5))
        assertEquals("$offers", "ስራ", offers.first())
        assertTrue("$offers", "ሴራ" in offers)
    }

    @Test
    fun `your own choice for the same letters comes first`() {
        assertEquals("ሰራ", amharic.offers("sera", learned("sera" to "ሰራ")).first())
        // The letters cannot spell this one exactly, but it is what they meant.
        assertEquals("መንስኤ", amharic.offers("mensie", learned("mensie" to "መንስኤ")).first())
    }

    @Test
    fun `a longer word tapped early is offered next, not written by space`() {
        for ((typed, tapped, spelled) in listOf(Triple("bet", "ቤተሰቤ", "ቤት"), Triple("se", "ሰው", "ሰ"), Triple("sela", "ሰላምታ", "ሰላ"))) {
            val offers = amharic.offers(typed, learned(typed to tapped, times = 5))
            assertEquals("$typed -> $offers", listOf(spelled, tapped), offers.take(2))
        }
    }

    @Test
    fun `two letters that write one consonant are read together`() {
        val expected = mapOf(
            tigrinya to mapOf(
                "shemey" to "ሸመይ", "alekha" to "ኣለኻ", "tkhewn" to "ትኸውን", "sienti" to "ሴንቲ", "tsaeda" to "ጻእዳ", "ie" to "ኤ",
            ),
            amharic to mapOf("mesheta" to "መሸታ", "shemsu" to "ሸምሱ", "tsehay" to "ጸሃይ", "chika" to "ጭቃ"),
        )
        for ((engine, cases) in expected) for ((latin, fidel) in cases) {
            assertEquals("$latin -> ${engine.offers(latin)}", fidel, engine.offers(latin).first())
        }
    }

    @Test
    fun `real words still win where two readings are possible`() {
        val cases = mapOf(
            "gn" to "ግን", "degnet" to "ደግነት", "dua" to "ዱአ", "tswa" to "ጽዋ", "hwa" to "ህዋ", "hua" to "ኋ", "behuala" to "በኋላ",
            "tena" to "ጤና", "endet" to "እንዴት", "bet" to "ቤት", "new" to "ነው",
        )
        for ((latin, fidel) in cases) assertEquals("$latin -> ${amharic.offers(latin)}", fidel, amharic.offers(latin).first())
    }

    @Test
    fun `the letters shown under the Fidel keys are the ones that type them`() {
        for (base in consonants.values.map { it.code }.distinct()) for ((order, form) in FidelAlphabet.row(base).withIndex()) {
            val wa = order == FidelAlphabet.ORDER_WA
            if (wa && !FidelAlphabet.hasWa(base)) continue
            val latin = FidelAlphabet.spelling(base, order)
            for ((name, engine) in engines) {
                // A real word may come before a wa letter: dua is ዱአ, then ዷ.
                val offers = engine.offers(latin)
                assertTrue("$name: $latin under $form gives $offers", form in offers.take(if (wa) 2 else 1))
            }
        }
        for ((name, engine) in engines) {
            val vowels = if (name == "Tigrinya") "ኣኡኢኣኤእኦ" else "አኡኢአኤእኦ"
            val written = vowels.indices.map { engine.offers(FidelAlphabet.spelling('አ'.code, it)).first() }
            assertEquals(name, vowels, written.joinToString(""))
        }
    }
}
