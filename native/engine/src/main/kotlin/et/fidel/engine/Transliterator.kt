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
    private val beamWidth: Int = 128,
    /**
     * Amharic starts an `a` word with አ (first order). Tigrinya uses ኣ (fourth
     * order), so the same rule engine can serve both languages.
     */
    private val initialAGlottalOrder: Int = FidelAlphabet.ORDER_FIRST,
) {
    private data class Spec(val base: Int, val penalty: Double = 0.0)
    private data class ConsonantRule(val token: String, val specs: List<Spec>)
    private data class VowelRule(val token: String, val choices: List<Pair<Int, Double>>)
    private data class State(val position: Int, val text: String, val score: Double)
    private data class Scored(val text: String, val score: Double)
    private data class SegmentState(
        val position: Int,
        val text: String,
        val score: Double,
        val segments: Int,
    )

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
        personal: List<PersonalEntry> = emptyList(),
        limit: Int = 3,
    ): List<String> {
        val input = normalizeInput(latin)
        if (input.isEmpty()) return emptyList()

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
        if (tokens.size == 1) {
            val token = tokens[0]
            for (candidate in tokenCandidates(token, previousWord, personal, 16)) {
                offer(candidate.text, candidate.score)
            }

            val personalExact = personal.filter { Lexicon.normalize(it.latin) == token }
            for (entry in personalExact) {
                offer(entry.fidel, 70.0 + personalBoost(entry.count))
            }

            // Only segment a spaceless string when it is not already a known
            // word. A known word should not lose to a coincidental split.
            if (lexicon.lookup(input).none { !it.isPhrase }) {
                for (candidate in segment(token, previousWord)) {
                    offer(candidate.text, candidate.score)
                }
            }
        } else {
            val combinations = combineTokens(tokens, previousWord, personal)
            for (candidate in combinations) {
                val context = phraseContextBoost(candidate.text)
                offer(candidate.text, candidate.score + context)
            }
        }

        return scored.entries
            .sortedWith(compareByDescending<Map.Entry<String, Double>> { it.value }.thenBy { it.key })
            .map { it.key }
            .take(limit)
    }

    fun toFidel(latin: String, previousWord: String? = null): String =
        candidates(latin, previousWord, limit = 1).firstOrNull().orEmpty()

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
        personal: List<PersonalEntry>,
        limit: Int,
    ): List<Scored> {
        val scored = LinkedHashMap<String, Double>()
        fun offer(text: String, score: Double) {
            val old = scored[text]
            if (old == null || score > old) scored[text] = score
        }

        val normalized = Lexicon.normalize(token)
        for (entry in lexicon.lookup(normalized)) {
            offer(entry.fidel, ln(1.0 + entry.frequency) + Lexicon.DICTIONARY_BONUS)
        }

        for (candidate in generateWordReadings(normalized)) {
            offer(candidate.text, candidate.score)
        }

        for (entry in personal) {
            if (Lexicon.normalize(entry.latin) == normalized) {
                offer(entry.fidel, 10.0 + personalBoost(entry.count))
            }
        }

        // Any personal word with the same Fidel spelling is a preference signal
        // for that spelling, even when typed through a different Latin alias.
        val personalByFidel = personal.associate { it.fidel to it.count }
        return scored.map { (text, baseScore) ->
            var score = baseScore
            if (previousWord != null) {
                score += nextWordBoost(previousWord, text.substringBefore(' '))
            }
            val personalCount = personalByFidel[text]
            if (personalCount != null) score += personalBoost(personalCount)
            Scored(text, score)
        }.sortedWith(compareByDescending<Scored> { it.score }.thenBy { it.text })
            .take(limit)
    }

    private fun combineTokens(
        tokens: List<String>,
        previousWord: String?,
        personal: List<PersonalEntry>,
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
                .sortedWith(compareByDescending<Scored> { it.score }.thenBy { it.text })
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
                val entries = lexicon.compactEntriesStartingAt(token, state.position)
                    .sortedByDescending { it.frequency }
                for (entry in entries.take(12)) {
                    val key = lexicon.compactKeyOf(entry)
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
     * A beam search over token boundaries. Each state is a (Latin position,
     * Fidel prefix) pair; ambiguous consonant/vowel choices produce branches.
     */
    private fun generateWordReadings(word: String): List<Scored> {
        val finished = LinkedHashMap<String, Double>()
        var beam = listOf(State(0, "", 0.0))

        var guard = 0
        while (beam.isNotEmpty() && guard++ <= word.length * 4 + 8) {
            val nextStates = mutableListOf<State>()
            for (state in beam) {
                if (state.position >= word.length) {
                    offerFinished(finished, state.text, state.score)
                    continue
                }
                expandState(word, state, nextStates)
            }
            if (nextStates.isEmpty()) break
            beam = nextStates
                .groupBy { it.position to it.text }
                .mapValues { it.value.maxByOrNull { s -> s.score }!! }
                .values
                .sortedByDescending { it.score }
                .take(beamWidth)
        }
        beam.forEach { if (it.position >= word.length) offerFinished(finished, it.text, it.score) }

        return finished.map { Scored(it.key, it.value) }
            .sortedByDescending { it.score }
    }

    private fun offerFinished(finished: MutableMap<String, Double>, text: String, score: Double) {
        if (text.isEmpty()) return
        val old = finished[text]
        if (old == null || score > old) finished[text] = score
    }

    private fun expandState(word: String, state: State, output: MutableList<State>) {
        val position = state.position
        val char = word[position]

        val consonantRulesHere = consonantByFirst[char].orEmpty()
            .filter { word.startsWith(it.token, position) }
        if (consonantRulesHere.isNotEmpty()) {
            for (rule in consonantRulesHere) {
                // Gemination is not written in Fidel. Typing "ss" means one ሰ.
                var end = position + rule.token.length
                while (word.startsWith(rule.token, end)) end += rule.token.length

                if (word.startsWith("wa", end)) {
                    for (spec in rule.specs) {
                        output += State(
                            end + 2,
                            state.text + FidelAlphabet.syllable(spec.base, FidelAlphabet.ORDER_WA),
                            state.score + spec.penalty,
                        )
                    }
                    // Also allow the literal reading: consonant (6th) + wa.
                    for (spec in rule.specs) {
                        output += State(
                            end,
                            state.text + FidelAlphabet.syllable(spec.base, FidelAlphabet.ORDER_SIXTH),
                            state.score + spec.penalty - 0.15,
                        )
                    }
                    continue
                }

                val vowelMatches = vowelRules.filter { word.startsWith(it.token, end) }
                if (vowelMatches.isEmpty()) {
                    for (spec in rule.specs) {
                        output += State(
                            end,
                            state.text + FidelAlphabet.syllable(spec.base, FidelAlphabet.ORDER_SIXTH),
                            state.score + spec.penalty,
                        )
                    }
                } else {
                    for (vowel in vowelMatches) {
                        for ((order, vowelPenalty) in vowel.choices) {
                            val nextPosition = end + vowel.token.length
                            for (spec in rule.specs) {
                                output += State(
                                    nextPosition,
                                    state.text + FidelAlphabet.syllable(spec.base, order),
                                    state.score + spec.penalty + vowelPenalty,
                                )
                            }
                        }
                    }
                }
            }
            return
        }

        val initialVowels = initialVowelRules.filter { word.startsWith(it.token, position) }
        if (initialVowels.isNotEmpty()) {
            for (vowel in initialVowels) {
                for ((order, vowelPenalty) in vowel.choices) {
                    output += State(
                        position + vowel.token.length,
                        state.text + FidelAlphabet.syllable(GLOTTAL_BASE, order),
                        state.score + vowelPenalty,
                    )
                }
            }
            return
        }

        if (char == '\'' || char == '’') {
            // Stray apostrophes are romanisation marks, not text.
            output += State(position + 1, state.text, state.score)
            return
        }

        // Digits, punctuation, and unknown characters pass through unchanged.
        output += State(position + 1, state.text + char, state.score)
    }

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

        fun default(): Transliterator = Transliterator(Lexicon.loadDefault())
    }
}
