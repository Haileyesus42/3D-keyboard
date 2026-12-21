package et.fidel.engine

import java.time.LocalDate
import java.time.ZoneId

data class EthiopianDate(val year: Int, val month: Int, val day: Int) : Comparable<EthiopianDate> {
    init {
        require(month in 1..13) { "month must be 1..13, got $month" }
        require(day >= 1 && day <= EthiopianCalendar.monthLength(year, month)) {
            "invalid Ethiopian day $day for $year-$month"
        }
    }

    fun toJdn(): Int = EthiopianCalendar.toJdn(this)
    fun weekdayIndex(): Int = Math.floorMod(toJdn() + 1, 7)
    fun weekdayName(): String = FidelAlphabet.dayNames[weekdayIndex()]
    fun monthName(): String = FidelAlphabet.monthNames[month - 1]

    fun addDays(days: Int): EthiopianDate =
        EthiopianCalendar.fromJdn(toJdn() + days)

    override fun compareTo(other: EthiopianDate): Int =
        compareValuesBy(this, other, EthiopianDate::year, EthiopianDate::month, EthiopianDate::day)

    override fun toString(): String = "%04d-%02d-%02d".format(year, month, day)
}

data class GregorianDate(val year: Int, val month: Int, val day: Int) {
    fun toJdn(): Int = EthiopianCalendar.gregorianToJdn(this)
    override fun toString(): String = "%04d-%02d-%02d".format(year, month, day)
}

/**
 * Proleptic Gregorian <-> Amete Mihret arithmetic.
 *
 * JDN here is the integer Julian Day Number (the day beginning at noon), which
 * is why the epoch constants are integers rather than .5 values.
 */
object EthiopianCalendar {
    const val JDN_1_MESKEREM_1 = 1724221

    fun isLeapYear(year: Int): Boolean = year % 4 == 3

    fun monthLength(year: Int, month: Int): Int = when (month) {
        in 1..12 -> 30
        13 -> if (isLeapYear(year)) 6 else 5
        else -> throw IllegalArgumentException("month must be 1..13, got $month")
    }

    fun daysInYear(year: Int): Int = if (isLeapYear(year)) 366 else 365

    fun toJdn(date: EthiopianDate): Int =
        JDN_1_MESKEREM_1 +
            365 * (date.year - 1) +
            Math.floorDiv(date.year, 4) +
            30 * (date.month - 1) +
            date.day - 1

    fun fromJdn(jdn: Int): EthiopianDate {
        val days = jdn - JDN_1_MESKEREM_1
        var year = Math.floorDiv(4L * days, 1461L).toInt() + 1
        while (toJdn(EthiopianDate(year + 1, 1, 1)) <= jdn) year++
        while (toJdn(EthiopianDate(year, 1, 1)) > jdn) year--

        val dayOfYear = jdn - toJdn(EthiopianDate(year, 1, 1))
        return if (dayOfYear < 360) {
            val month = dayOfYear / 30 + 1
            val day = dayOfYear % 30 + 1
            EthiopianDate(year, month, day)
        } else {
            val day = dayOfYear - 360 + 1
            EthiopianDate(year, 13, day)
        }
    }

    fun gregorianToJdn(date: GregorianDate): Int {
        val a = Math.floorDiv(14 - date.month, 12)
        val y = date.year + 4800 - a
        val m = date.month + 12 * a - 3
        return date.day + Math.floorDiv(153 * m + 2, 5) + 365 * y +
            Math.floorDiv(y, 4) - Math.floorDiv(y, 100) + Math.floorDiv(y, 400) - 32045
    }

    fun fromJdnGregorian(jdn: Int): GregorianDate {
        val a = jdn + 32044
        val b = Math.floorDiv(4 * a + 3, 146097)
        val c = a - Math.floorDiv(146097 * b, 4)
        val d = Math.floorDiv(4 * c + 3, 1461)
        val e = c - Math.floorDiv(1461 * d, 4)
        val m = Math.floorDiv(5 * e + 2, 153)
        val day = e - Math.floorDiv(153 * m + 2, 5) + 1
        val month = m + 3 - 12 * Math.floorDiv(m, 10)
        val year = 100 * b + d - 4800 + Math.floorDiv(m, 10)
        return GregorianDate(year, month, day)
    }

    fun toEthiopian(gregorian: GregorianDate): EthiopianDate =
        fromJdn(gregorianToJdn(gregorian))

    fun toGregorian(ethiopian: EthiopianDate): GregorianDate =
        fromJdnGregorian(toJdn(ethiopian))

    fun today(zone: ZoneId = ZoneId.systemDefault()): EthiopianDate {
        val now = LocalDate.now(zone)
        return toEthiopian(GregorianDate(now.year, now.monthValue, now.dayOfMonth))
    }

    fun todayGregorian(zone: ZoneId = ZoneId.systemDefault()): GregorianDate {
        val now = LocalDate.now(zone)
        return GregorianDate(now.year, now.monthValue, now.dayOfMonth)
    }

    /** Ethiopian clock hour: 07:00 is 1 (ጠዋት), 18:00 is 12 (ከሰዓት). */
    fun ethiopianHour(hour24: Int): Int = ((hour24 + 6) % 12).let { if (it == 0) 12 else it }

    fun timeOfDayName(hour24: Int): String = when (hour24) {
        in 6..11 -> "ጠዋት"
        in 12..17 -> "ከሰዓት"
        in 18..23 -> "ማታ"
        else -> "እኩለ ሌሊት"
    }

    fun formatEthiopianTime(hour24: Int, minute: Int): String =
        "${ethiopianHour(hour24)}:${minute.toString().padStart(2, '0')} ${timeOfDayName(hour24)}"
}
