package et.fidel.engine

import java.util.BitSet
import kotlin.math.ln

/**
 * Words for the Fidel keys, where ሰ is one tap and ላ is two: the letter, then
 * its form.
 *
 * A form that was chosen is certain. A letter that was only tapped shows its
 * first form but may stand for any of them, so a word can be found from its
 * letters alone: ሰ ለ መ is offered ሰላም. What was typed is never changed unless
 * the user taps a word.
 */
class FidelCompleter(
    private val lexicon: Lexicon,
    private val wordList: () -> WordList?,
) {
    /** Words of the list that begin with one reading of the letters tapped. */
    private class Start(
        val range: Long,
        /** Letters read as another form than the one shown. The last does not count: its form may still be picked. */
        val changed: Int,
        val lastChanged: Boolean,
        /** How common the most common of the words is. */
        val best: Double,
    )

    /** Everyday words of chats, which the list, counted in an encyclopedia, puts too low. */
    private val chatWords by lazy {
        PersonalWords(lexicon.entries.filter { !it.isPhrase }.distinctBy { it.fidel }.map { PersonalEntry(it.latin, it.fidel) })
    }

    // The readings after each letter of the last word, so a tap only works out what it changed.
    private var lastTyped = ""
    private var lastChosen = BitSet()
    private var lastWords: WordList? = null
    private val starts = ArrayList<List<Start>>()

    /**
     * Up to [limit] words for the letters [typed], best first; [chosen] marks
     * the letters whose form was picked. The word as typed is left out: it is
     * already on the screen.
     */
    fun suggest(
        typed: String,
        chosen: BitSet,
        previousWord: String? = null,
        personal: PersonalWords = PersonalWords.NONE,
        limit: Int = 4,
    ): List<String> {
        if (typed.isEmpty() || limit <= 0) return emptyList()
        val scores = HashMap<String, Double>()
        fun offer(word: String, score: Double) {
            if (word == typed) return
            val next = previousWord?.let { previous -> lexicon.nextWords(previous).firstOrNull { it.first == word } }
            val total = if (next == null) score else score + 1.5 + ln(1.0 + next.second)
            val old = scores[word]
            if (old == null || total > old) scores[word] = total
        }

        val careful = typed.indices.any { chosen[it] }
        val words = wordList()
        if (words != null) {
            for (start in startsOf(typed, chosen, words)) {
                val cost = cost(start.changed, careful)
                words.forMostCommon(start.range, limit + 1, typed.length) { word, weight ->
                    offer(shown(typed, chosen, word), LISTED * weight - cost - ahead(word.length - typed.length))
                }
            }
        }
        fun offerKnown(word: String, own: Boolean, extra: (listed: Int) -> Int) {
            val cost = costOf(word, typed, chosen, careful) ?: return
            val listed = words?.count(folded(word)) ?: 0
            val weight = words?.weightOf(listed + extra(listed)) ?: 1.0
            offer(shown(typed, chosen, word, own), LISTED * weight - cost - ahead(word.length - typed.length))
        }
        for (word in chatWords.beginningWith(typed[0])) offerKnown(word, own = false) { CHAT_WORD }
        for (word in personal.beginningWith(typed[0])) {
            // A new word typed once may be a slip; from the second time on it is one of theirs.
            val uses = (personal.count(word) ?: 1).coerceAtMost(1_000)
            offerKnown(word, own = true) { listed -> if (listed == 0) NEW_WORD + (uses - 1) * OWN_USE else uses * OWN_USE }
        }
        return scores.entries.sortedWith(compareByDescending<Map.Entry<String, Double>> { it.value }.thenBy { it.key })
            .asSequence().map { it.key }.filter { !NotSuggested.has(it) }.take(limit).toList()
    }

    private fun cost(changed: Int, careful: Boolean): Double = changed * if (careful) CHANGED_CAREFUL else CHANGED

    private fun ahead(letters: Int): Double = (AHEAD * letters).coerceIn(0.0, 1.0)

    /** What it costs to read [typed] as the start of [word], or null when it is not. */
    private fun costOf(word: String, typed: String, chosen: BitSet, careful: Boolean): Double? {
        if (word.length < typed.length) return null
        var changed = 0
        for (index in typed.indices) {
            val wanted = FidelAlphabet.fold(typed[index])
            val letter = FidelAlphabet.fold(word[index])
            if (letter == wanted) continue
            if (chosen[index] || FidelAlphabet.baseOf(letter) != FidelAlphabet.baseOf(wanted)) return null
            if (index < typed.length - 1) changed++
        }
        return cost(changed, careful)
    }

    private fun startsOf(typed: String, chosen: BitSet, words: WordList): List<Start> {
        if (words !== lastWords || starts.isEmpty()) {
            starts.clear()
            starts += listOf(Start(words.everything, 0, false, 1.0))
            lastTyped = ""
            lastChosen.clear()
            lastWords = words
        }
        var same = 0
        while (same < typed.length && same < lastTyped.length && typed[same] == lastTyped[same] && chosen[same] == lastChosen[same]) same++
        while (starts.size > same + 1) starts.removeAt(starts.size - 1)
        for (index in same until typed.length) starts += extend(starts[index], index, typed[index], chosen[index], words)
        lastTyped = typed
        lastChosen = chosen.clone() as BitSet
        return starts[typed.length]
    }

    /** Every way to read one more letter. */
    private fun extend(before: List<Start>, depth: Int, letter: Char, chosen: Boolean, words: WordList): List<Start> {
        val shown = FidelAlphabet.fold(letter)
        val forms = if (chosen || !FidelAlphabet.isFidel(shown)) charArrayOf(shown) else formsOf(shown)
        val after = ArrayList<Start>(before.size * 2)
        for (start in before) {
            val changed = start.changed + if (start.lastChanged) 1 else 0
            for (form in forms) {
                val range = words.narrow(start.range, depth, form)
                if (words.isEmpty(range)) continue
                after += Start(range, changed, form != shown, words.bestWeight(range))
            }
        }
        if (after.size <= KEEP) return after
        return after.sortedByDescending { LISTED * it.best - cost(it.changed, careful = false) }.take(KEEP)
    }

    /** The forms a word of the list can have there. ኣ is written አ in the list. */
    private fun formsOf(letter: Char): CharArray {
        val base = FidelAlphabet.baseOf(letter)
        return CharArray(8) { FidelAlphabet.fold(FidelAlphabet.syllable(base, it)[0]) }.distinct().toCharArray()
    }

    /**
     * A word with the letters the user tapped: ሥራ for ሠ and ረ, though the list
     * has ስራ. Their [own] words keep the spelling they were given.
     */
    private fun shown(typed: String, chosen: BitSet, word: String, own: Boolean = false): String {
        var same = true
        val letters = CharArray(word.length) { index ->
            when {
                index >= typed.length -> word[index]
                chosen[index] -> typed[index]
                own -> word[index]
                else -> inRowOf(typed[index], FidelAlphabet.fold(word[index]))
            }.also { if (it != word[index]) same = false }
        }
        return if (same) word else String(letters)
    }

    private fun inRowOf(tapped: Char, listed: Char): Char {
        val base = FidelAlphabet.baseOf(tapped)
        if (base == FidelAlphabet.baseOf(listed)) return listed
        val order = FidelAlphabet.orderOf(listed)
        // ዓለም, ዓመት: the list's አ stands for ዓ far more often than for ዐ.
        return FidelAlphabet.syllable(base, if (base == 0x12D0 && order == 0) FidelAlphabet.ORDER_A else order)[0]
    }

    private fun folded(word: String): String =
        if (word.all { FidelAlphabet.fold(it) == it }) word else String(CharArray(word.length) { FidelAlphabet.fold(word[it]) })

    private companion object {
        /** Readings kept after each letter. */
        const val KEEP = 64

        /** What the most common word of the list scores; a rare one gets close to 0. */
        const val LISTED = 3.0
        const val AHEAD = 0.1

        /** People use their own words again and again: one use counts like this many in the list. */
        const val OWN_USE = 1_000
        const val NEW_WORD = 100
        const val CHAT_WORD = 2_000

        /**
         * A letter left in its first form usually is one when others in the word
         * were picked. When none was, the user may be tapping letters only.
         * On common words this halves the taps either way (see FidelCompleterTest).
         */
        const val CHANGED = 0.2
        const val CHANGED_CAREFUL = 1.5
    }
}
