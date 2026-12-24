package et.fidel.engine

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The 1 000 most common Wikipedia words the hand-made lexicon does not spell,
 * typed the loose everyday way (e for the fifth order, no vowel for the sixth,
 * t for ተ and ጠ, k for ቀ). Rules alone often pick the wrong spelling; the
 * word list should get most of them right.
 */
class AmharicWordsAccuracyTest {
    private val cases: List<Pair<String, String>> =
        javaClass.getResourceAsStream("/amharic-eval.tsv")!!
            .bufferedReader(Charsets.UTF_8)
            .readLines()
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .map { it.split('\t').let { (latin, fidel) -> latin to fidel } }

    private fun measure(engine: Transliterator): Pair<Int, Int> {
        var first = 0
        var topThree = 0
        for ((latin, fidel) in cases) {
            val candidates = engine.candidates(latin, limit = 3)
            if (candidates.firstOrNull() == fidel) first++
            if (fidel in candidates) topThree++
        }
        return first to topThree
    }

    @Test
    fun `the word list picks the right spelling of common words`() {
        val (rulesFirst, rulesTopThree) = measure(Transliterator.default())
        val withWords = Transliterator.withAmharicWords()
        val (wordsFirst, wordsTopThree) = measure(withWords)
        println(
            "Common words (${cases.size}): rules only first $rulesFirst, top-3 $rulesTopThree; " +
                "with the word list first $wordsFirst, top-3 $wordsTopThree",
        )
        val misses = cases.filter { (latin, fidel) -> withWords.candidates(latin, limit = 1).firstOrNull() != fidel }
        println("First-choice misses:\n" + misses.take(25).joinToString("\n") { (latin, fidel) ->
            "$latin -> ${withWords.candidates(latin, limit = 3)} (want $fidel)"
        })
        assertTrue(cases.size >= 900)
        assertTrue("first choice $wordsFirst/${cases.size}", wordsFirst >= cases.size * 0.80)
        assertTrue("top three $wordsTopThree/${cases.size}", wordsTopThree >= cases.size * 0.90)
        assertTrue(wordsFirst > rulesFirst)
    }

    @Test
    fun `wa after k, g and q types the labialised letter`() {
        val engine = Transliterator.withAmharicWords()
        assertTrue(engine.candidates("gwadegna").contains("ጓደኛ"))
        assertTrue(engine.candidates("kwas").contains("ኳስ"))
        assertTrue(engine.candidates("qwanqwa").contains("ቋንቋ"))
        assertTrue(Transliterator.default().candidates("kwas").contains("ኳስ"))
    }

    @Test
    fun `completes common words from their first letters`() {
        val engine = Transliterator.withAmharicWords()
        val sel = engine.candidates("sela", limit = 3)
        assertTrue("sela -> $sel", "ሰላም" in sel)
        val ames = engine.candidates("amesegn", limit = 3)
        assertTrue("amesegn -> $ames", "አመሰግናለሁ" in ames)
        // The first candidate stays a reading of what was typed.
        assertTrue(engine.candidates("bet", limit = 3).first() == "ቤት")
    }

    @Test
    fun `your own words complete first`() {
        val engine = Transliterator.withAmharicWords()
        val personal = PersonalWords(listOf(PersonalEntry("haileyesus", "ኃይለኢየሱስ", 4)))
        val result = engine.candidates("haile", personal = personal, limit = 3)
        assertTrue("haile -> $result", result.getOrNull(1) == "ኃይለኢየሱስ")
    }
}
