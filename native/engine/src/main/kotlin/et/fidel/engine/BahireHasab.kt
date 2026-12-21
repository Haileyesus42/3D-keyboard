package et.fidel.engine

enum class MovableFeast(val offsetFromNineveh: Int, val nameAm: String, val nameEn: String) {
    NINEVEH(0, "ጾመ ነነዌ", "Fast of Nineveh"),
    DEBRE_ZEIT(41, "ደብረ ዘይት", "Debre Zeit"),
    HOSANNA(62, "ሆሳዕና", "Palm Sunday"),
    SIKLET(67, "ስቅለት", "Good Friday"),
    FASIKA(69, "ፋሲካ", "Easter"),
    RIKBE_KAHNAT(93, "ርክበ ካህናት", "Assembly of Priests"),
    ERGET(108, "ዕርገት", "Ascension"),
    PARACLETE(118, "ጰራቅሊጦስ", "Pentecost"),
    TSOME_HAWARYAT(119, "ጾመ ሐዋርያት", "Fast of the Apostles"),
    ABIY_TSOME(14, "ዓቢይ ጾም", "Great Lent"),
}

/**
 * Ethiopian computus (ባሕረ ሐሳብ).
 *
 * The four parameters are amete alem, medeb, wenber, abekte and metqi. Beale
 * Metqi is the day the metqi lands; Nineveh is 120 days plus the weekday's
 * tewsak later, and every other movable feast is a fixed offset from Nineveh.
 */
data class BahireHasab(
    val year: Int,
    val ameteAlem: Int,
    val medeb: Int,
    val wenber: Int,
    val abekte: Int,
    val metqi: Int,
    val bealeMetqi: EthiopianDate,
    val tewsak: Int,
    val nineveh: EthiopianDate,
) {
    fun feast(feast: MovableFeast): EthiopianDate = nineveh.addDays(feast.offsetFromNineveh)

    fun fasika(): EthiopianDate = feast(MovableFeast.FASIKA)

    companion object {
        private val TEWSAK = intArrayOf(7, 6, 5, 4, 3, 2, 8)

        fun forYear(year: Int): BahireHasab {
            val ameteAlem = year + 5500
            val medeb = Math.floorMod(ameteAlem, 19)
            val wenber = if (medeb == 0) 18 else medeb - 1
            val abekte = Math.floorMod(wenber * 11, 30)
            val metqi = Math.floorMod(wenber * 19, 30)
            val (month, day) = when {
                metqi == 0 -> 1 to 30
                metqi > 14 -> 1 to metqi
                else -> 2 to metqi
            }
            val bealeMetqi = EthiopianDate(year, month, day)
            val tewsak = TEWSAK[bealeMetqi.weekdayIndex()]
            val nineveh = bealeMetqi.addDays(120 + tewsak)
            return BahireHasab(
                year, ameteAlem, medeb, wenber, abekte, metqi,
                bealeMetqi, tewsak, nineveh,
            )
        }
    }
}
