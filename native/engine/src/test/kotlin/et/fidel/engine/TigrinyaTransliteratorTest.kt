package et.fidel.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class TigrinyaTransliteratorTest {
    private val engine = Transliterator(
        Lexicon.loadTigrinyaDefault(),
        initialAGlottalOrder = FidelAlphabet.ORDER_A,
    )

    @Test
    fun `common Tigrinya phrases are resolved`() {
        val vectors = mapOf(
            "kemey aleka" to "ከመይ ኣለኻ",
            "tsebuq iye" to "ጽቡቕ እየ",
            "yekenyeley" to "የቐንየለይ",
            "Qal" to "ቃል",
            "abey aleka" to "ኣበይ ኣለኻ",
            "ade" to "ኣደ",
        )
        for ((latin, expected) in vectors) {
            assertEquals("$latin -> ${engine.candidates(latin)}", expected, engine.candidates(latin).first())
        }
    }

    @Test
    fun `Tigrinya starts an a-word with the fourth-order glottal`() {
        val rulesOnly = Transliterator(
            Lexicon.fromEntries(emptyList()),
            initialAGlottalOrder = FidelAlphabet.ORDER_A,
        )
        assertEquals("ኣብ", rulesOnly.candidates("ab").first())
    }
}
