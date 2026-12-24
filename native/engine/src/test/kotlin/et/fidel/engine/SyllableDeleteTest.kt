package et.fidel.engine

import org.junit.Assert.assertEquals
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
        assertEquals(3, engine.lastSyllableLength("sie"))
        assertEquals(3, engine.lastSyllableLength("egna"))
        assertEquals(2, engine.lastSyllableLength("sell"))
        assertEquals(3, engine.lastSyllableLength("tse"))
        assertEquals(3, engine.lastSyllableLength("t'e"))
        assertEquals(1, engine.lastSyllableLength("a"))
        assertEquals(0, engine.lastSyllableLength(""))
    }

    @Test
    fun `a stray apostrophe goes with the letter before it`() {
        assertEquals(2, engine.lastSyllableLength("sel'"))
        assertEquals(1, engine.lastSyllableLength("'"))
    }
}
