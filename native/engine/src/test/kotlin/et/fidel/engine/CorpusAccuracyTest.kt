package et.fidel.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CorpusAccuracyTest {
    @Test
    fun `at least 500 chat-style cases reach 95 percent top-three accuracy`() =
        check(Transliterator.default(), "rules and lexicon")

    /** The keyboard runs with the word list, so the chat phrases must hold with it too. */
    @Test
    fun `the chat cases hold with the Amharic word list`() =
        check(Transliterator.withAmharicWords(), "with the word list")

    private fun check(engine: Transliterator, label: String) {
        val lines = javaClass.getResourceAsStream("/chat-corpus.tsv")
            ?.bufferedReader(Charsets.UTF_8)
            ?.readLines()
            ?.filter { it.isNotBlank() }
            ?: error("missing /chat-corpus.tsv")
        assertTrue("expected at least 500 cases, got ${lines.size}", lines.size >= 500)

        var topOne = 0
        var topThree = 0
        val misses = mutableListOf<String>()
        val topOneMisses = mutableListOf<String>()
        for (line in lines) {
            val (input, expected) = line.split('\t', limit = 2)
            val candidates = engine.candidates(input, limit = 3)
            if (candidates.firstOrNull() == expected) topOne++ else topOneMisses += "$input -> ${candidates.firstOrNull()} (want $expected)"
            if (expected in candidates) topThree++ else misses += "$input -> $candidates (want $expected)"
        }
        val accuracy = topThree.toDouble() / lines.size
        println("Corpus ($label): ${lines.size} cases, top-1 $topOne, top-3 $topThree (${"%.2f".format(accuracy * 100)}%)")
        if (topOneMisses.isNotEmpty()) println("Top-one misses:\n${topOneMisses.take(30).joinToString("\n")}")
        if (misses.isNotEmpty()) println("Misses:\n${misses.take(20).joinToString("\n")}")
        assertTrue("top-3 accuracy was $accuracy", accuracy >= 0.95)
        assertTrue("top-one accuracy too low: $topOne/${lines.size}", topOne.toDouble() / lines.size >= 0.95)
    }
}
