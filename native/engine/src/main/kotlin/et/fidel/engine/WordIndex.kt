package et.fidel.engine

/**
 * Finds things by the words that describe them, in Fidel or Latin letters.
 * A whole word counts more than the start of one, and a word near the front of
 * an item's list more than one near the end.
 *
 * [words] holds the words of item 0, item 1 and so on, best first. The first
 * [chosen] of an item's words all count as its best. Items marked by
 * [favourite] come first among equals.
 */
class WordIndex(
    words: List<List<String>>,
    chosen: (Int) -> Int = { 0 },
    private val favourite: (Int) -> Boolean = { false },
) {
    private val vocabulary: Array<String>

    /** For every word, the items it describes: the item number and the word's place in its list. */
    private val items: Array<IntArray>

    init {
        val found = HashMap<String, IntList>()
        words.forEachIndexed { item, list ->
            val best = chosen(item)
            list.forEachIndexed { position, word ->
                val key = key(word)
                val place = if (position < best) 0 else minOf(position - best + 1, PLACES - 1)
                if (key.isNotEmpty()) found.getOrPut(key) { IntList() }.add(item * PLACES + place)
            }
        }
        vocabulary = found.keys.toTypedArray().apply { sort() }
        items = Array(vocabulary.size) { found.getValue(vocabulary[it]).toArray() }
    }

    /** The items for [query], best first. Several words must all fit. */
    fun find(query: String, limit: Int): List<Int> = find(listOf(query), limit)

    /** The same for several readings of what was typed, the most likely first. */
    fun find(queries: List<String>, limit: Int): List<Int> {
        val best = HashMap<Int, Int>()
        queries.forEachIndexed { reading, query ->
            var fits: HashMap<Int, Int>? = null
            for (word in query.split(' ')) {
                val key = key(word)
                if (key.isEmpty()) continue
                val matches = matches(key)
                val before = fits
                fits = if (before == null) {
                    matches
                } else {
                    HashMap<Int, Int>().apply {
                        for ((item, cost) in matches) before[item]?.let { put(item, it + cost) }
                    }
                }
            }
            for ((item, cost) in fits.orEmpty()) {
                val total = cost + reading * OTHER_READING
                if (total < (best[item] ?: Int.MAX_VALUE)) best[item] = total
            }
        }
        return best.entries
            .sortedWith(compareBy({ it.value - if (favourite(it.key)) FAVOURITE else 0 }, { it.key }))
            .take(limit)
            .map { it.key }
    }

    private fun matches(key: String): HashMap<Int, Int> {
        val found = HashMap<Int, Int>()
        var at = vocabulary.binarySearch(key).let { if (it < 0) -it - 1 else it }
        while (at < vocabulary.size && vocabulary[at].startsWith(key)) {
            val extra = vocabulary[at].length - key.length
            // One letter says too little to be worth guessing from its beginning.
            if (extra > 0 && key.length < 2) break
            val word = if (extra == 0) 0 else BEGINNING + minOf(extra, 20)
            for (entry in items[at]) {
                val cost = word + entry % PLACES
                val item = entry / PLACES
                if (cost < (found[item] ?: Int.MAX_VALUE)) found[item] = cost
            }
            at++
        }
        return found
    }

    private class IntList {
        private var values = IntArray(4)
        private var size = 0
        fun add(value: Int) {
            if (size == values.size) values = values.copyOf(size * 2)
            values[size++] = value
        }
        fun toArray(): IntArray = values.copyOf(size)
    }

    companion object {
        private const val PLACES = 64
        private const val BEGINNING = 100
        private const val OTHER_READING = 40
        private const val FAVOURITE = 30

        /**
         * One spelling for letters that sound the same in Amharic, so ፀሐይ, ጸሀይ
         * and ፀሃይ are one word, and ኣንበሳ in Tigrinya finds what አንበሳ does.
         */
        fun key(word: String): String {
            val plain = word.trim().lowercase()
            if (plain.none { it in '\u1200'..'\u137F' }) return plain
            return buildString(plain.length) {
                for (letter in plain) {
                    val order = letter.code and 7
                    append(
                        when (letter.code and 0xFFF8) {
                            0x1200, 0x1210, 0x1280 -> guttural(0x1200, order) // ሀ ሐ ኀ
                            0x12A0, 0x12D0 -> guttural(0x12A0, order) // አ ዐ
                            0x1220 -> (0x1230 + order).toChar() // ሠ
                            0x1340 -> (0x1338 + order).toChar() // ፀ
                            else -> letter
                        },
                    )
                }
            }
        }

        /** The first and the fourth order of these letters sound the same: ሀ ሃ, አ ኣ. */
        private fun guttural(row: Int, order: Int): Char = (row + if (order == 0) 3 else order).toChar()
    }
}
