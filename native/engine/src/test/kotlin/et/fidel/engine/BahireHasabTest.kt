package et.fidel.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class BahireHasabTest {
    @Test
    fun `required Fasika vectors`() {
        val vectors = mapOf(
            2016 to GregorianDate(2024, 5, 5),
            2017 to GregorianDate(2025, 4, 20),
            2018 to GregorianDate(2026, 4, 12),
        )
        for ((year, expected) in vectors) {
            val got = EthiopianCalendar.toGregorian(BahireHasab.forYear(year).fasika())
            assertEquals("Fasika $year", expected, got)
        }
    }
}
