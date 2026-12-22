package et.fidel.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OromoTransliterationTest {
    private val lexicon = Lexicon.loadOromoDefault()

    @Test
    fun `Qubee completions use the Oromo lexicon`() {
        assertEquals("galatoomi", lexicon.complete("gal", caseSensitive = false).first())
        assertTrue("akkam" in lexicon.complete("ak", caseSensitive = false))
    }

    @Test
    fun `Oromo bigrams suggest the next word`() {
        val next = lexicon.predictNext("akkam", limit = 2)
        assertTrue(next.contains("bulte") || next.contains("oolte"))
    }
}
