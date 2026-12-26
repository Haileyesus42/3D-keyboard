package et.fidel.engine

import kotlin.math.ln

/** A word the user has chosen before. Kept separate so the engine stays testable. */
data class PersonalEntry(
    val latin: String,
    val fidel: String,
    val count: Int = 1,
    /** "am" for Amharic, "ti" for Tigrinya. */
    val language: String = "am",
)

/**
 * Loose Latin-to-Fidel transliteration.
 *
 * The engine is a small beam search over the Latin letters, followed by a
 * lexicon/dictionary reranker. It is intentionally not a finite-state
 * transducer: the ambiguous cases users actually type (missing vowels, `e`
 * for the sixth order, `t` for ተ/ጠ, `s` for ሰ/ጸ, dropped gemination) are much
 * easier to read, test and tune as an explicit lattice.
 */
class Transliterator(
    private val lexicon: Lexicon,
    /** How many partial readings are kept at each letter. */
    private val beamWidth: Int = 48,
    /**
     * Amharic starts an `a` word with አ (first order). Tigrinya uses ኣ (fourth
     * order), so the same rule engine can serve both languages.
     */
    private val initialAGlottalOrder: Int = FidelAlphabet.ORDER_FIRST,
    /**
     * Real words and how common each is, used to rank readings and complete
     * words. A function so the keyboard can load it in the background: it
     * returns null until then, and the engine works from its rules alone.
     */
    private val wordList: () -> WordList? = { null },
) {
    private data class Spec(val base: Int, val penalty: Double = 0.0)
    private data class ConsonantRule(val token: String, val specs: List<Spec>)
    private data class VowelRule(val token: String, val choices: List<Pair<Int, Double>>)

    /** One way to read the letters at a position: the Fidel letter, the letters it uses up and its cost. */
    private class Step(val next: Int, val letter: Char, val score: Double)

    /** Every way to read a position. [reach] is how far ahead the letters were looked at. */
    private class Steps(val list: List<Step>, val reach: Int)

    /**
     * Part of a reading: the Fidel so far, its score, the words of the list it
     * can still become, and where the Latin letters of its last letter begin.
     */
    private class State(val text: String, val score: Double, val range: Long, val lastStart: Int)

    private data class Scored(val text: String, val score: Double)
    private data class SegmentState(
        val position: Int,
        val text: String,
        val score: Double,
        val segments: Int,
    )

    /**
     * The last word read, kept so the next key press only reads what its
     * letter changed. [states] holds, for each position, the readings of the
     * letters before it.
     */
    private class Reading(
        val word: String,
        val words: WordList?,
        val steps: Array<Steps?>,
        val states: Array<List<State>>,
        /** Readings of the whole word, best first. */
        val finished: List<State>,
    )

    @Volatile
    private var lastReading: Reading? = null

    private val consonantRules: List<ConsonantRule>
    private val consonantByFirst: Map<Char, List<ConsonantRule>>
    private val vowelRules: List<VowelRule>
    private val initialVowelRules: List<VowelRule>

    init {
        consonantRules = buildConsonantRules()
        consonantByFirst = consonantRules.groupBy { it.token.first() }
        vowelRules = listOf(
            VowelRule("ie", listOf(FidelAlphabet.ORDER_E to 0.0)),
            VowelRule("E", listOf(FidelAlphabet.ORDER_E to 0.0)),
            VowelRule("é", listOf(FidelAlphabet.ORDER_E to 0.0)),
            VowelRule("a", listOf(FidelAlphabet.ORDER_A to 0.0)),
            VowelRule("A", listOf(FidelAlphabet.ORDER_A to 0.0)),
            VowelRule("u", listOf(
                FidelAlphabet.ORDER_U to 0.0,
                FidelAlphabet.ORDER_SIXTH to -0.35,
            )),
            VowelRule("U", listOf(FidelAlphabet.ORDER_U to 0.0)),
            VowelRule("i", listOf(
                FidelAlphabet.ORDER_I to 0.0,
                // yistilign / min: users often type the sixth order as "i".
                FidelAlphabet.ORDER_SIXTH to -0.25,
            )),
            VowelRule("o", listOf(FidelAlphabet.ORDER_O to 0.0)),
            VowelRule("O", listOf(FidelAlphabet.ORDER_O to 0.0)),
            VowelRule("I", listOf(FidelAlphabet.ORDER_SIXTH to 0.0)),
            // Loose chat spelling: "e" is usually the first order, but users
            // also omit the vowel marker by typing "e". Keep both readings.
            VowelRule("e", listOf(
                FidelAlphabet.ORDER_FIRST to 0.0,
                // Loose spelling uses a bare "e" for the fifth order too:
                // tena -> ጤና and endet -> እንዴት are everyday examples.
                FidelAlphabet.ORDER_E to -0.20,
                FidelAlphabet.ORDER_SIXTH to -0.30,
            )),
        )
        initialVowelRules = listOf(
            VowelRule("ie", listOf(FidelAlphabet.ORDER_E to 0.0)),
            VowelRule("E", listOf(FidelAlphabet.ORDER_E to 0.0)),
            VowelRule("é", listOf(FidelAlphabet.ORDER_E to 0.0)),
            VowelRule("a", listOf(initialAGlottalOrder to 0.0)),
            VowelRule("A", listOf(initialAGlottalOrder to 0.0)),
            VowelRule("u", listOf(FidelAlphabet.ORDER_U to 0.0)),
            VowelRule("U", listOf(FidelAlphabet.ORDER_U to 0.0)),
            VowelRule("i", listOf(FidelAlphabet.ORDER_I to 0.0)),
            VowelRule("o", listOf(FidelAlphabet.ORDER_O to 0.0)),
            VowelRule("O", listOf(FidelAlphabet.ORDER_O to 0.0)),
            VowelRule("I", listOf(FidelAlphabet.ORDER_SIXTH to 0.0)),
            VowelRule("e", listOf(
                FidelAlphabet.ORDER_SIXTH to 0.0,
                initialAGlottalOrder to -0.55,
                FidelAlphabet.ORDER_E to -0.80,
            )),
        )
    }

    /** Top [limit] Fidel readings for the composing text. */
    fun candidates(
        latin: String,
        previousWord: String? = null,
        personal: PersonalWords = PersonalWords.NONE,
        limit: Int = 3,
    ): List<String> {
        val input = normalizeInput(latin)
        if (input.isEmpty()) return emptyList()
        val words = wordList()

        val scored = LinkedHashMap<String, Double>()
        fun offer(text: String, score: Double) {
            if (text.isBlank()) return
            val old = scored[text]
            if (old == null || score > old) scored[text] = score
        }

        // Exact lexicon entries are strong evidence: they encode spellings that
        // rules alone cannot recover (ishi -> እሺ, tenaystlgn -> ጤና ይስጥልኝ).
        for (entry in lexicon.lookup(input)) {
            offer(entry.fidel, 60.0 + ln(1.0 + entry.frequency))
        }

        val tokens = input.split(' ')
        var completions: List<Scored> = emptyList()
        if (tokens.size == 1) {
            val token = tokens[0]
            for (candidate in tokenCandidates(token, previousWord, personal, 16)) {
                offer(candidate.text, candidate.score)
            }

            for (entry in personal.exact(token)) {
                if (spells(token, entry.fidel, words)) offer(entry.fidel, OWN_CHOICE + personalBoost(entry.count))
            }

            // Only segment a spaceless string when it is not already a known
            // word. A known word should not lose to a coincidental split.
            if (lexicon.lookup(input).none { !it.isPhrase }) {
                for (candidate in segment(token, previousWord)) {
                    offer(candidate.text, candidate.score)
                }
            }
            completions = completeWord(token, previousWord, personal, words)
        } else {
            val combinations = combineTokens(tokens, previousWord, personal)
            for (candidate in combinations) {
                val context = phraseContextBoost(candidate.text)
                offer(candidate.text, candidate.score + context)
            }
        }

        val ranked = scored.entries
            .sortedWith(compareByDescending<Map.Entry<String, Double>> { it.value }.thenBy { it.key })
            .map { Scored(it.key, it.value) }
        if (ranked.isEmpty()) return emptyList()

        // The first candidate is what space commits: always a reading of the
        // letters typed, never a longer word the user has not typed yet.
        // Completions compete with the other readings for the rest, where words
        // the user has written before go ahead, and insults and vulgar words
        // are never offered.
        val first = tokens.singleOrNull()?.let(::letterTyped) ?: ranked.first().text
        val readings = ranked.map { (text, score) ->
            Scored(text, score + (personal.count(text)?.let(::personalBoost) ?: 0.0))
        }
        val rest = (readings + completions)
            .sortedWith(BEST_FIRST)
            .asSequence()
            .map { it.text }
            .filter { it != first && !NotSuggested.has(it) }
            .distinct()
            .take((limit - 1).coerceAtLeast(0))
        return listOf(first) + rest
    }

    fun toFidel(latin: String, previousWord: String? = null): String =
        candidates(latin, previousWord, limit = 1).firstOrNull().orEmpty()

    /**
     * How many Latin letters at the end of [latin] make its last Fidel
     * letter: a consonant (doubled or not) with its vowel or wa, or a lone
     * vowel. Backspace removes them together, so one press deletes one Fidel
     * letter instead of its vowel first and its consonant next.
     *
     * [shown] is the word on the screen. Its reading remembers where its last
     * letter began: wa is a letter of its own in አድዋ, but part of ኳ in ኳስ.
     */
    fun lastSyllableLength(latin: String, shown: String? = null): Int {
        if (!shown.isNullOrEmpty() && latin.isNotEmpty() && latin.none { it.isWhitespace() }) {
            readingsOf(latin, wordList()).firstOrNull { it.text == shown }?.let { return latin.length - it.lastStart }
        }
        var position = 0
        var lastStart = 0
        while (position < latin.length) {
            val end = syllableEnd(latin, position)
            // A stray apostrophe writes nothing; it goes with the letter before it.
            val stray = end == position + 1 && (latin[position] == '\'' || latin[position] == '’')
            if (!stray || position == 0) lastStart = position
            position = end
        }
        return latin.length - lastStart
    }

    /** Where the syllable starting at [position] ends, read the way [stepsAt] reads it. */
    private fun syllableEnd(word: String, position: Int): Int {
        // Rules are sorted longest token first, so the first match is the longest.
        val consonant = consonantByFirst[word[position]].orEmpty().firstOrNull { word.startsWith(it.token, position) }
        if (consonant != null) {
            var end = position + consonant.token.length
            while (word.startsWith(consonant.token, end)) end += consonant.token.length
            if (word.startsWith("wa", end)) return end + 2
            if (consonant.specs.any { FidelAlphabet.hasWa(it.base) }) {
                if (word.startsWith("ua", end)) return end + 2
                if (word.startsWith("uwa", end)) return end + 3
            }
            val vowel = vowelRules.filter { word.startsWith(it.token, end) }.maxByOrNull { it.token.length }
            return end + (vowel?.token?.length ?: 0)
        }
        val vowel = initialVowelRules.filter { word.startsWith(it.token, position) }.maxByOrNull { it.token.length }
        return position + (vowel?.token?.length ?: 1)
    }

    /**
     * The letter that a consonant and a vowel write: se is always ሰ and sie
     * always ሴ, whatever was typed before. Null when [latin] is anything else,
     * or could be a word of two letters: gn is ግን (but) as well as ኝ, and dua
     * is ዱአ (prayer) as well as ዷ.
     */
    private fun letterTyped(latin: String): String? {
        val consonant = consonantByFirst[latin[0]].orEmpty().firstOrNull { latin.startsWith(it.token) }
        if (consonant == null) {
            val vowel = initialVowelRules.firstOrNull { it.token == latin } ?: return null
            return FidelAlphabet.syllable(GLOTTAL_BASE, vowel.choices[0].first)
        }
        var end = consonant.token.length
        while (latin.startsWith(consonant.token, end)) end += consonant.token.length
        val order = if (end < latin.length) {
            vowelRules.firstOrNull { it.token.length == latin.length - end && latin.endsWith(it.token) }?.choices?.get(0)?.first
        } else {
            FidelAlphabet.ORDER_SIXTH.takeIf { latin.length == 1 }
        }
        return order?.let { FidelAlphabet.syllable(consonant.specs[0].base, it) }
    }

    /**
     * Whether [latin] can be meant to spell all of [fidel]. A longer word
     * tapped early, such as ሰላም after sel, is offered again but must not be
     * what space writes for those letters.
     */
    private fun spells(latin: String, fidel: String, words: WordList?): Boolean {
        val typed = consonantsIn(latin)
        val written = fidel.count { it.code !in GLOTTAL_BASE until GLOTTAL_BASE + 8 }
        return written <= typed || lexicon.lookup(latin).any { it.fidel == fidel } ||
            readingsOf(latin, words).any { it.text == fidel }
    }

    private fun consonantsIn(latin: String): Int {
        var count = 0
        var position = 0
        while (position < latin.length) {
            if (consonantByFirst[latin[position]].orEmpty().any { latin.startsWith(it.token, position) }) count++
            position = syllableEnd(latin, position)
        }
        return count
    }

    /** Next-word and common-phrase suggestions when no Latin letters are pending. */
    fun suggestions(previousWord: String? = null, limit: Int = 3): List<String> {
        val result = LinkedHashSet<String>()
        if (!previousWord.isNullOrBlank()) result.addAll(lexicon.predictNext(previousWord, 4))
        result.addAll(lexicon.commonPhrases(limit = 8))
        return result.take(limit)
    }

    private fun tokenCandidates(
        token: String,
        previousWord: String?,
        personal: PersonalWords,
        limit: Int,
    ): List<Scored> {
        val scored = LinkedHashMap<String, Double>()
        fun offer(text: String, score: Double) {
            val old = scored[text]
            if (old == null || score > old) scored[text] = score
        }

        val normalized = Lexicon.normalize(token)
        val words = wordList()
        for (entry in lexicon.lookup(normalized)) {
            offer(entry.fidel, ln(1.0 + entry.frequency) + Lexicon.DICTIONARY_BONUS + wordBonus(entry.fidel, words))
        }
        for (reading in readingsOf(normalized, words)) {
            val weight = words?.weightOfPrefix(reading.range, reading.text.length) ?: 0.0
            offer(reading.text, reading.score + wordBonus(weight))
        }
        for (entry in personal.exact(normalized)) {
            if (!spells(normalized, entry.fidel, words)) continue
            offer(entry.fidel, 10.0 + personalBoost(entry.count) + wordBonus(entry.fidel, words))
        }

        return scored.map { (text, baseScore) ->
            var score = baseScore
            if (previousWord != null) score += nextWordBoost(previousWord, text.substringBefore(' '))
            // A word the user has written with other letters wins a near tie and
            // no more: having typed sie for ሴ must not turn se into ሴ.
            if (personal.count(text) != null) score += WRITTEN_BEFORE
            Scored(text, score)
        }.sortedWith(BEST_FIRST).take(limit)
    }

    /** A reading that is a real word scores higher, the more so the more common it is. */
    private fun wordBonus(text: String, words: WordList?): Double =
        if (words == null || text.contains(' ')) 0.0 else wordBonus(words.weight(text))

    private fun wordBonus(weight: Double): Double = if (weight == 0.0) 0.0 else WORD_BONUS + WORD_WEIGHT * weight

    /**
     * Longer words the letters typed so far may become: the user's own
     * words, hand-picked chat words, and the most common dictionary words
     * that start with a reading of the letters. Scored on the scale of
     * [tokenCandidates], less a penalty for guessing ahead.
     */
    private fun completeWord(
        token: String,
        previousWord: String?,
        personal: PersonalWords,
        words: WordList?,
    ): List<Scored> {
        if (token.length < MIN_COMPLETION_LETTERS) return emptyList()
        val found = LinkedHashMap<String, Double>()
        fun offer(text: String, score: Double) {
            val old = found[text]
            if (old == null || score > old) found[text] = score
        }

        // Longer words tapped for these very letters come right after what they spell.
        for (entry in personal.exact(token)) offer(entry.fidel, OWN_CHOICE + personalBoost(entry.count))
        personal.forEachLonger(token) { entry ->
            if (!entry.fidel.contains(' ')) offer(entry.fidel, PERSONAL_COMPLETION + personalBoost(entry.count))
        }
        lexicon.complete(token, previousWord, limit = 3).forEachIndexed { rank, fidel ->
            offer(fidel, LEXICON_COMPLETION - 0.3 * rank)
        }

        if (words != null) {
            // With a consonant last ("sel"), its vowel is still to come: ል may
            // become ለ, ላ, ሌ … so every order of that consonant is searched.
            val last = token.last()
            val open = last.isLetter() && last.lowercaseChar() !in "aeioué"
            var bases = 0
            for (reading in readingsOf(token, words)) {
                if (bases == COMPLETION_BASES) break
                val text = reading.text
                val typed = text.length
                if (open) {
                    val code = text.last().code
                    if (code !in 0x1200..0x135A || (code - 0x1200) % 8 != FidelAlphabet.ORDER_SIXTH) continue
                    val stem = words.rangeOf(text.substring(0, typed - 1))
                    if (words.isEmpty(stem)) continue
                    bases++
                    for (form in FidelAlphabet.row(code - FidelAlphabet.ORDER_SIXTH)) {
                        val range = words.narrow(stem, typed - 1, form[0])
                        // The reading itself is already a candidate; its other vowels are guesses.
                        val shortest = if (form[0] == text.last()) typed + 1 else typed
                        words.forMostCommon(range, 2, shortest) { word, weight ->
                            offer(word, reading.score + completionScore(word, weight, typed, previousWord))
                        }
                    }
                } else {
                    if (words.isEmpty(reading.range) && last != 'u') continue
                    bases++
                    words.forMostCommon(reading.range, 3, typed + 1) { word, weight ->
                        offer(word, reading.score + completionScore(word, weight, typed, previousWord))
                    }
                }
                // A u may be on its way to ua: enku to እንኳን, qu to ቋንቋ.
                val row = text.last().code - FidelAlphabet.ORDER_U
                if (last == 'u' && row in 0x1200..0x1350 && row % 8 == 0 && FidelAlphabet.hasWa(row)) {
                    val wa = FidelAlphabet.syllable(row, FidelAlphabet.ORDER_WA)[0]
                    val range = words.narrow(words.rangeOf(text.substring(0, typed - 1)), typed - 1, wa)
                    words.forMostCommon(range, 2, typed) { word, weight ->
                        offer(word, reading.score + completionScore(word, weight, typed, previousWord))
                    }
                }
            }
        }
        return found.map { Scored(it.key, it.value) }
    }

    private fun completionScore(word: String, weight: Double, typed: Int, previousWord: String?): Double {
        val ahead = (word.length - typed).coerceAtLeast(0)
        var score = WORD_BONUS + COMPLETION_WEIGHT * weight - COMPLETION_PENALTY -
            (AHEAD_PENALTY * ahead).coerceAtMost(1.0)
        if (previousWord != null) score += nextWordBoost(previousWord, word)
        return score
    }

    private fun combineTokens(
        tokens: List<String>,
        previousWord: String?,
        personal: PersonalWords,
        perTokenLimit: Int = 4,
    ): List<Scored> {
        var beam = listOf(Scored("", 0.0))
        tokens.forEachIndexed { index, token ->
            val options = tokenCandidates(
                token,
                if (index == 0) previousWord else null,
                personal,
                perTokenLimit,
            )
            if (options.isEmpty()) return emptyList()
            val next = LinkedHashMap<String, Double>()
            for (prefix in beam) {
                for (option in options) {
                    val text = if (prefix.text.isEmpty()) option.text else prefix.text + " " + option.text
                    val score = prefix.score + option.score
                    val old = next[text]
                    if (old == null || score > old) next[text] = score
                }
            }
            beam = next.map { Scored(it.key, it.value) }
                .sortedWith(BEST_FIRST)
                .take(32)
        }
        return beam
    }

    /** Splits a spaceless Latin phrase into known words. */
    private fun segment(token: String, previousWord: String?): List<Scored> {
        if (token.length < 2) return emptyList()
        var beam = listOf(SegmentState(0, "", 0.0, 0))
        val finished = LinkedHashMap<String, Double>()

        while (beam.any { it.position < token.length }) {
            val next = mutableListOf<SegmentState>()
            for (state in beam) {
                if (state.position >= token.length) {
                    offerFinished(finished, state)
                    continue
                }
                if (state.segments >= 4) continue
                for (compact in lexicon.compactEntriesStartingAt(token, state.position, 12)) {
                    val key = compact.key
                    val entry = compact.entry
                    if (key.isEmpty() || state.position + key.length > token.length) continue
                    // A single letter word is almost always a bad split; keep
                    // real two-letter words such as "be" (በ).
                    if (key.length == 1 && token.length > key.length) continue
                    val newPosition = state.position + key.length
                    val text = if (state.text.isEmpty()) entry.fidel else state.text + " " + entry.fidel
                    // Each extra segment costs a little, so a single known word
                    // always beats a coincidental multi-word split.
                    val segmentScore = ln(1.0 + entry.frequency) + Lexicon.DICTIONARY_BONUS - 4.0
                    next += SegmentState(newPosition, text, state.score + segmentScore, state.segments + 1)
                }
                if (state.position == token.length) offerFinished(finished, state)
            }
            if (next.isEmpty()) {
                beam = emptyList()
                break
            }
            beam = next
                .groupBy { it.position to it.text }
                .mapValues { it.value.maxByOrNull { s -> s.score }!! }
                .values
                .sortedByDescending { it.score }
                .take(beamWidth)
        }
        beam.filter { it.position == token.length }.forEach { offerFinished(finished, it) }

        return finished.map { (text, score) ->
            Scored(text, score + if (previousWord == null) 0.0 else nextWordBoost(previousWord, text.substringBefore(' ')))
        }.sortedByDescending { it.score }
    }

    private fun offerFinished(finished: MutableMap<String, Double>, state: SegmentState) {
        val old = finished[state.text]
        if (old == null || state.score > old) finished[state.text] = state.score
    }

    /**
     * Every likely Fidel reading of [word], best first.
     *
     * Works letter by letter: the readings of the first letters are extended
     * by each way to read what comes next, and the best [beamWidth] are kept at
     * every position. A letter added at the end cannot change how the letters
     * well before it read, so those positions are taken from the last call and
     * a key press costs about the same however long the word is.
     */
    private fun readingsOf(word: String, words: WordList?): List<State> {
        val last = lastReading?.takeIf { it.words === words }
        if (last != null && last.word == word) return last.finished

        val length = word.length
        val steps = arrayOfNulls<Steps>(length)
        // Positions before [changed] read exactly as they did last time.
        var changed = 0
        if (last != null) {
            var common = 0
            while (common < length && common < last.word.length && word[common] == last.word[common]) common++
            while (changed < common) {
                val before = last.steps[changed] ?: break
                if (before.reach > common) break
                steps[changed++] = before
            }
        }

        val start = listOf(State("", 0.0, words?.everything ?: 0L, 0))
        val states = Array(length + 1) { position ->
            when {
                position == 0 -> start
                last != null && position <= changed -> last.states[position]
                else -> emptyList()
            }
        }
        val arriving = arrayOfNulls<ArrayList<State>>(length + 1)
        for (position in 0 until length) {
            if (position > changed) states[position] = keepBest(arriving[position], words)
            val here = states[position]
            val ways = steps[position] ?: stepsAt(word, position).also { steps[position] = it }
            if (here.isEmpty()) continue
            for (step in ways.list) {
                // Readings that end this early are already known.
                if (step.next <= changed) continue
                val there = arriving[step.next] ?: ArrayList<State>().also { arriving[step.next] = it }
                for (state in here) {
                    there += if (step.letter == NO_LETTER) {
                        State(state.text, state.score + step.score, state.range, state.lastStart)
                    } else {
                        State(
                            state.text + step.letter,
                            state.score + step.score,
                            words?.narrow(state.range, state.text.length, step.letter) ?: 0L,
                            position,
                        )
                    }
                }
            }
        }
        if (length > changed) states[length] = keepBest(arriving[length], words)
        val finished = states[length].filter { it.text.isNotEmpty() }.sortedByDescending { it.score }
        lastReading = Reading(word, words, steps, states, finished)
        return finished
    }

    /**
     * The best [beamWidth] readings that reach a position. Readings on their
     * way to a real word are kept even when their letters are less likely, so
     * a long common word is not lost halfway; their scores are unchanged.
     */
    private fun keepBest(states: List<State>?, words: WordList?): List<State> {
        if (states == null) return emptyList()
        if (states.size <= beamWidth) return states
        return states.sortedByDescending {
            it.score + if (words != null && !words.isEmpty(it.range)) PREFIX_KEEP else 0.0
        }.take(beamWidth)
    }

    /** Every way to read the letters of [word] at [position]. */
    private fun stepsAt(word: String, position: Int): Steps {
        val steps = ArrayList<Step>(12)
        // One past the last letter looked at. Looking past the end of the word
        // counts too: a letter typed there later may change these steps.
        var reach = position + 1
        fun at(token: String, start: Int): Boolean {
            if (start + token.length > reach) reach = start + token.length
            return word.startsWith(token, start)
        }

        val char = word[position]
        var consonant = false
        for (rule in consonantByFirst[char].orEmpty()) {
            if (!at(rule.token, position)) continue
            // Longest first, so after sh this is s with an h of its own: ኢስሃቅ
            // for ishaq. Possible, but less likely than ሸ unless a word says so.
            val split = if (consonant) SPLIT_PENALTY else 0.0
            consonant = true
            // Gemination is not written in Fidel. Typing "ss" means one ሰ.
            var end = position + rule.token.length
            if (at(rule.token, end)) {
                // ... unless the word really has two: kll -> ክልል, yhnn -> ይህንን.
                // Rules alone keep preferring one; the word list may pick two.
                for (spec in rule.specs) {
                    steps += Step(end, letter(spec, FidelAlphabet.ORDER_SIXTH), spec.penalty + split + DOUBLE_SPLIT_PENALTY)
                }
            }
            while (at(rule.token, end)) end += rule.token.length

            if (at("wa", end)) {
                for (spec in rule.specs) steps += Step(end + 2, letter(spec, FidelAlphabet.ORDER_WA), spec.penalty + split)
                // Also allow the literal reading: consonant (6th) + wa.
                for (spec in rule.specs) {
                    steps += Step(end, letter(spec, FidelAlphabet.ORDER_SIXTH), spec.penalty + split - 0.15)
                }
                continue
            }

            // Most people write the wa letters with a u: enkuan is እንኳን, guadegna
            // ጓደኛ, bilual ብሏል. Some add the w as well: enkuwan.
            val wa = when {
                rule.specs.none { FidelAlphabet.hasWa(it.base) } || !at("u", end) -> 0
                at("ua", end) -> 2
                at("uwa", end) -> 3
                else -> 0
            }
            if (wa > 0) {
                val penalty = split + if (wa == 3) UWA_PENALTY else 0.0
                for (spec in rule.specs) {
                    if (FidelAlphabet.hasWa(spec.base)) {
                        steps += Step(end + wa, letter(spec, FidelAlphabet.ORDER_WA), spec.penalty + penalty)
                    }
                }
            }

            var vowelTyped = false
            for (vowel in vowelRules) {
                if (!at(vowel.token, end)) continue
                // Two letters after all, as in ሉአላዊ; the word list knows which
                // words. Likewise i after ie: ሴ, or else ሲእ.
                val apart = split + (if (wa > 0) TWO_LETTERS_PENALTY else 0.0) + if (vowelTyped) SPLIT_PENALTY else 0.0
                vowelTyped = true
                val next = end + vowel.token.length
                if (next + 1 > reach) reach = next + 1
                for ((order, vowelPenalty) in vowel.choices) {
                    // A vowel typed last is meant: gwade is ጓደ on the way to
                    // ጓደኛ, not the shorter word ጓድ.
                    val dropped = if (order == FidelAlphabet.ORDER_SIXTH && next == word.length) {
                        TRAILING_VOWEL_DROP_PENALTY
                    } else {
                        0.0
                    }
                    for (spec in rule.specs) {
                        steps += Step(next, letter(spec, order), spec.penalty + vowelPenalty + dropped + apart)
                    }
                }
            }
            if (!vowelTyped) {
                for (spec in rule.specs) steps += Step(end, letter(spec, FidelAlphabet.ORDER_SIXTH), spec.penalty + split)
            }
        }
        if (consonant) return Steps(steps, reach)

        for (vowel in initialVowelRules) {
            if (!at(vowel.token, position)) continue
            val split = if (steps.isEmpty()) 0.0 else SPLIT_PENALTY
            for ((order, vowelPenalty) in vowel.choices) {
                steps += Step(position + vowel.token.length, FidelAlphabet.syllable(GLOTTAL_BASE, order)[0], vowelPenalty + split)
            }
        }
        if (steps.isEmpty()) {
            // Stray apostrophes are romanisation marks, not text. Digits,
            // punctuation and unknown letters pass through unchanged.
            val mark = char == '\'' || char == '’'
            steps += Step(position + 1, if (mark) NO_LETTER else char, 0.0)
        }
        return Steps(steps, reach)
    }

    private fun letter(spec: Spec, order: Int): Char = FidelAlphabet.syllable(spec.base, order)[0]

    private fun nextWordBoost(previousWord: String, candidate: String): Double {
        val match = lexicon.nextWords(previousWord).firstOrNull { it.first == candidate } ?: return 0.0
        return 1.5 + ln(1.0 + match.second)
    }

    private fun phraseContextBoost(fidel: String): Double {
        val words = fidel.split(' ')
        if (words.size < 2) return 0.0
        var score = 0.0
        for (i in 0 until words.size - 1) {
            score += nextWordBoost(words[i], words[i + 1]) * 0.7
        }
        return score
    }

    private fun personalBoost(count: Int): Double = 1.0 + ln(1.0 + count)

    private fun normalizeInput(value: String): String =
        Lexicon.normalize(value.replace('’', '\'').replace('‘', '\''))

    private fun buildConsonantRules(): List<ConsonantRule> {
        fun spec(base: Int, penalty: Double = 0.0) = Spec(base, penalty)
        fun rule(token: String, vararg specs: Spec) = ConsonantRule(token, specs.toList())

        val rules = mutableListOf(
            rule("h", spec(0x1200), spec(0x1210, -0.35), spec(0x1280, -0.70)),
            rule("H", spec(0x1210)),
            rule("l", spec(0x1208)), rule("L", spec(0x1208)),
            rule("m", spec(0x1218)), rule("M", spec(0x1218)),
            rule("r", spec(0x1228)), rule("R", spec(0x1228)),
            rule("s", spec(0x1230), spec(0x1338, -0.45)), rule("S", spec(0x1338)),
            rule("sh", spec(0x1238)), rule("x", spec(0x1238)), rule("X", spec(0x1238)),
            rule("q", spec(0x1240)), rule("Q", spec(0x1250)),
            rule("b", spec(0x1260)), rule("B", spec(0x1260)),
            rule("v", spec(0x1268)), rule("V", spec(0x1268)),
            rule("t", spec(0x1270), spec(0x1320, -0.45)), rule("T", spec(0x1320)),
            rule("t'", spec(0x1320)),
            rule("c", spec(0x1278), spec(0x1328, -0.45)),
            rule("ch", spec(0x1278), spec(0x1328, -0.45)),
            rule("C", spec(0x1328)), rule("ch'", spec(0x1328)),
            rule("kh", spec(0x12B8)),
            rule("n", spec(0x1290)), rule("N", spec(0x1290)),
            rule("ny", spec(0x1298)), rule("gn", spec(0x1298)),
            rule("k", spec(0x12A8), spec(0x1240, -0.40)), rule("K", spec(0x12A8), spec(0x1240, -0.40)),
            rule("w", spec(0x12C8)), rule("W", spec(0x12C8)),
            rule("z", spec(0x12D8)), rule("Z", spec(0x12D8)),
            rule("zh", spec(0x12E0)),
            rule("y", spec(0x12E8)), rule("Y", spec(0x12E8)),
            rule("d", spec(0x12F0)), rule("D", spec(0x12F0)),
            rule("j", spec(0x1300)), rule("J", spec(0x1300)),
            rule("g", spec(0x1308)), rule("G", spec(0x1308)),
            rule("P", spec(0x1330)), rule("p'", spec(0x1330)),
            rule("ts", spec(0x1338)),
            rule("f", spec(0x1348)), rule("F", spec(0x1348)),
            rule("p", spec(0x1350)),
        )
        return rules.sortedByDescending { it.token.length }
    }

    companion object {
        const val GLOTTAL_BASE = 0x12A0

        /** Marks a step that uses up a letter but writes nothing. */
        private const val NO_LETTER = '\u0000'
        private val BEST_FIRST = compareByDescending<Scored> { it.score }.thenBy { it.text }

        /**
         * A known word's bonus is WORD_BONUS plus up to WORD_WEIGHT for the
         * most common words. The weight stays small next to the vowel rules,
         * so a common word does not override a vowel the user typed
         * (neberu is ነበሩ, not ነበር); for guessing ahead frequency matters more.
         */
        private const val WORD_BONUS = 2.0
        private const val WORD_WEIGHT = 1.5
        private const val COMPLETION_WEIGHT = 3.0
        private const val DOUBLE_SPLIT_PENALTY = -0.6
        private const val TRAILING_VOWEL_DROP_PENALTY = -1.0
        private const val UWA_PENALTY = -0.1
        private const val TWO_LETTERS_PENALTY = -0.3

        /** Reading sh, ts, kh, ie … as two sounds instead of one. */
        private const val SPLIT_PENALTY = -0.2
        private const val PREFIX_KEEP = 2.0
        private const val COMPLETION_PENALTY = 1.0
        private const val AHEAD_PENALTY = 0.15

        /** What the user chose for exactly these letters goes before everything else. */
        private const val OWN_CHOICE = 70.0

        /**
         * For a word the user has written with other letters. Smaller than the
         * cost of any vowel, so it never outweighs the vowel typed.
         */
        private const val WRITTEN_BEFORE = 0.15
        private const val PERSONAL_COMPLETION = 6.0
        private const val LEXICON_COMPLETION = 4.0
        private const val MIN_COMPLETION_LETTERS = 2
        private const val COMPLETION_BASES = 6

        /** Rules and the hand-made lexicon only. */
        fun default(): Transliterator = Transliterator(Lexicon.loadDefault())

        /** With the 60 000-word Amharic list, loaded at once. */
        fun withAmharicWords(): Transliterator {
            val words = WordList.loadAmharicDefault()
            return Transliterator(Lexicon.loadDefault(), wordList = { words })
        }
    }
}
