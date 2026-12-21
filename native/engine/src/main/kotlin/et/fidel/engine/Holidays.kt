package et.fidel.engine

enum class HolidayCategory {
    PUBLIC,
    RELIGIOUS,
    FAST,
    MUSLIM,
    COMMEMORATION,
}

data class Holiday(
    val nameAm: String,
    val nameEn: String,
    val date: EthiopianDate,
    val category: HolidayCategory,
    val approximate: Boolean = false,
    val note: String? = null,
)

object HolidayCalendar {
    /** Fixed Ethiopian-calendar feasts and national days. */
    fun fixedFor(year: Int): List<Holiday> = listOf(
        Holiday("እንቁጣጣሽ", "Enkutatash (New Year)", EthiopianDate(year, 1, 1), HolidayCategory.PUBLIC),
        Holiday("መስቀል", "Meskel", EthiopianDate(year, 1, 17), HolidayCategory.RELIGIOUS),
        // The preceding Pagume has six days exactly when this year is divisible
        // by four, which keeps Genna on 7 January in the Gregorian calendar.
        Holiday(
            "ገና",
            "Genna (Christmas)",
            EthiopianDate(year, 4, if (year % 4 == 0) 28 else 29),
            HolidayCategory.RELIGIOUS,
        ),
        Holiday("ጥምቀት", "Timket (Epiphany)", EthiopianDate(year, 5, 11), HolidayCategory.RELIGIOUS),
        Holiday("የአድዋ ድል", "Adwa Victory Day", EthiopianDate(year, 6, 23), HolidayCategory.PUBLIC),
        Holiday("የአርበኞች ቀን", "Patriots' Victory Day", EthiopianDate(year, 8, 27), HolidayCategory.PUBLIC),
        Holiday("የደርግ መፍረስ", "Downfall of the Derg", EthiopianDate(year, 9, 20), HolidayCategory.PUBLIC),
    )

    fun movableFor(year: Int): List<Holiday> {
        val hasab = BahireHasab.forYear(year)
        return listOf(
            holiday(MovableFeast.NINEVEH, hasab, HolidayCategory.FAST),
            holiday(MovableFeast.ABIY_TSOME, hasab, HolidayCategory.FAST),
            holiday(MovableFeast.HOSANNA, hasab, HolidayCategory.RELIGIOUS),
            holiday(MovableFeast.SIKLET, hasab, HolidayCategory.RELIGIOUS),
            holiday(MovableFeast.FASIKA, hasab, HolidayCategory.RELIGIOUS),
            holiday(MovableFeast.ERGET, hasab, HolidayCategory.RELIGIOUS),
            holiday(MovableFeast.PARACLETE, hasab, HolidayCategory.RELIGIOUS),
            holiday(MovableFeast.TSOME_HAWARYAT, hasab, HolidayCategory.FAST),
        )
    }

    fun labourDay(year: Int): Holiday {
        val gregorian = EthiopianCalendar.toEthiopian(
            GregorianDate(year + 8, 5, 1),
        )
        return Holiday("የሠራተኞች ቀን", "Labour Day", gregorian, HolidayCategory.PUBLIC)
    }

    /** The Advent fast begins on 15 November (Gregorian), not from the computus. */
    fun adventFast(year: Int): Holiday {
        val date = EthiopianCalendar.toEthiopian(GregorianDate(year + 8, 11, 15))
        return Holiday(
            "ጾመ ነቢያት (ስብከት)",
            "Fast of the Prophets (Advent)",
            date,
            HolidayCategory.FAST,
            note = "Begins 15 November; ends on Genna.",
        )
    }

    fun muslimFor(year: Int): List<Holiday> {
        val start = EthiopianDate(year, 1, 1).toJdn()
        val end = EthiopianDate(year + 1, 1, 1).toJdn() - 1
        val gregorianYear = EthiopianCalendar.toGregorian(EthiopianDate(year, 1, 1)).year
        val approxHijri = Math.floorDiv((gregorianYear - 622) * 33, 32) + 1

        val events = listOf(
            Triple("ኢድ አልፈጥር", "Eid al-Fitr", 10 to 1),
            Triple("ኢድ አልአድሃ", "Eid al-Adha", 12 to 10),
            Triple("መውሊድ", "Mawlid", 3 to 12),
        )

        val result = mutableListOf<Holiday>()
        for (hijriYear in (approxHijri - 2)..(approxHijri + 2)) {
            for ((nameAm, nameEn, monthDay) in events) {
                val jdn = HijriCalendar.toJdn(hijriYear, monthDay.first, monthDay.second)
                if (jdn in start..end) {
                    result += Holiday(
                        nameAm,
                        nameEn,
                        EthiopianCalendar.fromJdn(jdn),
                        HolidayCategory.MUSLIM,
                        approximate = true,
                        note = "Approximate; depends on moon sighting.",
                    )
                }
            }
        }
        return result
    }

    /** Every holiday and fast visible in one Amete Mihret year. */
    fun forYear(year: Int): List<Holiday> = (
        fixedFor(year) +
            movableFor(year) +
            listOf(labourDay(year), adventFast(year)) +
            muslimFor(year)
        ).sortedWith(compareBy<Holiday> { it.date }.thenBy { it.nameEn })
        .distinctBy { Triple(it.nameEn, it.date, it.category) }

    private fun holiday(
        feast: MovableFeast,
        hasab: BahireHasab,
        category: HolidayCategory,
    ): Holiday = Holiday(feast.nameAm, feast.nameEn, hasab.feast(feast), category)
}
