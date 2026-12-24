package et.fidel.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** People type in front of their family: the keyboard never brings up an insult or a vulgar word by itself. */
class NotSuggestedTest {
    private val words = WordList.loadAmharicDefault()
    private val engine = Transliterator(Lexicon.loadDefault(), wordList = { words })

    private fun spellings(name: String): List<String> =
        javaClass.getResourceAsStream(name)!!.bufferedReader(Charsets.UTF_8).readLines()
            .filter { it.isNotBlank() && !it.startsWith("#") }.map { it.substringBefore('\t') }

    @Test
    fun `the words are known, with their prefixes and endings`() {
        assertTrue(NotSuggested.all().size > 40)
        for (word in listOf("ጋላ", "የጋላ", "ባሪያዎችን", "ባሮቹን", "ቂጥ", "ለቂጡ", "ቂጧን", "ለደደብ")) assertTrue(word, NotSuggested.has(word))
        // Words that only look alike.
        for (word in listOf("ጋላክሲ", "ቡዳፔስት", "እንቁላል", "መንፈስ", "ፈሳሽ", "ደብዳቤ", "በዳዊት", "ኩላሊት", "እምስጋና", "ገላ", "ባል", "ቂጣ", "ባንዲራ", "ቡድን", "አሜን")) {
            assertFalse(word, NotSuggested.has(word))
        }
    }

    @Test
    fun `none of them is in the word list or the hand-made words`() {
        assertEquals(emptyList<String>(), NotSuggested.all().filter { words.weight(it) != 0.0 })
        for (language in listOf("lexicon.tsv", "lexicon-ti.tsv")) {
            val fidel = javaClass.getResourceAsStream("/$language")!!.bufferedReader(Charsets.UTF_8).readLines()
                .filter { it.isNotBlank() && !it.startsWith("#") }.map { it.split('\t')[1] }
            assertEquals(language, emptyList<String>(), fidel.flatMap { it.split(' ') }.filter(NotSuggested::has))
        }
    }

    @Test
    fun `everyday words never lead past one`() {
        val prefixes = (spellings("/amharic-eval.tsv") + spellings("/amharic-wa-eval.tsv") + listOf("kitfo", "kulalit", "galery", "baro", "shankora", "emsgana"))
            .flatMap { word -> (1..word.length).map { word.substring(0, it) } }.distinct()
        val offered = prefixes.mapNotNull { typed ->
            engine.candidates(typed, limit = 8).drop(1).filter(NotSuggested::has).takeIf { it.isNotEmpty() }?.let { "$typed: $it" }
        }
        assertEquals("of ${prefixes.size} prefixes", emptyList<String>(), offered)
        // The first candidate is what the letters spell, so it can still be one: list when.
        val spelled = prefixes.mapNotNull { typed -> engine.toFidel(typed).takeIf(NotSuggested::has)?.let { "$typed=$it" } }
        println("Of ${prefixes.size} prefixes, these spell one out: $spelled")
        assertTrue("$spelled", spelled.size <= prefixes.size / 200)
    }

    @Test
    fun `what used to come up does not`() {
        assertEquals("ክትፎ", engine.toFidel("kitfo"))
        assertEquals("ኩላሊት", engine.toFidel("kulalit"))
        for (typed in listOf("kit", "qit", "kula", "gal", "bar", "bari", "shank", "shermu", "ded", "wesi", "bed", "jel")) {
            val candidates = engine.candidates(typed, limit = 8)
            assertTrue("$typed -> $candidates", candidates.none(NotSuggested::has))
        }
    }

    @Test
    fun `a word typed out in full is still written`() {
        assertEquals("ጋላ", engine.toFidel("gala"))
        assertEquals("ባሪያ", engine.toFidel("bariya"))
    }
}
