package et.fidel.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TransliteratorTest {
    private val engine = Transliterator.default()

    @Test
    fun `required core vectors are first`() {
        val vectors = listOf(
            "selam" to "ሰላም",
            "endet neh" to "እንዴት ነህ",
            "ishi" to "እሺ",
            "amesegnalehu" to "አመሰግናለሁ",
            "tena yistilign" to "ጤና ይስጥልኝ",
            "tenaystlgn" to "ጤና ይስጥልኝ",
            "ethiopia" to "ኢትዮጵያ",
            "ityopya" to "ኢትዮጵያ",
        )
        for ((latin, expected) in vectors) {
            val candidates = engine.candidates(latin)
            assertEquals("$latin -> $candidates", expected, candidates.first())
        }
    }

    @Test
    fun `required loose spellings are in the top three`() {
        val vectors = listOf(
            "tena yistilign" to "ጤና ይስጥልኝ",
            "tenaystlgn" to "ጤና ይስጥልኝ",
            "t'ena yisTilign" to "ጤና ይስጥልኝ",
        )
        for ((latin, expected) in vectors) {
            val candidates = engine.candidates(latin)
            assertTrue("$latin -> $candidates", expected in candidates.take(3))
        }
    }
}
