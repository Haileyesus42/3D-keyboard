package et.fidel.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WordListTest {
    private val words = WordList.fromCounts(
        mapOf("ሰላም" to 300, "ሰላምታ" to 40, "ሰላማዊ" to 90, "ሰሌዳ" to 12, "ስለ" to 5000, "ቤት" to 3000),
    )

    @Test
    fun `counts and weights`() {
        assertEquals(300, words.count("ሰላም"))
        assertEquals(0, words.count("ሰላ"))
        assertTrue("ሰላም" in words)
        assertEquals(1.0, words.weight("ስለ"), 1e-9)
        assertTrue(words.weight("ሰሌዳ") in 0.0..1.0)
        assertEquals(0.0, words.weight("ሰላ"), 0.0)
    }

    @Test
    fun `prefixes`() {
        assertTrue(words.hasPrefix("ሰ"))
        assertTrue(words.hasPrefix("ሰላም"))
        assertFalse(words.hasPrefix("ሰላምታዎች"))
        assertFalse(words.hasPrefix("ቦ"))
    }

    @Test
    fun `completions come most common first and skip the prefix itself`() {
        // ሰላማዊ is not a completion of ሰላም: its third letter is ማ, not ም.
        assertEquals(listOf("ሰላምታ"), words.completions("ሰላም", 5))
        assertEquals(listOf("ሰላም", "ሰላማዊ"), words.completions("ሰላ", 2))
        assertEquals(listOf("ሰላም", "ሰላምታ"), words.completions("ሰላም", 5, includeSelf = true))
        assertEquals(listOf("ሰላም", "ሰላማዊ", "ሰላምታ", "ሰሌዳ"), words.completions("ሰ", 9))
        assertTrue(words.completions("ቦ", 3).isEmpty())
    }

    @Test
    fun `loads unsorted text with comments`() {
        val text = "# comment\nቤት\t30\nሰላም\t300\nስለ\t5000\n\nሰላም\t200\n"
        val loaded = WordList.load(text.byteInputStream(Charsets.UTF_8))
        assertEquals(3, loaded.size)
        assertEquals(300, loaded.count("ሰላም"))
        assertEquals(30, loaded.count("ቤት"))
        assertEquals(5000, loaded.count("ስለ"))
        assertEquals(listOf("ሰላም"), loaded.completions("ሰ", 3, includeSelf = true))
    }

    @Test
    fun `the shipped Amharic list loads`() {
        val amharic = WordList.loadAmharicDefault()
        assertTrue("expected at least 50 000 words, got ${amharic.size}", amharic.size >= 50_000)
        for (word in listOf("ሰላም", "እንዴት", "ጤና", "ቤት", "ጓደኛ", "ቋንቋ", "ኳስ", "አመሰግናለሁ")) {
            assertTrue("$word should be in the list", word in amharic)
        }
    }
}
