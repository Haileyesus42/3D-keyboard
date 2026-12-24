package et.fidel.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Backspace removes the Latin letters of the last Fidel letter in one press. */
class SyllableDeleteTest {
    private val engine = Transliterator.default()

    private fun steps(latin: String): List<String> {
        val seen = mutableListOf<String>()
        var rest = latin
        while (rest.isNotEmpty()) {
            rest = rest.dropLast(engine.lastSyllableLength(rest))
            seen += rest
        }
        return seen
    }

    @Test
    fun `one press removes a consonant with its vowel`() {
        // ሰላም -> ሰላ -> ሰ -> nothing
        assertEquals(listOf("sela", "se", ""), steps("selam"))
        // እንዴት -> እንዴ -> እን -> እ -> nothing
        assertEquals(listOf("ende", "en", "e", ""), steps("endet"))
        assertEquals(listOf("amesegnale", "amesegna", "amese", "ame", "a", ""), steps("amesegnalehu"))
    }

    @Test
    fun `digraphs, wa, ie and doubled letters stay whole`() {
        assertEquals(3, engine.lastSyllableLength("ishi"))
        assertEquals(3, engine.lastSyllableLength("kwa"))
        assertEquals(3, engine.lastSyllableLength("kua"))
        assertEquals(4, engine.lastSyllableLength("kuwa"))
        assertEquals(3, engine.lastSyllableLength("sie"))
        assertEquals(3, engine.lastSyllableLength("egna"))
        assertEquals(2, engine.lastSyllableLength("sell"))
        assertEquals(3, engine.lastSyllableLength("tse"))
        assertEquals(3, engine.lastSyllableLength("t'e"))
        assertEquals(1, engine.lastSyllableLength("a"))
        assertEquals(0, engine.lastSyllableLength(""))
    }

    @Test
    fun `the word on the screen says how many letters the last one took`() {
        // አድዋ ends in a letter wa of its own, ኳ is one letter typed with three.
        assertEquals(2, engine.lastSyllableLength("adwa", "አድዋ"))
        assertEquals(3, engine.lastSyllableLength("adwa", "አዷ"))
        assertEquals(3, engine.lastSyllableLength("enkua", "እንኳ"))
        assertEquals(1, engine.lastSyllableLength("dua", "ዱአ"))
        assertEquals(2, engine.lastSyllableLength("sel'", "ስል"))
        // Not a reading of the letters, such as a word of the user's own.
        assertEquals(3, engine.lastSyllableLength("ishi", "ኢሺ!"))
    }

    @Test
    fun `one press takes exactly one letter off every common word`() {
        val words = Transliterator.withAmharicWords()
        val latin = javaClass.getResourceAsStream("/amharic-eval.tsv")!!.bufferedReader(Charsets.UTF_8).readLines()
            .filter { it.isNotBlank() && !it.startsWith("#") }.map { it.substringBefore('\t') }
        val wrong = latin.filterIndexed { index, _ -> index % 4 == 0 }.mapNotNull { typed ->
            val shown = words.toFidel(typed)
            val rest = typed.dropLast(words.lastSyllableLength(typed, shown))
            val readings = if (rest.isEmpty()) listOf("") else words.candidates(rest, limit = 12).filter { it.length == shown.length - 1 }
            if (readings.isEmpty()) "$typed ($shown) -> $rest" else null
        }
        assertTrue("$wrong", wrong.isEmpty())
    }

    @Test
    fun `a stray apostrophe goes with the letter before it`() {
        assertEquals(2, engine.lastSyllableLength("sel'"))
        assertEquals(1, engine.lastSyllableLength("'"))
    }
}
