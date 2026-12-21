package et.fidel.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class CalendarTest {
    @Test
    fun `required Gregorian conversion vectors`() {
        val vectors = listOf(
            Pair(EthiopianDate(2018, 1, 1), GregorianDate(2025, 9, 11)),
            Pair(EthiopianDate(2016, 1, 1), GregorianDate(2023, 9, 12)),
            Pair(EthiopianDate(2018, 4, 29), GregorianDate(2026, 1, 7)),
            Pair(EthiopianDate(2018, 5, 11), GregorianDate(2026, 1, 19)),
            Pair(EthiopianDate(2018, 6, 23), GregorianDate(2026, 3, 2)),
            Pair(EthiopianDate(2017, 13, 5), GregorianDate(2025, 9, 10)),
        )
        for ((ethiopian, gregorian) in vectors) {
            assertEquals(gregorian, EthiopianCalendar.toGregorian(ethiopian))
            assertEquals(ethiopian, EthiopianCalendar.toEthiopian(gregorian))
        }
    }

    @Test
    fun `pagume is six days in leap years`() {
        assertEquals(5, EthiopianCalendar.monthLength(2016, 13))
        assertEquals(5, EthiopianCalendar.monthLength(2017, 13))
        assertEquals(6, EthiopianCalendar.monthLength(2015, 13))
        assertEquals(6, EthiopianCalendar.monthLength(2019, 13))
    }
}
