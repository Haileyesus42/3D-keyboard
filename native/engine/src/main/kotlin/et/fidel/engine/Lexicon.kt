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
    private val exact: Map<String, List<LexiconEntry>>
    private val compact: Map<String, List<LexiconEntry>>
    private val compactByFirst: Map<Char, List<LexiconEntry>>
    private val words: List<LexiconEntry>
    private val nextByPrevious: Map<String, List<Pair<String, Double>>>

    init {
        val exact = LinkedHashMap<String, MutableList<LexiconEntry>>()
        val compact = LinkedHashMap<String, MutableList<LexiconEntry>>()
        val compactByFirst = LinkedHashMap<Char, MutableList<LexiconEntry>>()
        val next = LinkedHashMap<String, MutableMap<String, Double>>()

        for (entry in entries) {
            exact.getOrPut(normalize(entry.latin)) { mutableListOf() }.add(entry)
            val compactKey = compactKey(entry.latin)
            compact.getOrPut(compactKey) { mutableListOf() }.add(entry)
            compactByFirst.getOrPut(compactKey.first()) { mutableListOf() }.add(entry)

            val fidelWords = entry.fidel.split(' ').filter { it.isNotEmpty() }
            for (i in 0 until fidelWords.size - 1) {
                val row = next.getOrPut(fidelWords[i]) { LinkedHashMap() }
                row[fidelWords[i + 1]] = (row[fidelWords[i + 1]] ?: 0.0) + entry.frequency
            }
        }

        this.exact = exact.mapValues { it.value.sortedByDescending { e -> e.frequency } }
        this.compact = compact
        this.compactByFirst = compactByFirst
        this.words = entries.filter { !it.isPhrase }.sortedByDescending { it.frequency }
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

    /** Candidate entries for a segment starting at [start]. */
    fun compactEntriesStartingAt(value: String, start: Int): List<LexiconEntry> {
        val first = value.getOrNull(start) ?: return emptyList()
        return compactByFirst[first].orEmpty().filter {
            compactKey(it.latin).let { key -> value.startsWith(key, start) }
        }
    }

    fun compactKeyOf(entry: LexiconEntry): String = compactKey(entry.latin)

    fun nextWords(previousFidel: String): List<Pair<String, Double>> =
        nextByPrevious[previousFidel].orEmpty()

    /** Common phrases are shown when the composing field is empty. */
    fun commonPhrases(limit: Int = 6): List<String> =
        entries.asSequence()
            .filter { it.isPhrase }
            .sortedByDescending { it.frequency }
            .map { it.fidel }
            .distinct()
            .take(limit)
            .toList()

    /** Latin-prefix completions, e.g. "sel" -> ["ሰላም", "ሰላምታ"]. */
    fun complete(
        latinPrefix: String,
        previousFidel: String? = null,
        limit: Int = 5,
        caseSensitive: Boolean = true,
    ): List<String> {
        if (latinPrefix.isEmpty()) return emptyList()
        val prefix = if (caseSensitive) latinPrefix else latinPrefix.lowercase()
        return words.asSequence()
            .filter { entry ->
                val latin = if (caseSensitive) entry.latin else entry.latin.lowercase()
                latin.startsWith(prefix)
            }
            .map { it.fidel to scoreWord(it, previousFidel) }
            .distinctBy { it.first }
            .sortedByDescending { it.second }
            .map { it.first }
            .take(limit)
            .toList()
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

        fun normalize(value: String): String =
            value.trim().replace(Regex("\\s+"), " ")

        fun compactKey(value: String): String =
            value.replace(" ", "").replace("\t", "")

        fun fromEntries(entries: List<LexiconEntry>): Lexicon = Lexicon(entries)
    }
}
