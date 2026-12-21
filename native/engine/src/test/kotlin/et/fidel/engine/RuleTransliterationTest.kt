package et.fidel.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** These cases use an empty lexicon, so they test the letter rules only. */
class RuleTransliterationTest {
    private val engine = Transliterator(Lexicon.fromEntries(emptyList()))

    @Test
    fun `basic words are produced by rules alone`() {
        assertEquals("አበበ", engine.candidates("abebe").first())
        assertEquals("ጎንዳር", engine.candidates("gondar").first())
        assertEquals("ሰላም", engine.candidates("selam").first())
        assertTrue("እንዴት" in engine.candidates("endet").take(3))
        assertTrue("አመሰግናለሁ" in engine.candidates("amesegnalehu").take(3))
    }

    @Test
    fun `doubled consonants collapse to one Fidel letter`() {
        assertEquals("ሰላም", engine.candidates("sselam").first())
    }

    @Test
    fun `unknown consonants and punctuation pass through`() {
        assertEquals("ሰላም!", engine.candidates("selam!").first())
    }
}
