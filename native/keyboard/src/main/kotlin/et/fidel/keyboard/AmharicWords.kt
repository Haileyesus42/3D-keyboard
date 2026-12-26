package et.fidel.keyboard

import android.os.SystemClock
import android.util.Log
import et.fidel.engine.FidelCompleter
import et.fidel.engine.Lexicon
import et.fidel.engine.Transliterator
import et.fidel.engine.WordList
import java.util.BitSet
import java.util.concurrent.atomic.AtomicBoolean

/**
 * The 60 000-word Amharic list, loaded once per process on a background
 * thread and shared by the keyboard and the app. Until it is ready [get]
 * returns null and the engine works from its rules alone, so neither the
 * keyboard nor a key press ever waits for it.
 */
object AmharicWords {
    private const val TAG = "FidelIME"
    private const val PRACTICE_WORDS = 120

    @Volatile
    private var list: WordList? = null
    private val started = AtomicBoolean(false)

    fun get(): WordList? = list

    fun preload() {
        if (!started.compareAndSet(false, true)) return
        Thread({
            val began = SystemClock.elapsedRealtime()
            runCatching { WordList.loadAmharicDefault() }
                .onSuccess {
                    list = it
                    Log.i(TAG, "Amharic word list: ${it.size} words in ${SystemClock.elapsedRealtime() - began} ms")
                    runCatching { practise(it) }
                }
                .onFailure {
                    Log.w(TAG, "Amharic word list did not load", it)
                    started.set(false)
                }
        }, "fidel-words").apply {
            isDaemon = true
            priority = Thread.NORM_PRIORITY - 2
        }.start()
    }

    /**
     * Android compiles code only after it has run a few hundred times, so the
     * first words typed after a start used to be the slowest. Typing common
     * words here, where nobody is waiting, gets that out of the way.
     */
    private fun practise(list: WordList) {
        val began = SystemClock.elapsedRealtime()
        val lexicon = Lexicon.loadDefault()
        val engine = Transliterator(lexicon, wordList = { list })
        lexicon.entries.asSequence()
            .filter { !it.isPhrase }
            .sortedByDescending { it.frequency }
            .map { it.latin }
            .distinct()
            .take(PRACTICE_WORDS)
            .forEach { word -> for (end in 1..word.length) engine.candidates(word.substring(0, end)) }
        val tapped = FidelCompleter(lexicon) { list }
        val picked = BitSet()
        for (entry in lexicon.entries.asSequence().filter { !it.isPhrase }.distinctBy { it.fidel }.take(PRACTICE_WORDS)) {
            for (end in 1..entry.fidel.length) tapped.suggest(entry.fidel.substring(0, end), picked)
        }
        Log.i(TAG, "Typing practised in ${SystemClock.elapsedRealtime() - began} ms")
    }
}
