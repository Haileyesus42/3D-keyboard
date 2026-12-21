package et.fidel.engine

/**
 * Tabular (arithmetical) Hijri calendar. Real Eid dates depend on local moon
 * sighting, so the app always labels these results as approximate.
 */
object HijriCalendar {
    private const val EPOCH = 1948438 // integer JDN corresponding to 1 Muharram 1

    fun monthLength(year: Int, month: Int): Int {
        require(month in 1..12)
        return if (month % 2 == 1) 30 else 29
    }

    /** The 30-year cycle has 11 leap years; the last month has 30 days. */
    fun isLeapYear(year: Int): Boolean = Math.floorMod(11 * year + 14, 30) < 11

    fun toJdn(year: Int, month: Int, day: Int): Int {
        require(month in 1..12 && day in 1..monthLength(year, month))
        val months = (59 * (month - 1) + 1) / 2 // ceil(29.5 * (month - 1))
        return day + months + 354 * (year - 1) + Math.floorDiv(3 + 11 * year, 30) + EPOCH
    }

    fun toGregorian(year: Int, month: Int, day: Int): GregorianDate =
        EthiopianCalendar.fromJdnGregorian(toJdn(year, month, day))
}
