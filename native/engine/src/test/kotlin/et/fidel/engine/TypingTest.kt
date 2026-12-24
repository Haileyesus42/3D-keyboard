package et.fidel.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Typing key by key reuses the last key's work; it must never change what is suggested. */
class TypingTest {
    private val words = WordList.loadAmharicDefault()
    private val lexicon = Lexicon.loadDefault()
    private fun engine(words: WordList? = this.words) = Transliterator(lexicon, wordList = { words })

    private val spellings: List<String> =
        javaClass.getResourceAsStream("/amharic-eval.tsv")!!.bufferedReader(Charsets.UTF_8).readLines()
            .filter { it.isNotBlank() && !it.startsWith("#") }.map { it.substringBefore('\t') }

    /** A new engine remembers nothing, so it always reads the word from scratch. */
    private fun fromScratch(latin: String) = engine().candidates(latin, limit = 6)

    @Test
    fun `typing key by key suggests what reading the whole word does`() {
        val typing = engine()
        for (latin in spellings.filterIndexed { index, _ -> index % 5 == 0 }) {
            for (end in 1..latin.length) {
                val typed = latin.substring(0, end)
                assertEquals("after typing $typed", fromScratch(typed), typing.candidates(typed, limit = 6))
            }
        }
    }

    @Test
    fun `random typing, deleting and jumping between words changes nothing`() {
        val random = Random(20261224)
        val typing = engine()
        // Letters that combine with their neighbours, to stress every look-ahead.
        val letters = "aeiouwsthcgnyklmTESPkx'z"
        var typed = ""
        repeat(4_000) {
            typed = when {
                typed.length > 11 || random.nextInt(25) == 0 -> ""
                typed.isNotEmpty() && random.nextInt(4) == 0 -> typed.dropLast(random.nextInt(1, minOf(3, typed.length) + 1))
                else -> typed + letters[random.nextInt(letters.length)]
            }
            if (typed.isNotEmpty()) {
                assertEquals("at $typed", fromScratch(typed), typing.candidates(typed, limit = 6))
            }
        }
    }

    @Test
    fun `a word list that finishes loading is used at once`() {
        var list: WordList? = null
        val typing = Transliterator(lexicon, wordList = { list })
        typing.candidates("gwadegn")
        list = words
        assertEquals(fromScratch("gwadegn"), typing.candidates("gwadegn", limit = 6))
    }

    @Test
    fun `learned words are found by spelling, first letters and Fidel`() {
        val personal = PersonalWords(
            listOf(PersonalEntry("bekele", "በቀለ", 3), PersonalEntry("beke", "በቀ", 1), PersonalEntry("bekelle", "በቀለ", 2)),
        )
        assertEquals(listOf("በቀለ"), personal.exact("bekele").map { it.fidel })
        assertEquals(5, personal.count("በቀለ"))
        assertNull(personal.count("ሰላም"))
        val longer = mutableListOf<String>()
        personal.forEachLonger("beke") { longer += it.latin }
        assertEquals(listOf("bekele", "bekelle"), longer)

        personal.learn("bekele", "በቀለ")
        personal.learn("sara", "ሳራ")
        assertEquals(4, personal.exact("bekele").single().count)
        assertEquals(4, personal.size)
        assertTrue(engine().candidates("sara", personal = personal).first() == "ሳራ")
    }
}
