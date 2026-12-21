package et.fidel.engine

enum class EthiopianDateFormat {
    AMHARIC_WORDS,
    GEEZ_NUMERALS,
    ARABIC_NUMERALS,
}

object EthiopianDateFormatter {
    private val units = arrayOf(
        "ዜሮ", "አንድ", "ሁለት", "ሦስት", "አራት", "አምስት",
        "ስድስት", "ሰባት", "ስምንት", "ዘጠኝ", "አስር",
    )
    private val tens = mapOf(
        2 to "ሃያ", 3 to "ሰላሳ", 4 to "አርባ", 5 to "አምሳ",
        6 to "ስድሳ", 7 to "ሰባ", 8 to "ሰማንያ", 9 to "ዘጠና",
    )

    fun format(
        date: EthiopianDate,
        style: EthiopianDateFormat = EthiopianDateFormat.ARABIC_NUMERALS,
        includeWeekday: Boolean = false,
    ): String {
        val month = date.monthName()
        val day = when (style) {
            EthiopianDateFormat.AMHARIC_WORDS -> numberToWords(date.day)
            EthiopianDateFormat.GEEZ_NUMERALS -> toGeez(date.day)
            EthiopianDateFormat.ARABIC_NUMERALS -> date.day.toString()
        }
        val year = when (style) {
            EthiopianDateFormat.AMHARIC_WORDS -> numberToWords(date.year)
            EthiopianDateFormat.GEEZ_NUMERALS -> toGeez(date.year)
            EthiopianDateFormat.ARABIC_NUMERALS -> date.year.toString()
        }
        val prefix = if (includeWeekday) "${date.weekdayName()}, " else ""
        return "$prefix$month $day ቀን $year ዓ.ም."
    }

    /** Compact form for a widget or a keyboard action. */
    fun short(date: EthiopianDate, style: EthiopianDateFormat = EthiopianDateFormat.GEEZ_NUMERALS): String {
        val day = when (style) {
            EthiopianDateFormat.AMHARIC_WORDS -> numberToWords(date.day)
            EthiopianDateFormat.GEEZ_NUMERALS -> toGeez(date.day)
            EthiopianDateFormat.ARABIC_NUMERALS -> date.day.toString()
        }
        val year = when (style) {
            EthiopianDateFormat.AMHARIC_WORDS -> numberToWords(date.year)
            EthiopianDateFormat.GEEZ_NUMERALS -> toGeez(date.year)
            EthiopianDateFormat.ARABIC_NUMERALS -> date.year.toString()
        }
        return "${date.monthName()} $day, $year"
    }

    fun numberToWords(value: Int): String {
        require(value >= 0 && value <= 9999) { "word form is implemented for 0..9999, got $value" }
        if (value == 0) return units[0]
        val parts = mutableListOf<String>()
        val thousands = value / 1000
        val hundreds = (value / 100) % 10
        val rest = value % 100

        if (thousands > 0) {
            parts += if (thousands == 1) "አንድ ሺህ" else "${underThousand(thousands)} ሺህ"
        }
        if (hundreds > 0) {
            parts += if (hundreds == 1) "መቶ" else "${units[hundreds]} መቶ"
        }
        if (rest > 0) parts += underHundred(rest)
        return parts.joinToString(" ")
    }

    private fun underThousand(value: Int): String {
        val hundreds = value / 100
        val rest = value % 100
        val parts = mutableListOf<String>()
        if (hundreds > 0) parts += if (hundreds == 1) "መቶ" else "${units[hundreds]} መቶ"
        if (rest > 0) parts += underHundred(rest)
        return parts.joinToString(" ")
    }

    private fun underHundred(value: Int): String {
        require(value in 1..99)
        if (value <= 10) return units[value]
        if (value < 20) return "አስራ ${units[value - 10]}"
        val ten = value / 10
        val one = value % 10
        val base = tens.getValue(ten)
        return if (one == 0) base else "$base ${units[one]}"
    }

    /** Ge'ez numerals, e.g. 2018 -> ፳፻፲፰. */
    fun toGeez(value: Int): String {
        require(value >= 0) { "value must not be negative" }
        if (value == 0) return "0"
        if (value >= 100) {
            return if (value < 10_000) {
                val hundreds = value / 100
                val rest = value % 100
                val head = if (hundreds == 1) "፻" else "${toGeezUnderHundred(hundreds)}፻"
                head + if (rest == 0) "" else toGeezUnderHundred(rest)
            } else {
                // Only years in the Amete Mihret era are needed by the app, but
                // this keeps the formatter predictable for larger values.
                val high = value / 10_000
                val low = value % 10_000
                toGeez(high) + "፼" + if (low == 0) "" else toGeez(low)
            }
        }
        return toGeezUnderHundred(value)
    }

    private fun toGeezUnderHundred(value: Int): String {
        require(value in 1..99)
        val ones = listOf("", "፩", "፪", "፫", "፬", "፭", "፮", "፯", "፰", "፱")
        val tenSymbols = listOf("", "፲", "፳", "፴", "፵", "፶", "፷", "፸", "፹", "፺")
        val ten = value / 10
        val one = value % 10
        return tenSymbols[ten] + ones[one]
    }
}
