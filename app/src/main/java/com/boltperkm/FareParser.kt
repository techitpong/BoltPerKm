package com.boltperkm

/** ผลการอ่านหน้าจอรับงาน */
data class FareInfo(val pickupKm: Double, val tripKm: Double, val fare: Double) {
    val totalKm: Double get() = pickupKm + tripKm
    val perKm: Double get() = fare / totalKm
}

object FareParser {

    // "5 นาที • 2.9 km"  (เวลา มาก่อน ระยะทาง) — ไม่ match ป้ายบนแผนที่ "2.5 km · 9 นาที"
    private val LEG = Regex(
        """\d+\s*(?:นาที|min|mins|minutes|мин\w*)\s*[•·|\-]?\s*(\d+(?:[.,]\d+)?)\s*(km|กม|км|m|ม)(?![A-Za-zก-๙])""",
        RegexOption.IGNORE_CASE
    )

    // "฿39.55" แต่ไม่เอา "+฿15.34" (โบนัส)
    private val MONEY = Regex("""฿\s*(\d{1,3}(?:,\d{3})+(?:\.\d+)?|\d+(?:\.\d+)?)""")

    fun parse(texts: List<String>): FareInfo? = parse(texts.joinToString("  "))

    fun parse(text: String): FareInfo? {
        val legs = LEG.findAll(text).map { toKm(it.groupValues[1], it.groupValues[2]) }.toList()
        if (legs.size < 2) return null

        val fare = MONEY.findAll(text).firstNotNullOfOrNull { m ->
            val before = text.substring(0, m.range.first).trimEnd()
            if (before.endsWith("+")) null else m.groupValues[1].replace(",", "").toDoubleOrNull()
        } ?: return null

        val total = legs[0] + legs[1]
        if (total <= 0.0 || fare <= 0.0) return null
        return FareInfo(legs[0], legs[1], fare)
    }

    private fun toKm(num: String, unit: String): Double {
        val v = num.replace(',', '.').toDouble()
        val u = unit.lowercase()
        return if (u == "m" || u == "ม") v / 1000.0 else v
    }
}
