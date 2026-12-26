package et.fidel.engine

import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.util.PriorityQueue
import kotlin.math.ln

/**
 * Words of one language and how often each appears in a large body of text.
 *
 * The transliterator reads one Latin word many ways (ተ or ጠ, ሰ or ጸ, which
 * vowel order). This list says which of those readings are real words and
 * how common each one is, and completes a word from its first letters.
 *
 * Words are kept sorted, so every prefix is one contiguous range, and a
 * segment tree over the counts finds the most common words in a range
 * without scanning it: a lookup costs a few binary searches however many
 * words share the prefix.
 *
 * TSV format: word <TAB> count. Lines starting with # are comments.
 */
class WordList private constructor(
    private val words: Array<String>,
    private val counts: IntArray,
) {
    val size: Int get() = words.size

    private val logMax = ln(1.0 + (counts.maxOrNull() ?: 0)).coerceAtLeast(1.0)

    /** How common each word is on a log scale: near 0 for a rare word, 1 for the most common. */
    private val weights = FloatArray(words.size) { weightOf(counts[it]).toFloat() }

    /** The weight of a word that appears [count] times. */
    internal fun weightOf(count: Int): Double = ln(1.0 + count) / logMax

    /** Leaf count: the smallest power of two that holds every word. */
    private val leaves = Integer.highestOneBit(maxOf(1, words.size - 1)) shl 1

    /** tree[node] is the index of the most common word under that node, or -1. */
    private val tree = IntArray(leaves * 2) { -1 }

    init {
        for (index in words.indices) tree[leaves + index] = index
        for (node in leaves - 1 downTo 1) tree[node] = moreCommon(tree[2 * node], tree[2 * node + 1])
    }

    /** How often [word] appears; 0 when it is not in the list. */
    fun count(word: String): Int {
        val index = words.binarySearch(word)
        return if (index >= 0) counts[index] else 0
    }

    operator fun contains(word: String): Boolean = words.binarySearch(word) >= 0

    /** 0 for an unknown word, otherwise from just above 0 (rare) to 1 (the most common word). */
    fun weight(word: String): Double {
        val index = words.binarySearch(word)
        return if (index >= 0) weights[index].toDouble() else 0.0
    }

    /** True when some word starts with [prefix], or is [prefix]. */
    fun hasPrefix(prefix: String): Boolean = !isEmpty(rangeOf(prefix))

    /**
     * The [limit] most common words that start with [prefix], most common
     * first. [prefix] itself is left out unless [includeSelf].
     */
    fun completions(prefix: String, limit: Int, includeSelf: Boolean = false): List<String> {
        if (prefix.isEmpty()) return emptyList()
        val result = ArrayList<String>(limit)
        forMostCommon(rangeOf(prefix), limit, if (includeSelf) prefix.length else prefix.length + 1) { word, _ ->
            result += word
        }
        return result
    }

    // ---- Ranges ----------------------------------------------------------
    // The words that share a prefix sit next to each other, so a prefix is a
    // range of indexes, packed in a Long to avoid an object per step. Adding a
    // letter narrows the range by comparing that one letter only.

    /** Every word: the range of the empty prefix. */
    internal val everything: Long get() = pack(0, words.size)

    internal fun isEmpty(range: Long): Boolean = from(range) >= to(range)

    /** The words of [range], which share [depth] letters, whose next letter is [letter]. */
    internal fun narrow(range: Long, depth: Int, letter: Char): Long {
        val end = to(range)
        val start = firstAtLeast(from(range), end, depth, letter.code)
        // Most narrowings end empty or tiny; look right after the start before searching the rest.
        if (start >= end || letterAt(start, depth) != letter.code) return pack(start, start)
        return pack(start, firstAtLeast(start + 1, end, depth, letter.code + 1))
    }

    internal fun rangeOf(prefix: String): Long {
        var range = everything
        for (depth in prefix.indices) {
            range = narrow(range, depth, prefix[depth])
            if (isEmpty(range)) break
        }
        return range
    }

    /** [weight] of the word that is exactly the [length]-letter prefix of [range]; 0 when it is no word. */
    internal fun weightOfPrefix(range: Long, length: Int): Double {
        val first = from(range)
        // The prefix itself sorts before every longer word.
        return if (first < to(range) && words[first].length == length) weights[first].toDouble() else 0.0
    }

    /** How common the most common word of [range] is. */
    internal fun bestWeight(range: Long): Double {
        val best = mostCommonIn(from(range), to(range))
        return if (best < 0) 0.0 else weights[best].toDouble()
    }

    /** The [limit] most common words of [range] with at least [minLength] letters, with their weights. */
    internal inline fun forMostCommon(range: Long, limit: Int, minLength: Int, action: (String, Double) -> Unit) {
        if (isEmpty(range) || limit <= 0) return
        var found = 0
        // Ranges still to search, each with the index of its most common word.
        val parts = PriorityQueue<IntArray>(8, compareByDescending<IntArray> { counts[it[2]] })
        parts += intArrayOf(from(range), to(range), mostCommonIn(from(range), to(range)))
        while (found < limit && parts.isNotEmpty()) {
            val part = parts.poll()
            val best = part[2]
            if (words[best].length >= minLength) {
                action(words[best], weights[best].toDouble())
                found++
            }
            if (part[0] < best) parts += intArrayOf(part[0], best, mostCommonIn(part[0], best))
            if (best + 1 < part[1]) parts += intArrayOf(best + 1, part[1], mostCommonIn(best + 1, part[1]))
        }
    }

    private fun pack(from: Int, to: Int): Long = (from.toLong() shl 32) or to.toLong()
    private fun from(range: Long): Int = (range ushr 32).toInt()
    private fun to(range: Long): Int = range.toInt()

    private fun letterAt(index: Int, depth: Int): Int {
        val word = words[index]
        return if (depth < word.length) word[depth].code else -1
    }

    /** First index in [from, to) whose letter at [depth] is [code] or later. */
    private fun firstAtLeast(from: Int, to: Int, depth: Int, code: Int): Int {
        var low = from
        var high = to
        while (low < high) {
            val middle = (low + high) ushr 1
            if (letterAt(middle, depth) < code) low = middle + 1 else high = middle
        }
        return low
    }

    private fun moreCommon(a: Int, b: Int): Int = when {
        a < 0 -> b
        b < 0 -> a
        counts[b] > counts[a] -> b
        else -> a
    }

    /** Index of the most common word in [from, to). */
    private fun mostCommonIn(from: Int, to: Int): Int {
        var best = -1
        var low = from + leaves
        var high = to + leaves
        while (low < high) {
            if (low and 1 == 1) best = moreCommon(best, tree[low++])
            if (high and 1 == 1) best = moreCommon(best, tree[--high])
            low = low shr 1
            high = high shr 1
        }
        return best
    }

    companion object {
        private const val AMHARIC_RESOURCE = "/amharic-words.tsv"

        /** The Amharic list built by scripts/build-amharic-words.py (60 000 words). */
        fun loadAmharicDefault(): WordList =
            load(
                WordList::class.java.getResourceAsStream(AMHARIC_RESOURCE)
                    ?: error("Missing word list resource $AMHARIC_RESOURCE"),
            )

        fun load(stream: InputStream): WordList {
            val words = ArrayList<String>(65_536)
            var counts = IntArray(65_536)
            BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { reader ->
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isEmpty() || line[0] == '#') continue
                    val tab = line.indexOf('\t')
                    val word = (if (tab < 0) line else line.substring(0, tab)).trim()
                    if (word.isEmpty()) continue
                    val count = if (tab < 0) 1 else line.substring(tab + 1).trim().toIntOrNull() ?: 1
                    if (words.size == counts.size) counts = counts.copyOf(counts.size * 2)
                    counts[words.size] = count.coerceAtLeast(1)
                    words += word
                }
            }
            return build(words, counts.copyOf(words.size))
        }

        fun fromCounts(counts: Map<String, Int>): WordList =
            build(counts.keys.toList(), counts.values.map { it.coerceAtLeast(1) }.toIntArray())

        private fun build(words: List<String>, counts: IntArray): WordList {
            val sorted = (1 until words.size).all { words[it - 1] < words[it] }
            if (sorted) return WordList(words.toTypedArray(), counts)
            // Sort by word; a repeated word keeps its largest count.
            val merged = java.util.TreeMap<String, Int>()
            words.forEachIndexed { index, word ->
                merged[word] = maxOf(merged[word] ?: 0, counts[index])
            }
            return WordList(merged.keys.toTypedArray(), merged.values.toIntArray())
        }
    }
}
