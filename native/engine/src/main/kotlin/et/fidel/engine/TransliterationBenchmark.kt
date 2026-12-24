package et.fidel.engine

import kotlin.system.measureNanoTime

/** Run with `./gradlew -p native :fidel-engine:benchmark`. */
fun main() {
    run("rules and lexicon", Transliterator.default())
    val loadStarted = System.nanoTime()
    val withWords = Transliterator.withAmharicWords()
    println("Word list loaded in ${(System.nanoTime() - loadStarted) / 1_000_000} ms")
    run("with the word list", withWords)
}

private fun run(label: String, engine: Transliterator) {
    println("== $label")
    val inputs = listOf(
        "selam", "endet neh", "ishi", "amesegnalehu", "tena yistilign",
        "tenaystlgn", "ethiopia", "ityopya", "tena", "yistilign",
        "dehna neh", "adekagn", "enamesegnalen", "wedi",
        // Every prefix of a long word, as each key press sees it.
        "s", "se", "sel", "sela", "gwa", "gwad", "gwade", "gwadegn", "yemiseraw", "temaribet",
    )
    // Warm up the JIT before measuring, otherwise the first key press pays for
    // class loading and the result is not meaningful.
    repeat(2_000) { for (input in inputs) engine.candidates(input, limit = 3) }

    var iterations = 0
    val elapsed = measureNanoTime {
        repeat(2_000) {
            for (input in inputs) {
                engine.candidates(input, limit = 3)
                iterations++
            }
        }
    }
    val perKeyMs = elapsed / 1_000_000.0 / iterations
    println("Benchmark: $iterations transliteration calls, ${"%.4f".format(perKeyMs)} ms/call")
    inputs.forEach { println("$it -> ${engine.candidates(it, limit = 3)}") }
}
