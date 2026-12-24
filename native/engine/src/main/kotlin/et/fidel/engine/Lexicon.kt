package et.fidel.engine

import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import kotlin.math.ln

/** One Latin spelling / Fidel reading pair. [frequency] is a relative weight. */
data class LexiconEntry(
    val latin: String,
    val fidel: String,
    val frequency: Double,
) {
    val isPhrase: Boolean get() = fidel.contains(' ')
}

/**
 * A small in-memory lexicon. It deliberately has no SQLite or Android
 * dependency: the keyboard and the tests load exactly the same data.
 *
 * TSV format: latin <TAB> fidel <TAB> frequency (frequency is optional).
 */
class Lexicon private constructor(
    val entries: List<LexiconEntry>,
) {
    /** An entry with its spelling written without spaces, prepared once. */
    class Compact(val key: String, val entry: LexiconEntry)

    private val exact: Map<String, List<LexiconEntry>>
    private val compact: Map<String, List<LexiconEntry>>

    /** By first letter, most common first. */
    private val compactByFirst: Map<Char, List<Compact>>

    /** Single words sorted by spelling, as typed and in lower case, so a prefix is one run. */
    private val wordsBySpelling: List<Pair<String, LexiconEntry>>
    private val wordsByLowerCase: List<Pair<String, LexiconEntry>>
    private val phrases: List<String>
    private val nextByPrevious: Map<String, List<Pair<String, Double>>>

    init {
        val exact = LinkedHashMap<String, MutableList<LexiconEntry>>()
        val compact = LinkedHashMap<String, MutableList<LexiconEntry>>()
        val compactByFirst = LinkedHashMap<Char, MutableList<Compact>>()
        val next = LinkedHashMap<String, MutableMap<String, Double>>()

        for (entry in entries) {
            exact.getOrPut(normalize(entry.latin)) { mutableListOf() }.add(entry)
            val compactKey = compactKey(entry.latin)
            compact.getOrPut(compactKey) { mutableListOf() }.add(entry)
            compactByFirst.getOrPut(compactKey.first()) { mutableListOf() }.add(Compact(compactKey, entry))

            val fidelWords = entry.fidel.split(' ').filter { it.isNotEmpty() }
            for (i in 0 until fidelWords.size - 1) {
                val row = next.getOrPut(fidelWords[i]) { LinkedHashMap() }
                row[fidelWords[i + 1]] = (row[fidelWords[i + 1]] ?: 0.0) + entry.frequency
            }
        }

        this.exact = exact.mapValues { it.value.sortedByDescending { e -> e.frequency } }
        this.compact = compact
        this.compactByFirst = compactByFirst.mapValues { it.value.sortedByDescending { c -> c.entry.frequency } }
        val words = entries.filter { !it.isPhrase }.sortedByDescending { it.frequency }
        this.wordsBySpelling = words.map { it.latin to it }.sortedBy { it.first }
        this.wordsByLowerCase = words.map { it.latin.lowercase() to it }.sortedBy { it.first }
        this.phrases = entries.filter { it.isPhrase }.sortedByDescending { it.frequency }.map { it.fidel }.distinct()
        this.nextByPrevious = next.mapValues { map ->
            map.value.entries
                .sortedByDescending { it.value }
                .map { it.key to it.value }
        }
    }

    fun lookup(latin: String): List<LexiconEntry> =
        exact[normalize(latin)].orEmpty()

    fun lookupCompact(latin: String): List<LexiconEntry> =
        compact[compactKey(latin)].orEmpty()

    /** The [limit] most common entries spelled by the letters of [value] from [start] on. */
    fun compactEntriesStartingAt(value: String, start: Int, limit: Int): List<Compact> {
        val first = value.getOrNull(start) ?: return emptyList()
        val found = ArrayList<Compact>(4)
        for (compact in compactByFirst[first].orEmpty()) {
            if (!value.startsWith(compact.key, start)) continue
            found += compact
            if (found.size == limit) break
        }
        return found
    }

    fun nextWords(previousFidel: String): List<Pair<String, Double>> =
        nextByPrevious[previousFidel].orEmpty()

    /** Common phrases are shown when the composing field is empty. */
    fun commonPhrases(limit: Int = 6): List<String> = phrases.take(limit)

    /** Latin-prefix completions, e.g. "sel" -> ["ሰላም", "ሰላምታ"]. */
    fun complete(
        latinPrefix: String,
        previousFidel: String? = null,
        limit: Int = 5,
        caseSensitive: Boolean = true,
    ): List<String> {
        if (latinPrefix.isEmpty()) return emptyList()
        val prefix = if (caseSensitive) latinPrefix else latinPrefix.lowercase()
        val sorted = if (caseSensitive) wordsBySpelling else wordsByLowerCase
        var low = 0
        var high = sorted.size
        while (low < high) {
            val middle = (low + high) ushr 1
            if (sorted[middle].first < prefix) low = middle + 1 else high = middle
        }
        val scores = LinkedHashMap<String, Double>()
        while (low < sorted.size && sorted[low].first.startsWith(prefix)) {
            val entry = sorted[low++].second
            val score = scoreWord(entry, previousFidel)
            val old = scores[entry.fidel]
            if (old == null || score > old) scores[entry.fidel] = score
        }
        return scores.entries.sortedByDescending { it.value }.take(limit).map { it.key }
    }

    private fun scoreWord(entry: LexiconEntry, previousFidel: String?): Double {
        var score = ln(1.0 + entry.frequency) + DICTIONARY_BONUS
        val context = nextByPrevious[previousFidel.orEmpty()]?.firstOrNull { it.first == entry.fidel }
        if (context != null) score += 1.5 + ln(1.0 + context.second)
        return score
    }

    /** Next-word predictions after a committed word. */
    fun predictNext(previousFidel: String, limit: Int = 4): List<String> =
        nextWords(previousFidel).take(limit).map { it.first }

    companion object {
        const val DICTIONARY_BONUS = 6.0
        private const val DEFAULT_RESOURCE = "/lexicon.tsv"

        fun loadDefault(): Lexicon =
            load(javaClass.getResourceAsStream(DEFAULT_RESOURCE)
                ?: error("Missing lexicon resource $DEFAULT_RESOURCE"))

        fun loadEnglishDefault(): Lexicon =
            load(javaClass.getResourceAsStream("/english.tsv")
                ?: error("Missing English lexicon resource /english.tsv"))

        fun loadTigrinyaDefault(): Lexicon =
            load(javaClass.getResourceAsStream("/lexicon-ti.tsv")
                ?: error("Missing Tigrinya lexicon resource /lexicon-ti.tsv"))

        fun loadOromoDefault(): Lexicon =
            load(javaClass.getResourceAsStream("/lexicon-om.tsv")
                ?: error("Missing Oromo lexicon resource /lexicon-om.tsv"))

        fun load(stream: java.io.InputStream): Lexicon {
            val parsed = mutableListOf<LexiconEntry>()
            BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8)).useLines { lines ->
                lines.forEachIndexed { index, raw ->
                    val line = raw.trim()
                    if (line.isEmpty() || line.startsWith("#")) return@forEachIndexed
                    val columns = line.split('\t')
                    if (columns.size < 2) {
                        error("lexicon.tsv line ${index + 1}: expected latin<TAB>fidel<TAB>frequency")
                    }
                    val frequency = columns.getOrNull(2)?.toDoubleOrNull() ?: 1.0
                    parsed += LexiconEntry(columns[0].trim(), columns[1].trim(), frequency)
                }
            }
            return Lexicon(parsed)
        }

        private val SPACES = Regex("\\s+")

        /** Trims and joins runs of spaces. Typed letters have none, so they come back as they are. */
        fun normalize(value: String): String =
            if (value.none { it.isWhitespace() }) value else value.trim().replace(SPACES, " ")

        fun compactKey(value: String): String =
            value.replace(" ", "").replace("\t", "")

        fun fromEntries(entries: List<LexiconEntry>): Lexicon = Lexicon(entries)
    }
}
