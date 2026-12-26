package et.fidel.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.BitSet
import kotlin.random.Random

/** Words offered while tapping on the Fidel keys: ሰ is one tap, ላ is two. */
class FidelCompleterTest {
    private val words = WordList.loadAmharicDefault()
    private val lexicon = Lexicon.loadDefault()
    private fun completer() = FidelCompleter(lexicon) { words }

    /** A letter followed by ! had its form picked; the others were only tapped. */
    private fun offers(typed: String, personal: PersonalWords = PersonalWords.NONE, limit: Int = 4, helper: FidelCompleter = completer()): List<String> {
        val letters = StringBuilder()
        val chosen = BitSet()
        for (letter in typed) if (letter == '!') chosen.set(letters.length - 1) else letters.append(letter)
        return helper.suggest(letters.toString(), chosen, personal = personal, limit = limit)
    }

    private fun assertOffered(word: String, typed: String, personal: PersonalWords = PersonalWords.NONE) =
        assertTrue("$typed -> ${offers(typed, personal)}", word in offers(typed, personal))

    @Test
    fun `letters alone find the word`() {
        assertOffered("ሰላም", "ሰለመ")
        assertOffered("ኢትዮጵያ", "አተየ")
        assertOffered("እንደምን", "አነደመነ")
        assertOffered("አመሰግናለሁ", "አመሰገነ")
    }

    @Test
    fun `a form that was picked stays`() {
        val offers = offers("ሰላ!", limit = 12)
        assertTrue("$offers", "ሰላም" in offers && offers.all { it[1] == 'ላ' })
        assertTrue("${offers("ሲ!", limit = 12)}", offers("ሲ!", limit = 12).all { it.startsWith("ሲ") })
        // The word as typed is on the screen already.
        assertFalse("ሰላም" in offers("ሰላ!ም!", limit = 12))
    }

    @Test
    fun `the letter picked among those that sound the same is kept`() {
        assertOffered("ዓለም", "ዐለ")
        assertOffered("ዓለም", "ዓ!ለ")
        assertOffered("ሥራ", "ሠረ")
        assertOffered("ፀሐይ", "ፀሐ")
        assertOffered("አለም", "አለመ")
    }

    @Test
    fun `your own words are offered, however they were written before`() {
        val personal = PersonalWords(listOf(PersonalEntry("haileyesus", "ኃይለኢየሱስ", 2)))
        assertOffered("ኃይለኢየሱስ", "ኀየ", personal)
        personal.learn("ሐጎስዬ", "ሐጎስዬ")
        assertOffered("ሐጎስዬ", "ሐገ", personal)
        assertTrue(offers("ሰለ", personal).none { it == "ሐጎስዬ" })
        // Whoever writes ዓለም is offered it for አ too.
        repeat(3) { personal.learn("ዓለም", "ዓለም") }
        assertEquals("ዓለም", offers("አለ", personal).first())
    }

    @Test
    fun `everyday words of chats come early`() {
        assertOffered("ሰላም", "ሰለ")
        assertOffered("እንዴት", "አነደ")
        assertOffered("ደህና", "ደሀ")
        assertOffered("እሺ", "አሸ")
    }

    @Test
    fun `a slip typed once does not push out a real word`() {
        val personal = PersonalWords(listOf(PersonalEntry("ሰለመ", "ሰለመ", 1), PersonalEntry("ሰለ", "ሰለ", 1)))
        val offers = offers("ሰለ", personal)
        assertTrue("$offers", "ሰለመ" !in offers.take(2) && "ሰላም" in offers)
    }

    @Test
    fun `insults and vulgar words are never offered`() {
        val helper = completer()
        for (word in NotSuggested.all()) {
            val typed = word.map { FidelAlphabet.syllable(FidelAlphabet.baseOf(it), 0) }.joinToString("")
            for (end in 1..typed.length) {
                val offers = helper.suggest(typed.substring(0, end), BitSet(), limit = 8)
                assertTrue("${typed.substring(0, end)} -> $offers", offers.none { NotSuggested.has(it) })
            }
        }
    }

    @Test
    fun `tapping, picking and deleting give what starting over gives`() {
        val random = Random(20261226)
        val typing = completer()
        val rows = "ሀለመሠረሰቀበተነአከወዐዘየደገጠፀ"
        val letters = StringBuilder()
        val chosen = BitSet()
        repeat(4_000) {
            when {
                letters.isEmpty() || (letters.length < 7 && random.nextInt(3) > 0) -> {
                    chosen.clear(letters.length)
                    letters.append(rows[random.nextInt(rows.length)])
                }
                random.nextInt(3) == 0 -> letters.setLength(letters.length - 1)
                random.nextInt(12) == 0 -> letters.setLength(0)
                else -> {
                    val last = letters.length - 1
                    letters.setCharAt(last, FidelAlphabet.syllable(FidelAlphabet.baseOf(letters[last]), random.nextInt(7))[0])
                    chosen.set(last)
                }
            }
            val typed = letters.toString()
            assertEquals("at $typed $chosen", completer().suggest(typed, chosen), typing.suggest(typed, chosen))
        }
    }

    @Test
    fun `common words take about half the taps`() {
        val common = javaClass.getResourceAsStream("/amharic-eval.tsv")!!.bufferedReader(Charsets.UTF_8).readLines()
            .filter { it.isNotBlank() && !it.startsWith("#") }.map { it.substringAfter('\t') }.filter { it.length > 1 }
        val helper = completer()
        var plain = 0
        var careful = 0
        var quick = 0
        var quickFound = 0
        for (word in common) {
            val full = word.sumOf { (if (FidelAlphabet.orderOf(it) == 0) 1 else 2).toInt() } + 1
            plain += full
            careful += taps(helper, word, picks = true) ?: full
            // Whoever only taps letters and does not see the word deletes it and types it in full.
            quick += taps(helper, word, picks = false)?.also { quickFound++ } ?: (word.length + 1 + full)
        }
        println(
            "Fidel keys, ${common.size} common words: ${"%.2f".format(plain.toDouble() / common.size)} taps a word without help, " +
                "${"%.2f".format(careful.toDouble() / common.size)} with suggestions, " +
                "${"%.2f".format(quick.toDouble() / common.size)} tapping letters only (found $quickFound)",
        )
        assertTrue("careful $careful of $plain", careful < plain * 0.60)
        assertTrue("quick $quick of $plain", quick < plain * 0.62)
        assertTrue("found $quickFound of ${common.size}", quickFound > common.size * 0.9)
    }

    /** Taps until [word] is written, space included; null when it is never offered. */
    private fun taps(helper: FidelCompleter, word: String, picks: Boolean): Int? {
        val letters = StringBuilder()
        val chosen = BitSet()
        var taps = 0
        for ((index, letter) in word.withIndex()) {
            letters.append(FidelAlphabet.syllable(FidelAlphabet.baseOf(letter), 0))
            chosen.clear(index)
            taps++
            if (word in helper.suggest(letters.toString(), chosen)) return taps + 1
            if (!picks || FidelAlphabet.orderOf(letter) == 0) continue
            letters.setCharAt(index, letter)
            chosen.set(index)
            taps++
            if (word in helper.suggest(letters.toString(), chosen)) return taps + 1
        }
        return null
    }

    @Test
    fun `every letter knows its row and form`() {
        for (base in listOf(0x1200, 0x1220, 0x1240, 0x1250, 0x1280, 0x12A0, 0x12A8, 0x12B8, 0x1308, 0x1340, 0x1350)) {
            FidelAlphabet.row(base).forEachIndexed { order, form ->
                if (order == FidelAlphabet.ORDER_WA && !FidelAlphabet.hasWa(base)) return@forEachIndexed
                assertEquals(form, order, FidelAlphabet.orderOf(form[0]))
                // ሀ borrows ኋ from ኀ.
                val row = if (form == "ኋ") 0x1280 else base
                assertEquals(form, row, FidelAlphabet.baseOf(form[0]))
            }
        }
        assertEquals("ስራ ጸሐይ አለም አንድ", "ሥራ ፀሐይ ዓለም ኣንድ".map(FidelAlphabet::fold).joinToString(""))
    }
}
