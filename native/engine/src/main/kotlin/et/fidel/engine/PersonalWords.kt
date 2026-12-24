package et.fidel.engine

import java.util.TreeMap

/**
 * The user's own words, indexed for typing: an exact spelling, the words that
 * start with some letters, and how often a Fidel word was chosen are each one
 * lookup, however many words have been learned. Scanning a plain list on every
 * key press made typing slower with each new word.
 *
 * Not thread safe: the keyboard reads and updates it on its main thread.
 */
class PersonalWords(entries: Iterable<PersonalEntry> = emptyList()) {
    private val byLatin = TreeMap<String, MutableList<PersonalEntry>>()
    private val countByFidel = HashMap<String, Int>()

    /** How many spellings are known. */
    var size = 0
        private set

    init {
        for (entry in entries) add(entry)
    }

    private fun add(entry: PersonalEntry) {
        byLatin.getOrPut(Lexicon.normalize(entry.latin)) { ArrayList(1) } += entry
        countByFidel[entry.fidel] = (countByFidel[entry.fidel] ?: 0) + entry.count
        size++
    }

    /** Counts one more use of [fidel] typed as [latin]. */
    fun learn(latin: String, fidel: String, language: String = "am") {
        val spellings = byLatin.getOrPut(Lexicon.normalize(latin)) { ArrayList(1) }
        val index = spellings.indexOfFirst { it.fidel == fidel }
        if (index >= 0) {
            spellings[index] = spellings[index].copy(count = spellings[index].count + 1)
        } else {
            spellings += PersonalEntry(latin, fidel, 1, language)
            size++
        }
        countByFidel[fidel] = (countByFidel[fidel] ?: 0) + 1
    }

    /** What the user has typed with exactly these Latin letters. */
    fun exact(latin: String): List<PersonalEntry> = byLatin[latin].orEmpty()

    /** How often the user has chosen [fidel], under any spelling; null when never. */
    fun count(fidel: String): Int? = countByFidel[fidel]

    /** Calls [action] for every spelling that starts with [latin] and goes on. */
    inline fun forEachLonger(latin: String, action: (PersonalEntry) -> Unit) {
        for (spellings in longerThan(latin)) for (entry in spellings) action(entry)
    }

    @PublishedApi
    internal fun longerThan(latin: String): Collection<List<PersonalEntry>> =
        byLatin.subMap(latin, false, latin + '\uFFFF', false).values

    companion object {
        val NONE = PersonalWords()
    }
}
