package et.fidel.keyboard

import android.content.Context

data class GameScores(
    val fidelBest: Int = 0,
    val speedBest: Int = 0,
    val wordsBest: Int = 0,
    val dailyBest: Int = 0,
    val dailyDate: String = "",
)

/** Local-only high scores for the typing games. */
class GameScoreStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("fidel_game_scores", Context.MODE_PRIVATE)

    fun snapshot(): GameScores = GameScores(
        fidelBest = prefs.getInt("fidel_best", 0),
        speedBest = prefs.getInt("speed_best", 0),
        wordsBest = prefs.getInt("words_best", 0),
        dailyBest = prefs.getInt("daily_best", 0),
        dailyDate = prefs.getString("daily_date", "") ?: "",
    )

    fun record(kind: String, value: Int, date: String? = null): GameScores {
        val current = snapshot()
        if (value < 0) return current
        when (kind) {
            "fidel" -> prefs.edit().putInt("fidel_best", maxOf(current.fidelBest, value)).apply()
            "speed" -> prefs.edit().putInt("speed_best", maxOf(current.speedBest, value)).apply()
            "words" -> prefs.edit().putInt("words_best", maxOf(current.wordsBest, value)).apply()
            "daily" -> {
                val day = date.orEmpty()
                if (day != current.dailyDate) {
                    prefs.edit()
                        .putInt("daily_best", value)
                        .putString("daily_date", day)
                        .apply()
                } else {
                    prefs.edit().putInt("daily_best", maxOf(current.dailyBest, value)).apply()
                }
            }
        }
        return snapshot()
    }
}
